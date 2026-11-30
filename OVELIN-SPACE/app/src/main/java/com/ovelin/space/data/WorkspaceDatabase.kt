package com.ovelin.space.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ImportedAppEntity::class,
        VirtualInstanceEntity::class,
        WorkspaceSettingEntity::class,
        StorageLogEntity::class,
        ImportLogEntity::class,
        CloneFolderEntity::class,
        VirtualEnvironmentReservationEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class WorkspaceDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao

    companion object {
        /** Preserve existing clone rows and default all pre-existing clones to normal networking. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE virtual_instances ADD COLUMN useTor INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        /** Immutable QA reservations; deliberately no FK/cascade to virtual_instances. */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS `virtual_environment_reservations` (
                        `reservationId` TEXT NOT NULL,
                        `instanceId` TEXT NOT NULL,
                        `blackBoxUserId` INTEGER NOT NULL,
                        `viewportWidthDp` INTEGER NOT NULL,
                        `viewportHeightDp` INTEGER NOT NULL,
                        `densityDpi` INTEGER NOT NULL,
                        `orientation` TEXT NOT NULL,
                        `accelerometerScenario` TEXT NOT NULL,
                        `gyroscopeScenario` TEXT NOT NULL,
                        `magnetometerScenario` TEXT NOT NULL,
                        `proximityScenario` TEXT NOT NULL,
                        `lightScenario` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`reservationId`)
                    )""".trimIndent(),
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_virtual_environment_reservations_instanceId` " +
                        "ON `virtual_environment_reservations` (`instanceId`)",
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_virtual_environment_reservations_viewportWidthDp_viewportHeightDp_densityDpi_orientation_accelerometerScenario_gyroscopeScenario_magnetometerScenario_proximityScenario_lightScenario` " +
                        "ON `virtual_environment_reservations` (`viewportWidthDp`, `viewportHeightDp`, `densityDpi`, `orientation`, `accelerometerScenario`, `gyroscopeScenario`, `magnetometerScenario`, `proximityScenario`, `lightScenario`)",
                )
            }
        }

        @Volatile
        private var instance: WorkspaceDatabase? = null

        fun getInstance(context: Context): WorkspaceDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WorkspaceDatabase::class.java,
                    "ovelin-space.db",
                ).addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
    }
}
