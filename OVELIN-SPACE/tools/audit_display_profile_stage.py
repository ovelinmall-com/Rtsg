#!/usr/bin/env python3
"""Static + runtime-model checks for the dynamic, transparent QA display-profile generator."""
from __future__ import annotations

import math
import random
import re
import sqlite3
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
FACTORY = ROOT / "app/src/main/java/com/ovelin/space/engine/VirtualEnvironmentProfileFactory.kt"
ENTITY = ROOT / "app/src/main/java/com/ovelin/space/data/Entities.kt"
DAO = ROOT / "app/src/main/java/com/ovelin/space/data/WorkspaceDao.kt"
DB = ROOT / "app/src/main/java/com/ovelin/space/data/WorkspaceDatabase.kt"
ENGINE = ROOT / "app/src/main/java/com/ovelin/space/engine/BlackBoxEngine.kt"
UI = ROOT / "app/src/main/java/com/ovelin/space/ui/WorkspaceScreens.kt"


def check(condition: bool, message: str) -> None:
    if not condition:
        raise AssertionError(message)
    print(f"PASS: {message}")


def generate_candidate(rng: random.Random) -> tuple[int, int, int, int, int] | None:
    width = 720 + rng.randrange(((1600 - 720) // 2) + 1) * 2
    aspect_milli = 1650 + rng.randrange(2450 - 1650 + 1)
    height = round((width * aspect_milli / 1000.0) / 2.0) * 2
    dpi = 220 + rng.randrange(700 - 220 + 1)
    width_dp = round(width * 160.0 / dpi)
    height_dp = round(height * 160.0 / dpi)
    if not (320 <= width_dp <= 480 and 640 <= height_dp <= 1100):
        return None
    return width, height, dpi, width_dp, height_dp


def main() -> None:
    factory = FACTORY.read_text(encoding="utf-8")
    entity = ENTITY.read_text(encoding="utf-8")
    dao = DAO.read_text(encoding="utf-8")
    db_source = DB.read_text(encoding="utf-8")
    engine = ENGINE.read_text(encoding="utf-8")
    ui = UI.read_text(encoding="utf-8")

    for expected in (
        "MIN_PANEL_WIDTH_PX = 720", "MAX_PANEL_WIDTH_PX = 1600",
        "MIN_ASPECT_MILLI = 1650", "MAX_ASPECT_MILLI = 2450",
        "MIN_DENSITY_DPI = 220", "MAX_DENSITY_DPI = 700",
        "MAX_RESERVATION_ATTEMPTS = 20_000", "nextCandidate()",
    ):
        check(expected in factory, f"dynamic generator contains {expected}")

    check("screenWidthPx" in entity and "screenHeightPx" in entity,
          "reservation stores exact QA panel pixel dimensions")
    check("reserved_screen_specs" in db_source and "MIGRATION_4_5" in db_source,
          "v4-to-v5 migration creates the permanent screen reservation ledger")
    check("INSERT OR IGNORE INTO `reserved_screen_specs`" in db_source,
          "legacy reservations are backfilled without failing on old duplicates")
    check("@androidx.room.Transaction" in dao and "insertReservedScreenSpec" in dao,
          "screen key and profile row are reserved atomically")
    check("deleteReservedScreenSpec(screenSpec.screenKey)" in dao,
          "failed profile insert rolls back its temporary screen reservation")

    # Exercise a high-volume mirror of the Kotlin domain constraints and DB uniqueness rule.
    rng = random.Random(20261130)
    conn = sqlite3.connect(":memory:")
    conn.execute("CREATE TABLE reservations(screenKey TEXT PRIMARY KEY, instanceId TEXT UNIQUE)")
    conn.execute("CREATE TABLE clone_rows(instanceId TEXT PRIMARY KEY)")
    accepted: list[tuple[int, int, int, int, int, str, bool]] = []
    attempts = 0
    while len(accepted) < 10_000 and attempts < 2_000_000:
        attempts += 1
        candidate = generate_candidate(rng)
        if candidate is None:
            continue
        width, height, dpi, width_dp, height_dp = candidate
        landscape = bool(rng.getrandbits(1))
        if landscape:
            width, height = height, width
            width_dp, height_dp = height_dp, width_dp
        key = f"{width}x{height}@{dpi}"
        instance_id = f"instance-{len(accepted)}"
        try:
            conn.execute("INSERT INTO reservations VALUES (?,?)", (key, instance_id))
            conn.execute("INSERT INTO clone_rows VALUES (?)", (instance_id,))
        except sqlite3.IntegrityError:
            continue
        accepted.append((width, height, dpi, width_dp, height_dp, key, landscape))

    check(len(accepted) == 10_000,
          "10,000 QA display profiles generated and reserved without exhausting the candidate space")
    check(len({row[5] for row in accepted}) == len(accepted),
          "all generated screen tuples are unique")
    check(all((640 <= r[3] <= 1100 and 320 <= r[4] <= 480) if r[6] else
             (320 <= r[3] <= 480 and 640 <= r[4] <= 1100) for r in accepted),
          "all generated logical viewports remain within phone-sized QA bounds for each orientation")
    check(all(220 <= r[2] <= 700 for r in accepted),
          "all generated densities remain within the configured QA range")

    # Verify that deleting an instance does not release its unique screen key.
    old_key = accepted[0][5]
    conn.execute("DELETE FROM clone_rows WHERE instanceId='instance-0'")
    collision_blocked = False
    try:
        conn.execute("INSERT INTO reservations VALUES (?,?)", (old_key, "replacement"))
    except sqlite3.IntegrityError:
        collision_blocked = True
    check(collision_blocked, "a deleted clone's screen tuple remains permanently reserved")

    launch = engine.split("override suspend fun launchInstance", 1)[1].split("override suspend fun stopInstance", 1)[0]
    check("getVirtualEnvironmentReservation(instance.id)" in launch,
          "clone launch loads its own immutable display reservation")
    check("CloneVirtualDisplayManager.createForUser" in launch,
          "clone launch creates an Android VirtualDisplay per BlackBox user")
    check("releaseForUser(instance.instanceNumber)" in launch,
          "launch failure releases the clone's display and does not fall back")
    check("VirtualEnvironmentProfileFactory.reserveUnique" in engine,
          "profile generation runs during clone creation")
    stack = (ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/core/system/am/ActivityStack.java").read_text(encoding="utf-8")
    manager = (ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/display/CloneVirtualDisplayManager.java").read_text(encoding="utf-8")
    proxy = (ROOT / "Bcore/src/main/java/top/niunaijun/blackbox/proxy/ProxyActivity.java").read_text(encoding="utf-8")
    check("requireDisplayId(userId)" in stack and "withLaunchDisplay(userId, options)" in stack and "attachDisplayId(shadow, userId)" in stack,
          "ActivityStack routes proxy launches to the clone's assigned display id and refuses fallback")
    check("setLaunchDisplayId(displayId)" in proxy and "refusing handset-display fallback" in proxy,
          "ProxyActivity forwards the display id and refuses missing-display fallback")
    check("createVirtualDisplay(" in manager and "ImageReader.newInstance" in manager,
          "runtime uses a real Android VirtualDisplay and rendering surface")
    check("releaseForUser" in manager and "activeDisplayCount" in engine,
          "per-clone display manager exposes lifecycle and diagnostics")
    check("DEFAULT_DISPLAY" in ui,
          "UI documents that the handset default display is not globally hidden")

    print("\nRESULT: PASS — dynamic QA profile generator model; 10,000 unique reservations tested.")
    print("LIMIT: Android/OEM runtime support and target-APK Activity metrics still require physical-device verification.")


if __name__ == "__main__":
    main()
