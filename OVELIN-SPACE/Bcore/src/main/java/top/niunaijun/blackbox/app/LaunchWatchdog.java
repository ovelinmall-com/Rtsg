package top.niunaijun.blackbox.app;

import android.os.SystemClock;

import java.util.concurrent.ConcurrentHashMap;

import top.niunaijun.blackbox.BlackBoxCore;

/**
 * Host-side watcher that records what ACTUALLY happened after a clone was launched, by reading the
 * shared guest trace: OPENED (first frame drawn), CRASHED, or NO_FRAME (black screen or hang).
 * If the full-feature launch fails, it relaunches the clone ONCE in safe mode (display and sensor
 * spoofing off) and reports both outcomes, so the cause is visible and the app still opens.
 */
public final class LaunchWatchdog {
    private static final long TIMEOUT_MS = 60000L;
    private static final long POLL_MS = 500L;
    private static final long CRASH_GRACE_MS = 8000L;

    private static final ConcurrentHashMap<Integer, String> TOKENS = new ConcurrentHashMap<>();
    private static volatile String sLastVerdict;

    private LaunchWatchdog() {
    }

    /** Call right BEFORE launching a clone. */
    public static String begin(String packageName, int userId) {
        String token = "L" + SystemClock.elapsedRealtime() + "u" + userId;
        TOKENS.put(userId, token);
        GuestTrace.log("launch", "BEGIN " + token + " pkg=" + packageName + " user=" + userId
                + " safeMode=" + GuestSafeMode.isFlagPresent());
        return token;
    }

    /** Call right AFTER a clone launch was accepted. Returns immediately. */
    public static void watch(final String packageName, final int userId) {
        String known = TOKENS.get(userId);
        final String token = known != null ? known : begin(packageName, userId);
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    cycle(packageName, userId, token);
                } catch (Throwable error) {
                    GuestTrace.log("launch", "watchdog failed", error);
                }
            }
        }, "iskander-launch-watchdog");
        thread.setDaemon(true);
        thread.start();
    }

    /** Last verdict, also recovered from the trace after the host process restarted. */
    public static String lastVerdict() {
        String known = sLastVerdict;
        if (known != null) return known;
        try {
            String tail = GuestTrace.tail(800);
            int index = tail.lastIndexOf("launch: VERDICT");
            if (index < 0) return "(no launch verdict recorded yet)";
            int end = tail.indexOf('\n', index);
            return tail.substring(index + "launch: ".length(), end < 0 ? tail.length() : end);
        } catch (Throwable error) {
            return "(verdict unavailable: " + error + ")";
        }
    }

    private static void cycle(String packageName, int userId, String token) throws Exception {
        boolean safeNow = GuestSafeMode.isFlagPresent();
        String first = monitor(token);
        GuestTrace.log("launch", "VERDICT " + token + " mode=" + (safeNow ? "safe" : "full") + " " + first);
        if (first.startsWith("OPENED") || safeNow) {
            sLastVerdict = (safeNow ? "safe mode: " : "full features: ") + first;
            return;
        }
        // The full-feature launch failed: retry once with the Iskander spoofing layers switched off.
        GuestSafeMode.set(true);
        String retryToken = begin(packageName, userId);
        GuestTrace.log("launch", "AUTO-RETRY in safe mode because the full-feature launch: " + first);
        try {
            BlackBoxCore.get().stopPackage(packageName, userId);
        } catch (Throwable ignored) {
        }
        Thread.sleep(2000L);
        boolean started;
        try {
            started = BlackBoxCore.get().launchApk(packageName, userId);
        } catch (Throwable error) {
            started = false;
        }
        String second = started ? monitor(retryToken) : "LAUNCH_FAILED (launchApk did not start the app)";
        GuestSafeMode.set(false);
        sLastVerdict = "full features: " + first + " || safe-mode retry: " + second;
        GuestTrace.log("launch", "VERDICT_FINAL " + sLastVerdict);
    }

    /** Waits for the outcome of the launch that started at {@code token}. */
    private static String monitor(String token) throws InterruptedException {
        long deadline = SystemClock.elapsedRealtime() + TIMEOUT_MS;
        String section = "";
        String crashLine = null;
        long crashSeenAt = 0L;
        while (SystemClock.elapsedRealtime() < deadline) {
            Thread.sleep(POLL_MS);
            section = sectionSince(token);
            int crash = section.indexOf(" CRASH: ");
            if (crash >= 0 && crashLine == null) {
                crashLine = lineAt(section, crash);
                crashSeenAt = SystemClock.elapsedRealtime();
            }
            int frame = section.indexOf(" frame: FIRST_FRAME");
            if (frame >= 0) {
                return "OPENED: " + lineAt(section, frame)
                        + (crashLine != null ? " (a crash was also logged: " + crashLine + ")" : "");
            }
            if (crashLine != null && SystemClock.elapsedRealtime() - crashSeenAt > CRASH_GRACE_MS) {
                return "CRASHED: " + crashLine;
            }
        }
        if (crashLine != null) return "CRASHED: " + crashLine;
        return "NO_FRAME after " + (TIMEOUT_MS / 1000) + " s (black screen or hang). Last steps: "
                + lastSteps(section);
    }

    private static String sectionSince(String token) {
        String tail = GuestTrace.tail(900);
        int index = tail.lastIndexOf("launch: BEGIN " + token);
        return index >= 0 ? tail.substring(index) : tail;
    }

    private static String lineAt(String text, int index) {
        int start = text.lastIndexOf('\n', index) + 1;
        int end = text.indexOf('\n', index);
        String line = text.substring(start, end < 0 ? text.length() : end);
        return line.length() > 220 ? line.substring(0, 220) + "..." : line;
    }

    private static String lastSteps(String section) {
        String[] lines = section.split("\n");
        StringBuilder out = new StringBuilder();
        int taken = 0;
        for (int i = lines.length - 1; i >= 0 && taken < 6; i--) {
            String line = lines[i];
            if (line.contains(" activity: ") || line.contains(" display: ") || line.contains(" sensor: ")
                    || line.contains(" frame: ")
                    || line.contains(" bind: ") || line.contains(" STALL: ") || line.contains(" CRASH: ")) {
                if (out.length() > 0) out.insert(0, " | ");
                out.insert(0, line.length() > 160 ? line.substring(0, 160) + "..." : line);
                taken++;
            }
        }
        return out.length() == 0 ? "(the clone logged nothing: the process may not have started)" : out.toString();
    }
}
