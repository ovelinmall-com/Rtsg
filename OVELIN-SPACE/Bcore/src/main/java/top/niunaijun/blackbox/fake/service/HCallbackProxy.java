package top.niunaijun.blackbox.fake.service;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ServiceInfo;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.util.Log;

import androidx.annotation.NonNull;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import black.android.app.ActivityThreadActivityClientRecordContext;
import black.android.app.BRActivityClient;
import black.android.app.BRActivityClientActivityClientControllerSingleton;
import black.android.app.BRActivityManagerNative;
import black.android.app.BRActivityThread;
import black.android.app.BRActivityThreadActivityClientRecord;
import black.android.app.BRActivityThreadCreateServiceData;
import black.android.app.BRActivityThreadH;
import black.android.app.BRIActivityManager;
import black.android.app.servertransaction.BRClientTransaction;
import black.android.app.servertransaction.BRLaunchActivityItem;
import black.android.app.servertransaction.LaunchActivityItemContext;
import black.android.os.BRHandler;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.app.GuestTrace;
import top.niunaijun.blackbox.fake.hook.IInjectHook;
import top.niunaijun.blackbox.proxy.ProxyManifest;
import top.niunaijun.blackbox.core.system.am.ActivityRecord;
import top.niunaijun.blackbox.core.system.am.ActivityStack;
import top.niunaijun.blackbox.proxy.record.ProxyActivityRecord;
import top.niunaijun.blackbox.utils.Slog;
import top.niunaijun.blackbox.utils.compat.BuildCompat;



public class HCallbackProxy implements IInjectHook, Handler.Callback {
    public static final String TAG = "HCallbackStub";

    private enum LaunchAction {
        PASS_THROUGH,
        REQUEUE,
        CONSUME
    }
    private Handler.Callback mOtherCallback;
    private AtomicBoolean mBeing = new AtomicBoolean(false);

    private Handler.Callback getHCallback() {
        return BRHandler.get(getH()).mCallback();
    }

    private Handler getH() {
        Object currentActivityThread = BlackBoxCore.mainThread();
        return BRActivityThread.get(currentActivityThread).mH();
    }

    @Override
    public void injectHook() {
        mOtherCallback = getHCallback();
        if (mOtherCallback != null && (mOtherCallback == this || mOtherCallback.getClass().getName().equals(this.getClass().getName()))) {
            mOtherCallback = null;
        }
        BRHandler.get(getH())._set_mCallback(this);
    }

    @Override
    public boolean isBadEnv() {
        Handler.Callback hCallback = getHCallback();
        return hCallback != null && hCallback != this;
    }

    @Override
    public boolean handleMessage(@NonNull Message msg) {
        if (!mBeing.getAndSet(true)) {
            try {
                if (BuildCompat.isPie()) {
                    if (msg.what == BRActivityThreadH.get().EXECUTE_TRANSACTION()) {
                        LaunchAction action = handleLaunchActivity(msg.obj);
                        if (action == LaunchAction.REQUEUE) {
                            getH().sendMessageAtFrontOfQueue(Message.obtain(msg));
                            return true;
                        }
                        if (action == LaunchAction.CONSUME) return true;
                    }
                } else {
                    if (msg.what == BRActivityThreadH.get().LAUNCH_ACTIVITY()) {
                        LaunchAction action = handleLaunchActivity(msg.obj);
                        if (action == LaunchAction.REQUEUE) {
                            getH().sendMessageAtFrontOfQueue(Message.obtain(msg));
                            return true;
                        }
                        if (action == LaunchAction.CONSUME) return true;
                    }
                }
                if (msg.what == BRActivityThreadH.get().CREATE_SERVICE()) {
                    return handleCreateService(msg.obj);
                }
                if (mOtherCallback != null) {
                    return mOtherCallback.handleMessage(msg);
                }
                return false;
            } finally {
                mBeing.set(false);
            }
        }
        return false;
    }

    private Object getLaunchActivityItem(Object clientTransaction) {
        List<Object> mActivityCallbacks = BRClientTransaction.get(clientTransaction).mActivityCallbacks();

        if (mActivityCallbacks == null) {
            Slog.e(TAG, "mActivityCallbacks is null for clientTransaction: " + clientTransaction);
            return null;
        }

        for (Object obj : mActivityCallbacks) {
            if (BRLaunchActivityItem.getRealClass().getName().equals(obj.getClass().getCanonicalName())) {
                return obj;
            }
        }
        return null;
    }

    private LaunchAction handleLaunchActivity(Object client) {
        Object r;
        if (BuildCompat.isPie()) {
            
            r = getLaunchActivityItem(client);
        } else {
            
            r = client;
        }
        if (r == null)
            return LaunchAction.PASS_THROUGH;

        Intent intent;
        IBinder token;
        if (BuildCompat.isPie()) {
            intent = BRLaunchActivityItem.get(r).mIntent();
            token = BRClientTransaction.get(client).mActivityToken();
        } else {
            ActivityThreadActivityClientRecordContext clientRecordContext = BRActivityThreadActivityClientRecord.get(r);
            intent = clientRecordContext.intent();
            token = clientRecordContext.token();
        }

        if (intent == null)
            return LaunchAction.PASS_THROUGH;

        // Most Activity launches in the clone are ordinary guest Intents, not our proxy envelope.
        // Let those pass through untouched; only validate an Intent that carries BlackBox's
        // private trampoline marker.
        boolean proxyEnvelope = intent.hasExtra("_B_|_target_")
                || intent.hasExtra("_B_|_activity_info_")
                || intent.hasExtra("_B_|_activity_record_v_");
        if (!proxyEnvelope) return LaunchAction.PASS_THROUGH;

        ProxyActivityRecord stubRecord = ProxyActivityRecord.create(intent);
        if (stubRecord == null || stubRecord.mActivityInfo == null
                || stubRecord.mTarget == null || stubRecord.mActivityRecord == null) {
            Slog.e(TAG, "Invalid proxy launch record; consuming malformed trampoline. intent=" + intent);
            GuestTrace.log("launch", "FAIL: invalid ProxyActivityRecord; malformed proxy transaction consumed");
            reportProxyLaunchFailure(stubRecord, "Invalid proxy launch record.");
            return LaunchAction.CONSUME;
        }
        ActivityInfo activityInfo = stubRecord.mActivityInfo;
        if (activityInfo != null) {
            if (BActivityThread.getAppConfig() == null) {
                try {
                    BlackBoxCore.getBActivityManager().restartProcess(
                            activityInfo.packageName, activityInfo.processName, stubRecord.mUserId);
                } catch (Throwable restartError) {
                    Slog.e(TAG, "Could not initialize guest process before Activity launch", restartError);
                    GuestTrace.log("bind", "FAIL: restartProcess threw before guest AppConfig was installed", restartError);
                    reportProxyLaunchFailure(stubRecord, "Could not initialize guest process: "
                            + restartError.getClass().getSimpleName());
                    return LaunchAction.CONSUME;
                }

                // restartProcess/initProcess is synchronous through the engine provider. If it
                // returns without installing AppConfig, requeuing this exact Handler message
                // would otherwise spin forever at the head of the main looper (white splash).
                if (BActivityThread.getAppConfig() == null) {
                    Slog.e(TAG, "restartProcess returned without guest AppConfig; consuming launch");
                    GuestTrace.log("bind", "FAIL: restartProcess returned without AppConfig; launch not requeued");
                    reportProxyLaunchFailure(stubRecord, "Guest process initialization did not complete; see GuestTrace.");
                    return LaunchAction.CONSUME;
                }

                Intent launchIntentForPackage = BlackBoxCore.getBPackageManager().getLaunchIntentForPackage(activityInfo.packageName, stubRecord.mUserId);
                if (launchIntentForPackage == null) {
                    Slog.e(TAG, "Guest package has no launch Intent: " + activityInfo.packageName
                            + " userId=" + stubRecord.mUserId);
                    GuestTrace.log("launch", "FAIL: guest package has no launch Intent: " + activityInfo.packageName);
                    reportProxyLaunchFailure(stubRecord, "Guest package has no launch Intent.");
                    return LaunchAction.CONSUME;
                }
                intent.setExtrasClassLoader(this.getClass().getClassLoader());
                ProxyActivityRecord.saveStub(intent, launchIntentForPackage, stubRecord.mActivityInfo,
                        stubRecord.mActivityRecord, stubRecord.mUserId, stubRecord.mLaunchRequestIds);
                if (BuildCompat.isPie()) {
                    LaunchActivityItemContext launchActivityItemContext = BRLaunchActivityItem.get(r);
                    launchActivityItemContext._set_mIntent(intent);
                    launchActivityItemContext._set_mInfo(activityInfo);
                } else {
                    ActivityThreadActivityClientRecordContext clientRecordContext = BRActivityThreadActivityClientRecord.get(r);
                    clientRecordContext._set_intent(intent);
                    clientRecordContext._set_activityInfo(activityInfo);
                }
                return LaunchAction.REQUEUE;
            }
            
            if (!BActivityThread.currentActivityThread().isInit()) {
                GuestTrace.log("bind", "Guest Application bind requested pkg=" + activityInfo.packageName
                        + " process=" + activityInfo.processName + " userId=" + stubRecord.mUserId);
                try {
                    BActivityThread.currentActivityThread().bindApplication(activityInfo.packageName,
                            activityInfo.processName);
                } catch (Throwable bindError) {
                    Slog.e(TAG, "Guest Application bind threw for " + activityInfo.packageName, bindError);
                    GuestTrace.log("bind", "FAIL: bindApplication threw", bindError);
                    reportProxyLaunchFailure(stubRecord, "Guest Application binding failed: " + bindError.getClass().getSimpleName());
                    return LaunchAction.CONSUME;
                }
                if (BActivityThread.currentActivityThread().isInit()) {
                    Slog.i(TAG, "Guest Application bound; replaying Activity transaction for "
                            + activityInfo.packageName);
                    GuestTrace.log("bind", "Guest Application bind completed; replaying Activity transaction");
                    return LaunchAction.REQUEUE;
                }
                // A failed bind used to leave the transaction in an ambiguous state. Consume the
                // invalid launch transaction after reporting failure; do not hand a proxy wrapper
                // to Android as though it were the guest Activity.
                Slog.e(TAG, "Guest Application did not initialize after bind; not requeueing launch transaction. pkg="
                        + activityInfo.packageName + " userId=" + stubRecord.mUserId);
                GuestTrace.log("bind", "FAIL: bindApplication returned without initialization; launch transaction not requeued");
                reportProxyLaunchFailure(stubRecord, "Guest Application did not initialize; see GuestTrace bind log.");
                return LaunchAction.CONSUME;
            }

            int taskId = BRIActivityManager.get(BRActivityManagerNative.get().getDefault()).getTaskForActivity(token, false);
            BlackBoxCore.getBActivityManager().onActivityCreated(taskId, token, stubRecord.mActivityRecord);

            if(BuildCompat.isTiramisu()){
                LaunchActivityItemContext launchActivityItemContext = BRLaunchActivityItem.get(r);
                launchActivityItemContext._set_mIntent(stubRecord.mTarget);
                launchActivityItemContext._set_mInfo(activityInfo);
            } else if (BuildCompat.isS()) {
                Object record = BRActivityThread.get(BlackBoxCore.mainThread()).getLaunchingActivity(token);
                ActivityThreadActivityClientRecordContext clientRecordContext = BRActivityThreadActivityClientRecord.get(record);
                clientRecordContext._set_intent(stubRecord.mTarget);
                clientRecordContext._set_activityInfo(activityInfo);
                clientRecordContext._set_packageInfo(BActivityThread.currentActivityThread().getPackageInfo());

                checkActivityClient();
            } else if (BuildCompat.isPie()) {
                LaunchActivityItemContext launchActivityItemContext = BRLaunchActivityItem.get(r);
                launchActivityItemContext._set_mIntent(stubRecord.mTarget);
                launchActivityItemContext._set_mInfo(activityInfo);
            } else {
                ActivityThreadActivityClientRecordContext clientRecordContext = BRActivityThreadActivityClientRecord.get(r);
                clientRecordContext._set_intent(stubRecord.mTarget);
                clientRecordContext._set_activityInfo(activityInfo);
            }
        }
        return LaunchAction.PASS_THROUGH;
    }

    private void reportProxyLaunchFailure(ProxyActivityRecord stubRecord, String detail) {
        if (stubRecord == null) return;
        try {
            java.util.List<String> requestIds = stubRecord.mLaunchRequestIds;
            if ((requestIds == null || requestIds.isEmpty())
                    && stubRecord.mActivityRecord instanceof ActivityRecord) {
                requestIds = ((ActivityRecord) stubRecord.mActivityRecord).snapshotLaunchRequestIds();
            }
            if (requestIds == null) return;
            for (String requestId : requestIds) {
                BlackBoxCore.getBActivityManager().onActivityLaunchFailed(requestId);
                ActivityStack.reportLaunchResult(requestId, stubRecord.mUserId,
                        stubRecord.mActivityInfo != null ? stubRecord.mActivityInfo.packageName : null,
                        false, detail);
            }
        } catch (Throwable error) {
            Slog.w(TAG, "Could not report proxy launch failure to host launcher", error);
        }
    }

    private boolean handleCreateService(Object data) {
        if (BActivityThread.getAppConfig() != null) {
            String appPackageName = BActivityThread.getAppPackageName();
            assert appPackageName != null;

            ServiceInfo serviceInfo = BRActivityThreadCreateServiceData.get(data).info();
            if (!serviceInfo.name.equals(ProxyManifest.getProxyService(BActivityThread.getAppPid()))
                    && !serviceInfo.name.equals(ProxyManifest.getProxyJobService(BActivityThread.getAppPid()))) {
                Slog.d(TAG, "handleCreateService: " + data);
                Intent intent = new Intent();
                intent.setComponent(new ComponentName(appPackageName, serviceInfo.name));
                BlackBoxCore.getBActivityManager().startService(intent, null, false, BActivityThread.getUserId());
                return true;
            }
        }
        return false;
    }

    private void checkActivityClient() {
        try {
            Object activityClientController = BRActivityClient.get().getActivityClientController();
            if (!(activityClientController instanceof Proxy)) {
                IActivityClientProxy iActivityClientProxy = new IActivityClientProxy(activityClientController);
                iActivityClientProxy.onlyProxy(true);
                iActivityClientProxy.injectHook();
                Object instance = BRActivityClient.get().getInstance();
                Object o = BRActivityClient.get(instance).INTERFACE_SINGLETON();
                BRActivityClientActivityClientControllerSingleton.get(o)._set_mKnownInstance(iActivityClientProxy.getProxyInvocation());
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }
}
