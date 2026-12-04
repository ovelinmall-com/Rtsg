package top.niunaijun.blackbox.fake.device;

import java.security.SecureRandom;

/**
 * Plausible, per-clone chipset / GPU identity strings: the SOC/platform name a "device info" app
 * shows, and the GL_RENDERER / GL_VENDOR strings any graphics-using app can read. Each catalog entry
 * is a real, long-used chipset/GPU pairing (so the combination looks ordinary), picked per clone.
 */
final class SocIdentityGenerator {

    static final class SocProfile {
        final String platform;       // ro.board.platform / ro.hardware
        final String chipname;       // ro.chipname (marketing SOC name)
        final String glRenderer;
        final String glVendor;

        SocProfile(String platform, String chipname, String glRenderer, String glVendor) {
            this.platform = platform;
            this.chipname = chipname;
            this.glRenderer = glRenderer;
            this.glVendor = glVendor;
        }
    }

    // Each row is one real, internally-consistent chipset+GPU pairing in common use for years.
    private static final String[][] CATALOG = {
            {"mt6765", "Helio P35", "Mali-G52", "ARM"},
            {"mt6768", "Helio G85", "Mali-G52 MC2", "ARM"},
            {"mt6785", "Helio G90T", "Mali-G76 MC4", "ARM"},
            {"sm6225", "Snapdragon 680", "Adreno 610", "Qualcomm"},
            {"sm6375", "Snapdragon 695", "Adreno 619", "Qualcomm"},
            {"sm6150", "Snapdragon 675", "Adreno 612", "Qualcomm"},
            {"exynos850", "Exynos 850", "Mali-G52 MC1", "ARM"},
            {"sdm439", "Snapdragon 439", "Adreno 505", "Qualcomm"},
    };

    private SocIdentityGenerator() {
    }

    static SocProfile generate(SecureRandom random) {
        // A real device's GL_RENDERER string is identical across every unit of the same chipset --
        // it names the GPU model, not an individual device. So the generated value is used exactly
        // as a real one would read, with no per-clone suffix: two clones that land on the same
        // catalog row look exactly like two real phones sharing that chipset, which is normal and
        // expected, not a sign of virtualization.
        String[] row = CATALOG[random.nextInt(CATALOG.length)];
        return new SocProfile(row[0], row[1], row[2], row[3]);
    }
}
