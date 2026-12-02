package top.niunaijun.blackbox.display;

import android.content.res.AssetManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.util.DisplayMetrics;

import top.niunaijun.blackbox.app.GuestSafeMode;

/**
 * Resources for a clone that runs on the handset display.
 *
 * Android's own layout code (TypedArray, LayoutInflater, ViewConfiguration, androidx...) keeps seeing
 * the REAL metrics, so the UI keeps its natural size and shape. Code that belongs to the cloned app is
 * given the screen tuple generated for the clone: pixel width/height, densityDpi, xdpi/ydpi and the
 * matching dp sizes. The float density/scaledDensity stay real, because apps use them to convert dp
 * to pixels and changing them would change how the app draws.
 */
final class ProfileResources extends Resources {

    private static final String[] FRAMEWORK_PREFIXES = {
            "android.", "androidx.", "java.", "javax.", "dalvik.", "libcore.", "sun.",
            "com.android.", "com.google.android.material.", "kotlin.", "kotlinx.",
            "top.niunaijun.", "black.", "com.ovelin."
    };

    private final int profileWidthPx;
    private final int profileHeightPx;
    private final int profileDensityDpi;

    @SuppressWarnings("deprecation")
    ProfileResources(AssetManager assets, DisplayMetrics metrics, Configuration configuration,
                     int profileWidthPx, int profileHeightPx, int profileDensityDpi) {
        super(assets, metrics, configuration);
        this.profileWidthPx = profileWidthPx;
        this.profileHeightPx = profileHeightPx;
        this.profileDensityDpi = profileDensityDpi;
    }

    /** True when the direct caller of getDisplayMetrics()/getConfiguration() is the cloned app itself. */
    private static boolean calledFromAppCode() {
        if (GuestSafeMode.isEnabled()) return false;
        StackTraceElement[] stack = new Throwable().getStackTrace();
        // [0] calledFromAppCode, [1] the overridden getter, [2] its caller
        if (stack.length < 3) return false;
        String caller = stack[2].getClassName();
        for (String prefix : FRAMEWORK_PREFIXES) {
            if (caller.startsWith(prefix)) return false;
        }
        return true;
    }

    /** Profile size oriented like the real window, so portrait stays portrait. */
    private int orientedWidth(boolean realLandscape) {
        return (profileWidthPx > profileHeightPx) == realLandscape ? profileWidthPx : profileHeightPx;
    }

    private int orientedHeight(boolean realLandscape) {
        return (profileWidthPx > profileHeightPx) == realLandscape ? profileHeightPx : profileWidthPx;
    }

    @Override
    public DisplayMetrics getDisplayMetrics() {
        DisplayMetrics real = super.getDisplayMetrics();
        if (!calledFromAppCode()) return real;
        boolean realLandscape = real.widthPixels > real.heightPixels;
        DisplayMetrics reported = new DisplayMetrics();
        reported.setTo(real);
        reported.widthPixels = orientedWidth(realLandscape);
        reported.heightPixels = orientedHeight(realLandscape);
        reported.densityDpi = profileDensityDpi;
        reported.xdpi = profileDensityDpi;
        reported.ydpi = profileDensityDpi;
        return reported;
    }

    @Override
    public Configuration getConfiguration() {
        Configuration real = super.getConfiguration();
        if (!calledFromAppCode()) return real;
        boolean realLandscape = real.orientation == Configuration.ORIENTATION_LANDSCAPE;
        int widthDp = Math.round(orientedWidth(realLandscape) * 160f / profileDensityDpi);
        int heightDp = Math.round(orientedHeight(realLandscape) * 160f / profileDensityDpi);
        Configuration reported = new Configuration(real);
        reported.densityDpi = profileDensityDpi;
        reported.screenWidthDp = widthDp;
        reported.screenHeightDp = heightDp;
        reported.smallestScreenWidthDp = Math.min(widthDp, heightDp);
        return reported;
    }

    /**
     * Apps often read the configuration, edit it (for example the locale) and hand it back. Those
     * copies carry generated values, which must never reach the real layout metrics.
     */
    @Override
    @SuppressWarnings("deprecation")
    public void updateConfiguration(Configuration config, DisplayMetrics metrics) {
        if (config != null) {
            Configuration real = super.getConfiguration();
            config.densityDpi = real.densityDpi;
            config.screenWidthDp = real.screenWidthDp;
            config.screenHeightDp = real.screenHeightDp;
            config.smallestScreenWidthDp = real.smallestScreenWidthDp;
        }
        super.updateConfiguration(config, null);
    }
}
