#!/usr/bin/env python3
"""Static regression checks for launch hand-off, stale tasks, and native Tor teardown.

This is intentionally a source audit. It does not replace Gradle compilation or device tests.
"""
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]

def read(path: str) -> str:
    return (ROOT / path).read_text(encoding="utf-8")

launcher = read("Bcore/src/main/java/top/niunaijun/blackbox/app/LauncherActivity.java")
stack = read("Bcore/src/main/java/top/niunaijun/blackbox/core/system/am/ActivityStack.java")
record = read("Bcore/src/main/java/top/niunaijun/blackbox/core/system/am/ActivityRecord.java")
proxy_record = read("Bcore/src/main/java/top/niunaijun/blackbox/proxy/record/ProxyActivityRecord.java")
hcallback = read("Bcore/src/main/java/top/niunaijun/blackbox/fake/service/HCallbackProxy.java")
proxy_activity = read("Bcore/src/main/java/top/niunaijun/blackbox/proxy/ProxyActivity.java")
tor = read("app/src/main/java/com/ovelin/space/network/EmbeddedTorController.kt")
vpn = read("app/src/main/java/com/ovelin/space/network/TorRoutingVpnService.kt")
bind_thread = read("Bcore/src/main/java/top/niunaijun/blackbox/app/BActivityThread.java")
activity_manager = read("Bcore/src/main/java/top/niunaijun/blackbox/fake/frameworks/BActivityManager.java")
activity_manager_service = read("Bcore/src/main/java/top/niunaijun/blackbox/core/system/am/BActivityManagerService.java")
aidl = read("Bcore/src/main/aidl/top/niunaijun/blackbox/core/system/am/IBActivityManagerService.aidl")

checks = [
    ("Launcher registers the acknowledgement receiver before dispatch", launcher.index("registerLaunchResultReceiver();") < launcher.index("bindIntent(getIntent());")),
    ("Launcher assigns unique request IDs and waits for explicit acknowledgement", "UUID.randomUUID().toString()" in launcher and "ACTION_GUEST_LAUNCH_RESULT" in launcher and "LAUNCH_ACK_TIMEOUT_MS" in launcher),
    ("Launcher no longer relies on onPause/onResume to finish splash", "protected void onPause()" not in launcher and "protected void onResume()" not in launcher),
    ("Launcher surfaces an actionable retry after failure or timeout", "showLaunchFailure(" in launcher and "btn_launch_retry" in launcher and "إعادة المحاولة" in (ROOT / "Bcore/src/main/res/layout/activity_launcher.xml").read_text(encoding="utf-8")),
    ("Engine ActivityRecord retains launch IDs but strips them from the guest Intent", "addLaunchRequestId(intent.getStringExtra" in record and "intent.removeExtra(LauncherActivity.EXTRA_LAUNCH_REQUEST_ID)" in record),
    ("ProxyActivityRecord transports launch IDs across process boundary", "ArrayList<String> launchRequestIds" in proxy_record and '"_B_|_launch_request_ids_"' in proxy_record and "new ArrayList<>(launchRequestIds)" in proxy_record),
    ("HCallbackProxy preserves launch IDs when it rebuilds the trampoline", "stubRecord.mLaunchRequestIds" in hcallback and "ProxyActivityRecord.saveStub(intent, launchIntentForPackage" in hcallback),
    ("Failed guest binding no longer requeues the same main-looper message forever", "bindApplication returned without initialization" in hcallback and "not requeueing" in hcallback and "sendMessageAtFrontOfQueue" in hcallback),
    ("HCallbackProxy records bind and launch failures in GuestTrace", "GuestTrace.log(\"bind\", \"FAIL:" in hcallback and "reportProxyLaunchFailure" in hcallback),
    ("ActivityStack acknowledges only resumed or successfully reused/delivered tasks", "Guest Activity reached RESUMED." in stack and "Existing guest task moved to front." in stack and "New Intent delivered to an existing guest Activity." in stack),
    ("ActivityStack rejects a stale task bound to a different display", "taskRecord.displayId != cloneDisplayId" in stack and "synchronizeTasks();" in stack),
    ("ActivityStack prunes stale process/task records before reusing them", "private void synchronizeTasks()" in stack and "!isProcessAlive(activity)" in stack and "taskIterator.remove()" in stack),
    ("Dispatch errors remove the launching record and return failure", "discardLaunchingActivity(record);" in stack and "return -1;" in stack),
    ("ProxyActivity reports early display/routing dispatch failures", "ActivityStack.reportLaunchResult(requestId" in proxy_activity and "guestLaunchDispatched" in proxy_activity),
    ("Tor shutdown waits for STOPPING and for the Tor worker thread to exit", "torStoppingSignal.await()" in tor and "getDeclaredField(\"torThread\")" in tor and "thread.isAlive" in tor),
    ("Tor shutdown does not deadlock by waiting for runLock before unbinding", "waiting for runLock to become unlocked before unbinding would deadlock" in tor and "awaitTorNativeThreadExit(TOR_NATIVE_STOP_WAIT_MS)" in tor),
    ("Tor refuses overlapping restart before previous native worker exits", "awaitTorNativeThreadExit(TOR_NATIVE_RESTART_WAIT_MS)" in tor and "Refusing to overlap TorService instances" in tor),
    ("Tor VPN startup and teardown share one lifecycle mutex", "tunnelLifecycleMutex.withLock" in vpn and "private val tunnelLifecycleMutex = Mutex()" in vpn),
    ("VPN destroy marks cancellation and avoids native teardown outside the mutex", "destroyRequested = true" in vpn and "Never stop Hev or close the descriptor outside the lifecycle mutex" in vpn),
    ("Cancelled VPN startup performs non-cancellable cleanup after setup releases the lock", "withContext(NonCancellable + Dispatchers.IO)" in vpn and "if (destroyRequested)" in vpn),
    ("Guest bind callback always opens its ConditionVariable, including on exceptions", "finally" in bind_thread.split("public void bindApplication", 1)[1].split("private Object createBindApplicationData", 1)[0] and "conditionVariable.open();" in bind_thread.split("public void bindApplication", 1)[1].split("private Object createBindApplicationData", 1)[0]),
    ("GuestTrace starts before package lookup and context creation", bind_thread.split("public synchronized void handleBindApplication", 1)[1].index("GuestTrace.begin(packageName, processName, -1);") < bind_thread.split("public synchronized void handleBindApplication", 1)[1].index("getPackageInfo(")),
    ("Early package/context failures are recorded in GuestTrace", "FAIL: package lookup threw" in bind_thread and "FAIL: package context / display resource setup" in bind_thread and 'GuestTrace.log("bind", "FAIL: " + detail)' in bind_thread),
    ("Pending launches expire with an explicit failure before the launcher timeout", "LAUNCH_PENDING_TIMEOUT_MS = 14_000L" in stack and "sendMessageDelayed(obtain, LAUNCH_PENDING_TIMEOUT_MS)" in stack and "record.consumeLaunchRequestIds()" in stack and "did not reach creation before the launch deadline" in stack),
    ("Late Activity creation after a launch timeout is immediately finished", "if (record.finished)" in stack and "finishActivity(token)" in stack),
    ("Failed launch cleanup is exposed over the activity-manager Binder contract", "onActivityLaunchFailed(String launchRequestId);" in aidl and "service.onActivityLaunchFailed(launchRequestId);" in activity_manager),
    ("Activity-manager service resolves failed launch cleanup to the calling clone", "findProcessByPid(callingPid)" in activity_manager_service and "onActivityLaunchFailed(launchRequestId)" in activity_manager_service),
    ("ActivityStack removes a failed pending request by its request ID", "removeLaunchRequestId(launchRequestId)" in stack and "!record.hasLaunchRequestIds()" in stack),
    ("HCallbackProxy clears failed pending state before notifying the launcher", "onActivityLaunchFailed(requestId);" in hcallback and hcallback.index("onActivityLaunchFailed(requestId);") < hcallback.index("ActivityStack.reportLaunchResult(requestId,")),
    ("ProxyActivity clears failed pending state on early display dispatch failure", "onActivityLaunchFailed(requestId);" in proxy_activity),
]

failed = []
for label, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'} - {label}")
    if not ok:
        failed.append(label)
print(f"\n{len(checks) - len(failed)}/{len(checks)} static repair checks passed")
if failed:
    sys.exit(1)
print("NOTE: Source checks only. Build and real-device validation are still required.")
