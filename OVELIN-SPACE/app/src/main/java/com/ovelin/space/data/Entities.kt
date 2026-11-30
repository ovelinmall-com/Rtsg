package com.ovelin.space.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "imported_apps",
    indices = [Index(value = ["packageName"], unique = true)],
)
data class ImportedAppEntity(
    @PrimaryKey val id: String,
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val apkPaths: String,
    val iconPath: String?,
    val signerSha256: String?,
    val sourceType: String,
    val importedAt: Long,
)

@Entity(
    tableName = "virtual_instances",
    indices = [Index("appId"), Index("folderId")],
)
data class VirtualInstanceEntity(
    @PrimaryKey val id: String,
    val appId: String,
    val displayName: String,
    val instanceNumber: Int,
    val dataPath: String,
    val state: String,
    val createdAt: Long,
    val lastLaunchedAt: Long?,
    val folderId: String? = null,
    /** User opt-in for Tor routing. False keeps this clone on the normal device network. */
    @ColumnInfo(defaultValue = "0") val useTor: Boolean = false,
)

/** A folder the user clones apps into, shown with a flaming-red icon in the Copies screen. */
@Entity(tableName = "clone_folders")
data class CloneFolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
)

@Entity(tableName = "workspace_settings")
data class WorkspaceSettingEntity(
    @PrimaryKey val settingKey: String,
    val value: String,
    val updatedAt: Long,
)

@Entity(
    tableName = "storage_logs",
    indices = [Index("sampledAt")],
)
data class StorageLogEntity(
    @PrimaryKey val id: String,
    val instanceId: String?,
    val path: String,
    val bytesUsed: Long,
    val sampledAt: Long,
)

@Entity(
    tableName = "import_logs",
    indices = [Index("createdAt")],
)
data class ImportLogEntity(
    @PrimaryKey val id: String,
    val packageName: String?,
    val sourceType: String,
    val createdAt: Long,
    val succeeded: Boolean,
    val detail: String,
)


/**
 * Immutable, app-internal QA configuration reservation for a virtual instance.
 * This stores viewport test cases and synthetic sensor scenario labels only.
 * It is not applied to Android Build properties or guest sensor APIs.
 * Rows are intentionally retained after the corresponding clone is deleted.
 */
@Entity(
    tableName = "virtual_environment_reservations",
    indices = [
        Index(value = ["instanceId"], unique = true),
        Index(
            value = [
                "viewportWidthDp",
                "viewportHeightDp",
                "densityDpi",
                "orientation",
                "accelerometerScenario",
                "gyroscopeScenario",
                "magnetometerScenario",
                "proximityScenario",
                "lightScenario",
            ],
            unique = true,
        ),
    ],
)
data class VirtualEnvironmentReservationEntity(
    @PrimaryKey val reservationId: String,
    val instanceId: String,
    val blackBoxUserId: Int,
    val viewportWidthDp: Int,
    val viewportHeightDp: Int,
    val densityDpi: Int,
    val orientation: String,
    val accelerometerScenario: String,
    val gyroscopeScenario: String,
    val magnetometerScenario: String,
    val proximityScenario: String,
    val lightScenario: String,
    val createdAt: Long,
)
