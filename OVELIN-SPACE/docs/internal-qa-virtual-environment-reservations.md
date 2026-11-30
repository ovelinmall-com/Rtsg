# Internal QA virtual-environment reservations

This feature assigns each newly created Iskander clone a random, immutable QA test profile.
It contains a viewport preset (width/height in dp, density and orientation) plus separate
synthetic scenario labels for accelerometer, gyroscope, magnetometer, proximity and light tests.

## Scope

- The profile is stored only in `ovelin-space.db` in the host app's private storage.
- The Copies screen has an internal QA viewer for each clone. It displays the reserved viewport
  preview, density/orientation, and sensor scenario labels.
- It is associated with the clone's immutable database UUID, not the reusable BlackBox user number.
- A unique database index prevents a previously reserved combination from being allocated again.
- Deleting a clone does not delete its reservation row.
- Existing DeviceSpoofManager / DeviceSpoofIds / DeviceBuildSpoofer logic is not modified.
- These are QA metadata and scenario labels. The viewer is a workspace-side preview only; it does
  not resize the Android display, inject SensorManager events, or change what a third-party guest
  app reads from Android device-identification APIs.

## Persistence boundary

Reservations survive clone deletion and recreation while the host app's private database remains
intact. Clearing Iskander app data or uninstalling Iskander removes that private database; this
implementation does not claim persistence across host-app data erasure or uninstall.

## Verification

The Copies screen displays the reserved viewport and scenario labels for each active clone. The
engine diagnostics list the same summary plus the lifetime count of all reservations. The
reservation table intentionally has no foreign key to `virtual_instances`, so deleting a clone
does not cascade to its QA history.

The QA viewer is deliberately not connected to guest-app hooks. It is intended for reviewing and
organizing internal responsive-layout/sensor test cases, not for making arbitrary cloned apps
observe simulated hardware or bypass their device-integrity checks.
