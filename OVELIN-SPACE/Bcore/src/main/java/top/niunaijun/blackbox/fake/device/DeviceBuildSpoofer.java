package top.niunaijun.blackbox.fake.device;

import android.text.TextUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import top.niunaijun.blackbox.app.GuestTrace;
import top.niunaijun.blackbox.core.NativeCore;
import top.niunaijun.blackbox.utils.Slog;

/**
 * Writes the per-clone identity strings into android.os.Build / android.os.Build$VERSION for the
 * current (guest) process. Two independent write paths are tried for every field:
 *   1. JNI (NativeCore.setBuildField): sets the field's current value directly through the JVM/ART
 *      field-access machinery, bypassing Java reflection's own refusal rules.
 *   2. Java reflection (the original approach): kept as a second, independent attempt in case the
 *      native path is unavailable for some reason on a given build.
 * Both are logged to the guest trace (tag "ident") so a diagnostics report says, per field, whether
 * either path actually took effect -- "neither path worked" is reported too, rather than silently
 * leaving the real value in place.
 */
public final class DeviceBuildSpoofer {
    private static final String TAG = "DeviceBuildSpoofer";
    private static final String BUILD_CLASS = "android.os.Build";
    private static final String BUILD_VERSION_CLASS = "android.os.Build$VERSION";

    private DeviceBuildSpoofer() {
    }

    public static void apply(DeviceSpoofProfile profile) {
        if (profile == null) return;
        setField(BUILD_CLASS, "MANUFACTURER", profile.manufacturer);
        setField(BUILD_CLASS, "BRAND", profile.brand);
        setField(BUILD_CLASS, "MODEL", profile.model);
        setField(BUILD_CLASS, "DEVICE", profile.device);
        setField(BUILD_CLASS, "PRODUCT", profile.product);
        setField(BUILD_CLASS, "FINGERPRINT", profile.fingerprint);
        setField(BUILD_CLASS, "SERIAL", profile.serial);
    }

    public static void applyExtras(DeviceSpoofIds ids) {
        if (ids == null) return;
        setField(BUILD_CLASS, "BOARD", ids.board);
        setField(BUILD_CLASS, "HARDWARE", ids.hardware);
        setField(BUILD_CLASS, "ID", ids.buildId);
        setField(BUILD_CLASS, "DISPLAY", ids.buildId);
        setField(BUILD_CLASS, "BOOTLOADER", ids.bootloader);
        setField(BUILD_VERSION_CLASS, "INCREMENTAL", ids.incremental);
        applySoc(ids);
    }

    // TEMPORARY SWITCH, requested by the project owner while a possible link to an EGL/renderer
    // crash on a graphics-heavy app is investigated: flip to true to turn the glGetString hook back
    // on. Nothing else here was removed; ro.board.platform/ro.chipname spoofing (setSocSpoof, much
    // lower risk, unrelated to the GPU driver) still runs either way.
    private static final boolean GL_SPOOF_TEMPORARILY_DISABLED = true;

    /** SOC/GPU identity: system properties (native) plus the GL_RENDERER/GL_VENDOR strings the
     *  separately-installed glGetString hook will answer with once a GL context is created. */
    private static void applySoc(DeviceSpoofIds ids) {
        try {
            // ro.board.platform/ro.hardware/ro.chipname are no longer intercepted at all (see
            // VirtualSpoof.cpp); this call now only updates the GL_RENDERER/GL_VENDOR strings used
            // by the separately-gated glGetString hook below.
            NativeCore.setSocSpoof(ids.socPlatform, ids.socChipname, ids.glRenderer, ids.glVendor);
            if (GL_SPOOF_TEMPORARILY_DISABLED) {
                GuestTrace.log("ident", "SOC/GL spoofing is OFF for this launch "
                        + "(GL_SPOOF_TEMPORARILY_DISABLED=true): neither the system properties nor "
                        + "GL_RENDERER/GL_VENDOR are touched; real values stay visible.");
                return;
            }
            boolean installed = NativeCore.installGlSpoof();
            GuestTrace.log("ident", "SOC " + ids.socChipname + " (" + ids.socPlatform + "), GL="
                    + ids.glRenderer + "/" + ids.glVendor + ": glGetString hook "
                    + (installed ? "installed now" : "not installed yet "
                            + "(no GL context created in this process so far; retried on each Activity resume)"));
        } catch (Throwable error) {
            Slog.w(TAG, "SOC/GL spoof failed: " + error);
        }
    }

    public static boolean isGlSpoofTemporarilyDisabled() {
        return GL_SPOOF_TEMPORARILY_DISABLED;
    }

    /** Tries both write paths for one field and reports which, if any, actually took effect. */
    private static void setField(String ownerClassName, String fieldName, String value) {
        if (TextUtils.isEmpty(value)) return;

        boolean nativeOk = false;
        try {
            nativeOk = NativeCore.setBuildField(ownerClassName, fieldName, value);
        } catch (Throwable error) {
            Slog.w(TAG, "native setBuildField threw for " + ownerClassName + "." + fieldName, error);
        }

        boolean reflectionOk = reflectiveSet(ownerClassName, fieldName, value);

        boolean verified = verify(ownerClassName, fieldName, value);
        String shortClass = ownerClassName.substring(ownerClassName.lastIndexOf('.') + 1);
        GuestTrace.log("ident", shortClass + "." + fieldName + " -> \"" + value + "\": "
                + "native=" + (nativeOk ? "ok" : "failed") + " reflection=" + (reflectionOk ? "ok" : "failed")
                + " verified=" + (verified ? "YES (app will see the generated value)"
                        : "NO (the real value is still visible for this field)"));
    }

    private static boolean verify(String ownerClassName, String fieldName, String expected) {
        try {
            Class<?> owner = Class.forName(ownerClassName);
            Object current = owner.getField(fieldName).get(null);
            return expected.equals(current);
        } catch (Throwable error) {
            return false;
        }
    }

    private static boolean reflectiveSet(String ownerClassName, String fieldName, String value) {
        try {
            Class<?> owner = Class.forName(ownerClassName);
            Field field = owner.getDeclaredField(fieldName);
            field.setAccessible(true);
            try {
                field.set(null, value);
                return true;
            } catch (Throwable ignored) {
            }
            Object unsafe = getUnsafe();
            if (unsafe == null) return false;
            Method staticFieldBase = unsafe.getClass().getMethod("staticFieldBase", Field.class);
            Method staticFieldOffset = unsafe.getClass().getMethod("staticFieldOffset", Field.class);
            Method putObject = unsafe.getClass().getMethod("putObject", Object.class, long.class, Object.class);
            Object base = staticFieldBase.invoke(unsafe, field);
            long offset = ((Number) staticFieldOffset.invoke(unsafe, field)).longValue();
            putObject.invoke(unsafe, base, offset, value);
            return true;
        } catch (Throwable error) {
            Slog.w(TAG, "reflective set failed for " + ownerClassName + "." + fieldName + ": " + error);
            return false;
        }
    }

    private static Object getUnsafe() {
        try {
            Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
            Field field = unsafeClass.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return field.get(null);
        } catch (Throwable error) {
            Slog.w(TAG, "Unable to access Unsafe: " + error.getMessage());
            return null;
        }
    }
}
