# Iskander embedded Tor engine — implementation stage

## Implemented in this stage

- Added Guardian Project's `info.guardianproject:tor-android:0.4.9.17.1` dependency and Maven repository.
- Added Android `INTERNET` permission required by the upstream Tor Android integration.
- Added `EmbeddedTorController`, which binds the embedded `org.torproject.jni.TorService` inside Iskander.
- The controller waits for the upstream `STATUS_ON` event (sent after Tor reports its first client circuit established), reads the SOCKS port, then performs a local SOCKS5 no-auth negotiation against loopback.
- The SOCKS listener is retried for a bounded interval. A startup error, lost service, invalid port, failed handshake, or startup timeout produces FAILED rather than READY.
- The controller is owned by `OvelinApplication`, not the Compose screen, so screen recreation does not immediately unbind and stop Tor.
- A settings card allows a developer to start/stop the daemon and observe its state.
- Tor-selected clones remain blocked in `BlackBoxEngine.launchInstance()`; non-Tor clones keep their ordinary launch path.
- The controller now records Tor daemon readiness separately in `VirtualCloneNetworkPolicy`; this flag alone cannot open a Tor-selected clone, because TUN-forwarder and VPN readiness are also required.

## Explicitly NOT implemented

This stage does **not** send any cloned application's sockets through Tor. The READY state means only that the Tor daemon established an initial circuit and its local SOCKS5 listener passed a method-negotiation probe. It does not prove that a clone's traffic is routed through Tor and it does not prove the external IP seen by a website.

The BlackBox clones still execute under Iskander's host package/Android UID, but the process manager assigns virtual app processes to separate host `:pN` OS process slots. A process-level routing foundation now applies `ConnectivityManager.bindProcessToNetwork()` before guest app code runs. A future `VpnService` must allow bypass for OFF clone processes and route Tor-selected processes through the VPN default. The current VPN service still has no packet-forwarding data plane, so do not remove the fail-closed launch guard.

No DNS/IPv6/UDP/TCP leakage testing or real-device egress-IP test has been performed in this environment. Tor's SOCKS proxy supports TCP proxying; UDP-only app features may not work. UDP must never be sent directly as a fallback for a Tor-selected clone.

## Build / validation limitation

The source tree has no Gradle wrapper, and this environment has no Gradle executable, Android SDK, `sdkmanager`, or `adb`. Therefore no APK build, Android compilation, emulator run, or physical-device test could be completed here. `tools/audit_embedded_tor_stage.py` is a source-level audit only.

## Upstream references and notices

- Tor Android integration and current dependency instructions: https://github.com/guardianproject/tor-android
- Tor Android source license and third-party notices: https://github.com/guardianproject/tor-android/blob/master/LICENSE
- The published Maven metadata identifies the Tor Android AAR as BSD-3-Clause; the library bundles Tor and other native dependencies, so redistributions should carry all applicable upstream notices and licenses.
