package com.ovelin.space.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM imported_apps ORDER BY appName COLLATE NOCASE")
    fun observeImportedApps(): Flow<List<ImportedAppEntity>>

    @Query("SELECT * FROM imported_apps WHERE id = :id LIMIT 1")
    suspend fun getImportedApp(id: String): ImportedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertImportedApp(app: ImportedAppEntity)

    @Delete
    suspend fun deleteImportedApp(app: ImportedAppEntity)

    @Query("SELECT * FROM virtual_instances ORDER BY createdAt DESC")
    fun observeInstances(): Flow<List<VirtualInstanceEntity>>

    @Query("SELECT * FROM virtual_instances")
    suspend fun getInstances(): List<VirtualInstanceEntity>

    @Query("SELECT * FROM virtual_instances WHERE id = :id LIMIT 1")
    suspend fun getInstance(id: String): VirtualInstanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInstance(instance: VirtualInstanceEntity)

    @Query("DELETE FROM virtual_instances WHERE id = :id")
    suspend fun deleteInstance(id: String)

    @Query("SELECT COUNT(*) FROM virtual_instances WHERE appId = :appId")
    suspend fun countInstances(appId: String): Int

    @Query("SELECT settingKey, value, updatedAt FROM workspace_settings WHERE settingKey = :key LIMIT 1")
    fun observeSetting(key: String): Flow<WorkspaceSettingEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(setting: WorkspaceSettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStorageLog(log: StorageLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImportLog(log: ImportLogEntity)

    @Query("SELECT * FROM clone_folders ORDER BY name COLLATE NOCASE")
    fun observeFolders(): Flow<List<CloneFolderEntity>>

    @Query("SELECT * FROM clone_folders ORDER BY name COLLATE NOCASE")
    suspend fun getFolders(): List<CloneFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: CloneFolderEntity)

    @Query("UPDATE clone_folders SET name = :name WHERE id = :id")
    suspend fun renameFolder(id: String, name: String)

    @Query("DELETE FROM clone_folders WHERE id = :id")
    suspend fun deleteFolder(id: String)

    /** Insert-only: used profiles are immutable and never removed when a clone is deleted. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVirtualEnvironmentProfile(profile: VirtualEnvironmentReservationEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReservedScreenSpec(spec: ReservedScreenSpecEntity): Long

    @Query("DELETE FROM reserved_screen_specs WHERE screenKey = :screenKey")
    suspend fun deleteReservedScreenSpec(screenKey: String)

    /** Reserve the screen tuple and profile row atomically; screens cannot be reused after deletion. */
    @androidx.room.Transaction
    suspend fun reserveUniqueVirtualEnvironmentProfile(
        profile: VirtualEnvironmentReservationEntity,
        screenSpec: ReservedScreenSpecEntity,
    ): Boolean {
        if (insertReservedScreenSpec(screenSpec) == -1L) return false
        if (insertVirtualEnvironmentProfile(profile) == -1L) {
            deleteReservedScreenSpec(screenSpec.screenKey)
            return false
        }
        return true
    }

    @Query("SELECT COUNT(*) FROM virtual_environment_reservations")
    suspend fun countVirtualEnvironmentReservations(): Int

    /** Internal QA view only; reservations remain after the corresponding clone is deleted. */
    @Query("SELECT * FROM virtual_environment_reservations ORDER BY createdAt DESC")
    fun observeVirtualEnvironmentReservations(): Flow<List<VirtualEnvironmentReservationEntity>>

    @Query("SELECT * FROM virtual_environment_reservations WHERE instanceId = :instanceId LIMIT 1")
    suspend fun getVirtualEnvironmentReservation(instanceId: String): VirtualEnvironmentReservationEntity?
}
