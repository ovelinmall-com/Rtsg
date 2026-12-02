package top.niunaijun.blackbox.utils;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Map;
import java.util.Properties;

import top.niunaijun.blackbox.BlackBoxCore;

/**
 * Tiny file-based state shared between the host UI process, the BlackBox service process (:black)
 * and cloned-app processes. All of them run under the same UID and see the same host files
 * directory, so a plain properties file is a more dependable channel than a ContentProvider call
 * that has to cross a hooked process boundary.
 */
public final class CloneStateFiles {
    private static final String DIR_NAME = "iskander_clone_state";

    private CloneStateFiles() {
    }

    private static File dir() {
        Context context = BlackBoxCore.getContext();
        if (context == null) return null;
        File dir = new File(context.getFilesDir(), DIR_NAME);
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static void write(String name, Map<String, String> values) {
        try {
            File dir = dir();
            if (dir == null) return;
            Properties properties = new Properties();
            for (Map.Entry<String, String> entry : values.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    properties.setProperty(entry.getKey(), entry.getValue());
                }
            }
            File temp = new File(dir, name + ".tmp");
            File target = new File(dir, name + ".properties");
            try (FileOutputStream out = new FileOutputStream(temp)) {
                properties.store(out, null);
                out.getFD().sync();
            }
            if (!temp.renameTo(target)) {
                target.delete();
                temp.renameTo(target);
            }
        } catch (Throwable ignored) {
            // best effort: callers fall back to their other channels
        }
    }

    /** Returns the stored values, or null when nothing is stored under this name. */
    public static Properties read(String name) {
        try {
            File dir = dir();
            if (dir == null) return null;
            File file = new File(dir, name + ".properties");
            if (!file.exists()) return null;
            Properties properties = new Properties();
            try (FileInputStream in = new FileInputStream(file)) {
                properties.load(in);
            }
            return properties;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void delete(String name) {
        try {
            File dir = dir();
            if (dir == null) return;
            new File(dir, name + ".properties").delete();
        } catch (Throwable ignored) {
        }
    }
}
