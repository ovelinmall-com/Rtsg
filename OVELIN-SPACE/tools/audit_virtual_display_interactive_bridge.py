#!/usr/bin/env python3
"""Source-level regression checks for the interactive per-clone display bridge."""
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
checks = {
    "VirtualDisplay surface attach": (
        ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/display/CloneVirtualDisplayManager.java",
        "handle.display.setSurface(surface)",
    ),
    "VirtualDisplay surface restore": (
        ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/display/CloneVirtualDisplayManager.java",
        "handle.display.setSurface(fallback",
    ),
    "main-process bridge lookup": (
        ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/display/CloneVirtualDisplayManager.java",
        "clone-display-bridge",
    ),
    "guest process display mapping": (
        ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/app/BActivityThread.java",
        "bindProcessDisplayId(appConfig.userId, cloneDisplayId)",
    ),
    "ProxyActivity display mapping": (
        ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/proxy/ProxyActivity.java",
        "bindProcessDisplayInfo(",
    ),
    "DEFAULT_DISPLAY query redirect": (
        ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/fake/service/IDisplayManagerProxy.java",
        "requestedId != Display.DEFAULT_DISPLAY",
    ),
    "display enumeration isolation": (
        ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/fake/service/IDisplayManagerProxy.java",
        "return new int[]{activeId}",
    ),
    "WindowManager size/density remapping": (
        ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/fake/service/IWindowManagerProxy.java",
        "getInitialDisplayDensity",
    ),
    "TextureView surface output": (
        ROOT / "app/src/main/java/com/ovelin/space/ui/WorkspaceScreens.kt",
        "Surface(surfaceTexture)",
    ),
    "display-targeted gesture": (
        ROOT / "app/src/main/java/com/ovelin/space/display/CloneDisplayAccessibilityService.kt",
        ".setDisplayId(displayId)",
    ),
    "gesture capability enabled": (
        ROOT / "app/src/main/res/xml/clone_display_accessibility_service.xml",
        'android:canPerformGestures="true"',
    ),
    "no accessibility window-content permission": (
        ROOT / "app/src/main/res/xml/clone_display_accessibility_service.xml",
        'android:canRetrieveWindowContent="false"',
    ),
    "private bridge provider": (
        ROOT / "app/src/main/AndroidManifest.xml",
        'android:authorities="${applicationId}.clone-display-bridge"',
    ),
}
failed = []
for name, (path, needle) in checks.items():
    data = path.read_text(encoding="utf-8") if path.exists() else ""
    ok = needle in data
    print(("PASS" if ok else "FAIL") + "  " + name)
    if not ok:
        failed.append(name)
if failed:
    print("\nMissing checks: " + ", ".join(failed))
    sys.exit(1)
print(f"\n{len(checks)} source checks passed.")
