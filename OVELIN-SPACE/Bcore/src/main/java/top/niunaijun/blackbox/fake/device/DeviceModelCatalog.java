package top.niunaijun.blackbox.fake.device;

import java.security.SecureRandom;
import java.util.Locale;

/**
 * Real, currently-sold device identities across several manufacturers, used so clones don't all end
 * up looking like the same one or two phones (the old default always returned "Google Pixel 6", and
 * the only alternative preset was a single fixed Samsung model). Each entry's brand/device/product
 * are a real, internally-consistent combination for that model, so the identity holds together the
 * way a real device's would.
 */
final class DeviceModelCatalog {

    private static final class Entry {
        final String manufacturer, brand, model, device, product, androidVersion;
        Entry(String manufacturer, String brand, String model, String device, String product, String androidVersion) {
            this.manufacturer = manufacturer;
            this.brand = brand;
            this.model = model;
            this.device = device;
            this.product = product;
            this.androidVersion = androidVersion;
        }
    }

    private static final Entry[] CATALOG = {
            new Entry("Samsung", "samsung", "Galaxy A15", "a15", "a15xx", "14"),
            new Entry("Samsung", "samsung", "Galaxy S23", "dm3q", "dm3qxx", "14"),
            new Entry("Xiaomi", "Xiaomi", "Redmi Note 13", "garnet", "garnet", "14"),
            new Entry("Google", "google", "Pixel 7a", "lynx", "lynx", "14"),
            new Entry("OnePlus", "OnePlus", "OnePlus Nord CE3", "parker", "OP5929L1", "14"),
            new Entry("OPPO", "OPPO", "Reno 10", "OP5706", "OP5706", "14"),
            new Entry("vivo", "vivo", "Y27s", "PD2311", "PD2311", "13"),
            new Entry("itel", "itel", "itel A70", "itel-A667L", "A667L", "13"),
            new Entry("Tecno", "TECNO", "Spark 10", "TECNO-KI5k", "TECNO-KI5k", "13"),
            new Entry("realme", "realme", "realme C55", "RMX3710", "RMX3710", "13"),
            new Entry("Motorola", "motorola", "moto g84", "bronzeg", "bronzeg", "14"),
            new Entry("HONOR", "HONOR", "Honor X9b", "DUA-LX9", "DUA", "14"),
    };

    private static final String[] BUILD_PREFIXES = {
            "SP1A", "SQ3A", "TP1A", "TQ3A", "UP1A", "UQ1A", "AP3A", "AP4A", "BP1A",
    };
    private static final char[] SERIAL_CHARS = "0123456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();

    private DeviceModelCatalog() {
    }

    static int size() {
        return CATALOG.length;
    }

    /** A random catalog entry's identity. androidId is left blank; the caller generates and stores
     *  the real per-clone one separately (it is not derived from the catalog). */
    static DeviceSpoofProfile randomProfile(SecureRandom random) {
        Entry entry = CATALOG[random.nextInt(CATALOG.length)];
        String buildTag = BUILD_PREFIXES[random.nextInt(BUILD_PREFIXES.length)]
                + "." + (210000 + random.nextInt(60000)) + "." + (1 + random.nextInt(30));
        String fingerprint = entry.brand.toLowerCase(Locale.US) + "/" + entry.product + "/"
                + entry.device + ":" + entry.androidVersion + "/" + buildTag + "/"
                + (1000000 + random.nextInt(8999999)) + ":user/release-keys";
        StringBuilder serial = new StringBuilder(10 + random.nextInt(3));
        for (int i = 0; i < serial.capacity(); i++) {
            serial.append(SERIAL_CHARS[random.nextInt(SERIAL_CHARS.length)]);
        }
        return new DeviceSpoofProfile(entry.manufacturer, entry.brand, entry.model, entry.device,
                entry.product, fingerprint, serial.toString(), "");
    }
}
