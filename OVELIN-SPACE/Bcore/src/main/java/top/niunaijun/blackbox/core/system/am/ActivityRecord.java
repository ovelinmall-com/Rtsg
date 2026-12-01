package top.niunaijun.blackbox.core.system.am;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Binder;
import android.os.IBinder;

import top.niunaijun.blackbox.core.system.ProcessRecord;
import top.niunaijun.blackbox.app.LauncherActivity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;



public class ActivityRecord extends Binder {
    public TaskRecord task;
    public IBinder token;
    public IBinder resultTo;
    public ActivityInfo info;
    public ComponentName component;
    public Intent intent;
    public int userId;
    public boolean finished;
    public ProcessRecord processRecord;
    private final Set<String> launchRequestIds = new LinkedHashSet<>();

    public synchronized void addLaunchRequestId(String requestId) {
        if (requestId != null && !requestId.isEmpty()) launchRequestIds.add(requestId);
    }

    public synchronized boolean removeLaunchRequestId(String requestId) {
        return requestId != null && launchRequestIds.remove(requestId);
    }

    public synchronized boolean hasLaunchRequestIds() {
        return !launchRequestIds.isEmpty();
    }

    public synchronized List<String> consumeLaunchRequestIds() {
        List<String> requestIds = new ArrayList<>(launchRequestIds);
        launchRequestIds.clear();
        return requestIds;
    }

    public synchronized ArrayList<String> snapshotLaunchRequestIds() {
        return new ArrayList<>(launchRequestIds);
    }

    public static ActivityRecord create(Intent intent, ActivityInfo info, IBinder resultTo, int userId) {
        ActivityRecord record = new ActivityRecord();
        record.intent = intent;
        if (intent != null) {
            // Keep the private launch token on the engine-side ActivityRecord only. Remove it
            // before ProxyActivityRecord packages the guest Intent so it never reaches the app.
            record.addLaunchRequestId(intent.getStringExtra(LauncherActivity.EXTRA_LAUNCH_REQUEST_ID));
            intent.removeExtra(LauncherActivity.EXTRA_LAUNCH_REQUEST_ID);
        }
        record.info = info;
        record.component = new ComponentName(info.packageName, info.name);
        record.resultTo = resultTo;
        record.userId = userId;
        return record;
    }


}
