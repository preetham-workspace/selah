package com.example

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.BackupHelper
import com.example.data.Setlist
import com.example.data.SetlistRepository
import com.example.data.SetlistWithSongs
import com.example.data.Song
import com.example.data.SongRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDatabasePersistenceTest {

    private fun openDiskDb(context: Context, dbName: String): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .addMigrations(*AppDatabase.MIGRATIONS)
            .allowMainThreadQueries()
            .build()
    }

    @Test
    fun `songs persist across database close and reopen`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "selah_persistence_test.db"
        context.deleteDatabase(dbName)

        try {
            val db1 = openDiskDb(context, dbName)
            val id = db1.songDao().insert(
                Song(
                    title = "Be Still",
                    lyrics = "Be still and know that I am God",
                    isPinned = true,
                    updatedAt = 1_000L,
                )
            )
            db1.close()

            val db2 = openDiskDb(context, dbName)
            val restored = db2.songDao().getSongById(id)
            db2.close()

            assertTrue(restored != null)
            assertEquals("Be Still", restored?.title)
            assertEquals("Be still and know that I am God", restored?.lyrics)
            assertTrue(restored?.isPinned == true)
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `importSongs merges backups without removing existing songs`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val repo = SongRepository(db.songDao(), context)
            repo.addSong("Existing Song", "Original lyrics stay safe")

            val added = repo.importSongs(
                listOf(
                    Song(title = "Existing Song", lyrics = "Original lyrics stay safe"),
                    Song(title = "Restored Song", lyrics = "New lyrics from backup"),
                )
            )

            val allSongs = db.songDao().observeAllSongs().first()
            assertEquals(1, added)
            assertEquals(2, allSongs.size)
            assertTrue(allSongs.any { it.title == "Existing Song" })
            assertTrue(allSongs.any { it.title == "Restored Song" })
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 1 to 2 preserves all existing v1 songs and adds phoneticLyrics column`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "selah_migration_1_2_test.db"
        context.deleteDatabase(dbName)

        try {
            // Create a real v1 database file matching the previous schema.
            val rawDb = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
            rawDb.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `songs` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `title` TEXT NOT NULL,
                    `lyrics` TEXT NOT NULL,
                    `isPinned` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            rawDb.execSQL(
                "INSERT INTO songs (id, title, lyrics, isPinned, updatedAt) VALUES (7, 'Saved Hymn', 'Forever preserved', 1, 12345)"
            )
            rawDb.version = 1
            rawDb.close()

            // Open through Room v2 with MIGRATION_1_2.
            val migrated = openDiskDb(context, dbName)
            val song = migrated.songDao().getSongById(7L)
            migrated.close()

            assertTrue(song != null)
            assertEquals("Saved Hymn", song?.title)
            assertEquals("Forever preserved", song?.lyrics)
            assertTrue(song?.isPinned == true)
            assertEquals(12345L, song?.updatedAt)
            assertEquals("", song?.phoneticLyrics)
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `bulk pin, unpin, delete, and restore operate cleanly on selected songs`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val repo = SongRepository(db.songDao(), context)
            val id1 = repo.addSong("Song One", "Lyrics one")
            val id2 = repo.addSong("Song Two", "Lyrics two")
            val id3 = repo.addSong("Song Three", "Lyrics three")

            repo.setPinnedForSongs(listOf(id1, id3), true)
            val afterPin = db.songDao().observeAllSongs().first().associateBy { it.id }
            assertTrue(afterPin.getValue(id1).isPinned)
            assertTrue(!afterPin.getValue(id2).isPinned)
            assertTrue(afterPin.getValue(id3).isPinned)

            val toDelete = listOf(afterPin.getValue(id1), afterPin.getValue(id3))
            repo.deleteSongs(toDelete)
            val afterDelete = db.songDao().observeAllSongs().first()
            assertEquals(listOf(id2), afterDelete.map { it.id })

            repo.restoreSongs(toDelete)
            val afterRestore = db.songDao().observeAllSongs().first().associateBy { it.id }
            assertEquals(3, afterRestore.size)
            assertTrue(afterRestore.getValue(id1).isPinned)
            assertTrue(afterRestore.getValue(id3).isPinned)
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 2 to 3 preserves all existing v2 songs and creates setlists tables`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "selah_migration_2_3_test.db"
        context.deleteDatabase(dbName)

        try {
            val rawDb = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
            rawDb.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `songs` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `title` TEXT NOT NULL,
                    `lyrics` TEXT NOT NULL,
                    `phoneticLyrics` TEXT NOT NULL DEFAULT '',
                    `isPinned` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            rawDb.execSQL(
                "INSERT INTO songs (id, title, lyrics, phoneticLyrics, isPinned, updatedAt) VALUES (11, 'యేసు రాజా', 'నీ కృప చాలు', 'Nee krupa chaalu', 1, 55555)"
            )
            rawDb.version = 2
            rawDb.close()

            val migrated = openDiskDb(context, dbName)
            val song = migrated.songDao().getSongById(11L)
            val setlistRepo = SetlistRepository(migrated.setlistDao(), migrated.songDao())
            val setlistId = setlistRepo.createSetlist("Sunday Service")
            setlistRepo.addSongsToSetlist(setlistId, listOf(11L))
            val setlists = setlistRepo.observeSetlistsWithSongs().first()
            migrated.close()

            assertTrue(song != null)
            assertEquals("యేసు రాజా", song?.title)
            assertEquals("Nee krupa chaalu", song?.phoneticLyrics)
            assertTrue(song?.isPinned == true)
            assertEquals(1, setlists.size)
            assertEquals("Sunday Service", setlists[0].setlist.name)
            assertEquals(listOf(11L), setlists[0].songs.map { it.id })
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `setlists support create, add, reorder, and remove without touching songs`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val songRepo = SongRepository(db.songDao(), context)
            val setlistRepo = SetlistRepository(db.setlistDao(), db.songDao())

            val id1 = songRepo.addSong("First", "Line one")
            val id2 = songRepo.addSong("Second", "Line two")
            val id3 = songRepo.addSong("Third", "Line three")

            val setlistId = setlistRepo.createSetlist("Prayer Night")
            setlistRepo.addSongsToSetlist(setlistId, listOf(id1, id2, id3))
            // Duplicate add should be ignored
            setlistRepo.addSongsToSetlist(setlistId, listOf(id2))

            val initial = setlistRepo.observeSetlistsWithSongs().first().single()
            assertEquals(listOf(id1, id2, id3), initial.songs.map { it.id })

            // Move Third (index 2) to top (index 0)
            setlistRepo.moveSong(setlistId, fromIndex = 2, toIndex = 0)
            val reordered = setlistRepo.observeSetlistsWithSongs().first().single()
            assertEquals(listOf(id3, id1, id2), reordered.songs.map { it.id })

            // Remove First from setlist — song remains in library
            setlistRepo.removeSongFromSetlist(setlistId, id1)
            val afterRemove = setlistRepo.observeSetlistsWithSongs().first().single()
            assertEquals(listOf(id3, id2), afterRemove.songs.map { it.id })
            assertEquals(3, db.songDao().observeAllSongs().first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `backup v2 preserves setlists and learned phonetic words and restores deleted setlists`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val songRepo = SongRepository(db.songDao(), context)
            val setlistRepo = SetlistRepository(db.setlistDao(), db.songDao())
            val id1 = songRepo.addSong("Song Alpha", "Lyrics alpha")
            val id2 = songRepo.addSong("Song Beta", "Lyrics beta")
            val s1 = db.songDao().getSongById(id1)!!
            val s2 = db.songDao().getSongById(id2)!!

            val sl = SetlistWithSongs(
                setlist = Setlist(id = 1L, name = "Youth Night", createdAt = 1L, updatedAt = 1L),
                songs = listOf(s2, s1),
            )
            val json = BackupHelper.exportToJson(
                songs = listOf(s1, s2),
                setlists = listOf(sl),
                customPhoneticWords = mapOf("నువ్వు" to "nuvvu"),
            )
            val parsed = BackupHelper.parseBackupFromJson(json).getOrThrow()
            assertEquals(2, parsed.songs.size)
            assertEquals(1, parsed.setlists.size)
            assertEquals(listOf("Song Beta", "Song Alpha"), parsed.setlists.first().songTitles)
            assertEquals("nuvvu", parsed.customPhoneticWords["నువ్వు"])

            val importedCount = setlistRepo.importSetlists(parsed.setlists, listOf(s1, s2))
            assertEquals(1, importedCount)
            val imported = setlistRepo.getAllSetlistsWithSongsOnce().single()
            assertEquals("Youth Night", imported.setlist.name)
            assertEquals(listOf(id2, id1), imported.songs.map { it.id })

            // Delete & restore setlist
            setlistRepo.deleteSetlist(imported.setlist.id)
            assertTrue(setlistRepo.getAllSetlistsWithSongsOnce().isEmpty())
            setlistRepo.restoreSetlist(imported.setlist, imported.songs.map { it.id })
            val restored = setlistRepo.getAllSetlistsWithSongsOnce().single()
            assertEquals("Youth Night", restored.setlist.name)
            assertEquals(listOf(id2, id1), restored.songs.map { it.id })
        } finally {
            db.close()
        }
    }
}
