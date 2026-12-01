package top.niunaijun.blackbox.proxy.record;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.IBinder;

import java.util.ArrayList;

import top.niunaijun.blackbox.core.system.am.ActivityRecord;

import top.niunaijun.blackbox.utils.compat.BundleCompat;


public class ProxyActivityRecord {
    public int mUserId;
    public ActivityInfo mActivityInfo;
    public Intent mTarget;
    public IBinder mActivityRecord;
    public ArrayList<String> mLaunchRequestIds;

    public ProxyActivityRecord(int userId, ActivityInfo activityInfo, Intent target, IBinder activityRecord) {
        mUserId = userId;
        mActivityInfo = activityInfo;
        mTarget = target;
        mActivityRecord = activityRecord;
    }

    public static void saveStub(Intent shadow, Intent target, ActivityInfo activityInfo,
                                IBinder activityRecord, int userId) {
        ArrayList<String> requestIds = null;
        if (activityRecord instanceof ActivityRecord) {
            requestIds = ((ActivityRecord) activityRecord).snapshotLaunchRequestIds();
        }
        saveStub(shadow, target, activityInfo, activityRecord, userId, requestIds);
    }

    /**
     * Rebuilds the trampoline record without losing launch acknowledgements when the Binder
     * crosses into a clone process (where ActivityRecord is a remote Binder proxy, not a Java
     * ActivityRecord instance).
     */
    public static void saveStub(Intent shadow, Intent target, ActivityInfo activityInfo,
                                IBinder activityRecord, int userId,
                                ArrayList<String> launchRequestIds) {
        shadow.putExtra("_B_|_user_id_", userId);
        shadow.putExtra("_B_|_activity_info_", activityInfo);
        shadow.putExtra("_B_|_target_", target);
        BundleCompat.putBinder(shadow, "_B_|_activity_record_v_", activityRecord);
        if (launchRequestIds != null && !launchRequestIds.isEmpty()) {
            shadow.putStringArrayListExtra("_B_|_launch_request_ids_", new ArrayList<>(launchRequestIds));
        } else {
            shadow.removeExtra("_B_|_launch_request_ids_");
        }
    }

    public static ProxyActivityRecord create(Intent intent) {
        int userId = intent.getIntExtra("_B_|_user_id_", 0);
        ActivityInfo activityInfo = intent.getParcelableExtra("_B_|_activity_info_");
        Intent target = intent.getParcelableExtra("_B_|_target_");
        IBinder activityRecord = BundleCompat.getBinder(intent, "_B_|_activity_record_v_");
        ProxyActivityRecord record = new ProxyActivityRecord(userId, activityInfo, target, activityRecord);
        record.mLaunchRequestIds = intent.getStringArrayListExtra("_B_|_launch_request_ids_");
        return record;
    }
}
