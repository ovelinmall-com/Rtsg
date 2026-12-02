package top.niunaijun.blackbox.app;

import android.content.Context;

import java.io.File;

import top.niunaijun.blackbox.BlackBoxCore;

/**
 * One-shot "safe mode" switch shared between the host process and cloned-app processes through a flag
 * file in the host files directory. While it is on, the Iskander display and sensor spoofing layers
 * stay out of the way so that a clone can open even if one of those layers misbehaves.
 */
public final class GuestSafeMode {
    private static final String FLAG_FILE = "iskander_safe_mode";
    private static volatile Boolean sGuestCached;

    private GuestSafeMode() {
    }

    private static File flagFile() {
        Context context = BlackBoxCore.getContext();
        return context == null ? null : new File(context.getFilesDir(), FLAG_FILE);
    }

    /** Fresh read of the flag (used by the host process). */
    public static boolean isFlagPresent() {
        try {
            File file = flagFile();
            return file != null && file.exists();
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Cached read for a cloned-app process: the mode cannot change while that process is running. */
    public static boolean isEnabled() {
        Boolean cached = sGuestCached;
        if (cached == null) {
            cached = Boolean.valueOf(isFlagPresent());
            sGuestCached = cached;
        }
        return cached.booleanValue();
    }

    public static void set(boolean on) {
        try {
            File file = flagFile();
            if (file == null) return;
            if (on) {
                file.createNewFile();
            } else {
                file.delete();
            }
        } catch (Throwable ignored) {
        }
    }
}
