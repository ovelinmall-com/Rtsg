package top.niunaijun.blackbox.sensor;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener2;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import top.niunaijun.blackbox.app.GuestSafeMode;
import top.niunaijun.blackbox.app.GuestTrace;

/**
 * Sensor broker for a cloned-app process.
 *
 * The cloned app can only learn about sensors from Iskander:
 *  - the SensorManager's sensor list is rewritten to the five generated sensors (accelerometer,
 *    gyroscope, magnetometer, light, proximity) with generated names/vendors/ranges, and every other
 *    sensor type is removed from the list;
 *  - every SensorEvent is rewritten, before the app's listener runs, with values generated from the
 *    scenarios reserved for this clone. Real hardware readings never reach app code.
 *
 * Everything is wrapped so that a failure here can never crash the clone; failures are written to the
 * guest trace under the "sensor" tag.
 */
public final class GuestSensorGuard {

    private static final Set<Object> PATCHED = Collections.synchronizedSet(
            Collections.newSetFromMap(new WeakHashMap<Object, Boolean>()));

    private static volatile GuestSensorScenarios.Scenarios sScenarios = GuestSensorScenarios.Scenarios.defaults();
    private static volatile int sSeed = 1;
    private static volatile boolean sInstalled;

    private GuestSensorGuard() {
    }

    // ------------------------------------------------------------------ public API

    /** Called once per cloned-app process, early in process setup. */
    public static void install(int userId) {
        try {
            if (GuestSafeMode.isEnabled()) {
                trace("SAFE MODE: sensor broker disabled for this launch");
                return;
            }
            sScenarios = GuestSensorScenarios.fetch(userId);
            sSeed = userId * 7919 + 13;
            sInstalled = true;
            trace("broker ready: accelerometer=" + sScenarios.accelerometer
                    + " gyroscope=" + sScenarios.gyroscope
                    + " magnetometer=" + sScenarios.magnetometer
                    + " proximity=" + sScenarios.proximity
                    + " light=" + sScenarios.light);
        } catch (Throwable error) {
            trace("broker install failed", error);
        }
    }

    /** Patch the SensorManager that this Context hands out. Safe to call repeatedly. */
    public static void patchContext(Context context) {
        if (!sInstalled || context == null) return;
        try {
            Object manager = context.getSystemService(Context.SENSOR_SERVICE);
            if (manager != null) patchManager(manager);
        } catch (Throwable error) {
            trace("patchContext failed for " + context.getClass().getName(), error);
        }
    }

    // ------------------------------------------------------------------ patching

    private static void patchManager(Object manager) {
        if (!"android.hardware.SystemSensorManager".equals(manager.getClass().getName())) return;
        if (!PATCHED.add(manager)) return;
        boolean eventsOk = false;
        boolean listOk = false;
        try {
            installListenerMap(manager);
            eventsOk = true;
        } catch (Throwable error) {
            trace("event hook FAILED (real values may reach the app)", error);
        }
        try {
            rewriteSensorList(manager);
            listOk = true;
        } catch (Throwable error) {
            trace("sensor list rewrite FAILED (real sensor list visible)", error);
        }
        trace("SensorManager patched for " + manager.getClass().getSimpleName()
                + ": events=" + (eventsOk ? "BROKERED" : "LEAK")
                + " list=" + (listOk ? "BROKERED" : "LEAK"));
    }

    private static void installListenerMap(Object manager) throws Exception {
        Field field = findField(manager.getClass(), "mSensorListeners");
        Object current = field.get(manager);
        if (current instanceof GuestListenerMap) return;
        GuestListenerMap replacement = new GuestListenerMap();
        if (current instanceof Map) {
            synchronized (current) {
                for (Map.Entry<?, ?> entry : ((Map<?, ?>) current).entrySet()) {
                    replacement.put(entry.getKey(), entry.getValue());
                }
            }
        }
        field.set(manager, replacement);
    }

    @SuppressWarnings("unchecked")
    private static void rewriteSensorList(Object manager) throws Exception {
        Field field = findField(manager.getClass(), "mFullSensorsList");
        Object raw = field.get(manager);
        if (!(raw instanceof List)) {
            throw new IllegalStateException("mFullSensorsList is not a List");
        }
        List<Object> full = (List<Object>) raw;
        ArrayList<Object> kept = new ArrayList<>();
        for (int type : GuestSensorSignals.SUPPORTED_TYPES) {
            Sensor chosen = null;
            for (Object item : full) {
                if (!(item instanceof Sensor)) continue;
                Sensor candidate = (Sensor) item;
                if (candidate.getType() != type) continue;
                if (chosen == null || (chosen.isWakeUpSensor() && !candidate.isWakeUpSensor())) {
                    chosen = candidate;
                }
            }
            if (chosen != null) {
                applyIdentity(chosen, type);
                kept.add(chosen);
            }
        }
        full.clear();
        full.addAll(kept);
    }

    private static void applyIdentity(Sensor sensor, int type) {
        GuestSensorSignals.Identity identity = GuestSensorSignals.identity(type, sSeed);
        setQuietly(sensor, "mName", identity.name);
        setQuietly(sensor, "mVendor", identity.vendor);
        setQuietly(sensor, "mVersion", Integer.valueOf(identity.version));
        setQuietly(sensor, "mMaxRange", Float.valueOf(identity.maxRange));
        setQuietly(sensor, "mResolution", Float.valueOf(identity.resolution));
        setQuietly(sensor, "mPower", Float.valueOf(identity.power));
    }

    // ------------------------------------------------------------------ event brokering

    /** Replaces the queue's real listener with a broker listener as soon as the queue is registered. */
    private static final class GuestListenerMap extends HashMap<Object, Object> {
        private static final long serialVersionUID = 1L;

        @Override
        public Object put(Object key, Object value) {
            wrapQueue(value);
            return super.put(key, value);
        }
    }

    private static void wrapQueue(Object queue) {
        if (queue == null) return;
        try {
            Field listenerField = findField(queue.getClass(), "mListener");
            Object current = listenerField.get(queue);
            if (current == null || current instanceof BrokerListener) return;
            if (!(current instanceof SensorEventListener)) return;
            listenerField.set(queue, new BrokerListener((SensorEventListener) current));
        } catch (Throwable error) {
            trace("queue wrap FAILED (real values may reach the app)", error);
        }
    }

    private static final class BrokerListener implements SensorEventListener2 {
        private final SensorEventListener target;

        BrokerListener(SensorEventListener target) {
            this.target = target;
        }

        @Override
        public void onSensorChanged(SensorEvent event) {
            rewrite(event);
            target.onSensorChanged(event);
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
            target.onAccuracyChanged(sensor, SensorManager.SENSOR_STATUS_ACCURACY_HIGH);
        }

        @Override
        public void onFlushCompleted(Sensor sensor) {
            if (target instanceof SensorEventListener2) {
                ((SensorEventListener2) target).onFlushCompleted(sensor);
            }
        }

        private static void rewrite(SensorEvent event) {
            Sensor sensor = event.sensor;
            float[] values = event.values;
            if (sensor == null || values == null) return;
            boolean generated = GuestSensorSignals.fill(sensor.getType(), sScenarios, sSeed,
                    event.timestamp, sensor.getMaximumRange(), values);
            if (!generated) Arrays.fill(values, 0f);
            event.accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH;
        }
    }

    // ------------------------------------------------------------------ helpers

    private static Field findField(Class<?> start, String name) throws NoSuchFieldException {
        Class<?> type = start;
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(start.getName() + "." + name);
    }

    private static void setQuietly(Object target, String name, Object value) {
        try {
            findField(target.getClass(), name).set(target, value);
        } catch (Throwable ignored) {
        }
    }

    private static void trace(String message) {
        try {
            GuestTrace.log("sensor", message);
        } catch (Throwable ignored) {
        }
    }

    private static void trace(String message, Throwable error) {
        try {
            GuestTrace.log("sensor", message, error);
        } catch (Throwable ignored) {
        }
    }
}
