package top.niunaijun.blackbox.sensor;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

import java.util.HashMap;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.utils.CloneStateFiles;

/**
 * Per-clone sensor scenarios. The host (main) process registers the scenarios reserved for a clone
 * before launch; the cloned-app process asks the host for them through the clone bridge provider.
 */
public final class GuestSensorScenarios {

    public static final class Scenarios {
        public final String accelerometer;
        public final String gyroscope;
        public final String magnetometer;
        public final String proximity;
        public final String light;

        public Scenarios(String accelerometer, String gyroscope, String magnetometer,
                         String proximity, String light) {
            this.accelerometer = accelerometer;
            this.gyroscope = gyroscope;
            this.magnetometer = magnetometer;
            this.proximity = proximity;
            this.light = light;
        }

        public static Scenarios defaults() {
            return new Scenarios("STATIC", "STATIC", "NORTH", "FAR", "INDOOR");
        }
    }

    private static final ConcurrentHashMap<Integer, Scenarios> REGISTRY = new ConcurrentHashMap<>();

    private GuestSensorScenarios() {
    }

    private static String orDefault(String value, String fallback) {
        return value == null || value.isEmpty() ? fallback : value;
    }

    /** Host process: remember the scenarios reserved for this clone. */
    public static void register(int userId, String accelerometer, String gyroscope,
                                String magnetometer, String proximity, String light) {
        if (userId < 0) return;
        REGISTRY.put(userId, new Scenarios(
                orDefault(accelerometer, "STATIC"),
                orDefault(gyroscope, "STATIC"),
                orDefault(magnetometer, "NORTH"),
                orDefault(proximity, "FAR"),
                orDefault(light, "INDOOR")));
        // The clone process runs in another process: share the same values through a file as well.
        Scenarios saved = REGISTRY.get(userId);
        HashMap<String, String> state = new HashMap<>();
        state.put("accelerometer", saved.accelerometer);
        state.put("gyroscope", saved.gyroscope);
        state.put("magnetometer", saved.magnetometer);
        state.put("proximity", saved.proximity);
        state.put("light", saved.light);
        CloneStateFiles.write("sensors_" + userId, state);
    }

    /** Called when a clone is deleted, so a NEW clone later given the same (recycled) userId
     *  never inherits the deleted clone's sensor scenarios. */
    public static void clear(int userId) {
        if (userId < 0) return;
        REGISTRY.remove(userId);
        CloneStateFiles.delete("sensors_" + userId);
    }

    /** Host process: answer a clone process asking for its scenarios. */
    public static Bundle snapshotBundle(int userId) {
        Bundle result = new Bundle();
        Scenarios scenarios = REGISTRY.get(userId);
        if (scenarios == null) return result;
        result.putString("accelerometer", scenarios.accelerometer);
        result.putString("gyroscope", scenarios.gyroscope);
        result.putString("magnetometer", scenarios.magnetometer);
        result.putString("proximity", scenarios.proximity);
        result.putString("light", scenarios.light);
        return result;
    }

    /** Clone process: scenarios for this clone, or safe defaults (never real sensor values). */
    static Scenarios fetch(int userId) {
        Scenarios local = REGISTRY.get(userId);
        if (local != null) return local;
        Properties saved = CloneStateFiles.read("sensors_" + userId);
        if (saved != null && saved.getProperty("accelerometer") != null) {
            return new Scenarios(
                    orDefault(saved.getProperty("accelerometer"), "STATIC"),
                    orDefault(saved.getProperty("gyroscope"), "STATIC"),
                    orDefault(saved.getProperty("magnetometer"), "NORTH"),
                    orDefault(saved.getProperty("proximity"), "FAR"),
                    orDefault(saved.getProperty("light"), "INDOOR"));
        }
        try {
            Context context = BlackBoxCore.getContext();
            if (context == null) return Scenarios.defaults();
            Uri uri = Uri.parse("content://" + BlackBoxCore.getHostPkg() + ".clone-display-bridge");
            Bundle request = new Bundle();
            request.putInt("userId", userId);
            Bundle response = context.getContentResolver().call(uri, "getSensorScenarios", null, request);
            if (response == null || !response.containsKey("accelerometer")) return Scenarios.defaults();
            return new Scenarios(
                    orDefault(response.getString("accelerometer"), "STATIC"),
                    orDefault(response.getString("gyroscope"), "STATIC"),
                    orDefault(response.getString("magnetometer"), "NORTH"),
                    orDefault(response.getString("proximity"), "FAR"),
                    orDefault(response.getString("light"), "INDOOR"));
        } catch (Throwable ignored) {
            return Scenarios.defaults();
        }
    }
}
