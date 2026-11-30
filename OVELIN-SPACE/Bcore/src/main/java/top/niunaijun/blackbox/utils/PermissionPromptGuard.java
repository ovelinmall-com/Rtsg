package top.niunaijun.blackbox.utils;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

import java.util.ArrayList;
import java.util.List;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.GuestTrace;

/**
 * Runtime-permission dialogs a clone asks for would be shown for (and granted to) Iskander
 * itself. Location requests are never forwarded to Android's host permission controller;
 * the virtual permission check returns granted only for the selected Atbara clone. Contacts are only offered when the user already turned them on for
 * Iskander in Android settings. Everything else in the request is left untouched.
 */
public final class PermissionPromptGuard {
    private static final String ACTION_REQUEST_PERMISSIONS = "android.content.pm.action.REQUEST_PERMISSIONS";
    private static final String EXTRA_NAMES = "android.content.pm.extra.REQUEST_PERMISSIONS_NAMES";

    private PermissionPromptGuard() {
    }

    public static void filter(Intent intent) {
        try {
            if (intent == null || !ACTION_REQUEST_PERMISSIONS.equals(intent.getAction())) {
                return;
            }
            String[] names = intent.getStringArrayExtra(EXTRA_NAMES);
            if (names == null || names.length == 0) {
                return;
            }
            Context host = BlackBoxCore.getContext();
            List<String> keep = new ArrayList<>();
            List<String> dropped = new ArrayList<>();
            for (String name : names) {
                boolean drop = BlockedPermissions.isVirtualLocationPermission(name)
                        || BlockedPermissions.isBlocked(name)
                        || (BlockedPermissions.isContactsPermission(name)
                        && host.checkSelfPermission(name) != PackageManager.PERMISSION_GRANTED);
                if (drop) {
                    dropped.add(name);
                } else {
                    keep.add(name);
                }
            }
            if (!dropped.isEmpty()) {
                intent.putExtra(EXTRA_NAMES, keep.toArray(new String[0]));
                GuestTrace.log("permission", "request without prompt for " + dropped + ", still asking " + keep);
            }
        } catch (Throwable ignored) {
        }
    }
}
