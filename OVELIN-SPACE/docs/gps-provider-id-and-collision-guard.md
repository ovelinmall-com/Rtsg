# Provider ID `Gps` and collision guard

Iskander's custom Android Test Location Provider ID is exactly `Gps` (capital G).
It is intentionally not `gps` (lowercase), which is Android's built-in GPS provider ID.

The enable path:
- protects the built-in `gps`, `network`, `passive`, and `fused` IDs by exact-name checks;
- checks the provider registry for an exact `Gps` collision;
- refuses to register if an exact `Gps` provider already exists and Iskander has no recorded ownership;
- never calls `addTestProvider` when an exact `Gps` provider is already present;
- routes only virtual-app requests for standard provider IDs to `Gps` through the Iskander proxy.

The disable path removes only the exact provider ID that Iskander recorded as owned. It does not
remove `gps`, `network`, `passive`, or `fused`.

A migration cleanup removes the former `Gpps` test provider only when the previous build's
ownership preference is present.

On standard AOSP Android, the reserved-provider checks are exact string comparisons, so `Gps`
does not equal `gps`. Some OEMs modify location internals; test the final build on the actual target
Android version before relying on this behavior.
