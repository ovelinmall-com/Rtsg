package top.niunaijun.blackbox.fake.device;

import java.lang.reflect.Method;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Locale;
import java.util.Properties;

import top.niunaijun.blackbox.app.GuestTrace;
import top.niunaijun.blackbox.utils.CloneStateFiles;

/**
 * Per-clone identity: synthetic radio/telephony identifiers (IMEI, MEID, IMSI, ICCID, a phone
 * number, Wi-Fi/Bluetooth MAC) and cosmetic hardware strings (BOARD, HARDWARE, Build ID / DISPLAY,
 * BOOTLOADER, VERSION.INCREMENTAL). Every value is generated once per clone and kept stable for that
 * clone's lifetime (see CloneStateFiles); no two clones share a value, and none of it is derived from
 * the host device's real identifiers.
 */
public final class DeviceSpoofIds {
    public static final Object NO_MATCH = new Object();

    public final String imei1;
    public final String imei2;
    public final String meid;
    public final String imsi;
    public final String iccid;
    public final String phoneNumber;
    public final String wifiMac;
    public final String bluetoothMac;
    public final String board;
    public final String hardware;
    public final String buildId;
    public final String bootloader;
    public final String incremental;
    public final String socPlatform;
    public final String socChipname;
    public final String glRenderer;
    public final String glVendor;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();
    // Realistic-looking build tags; the exact values don't need to match a real device, only to look
    // like plausible ones.
    private static final String[] BUILD_PREFIXES = {
            "SP1A", "SQ3A", "TP1A", "TQ3A", "UP1A", "UQ1A", "AP3A", "AP4A", "BP1A"
    };

    private DeviceSpoofIds(String imei1, String imei2, String meid, String imsi, String iccid,
                           String phoneNumber, String wifiMac, String bluetoothMac,
                           String board, String hardware, String buildId, String bootloader, String incremental,
                           String socPlatform, String socChipname, String glRenderer, String glVendor) {
        this.imei1 = imei1;
        this.imei2 = imei2;
        this.meid = meid;
        this.imsi = imsi;
        this.iccid = iccid;
        this.phoneNumber = phoneNumber;
        this.wifiMac = wifiMac;
        this.bluetoothMac = bluetoothMac;
        this.board = board;
        this.hardware = hardware;
        this.buildId = buildId;
        this.bootloader = bootloader;
        this.incremental = incremental;
        this.socPlatform = socPlatform;
        this.socChipname = socChipname;
        this.glRenderer = glRenderer;
        this.glVendor = glVendor;
    }

    private static String randomHex(int length) {
        char[] out = new char[length];
        for (int i = 0; i < length; i++) out[i] = HEX[RANDOM.nextInt(HEX.length)];
        return new String(out);
    }

    private static DeviceSpoofIds generateFresh(String device) {
        // IMPORTANT: every clone must get its OWN board string, even when several clones share the
        // same base profile (e.g. the default "Pixel 6" template has the same profile.device for
        // every clone that uses it) -- so a random suffix is always appended, never copied as-is.
        String base = device == null || device.isEmpty() ? "sdm" + (600 + RANDOM.nextInt(300)) : device;
        String board = base + "_" + randomHex(4);
        String hardware = board + "_" + randomHex(6);
        String release = android.os.Build.VERSION.RELEASE;
        if (release == null || release.isEmpty()) release = "14";
        String buildId = String.format(Locale.US, "%s.%02d%02d%02d.%03d",
                BUILD_PREFIXES[RANDOM.nextInt(BUILD_PREFIXES.length)],
                22 + RANDOM.nextInt(4), 1 + RANDOM.nextInt(12), 1 + RANDOM.nextInt(28), 1 + RANDOM.nextInt(60));
        String bootloader = board + "-" + randomHex(8);
        String incremental = String.valueOf(1000000L + (long) (RANDOM.nextDouble() * 8999999L));
        String imei1 = TelephonyIdentityGenerator.imei(RANDOM);
        String imei2 = TelephonyIdentityGenerator.imei(RANDOM);
        String meid = TelephonyIdentityGenerator.meid(RANDOM);
        String imsi = TelephonyIdentityGenerator.imsi(RANDOM);
        String iccid = TelephonyIdentityGenerator.iccid(RANDOM);
        String phoneNumber = TelephonyIdentityGenerator.phoneNumber(RANDOM);
        String wifiMac = TelephonyIdentityGenerator.macAddress(RANDOM);
        String bluetoothMac = TelephonyIdentityGenerator.macAddress(RANDOM);
        SocIdentityGenerator.SocProfile soc = SocIdentityGenerator.generate(RANDOM);
        return new DeviceSpoofIds(imei1, imei2, meid, imsi, iccid, phoneNumber, wifiMac, bluetoothMac,
                board, hardware, buildId, bootloader, incremental,
                soc.platform, soc.chipname, soc.glRenderer, soc.glVendor);
    }

    /** Called once when a clone is created; generates and persists its ids. */
    public static DeviceSpoofIds generate(int userId, DeviceSpoofProfile profile) {
        DeviceSpoofIds fresh = generateFresh(profile == null ? null : profile.device);
        HashMap<String, String> state = new HashMap<>();
        state.put("board", fresh.board);
        state.put("hardware", fresh.hardware);
        state.put("buildId", fresh.buildId);
        state.put("bootloader", fresh.bootloader);
        state.put("incremental", fresh.incremental);
        state.put("imei1", fresh.imei1);
        state.put("imei2", fresh.imei2);
        state.put("meid", fresh.meid);
        state.put("imsi", fresh.imsi);
        state.put("iccid", fresh.iccid);
        state.put("phoneNumber", fresh.phoneNumber);
        state.put("wifiMac", fresh.wifiMac);
        state.put("bluetoothMac", fresh.bluetoothMac);
        state.put("socPlatform", fresh.socPlatform);
        state.put("socChipname", fresh.socChipname);
        state.put("glRenderer", fresh.glRenderer);
        state.put("glVendor", fresh.glVendor);
        CloneStateFiles.write("hwids_" + userId, state);
        GuestTrace.log("ident", "generated telephony/radio identity for clone " + userId);
        return fresh;
    }

    /** Returns the ids saved for this clone, generating them once on first use if missing. */
    public static DeviceSpoofIds get(int userId) {
        Properties saved = CloneStateFiles.read("hwids_" + userId);
        if (saved != null && saved.getProperty("board") != null && saved.getProperty("imei1") != null) {
            return new DeviceSpoofIds(
                    saved.getProperty("imei1"),
                    saved.getProperty("imei2"),
                    saved.getProperty("meid"),
                    saved.getProperty("imsi"),
                    saved.getProperty("iccid"),
                    saved.getProperty("phoneNumber"),
                    saved.getProperty("wifiMac"),
                    saved.getProperty("bluetoothMac"),
                    saved.getProperty("board"),
                    saved.getProperty("hardware"),
                    saved.getProperty("buildId"),
                    saved.getProperty("bootloader"),
                    saved.getProperty("incremental"),
                    saved.getProperty("socPlatform"),
                    saved.getProperty("socChipname"),
                    saved.getProperty("glRenderer"),
                    saved.getProperty("glVendor"));
        }
        return generate(userId, null);
    }

    public static void clear(int userId) {
        CloneStateFiles.delete("hwids_" + userId);
    }

    public static DeviceSpoofIds current() {
        try {
            return get(top.niunaijun.blackbox.app.BActivityThread.getUserId());
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Called from the existing telephony/sub-info call sites that already route through this method
     * (IPhoneSubInfoProxy). Returns the per-clone generated value for a known identifier-returning
     * method, or NO_MATCH so the caller falls back to its normal handling for everything else.
     */
    public static Object intercept(Method method, Object[] args) {
        if (method == null) return NO_MATCH;
        String name = method.getName();
        if (!String.class.equals(method.getReturnType())) return NO_MATCH;
        int userId;
        try {
            userId = top.niunaijun.blackbox.app.BActivityThread.getUserId();
        } catch (Throwable error) {
            return NO_MATCH;
        }
        DeviceSpoofIds ids = get(userId);
        String lower = name.toLowerCase(Locale.US);
        if (lower.contains("imei") || lower.equals("getdeviceid") || lower.startsWith("getdeviceidwithfeature")) {
            return ids.imei1;
        }
        if (lower.contains("meid")) {
            return ids.meid;
        }
        if (lower.contains("subscriberid") || lower.contains("imsi")) {
            return ids.imsi;
        }
        if (lower.contains("iccserialnumber") || lower.contains("simserialnumber") || lower.contains("iccid")) {
            return ids.iccid;
        }
        if (lower.contains("line1number") || lower.contains("msisdn") || lower.contains("phonenumber")) {
            return ids.phoneNumber;
        }
        return NO_MATCH;
    }
}
