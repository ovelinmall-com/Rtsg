#!/usr/bin/env python3
"""Source-level safety/structure audit for the opt-in Android VirtualDisplay QA lab."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "app/src/main/AndroidManifest.xml"
HOST = ROOT / "app/src/main/java/com/ovelin/space/qa/QaVirtualDisplayHostActivity.kt"
PROBE = ROOT / "app/src/main/java/com/ovelin/space/qa/QaVirtualDisplayProbeActivity.kt"
SCREENS = ROOT / "app/src/main/java/com/ovelin/space/ui/WorkspaceScreens.kt"
ENGINE = ROOT / "app/src/main/java/com/ovelin/space/engine/BlackBoxEngine.kt"

manifest_text = MANIFEST.read_text(encoding="utf-8")
host = HOST.read_text(encoding="utf-8")
probe = PROBE.read_text(encoding="utf-8")
screens = SCREENS.read_text(encoding="utf-8")
engine = ENGINE.read_text(encoding="utf-8")
ET.parse(MANIFEST)

checks = {
    "manifest XML parses": True,
    "host activity is private": '.qa.QaVirtualDisplayHostActivity"\n            android:exported="false"' in manifest_text,
    "probe activity is private": '.qa.QaVirtualDisplayProbeActivity"\n            android:exported="false"' in manifest_text,
    "real VirtualDisplay is created from the reserved pixel/density tuple": all(
        token in host for token in (
            "displayManager.createVirtualDisplay(",
            "expectedWidthPx,",
            "expectedHeightPx,",
            "expectedDensityDpi,",
            "holder.surface,",
        )
    ),
    "secondary-display feature is checked before launch": "FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS" in host,
    "Android 10+ launch-policy check is used": "isActivityStartAllowedOnDisplay" in host,
    "probe is launched with the actual virtual display id": "setLaunchDisplayId(created.display.displayId)" in host,
    "probe reads actual Display metrics": "getRealMetrics(metrics)" in probe,
    "probe reads Activity Resources metrics": "resources.displayMetrics" in probe,
    "probe reads logical dp configuration": "configuration.screenWidthDp" in probe and "configuration.screenHeightDp" in probe,
    "PASS requires all measured dimensions and orientation": "allPass = resolutionPass && densityPass && resourcesPass && logicalPass && orientationPass" in probe,
    "display is released on surface destruction": "override fun surfaceDestroyed" in host and "releaseVirtualDisplay" in host,
    "display is released on Activity destruction": "override fun onDestroy" in host and "display.release()" in host,
    "only the internal QA action opens the lab": "QaVirtualDisplayHostActivity.createIntent(" in screens,
    "clone launch creates one Android VirtualDisplay per reserved profile": "CloneVirtualDisplayManager.createForUser" in engine and "getVirtualEnvironmentReservation(instance.id)" in engine,
    "BlackBox ActivityStack routes each clone user to its assigned display without fallback": "requireDisplayId(userId)" in (ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/core/system/am/ActivityStack.java").read_text(encoding="utf-8") and "withLaunchDisplay(userId, options)" in (ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/core/system/am/ActivityStack.java").read_text(encoding="utf-8"),
    "proxy Activity forwards the display id to the guest Activity": "setLaunchDisplayId(displayId)" in (ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/proxy/ProxyActivity.java").read_text(encoding="utf-8"),
    "launch failure and stop release the clone display": "CloneVirtualDisplayManager.releaseForUser(instance.instanceNumber)" in engine,
    "runtime uses Android-owned private VirtualDisplay": "createVirtualDisplay(" in (ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/display/CloneVirtualDisplayManager.java").read_text(encoding="utf-8") and "VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY" in (ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/display/CloneVirtualDisplayManager.java").read_text(encoding="utf-8"),
}

for name, ok in checks.items():
    print(f"{'PASS' if ok else 'FAIL'}  {name}")
print(f"\n{sum(checks.values())}/{len(checks)} source checks passed")
if not all(checks.values()):
    sys.exit(1)
