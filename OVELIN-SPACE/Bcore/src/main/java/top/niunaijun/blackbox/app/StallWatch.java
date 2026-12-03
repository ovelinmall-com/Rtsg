package top.niunaijun.blackbox.app;

import java.util.Map;

/**
 * Finds out WHERE something hangs. guard() starts a tiny daemon timer; if done() is not called in
 * time, the stack of the guarded thread (and of a few other threads) is written to the guest trace
 * under the "STALL" tag, so the next diagnostics report names the exact blocked method.
 */
public final class StallWatch {

    public static final class Handle {
        private volatile boolean done;

        public void done() {
            done = true;
        }
    }

    private StallWatch() {
    }

    public static Handle guard(final String label, final long afterMs) {
        final Handle handle = new Handle();
        final Thread target = Thread.currentThread();
        Thread watcher = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(afterMs);
                } catch (InterruptedException interrupted) {
                    return;
                }
                if (!handle.done) dump(label, target);
            }
        }, "iskander-stall-watch");
        watcher.setDaemon(true);
        watcher.start();
        return handle;
    }

    /** Dump a specific (possibly stuck) thread right now. */
    public static void dump(String label, Thread target) {
        try {
            GuestTrace.log("STALL", label + " is still running. Stack of thread '" + target.getName()
                    + "' (" + target.getState() + "):");
            logStack(target.getStackTrace(), 22);
            int shown = 0;
            for (Map.Entry<Thread, StackTraceElement[]> entry : Thread.getAllStackTraces().entrySet()) {
                Thread other = entry.getKey();
                if (other == target || other == Thread.currentThread()) continue;
                String name = other.getName();
                if (name.startsWith("FinalizerDaemon") || name.startsWith("FinalizerWatchdogDaemon")
                        || name.startsWith("ReferenceQueueDaemon") || name.startsWith("HeapTaskDaemon")
                        || name.startsWith("Signal Catcher") || name.startsWith("Jit thread pool")
                        || name.startsWith("iskander-stall-watch")) {
                    continue;
                }
                StackTraceElement[] stack = entry.getValue();
                if (stack == null || stack.length == 0) continue;
                GuestTrace.log("STALL", "other thread '" + name + "' (" + other.getState() + "):");
                logStack(stack, 8);
                if (++shown >= 8) break;
            }
        } catch (Throwable ignored) {
        }
    }

    private static void logStack(StackTraceElement[] stack, int limit) {
        for (int i = 0; i < stack.length && i < limit; i++) {
            GuestTrace.log("STALL", "    at " + stack[i]);
        }
    }
}
