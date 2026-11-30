# Atbara via Android's official Test Location Provider

Iskander declares `android.permission.ACCESS_MOCK_LOCATION` so Android's Developer-options
**Select mock location app** picker can list it. The Android picker filters candidates by this
requested permission. Select **Iskander** there; the currently selected app shown on the device
may still be another mock-location utility.

Iskander registers a custom test provider named `Gps` (capital G) using the public
`LocationManager.addTestProvider` / `setTestProviderLocation` APIs. The host publishes only the
fixed Atbara coordinates (17.70217, 33.98638). Android marks those `Location` objects as mock.

## Per-clone access policy

- Every clone is denied location by default.
- The Copies screen provides an **Atbara location for this clone only** switch.
- At most one virtual clone is allow-listed at a time. Enabling another clone stops the previously
  selected clone before assigning the new allow-list entry. Disabling a selected clone revokes its
  virtual fine/coarse/background location permission and stops its process.
- Permission checks, AppOps checks, and the supported `LocationManager` hooks use the same
  clone-scoped gate. A clone with no active Atbara selection receives permission denied and no
  fallback to the handset's physical location.
- The host provider must be verified and ready before a clone can be allow-listed. If the provider
  is not ready, every clone remains denied.

This policy controls apps running **inside Iskander**. Iskander cannot revoke Android location
permissions from unrelated apps installed outside Iskander; manage those in Android's own App info
→ Permissions settings.

## Device setup

1. Enable Developer options on Android.
2. Open Developer options → **Select mock location app** → choose **Iskander**.
3. Open Iskander → Settings → Location for cloned apps.
4. Grant Iskander foreground location permission and tap **Enable Atbara**.
5. Open Copies and enable the Atbara switch for the one clone being tested. All other clones remain
   denied.

Tap **Stop** in the Settings card to remove the test provider. If Android reports that mock-provider
access is denied, reselect Iskander in Developer options and retry.

## Scope and limitations

- The normal phone GPS provider is not intentionally replaced. The virtual `ILocationManagerProxy`
  maps supported standard provider requests from the selected clone to Iskander's test provider.
- The Android mock marker remains visible (`Location.isMock()` is true); it is not concealed.
- Apps that use Google Play services' fused-location API exclusively are not guaranteed to work
  through this `LocationManager` bridge.
- Background location is gated by the same selected-clone switch; host foreground permission alone
  does not grant a clone access.
- This is a BlackBox process-level permission boundary, not a separate Android UID or full OS
  sandbox. Unhooked vendor APIs and device-specific behavior still require on-device testing.
- The project has not been built or tested on a physical device in this environment.
