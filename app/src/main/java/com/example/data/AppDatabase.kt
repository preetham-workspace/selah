package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Local offline song database.
 *
 * Update-safety rules:
 * - Never change [DB_NAME] or use `fallbackToDestructiveMigration()`.
 * - Keep [JournalMode.TRUNCATE] so every change commits directly into the single
 *   `selah_lyrics.db` file (safe for updates and Android Auto Backup).
 * - For any future schema change, increment `version` and add an explicit non-destructive
 *   [Migration] to [MIGRATIONS].
 */
@Database(
    entities = [Song::class, Setlist::class, SetlistSongCrossRef::class],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun setlistDao(): SetlistDao

    companion object {
        internal const val DB_NAME = "selah_lyrics.db"

        /**
         * Non-destructive upgrade from v1 -> v2 adding optional `phoneticLyrics`
         * while preserving 100% of existing songs, IDs, pins, and timestamps.
         */
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN phoneticLyrics TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Non-destructive upgrade from v2 -> v3 adding offline worship setlists
         * without touching the existing `songs` table.
         */
        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `setlists` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `setlist_songs` (
                        `setlistId` INTEGER NOT NULL,
                        `songId` INTEGER NOT NULL,
                        `position` INTEGER NOT NULL,
                        PRIMARY KEY(`setlistId`, `songId`),
                        FOREIGN KEY(`setlistId`) REFERENCES `setlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`songId`) REFERENCES `songs`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_setlist_songs_setlistId_position` ON `setlist_songs` (`setlistId`, `position`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_setlist_songs_songId` ON `setlist_songs` (`songId`)"
                )
            }
        }

        /** Register explicit non-destructive migrations here whenever schema version increases. */
        internal val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME,
                )
                    .setJournalMode(JournalMode.TRUNCATE)
                    .addMigrations(*MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
