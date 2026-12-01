# Internal QA display-profile reservations

Each new Iskander clone receives one immutable synthetic QA display profile. Profiles are generated
on demand from bounded mobile-display constraints rather than selected from a short fixed catalog.
The generator computes pixel dimensions, logical dp viewport, density, and orientation together.
Sensor entries remain scenario labels for test planning only.

## Generator constraints

- Even panel width: 720–1600 px.
- Aspect ratio: 1.650–2.450, sampled in 0.001 increments.
- Density: 220–700 dpi.
- Accepted portrait logical viewport: 320–480 dp wide and 640–1100 dp high.
- Landscape profiles use the same tuple with both pixel and dp axes swapped.
- The resulting candidate space is very large, but finite. It is not literally infinite, nor does
  the generator claim that every generated tuple is a commercially shipped device panel.
- This is a domain-constrained QA generator, not a machine-learning model trained on a verified
  device-panel dataset. Training claims would require a curated, sourced dataset and validation.

## Uniqueness and persistence

- Screen identity is unique by `(screenWidthPx, screenHeightPx, densityDpi)`.
- Room's `reserved_screen_specs` ledger is the final authority and uses an atomic transaction.
- If a random candidate collides with an earlier reservation, generation retries.
- Reservation rows are retained after clone deletion; deleting the clone does not release its screen
  tuple.
- Reservations are stored in `ovelin-space.db` under Iskander's private app storage.
- Reservations survive clone deletion while that database remains intact. Clearing Iskander app data
  or uninstalling Iskander removes the database and therefore its history.

## Runtime boundary — important

The reserved screen tuple is now consumed when the clone launches. Iskander creates a private Android
`VirtualDisplay` for that BlackBox user, then routes the clone's proxy and guest Activities to the
OS-assigned display ID. The display is released on stop/delete and launch fails closed when Android
does not support or allow the route. Runtime wiring and limitations are documented in
[`virtual-display-qa-lab.md`](virtual-display-qa-lab.md).

Sensor scenario entries remain labels for internal QA planning only. They do not inject fabricated
sensor readings or alter Android `Build` properties. The VirtualDisplay is a real secondary display,
not a replacement for `Display.DEFAULT_DISPLAY`; an app that explicitly queries the primary display
or uses global system resources can still observe the handset's physical display. The current display
surface is headless and does not yet provide an interactive touch-forwarded preview in the Iskander UI.

## Launch impact

Profile allocation happens only during clone creation. Clone launch loads the reserved row and creates
the per-user Android VirtualDisplay; it does not regenerate the profile. Android/OEM support and
actual target-APK behavior still need physical-device testing.

## Database migration

Existing version-4 reservations are migrated to version 5. Pixel dimensions for legacy rows are
reconstructed from their existing dp and density values; a unique screen-only ledger then prevents
future reuse.
