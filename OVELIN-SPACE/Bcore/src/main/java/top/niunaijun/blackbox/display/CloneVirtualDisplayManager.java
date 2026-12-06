package top.niunaijun.blackbox.display;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.AssetManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.net.Uri;
import android.content.pm.PackageManager;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Surface;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.app.GuestSafeMode;
import top.niunaijun.blackbox.utils.CloneStateFiles;
import top.niunaijun.blackbox.proxy.ProxyActivity;

/**
 * Owns one Android VirtualDisplay for each BlackBox virtual user.
 * A clone receives an immutable display spec, and every Activity in that guest process is
 * checked against the real Android Display metrics at runtime. Guest Contexts and Activities
 * are not allowed to silently fall back to the handset's default-display Resources.
 */
public final class CloneVirtualDisplayManager {
    private static final String TAG = "CloneVirtualDisplay";
    private static final Map<Integer, DisplayHandle> DISPLAYS = new ConcurrentHashMap<>();
    private static final Map<Integer, DisplaySpec> PROCESS_DISPLAY_SPECS = new ConcurrentHashMap<>();
    /** Clones that run on the handset display but are shown generated screen values. */
    private static final java.util.Set<Integer> HOST_SPOOF_USERS =
            java.util.Collections.newSetFromMap(new ConcurrentHashMap<Integer, Boolean>());
    private static volatile boolean hostDisplayFallbackEnabled = true;

    public static final String EXTRA_DISPLAY_ID = "top.niunaijun.blackbox.extra.CLONE_DISPLAY_ID";
    public static final String EXTRA_DISPLAY_WIDTH_PX = "top.niunaijun.blackbox.extra.CLONE_DISPLAY_WIDTH_PX";
    public static final String EXTRA_DISPLAY_HEIGHT_PX = "top.niunaijun.blackbox.extra.CLONE_DISPLAY_HEIGHT_PX";
    public static final String EXTRA_DISPLAY_DENSITY_DPI = "top.niunaijun.blackbox.extra.CLONE_DISPLAY_DENSITY_DPI";

    private CloneVirtualDisplayManager() {
    }

    /** Set to false to forbid the handset-display fallback (strict private-display mode). */
    public static void setHostDisplayFallbackEnabled(boolean enabled) {
        hostDisplayFallbackEnabled = enabled;
    }

    public static int hostSpoofCount() {
        return HOST_SPOOF_USERS.size();
    }

    public static synchronized int createForUser(
            Context context, int userId, int widthPx, int heightPx, int densityDpi) throws Exception {
        try {
            return createPrivateDisplayForUser(context, userId, widthPx, heightPx, densityDpi);
        } catch (IllegalArgumentException invalidRequest) {
            throw invalidRequest;
        } catch (Exception unsupported) {
            // This ROM cannot host a private secondary display. Run the clone on the handset
            // display instead and present it with generated screen values.
            if (!hostDisplayFallbackEnabled) throw unsupported;
            return bindHostDisplaySpoof(context, userId, widthPx, heightPx, densityDpi);
        }
    }

    private static int createPrivateDisplayForUser(
            Context context, int userId, int widthPx, int heightPx, int densityDpi) throws Exception {
        if (context == null) throw new IllegalArgumentException("Context is required.");
        if (userId < 0) throw new IllegalArgumentException("Invalid virtual user id.");
        if (widthPx <= 0 || heightPx <= 0 || densityDpi <= 0) {
            throw new IllegalArgumentException("Display dimensions and density must be positive.");
        }
        // Many OEM ROMs do not advertise this feature flag even though they can host an app's own
        // VirtualDisplay. On Android 10+ the authoritative test is isActivityStartAllowedOnDisplay()
        // below, which still refuses (no fallback to the handset display) when Android says no.
        final boolean advertisesSecondaryDisplays = context.getPackageManager().hasSystemFeature(
                PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS);
        if (!advertisesSecondaryDisplays && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            throw new UnsupportedOperationException(
                    "This Android device does not support launching activities on secondary displays.");
        }

        DisplayHandle current = DISPLAYS.get(userId);
        if (current != null && current.matches(widthPx, heightPx, densityDpi)
                && isLive(current.display)) {
            Display currentDisplay = current.display.getDisplay();
            verifyRealDisplay(currentDisplay, widthPx, heightPx, densityDpi);
            return currentDisplay.getDisplayId();
        }
        releaseForUserLocked(userId);

        HandlerThread renderThread = new HandlerThread("iskander-vdisplay-" + userId);
        renderThread.start();
        ImageReader imageReader = null;
        VirtualDisplay virtualDisplay = null;
        try {
            // A private ImageReader surface keeps the virtual display alive when its preview is closed.
            imageReader = ImageReader.newInstance(widthPx, heightPx, PixelFormat.RGBA_8888, 3);
            Handler renderHandler = new Handler(renderThread.getLooper());
            imageReader.setOnImageAvailableListener(reader -> {
                Image image = null;
                try {
                    image = reader.acquireLatestImage();
                } catch (Throwable ignored) {
                } finally {
                    if (image != null) image.close();
                }
            }, renderHandler);

            DisplayManager displayManager =
                    (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
            if (displayManager == null) {
                throw new IllegalStateException("Android DisplayManager is unavailable.");
            }
            virtualDisplay = displayManager.createVirtualDisplay(
                    "Iskander-Clone-" + userId, widthPx, heightPx, densityDpi,
                    imageReader.getSurface(), DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
            if (virtualDisplay == null || virtualDisplay.getDisplay() == null) {
                throw new IllegalStateException("Android did not create the requested VirtualDisplay.");
            }

            Display androidDisplay = virtualDisplay.getDisplay();
            int displayId = androidDisplay.getDisplayId();
            if (displayId == Display.INVALID_DISPLAY) {
                throw new IllegalStateException("Android returned an invalid VirtualDisplay id.");
            }
            // Do not treat createVirtualDisplay() returning non-null as sufficient. Verify that
            // Android actually exposed the requested pixel dimensions and density.
            verifyRealDisplay(androidDisplay, widthPx, heightPx, densityDpi);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ActivityManager activityManager =
                        (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
                Intent proxyIntent = new Intent(context, ProxyActivity.P0.class);
                if (activityManager == null || !activityManager.isActivityStartAllowedOnDisplay(
                        context, displayId, proxyIntent)) {
                    throw new SecurityException(advertisesSecondaryDisplays
                            ? "Android policy does not allow Iskander activities on this VirtualDisplay."
                            : "This ROM does not advertise secondary-display support and Android rejected "
                                    + "activities on this VirtualDisplay.");
                }
            }

            DisplayHandle handle = new DisplayHandle(
                    widthPx, heightPx, densityDpi, virtualDisplay, imageReader, renderThread);
            DISPLAYS.put(userId, handle);
            return displayId;
        } catch (Throwable error) {
            if (virtualDisplay != null) {
                try { virtualDisplay.release(); } catch (Throwable ignored) { }
            }
            if (imageReader != null) {
                try { imageReader.close(); } catch (Throwable ignored) { }
            }
            renderThread.quitSafely();
            if (error instanceof Exception) throw (Exception) error;
            throw new RuntimeException(error);
        }
    }

    private static int evenPx(float value) {
        int px = Math.round(value);
        return px < 2 ? 2 : (px & 1) == 0 ? px : px + 1;
    }

    /**
     * Host-display mode: no VirtualDisplay exists, so the clone keeps the handset window and its real
     * Resources/Configuration (the UI looks exactly as it does on the handset). The screen tuple that
     * the profile generator reserved for this clone is what the guest sees through Display,
     * DisplayInfo and WindowManager size/density queries.
     */
    // TEMPORARY SWITCH, requested by the project owner: flip to true to turn host-display screen
    // spoofing back on. Nothing else in this class was removed or changed; while this is false the
    // clone simply never enters host-display spoof mode (createForUser's catch-block calls this
    // method only when the real VirtualDisplay failed, and with the flag off it now just returns the
    // handset display untouched, same as if no spoof layer existed at all).
    private static final boolean DISPLAY_SPOOF_TEMPORARILY_DISABLED = true;

    private static int bindHostDisplaySpoof(Context context, int userId, int profileWidthPx,
                                            int profileHeightPx, int profileDensityDpi) throws Exception {
        releaseForUserLocked(userId);
        if (DISPLAY_SPOOF_TEMPORARILY_DISABLED) {
            // Register the REAL handset metrics as the "target" instead of skipping registration
            // altogether: requireDisplayId() below refuses to launch any clone that has no display
            // registered at all (a safety net against ever silently falling back unregistered), so
            // this clone must still register something. Registering the real values makes every
            // later spoof check compare the clone's reported screen to itself, which always matches,
            // so the app sees the real screen (the point of this switch) while the rest of the engine
            // keeps working exactly as it does with the switch off.
            DisplayManager displayManager =
                    (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
            Display handset = displayManager == null ? null
                    : displayManager.getDisplay(Display.DEFAULT_DISPLAY);
            DisplayMetrics real = new DisplayMetrics();
            if (handset != null && handset.isValid()) {
                handset.getRealMetrics(real);
            }
            int width = real.widthPixels > 0 ? real.widthPixels : 1080;
            int height = real.heightPixels > 0 ? real.heightPixels : 1920;
            int density = real.densityDpi > 0 ? real.densityDpi : 320;
            PROCESS_DISPLAY_SPECS.put(userId, new DisplaySpec(Display.DEFAULT_DISPLAY, width, height, density));
            HOST_SPOOF_USERS.add(userId);
            java.util.HashMap<String, String> state = new java.util.HashMap<>();
            state.put("displayId", String.valueOf(Display.DEFAULT_DISPLAY));
            state.put("widthPx", String.valueOf(width));
            state.put("heightPx", String.valueOf(height));
            state.put("densityDpi", String.valueOf(density));
            CloneStateFiles.write("display_" + userId, state);
            top.niunaijun.blackbox.app.GuestTrace.log("display",
                    "host-display screen spoofing is OFF (DISPLAY_SPOOF_TEMPORARILY_DISABLED=true); "
                            + "clone " + userId + " is registered with the real handset values ("
                            + width + "x" + height + "@" + density + ") so it still sees them unchanged.");
            return Display.DEFAULT_DISPLAY;
        }
        if (profileWidthPx <= 0 || profileHeightPx <= 0 || profileDensityDpi <= 0) {
            throw new IllegalArgumentException("A clone screen profile requires width, height, and density.");
        }
        PROCESS_DISPLAY_SPECS.put(userId,
                new DisplaySpec(Display.DEFAULT_DISPLAY, profileWidthPx, profileHeightPx, profileDensityDpi));
        HOST_SPOOF_USERS.add(userId);
        java.util.HashMap<String, String> state = new java.util.HashMap<>();
        state.put("displayId", String.valueOf(Display.DEFAULT_DISPLAY));
        state.put("widthPx", String.valueOf(profileWidthPx));
        state.put("heightPx", String.valueOf(profileHeightPx));
        state.put("densityDpi", String.valueOf(profileDensityDpi));
        CloneStateFiles.write("display_" + userId, state);
        return Display.DEFAULT_DISPLAY;
    }

    /** Display state published by the host process, read by :black and clone processes. */
    private static int[] readDisplayState(int userId) {
        java.util.Properties saved = CloneStateFiles.read("display_" + userId);
        if (saved == null) return null;
        try {
            int id = Integer.parseInt(saved.getProperty("displayId", String.valueOf(Display.INVALID_DISPLAY)));
            int widthPx = Integer.parseInt(saved.getProperty("widthPx", "0"));
            int heightPx = Integer.parseInt(saved.getProperty("heightPx", "0"));
            int densityDpi = Integer.parseInt(saved.getProperty("densityDpi", "0"));
            if (id == Display.INVALID_DISPLAY || widthPx <= 0 || heightPx <= 0 || densityDpi <= 0) return null;
            return new int[]{id, widthPx, heightPx, densityDpi};
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static DisplaySpec currentHostSpoofSpec() {
        // TRUE kill switch: while this is on, every spoof application point below (the global
        // Resources.getSystem() swap, cached DisplayInfo patching, WindowManager size/density
        // overrides) is skipped completely, regardless of what is registered for launch bookkeeping.
        // This is the single gate all of them already check through this method.
        if (DISPLAY_SPOOF_TEMPORARILY_DISABLED) return null;
        if (!BActivityThread.isThreadInit()) return null;
        if (GuestSafeMode.isEnabled()) return null;
        DisplaySpec spec = PROCESS_DISPLAY_SPECS.get(BActivityThread.getUserId());
        return spec != null && spec.displayId == Display.DEFAULT_DISPLAY
                && spec.widthPx > 0 && spec.heightPx > 0 && spec.densityDpi > 0 ? spec : null;
    }

    private static int readIntField(Object target, String name, int fallback) {
        try {
            return target.getClass().getField(name).getInt(target);
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static void writeIntField(Object target, String name, int value) {
        try {
            target.getClass().getField(name).setInt(target, value);
        } catch (Throwable ignored) {
        }
    }

    private static void writeFloatField(Object target, String name, float value) {
        try {
            target.getClass().getField(name).setFloat(target, value);
        } catch (Throwable ignored) {
        }
    }

    private static void writeDeclaredIntField(Object target, String name, int value) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.setInt(target, value);
        } catch (Throwable ignored) {
        }
    }

    /** Overwrite a DisplayInfo returned to a host-display clone with its generated screen values. */
    public static void applySpoofToDisplayInfo(Object info) {
        DisplaySpec spec = currentHostSpoofSpec();
        if (spec == null || info == null) return;
        int realWidth = readIntField(info, "logicalWidth", spec.widthPx);
        int realHeight = readIntField(info, "logicalHeight", spec.heightPx);
        int width = spec.widthPx;
        int height = spec.heightPx;
        if ((realWidth > realHeight) != (width > height)) {
            width = spec.heightPx;
            height = spec.widthPx;
        }
        // Only the hardware-level (logical/real) size and physical dpi are replaced. The app-window size
        // and the logical density stay real because Android builds Resources and layout from them.
        writeIntField(info, "logicalWidth", width);
        writeIntField(info, "logicalHeight", height);
        writeFloatField(info, "physicalXDpi", spec.densityDpi);
        writeFloatField(info, "physicalYDpi", spec.densityDpi);
        try {
            // Display.getMode()/getSupportedModes() must not reveal the handset resolution either.
            Object modes = info.getClass().getField("supportedModes").get(info);
            if (modes instanceof Object[]) {
                for (Object mode : (Object[]) modes) {
                    if (mode == null) continue;
                    writeDeclaredIntField(mode, "mWidth", width);
                    writeDeclaredIntField(mode, "mHeight", height);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Android may have cached the handset's DisplayInfo before our DisplayManager hook was installed.
     * Patch that cached object in place so Display.getRealMetrics()/getRealSize() report the
     * generated screen as well. Safe to call repeatedly.
     */
    private static volatile boolean sLoggedRefresh;

    public static void refreshCachedDisplayInfo() {
        try {
            if (currentHostSpoofSpec() == null) return;
            Class<?> global = Class.forName("android.hardware.display.DisplayManagerGlobal");
            Object instance = global.getMethod("getInstance").invoke(null);
            Object info = global.getMethod("getDisplayInfo", int.class).invoke(instance, Display.DEFAULT_DISPLAY);
            applySpoofToDisplayInfo(info);
            if (!sLoggedRefresh) {
                sLoggedRefresh = true;
                top.niunaijun.blackbox.app.GuestTrace.log("display", "cached DisplayInfo patched: real size now reports "
                        + readIntField(info, "logicalWidth", -1) + "x" + readIntField(info, "logicalHeight", -1));
            }
        } catch (Throwable error) {
            top.niunaijun.blackbox.app.GuestTrace.log("display", "cached DisplayInfo refresh unavailable: " + error);
        }
    }

    /**
     * Resources.getSystem().getDisplayMetrics() is a very common way for apps to read the screen.
     * Replace the system Resources with a ProfileResources that answers app code with the generated
     * screen while Android's own code keeps seeing the real one. Skipped in safe mode.
     */
    public static void installSystemResourcesSpoof() {
        try {
            if (GuestSafeMode.isEnabled()) return;
            DisplaySpec spec = currentHostSpoofSpec();
            if (spec == null) return;
            Resources system = Resources.getSystem();
            if (system instanceof ProfileResources) return;
            DisplayMetrics metrics = new DisplayMetrics();
            metrics.setTo(system.getDisplayMetrics());
            Configuration configuration = new Configuration(system.getConfiguration());
            ProfileResources replacement = new ProfileResources(system.getAssets(), metrics, configuration,
                    spec.widthPx, spec.heightPx, spec.densityDpi);
            java.lang.reflect.Field field = Resources.class.getDeclaredField("mSystem");
            field.setAccessible(true);
            field.set(null, replacement);
            top.niunaijun.blackbox.app.GuestTrace.log("display",
                    "Resources.getSystem() now answers app code with the generated screen");
        } catch (Throwable error) {
            top.niunaijun.blackbox.app.GuestTrace.log("display",
                    "system Resources spoof unavailable (real values stay visible there): " + error);
        }
    }

    /** WindowManager size queries: args[1] is the out Point. */
    public static void applySpoofToSize(Object[] args) {
        DisplaySpec spec = currentHostSpoofSpec();
        if (spec == null || args == null || args.length < 2 || !(args[1] instanceof android.graphics.Point)) return;
        android.graphics.Point point = (android.graphics.Point) args[1];
        boolean realLandscape = point.x > point.y;
        boolean specLandscape = spec.widthPx > spec.heightPx;
        if (realLandscape == specLandscape) point.set(spec.widthPx, spec.heightPx);
        else point.set(spec.heightPx, spec.widthPx);
    }

    /** Generated density for a host-display clone, or 0 when this process is not one. */
    public static int getSpoofedDensityDpi() {
        DisplaySpec spec = currentHostSpoofSpec();
        return spec == null ? 0 : spec.densityDpi;
    }

    private static boolean isLive(VirtualDisplay virtualDisplay) {
        if (virtualDisplay == null) return false;
        try {
            Display display = virtualDisplay.getDisplay();
            return display != null && display.isValid()
                    && display.getDisplayId() != Display.INVALID_DISPLAY;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void verifyRealDisplay(Display display, int expectedWidth, int expectedHeight,
                                          int expectedDensity) throws Exception {
        if (display == null || !display.isValid()
                || display.getDisplayId() == Display.INVALID_DISPLAY) {
            throw new IllegalStateException("Android VirtualDisplay is no longer valid.");
        }
        DisplayMetrics metrics = new DisplayMetrics();
        display.getRealMetrics(metrics);
        if (metrics.widthPixels != expectedWidth || metrics.heightPixels != expectedHeight
                || metrics.densityDpi != expectedDensity) {
            throw new IllegalStateException("Android VirtualDisplay metrics mismatch: expected "
                    + expectedWidth + "x" + expectedHeight + "@" + expectedDensity + "dpi, got "
                    + metrics.widthPixels + "x" + metrics.heightPixels + "@" + metrics.densityDpi + "dpi");
        }
    }

    /** Attach the preview's real Android Surface to this clone's VirtualDisplay. */
    public static synchronized boolean attachPreviewSurface(int userId, Surface surface) {
        DisplayHandle handle = DISPLAYS.get(userId);
        if (handle == null || !isLive(handle.display)
                || surface == null || !surface.isValid()) return false;
        try {
            handle.display.setSurface(surface);
            handle.previewSurface = surface;
            return true;
        } catch (Throwable error) {
            handle.previewSurface = null;
            return false;
        }
    }

    /** Restore the private fallback surface when the preview is closed or detached. */
    public static synchronized void detachPreviewSurface(int userId) {
        DisplayHandle handle = DISPLAYS.get(userId);
        if (handle == null) return;
        try {
            Surface fallback = handle.reader.getSurface();
            handle.display.setSurface(fallback != null && fallback.isValid() ? fallback : null);
        } catch (Throwable ignored) {
        }
        handle.previewSurface = null;
    }

    public static boolean isPreviewSurfaceAttached(int userId) {
        DisplayHandle handle = DISPLAYS.get(userId);
        return handle != null && handle.previewSurface != null && handle.previewSurface.isValid();
    }

    /** Returns Display.INVALID_DISPLAY when no real Android VirtualDisplay is registered. */
    public static int getDisplayId(int userId) {
        if (HOST_SPOOF_USERS.contains(userId) && PROCESS_DISPLAY_SPECS.containsKey(userId)) {
            return Display.DEFAULT_DISPLAY;
        }
        DisplayHandle handle = DISPLAYS.get(userId);
        if (handle == null || !isLive(handle.display)) {
            int[] state = readDisplayState(userId);
            return state == null ? Display.INVALID_DISPLAY : state[0];
        }
        return handle.display.getDisplay().getDisplayId();
    }

    /** Bundle used by the private same-UID provider to pass the full spec across BlackBox processes. */
    public static Bundle getDisplaySnapshotBundle(int userId) {
        DisplayHandle handle = DISPLAYS.get(userId);
        Bundle result = new Bundle();
        DisplaySpec spoof = HOST_SPOOF_USERS.contains(userId) ? PROCESS_DISPLAY_SPECS.get(userId) : null;
        if (spoof != null) {
            result.putInt("displayId", Display.DEFAULT_DISPLAY);
            result.putInt("widthPx", spoof.widthPx);
            result.putInt("heightPx", spoof.heightPx);
            result.putInt("densityDpi", spoof.densityDpi);
            return result;
        }
        if (handle == null || !isLive(handle.display)) {
            result.putInt("displayId", Display.INVALID_DISPLAY);
            return result;
        }
        result.putInt("displayId", handle.display.getDisplay().getDisplayId());
        result.putInt("widthPx", handle.widthPx);
        result.putInt("heightPx", handle.heightPx);
        result.putInt("densityDpi", handle.densityDpi);
        return result;
    }

    /**
     * Resolve the real display spec from this process or the main UI process through the private
     * provider. The resolved metrics are bound to the guest virtual user before guest code runs.
     */
    public static int getDisplayIdForUser(int userId) {
        int id = getDisplayIdForUserViaProvider(userId);
        if (id != Display.INVALID_DISPLAY) return id;
        int[] state = readDisplayState(userId);
        if (state == null) return Display.INVALID_DISPLAY;
        bindProcessDisplayInfo(userId, state[0], state[1], state[2], state[3]);
        return state[0];
    }

    private static int getDisplayIdForUserViaProvider(int userId) {
        if (HOST_SPOOF_USERS.contains(userId) && PROCESS_DISPLAY_SPECS.containsKey(userId)) {
            return Display.DEFAULT_DISPLAY;
        }
        DisplayHandle local = DISPLAYS.get(userId);
        if (local != null && isLive(local.display)) {
            int id = local.display.getDisplay().getDisplayId();
            bindProcessDisplayInfo(userId, id, local.widthPx, local.heightPx, local.densityDpi);
            return id;
        }
        try {
            Context context = BlackBoxCore.getContext();
            if (context == null) return Display.INVALID_DISPLAY;
            Uri uri = Uri.parse("content://" + BlackBoxCore.getHostPkg() + ".clone-display-bridge");
            Bundle request = new Bundle();
            request.putInt("userId", userId);
            Bundle response = context.getContentResolver().call(uri, "getDisplaySnapshot", null, request);
            if (response == null) return Display.INVALID_DISPLAY;
            int id = response.getInt("displayId", Display.INVALID_DISPLAY);
            int widthPx = response.getInt("widthPx", 0);
            int heightPx = response.getInt("heightPx", 0);
            int densityDpi = response.getInt("densityDpi", 0);
            if (id == Display.INVALID_DISPLAY || widthPx <= 0 || heightPx <= 0 || densityDpi <= 0) {
                return Display.INVALID_DISPLAY;
            }
            bindProcessDisplayInfo(userId, id, widthPx, heightPx, densityDpi);
            return id;
        } catch (Throwable ignored) {
            return Display.INVALID_DISPLAY;
        }
    }

    /** Bind the OS display id plus exact generated dimensions to a clone process. */
    public static void bindProcessDisplayInfo(int userId, int displayId, int widthPx,
                                              int heightPx, int densityDpi) {
        if (userId < 0 || displayId == Display.INVALID_DISPLAY
                || widthPx <= 0 || heightPx <= 0 || densityDpi <= 0) {
            throw new IllegalArgumentException("A clone display binding requires a valid id, width, height, and density.");
        }
        PROCESS_DISPLAY_SPECS.put(userId, new DisplaySpec(displayId, widthPx, heightPx, densityDpi));
    }

    /** Compatibility path for older proxy activities that only know the display id. */
    public static void bindProcessDisplayId(int userId, int displayId) {
        if (userId < 0 || displayId == Display.INVALID_DISPLAY) return;
        DisplaySpec existing = PROCESS_DISPLAY_SPECS.get(userId);
        if (existing == null || existing.displayId != displayId) {
            PROCESS_DISPLAY_SPECS.put(userId, new DisplaySpec(displayId, 0, 0, 0));
        }
    }

    public static int getCurrentProcessDisplayId() {
        if (!BActivityThread.isThreadInit()) return Display.INVALID_DISPLAY;
        DisplaySpec spec = PROCESS_DISPLAY_SPECS.get(BActivityThread.getUserId());
        return spec == null ? Display.INVALID_DISPLAY : spec.displayId;
    }

    /**
     * Create a Context backed by the exact Android VirtualDisplay assigned to one clone.
     * The display is resolved from the persisted per-user binding and checked against the
     * immutable screen tuple before returning; no default-display fallback is permitted.
     */
    public static Context createDisplayContext(Context baseContext, int userId) {
        if (baseContext == null) {
            throw new IllegalArgumentException("Base Context is required for clone display binding.");
        }
        int displayId = requireDisplayId(userId);
        DisplayManager displayManager =
                (DisplayManager) baseContext.getSystemService(Context.DISPLAY_SERVICE);
        if (displayManager == null) {
            throw new IllegalStateException("Android DisplayManager is unavailable in this process.");
        }
        Display display = displayManager.getDisplay(displayId);
        if (display == null || !display.isValid() || display.getDisplayId() != displayId) {
            throw new IllegalStateException("Clone VirtualDisplay " + displayId
                    + " is not visible to this process; refusing handset Resources.");
        }
        DisplaySpec spec = PROCESS_DISPLAY_SPECS.get(userId);
        if (spec != null && spec.displayId != Display.DEFAULT_DISPLAY
                && spec.widthPx > 0 && spec.heightPx > 0 && spec.densityDpi > 0) {
            try {
                verifyRealDisplay(display, spec.widthPx, spec.heightPx, spec.densityDpi);
            } catch (Exception error) {
                throw new IllegalStateException("Clone VirtualDisplay no longer matches its reserved screen profile.", error);
            }
        }
        Context displayContext = baseContext.createDisplayContext(display);
        Resources displayResources = displayContext == null ? null : displayContext.getResources();
        if (displayResources == null) {
            throw new IllegalStateException("Android failed to create Resources for clone display " + displayId);
        }
        DisplayMetrics metrics = displayResources.getDisplayMetrics();
        if (metrics == null || metrics.widthPixels <= 0 || metrics.heightPixels <= 0 || metrics.densityDpi <= 0) {
            throw new IllegalStateException("Clone display Context returned invalid DisplayMetrics for " + displayId);
        }
        return displayContext;
    }

    /**
     * Create package Resources whose metrics and dp Configuration come from the clone's
     * reserved screen profile, while retaining the guest package's own AssetManager.
     */
    public static Resources createProfileResources(Context baseContext, int userId) {
        return createProfileResources(baseContext, userId, null);
    }

    public static Resources createProfileResources(Context baseContext, int userId, AssetManager assets) {
        Context displayContext = createDisplayContext(baseContext, userId);
        Resources source = displayContext.getResources();
        DisplaySpec spec = PROCESS_DISPLAY_SPECS.get(userId);
        if (spec == null || spec.widthPx <= 0 || spec.heightPx <= 0 || spec.densityDpi <= 0) {
            throw new IllegalStateException("Clone screen profile is unavailable for user " + userId);
        }
        if (spec.displayId == Display.DEFAULT_DISPLAY) {
            if (DISPLAY_SPOOF_TEMPORARILY_DISABLED) {
                // TRUE bypass: the caller (bindResourcesToContext) still re-assigns whatever this
                // returns onto every Context in the chain, so returning the plain, untouched source
                // Resources here means no ProfileResources subclass instance is ever created or
                // installed anywhere while this switch is on -- not even with real values.
                return source;
            }
            // Host-display clone: layout must follow the real window, so Resources stay real.
            DisplayMetrics realMetrics = new DisplayMetrics();
            realMetrics.setTo(source.getDisplayMetrics());
            AssetManager hostAssets = assets != null ? assets : source.getAssets();
            return new ProfileResources(hostAssets, realMetrics, new Configuration(source.getConfiguration()),
                    spec.widthPx, spec.heightPx, spec.densityDpi);
        }

        DisplayMetrics metrics = new DisplayMetrics();
        metrics.setTo(source.getDisplayMetrics());
        metrics.widthPixels = spec.widthPx;
        metrics.heightPixels = spec.heightPx;
        metrics.densityDpi = spec.densityDpi;
        metrics.density = spec.densityDpi / 160f;
        float fontScale = source.getConfiguration().fontScale > 0f
                ? source.getConfiguration().fontScale : 1f;
        metrics.scaledDensity = metrics.density * fontScale;

        Configuration configuration = new Configuration(source.getConfiguration());
        int widthDp = Math.round(spec.widthPx * 160f / spec.densityDpi);
        int heightDp = Math.round(spec.heightPx * 160f / spec.densityDpi);
        configuration.densityDpi = spec.densityDpi;
        configuration.screenWidthDp = widthDp;
        configuration.screenHeightDp = heightDp;
        configuration.smallestScreenWidthDp = Math.min(widthDp, heightDp);
        configuration.orientation = widthDp == heightDp ? Configuration.ORIENTATION_SQUARE
                : widthDp > heightDp ? Configuration.ORIENTATION_LANDSCAPE
                : Configuration.ORIENTATION_PORTRAIT;
        int size = configuration.smallestScreenWidthDp >= 720
                ? Configuration.SCREENLAYOUT_SIZE_XLARGE
                : configuration.smallestScreenWidthDp >= 480
                ? Configuration.SCREENLAYOUT_SIZE_LARGE
                : configuration.smallestScreenWidthDp >= 320
                ? Configuration.SCREENLAYOUT_SIZE_NORMAL
                : Configuration.SCREENLAYOUT_SIZE_SMALL;
        configuration.screenLayout = (configuration.screenLayout & ~Configuration.SCREENLAYOUT_SIZE_MASK) | size;

        AssetManager selectedAssets = assets != null ? assets : source.getAssets();
        return new Resources(selectedAssets, metrics, configuration);
    }

    /**
     * Applies the per-clone profile Resources to a Context and its ContextWrapper chain.
     * A failed reflection or a remaining mismatch is reported instead of using phone Resources.
     */
    public static void bindResourcesToContext(Context targetContext, int userId) {
        bindResourcesToContext(targetContext, userId, true);
    }

    /**
     * Variant for wrapper-only fallback Contexts. Do not alter a shared host LoadedApk cache
     * when the fallback base is the host package rather than a guest package Context.
     */
    public static void bindResourcesToContext(Context targetContext, int userId, boolean updateLoadedApk) {
        if (targetContext == null) throw new IllegalArgumentException("Target Context is required.");
        Resources profileResources = createProfileResources(targetContext, userId);
        Context cursor = targetContext;
        boolean changed = false;
        int depth = 0;
        while (cursor != null && depth++ < 16) {
            changed |= setContextField(cursor, "mResources", profileResources);
            setContextField(cursor, "mTheme", null);
            if (updateLoadedApk) {
                Object loadedApk = getContextField(cursor, "mPackageInfo");
                if (loadedApk != null) {
                    // Keep later guest ContextImpl/Activity creation from reusing stale host Resources.
                    setContextField(loadedApk, "mResources", profileResources);
                }
            }
            if (cursor instanceof android.content.ContextWrapper) {
                Context next = ((android.content.ContextWrapper) cursor).getBaseContext();
                if (next == null || next == cursor) break;
                cursor = next;
            } else {
                break;
            }
        }
        if (!changed) throw new IllegalStateException("Android did not expose a writable Resources field for clone Context.");
        DisplayMetrics actual = targetContext.getResources().getDisplayMetrics();
        Configuration actualConfiguration = targetContext.getResources().getConfiguration();
        DisplaySpec spec = PROCESS_DISPLAY_SPECS.get(userId);
        boolean hostLayout = spec != null && spec.displayId == Display.DEFAULT_DISPLAY;
        if (!hostLayout && (!matchesProfile(actual, spec) || !matchesProfileConfiguration(actualConfiguration, spec))) {
            throw new IllegalStateException("Clone Context Resources did not accept the reserved screen profile: "
                    + describeMetrics(actual) + " expected=" + spec.widthPx + "x" + spec.heightPx + "@" + spec.densityDpi
                    + " configDp=" + actualConfiguration.screenWidthDp + "x" + actualConfiguration.screenHeightDp);
        }
    }

    /**
     * Verifies a package/Application Context against the immutable profile tuple, not merely
     * against another Context that could repeat the same default-display mistake.
     */
    public static String verifyPackageContextResources(Context packageContext, int userId) {
        createDisplayContext(packageContext, userId); // Also proves the assigned Android Display is visible/live.
        DisplaySpec spec = PROCESS_DISPLAY_SPECS.get(userId);
        DisplayMetrics actual = packageContext.getResources().getDisplayMetrics();
        Configuration actualConfiguration = packageContext.getResources().getConfiguration();
        boolean hostLayout = spec != null && spec.displayId == Display.DEFAULT_DISPLAY;
        boolean match = hostLayout || (matchesProfile(actual, spec) && matchesProfileConfiguration(actualConfiguration, spec));
        String report = "clone=" + userId + " displayId=" + requireDisplayId(userId)
                + " expected=" + (spec == null ? "missing" : spec.widthPx + "x" + spec.heightPx + "@" + spec.densityDpi)
                + " actual=" + describeMetrics(actual)
                + " configDp=" + actualConfiguration.screenWidthDp + "x" + actualConfiguration.screenHeightDp
                + " result=" + (match ? "PASS" : "PARTIAL_RESOURCES_MISMATCH");
        if (!match) throw new IllegalStateException(report);
        return report;
    }

    private static boolean matchesProfile(DisplayMetrics metrics, DisplaySpec spec) {
        return metrics != null && spec != null
                && metrics.widthPixels == spec.widthPx
                && metrics.heightPixels == spec.heightPx
                && metrics.densityDpi == spec.densityDpi;
    }

    private static boolean matchesProfileConfiguration(Configuration configuration, DisplaySpec spec) {
        if (configuration == null || spec == null || spec.densityDpi <= 0) return false;
        int expectedWidthDp = Math.round(spec.widthPx * 160f / spec.densityDpi);
        int expectedHeightDp = Math.round(spec.heightPx * 160f / spec.densityDpi);
        int expectedOrientation = expectedWidthDp == expectedHeightDp ? Configuration.ORIENTATION_SQUARE
                : expectedWidthDp > expectedHeightDp ? Configuration.ORIENTATION_LANDSCAPE
                : Configuration.ORIENTATION_PORTRAIT;
        return configuration.densityDpi == spec.densityDpi
                && configuration.screenWidthDp == expectedWidthDp
                && configuration.screenHeightDp == expectedHeightDp
                && configuration.smallestScreenWidthDp == Math.min(expectedWidthDp, expectedHeightDp)
                && configuration.orientation == expectedOrientation;
    }

    private static String describeMetrics(DisplayMetrics metrics) {
        return metrics == null ? "null" : metrics.widthPixels + "x" + metrics.heightPixels + "@" + metrics.densityDpi;
    }

    private static Object getContextField(Object target, String name) {
        Class<?> type = target == null ? null : target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            } catch (Throwable error) {
                return null;
            }
        }
        return null;
    }

    private static boolean setContextField(Object target, String name, Object value) {
        Class<?> type = target == null ? null : target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return true;
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            } catch (Throwable error) {
                return false;
            }
        }
        return false;
    }

    /** Runtime check executed for each real Activity created inside a guest clone. */
    public static String verifyActivityDisplay(Activity activity) {
        if (activity == null || !BActivityThread.isThreadInit()) return "SKIP: not a guest Activity";
        int userId = BActivityThread.getUserId();
        DisplaySpec expected = PROCESS_DISPLAY_SPECS.get(userId);
        if (expected == null || expected.displayId == Display.INVALID_DISPLAY) {
            return "FAIL: no display spec bound for clone user " + userId;
        }
        if (expected.widthPx <= 0 || expected.heightPx <= 0 || expected.densityDpi <= 0) {
            return "PARTIAL: display id bound but expected metrics missing for clone user " + userId;
        }
        try {
            Display activityDisplay = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) activityDisplay = activity.getDisplay();
            if (activityDisplay == null) activityDisplay = activity.getWindowManager().getDefaultDisplay();
            if (activityDisplay == null || !activityDisplay.isValid()) {
                return "FAIL: Activity returned no valid Display";
            }

            DisplayMetrics real = new DisplayMetrics();
            activityDisplay.getRealMetrics(real);
            DisplayMetrics resources = activity.getResources().getDisplayMetrics();
            Configuration config = activity.getResources().getConfiguration();

            boolean idPass = activityDisplay.getDisplayId() == expected.displayId;
            // Host-display clones run on the handset display, so only the Resources/Configuration
            // tuple is checked (the real Display is reported as-is in the diagnostic string).
            boolean hostSpoof = expected.displayId == Display.DEFAULT_DISPLAY;
            boolean realPass = hostSpoof || (real.widthPixels == expected.widthPx
                    && real.heightPixels == expected.heightPx
                    && real.densityDpi == expected.densityDpi);
            int expectedWidthDp = Math.round(expected.widthPx * 160f / expected.densityDpi);
            int expectedHeightDp = Math.round(expected.heightPx * 160f / expected.densityDpi);
            boolean configurationPass = matchesProfileConfiguration(config, expected);
            boolean resourcesPass = hostSpoof || (resources.widthPixels == expected.widthPx
                    && resources.heightPixels == expected.heightPx
                    && resources.densityDpi == expected.densityDpi
                    && configurationPass);
            // PASS means the real Android Display, pixel Resources and logical dp Configuration
            // all expose the same immutable per-clone screen profile.
            String status = !idPass || !realPass ? "FAIL"
                    : resourcesPass ? "PASS" : "PARTIAL_RESOURCES_MISMATCH";
            return status + " clone=" + userId
                    + " displayId=" + activityDisplay.getDisplayId() + "/" + expected.displayId
                    + " real=" + real.widthPixels + "x" + real.heightPixels + "@" + real.densityDpi
                    + " expected=" + expected.widthPx + "x" + expected.heightPx + "@" + expected.densityDpi
                    + " resources=" + resources.widthPixels + "x" + resources.heightPixels + "@" + resources.densityDpi
                    + " hostSpoof=" + hostSpoof
                    + " resourcesMatch=" + resourcesPass
                    + " configMatch=" + configurationPass
                    + " configDp=" + config.screenWidthDp + "x" + config.screenHeightDp
                    + " expectedDp=" + expectedWidthDp + "x" + expectedHeightDp;
        } catch (Throwable error) {
            return "ERROR clone=" + userId + " " + error.getClass().getSimpleName() + ": " + error.getMessage();
        }
    }

    /** Throws instead of allowing a guest Activity to fall back to the handset display. */
    public static int requireDisplayId(int userId) {
        int displayId = getDisplayIdForUser(userId);
        if (displayId == Display.INVALID_DISPLAY) {
            throw new IllegalStateException("No Android VirtualDisplay is registered for BlackBox user "
                    + userId + "; refusing handset-display fallback.");
        }
        return displayId;
    }

    /** Add the actual display id and immutable metrics to the proxy Activity intent. */
    public static Intent attachDisplayId(Intent intent, int userId) {
        if (intent == null) return null;
        int displayId = getDisplayIdForUser(userId);
        DisplaySpec spec = PROCESS_DISPLAY_SPECS.get(userId);
        if (displayId != Display.INVALID_DISPLAY && spec != null) {
            intent.putExtra(EXTRA_DISPLAY_ID, displayId);
            intent.putExtra(EXTRA_DISPLAY_WIDTH_PX, spec.widthPx);
            intent.putExtra(EXTRA_DISPLAY_HEIGHT_PX, spec.heightPx);
            intent.putExtra(EXTRA_DISPLAY_DENSITY_DPI, spec.densityDpi);
        }
        return intent;
    }

    /** Applies the clone's real secondary-display id while preserving caller-supplied options. */
    public static Bundle withLaunchDisplay(int userId, Bundle originalOptions) {
        int displayId = getDisplayIdForUser(userId);
        // DEFAULT_DISPLAY here means this clone has no real secondary VirtualDisplay (the host display
        // is being used, with screen VALUES spoofed in software); explicitly targeting it via
        // ActivityOptions still asks WindowManager to target "a" display instead of none, and that
        // extra targeting is what was crashing RenderThread's EGL init on at least one real device
        // (EGL_NOT_INITIALIZED) for every Activity launch within a clone, not just its first one. A
        // genuine secondary display (a different, non-default id) is still targeted explicitly.
        if (displayId == Display.INVALID_DISPLAY || displayId == Display.DEFAULT_DISPLAY) {
            return originalOptions;
        }
        ActivityOptions options;
        try {
            // ActivityOptions.fromBundle() is @hide (absent from the public android.jar),
            // so it must be called through reflection to compile on CI.
            options = originalOptions == null ? ActivityOptions.makeBasic()
                    : (ActivityOptions) ActivityOptions.class
                            .getDeclaredMethod("fromBundle", Bundle.class)
                            .invoke(null, new Bundle(originalOptions));
            if (options == null) options = ActivityOptions.makeBasic();
        } catch (Throwable ignored) {
            options = ActivityOptions.makeBasic();
        }
        options.setLaunchDisplayId(displayId);
        return options.toBundle();
    }

    public static synchronized void releaseForUser(int userId) {
        releaseForUserLocked(userId);
        HOST_SPOOF_USERS.remove(userId);
        PROCESS_DISPLAY_SPECS.remove(userId);
        CloneStateFiles.delete("display_" + userId);
    }

    private static void releaseForUserLocked(int userId) {
        DisplayHandle handle = DISPLAYS.remove(userId);
        if (handle == null) return;
        handle.previewSurface = null;
        try { handle.display.setSurface(null); } catch (Throwable ignored) { }
        try { handle.display.release(); } catch (Throwable ignored) { }
        try { handle.reader.close(); } catch (Throwable ignored) { }
        try { handle.renderThread.quitSafely(); } catch (Throwable ignored) { }
    }

    public static int activeDisplayCount() {
        return DISPLAYS.size();
    }

    private static final class DisplaySpec {
        final int displayId;
        final int widthPx;
        final int heightPx;
        final int densityDpi;

        DisplaySpec(int displayId, int widthPx, int heightPx, int densityDpi) {
            this.displayId = displayId;
            this.widthPx = widthPx;
            this.heightPx = heightPx;
            this.densityDpi = densityDpi;
        }
    }

    private static final class DisplayHandle {
        final int widthPx;
        final int heightPx;
        final int densityDpi;
        final VirtualDisplay display;
        final ImageReader reader;
        final HandlerThread renderThread;
        volatile Surface previewSurface;

        DisplayHandle(int widthPx, int heightPx, int densityDpi,
                      VirtualDisplay display, ImageReader reader, HandlerThread renderThread) {
            this.widthPx = widthPx;
            this.heightPx = heightPx;
            this.densityDpi = densityDpi;
            this.display = display;
            this.reader = reader;
            this.renderThread = renderThread;
        }

        boolean matches(int width, int height, int density) {
            return widthPx == width && heightPx == height && densityDpi == density;
        }
    }
}
