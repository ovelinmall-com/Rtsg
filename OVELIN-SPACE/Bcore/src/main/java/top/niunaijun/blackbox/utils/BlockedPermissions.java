package top.niunaijun.blackbox.utils;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import top.niunaijun.blackbox.fake.frameworks.BLocationManager;

/**
 * Permissions that must not be exposed to virtual apps.
 *
 * Current-position access is handled as a clone-scoped virtual permission: only the one clone
 * explicitly allow-listed by the user can receive the verified Atbara test location.
 * ACCESS_MEDIA_LOCATION remains blocked here because it controls EXIF metadata access, not the
 * device's current location.
 *
 * Contacts are never requested on a clone's behalf. If the user turns the Contacts permission on
 * for Iskander in Android settings, clones can use it; otherwise a clone's request for it is
 * dropped without any prompt (see PermissionPromptGuard).
 */
public final class BlockedPermissions {
    /** Always denied. */
    private static final Set<String> LOCATION_PERMISSIONS = new HashSet<>(Arrays.asList(
            "android.permission.ACCESS_MEDIA_LOCATION"));

    /** Granted inside the virtual environment only; never granted to the host Android package. */
    private static final Set<String> VIRTUAL_LOCATION_PERMISSIONS = new HashSet<>(Arrays.asList(
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.ACCESS_BACKGROUND_LOCATION"));

    /** Only usable if the user grants them to Iskander by hand. */
    private static final Set<String> CONTACTS_PERMISSIONS = new HashSet<>(Arrays.asList(
            "android.permission.READ_CONTACTS",
            "android.permission.WRITE_CONTACTS"));

    private static final Set<String> LOCATION_OPS = new HashSet<>(Arrays.asList(
            "android:access_media_location"));

    private BlockedPermissions() {
    }

    /** Permissions that remain blocked for virtual apps. */
    public static boolean isBlocked(String permission) {
        return permission != null && LOCATION_PERMISSIONS.contains(permission);
    }

    /** Identifies permissions that belong to the virtual location gate (regardless of state). */
    public static boolean isVirtualLocationPermission(String permission) {
        return permission != null && VIRTUAL_LOCATION_PERMISSIONS.contains(permission);
    }

    /**
     * Location is granted only to the explicitly selected clone and only while the verified
     * Atbara test provider is ready. Every other clone receives a real permission denial.
     */
    public static boolean isVirtualLocationGranted(String permission) {
        return isVirtualLocationPermission(permission)
                && BLocationManager.isAtbaraLocationAllowedForCurrentApp();
    }

    public static boolean isContactsPermission(String permission) {
        return permission != null && CONTACTS_PERMISSIONS.contains(permission);
    }

    public static boolean isBlockedOp(String publicOpName) {
        return publicOpName != null && LOCATION_OPS.contains(publicOpName);
    }
}
