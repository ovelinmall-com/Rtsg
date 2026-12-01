package top.niunaijun.blackbox.core.system.am;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.util.Log;

import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import black.android.app.BRActivityManagerNative;
import black.android.app.BRIActivityManager;
import black.com.android.internal.BRRstyleable;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.LauncherActivity;
import top.niunaijun.blackbox.core.system.BProcessManagerService;
import top.niunaijun.blackbox.core.system.ProcessRecord;
import top.niunaijun.blackbox.core.system.pm.BPackageManagerService;
import top.niunaijun.blackbox.core.system.pm.PackageManagerCompat;
import top.niunaijun.blackbox.proxy.ProxyActivity;
import top.niunaijun.blackbox.display.CloneVirtualDisplayManager;
import top.niunaijun.blackbox.proxy.ProxyManifest;
import top.niunaijun.blackbox.proxy.record.ProxyActivityRecord;
import top.niunaijun.blackbox.utils.ComponentUtils;
import top.niunaijun.blackbox.utils.IntentSanitizer;
import top.niunaijun.blackbox.utils.Slog;
import top.niunaijun.blackbox.utils.compat.ActivityManagerCompat;

import static android.content.pm.PackageManager.GET_ACTIVITIES;


@SuppressWarnings({"deprecation", "unchecked"})
public class ActivityStack {
    public static final String TAG = "ActivityStack";

    private final ActivityManager mAms;
    private final Map<Integer, TaskRecord> mTasks = new LinkedHashMap<>();
    private final Set<ActivityRecord> mLaunchingActivities = new HashSet<>();

    public static final int LAUNCH_TIME_OUT = 0;
    private static final long LAUNCH_PENDING_TIMEOUT_MS = 14_000L;
    private final Handler mHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case LAUNCH_TIME_OUT:
                    ActivityRecord record = (ActivityRecord) msg.obj;
                    boolean expired = false;
                    if (record != null) {
                        synchronized (mLaunchingActivities) {
                            expired = mLaunchingActivities.remove(record);
                            if (expired) record.finished = true;
                        }
                    }
                    if (expired) {
                        for (String requestId : record.consumeLaunchRequestIds()) {
                            reportLaunchResult(requestId, record.userId,
                                    record.info != null ? record.info.packageName : null,
                                    false, "Guest Activity did not reach creation before the launch deadline.");
                        }
                        Slog.e(TAG, "Pending guest launch expired before Activity creation: "
                                + (record.component != null ? record.component : "unknown component"));
                    }
                    break;
                default:
                    break;
            }
        }
    };

    public ActivityStack() {
        mAms = (ActivityManager) BlackBoxCore.getContext().getSystemService(Context.ACTIVITY_SERVICE);
    }

    public boolean containsFlag(Intent intent, int flag) {
        return (intent.getFlags() & flag) != 0;
    }

    public int startActivitiesLocked(int userId, Intent[] intents, String[] resolvedTypes, IBinder resultTo, Bundle options) {
        if (intents == null) {
            throw new NullPointerException("intents is null");
        }
        if (resolvedTypes == null) {
            throw new NullPointerException("resolvedTypes is null");
        }
        if (intents.length != resolvedTypes.length) {
            throw new IllegalArgumentException("intents are length different than resolvedTypes");
        }
        int lastResult = 0;
        for (int i = 0; i < intents.length; i++) {
            int result = startActivityLocked(
                    userId, intents[i], resolvedTypes[i], resultTo, null, -1, 0, options);
            if (result < 0) return result;
            lastResult = result;
        }
        return lastResult;
    }

    public int startActivityLocked(int userId, Intent intent, String resolvedType, IBinder resultTo, String resultWho, int requestCode, int flags, Bundle options) {
        // Every Iskander clone must have an Android-owned secondary display. Refuse to
        // launch guest activities on the handset's default display if the route is missing.
        final int cloneDisplayId = CloneVirtualDisplayManager.requireDisplayId(userId);
        options = CloneVirtualDisplayManager.withLaunchDisplay(userId, options);
        synchronized (mTasks) {
            synchronizeTasks();
        }

        if (intent == null) {
            Slog.e(TAG, "Refusing to start a null guest intent");
            return -1;
        }
        ResolveInfo resolveInfo = BPackageManagerService.get().resolveActivity(intent, GET_ACTIVITIES, resolvedType, userId);
        if (resolveInfo == null || resolveInfo.activityInfo == null) {
            Slog.e(TAG, "No guest Activity resolved for intent: " + intent);
            return -1;
        }
        Log.d(TAG, "startActivityLocked : " + resolveInfo.activityInfo);
        ActivityInfo activityInfo = resolveInfo.activityInfo;

        ActivityRecord sourceRecord = findActivityRecordByToken(userId, resultTo);
        if (sourceRecord == null || !isProcessAlive(sourceRecord)) {
            sourceRecord = null;
            resultTo = null;
        }
        TaskRecord sourceTask = null;
        if (sourceRecord != null) {
            sourceTask = sourceRecord.task;
        }

        String taskAffinity = ComponentUtils.getTaskAffinity(activityInfo);

        int launchModeFlags = 0;
        boolean singleTop = containsFlag(intent, Intent.FLAG_ACTIVITY_SINGLE_TOP) || activityInfo.launchMode == ActivityInfo.LAUNCH_SINGLE_TOP;
        boolean newTask = containsFlag(intent, Intent.FLAG_ACTIVITY_NEW_TASK);
        boolean clearTop = containsFlag(intent, Intent.FLAG_ACTIVITY_CLEAR_TOP);
        boolean clearTask = containsFlag(intent, Intent.FLAG_ACTIVITY_CLEAR_TASK);

        TaskRecord taskRecord = null;
        switch (activityInfo.launchMode) {
            case ActivityInfo.LAUNCH_SINGLE_TOP:
            case ActivityInfo.LAUNCH_MULTIPLE:
            case ActivityInfo.LAUNCH_SINGLE_TASK:
                taskRecord = findTaskRecordByTaskAffinityLocked(userId, taskAffinity);
                if (taskRecord == null && !newTask) {
                    taskRecord = sourceTask;
                }
                break;
            case ActivityInfo.LAUNCH_SINGLE_INSTANCE:
                taskRecord = findTaskRecordByTaskAffinityLocked(userId, taskAffinity);
                break;
        }

        
        if (taskRecord == null || taskRecord.needNewTask()) {
            return startActivityInNewTaskLocked(userId, intent, activityInfo, resultTo, launchModeFlags, options);
        }

        boolean taskMoveSucceeded = true;
        try {
            mAms.moveTaskToFront(taskRecord.id, 0);
        } catch (Throwable moveError) {
            taskMoveSucceeded = false;
            Slog.w(TAG, "Could not move the existing guest task to front; continuing launch", moveError);
        }

        boolean notStartToFront = false;
        if (clearTop || singleTop || clearTask) {
            notStartToFront = true;
        }

        ActivityRecord topActivityRecord = taskRecord.getTopActivityRecord();
        if (topActivityRecord == null || !isProcessAlive(topActivityRecord)
                || taskRecord.displayId != cloneDisplayId) {
            Slog.w(TAG, "Existing task is stale for clone display " + cloneDisplayId
                    + "; starting a fresh task for userId=" + userId);
            return startActivityInNewTaskLocked(userId, intent, activityInfo, resultTo, launchModeFlags, options);
        }

        boolean startTaskToFront = taskMoveSucceeded && !notStartToFront
                && taskRecord.rootIntent != null
                && ComponentUtils.intentFilterEquals(taskRecord.rootIntent, intent)
                && taskRecord.rootIntent.getFlags() == intent.getFlags();

        if (startTaskToFront) {
            Slog.i(TAG, "Existing guest task moved to front: taskId=" + taskRecord.id
                    + " userId=" + userId + " displayId=" + cloneDisplayId);
            reportLaunchResult(takeLaunchRequestId(intent), userId,
                    activityInfo.packageName, true, "Existing guest task moved to front.");
            return 0;
        }
        ActivityRecord targetActivityRecord = findActivityRecordByComponentName(userId, ComponentUtils.toComponentName(activityInfo));
        ActivityRecord newIntentRecord = null;
        ActivityRecord pendingLaunchRecord = null;
        boolean ignore = false;

        if (clearTop) {
            if (targetActivityRecord != null) {
                
                synchronized (targetActivityRecord.task.activities) {
                    for (int i = targetActivityRecord.task.activities.size() - 1; i >= 0; i--) {
                        ActivityRecord next = targetActivityRecord.task.activities.get(i);
                        if (next != targetActivityRecord) {
                            next.finished = true;
                            Log.d(TAG, "makerFinish: " + next.component.toString());
                        } else {
                            if (singleTop) {
                                newIntentRecord = targetActivityRecord;
                            } else {
                                
                                targetActivityRecord.finished = true;
                            }
                            break;
                        }
                    }
                }
            }
        }

        if (singleTop && !clearTop) {
            if (topActivityRecord != null && ComponentUtils.intentFilterEquals(topActivityRecord.intent, intent)) {
                newIntentRecord = topActivityRecord;
            } else {
                synchronized (mLaunchingActivities) {
                    for (ActivityRecord launchingActivity : mLaunchingActivities) {
                        if (!launchingActivity.finished && launchingActivity.userId == userId
                                && launchingActivity.component != null
                                && launchingActivity.component.equals(ComponentUtils.toComponentName(activityInfo))) {
                            
                            ignore = true;
                            pendingLaunchRecord = launchingActivity;
                        }
                    }
                }
            }
        }

        if (activityInfo.launchMode == ActivityInfo.LAUNCH_SINGLE_TASK && !clearTop) {
            if (topActivityRecord != null && ComponentUtils.intentFilterEquals(topActivityRecord.intent, intent)) {
                newIntentRecord = topActivityRecord;
            } else {
                ActivityRecord record = findActivityRecordByComponentName(userId, ComponentUtils.toComponentName(activityInfo));
                if (record != null) {
                    
                    newIntentRecord = record;
                    
                    synchronized (record.task.activities) {
                        for (int i = record.task.activities.size() - 1; i >= 0; i--) {
                            ActivityRecord next = record.task.activities.get(i);
                            if (next != record) {
                                next.finished = true;
                            } else {
                                break;
                            }
                        }
                    }
                }
            }
        }

        if (activityInfo.launchMode == ActivityInfo.LAUNCH_SINGLE_INSTANCE) {
            newIntentRecord = topActivityRecord;
        }

        
        if (clearTask && newTask) {
            for (ActivityRecord activity : taskRecord.activities) {
                activity.finished = true;
            }
            finishAllActivity(userId);
        }
        

        if (newIntentRecord != null) {
            if (deliverNewIntentLocked(newIntentRecord, intent)) {
                return 0;
            }
            Slog.w(TAG, "Existing guest Activity is stale; relaunching " + newIntentRecord.component);
            discardActivityRecord(newIntentRecord);
            return startActivityInNewTaskLocked(userId, intent, activityInfo, resultTo, launchModeFlags, options);
        } else if (ignore) {
            String requestId = takeLaunchRequestId(intent);
            if (pendingLaunchRecord != null) {
                pendingLaunchRecord.addLaunchRequestId(requestId);
                Slog.i(TAG, "Attached repeated launch request to pending Activity: "
                        + pendingLaunchRecord.component + " request=" + requestId);
            } else {
                reportLaunchResult(requestId, userId, activityInfo.packageName, false,
                        "A matching launch is pending but its Activity record disappeared.");
                return -1;
            }
            return 0;
        }

        if (resultTo == null) {
            ActivityRecord top = taskRecord.getTopActivityRecord();
            if (top != null) {
                resultTo = top.token;
            }
        } else if (sourceTask != null) {
            ActivityRecord top = sourceTask.getTopActivityRecord();
            if (top != null) {
                resultTo = top.token;
            }
        }
        if (topActivityRecord == null || !isProcessAlive(topActivityRecord)) {
            return startActivityInNewTaskLocked(userId, intent, activityInfo, resultTo, launchModeFlags, options);
        }
        return startActivityInSourceTask(intent,
                resolvedType, resultTo, resultWho, requestCode, flags, options, userId, topActivityRecord, activityInfo, launchModeFlags);
    }

    private boolean deliverNewIntentLocked(ActivityRecord activityRecord, Intent intent) {
        if (activityRecord == null || !isProcessAlive(activityRecord) || activityRecord.token == null) {
            return false;
        }
        String requestId = intent != null
                ? intent.getStringExtra(LauncherActivity.EXTRA_LAUNCH_REQUEST_ID) : null;
        Intent guestIntent = intent == null ? null : new Intent(intent);
        if (guestIntent != null) guestIntent.removeExtra(LauncherActivity.EXTRA_LAUNCH_REQUEST_ID);
        try {
            activityRecord.processRecord.bActivityThread.handleNewIntent(activityRecord.token, guestIntent);
            if (intent != null) intent.removeExtra(LauncherActivity.EXTRA_LAUNCH_REQUEST_ID);
            reportLaunchResult(requestId, activityRecord.userId,
                    activityRecord.info != null ? activityRecord.info.packageName : null,
                    true, "New Intent delivered to an existing guest Activity.");
            return true;
        } catch (RemoteException | RuntimeException error) {
            Slog.w(TAG, "Could not deliver new Intent to existing guest Activity", error);
            return false;
        }
    }

    private Intent startActivityProcess(int userId, Intent intent, ActivityInfo
            info, ActivityRecord record) {
        ProxyActivityRecord stubRecord = new ProxyActivityRecord(userId, info, intent, record);
        ProcessRecord targetApp = BProcessManagerService.get().startProcessLocked(info.packageName, info.processName, userId, -1, Binder.getCallingPid());
        if (targetApp == null) {
            throw new RuntimeException("Unable to create process, name:" + info.name);
        }
        return getStartStubActivityIntentInner(intent, targetApp.bpid, userId, stubRecord, info);
    }

    private int startActivityInNewTaskLocked(int userId, Intent intent, ActivityInfo
            activityInfo, IBinder resultTo, int launchMode, Bundle options) {
        ActivityRecord record = newActivityRecord(intent, activityInfo, resultTo, userId);
        try {
            Intent shadow = startActivityProcess(userId, intent, activityInfo, record);
            shadow.addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            shadow.addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT);
            shadow.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            shadow.addFlags(launchMode);

            if (options != null) {
                BlackBoxCore.getContext().startActivity(shadow, options);
            } else {
                BlackBoxCore.getContext().startActivity(shadow);
            }
            Slog.i(TAG, "Dispatched new guest task: " + activityInfo.packageName + "/" + activityInfo.name
                    + " userId=" + userId);
            return 0;
        } catch (Throwable error) {
            discardLaunchingActivity(record);
            Slog.e(TAG, "Failed to dispatch new guest task: " + activityInfo.packageName + "/" + activityInfo.name, error);
            return -1;
        }
    }

    private int startActivityInSourceTask(Intent intent, String resolvedType,
                                          IBinder resultTo, String resultWho, int requestCode, int flags,
                                          Bundle options,
                                          int userId, ActivityRecord sourceRecord, ActivityInfo activityInfo, int launchMode) {
        if (!isProcessAlive(sourceRecord)) {
            return startActivityInNewTaskLocked(userId, intent, activityInfo, resultTo, launchMode, options);
        }
        ActivityRecord selfRecord = newActivityRecord(intent, activityInfo, resultTo, userId);
        try {
            Intent shadow = startActivityProcess(userId, intent, activityInfo, selfRecord);
            shadow.setAction(UUID.randomUUID().toString());
            shadow.addFlags(launchMode);
            if (resultTo == null) {
                shadow.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            int result = realStartActivityLocked(sourceRecord.processRecord.appThread, shadow,
                    resolvedType, resultTo, resultWho, requestCode, flags, options);
            if (result < 0) discardLaunchingActivity(selfRecord);
            return result;
        } catch (Throwable error) {
            discardLaunchingActivity(selfRecord);
            Slog.e(TAG, "Failed to start guest Activity in its source task", error);
            return -1;
        }
    }

    private int realStartActivityLocked(IInterface appThread, Intent intent, String resolvedType,
                                        IBinder resultTo, String resultWho, int requestCode, int flags,
                                        Bundle options) {
        try {
            if (appThread == null || intent == null) return -1;
            flags &= ~ActivityManagerCompat.START_FLAG_DEBUG;
            flags &= ~ActivityManagerCompat.START_FLAG_NATIVE_DEBUGGING;
            flags &= ~ActivityManagerCompat.START_FLAG_TRACK_ALLOCATION;

            Integer result = BRIActivityManager.get(BRActivityManagerNative.get().getDefault()).startActivity(
                    appThread, BlackBoxCore.getHostPkg(), intent, resolvedType, resultTo, resultWho,
                    requestCode, flags, null, options);
            if (result == null || result < 0) {
                Slog.e(TAG, "Android AMS rejected guest Activity launch: " + result);
                return result == null ? -1 : result;
            }
            return result;
        } catch (Throwable error) {
            Slog.e(TAG, "Android AMS failed to dispatch guest Activity", error);
            return -1;
        }
    }

    private ActivityRecord getTopActivityRecord() {
        synchronized (mTasks) {
            synchronizeTasks();
            if (mTasks.isEmpty()) return null;
            TaskRecord topTask = null;
            for (TaskRecord task : mTasks.values()) topTask = task;
            return topTask == null ? null : topTask.getTopActivityRecord();
        }
    }

    private Intent getStartStubActivityIntentInner(Intent intent, int vpid,
                                                   int userId, ProxyActivityRecord target,
                                                   ActivityInfo activityInfo) {
        Intent shadow = new Intent();
        TypedArray typedArray = null;
        try {
            Resources resources = PackageManagerCompat.getResources(BlackBoxCore.getContext(), activityInfo.applicationInfo, userId);
            int id;
            if (activityInfo.theme != 0) {
                id = activityInfo.theme;
            } else {
                id = activityInfo.applicationInfo.theme;
            }
            assert resources != null;
            typedArray = resources.newTheme().obtainStyledAttributes(id, BRRstyleable.get().Window());
            boolean windowIsTranslucent = typedArray.getBoolean(BRRstyleable.get().Window_windowIsTranslucent(), false);
            boolean forceOpaqueProxy = shouldForceOpaqueProxy(activityInfo);
            if (windowIsTranslucent && !forceOpaqueProxy) {
                shadow.setComponent(new ComponentName(BlackBoxCore.getHostPkg(), ProxyManifest.TransparentProxyActivity(vpid)));
            } else {
                shadow.setComponent(new ComponentName(BlackBoxCore.getHostPkg(), ProxyManifest.getProxyActivity(vpid)));
            }
            Slog.d(TAG, activityInfo + ", windowIsTranslucent: " + windowIsTranslucent
                    + ", forceOpaqueProxy: " + forceOpaqueProxy);
        } catch (Throwable e) {
            e.printStackTrace();
            shadow.setComponent(new ComponentName(BlackBoxCore.getHostPkg(), ProxyManifest.getProxyActivity(vpid)));
        } finally {
            if (typedArray != null) {
                typedArray.recycle();
            }
        }
        IntentSanitizer.sanitizeClassExtrasForIpc(intent);
        CloneVirtualDisplayManager.attachDisplayId(shadow, userId);
        ProxyActivityRecord.saveStub(shadow, intent, target.mActivityInfo, target.mActivityRecord, target.mUserId);
        return shadow;
    }

    private boolean shouldForceOpaqueProxy(ActivityInfo activityInfo) {
        if (activityInfo == null) {
            return false;
        }

        // Samsung Health's sign-in authenticator declares a translucent window, but
        // running it through TransparentProxyActivity leaves the proxy task top-resumed
        // while the real auth windows are focused. That stalls the sign-in flow.
        return "com.sec.android.app.shealth".equals(activityInfo.packageName)
                && "com.samsung.android.app.shealth.accounts.AuthenticatorActivity".equals(activityInfo.name);
    }

    private void finishAllActivity(int userId) {
        for (TaskRecord task : mTasks.values()) {
            for (ActivityRecord activity : task.activities) {
                if (activity.userId == userId) {
                    if (activity.finished && activity.processRecord != null
                            && activity.processRecord.bActivityThread != null && activity.token != null) {
                        try {
                            activity.processRecord.bActivityThread.finishActivity(activity.token);
                        } catch (RemoteException ignored) {
                        }
                    }
                }
            }
        }
    }

    private void discardLaunchingActivity(ActivityRecord record) {
        if (record == null) return;
        synchronized (mLaunchingActivities) {
            mLaunchingActivities.remove(record);
            mHandler.removeMessages(LAUNCH_TIME_OUT, record);
        }
        discardActivityRecord(record);
    }

    private void discardActivityRecord(ActivityRecord record) {
        if (record == null) return;
        record.finished = true;
        TaskRecord task = record.task;
        if (task != null) {
            synchronized (task.activities) {
                task.activities.remove(record);
            }
        }
    }

    private boolean isProcessAlive(ActivityRecord record) {
        if (record == null || record.processRecord == null
                || record.processRecord.bActivityThread == null) return false;
        try {
            IBinder binder = record.processRecord.bActivityThread.asBinder();
            return binder != null && binder.isBinderAlive();
        } catch (Throwable ignored) {
            return false;
        }
    }

    ActivityRecord newActivityRecord(Intent intent, ActivityInfo info, IBinder resultTo,
                                     int userId) {
        ActivityRecord targetRecord = ActivityRecord.create(intent, info, resultTo, userId);
        synchronized (mLaunchingActivities) {
            mLaunchingActivities.add(targetRecord);
            Message obtain = Message.obtain(mHandler, LAUNCH_TIME_OUT, targetRecord);
            mHandler.sendMessageDelayed(obtain, LAUNCH_PENDING_TIMEOUT_MS);
        }
        return targetRecord;
    }

    private ActivityRecord findActivityRecordByComponentName(int userId, ComponentName
            componentName) {
        ActivityRecord record = null;
        for (TaskRecord next : mTasks.values()) {
            if (userId == next.userId) {
                for (ActivityRecord activity : next.activities) {
                    if (!activity.finished && activity.component != null
                            && activity.component.equals(componentName)) {
                        record = activity;
                        break;
                    }
                }
            }
        }
        return record;
    }

    private ActivityRecord findActivityRecordByToken(int userId, IBinder token) {
        ActivityRecord record = null;
        if (token != null) {
            for (TaskRecord next : mTasks.values()) {
                if (userId == next.userId) {
                    for (ActivityRecord activity : next.activities) {
                        if (activity.token == token) {
                            record = activity;
                            break;
                        }
                    }
                }
            }
        }
        return record;
    }

    private TaskRecord findTaskRecordByTaskAffinityLocked(int userId, String taskAffinity) {
        synchronized (mTasks) {
            for (TaskRecord next : mTasks.values()) {
                if (userId == next.userId && (next.taskAffinity == null
                        ? taskAffinity == null : next.taskAffinity.equals(taskAffinity)))
                    return next;
            }
            return null;
        }
    }

    private TaskRecord findTaskRecordByTokenLocked(int userId, IBinder token) {
        synchronized (mTasks) {
            for (TaskRecord next : mTasks.values()) {
                if (userId == next.userId) {
                    for (ActivityRecord activity : next.activities) {
                        if (activity.token == token) {
                            return next;
                        }
                    }
                }
            }
            return null;
        }
    }

    public void onActivityCreated(ProcessRecord processRecord, int taskId, IBinder
            token, ActivityRecord record) {
        synchronized (mLaunchingActivities) {
            mLaunchingActivities.remove(record);
            mHandler.removeMessages(LAUNCH_TIME_OUT, record);
        }
        if (record.finished) {
            // A timed-out proxy can still arrive late. Do not resurrect its Activity/task after
            // the host has already received a failure and possibly started a retry.
            try {
                processRecord.bActivityThread.finishActivity(token);
            } catch (RemoteException finishError) {
                Slog.w(TAG, "Could not finish late Activity for an expired launch", finishError);
            }
            return;
        }
        synchronized (mTasks) {
            synchronizeTasks();
            TaskRecord taskRecord = mTasks.get(taskId);
            if (taskRecord == null) {
                int displayId = CloneVirtualDisplayManager.getDisplayId(record.userId);
                if (displayId == android.view.Display.INVALID_DISPLAY) {
                    Slog.e(TAG, "Activity created without a live clone display; task tracking will reject it. userId="
                            + record.userId + " taskId=" + taskId);
                }
                taskRecord = new TaskRecord(taskId, record.userId, displayId,
                        ComponentUtils.getTaskAffinity(record.info));
                taskRecord.rootIntent = record.intent;
                mTasks.put(taskId, taskRecord);
            }
            record.token = token;
            record.processRecord = processRecord;
            record.task = taskRecord;
            taskRecord.addTopActivity(record);
            Log.d(TAG, "onActivityCreated : " + record.component.toString());
        }
    }

    /**
     * Remove a launch that failed before Activity creation. This is keyed by the private request
     * id rather than Binder identity because the ActivityRecord crosses the process boundary as
     * a BinderProxy. It also prevents an immediate retry from attaching itself to a failed,
     * still-pending launch record.
     */
    public void onActivityLaunchFailed(String launchRequestId) {
        if (launchRequestId == null || launchRequestId.isEmpty()) return;
        synchronized (mLaunchingActivities) {
            Iterator<ActivityRecord> iterator = mLaunchingActivities.iterator();
            while (iterator.hasNext()) {
                ActivityRecord record = iterator.next();
                if (!record.removeLaunchRequestId(launchRequestId)) continue;
                if (!record.hasLaunchRequestIds()) {
                    iterator.remove();
                    mHandler.removeMessages(LAUNCH_TIME_OUT, record);
                    record.finished = true;
                }
                Slog.i(TAG, "Cleared failed pending Activity launch: request=" + launchRequestId
                        + " component=" + record.component);
                return;
            }
        }
    }

    public void onActivityResumed(int userId, IBinder token) {
        synchronized (mTasks) {
            synchronizeTasks();
            ActivityRecord activityRecord = findActivityRecordByToken(userId, token);
            if (activityRecord == null) {
                return;
            }
            Log.d(TAG, "onActivityResumed : " + activityRecord.component.toString());
            activityRecord.task.removeActivity(activityRecord);
            activityRecord.task.addTopActivity(activityRecord);
            for (String requestId : activityRecord.consumeLaunchRequestIds()) {
                reportLaunchResult(requestId, userId,
                        activityRecord.info != null ? activityRecord.info.packageName : null,
                        true, "Guest Activity reached RESUMED.");
            }
        }
    }

    public void onActivityDestroyed(int userId, IBinder token) {
        synchronized (mTasks) {
            synchronizeTasks();
            ActivityRecord activityRecord = findActivityRecordByToken(userId, token);
            if (activityRecord == null) {
                return;
            }
            activityRecord.finished = true;
            Log.d(TAG, "onActivityDestroyed : " + activityRecord.component.toString());
            activityRecord.task.removeActivity(activityRecord);
        }
    }

    public void onFinishActivity(int userId, IBinder token) {
        synchronized (mTasks) {
            synchronizeTasks();
            ActivityRecord activityRecord = findActivityRecordByToken(userId, token);
            if (activityRecord == null) {
                return;
            }
            activityRecord.finished = true;
            Log.d(TAG, "onFinishActivity : " + activityRecord.component.toString());
        }
    }

    public String getCallingPackage(IBinder token, int userId) {
        synchronized (mTasks) {
            synchronizeTasks();
            ActivityRecord activityRecordByToken = findActivityRecordByToken(userId, token);
            if (activityRecordByToken != null) {
                ActivityRecord resultTo = findActivityRecordByToken(userId, activityRecordByToken.resultTo);
                if (resultTo != null) {
                    return resultTo.info.packageName;
                }
                // Privacy: if we can't resolve the "resultTo" link, fall back to the
                // current virtual activity package rather than leaking the host package.
                if (activityRecordByToken.info != null && activityRecordByToken.info.packageName != null) {
                    return activityRecordByToken.info.packageName;
                }
            }
            // Android returns null when there is no calling activity. Returning the
            // host package here only leaks host identity without helping the guest.
            return BlackBoxCore.getAppPackageName();
        }
    }

    public ComponentName getCallingActivity(IBinder token, int userId) {
        synchronized (mTasks) {
            synchronizeTasks();
            ActivityRecord activityRecordByToken = findActivityRecordByToken(userId, token);
            if (activityRecordByToken != null) {
                ActivityRecord resultTo = findActivityRecordByToken(userId, activityRecordByToken.resultTo);
                if (resultTo != null) {
                    return resultTo.component;
                }
                // Privacy: fall back to the current virtual activity (best-effort).
                if (activityRecordByToken.component != null) {
                    return activityRecordByToken.component;
                }
            }
            String appPkg = BlackBoxCore.getAppPackageName();
            if (appPkg != null) {
                return new ComponentName(appPkg, ProxyActivity.P0.class.getName());
            }
            return null;
        }
    }

    private static String takeLaunchRequestId(Intent intent) {
        if (intent == null) return null;
        String requestId = intent.getStringExtra(LauncherActivity.EXTRA_LAUNCH_REQUEST_ID);
        intent.removeExtra(LauncherActivity.EXTRA_LAUNCH_REQUEST_ID);
        return requestId;
    }

    public static void reportLaunchResult(String requestId, int userId, String packageName,
                                          boolean success, String detail) {
        if (requestId == null || requestId.isEmpty()) return;
        try {
            Intent acknowledgement = new Intent(LauncherActivity.ACTION_GUEST_LAUNCH_RESULT)
                    .setPackage(BlackBoxCore.getHostPkg())
                    .putExtra(LauncherActivity.EXTRA_LAUNCH_REQUEST_ID, requestId)
                    .putExtra(LauncherActivity.EXTRA_LAUNCH_SUCCESS, success)
                    .putExtra(LauncherActivity.EXTRA_LAUNCH_USER_ID, userId)
                    .putExtra(LauncherActivity.EXTRA_LAUNCH_PACKAGE, packageName)
                    .putExtra(LauncherActivity.EXTRA_LAUNCH_DETAIL, detail);
            BlackBoxCore.getContext().sendBroadcast(acknowledgement);
            Slog.d(TAG, "Published launch acknowledgement: request=" + requestId
                    + " userId=" + userId + " package=" + packageName + " success=" + success);
        } catch (Throwable error) {
            Slog.e(TAG, "Could not publish guest launch acknowledgement", error);
        }
    }

    /**
     * Keep the engine's own task records authoritative. Android's recent-task list is not a
     * reliable source for secondary-display/virtual-user tasks and can omit live guest tasks on
     * modern Android releases. Prune finished/dead guest activities and tasks tied to a released
     * or replaced VirtualDisplay, so a later tap cannot be swallowed by a stale task record.
     */
    private void synchronizeTasks() {
        synchronized (mTasks) {
            Iterator<Map.Entry<Integer, TaskRecord>> taskIterator = mTasks.entrySet().iterator();
            while (taskIterator.hasNext()) {
                TaskRecord task = taskIterator.next().getValue();
                int currentDisplayId = CloneVirtualDisplayManager.getDisplayId(task.userId);
                boolean staleDisplay = currentDisplayId == android.view.Display.INVALID_DISPLAY
                        || task.displayId != currentDisplayId;
                synchronized (task.activities) {
                    Iterator<ActivityRecord> activityIterator = task.activities.iterator();
                    while (activityIterator.hasNext()) {
                        ActivityRecord activity = activityIterator.next();
                        if (staleDisplay || activity.finished || !isProcessAlive(activity)) {
                            activity.finished = true;
                            activityIterator.remove();
                        }
                    }
                }
                if (staleDisplay || task.activities.isEmpty()) {
                    Slog.i(TAG, "Pruned stale guest task: taskId=" + task.id + " userId=" + task.userId
                            + " oldDisplay=" + task.displayId + " currentDisplay=" + currentDisplayId);
                    taskIterator.remove();
                }
            }
        }
    }
}
