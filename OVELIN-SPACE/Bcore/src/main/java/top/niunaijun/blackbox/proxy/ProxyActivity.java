package top.niunaijun.blackbox.proxy;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.Nullable;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.fake.hook.HookManager;
import top.niunaijun.blackbox.fake.service.HCallbackProxy;
import top.niunaijun.blackbox.proxy.record.ProxyActivityRecord;
import top.niunaijun.blackbox.core.system.am.ActivityStack;
import top.niunaijun.blackbox.display.CloneVirtualDisplayManager;
import top.niunaijun.blackbox.utils.IntentSanitizer;
import top.niunaijun.blackbox.proxy.record.ProxyPendingRecord;
import top.niunaijun.blackbox.utils.Slog;


public class ProxyActivity extends Activity {
    public static final String TAG = "ProxyActivity";

    
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");

        ProxyActivityRecord record = null;
        boolean guestLaunchDispatched = false;
        String failureDetail = "Proxy activity ended before guest launch was dispatched.";
        try {
            HookManager.get().checkEnv(HCallbackProxy.class);

            record = ProxyActivityRecord.create(getIntent());
            if (record == null || record.mTarget == null) {
                failureDetail = "Proxy Activity record is missing its guest target Intent.";
                Log.e(TAG, failureDetail);
                return;
            }

            record.mTarget.setExtrasClassLoader(BlackBoxCore.getApplication().getClassLoader());
            IntentSanitizer.restoreSanitizedClassExtras(record.mTarget, BActivityThread.getApplication().getClassLoader());
            int displayId = getIntent().getIntExtra(
                    CloneVirtualDisplayManager.EXTRA_DISPLAY_ID, android.view.Display.INVALID_DISPLAY);
            if (displayId == android.view.Display.INVALID_DISPLAY) {
                failureDetail = "Missing clone VirtualDisplay id; refusing handset-display fallback.";
                Log.e(TAG, failureDetail);
                return;
            }

            // This runs in the clone's :pN process. Bind the real display id AND the immutable
            // width/height/density tuple before guest Activity/Application code is started.
            int widthPx = getIntent().getIntExtra(CloneVirtualDisplayManager.EXTRA_DISPLAY_WIDTH_PX, 0);
            int heightPx = getIntent().getIntExtra(CloneVirtualDisplayManager.EXTRA_DISPLAY_HEIGHT_PX, 0);
            int densityDpi = getIntent().getIntExtra(CloneVirtualDisplayManager.EXTRA_DISPLAY_DENSITY_DPI, 0);
            if (widthPx <= 0 || heightPx <= 0 || densityDpi <= 0) {
                failureDetail = "Missing clone screen profile metrics; refusing handset-display fallback.";
                Log.e(TAG, failureDetail);
                return;
            }

            CloneVirtualDisplayManager.bindProcessDisplayInfo(
                    record.mUserId, displayId, widthPx, heightPx, densityDpi);

            // displayId == DEFAULT_DISPLAY means this clone has no real Android VirtualDisplay (this
            // device does not support one): it is rendered on the handset's own display, with the
            // screen VALUES spoofed in software elsewhere, not the actual rendering surface. Passing
            // an explicit ActivityOptions.setLaunchDisplayId(DEFAULT_DISPLAY) in that case still asks
            // WindowManager to target "a" display rather than none, and on at least this device that
            // extra targeting is what the RenderThread's EGL initialization was crashing on
            // (EGL_NOT_INITIALIZED) -- a plain startActivity with no display options at all, which is
            // what every normal (non-cloned) app launch does, does not hit that path. A real secondary
            // VirtualDisplay (a genuinely different, non-default id) still gets explicit targeting,
            // unchanged, since that case is not what was failing here.
            if (displayId == android.view.Display.DEFAULT_DISPLAY) {
                startActivity(record.mTarget);
                guestLaunchDispatched = true;
                Log.i(TAG, "Guest Activity dispatched with no explicit display targeting (host display, "
                        + widthPx + "x" + heightPx + "@" + densityDpi + "dpi spoofed in software)");
            } else {
                ActivityOptions displayOptions = ActivityOptions.makeBasic();
                displayOptions.setLaunchDisplayId(displayId);
                // Dispatch the guest Activity first. Finishing the transparent proxy before this call
                // can race ActivityTaskManager and leave the host launcher visible with no guest UI.
                startActivity(record.mTarget, displayOptions.toBundle());
                guestLaunchDispatched = true;
                Log.i(TAG, "Guest Activity dispatched to clone display " + displayId
                        + " (" + widthPx + "x" + heightPx + "@" + densityDpi + "dpi)");
            }
        } catch (Throwable error) {
            failureDetail = "Could not dispatch guest Activity: " + error.getClass().getSimpleName()
                    + (error.getMessage() == null ? "" : ": " + error.getMessage());
            Log.e(TAG, failureDetail, error);
        } finally {
            if (!guestLaunchDispatched && record != null && record.mLaunchRequestIds != null) {
                for (String requestId : record.mLaunchRequestIds) {
                    BlackBoxCore.getBActivityManager().onActivityLaunchFailed(requestId);
                    ActivityStack.reportLaunchResult(requestId, record.mUserId,
                            record.mActivityInfo != null ? record.mActivityInfo.packageName : null,
                            false, failureDetail);
                }
            }
            // The proxy is only a routing trampoline; release it regardless of success or failure.
            finish();
        }
    }

    public static class P0 extends ProxyActivity {

    }

    public static class P1 extends ProxyActivity {

    }

    public static class P2 extends ProxyActivity {

    }

    public static class P3 extends ProxyActivity {

    }

    public static class P4 extends ProxyActivity {

    }

    public static class P5 extends ProxyActivity {

    }

    public static class P6 extends ProxyActivity {

    }

    public static class P7 extends ProxyActivity {

    }

    public static class P8 extends ProxyActivity {

    }

    public static class P9 extends ProxyActivity {

    }

    public static class P10 extends ProxyActivity {

    }

    public static class P11 extends ProxyActivity {

    }

    public static class P12 extends ProxyActivity {

    }

    public static class P13 extends ProxyActivity {

    }

    public static class P14 extends ProxyActivity {

    }

    public static class P15 extends ProxyActivity {

    }

    public static class P16 extends ProxyActivity {

    }

    public static class P17 extends ProxyActivity {

    }

    public static class P18 extends ProxyActivity {

    }

    public static class P19 extends ProxyActivity {

    }

    public static class P20 extends ProxyActivity {

    }

    public static class P21 extends ProxyActivity {

    }

    public static class P22 extends ProxyActivity {

    }

    public static class P23 extends ProxyActivity {

    }

    public static class P24 extends ProxyActivity {

    }

    public static class P25 extends ProxyActivity {

    }

    public static class P26 extends ProxyActivity {

    }

    public static class P27 extends ProxyActivity {

    }

    public static class P28 extends ProxyActivity {

    }

    public static class P29 extends ProxyActivity {

    }

    public static class P30 extends ProxyActivity {

    }

    public static class P31 extends ProxyActivity {

    }

    public static class P32 extends ProxyActivity {

    }

    public static class P33 extends ProxyActivity {

    }

    public static class P34 extends ProxyActivity {

    }

    public static class P35 extends ProxyActivity {

    }

    public static class P36 extends ProxyActivity {

    }

    public static class P37 extends ProxyActivity {

    }

    public static class P38 extends ProxyActivity {

    }

    public static class P39 extends ProxyActivity {

    }

    public static class P40 extends ProxyActivity {

    }

    public static class P41 extends ProxyActivity {

    }

    public static class P42 extends ProxyActivity {

    }

    public static class P43 extends ProxyActivity {

    }

    public static class P44 extends ProxyActivity {

    }

    public static class P45 extends ProxyActivity {

    }

    public static class P46 extends ProxyActivity {

    }

    public static class P47 extends ProxyActivity {

    }

    public static class P48 extends ProxyActivity {

    }

    public static class P49 extends ProxyActivity {

    }
}
