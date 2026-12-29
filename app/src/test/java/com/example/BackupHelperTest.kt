package com.example

import com.example.data.BackupHelper
import com.example.data.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupHelperTest {

    @Test
    fun `export and import round-trip preserves songs and pinned flags`() {
        val originals = listOf(
            Song(id = 1, title = "Amazing Grace", lyrics = "How sweet the sound", isPinned = true, updatedAt = 1234L),
            Song(id = 2, title = "నువ్వు రావా", lyrics = "నువ్వు రావా యేసయ్యా", isPinned = false, updatedAt = 5678L),
        )

        val json = BackupHelper.exportToJson(originals)
        val parsed = BackupHelper.parseSongsFromJson(json)

        assertTrue(parsed.isSuccess)
        val songs = parsed.getOrThrow()
        assertEquals(2, songs.size)
        assertEquals("Amazing Grace", songs[0].title)
        assertTrue(songs[0].isPinned)
        assertEquals("నువ్వు రావా", songs[1].title)
        assertEquals("నువ్వు రావా యేసయ్యా", songs[1].lyrics)
    }

    @Test
    fun `parseSongsFromJson fails cleanly on invalid json`() {
        val parsed = BackupHelper.parseSongsFromJson("{not valid json")
        assertTrue(parsed.isFailure)
    }
}
