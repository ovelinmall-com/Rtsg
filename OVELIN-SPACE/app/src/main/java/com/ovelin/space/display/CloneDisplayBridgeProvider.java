package com.ovelin.space.display;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import top.niunaijun.blackbox.display.CloneVirtualDisplayManager;
import top.niunaijun.blackbox.sensor.GuestSensorScenarios;

/** Private same-UID IPC endpoint used by BlackBox's :server and :pN processes. */
public final class CloneDisplayBridgeProvider extends ContentProvider {
    @Override
    public boolean onCreate() {
        return true;
    }

    @Nullable
    @Override
    public Bundle call(@NonNull String method, @Nullable String arg, @Nullable Bundle extras) {
        if (extras == null) return Bundle.EMPTY;
        int userId = extras.getInt("userId", -1);
        if (userId < 0) return Bundle.EMPTY;
        if ("getDisplaySnapshot".equals(method)) {
            return CloneVirtualDisplayManager.getDisplaySnapshotBundle(userId);
        }
        if ("getSensorScenarios".equals(method)) {
            return GuestSensorScenarios.snapshotBundle(userId);
        }
        return Bundle.EMPTY;
    }

    @Nullable @Override public Cursor query(@NonNull Uri uri, @Nullable String[] projection,
            @Nullable String selection, @Nullable String[] selectionArgs, @Nullable String sortOrder) { return null; }
    @Nullable @Override public String getType(@NonNull Uri uri) { return null; }
    @Nullable @Override public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) { return null; }
    @Override public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) { return 0; }
    @Override public int update(@NonNull Uri uri, @Nullable ContentValues values, @Nullable String selection,
            @Nullable String[] selectionArgs) { return 0; }
}
