# Per-clone display and profile behavior

## Current behavior

- Every clone reserves a separate immutable viewport record in Room when it is created.
- The viewport generator creates different pixel width, pixel height, density, orientation, and QA sensor-scenario labels from bounded ranges. A permanent unique screen-key ledger prevents a deleted clone's tuple from being reused.
- The existing per-clone Build/Android-ID profile generator is enabled again. It generates a profile once for the virtual user and the saved profile is reused by that clone's guest processes.
- Telephony, Wi-Fi, Bluetooth, camera, microphone, and sensor service calls are no longer blanket-redacted by the temporary privacy QA layer. The underlying Android permission model still applies, and Android/OEM restrictions remain in force.
- Each clone launch creates an Android-owned VirtualDisplay using the exact reserved width, height, and density. Startup verifies the real `Display.getRealMetrics()` result before launching the app.
- The private display-provider bridge sends the display id and exact metrics into BlackBox `:server` / `:pN` processes. The mapping is applied before guest app code starts.
- `GuestTrace` checks every guest Activity's actual display id, real DisplayMetrics, and Activity Resources metrics. `PASS` requires the display id and both metric sources to match the reservation; a real-display match with window/compatibility-adjusted Activity Resources is labeled `PARTIAL_RESOURCES_MISMATCH`, and a wrong/missing display is `FAIL`.
- An incomplete or invalid display snapshot is rejected before guest launch; the engine does not substitute the handset's physical display.
- The Iskander preview can attach a visible TextureView surface to the same VirtualDisplay; when closed, the ImageReader fallback remains attached so the display stays alive.

## Important limits

- The runtime checks are source-integrated but need an APK build and real-device verification on each supported Android/OEM version.
- Android may reject secondary-display Activity launches on some devices. If it does, Iskander returns an error and does not fall back to the handset's physical display.
- `Resources.getSystem()`, hidden framework APIs, native libraries, vendor services, system-owned dialogs, and APIs outside the installed hooks can still report platform-level values. The runtime Activity check exposes metric mismatches in the trace rather than claiming universal interception.
- The QA sensor scenario labels in the profile database are metadata only; they do not synthesize accelerometer, gyroscope, magnetometer, proximity, or light sensor events.
- The random Build/Android-ID profile is not a real certified handset identity. Android's own telephony permission restrictions remain effective; this layer does not create a working SIM or carrier subscription.

## Validation performed in this workspace

- Source-level audits validate the generation, reservation, display launch, provider handoff, and guest Activity metrics diagnostic paths.
- A deterministic high-volume model test exercises 10,000 unique generated display tuples and the persistent uniqueness ledger.
- This workspace has no Gradle executable/wrapper, Android SDK, emulator, ADB, or attached Android device. Therefore no APK build or on-device runtime test has been completed here.
