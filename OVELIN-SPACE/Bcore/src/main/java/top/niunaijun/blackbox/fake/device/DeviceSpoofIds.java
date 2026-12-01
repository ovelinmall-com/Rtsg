package top.niunaijun.blackbox.fake.device;

import java.lang.reflect.Method;

/**
 * Compatibility shell for old call sites. Synthetic IMEI/MEID/IMSI/ICCID/MAC generation is
 * disabled: a clone receives an unavailable value rather than a fabricated hardware identity.
 */
public final class DeviceSpoofIds {
    public static final Object NO_MATCH = new Object();

    public final String imei1 = "";
    public final String imei2 = "";
    public final String meid = "";
    public final String imsi = "";
    public final String iccid = "";
    public final String wifiMac = "";
    public final String bluetoothMac = "";
    public final String board = "";
    public final String hardware = "";
    public final String buildId = "";
    public final String bootloader = "";
    public final String incremental = "";

    private DeviceSpoofIds() {
    }

    public static DeviceSpoofIds generate(int userId, DeviceSpoofProfile profile) {
        return null;
    }

    public static DeviceSpoofIds get(int userId) {
        return null;
    }

    public static void clear(int userId) {
        // There are no generated per-clone radio or hardware identifiers to clear.
    }

    public static DeviceSpoofIds current() {
        return null;
    }

    public static Object intercept(Method method, Object[] args) {
        return NO_MATCH;
    }
}
