package top.niunaijun.blackbox.app;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Tells the trace whether a cloned Activity actually drew something. It writes one of:
 *   frame: FIRST_FRAME ...     the window drew its first frame
 *   frame: CONTENT sample ...  how much of that frame is not black (diagnostic only)
 *   frame: NO_FIRST_FRAME ...  nothing was drawn 10 s after resume (black screen or hang)
 * Everything is wrapped so that probing can never affect the clone.
 */
final class FrameProbe {
    private static final long NO_FRAME_AFTER_MS = 10000L;
    private static final long SAMPLE_DELAY_MS = 1500L;
    private static final Set<Object> PROBED = Collections.synchronizedSet(
            Collections.newSetFromMap(new WeakHashMap<Object, Boolean>()));
    private static volatile boolean sContentSampled;

    private FrameProbe() {
    }

    static void attach(final Activity activity) {
        try {
            if (activity == null || !PROBED.add(activity)) return;
            final View decor = activity.getWindow().getDecorView();
            final String name = activity.getClass().getName();
            final long resumedAt = SystemClock.elapsedRealtime();
            final boolean[] drawn = new boolean[1];
            final Handler main = new Handler(Looper.getMainLooper());
            final ViewTreeObserver.OnDrawListener[] holder = new ViewTreeObserver.OnDrawListener[1];
            holder[0] = new ViewTreeObserver.OnDrawListener() {
                @Override
                public void onDraw() {
                    if (drawn[0]) return;
                    drawn[0] = true;
                    GuestTrace.log("frame", "FIRST_FRAME " + name + " "
                            + (SystemClock.elapsedRealtime() - resumedAt) + " ms after resume, window="
                            + decor.getWidth() + "x" + decor.getHeight());
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                ViewTreeObserver observer = decor.getViewTreeObserver();
                                if (observer.isAlive()) observer.removeOnDrawListener(holder[0]);
                            } catch (Throwable ignored) {
                            }
                        }
                    });
                    main.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            sampleContent(decor, name);
                        }
                    }, SAMPLE_DELAY_MS);
                }
            };
            decor.getViewTreeObserver().addOnDrawListener(holder[0]);
            // The view may never attach (that is exactly the black-screen case), so use a plain Handler.
            main.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (drawn[0]) return;
                    GuestTrace.log("frame", "NO_FIRST_FRAME " + name + " " + NO_FRAME_AFTER_MS
                            + " ms after resume: black screen or hang suspected. attached="
                            + decor.isAttachedToWindow() + " windowVisibility=" + decor.getWindowVisibility()
                            + " visibility=" + decor.getVisibility() + " finishing=" + activity.isFinishing());
                }
            }, NO_FRAME_AFTER_MS);
        } catch (Throwable error) {
            GuestTrace.log("frame", "probe unavailable", error);
        }
    }

    private static void sampleContent(View decor, String name) {
        if (sContentSampled) return;
        sContentSampled = true;
        try {
            int width = decor.getWidth();
            int height = decor.getHeight();
            if (width <= 0 || height <= 0) {
                GuestTrace.log("frame", "CONTENT sample skipped: window size " + width + "x" + height);
                return;
            }
            final int sampleW = 48;
            final int sampleH = 48;
            Bitmap bitmap = Bitmap.createBitmap(sampleW, sampleH, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            canvas.scale(sampleW / (float) width, sampleH / (float) height);
            decor.draw(canvas);
            int[] pixels = new int[sampleW * sampleH];
            bitmap.getPixels(pixels, 0, sampleW, 0, 0, sampleW, sampleH);
            int lit = 0;
            for (int pixel : pixels) {
                int r = (pixel >> 16) & 0xFF;
                int g = (pixel >> 8) & 0xFF;
                int b = pixel & 0xFF;
                if (r + g + b > 60) lit++;
            }
            bitmap.recycle();
            GuestTrace.log("frame", "CONTENT sample " + name + ": " + (lit * 100 / pixels.length)
                    + "% non-black pixels (video, WebView and SurfaceView content can read as black here)");
        } catch (Throwable error) {
            GuestTrace.log("frame", "CONTENT sample failed: " + error);
        }
    }
}
