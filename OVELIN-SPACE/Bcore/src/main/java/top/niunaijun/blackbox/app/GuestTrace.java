package top.niunaijun.blackbox.app;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.Application;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.RandomAccessFile;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

import top.niunaijun.blackbox.BlackBoxCore;

/**
 * Step-by-step trace of what happens inside a cloned app's process, written to one shared file
 * (files/guest_trace.log in the host) so the diagnostics screen can show WHY a clone exited:
 * process bind, Application.onCreate, every Activity lifecycle step, every uncaught exception
 * (with thread name and full stack), main-thread stalls (with the blocked stack) and a memory
 * heartbeat. Everything here is wrapped so that tracing itself can never crash the clone.
 */
public final class GuestTrace {
    private static final String FILE_NAME = "guest_trace.log";
    private static final long MAX_BYTES = 300 * 1024;
    private static final long KEEP_BYTES = 120 * 1024;
    private static final int MAX_TRACE_CHARS = 8000;

    private static final Object LOCK = new Object();
    private static final AtomicBoolean sBegun = new AtomicBoolean(false);
    private static final AtomicBoolean sWatchdog = new AtomicBoolean(false);

    private GuestTrace() {
    }

    // ------------------------------------------------------------------ public API

    /** Called once per cloned-app process, right after the engine has set the process up. */
    public static void begin(String packageName, String processName, int targetSdk) {
        try {
            if (!sBegun.compareAndSet(false, true)) {
                return;
            }
            log("bind", "PROCESS START pkg=" + packageName + " process=" + processName
                    + " pid=" + Process.myPid() + " guestTargetSdk=" + targetSdk
                    + " android=" + Build.VERSION.SDK_INT + " 64bit=" + Process.is64Bit());
            log("mem", memoryLine());
            installCrashHandler();
            startWatchdog();
        } catch (Throwable ignored) {
        }
    }

    public static void log(String tag, String message) {
        write(tag, message, null);
    }

    public static void log(String tag, String message, Throwable error) {
        write(tag, message, error);
    }

    public static void watchLifecycle(Application application) {
        try {
            application.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                @Override
                public void onActivityCreated(Activity a, Bundle b) {
                    log("activity", a.getClass().getName() + " CREATED");
                    try {
                        log("display", top.niunaijun.blackbox.display.CloneVirtualDisplayManager
                                .verifyActivityDisplay(a));
                    } catch (Throwable t) {
                        log("display", "VERIFY_ERROR " + t.getClass().getSimpleName() + ": " + t.getMessage());
                    }
                }

                @Override
                public void onActivityStarted(Activity a) {
                    log("activity", a.getClass().getName() + " STARTED");
                }

                @Override
                public void onActivityResumed(Activity a) {
                    log("activity", a.getClass().getName() + " RESUMED | " + memoryLine());
                    FrameProbe.attach(a);
                }

                @Override
                public void onActivityPaused(Activity a) {
                    log("activity", a.getClass().getName() + " PAUSED");
                }

                @Override
                public void onActivityStopped(Activity a) {
                    log("activity", a.getClass().getName() + " STOPPED");
                }

                @Override
                public void onActivitySaveInstanceState(Activity a, Bundle b) {
                }

                @Override
                public void onActivityDestroyed(Activity a) {
                    log("activity", a.getClass().getName() + " DESTROYED finishing=" + a.isFinishing());
                }
            });
        } catch (Throwable t) {
            log("trace", "lifecycle tracking unavailable", t);
        }
    }

    /** Last {@code maxLines} lines of the shared trace (callable from the host UI process). */
    public static String tail(int maxLines) {
        synchronized (LOCK) {
            try {
                File file = traceFile();
                if (file == null || !file.exists()) {
                    return "(no trace yet)";
                }
                long length = file.length();
                long start = Math.max(0, length - 200 * 1024);
                byte[] data = new byte[(int) (length - start)];
                try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
                    raf.seek(start);
                    raf.readFully(data);
                }
                String[] lines = new String(data, "UTF-8").split("\n");
                int from = Math.max(0, lines.length - maxLines);
                StringBuilder sb = new StringBuilder();
                for (int i = from; i < lines.length; i++) {
                    sb.append(lines[i]).append('\n');
                }
                return sb.toString();
            } catch (Throwable t) {
                return "(trace unreadable: " + t + ")";
            }
        }
    }

    // ------------------------------------------------------------------ crash + stall detection

    private static void installCrashHandler() {
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread thread, Throwable error) {
                try {
                    log("CRASH", "UNCAUGHT EXCEPTION on thread '" + thread.getName()
                            + "' pid=" + Process.myPid() + " | " + memoryLine(), error);
                } catch (Throwable ignored) {
                }
                if (previous != null) {
                    previous.uncaughtException(thread, error);
                }
            }
        });
    }

    private static void startWatchdog() {
        if (!sWatchdog.compareAndSet(false, true)) {
            return;
        }
        try {
            final Looper mainLooper = Looper.getMainLooper();
            final Handler main = new Handler(mainLooper);
            HandlerThread thread = new HandlerThread("GuestTraceWatchdog");
            thread.setDaemon(true);
            thread.start();
            final Handler watchdog = new Handler(thread.getLooper());
            final long[] lastPong = {SystemClock.uptimeMillis()};
            final boolean[] stalled = {false};
            final int[] ticks = {0};
            watchdog.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        long blocked = SystemClock.uptimeMillis() - lastPong[0];
                        if (blocked > 4500 && !stalled[0]) {
                            stalled[0] = true;
                            log("STALL", "MAIN THREAD BLOCKED for " + blocked + " ms. Main thread stack:\n"
                                    + stackOf(mainLooper.getThread(), 15));
                        } else if (blocked <= 4500 && stalled[0]) {
                            stalled[0] = false;
                            log("STALL", "main thread responding again");
                        }
                        if (++ticks[0] % 30 == 0) {
                            log("alive", "pid=" + Process.myPid() + " | " + memoryLine());
                        }
                        main.post(new Runnable() {
                            @Override
                            public void run() {
                                lastPong[0] = SystemClock.uptimeMillis();
                            }
                        });
                    } catch (Throwable ignored) {
                    }
                    watchdog.postDelayed(this, 2000);
                }
            });
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------------ helpers

    private static String memoryLine() {
        try {
            Runtime rt = Runtime.getRuntime();
            long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
            long maxMb = rt.maxMemory() / (1024 * 1024);
            String system = "";
            Context context = BlackBoxCore.getContext();
            ActivityManager am = context == null ? null
                    : (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(info);
                system = " sysAvail=" + (info.availMem / (1024 * 1024)) + "MB lowMem=" + info.lowMemory;
            }
            return "heap=" + usedMb + "/" + maxMb + "MB" + system;
        } catch (Throwable t) {
            return "mem=?";
        }
    }

    private static String stackOf(Thread thread, int maxFrames) {
        StringBuilder sb = new StringBuilder();
        StackTraceElement[] frames = thread.getStackTrace();
        for (int i = 0; i < frames.length && i < maxFrames; i++) {
            sb.append("    at ").append(frames[i]).append('\n');
        }
        if (frames.length > maxFrames) {
            sb.append("    ... ").append(frames.length - maxFrames).append(" more frames\n");
        }
        return sb.toString();
    }

    private static String stackTraceOf(Throwable error) {
        StringWriter sw = new StringWriter();
        error.printStackTrace(new PrintWriter(sw));
        String text = sw.toString();
        return text.length() > MAX_TRACE_CHARS ? text.substring(0, MAX_TRACE_CHARS) + "\n    ...(cut)" : text;
    }

    private static File traceFile() {
        Context context = BlackBoxCore.getContext();
        if (context == null) {
            return null;
        }
        return new File(context.getFilesDir(), FILE_NAME);
    }

    private static void write(String tag, String message, Throwable error) {
        try {
            File file = traceFile();
            if (file == null) {
                return;
            }
            String time = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(new Date());
            StringBuilder line = new StringBuilder();
            line.append(time).append(" [").append(Process.myPid()).append('/')
                    .append(Thread.currentThread().getName()).append("] ")
                    .append(tag).append(": ").append(message).append('\n');
            if (error != null) {
                line.append(stackTraceOf(error)).append('\n');
            }
            synchronized (LOCK) {
                trimIfNeeded(file);
                try (FileOutputStream out = new FileOutputStream(file, true)) {
                    out.write(line.toString().getBytes("UTF-8"));
                    if ("CRASH".equals(tag)) {
                        out.getFD().sync();
                    }
                }
            }
        } catch (Throwable ignored) {
            // tracing must never take the app down
        }
    }

    private static void trimIfNeeded(File file) {
        try {
            if (file.length() <= MAX_BYTES) {
                return;
            }
            byte[] keep = new byte[(int) KEEP_BYTES];
            try (FileInputStream in = new FileInputStream(file)) {
                long skip = file.length() - KEEP_BYTES;
                while (skip > 0) {
                    long skipped = in.skip(skip);
                    if (skipped <= 0) {
                        break;
                    }
                    skip -= skipped;
                }
                int read = in.read(keep);
                try (FileOutputStream out = new FileOutputStream(file, false)) {
                    if (read > 0) {
                        out.write(keep, 0, read);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
