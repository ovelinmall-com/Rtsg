# OVELIN SPACE

Native Android app for locally importing APKs, recording app metadata, and managing files in a private workspace.

## What works in this build

- Kotlin, Jetpack Compose, and a local Room/SQLite database.
- Arabic RTL and English LTR interface.
- Lists installed apps and imports their available base/split APK files into app-private storage.
- Imports a selected APK through Android's document picker, reads its package/version metadata, and records the signer's SHA-256 certificate fingerprint.
- File manager for the private workspace: search, folders, rename, copy, move-to-root, details, and delete.
- Storage and RAM summaries.
- Local import logs and schema for app, instance, settings, and storage records.
- Virtual app instances via the embedded BlackBox engine (create, open, stop, delete).
- Clone-scoped MediaStore galleries: imported photos/videos and files saved by a cloned app are stored under a per-virtual-user directory; the host workspace library is separate. The photo/video picker is routed to the current clone's gallery namespace.
- Internal per-clone screen profiles: dynamically generated pixel resolution, density, logical dp
  viewport and orientation. A permanent Room reservation ledger prevents reuse after clone deletion.
  The launch path creates an Android VirtualDisplay for each clone, checks the actual Android
  pixel/density metrics before starting the app, rejects incomplete/invalid display bindings, and
  routes guest Activities to that display. GuestTrace records each cloned Activity's display id,
  real DisplayMetrics, and Resources metrics; `PASS` requires both metrics sources to match.
  An in-app preview can attach to the same VirtualDisplay. Sensor scenario strings are QA labels only.
- Per-clone random Build/Android-ID profile generation is enabled and saved once per virtual user.
  Telephony, Wi-Fi, Bluetooth, camera, microphone, and sensor APIs are not blanket-redacted by the
  temporary privacy patch; their normal Android permission and OS behavior still applies.

## Virtual app cloning

Cloning uses the embedded **BlackBox** virtualization engine (Apache-2.0, see `Bcore/LICENSE-BlackBox-Apache-2.0`). Each clone is a separate virtual user that holds one installed copy of the app with its own data. Use *Apps → Clone*, then manage copies in the *Instances* tab (open, stop, delete).

- **The app's own process always runs 32-bit** (packaging only `armeabi-v7a` native libs forces this). Most cloned apps still ship 32-bit code and work fine; an app that ships ONLY 64-bit native libraries cannot be cloned and the clone screen says so instead of showing a black screen.
- **The number of clones is bound by free storage and RAM**

### Changes made to the upstream engine

- Removed `LogSender` (it uploaded logcat and device info to a third-party server) and `closecode/Entry` (loaded an `inject.so` from app data). `sendLogs` is now a no-op.
- Removed the native `AntiDetection` module (it auto-installed hooks hiding root and virtual-environment traces from apps).
- The per-clone Build/Android-ID profile is generated once and persisted by virtual user. This is a QA profile, not a certified or carrier-provisioned handset identity; the engine does not create a working SIM subscription.
- Android's normal permission rules, API restrictions, OEM services, native libraries, Play Integrity, and system-owned UI remain outside this app-process virtualization layer.
- The engine still uses hidden-API access (FreeReflection). It cannot run without it.

## Storage and privacy

- Imported APKs and app icons remain under this app's private files directory.
- APK selection uses Android's Storage Access Framework; the app does not request broad shared-storage access.
- Installed-app discovery uses `QUERY_ALL_PACKAGES`. Distribution through Google Play would require meeting Google's package-visibility policy; this build is delivered as a sideloadable test APK.
- The signer fingerprint identifies the certificate presented by Package Manager. It is not a malware scan, trust verdict, or guarantee that an APK is safe.
- Uninstalling OVELIN SPACE removes its private workspace under Android's normal app-data rules.

## Build

Open this directory as a native Android Gradle project, or push it to the `main` branch of the linked GitHub repository. The GitHub Actions workflow (JDK 21, NDK 27.0.12077973) builds `app-debug.apk` and attaches it to a versioned Release.

The automatically produced APK is debug-signed for testing. It is not a production/Play Store signing artifact.

## Clone screen and profile QA

The display path is verified against Android's own `Display.getRealMetrics()` when a clone starts and logs the real Activity/Resources metrics when each guest Activity is created. The workspace here has no Android SDK, emulator, or device, so APK build and runtime checks must still be completed on a supported phone. See `docs/clone-data-isolation-and-privacy-qa.md`.

## Launch and native-service stability repair

The latest source includes an acknowledgement-based guest launch hand-off, retryable splash
failures, early bind-failure tracing, failed-request cleanup across the ActivityManager Binder,
stale task cleanup by clone VirtualDisplay ID, launch-token propagation across the proxy process,
and serialized Tor/VPN native teardown. See
`docs/launch-display-tor-repair.md` for details and validation limits. The source audits do not
replace an Android Gradle build or on-device runtime test.
