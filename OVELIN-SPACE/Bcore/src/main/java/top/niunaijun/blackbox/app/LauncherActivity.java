package top.niunaijun.blackbox.app;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import java.util.UUID;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.R;
import top.niunaijun.blackbox.utils.Slog;

/**
 * Short-lived host-side launch hand-off screen.
 *
 * A guest Activity may be launched on a secondary VirtualDisplay. In that case the host
 * LauncherActivity on the phone's default display does not necessarily receive onPause(), so
 * lifecycle callbacks must not be used as the signal that launch has completed.
 */
public class LauncherActivity extends Activity {
    public static final String TAG = "SplashScreen";

    public static final String KEY_INTENT = "launch_intent";
    public static final String KEY_PKG = "launch_pkg";
    public static final String KEY_USER_ID = "launch_user_id";

    // Private, package-scoped acknowledgement contract between the engine and this splash.
    public static final String ACTION_GUEST_LAUNCH_RESULT =
            "top.niunaijun.blackbox.action.GUEST_LAUNCH_RESULT";
    public static final String EXTRA_LAUNCH_REQUEST_ID = "_iskander_launch_request_id";
    public static final String EXTRA_LAUNCH_SUCCESS = "_iskander_launch_success";
    public static final String EXTRA_LAUNCH_USER_ID = "_iskander_launch_user_id";
    public static final String EXTRA_LAUNCH_PACKAGE = "_iskander_launch_package";
    public static final String EXTRA_LAUNCH_DETAIL = "_iskander_launch_detail";
    private static final long LAUNCH_ACK_TIMEOUT_MS = 45_000L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Intent pendingLaunchIntent;
    private int pendingUserId;
    private int launchGeneration;
    private boolean launchInProgress;
    private boolean launchAcknowledged;
    private String activeLaunchRequestId;
    private boolean receiverRegistered;
    private final BroadcastReceiver launchResultReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            String requestId = intent.getStringExtra(EXTRA_LAUNCH_REQUEST_ID);
            if (requestId == null || !requestId.equals(activeLaunchRequestId) || !launchInProgress) {
                return;
            }
            boolean success = intent.getBooleanExtra(EXTRA_LAUNCH_SUCCESS, false);
            String detail = intent.getStringExtra(EXTRA_LAUNCH_DETAIL);
            if (success) {
                launchAcknowledged = true;
                launchInProgress = false;
                Slog.i(TAG, "Guest Activity reached RESUMED state; request=" + requestId);
                if (statusView != null) statusView.setText("تم تشغيل التطبيق بنجاح.");
                mainHandler.postDelayed(LauncherActivity.this::finish, 180L);
            } else {
                showLaunchFailure(detail != null ? detail : "فشل تشغيل التطبيق المستنسخ.");
            }
        }
    };

    private TextView statusView;
    private Button retryButton;

    public static void launch(Intent intent, int userId) {
        if (intent == null) {
            Slog.e(TAG, "Cannot launch a null guest intent");
            return;
        }
        try {
            Intent splash = new Intent(BlackBoxCore.getContext(), LauncherActivity.class);
            splash.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            splash.putExtra(KEY_INTENT, intent);
            splash.putExtra(KEY_PKG, getPackageName(intent));
            splash.putExtra(KEY_USER_ID, userId);
            BlackBoxCore.getContext().startActivity(splash);
            Slog.d(TAG, "LauncherActivity.launch() called for package: " + getPackageName(intent));
        } catch (Throwable error) {
            Slog.e(TAG, "Error in LauncherActivity.launch()", error);
        }
    }

    private static String getPackageName(Intent intent) {
        String packageName = intent.getPackage();
        if (packageName == null && intent.getComponent() != null) {
            packageName = intent.getComponent().getPackageName();
        }
        return packageName;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_launcher);
        statusView = findViewById(R.id.tv_launch_status);
        retryButton = findViewById(R.id.btn_launch_retry);
        registerLaunchResultReceiver();
        if (retryButton != null) {
            retryButton.setVisibility(View.GONE);
            retryButton.setOnClickListener(v -> beginLaunch());
        }
        bindIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        launchGeneration++;
        launchInProgress = false;
        launchAcknowledged = false;
        activeLaunchRequestId = null;
        setIntent(intent);
        bindIntent(intent);
    }

    private void bindIntent(Intent intent) {
        if (intent == null) {
            showLaunchFailure("طلب التشغيل غير صالح.");
            return;
        }
        pendingLaunchIntent = intent.getParcelableExtra(KEY_INTENT);
        pendingUserId = intent.getIntExtra(KEY_USER_ID, 0);
        if (pendingLaunchIntent == null) {
            showLaunchFailure("لم يتم استلام طلب تشغيل التطبيق.");
            return;
        }

        String packageName = resolvePackageName(
                pendingLaunchIntent,
                intent.getStringExtra(KEY_PKG),
                pendingUserId
        );
        if (packageName == null) {
            showLaunchFailure("تعذر تحديد التطبيق المطلوب تشغيله.");
            return;
        }

        updateAppHeader(packageName, pendingUserId);
        beginLaunch();
    }

    private String resolvePackageName(Intent launchIntent, String requestedPackage, int userId) {
        if (requestedPackage != null && !requestedPackage.isEmpty()) return requestedPackage;
        String packageName = getPackageName(launchIntent);
        if (packageName != null) return packageName;
        try {
            String resolvedType = launchIntent.resolveTypeIfNeeded(getContentResolver());
            ResolveInfo resolved = BlackBoxCore.getBPackageManager()
                    .resolveActivity(launchIntent, 0, resolvedType, userId);
            if (resolved != null && resolved.activityInfo != null) {
                return resolved.activityInfo.packageName;
            }
        } catch (Throwable error) {
            Slog.w(TAG, "Could not resolve guest package name", error);
        }
        return null;
    }

    private void updateAppHeader(String packageName, int userId) {
        PackageInfo packageInfo = getPackageInfoWithFallback(packageName, userId);
        Drawable drawable = null;
        String appName = packageName;
        try {
            if (packageInfo != null && packageInfo.applicationInfo != null) {
                PackageManager pm = getPackageManager();
                drawable = pm.getApplicationIcon(packageInfo.applicationInfo);
                CharSequence label = pm.getApplicationLabel(packageInfo.applicationInfo);
                if (label != null) appName = label.toString();
            }
        } catch (Throwable error) {
            Slog.w(TAG, "Failed to load guest icon or label for " + packageName, error);
        }

        ImageView iconView = findViewById(R.id.iv_icon);
        TextView nameView = findViewById(R.id.tv_app_name);
        if (nameView != null) {
            nameView.setText(appName);
            nameView.setAlpha(0f);
            nameView.animate().alpha(1f).setDuration(250).start();
        }
        if (iconView != null && drawable != null) {
            iconView.setImageDrawable(drawable);
            iconView.setScaleX(0.85f);
            iconView.setScaleY(0.85f);
            iconView.setAlpha(0f);
            iconView.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(300)
                    .setInterpolator(new OvershootInterpolator())
                    .start();
        }
    }

    private PackageInfo getPackageInfoWithFallback(String packageName, int userId) {
        try {
            return BlackBoxCore.getBPackageManager().getPackageInfo(packageName, 0, userId);
        } catch (Throwable firstError) {
            Slog.w(TAG, "PackageInfo lookup failed; trying metadata lookup", firstError);
            try {
                return BlackBoxCore.getBPackageManager().getPackageInfo(
                        packageName, PackageManager.GET_META_DATA, userId);
            } catch (Throwable secondError) {
                Slog.w(TAG, "Metadata lookup failed; trying ApplicationInfo", secondError);
                try {
                    android.content.pm.ApplicationInfo appInfo = BlackBoxCore.getBPackageManager()
                            .getApplicationInfo(packageName, 0, userId);
                    if (appInfo == null) return null;
                    PackageInfo fallback = new PackageInfo();
                    fallback.packageName = packageName;
                    fallback.applicationInfo = appInfo;
                    fallback.versionCode = 1;
                    fallback.versionName = "1.0";
                    fallback.firstInstallTime = System.currentTimeMillis();
                    fallback.lastUpdateTime = System.currentTimeMillis();
                    return fallback;
                } catch (Throwable thirdError) {
                    Slog.w(TAG, "ApplicationInfo fallback failed", thirdError);
                    return null;
                }
            }
        }
    }

    private void beginLaunch() {
        if (launchInProgress || isFinishing()) return;
        if (pendingLaunchIntent == null) {
            showLaunchFailure("لا يوجد تطبيق محدد للتشغيل.");
            return;
        }

        launchInProgress = true;
        launchAcknowledged = false;
        final String requestId = UUID.randomUUID().toString();
        activeLaunchRequestId = requestId;
        final int requestGeneration = ++launchGeneration;
        if (statusView != null) statusView.setText("جاري تشغيل التطبيق…");
        if (retryButton != null) {
            retryButton.setEnabled(false);
            retryButton.setVisibility(View.GONE);
        }

        final Intent launchIntent = new Intent(pendingLaunchIntent);
        launchIntent.putExtra(EXTRA_LAUNCH_REQUEST_ID, requestId);
        final int userId = pendingUserId;
        final boolean[] callReturned = new boolean[1];
        Thread worker = new Thread(() -> {
            int result;
            try {
                String resolvedType = launchIntent.resolveTypeIfNeeded(getContentResolver());
                GuestTrace.log("launcher", "calling startActivityAms userId=" + userId + " request=" + requestId);
                // The ActivityStack now returns a failure for unresolved/undispatched activities.
                result = BlackBoxCore.getBActivityManager().startActivityAms(
                        userId, launchIntent, resolvedType, null, null, -1, 0, null);
                GuestTrace.log("launcher", "startActivityAms returned " + result);
            } catch (Throwable error) {
                Slog.e(TAG, "Guest launch request failed", error);
                GuestTrace.log("launcher", "startActivityAms THREW: " + error, error);
                result = -1;
            }
            callReturned[0] = true;

            final int launchResult = result;
            mainHandler.post(() -> {
                if (requestGeneration != launchGeneration || isFinishing()
                        || !requestId.equals(activeLaunchRequestId)
                        || !launchInProgress || launchAcknowledged) return;
                if (launchResult >= 0) {
                    Slog.i(TAG, "Guest launch dispatched; waiting for RESUMED acknowledgement. result="
                            + launchResult + ", userId=" + userId + ", request=" + requestId);
                    if (!launchAcknowledged && statusView != null) {
                        statusView.setText("تم إرسال الطلب؛ في انتظار ظهور التطبيق…");
                    }
                    mainHandler.postDelayed(() -> {
                        if (requestId.equals(activeLaunchRequestId) && launchInProgress
                                && !launchAcknowledged) {
                            Slog.e(TAG, "Guest launch timed out before Activity RESUMED. userId="
                                    + userId + ", request=" + requestId);
                            showLaunchFailure("التطبيق لم يؤكد ظهوره خلال المهلة. راجع سجل GuestTrace ثم أعد المحاولة.");
                        }
                    }, LAUNCH_ACK_TIMEOUT_MS);
                } else {
                    Slog.e(TAG, "Guest launch request rejected, result=" + launchResult
                            + ", userId=" + userId + ", request=" + requestId);
                    showLaunchFailure("تعذر إرسال طلب تشغيل التطبيق. اضغط إعادة المحاولة.");
                }
            });
        }, "Iskander-GuestLaunch-" + requestGeneration);
        worker.start();
        // If the engine service never answers (it is stuck), say so instead of spinning forever.
        mainHandler.postDelayed(() -> {
            if (!callReturned[0] && requestId.equals(activeLaunchRequestId) && launchInProgress
                    && !launchAcknowledged) {
                GuestTrace.log("launcher", "startActivityAms did not return within 40 s: the engine "
                        + "service process looks stuck. request=" + requestId);
                showLaunchFailure("محرك Iskander لا يرد (معلّق). أغلق التطبيق تماماً من الخلفية ثم افتحه وحاول مرة أخرى.");
            }
        }, 40_000L);
    }

    private void registerLaunchResultReceiver() {
        try {
            IntentFilter filter = new IntentFilter(ACTION_GUEST_LAUNCH_RESULT);
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(launchResultReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(launchResultReceiver, filter);
            }
            receiverRegistered = true;
        } catch (Throwable error) {
            Slog.e(TAG, "Could not register guest launch acknowledgement receiver", error);
        }
    }

    private void showLaunchFailure(String message) {
        launchInProgress = false;
        if (statusView != null) statusView.setText(message);
        if (retryButton != null) {
            retryButton.setEnabled(true);
            retryButton.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onDestroy() {
        launchGeneration++;
        mainHandler.removeCallbacksAndMessages(null);
        if (receiverRegistered) {
            try {
                unregisterReceiver(launchResultReceiver);
            } catch (Throwable error) {
                Slog.w(TAG, "Could not unregister guest launch acknowledgement receiver", error);
            }
            receiverRegistered = false;
        }
        super.onDestroy();
    }
}
