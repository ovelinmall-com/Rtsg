# Tor per clone — architecture audit (2026-11-30)

## Decision

**Do not enable Tor for a selected BlackBox clone in this build.** The existing launch guard in `app/src/main/java/com/ovelin/space/engine/BlackBoxEngine.kt` must remain in place. Removing it, or starting a device-wide `VpnService`, would not satisfy the requested rule that a Tor-enabled clone uses Tor while a Tor-disabled clone keeps the normal network. It could also expose the real IP during startup or after a tunnel failure.

## Findings from this exact source tree

1. `Bcore/src/main/java/top/niunaijun/blackbox/core/system/BProcessManagerService.java` creates virtual-user bookkeeping, but sets `ProcessRecord.uid = Process.myUid()`. The virtual `userId` is stored separately in `ProcessRecord` and `AppConfig`. Therefore, virtual users are not distinct Android application UIDs.
2. Virtual processes use host process stubs such as `com.ovelin.space.bit64:p0`, allocated by `ProxyManifest.FREE_COUNT`. Different PIDs do not create different Android UIDs.
3. Android's `VpnService.Builder.addAllowedApplication()` selects an installed package name, not a BlackBox virtual `userId`. However, the source also shows that each virtual app process occupies a distinct real host process slot (`:pN`). Android's `ConnectivityManager.bindProcessToNetwork()` is process-scoped. With a VPN that explicitly allows bypass, Iskander can therefore keep OFF clone processes on the physical underlay and leave opted-in clone processes on the VPN default route. This process-routing foundation has now been added; it still needs a working VPN data plane and device validation.
4. `Bcore/src/main/java/top/niunaijun/blackbox/proxy/ProxyVpnService.java` establishes a TUN interface but its worker only sleeps and checks the file descriptor. It does not read packets from the TUN interface, forward TCP/UDP, or write responses. It is not a working VPN tunnel.
5. `BlackBoxCore.initVpnService()` itself documents and skips the stub VPN on Android API 34+ because it has no packet-forwarding implementation.
6. The existing `useTor` field and UI preference are persisted per virtual clone. `BlackBoxEngine.launchInstance()` blocks a Tor-selected clone. This is the correct fail-closed behavior until per-clone routing exists. Clones with `useTor = false` continue through the normal path.

## Why adding the Tor library alone is insufficient

Guardian Project's `tor-android` provides an Android Tor service/native Tor binary. It is a Tor engine, not a complete per-clone Android traffic router. A SOCKS endpoint or a running Tor daemon does not automatically capture traffic from an arbitrary cloned app. Traffic must be redirected to it, DNS must be handled without leaking, unsupported UDP/QUIC must not fall back to the device network, and startup must remain blocked until routing is verified.

## Current routing approach

The implementation now uses process-level network binding rather than requiring a separate Android UID for every clone. `VirtualCloneNetworkPolicy` is invoked from `BActivityThread.initProcess()` before guest application initialization. Its preference is keyed by BlackBox `userId`, and it verifies that a Tor-selected process is using the recorded Iskander VPN network. OFF clone processes can bind to a physical network while Iskander's own VPN is active.

This depends on a future `VpnService` calling `Builder.allowBypass()` and on correct process startup ordering. It is not yet tamper-proof against a guest app that deliberately calls process/socket network-binding APIs. The Tor path still needs a real TUN-to-Tor-SOCKS forwarding implementation, protected Tor upstream sockets, DNS handling, IPv6 policy, UDP fail-closed behavior, and a strict service lifecycle.

## Current behavior — verified from code

- `useTor = false`: clone can launch normally and uses the normal device network path.
- `useTor = true`: clone launch is blocked before the virtual app process is started; it cannot silently fall back to the real IP.
- The Tor Android daemon dependency/controller is included; it can report daemon/SOCKS readiness, but clone traffic is not yet routed through it.
- Process-level route policy is installed in source, but Tor-enabled clone launch is still blocked until the VPN and TUN forwarding data plane are complete.
- No APK build, packet capture, DNS leak test, IPv6 leak test, UDP/QUIC test, or physical-device test was possible in this environment.

## Validation

Run:

```bash
python3 tools/audit_tor_per_clone.py
python3 tools/audit_tor_process_isolation.py
python3 tools/audit_embedded_tor_stage.py
```

These are static source audits only. They do not replace an Android Gradle build or device-level network tests.
