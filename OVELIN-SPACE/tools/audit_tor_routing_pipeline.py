#!/usr/bin/env python3
"""Static source-wiring audit for Iskander's current per-clone Tor routing stage.

This is not an APK build, Android integration test, or IP/DNS leak test.
"""
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]

def read(path: str) -> str:
    return (ROOT / path).read_text(encoding="utf-8")

policy = read("Bcore/src/main/java/top/niunaijun/blackbox/network/VirtualCloneNetworkPolicy.java")
activity = read("Bcore/src/main/java/top/niunaijun/blackbox/app/BActivityThread.java")
engine = read("app/src/main/java/com/ovelin/space/engine/BlackBoxEngine.kt")
controller = read("app/src/main/java/com/ovelin/space/network/EmbeddedTorController.kt")
vpn = read("app/src/main/java/com/ovelin/space/network/TorRoutingVpnService.kt")
bridge = read("app/src/main/java/com/ovelin/space/network/HevNativeBridge.kt")
workspace = read("app/src/main/java/com/ovelin/space/ui/WorkspaceApp.kt")
manifest = read("app/src/main/AndroidManifest.xml")
gradle = read("app/build.gradle.kts")
settings = read("settings.gradle.kts")
process_manager = read("Bcore/src/main/java/top/niunaijun/blackbox/core/system/BProcessManagerService.java")

checks = [
    ("BlackBox stores real host UID plus virtual user ID", "app.uid = Process.myUid();" in process_manager and "app.userId = userId;" in process_manager),
    ("Network policy runs before guest Application/provider binding", "VirtualCloneNetworkPolicy.applyForVirtualUser" in activity and activity.index("VirtualCloneNetworkPolicy.applyForVirtualUser") < activity.index("bindApplication(")),
    ("Tor choice persists before package installation", "setCloneTorEnabled(context, userId, useTor)" in engine and engine.index("setCloneTorEnabled(context, userId, useTor)") < engine.index("core.createUser(userId)")),
    ("Tor-selected clone launch fails closed until full route ready", "isTorRoutingReady(context)" in engine and "if (instance.useTor" in engine and engine.index("isTorRoutingReady(context)") < engine.index("launchApk(app.packageName")),
    ("Tor clone binds to the exact recorded VPN Network", "bindProcessToNetwork(vpnNetwork)" in policy and "getBoundNetworkForProcess()" in policy and "isOwnVpnNetwork" in policy),
    ("Tor VPN network loss kills only the current clone process", "Process.killProcess(Process.myPid())" in policy and "registerNetworkCallback" in policy and "onLost(Network network)" in policy),
    ("OFF clones use normal default when Iskander VPN is absent", "Network ownVpn = findOwnVpnNetwork(preferences, connectivity)" in policy and "? findPhysicalInternetNetwork(connectivity, active)" in policy and "? active" in policy),
    ("OFF clones bypass only Iskander VPN when it is active", "PHYSICAL_UNDERLAY" in policy and "DEFAULT_NETWORK" in policy and "findPhysicalInternetNetwork(connectivity, active)" in policy),
    ("Tor Android and Hev runtime dependencies are declared with the verified release", "info.guardianproject:tor-android:0.4.9.17.1" in gradle and 'runtimeOnly("com.wgtunnel:hevtunnel:1.12.0")' in gradle and "guardianproject/gpmaven" in settings),
    ("Tor service is registered as an Android VPN service", ".network.TorRoutingVpnService" in manifest and "android.net.VpnService" in manifest and "BIND_VPN_SERVICE" in manifest),
    ("Android internet/network permissions are present", "android.permission.INTERNET" in manifest and "android.permission.ACCESS_NETWORK_STATE" in manifest),
    ("VPN captures the host package and allows per-process bypass", ".addAllowedApplication(packageName)" in vpn and ".allowBypass()" in vpn),
    ("VPN includes IPv4 and IPv6 default routes", '.addRoute("0.0.0.0", 0)' in vpn and '.addRoute("::", 0)' in vpn),
    ("Hev native bridge targets the verified package and JNI methods", 'com.wgtunnel.hevtunnel.TProxyService' in bridge and "TProxyStartService" in bridge and "TProxyIsRunning" in bridge and "TProxyStopService" in bridge),
    ("Hev is loaded lazily through reflection so native initialization errors are contained", "Class.forName(BRIDGE_CLASS)" in bridge and "catch (error: Throwable)" in bridge and "implementation(\"com.wgtunnel:hevtunnel" not in gradle),
    ("TUN file descriptor is passed to Hev", "HevNativeBridge.start(configFile, established.fd)" in vpn),
    ("Tor UDP is not configured as TCP relay", "udp: 'udp'" in vpn and "udp: 'tcp'" not in vpn),
    ("Tor egress probe checks IsTor on exact VPN Network", "network.openConnection(URL(TOR_CHECK_URL))" in vpn and 'json.optBoolean("IsTor", false)' in vpn),
    ("Data plane is marked ready only after Tor egress probe", vpn.index("verifyTorExit(vpnNetwork)") < vpn.index("markTunForwarderReady(applicationContext, true)")),
    ("Watchdog tears down tunnel if forwarder/SOCKS fails", "startDataPlaneWatchdog(socksPort)" in vpn and "HevNativeBridge.isRunning()" in vpn and "probeSocks5(socksPort)" in vpn and "stopTunnelBlocking()" in vpn),
    ("Native teardown only calls Hev stop after a successful start", "if (forwarderStarted) runCatching { HevNativeBridge.stop() }" in vpn),
    ("Host process binding is restored on tunnel shutdown", "previousHostBinding" in vpn and "bindProcessToNetwork(prior)" in vpn),
    ("Other active VPN is not silently replaced", "existingVpn" in vpn and "VPN تاني شغال" in vpn),
    ("Protected clone tap starts Tor and queues auto-launch", "pendingTorLaunch = instance" in workspace and "requestTorStart()" in workspace and "TorRuntimePhase.READY" in workspace and "engine.launchInstance(pending)" in workspace),
    ("UI states per-clone Tor behavior instead of obsolete blocked status", "النسخة حتُمنع من التشغيل" not in workspace and "جاري تجهيز Tor" in workspace),
]

failed = []
for label, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'} - {label}")
    if not ok:
        failed.append(label)
print(f"\n{len(checks)-len(failed)}/{len(checks)} static checks passed")
if failed:
    sys.exit(1)
print("NOTE: Static wiring only; no APK build or live Android traffic/leak test is implied.")
