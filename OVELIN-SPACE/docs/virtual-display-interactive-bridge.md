# Interactive per-clone VirtualDisplay bridge

## What changed

- The UI process owns each clone's Android `VirtualDisplay` and retains an `ImageReader` sink as a headless fallback.
- The clone card now has a **View display** action. Its `TextureView` receives the VirtualDisplay output by attaching a `Surface` created from the view's `SurfaceTexture`; closing the preview restores the fallback sink.
- Single-finger touch paths in the preview are scaled from the preview bounds to the clone's reserved pixel dimensions. After the finger is lifted, Android 11/API 30 and later dispatches that gesture with `GestureDescription.Builder.setDisplayId()` to the clone's actual logical display id. This is a real routed gesture, but it is replayed after release rather than streamed as live pointer events.
- The gesture bridge is an opt-in AccessibilityService. It requests gesture capability only and does not request window-content retrieval. The user must enable it in Android Accessibility settings before touch forwarding is available.
- A private same-UID `CloneDisplayBridgeProvider` exposes the main process' display-id registry to BlackBox's `:server` and `:pN` processes. This fixes the process-boundary problem: `ActivityStack` can resolve the display created by the UI process instead of consulting an empty process-local static map.
- In each guest process, `ProxyActivity` and `BActivityThread` bind the user-to-display mapping before guest code runs. `IDisplayManagerProxy` routes `getDisplayInfo(DEFAULT_DISPLAY)` to the clone display and limits display enumeration to that clone. `IWindowManagerProxy` remaps the standard initial/base size and density queries as well.

## Runtime requirements and limits

- Secondary-display Activity launch must be supported by the Android build and permitted for the Iskander package.
- Touch forwarding requires Android 11/API 30+ and that Iskander's AccessibilityService be explicitly enabled by the user. Android/OEM policy can still reject gestures on a particular virtual display; the UI reports service state but only a device test can prove gesture delivery.
- This is a real display-output surface and a display-targeted accessibility gesture path. It does not create a fully independent Android virtual device: system-owned permission dialogs, IME surfaces, `Resources.getSystem()`, private framework APIs, and apps that bypass DisplayManager/WindowManager may still expose primary-device/system data.
- The display registry provider is private and only accepts a user id from same-UID callers. It returns only the display id already created in the main process.

## Validation

Source audit checks verify the SurfaceTexture route, `setSurface` attach/detach lifecycle, same-UID process bridge, process mapping, display-query hooks, and AccessibilityService configuration. No Android SDK, Gradle wrapper, emulator, ADB, or physical device is included in this workspace, so this source package has not been APK-built or runtime-tested here.
