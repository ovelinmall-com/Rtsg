package top.niunaijun.blackbox.identity;

import java.util.Properties;
import java.util.Random;
import java.util.UUID;
import java.util.HashMap;

import top.niunaijun.blackbox.app.GuestTrace;
import top.niunaijun.blackbox.utils.CloneStateFiles;

/**
 * One random Advertising ID (GAID) per clone, generated once and kept forever for that clone
 * (uninstalling and reinstalling the SAME clone slot keeps its id; a brand-new clone gets a new one).
 * Stored the same way as the display and sensor profiles: a file under the host's files dir, so the
 * host process, :black and every clone process read the same value.
 */
public final class GuestAdvertisingId {

    private GuestAdvertisingId() {
    }

    private static String generate(int userId) {
        // Real GAIDs are a random (type 4) UUID. Seed on userId + time so two clones created in the
        // same millisecond still differ.
        Random random = new Random(userId * 1_000_003L ^ System.nanoTime());
        long hi = random.nextLong();
        long lo = random.nextLong();
        hi &= ~(0xFL << 12);
        hi |= (0x4L << 12); // version 4
        lo &= ~(0x3L << 62);
        lo |= (0x2L << 62); // variant 2
        return new UUID(hi, lo).toString();
    }

    /** Called when a clone is deleted, so a NEW clone later given the same (recycled) userId
     *  never inherits the deleted clone's advertising id. */
    public static void clear(int userId) {
        CloneStateFiles.delete("adid_" + userId);
    }

    public static String idFor(int userId) {
        try {
            Properties saved = CloneStateFiles.read("adid_" + userId);
            String existing = saved == null ? null : saved.getProperty("id");
            if (existing != null && existing.length() == 36) return existing;
        } catch (Throwable ignored) {
        }
        String fresh = generate(userId);
        try {
            HashMap<String, String> state = new HashMap<>();
            state.put("id", fresh);
            CloneStateFiles.write("adid_" + userId, state);
        } catch (Throwable ignored) {
        }
        GuestTrace.log("adid", "generated advertising id for clone " + userId);
        return fresh;
    }
}
