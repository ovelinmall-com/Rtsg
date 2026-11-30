# Per-clone Tor routing — integrated source stage

## Intended behavior

Each cloned instance stores `useTor` independently before BlackBox installs the package. At launch, BlackBox creates the app's host-side `:pN` process and calls `VirtualCloneNetworkPolicy.applyForVirtualUser()` from `BActivityThread.initProcess()` before the guest `Application`, providers, or app code are bound.

- **Tor OFF:** bind that guest process to Android's normal default network. If Iskander's own VPN is active, bind explicitly to the physical Wi-Fi/mobile/Ethernet underlay so the clone is not captured by Iskander's Tor VPN. If a different user-selected VPN is active and Iskander's VPN is not, preserve that normal default route instead of silently bypassing it.
- **Tor ON:** require the embedded Tor engine, TUN forwarder, and the exact recorded Iskander VPN `Network` to be ready; bind the guest process to that precise network; verify the binding; and register a per-process network-loss callback. A lost VPN network causes the selected guest process to terminate rather than switch to the default route.

The app's VPN allow-list captures the Iskander package UID. BlackBox's guest processes have separate host PIDs/processes even though they share the same host UID. Process-scoped `ConnectivityManager.bindProcessToNetwork()` is used to select the network per clone process. The `allowBypass()` flag is required so OFF processes can bind to the underlying physical network.

## Data path

1. `EmbeddedTorController` binds the bundled Guardian Project `TorService` and waits for its `STATUS_ON` event.
2. A local SOCKS5 no-auth handshake confirms the Tor SOCKS listener is accepting connections.
3. `TorRoutingVpnService` establishes a VPN TUN with IPv4 and IPv6 default routes and an internal DNS mapping address.
4. The bundled Hev TUN-to-SOCKS native bridge receives the TUN file descriptor and forwards supported traffic to the local Tor SOCKS5 listener. The service uses `udp: 'udp'`; Tor SOCKS5 does not provide general UDP relay, so UDP-dependent app features may fail. UDP is not intentionally sent directly outside the tunnel.
5. The service discovers and records the newly-created VPN `Network`, then makes an HTTPS request through that exact `Network` to Tor Project's check endpoint. It marks the data plane ready only if the returned JSON says `IsTor == true`.
6. A watchdog polls the Hev native forwarder and Tor SOCKS listener. If either disappears, it tears down the VPN. Tor-selected guest processes are pinned to that VPN `Network`; their process-local loss guard terminates them when the network disappears.
7. On a user tap to open a Tor-selected clone, the UI requests Android VPN consent if needed, starts Tor automatically, and launches the queued clone only after the controller reports the complete verified route as READY. If permission or startup fails, that clone remains closed.

## Current code paths

- `app/src/main/java/com/ovelin/space/network/EmbeddedTorController.kt` — embedded Tor lifecycle, SOCKS check, Android VPN permission-gated start, state handling.
- `app/src/main/java/com/ovelin/space/network/TorRoutingVpnService.kt` — TUN setup, Hev bridge, exact VPN `Network` discovery, Tor egress verification, watchdog and teardown.
- `app/src/main/java/com/ovelin/space/network/HevNativeBridge.kt` — reflection bridge to Hev's JNI service.
- `Bcore/src/main/java/top/niunaijun/blackbox/network/VirtualCloneNetworkPolicy.java` — per-user policy, process binding and fail-closed network-loss guard.
- `Bcore/src/main/java/top/niunaijun/blackbox/app/BActivityThread.java` — applies the route before guest app initialization.
- `app/src/main/java/com/ovelin/space/engine/BlackBoxEngine.kt` — persists per-clone selection and blocks launch unless the route is fully ready.
- `app/src/main/java/com/ovelin/space/ui/WorkspaceApp.kt` — automatically starts Tor and queues the protected clone when the user opens it.

## Important limits and conditions

- Android requires the user to approve `VpnService.prepare()` the first time. The app cannot bypass that system consent screen.
- Android normally allows only one active VPN per Android user/profile. Iskander refuses to replace another VPN; disconnect another VPN first.
- Tor SOCKS5 does not provide a general UDP relay. UDP/QUIC, some calls, games, and other UDP-only app features may not work over this Tor path. The implementation does not promise UDP support.
- `allowBypass()` is required for Tor-OFF clone processes. A hostile cloned app that deliberately uses Android's low-level socket/process-network binding APIs could attempt to override the process binding. This stage does not yet interpose every possible guest API/native socket route, so it is not certified against adversarial apps that intentionally bypass the configured route.
- This design assumes the BlackBox guest processes remain separate OS processes. It routes by process, not by Android UID or virtual user alone. Components hosted by an unexpected shared process must be checked in an actual build.
- VPN loss and service stop are designed to fail closed. This has not yet been verified against OEM-specific behavior on a physical phone.
- An app can still expose identity through accounts, cookies, device identifiers, GPS, or other channels. Tor only changes network routing; it does not make the app or device anonymous in every sense.

## Validation status

The source-level audit and Java policy harness validate wiring and process-policy branches only. They do not execute Tor, Hev, the Android VPN framework, DNS, IPv6, or app traffic. This environment does not have Gradle, an Android SDK, `android.jar`, or a physical test device, so an APK build and end-to-end egress/leak test cannot be reported as complete. Treat this as an integrated implementation candidate, not a production-certified privacy guarantee, until it is built and tested on-device with both a Tor-ON and Tor-OFF clone concurrently.

## Upstream references

- Android process network binding: https://developer.android.com/reference/android/net/ConnectivityManager#bindProcessToNetwork(android.net.Network)
- Android VPN and bypass behavior: https://developer.android.com/develop/connectivity/vpn
- Guardian Project Tor Android: https://github.com/guardianproject/tor-android
- WGTunnel Hev TUN-to-SOCKS bridge: https://github.com/WireGuard/wgtunnel


## Data-plane implementation notes (2026-11-30)

- The app uses Guardian Project `tor-android` as an embedded Tor daemon and WG Tunnel's `hevtunnel` AAR as a native TUN-to-SOCKS packet forwarder. `hevtunnel` is declared as `runtimeOnly` because the integration calls its stable JNI entry points reflectively; the dependency's published `1.12.0` release is dated 2026-11-29.
- The bridge targets `com.wgtunnel.hevtunnel.TProxyService` and calls `TProxyStartService(String, int)`, `TProxyIsRunning()`, and `TProxyStopService()`. The upstream source declares these methods as `@JvmStatic external` and loads `hev-socks5-tunnel`.
- The Hev config uses standard SOCKS5 UDP relay mode. Tor does not implement SOCKS5 UDP ASSOCIATE, so UDP-only application functions may fail while Tor is enabled. Do not change this to direct UDP or any fallback; that would violate the no-leak requirement. TCP flows remain routed through Tor.
- The service does not mark Tor ready merely because the daemon/SOCKS listener starts. It starts Hev over the Android TUN, finds the VPN `Network`, and requires an HTTPS request through that exact `Network` to the Tor Project check endpoint to return `IsTor=true`. A 5-second watchdog checks both local SOCKS and native forwarder health.
- Android's `bindProcessToNetwork` is process-scoped. BlackBox's guest processes are separate `:pN` OS processes even though they share the host UID; policy is applied before guest Application/provider initialization. This provides process-level routing for ordinary apps, but it is not a kernel-enforced per-clone UID boundary: hostile guest code that explicitly binds its own process/socket to another visible `Network` may bypass the process default. Device testing is required before describing this as a tamper-proof kill switch.
- A VPN permission prompt is required once. Only one Android VPN can be active for the current user/profile; the service refuses to replace another VPN.

- Native teardown only invokes `TProxyStopService()` after `TProxyStartService()` reported success. This avoids loading the JNI library during a path where the native forwarder was never started.
