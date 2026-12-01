# Per-clone Android VirtualDisplay

## Runtime behavior

Each BlackBox virtual user is assigned the immutable screen profile reserved when the clone is created. On clone launch, `BlackBoxEngine` reads that row and creates a private Android-owned `VirtualDisplay` with the profile's exact pixel width, pixel height, and density DPI. The display is backed by an `ImageReader` surface whose listener drains rendered frames so the off-screen display can continue rendering without mirroring onto the handset's default display.

The Android-assigned display ID is stored against that BlackBox user in `CloneVirtualDisplayManager`. `ActivityStack` attaches the ID to every proxy-activity launch and supplies `ActivityOptions.setLaunchDisplayId`; `ProxyActivity` forwards that ID when it launches the guest activity. Further activities started by the guest are routed through the same per-user ActivityStack mapping. Two clones therefore do not share a display ID or display profile.

The display is created before `BlackBoxCore.launchApk`. If the profile is missing, the device does not advertise `FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS`, Android rejects launch policy, or VirtualDisplay creation fails, clone launch fails closed. It never falls back to the handset's default display. The display is released when the clone is stopped or deleted, and when launch fails.

## Per-clone Context and Resources binding

The per-user display ID and immutable pixel/density tuple are resolved in each guest process. `CloneVirtualDisplayManager.createDisplayContext()` verifies that Android exposes that real display to the process, validates its real metrics against the reserved tuple, and creates a display-associated `Context` with `Context.createDisplayContext()`. Guest package contexts and the `Application` base Context are bound to that display before `Application.onCreate()`.

The profile is applied explicitly to each guest `Resources`: pixel width/height, density DPI, density/scaled density, and the corresponding logical dp `Configuration` are derived from the immutable per-clone tuple. The binding updates the guest `ContextImpl` and its `LoadedApk` Resources cache so new Activities do not reintroduce a stale host Resources object. `AppInstrumentation` repeats the binding on every Activity before the target `onCreate()` and verifies both pixel metrics and logical dp configuration. `PackageManagerCompat` uses the same profile when it builds APK-backed theme Resources for `ActivityStack`.

A `PASS` now requires the Activity's display ID and real Android display metrics to match the reserved tuple, and its own Resources plus logical dp Configuration to match as well. A remaining `PARTIAL_RESOURCES_MISMATCH` or invalid display is treated as a binding failure instead of a success-shaped status. `Resources.getSystem()`, system-owned UI and apps using private framework paths remain outside this Context binding.

## Important platform limits

This is a real Android secondary display, not a replacement for Android's hardware default display. In each clone process, Iskander routes common `DisplayManager` display-info/enumeration calls and `WindowManager` base/initial size and density calls to the clone's real display id. The private provider bridges the display-id registry from the UI process to the separate BlackBox server and app processes. `Resources.getSystem()`, system-owned UI, permission dialogs, notifications, and apps that bypass these public display services can still expose primary-device or system data.

The clone card's **View display** action attaches a `TextureView` surface to the VirtualDisplay. The preview can be read-only; interactive touch requires Android 11/API 30+ and explicit user enablement of Iskander's AccessibilityService. The service requests gesture dispatch without window-content retrieval and forwards paths with `GestureDescription.Builder.setDisplayId()` to the selected clone display. OEM input policy may still reject a gesture; a physical-device test is required to prove behavior on the target ROM.

## QA probe

The profile dialog retains an explicit QA action. It opens Iskander's own probe Activity on a temporary VirtualDisplay and compares the probe's actual `Display.getRealMetrics()`, Activity `Resources.displayMetrics`, logical dp size, and orientation to the requested tuple. This verifies device support independently from the per-clone runtime route. A passing QA probe is not a substitute for testing the actual target APK on the target phone.

## Validation limits

Source-level checks verify the routing and lifecycle code. No Android SDK, Gradle wrapper, Gradle executable, emulator, ADB, or physical device is included in this workspace, so this environment cannot produce an APK or prove OEM runtime support. Install and test on the target device before relying on the feature.
