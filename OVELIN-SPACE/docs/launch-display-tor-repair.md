# Launch, VirtualDisplay, and Tor lifecycle repair

This repair is additive. It does not remove clone management, VirtualDisplay routing,
per-clone profiles, Tor, or the TUN-to-SOCKS dataplane.

## Launch hand-off and white splash

- `LauncherActivity` now creates a unique request ID for each launch and registers its private
  acknowledgement receiver before submitting the request.
- The splash no longer assumes that `onPause()`/`onResume()` indicate that an app launched. A guest
  Activity may be running on a secondary display while the host splash remains on the phone's
  primary display.
- The host waits for an explicit success acknowledgement from the engine after a guest Activity
  reaches `RESUMED`, or after a live task is successfully brought forward / receives its new Intent.
  Dispatch acceptance alone is not treated as a successful launch.
- Failure and timeout states expose a retry action instead of leaving the user on an indefinite
  white/icon screen.
- The request ID is kept in the engine-side `ActivityRecord`, stripped from the guest Intent, and
  copied into the proxy record. The ID is explicitly preserved when `HCallbackProxy` rebuilds the
  trampoline Intent across the clone process boundary.
- A guest `Application` bind that throws or returns without initialization no longer requeues the
  same main-thread transaction indefinitely. It writes a `GuestTrace` failure entry and reports
  the failure to the host launcher.
- The off-main-thread bind path now opens its `ConditionVariable` in `finally`. Previously an
  exception in the posted bind callback could leave the waiting caller blocked forever.
- `GuestTrace` starts before package lookup, context creation, and display-resource setup. Failures
  in those early steps are now recorded instead of leaving an empty trace.
- Failed proxy launches clear their pending request ID through the ActivityManager Binder contract.
  This prevents an immediate retry from being attached to a failed pending Activity record.
- Pending launches now have a 14-second deadline, just before the launcher's 15-second timeout.
  Expiry sends an explicit failure to the launcher, clears the pending request IDs, and marks the
  record finished; a late Activity is immediately finished rather than resurrecting an expired
  launch after the user has retried.
- Early proxy/display dispatch failures are also reported to the host launcher.

## Existing task and display tracking

- A task records the VirtualDisplay ID on which it was created.
- A task is not reused if its process is dead or if its display ID no longer matches the clone's
  current assigned display.
- Stale activities/tasks are pruned from the engine's own task map before a new launch is routed.
- A failed `NewIntent` delivery falls back to a fresh launch while retaining the original launch
  request token for the new Activity.

## Tor and VPN shutdown ordering

- Tor shutdown requests the normal ControlPort shutdown and waits for `STATUS_STOPPING` / `STATUS_OFF`.
- It then waits for the Tor worker thread to exit before unbinding `TorService`.
- This order matters for the pinned `tor-android` implementation: `torThread` calls
  `mainConfigurationFree()` in its `finally` block, while `runLock` is released later by
  `TorService.onDestroy()`. Waiting for `runLock` to become unlocked before unbinding would
  deadlock. The worker-thread exit is the relevant signal that native configuration cleanup has
  returned; unbinding then lets `onDestroy()` release the lock.
- If the expected library worker cannot be inspected or does not exit before the deadline, the
  code keeps the binding rather than forcibly overlapping two native Tor runs.
- VPN TUN setup and teardown are serialized by one lifecycle mutex. Destruction marks the service
  as closing, cancels normal work, and lets the in-flight startup perform non-cancellable cleanup
  after its native setup returns and releases the lifecycle lock. The service no longer closes the
  TUN descriptor or stops Hev outside that lock as a timeout fallback.

## Validation and limits

Run `python tools/audit_launch_display_tor_repair.py` for the launch/Tor source invariants. The
existing VirtualDisplay, display-resources, device-profile, and Tor-routing source audits should
also be run after changes.

These checks are static source audits. A Java/Kotlin parser pass was also performed; its compiler
runs reported unresolved Android/AndroidX/engine symbols because this workspace has no Android SDK
or dependency classpath, and no syntax diagnostics were reported. The project has no Gradle wrapper,
no installed Gradle executable, no `ANDROID_HOME` / `ANDROID_SDK_ROOT`, and no ADB/device connection.
Therefore this archive is not a compiled APK and has not been runtime-tested on the itel device.

The reported `pthread_mutex_lock called on a destroyed mutex` signature is also tracked in the
upstream Guardian Project `tor-android` repository. This project-side lifecycle change reduces
shutdown/restart races; it does not patch the prebuilt `libtor.so` binary, so it cannot certify that
an independent upstream native crash has been eliminated. See the upstream tracker:
https://github.com/guardianproject/tor-android/issues/184
