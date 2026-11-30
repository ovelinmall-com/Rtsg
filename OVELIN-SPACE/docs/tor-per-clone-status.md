# Per-clone Tor option — current verified status

## Per-clone choice and process route foundation

The UI and Room database persist `useTor` per BlackBox virtual instance. The preference defaults to `false`, and migration 2→3 preserves existing instances with Tor disabled. The choice is mirrored to host-private preferences keyed by BlackBox `userId` before a virtual process starts.

BlackBox virtual clones share Iskander's Android UID, but the inspected process manager allocates separate host OS process slots (`<host-package>:pN`) and passes the virtual `userId` into each process. The new `VirtualCloneNetworkPolicy` applies a process-scoped `ConnectivityManager.bindProcessToNetwork()` policy from `BActivityThread.initProcess()` before guest app code runs.

- `useTor = false`: without Iskander's own VPN, the clone follows Android's normal default route. If Iskander's own VPN is active and its `Network` handle is verified, the clone is bound to a physical non-VPN underlay.
- `useTor = true`: requires Tor engine readiness, TUN forwarder readiness, and a verified Iskander VPN default network. If any gate is missing, process initialization is rejected.

## Runtime behavior now

- `useTor = false`: ordinary clone launch path remains available; its route policy is applied before guest app startup.
- `useTor = true`: launch remains blocked in `BlackBoxEngine.launchInstance()`. This is intentional fail-closed behavior, not an active Tor mode.
- The Guardian Project Tor Android dependency and embedded daemon controller exist. A successful SOCKS5 handshake only proves the daemon listener is ready; it does not prove any clone traffic is routed through Tor.
- `ProxyVpnService` still does not forward packets. It establishes a TUN descriptor and monitors it; no TUN-to-SOCKS data plane is implemented.

## Remaining engineering work

1. Implement a real Android `VpnService` lifecycle with `allowBypass()` and capture of the Iskander package UID.
2. Bind the Tor/VPN host process to the physical underlay before the VPN is established to avoid a Tor-to-itself routing loop.
3. Integrate and configure a maintained TUN-to-Tor-SOCKS forwarder.
4. Mark the VPN network and forwarder ready only after actual probes succeed; clear all readiness state on teardown.
5. Enforce DNS, IPv6, UDP/QUIC, native socket, process-binding and fail-closed behavior, then test on physical devices.

`docs/tor-per-clone-process-routing-stage.md` explains the process-level isolation design and its limitations. Passing `tools/audit_tor_process_isolation.py` is a source-wiring audit only; it is not a runtime egress or leak test.
