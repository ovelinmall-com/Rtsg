# Atbara via Android's official Test Location Provider

Iskander registers a custom test provider named `Gps` (capital G) using the public
`LocationManager.addTestProvider` / `setTestProviderLocation` APIs. The host publishes
only the fixed Atbara coordinates (17.70217, 33.98638). The framework-generated
`Location` delivered to clients is identified as a mock location by Android.

The virtual `ILocationManagerProxy` maps standard `gps`, `network`, and `passive`
requests from cloned apps to `Gps`; it does not replace the phone's normal
GPS or network providers for other apps. Before registering, Iskander checks exact provider IDs. Android's built-in IDs are lower-case (`gps`, `network`, `passive`, `fused`);
`Gps` is case-distinct from `gps` on standard AOSP Android. AOSP's location service compares
these reserved identifiers using exact string equality before deciding whether to remove a real
provider. Iskander also refuses to overwrite an already-existing exact `Gps` provider unless its
own preferences record that it registered that test provider previously. On heavily customized
OEM Android builds, provider-service behavior can differ, so the final guarantee still requires
testing on the target phone. The mock provider is therefore used by the cloned-app
path routed through Iskander without replacing the phone's original providers.

## Device setup

1. Enable Developer options on Android.
2. Open Developer options and set **Select mock location app** to **Iskander**.
3. Open Iskander → Settings → Location for cloned apps.
4. Grant Iskander foreground location permission, then tap **Enable Atbara**.
5. Clone/launch the app and grant the location permission inside its virtual permission flow.

Tap **Stop** in the same settings card to remove the test provider. If Android reports
that mock-provider access is denied, reselect Iskander in Developer options and retry.

## Scope and limitations

- The normal phone GPS provider is not replaced. Iskander routes supported Android
  `LocationManager` calls from virtual apps to the custom provider.
- The Android mock marker remains visible (`Location.isMock()` is true). This is
  intentional and not concealed.
- Apps that use Google Play services' fused-location API exclusively are not guaranteed
  to work through this `LocationManager` bridge.
- Background location delivery is not configured; only foreground fine/coarse access
  is requested by the host app.
- The project has not been built or tested on a physical device in this environment.
