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
        ReservedScreenSpecEntity::class,
    ],
    version = 5,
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

        /**
         * Extend reservations with exact panel pixels and backfill a screen-only uniqueness ledger.
         * INSERT OR IGNORE safely collapses any duplicate legacy display tuples without failing upgrade.
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `virtual_environment_reservations` ADD COLUMN `screenWidthPx` INTEGER NOT NULL DEFAULT 0",
                )
                database.execSQL(
                    "ALTER TABLE `virtual_environment_reservations` ADD COLUMN `screenHeightPx` INTEGER NOT NULL DEFAULT 0",
                )
                database.execSQL(
                    "UPDATE `virtual_environment_reservations` SET " +
                        "`screenWidthPx` = CAST((`viewportWidthDp` * `densityDpi` + 80) / 160 AS INTEGER), " +
                        "`screenHeightPx` = CAST((`viewportHeightDp` * `densityDpi` + 80) / 160 AS INTEGER)",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reserved_screen_specs` (" +
                        "`screenKey` TEXT NOT NULL, `reservationId` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`screenKey`))",
                )
                database.execSQL(
                    "INSERT OR IGNORE INTO `reserved_screen_specs` (`screenKey`, `reservationId`, `createdAt`) " +
                        "SELECT CAST(`screenWidthPx` AS TEXT) || 'x' || CAST(`screenHeightPx` AS TEXT) || '@' || " +
                        "CAST(`densityDpi` AS TEXT), `reservationId`, `createdAt` " +
                        "FROM `virtual_environment_reservations`",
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
                ).addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
    }
}
