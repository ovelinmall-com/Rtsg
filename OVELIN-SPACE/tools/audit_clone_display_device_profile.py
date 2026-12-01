#!/usr/bin/env python3
"""Static checks for per-clone screen metrics, profile persistence, and non-redacted device APIs."""
from pathlib import Path
import sys
ROOT = Path(__file__).resolve().parents[1]
checks = {
    "random per-clone Build/Android-ID profile is generated at clone creation": (
        "app/src/main/java/com/ovelin/space/engine/BlackBoxEngine.kt",
        "DeviceSpoofManager.saveRandomProfile(userId, identity?.manufacturer, identity?.model)"),
    "random profile generator persists its generated values": (
        "Bcore/src/main/java/top/niunaijun/blackbox/fake/device/DeviceSpoofManager.java",
        "putString(KEY_FINGERPRINT + userId, profile.fingerprint)"),
    "Android ID getter serves the clone profile": (
        "Bcore/src/main/java/top/niunaijun/blackbox/fake/service/AndroidIdProxy.java",
        "DeviceSpoofManager.getAndroidIdForCurrentUser()"),
    "screen profile is generated uniquely at clone creation": (
        "app/src/main/java/com/ovelin/space/engine/BlackBoxEngine.kt",
        "VirtualEnvironmentProfileFactory.reserveUnique(dao, instanceId, userId)"),
    "each launch uses the clone's saved screen tuple": (
        "app/src/main/java/com/ovelin/space/engine/BlackBoxEngine.kt",
        "getVirtualEnvironmentReservation(instance.id)"),
    "Android VirtualDisplay validates actual pixel/density metrics": (
        "Bcore/src/main/java/top/niunaijun/blackbox/display/CloneVirtualDisplayManager.java",
        "verifyRealDisplay(androidDisplay, widthPx, heightPx, densityDpi)"),
    "same-UID provider transfers the full display snapshot": (
        "app/src/main/java/com/ovelin/space/display/CloneDisplayBridgeProvider.java",
        "getDisplaySnapshotBundle(userId)"),
    "proxy activity binds expected metrics before guest launch": (
        "Bcore/src/main/java/top/niunaijun/blackbox/proxy/ProxyActivity.java",
        "bindProcessDisplayInfo("),
    "guest activity metrics are checked at runtime": (
        "Bcore/src/main/java/top/niunaijun/blackbox/app/GuestTrace.java",
        "verifyActivityDisplay(a)"),
    "incomplete cross-process display snapshots are rejected": (
        "Bcore/src/main/java/top/niunaijun/blackbox/display/CloneVirtualDisplayManager.java",
        "widthPx <= 0 || heightPx <= 0 || densityDpi <= 0"),
    "guest Activity Resources must match before a full PASS is reported": (
        "Bcore/src/main/java/top/niunaijun/blackbox/display/CloneVirtualDisplayManager.java",
        'resourcesPass ? "PASS" : "PARTIAL_RESOURCES_MISMATCH"'),
    "stale or invalid Android VirtualDisplays are not reused": (
        "Bcore/src/main/java/top/niunaijun/blackbox/display/CloneVirtualDisplayManager.java",
        "display.isValid()"),
    "DEFAULT_DISPLAY queries route to the active clone": (
        "Bcore/src/main/java/top/niunaijun/blackbox/fake/service/IDisplayManagerProxy.java",
        "args[0] = activeId"),
    "WindowManager size/density queries route to the active clone": (
        "Bcore/src/main/java/top/niunaijun/blackbox/fake/service/IWindowManagerProxy.java",
        "getInitialDisplayDensity"),
    "guest hardware redaction layer is absent": (
        "Bcore/src/main/java/top/niunaijun/blackbox/fake/device/GuestHardwarePrivacyPolicy.java",
        None),
}
failed=[]
for label,(rel,needle) in checks.items():
    path=ROOT/rel
    if needle is None:
        ok=not path.exists()
    else:
        ok=path.exists() and needle in path.read_text(encoding="utf-8")
    print(("PASS" if ok else "FAIL")+" - "+label)
    if not ok: failed.append(label)
# Confirm the broad temporary redaction guards were removed from the guest API proxies.
for rel in [
    "Bcore/src/main/java/top/niunaijun/blackbox/fake/service/ITelephonyManagerProxy.java",
    "Bcore/src/main/java/top/niunaijun/blackbox/fake/service/IPhoneSubInfoServiceProxy.java",
    "Bcore/src/main/java/top/niunaijun/blackbox/fake/service/IWifiManagerProxy.java",
    "Bcore/src/main/java/top/niunaijun/blackbox/fake/service/IWifiScannerProxy.java",
]:
    source=(ROOT/rel).read_text(encoding="utf-8")
    ok="GuestHardwarePrivacyPolicy" not in source
    print(("PASS" if ok else "FAIL")+" - no blanket device-data redaction in "+Path(rel).name)
    if not ok: failed.append(rel)
if failed:
    print("\nFailed: "+"; ".join(failed)); sys.exit(1)
print(f"\n{len(checks)+4} source checks passed.")
print("LIMIT: source checks do not substitute for an APK build or on-device tests.")
