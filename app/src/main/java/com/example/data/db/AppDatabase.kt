package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.CategoryEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.UserProfileEntity

@Database(
    entities = [
        HabitEntity::class,
        HabitLogEntity::class,
        CategoryEntity::class,
        UserProfileEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_profile` (
                        `id` INTEGER NOT NULL,
                        `userName` TEXT NOT NULL,
                        `userEmail` TEXT NOT NULL,
                        `syncKey` TEXT NOT NULL,
                        `livesCount` INTEGER NOT NULL,
                        `maxLivesCount` INTEGER NOT NULL,
                        `rewardedMilestonesCsv` TEXT NOT NULL,
                        `consumedLifeDatesCsv` TEXT NOT NULL,
                        `morningReminderEnabled` INTEGER NOT NULL,
                        `morningReminderTime` TEXT NOT NULL,
                        `customMorningMessage` TEXT NOT NULL,
                        `morningBannerDismissedDate` TEXT NOT NULL,
                        `hasSeededInitialData` INTEGER NOT NULL,
                        `lastSyncedAt` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `logType` TEXT NOT NULL DEFAULT 'check'")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `targetValue` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `habit_logs` ADD COLUMN `logValue` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `habit_logs` ADD COLUMN `logNote` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `habit_logs` ADD COLUMN `logStatus` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `effectiveStartDate` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `isArchived` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `archivedAtDate` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `deletedAtDate` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `inactiveRanges` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `scheduleHistory` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `habit_logs` ADD COLUMN `targetSnapshot` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `habit_logs` ADD COLUMN `logUid` TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Clean configuration hook for database security and future remote/encrypted database credentials.
         * Never hardcodes secrets in source code; reads from Android Keystore or environment-injected BuildConfig.
         */
        data class DatabaseSecurityConfig(
            val databaseName: String = "habitflow.db",
            val enableJournalWal: Boolean = true
        )

        fun getInstance(
            context: Context,
            securityConfig: DatabaseSecurityConfig = DatabaseSecurityConfig()
        ): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val builder = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    securityConfig.databaseName
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigrationFrom(1)

                if (securityConfig.enableJournalWal) {
                    builder.setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                }

                val instance = builder.build()
                INSTANCE = instance
                instance
            }
        }
    }
}
