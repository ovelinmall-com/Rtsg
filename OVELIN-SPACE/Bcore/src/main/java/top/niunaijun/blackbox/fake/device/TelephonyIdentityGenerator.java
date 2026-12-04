package top.niunaijun.blackbox.fake.device;

import java.security.SecureRandom;

/**
 * Generates format-valid synthetic radio/telephony identifiers (IMEI, MEID, IMSI, ICCID, a phone
 * number, and MAC addresses). "Format-valid" matters: a clone returning a 32-character hex string
 * where an IMEI is expected, or an identical value for every clone, is both an obvious giveaway to any
 * app that validates the format and a usable cross-clone fingerprint. Every value here instead:
 *   - follows the real field's length/charset/checksum rules, so it passes an app's own validation,
 *   - is derived from the clone's own userId plus randomness, so two clones never match,
 *   - carries no connection to the host's real identifiers at all.
 * These are synthetic numbers for an isolated app sandbox, not usable to impersonate a real SIM,
 * network, or phone line.
 */
final class TelephonyIdentityGenerator {

    private TelephonyIdentityGenerator() {
    }

    private static int luhnCheckDigit(String digitsWithoutCheck) {
        int sum = 0;
        boolean doubleIt = true; // Luhn, from the rightmost digit of the body, moving left
        for (int i = digitsWithoutCheck.length() - 1; i >= 0; i--) {
            int digit = digitsWithoutCheck.charAt(i) - '0';
            if (doubleIt) {
                digit *= 2;
                if (digit > 9) digit -= 9;
            }
            sum += digit;
            doubleIt = !doubleIt;
        }
        return (10 - (sum % 10)) % 10;
    }

    static boolean isValidLuhn(String fullDigits) {
        if (fullDigits == null || fullDigits.isEmpty()) return false;
        for (int i = 0; i < fullDigits.length(); i++) {
            if (!Character.isDigit(fullDigits.charAt(i))) return false;
        }
        String body = fullDigits.substring(0, fullDigits.length() - 1);
        int expected = luhnCheckDigit(body);
        return expected == (fullDigits.charAt(fullDigits.length() - 1) - '0');
    }

    private static String digits(SecureRandom random, int count) {
        StringBuilder sb = new StringBuilder(count);
        for (int i = 0; i < count; i++) sb.append((char) ('0' + random.nextInt(10)));
        return sb.toString();
    }

    // A handful of real, long-used Type Allocation Codes (the first 8 digits of a real IMEI identify
    // the phone model/manufacturer, not an individual device) so the IMEI's prefix looks ordinary.
    private static final String[] TACS = {
            "35328111", "35916005", "86234504", "01215300", "35926211", "35847110", "99000566",
    };

    /** 15-digit IMEI: TAC(8) + serial(6) + Luhn check digit(1). */
    static String imei(SecureRandom random) {
        String tac = TACS[random.nextInt(TACS.length)];
        String serial = digits(random, 6);
        String body = tac + serial;
        return body + luhnCheckDigit(body);
    }

    /** 14 hex uppercase digits, the MEID format used by CDMA devices. */
    static String meid(SecureRandom random) {
        StringBuilder sb = new StringBuilder(14);
        String hex = "0123456789ABCDEF";
        for (int i = 0; i < 14; i++) sb.append(hex.charAt(random.nextInt(16)));
        return sb.toString();
    }

    // A handful of real MCC+MNC pairs (country+carrier codes; identify a carrier, not a person).
    private static final String[] MCC_MNC = {"310260", "234015", "404045", "724054", "621900"};

    /** 15-digit IMSI: MCC+MNC(5 or 6) + subscriber number, total 15 digits. */
    static String imsi(SecureRandom random) {
        String mccMnc = MCC_MNC[random.nextInt(MCC_MNC.length)];
        return mccMnc + digits(random, 15 - mccMnc.length());
    }

    /** ~19-digit ICCID: 89 + MCC(3) + issuer/account digits + Luhn check digit. */
    static String iccid(SecureRandom random) {
        String mcc = MCC_MNC[random.nextInt(MCC_MNC.length)].substring(0, 3);
        String body = "89" + mcc + digits(random, 13);
        return body + luhnCheckDigit(body);
    }

    private static final String[] COUNTRY_CODES = {"44", "49", "33", "39", "34", "31", "41"};

    /** A plausible-looking phone number; not tied to any real numbering plan's valid ranges. */
    static String phoneNumber(SecureRandom random) {
        String cc = COUNTRY_CODES[random.nextInt(COUNTRY_CODES.length)];
        return "+" + cc + digits(random, 9);
    }

    /** A locally-administered, unicast MAC address (bit pattern x2/x6/xA/xE in the first octet). */
    static String macAddress(SecureRandom random) {
        int[] firstOctetChoices = {0x02, 0x06, 0x0A, 0x0E};
        int first = firstOctetChoices[random.nextInt(firstOctetChoices.length)];
        StringBuilder sb = new StringBuilder(17);
        sb.append(String.format("%02x", first));
        for (int i = 0; i < 5; i++) {
            sb.append(':').append(String.format("%02x", random.nextInt(256)));
        }
        return sb.toString();
    }
}
