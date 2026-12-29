package com.example

import com.example.data.DuplicateDetector
import com.example.data.DuplicateReason
import com.example.data.Song
import com.example.data.SortOrder
import com.example.ui.components.IndexEntry
import com.example.ui.components.buildSongIndexEntries
import com.example.ui.components.sampleVisibleIndexLabels
import com.example.ui.screens.findMatchCharIndices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateDetectorAndUtilsTest {

    @Test
    fun `duplicate detector groups exact and similar songs and picks best song to keep`() {
        val songs = listOf(
            Song(id = 1, title = "Amazing Grace", lyrics = "Amazing grace how sweet the sound that saved a wretch like me", isPinned = false, updatedAt = 100L),
            Song(id = 2, title = "Amazing Grace", lyrics = "Amazing grace how sweet the sound that saved a wretch like me", isPinned = true, updatedAt = 50L),
            Song(id = 3, title = "Nuvvu Raava", lyrics = "Nuvvu raava yesayya naa hrudayamuloki raava prabhuva", isPinned = false, updatedAt = 200L),
            Song(id = 4, title = "Nuvvu Raava", lyrics = "Nuvvu raava yesayya naa hrudayamuloki raava prabhuva nee krupa", phoneticLyrics = "Custom", isPinned = false, updatedAt = 150L),
            Song(id = 5, title = "Completely Different", lyrics = "Be still and know that I am God forevermore", isPinned = false, updatedAt = 300L),
        )

        val groups = DuplicateDetector.findDuplicateGroups(songs)
        assertEquals(2, groups.size)

        val exactGroup = groups.first { it.reason == DuplicateReason.EXACT }
        assertEquals(2L, exactGroup.recommendedKeep.id) // pinned wins
        assertEquals(listOf(1L), exactGroup.extrasToRemove.map { it.id })

        val similarGroup = groups.first { it.reason == DuplicateReason.SIMILAR }
        assertEquals(4L, similarGroup.recommendedKeep.id) // custom phonetic wins
        assertEquals(listOf(3L), similarGroup.extrasToRemove.map { it.id })

        // Ignoring the similar group hides only that group
        val ignored = DuplicateDetector.groupPairKeys(similarGroup).toSet()
        val remaining = DuplicateDetector.findDuplicateGroups(songs, ignored)
        assertEquals(1, remaining.size)
        assertEquals(DuplicateReason.EXACT, remaining.first().reason)
    }

    @Test
    fun `findMatchCharIndices locates case-insensitive non-overlapping occurrences`() {
        val text = "Praise Him, praise Him, PRAISE the Lord"
        val hits = findMatchCharIndices(text, "praise")
        assertEquals(listOf(0, 12, 24), hits)
        assertTrue(findMatchCharIndices(text, "   ").isEmpty())
    }

    @Test
    fun `buildSongIndexEntries skips pinned songs and samples crowded label lists evenly`() {
        val songs = listOf(
            Song(id = 0, title = "Zebra Pinned", lyrics = "z", isPinned = true),
            Song(id = 1, title = "Amazing Grace", lyrics = "a"),
            Song(id = 2, title = "Be Still", lyrics = "b"),
            Song(id = 3, title = "Come Thou Fount", lyrics = "c"),
            Song(id = 4, title = "Days of Elijah", lyrics = "d"),
            Song(id = 5, title = "Everlasting God", lyrics = "e"),
            Song(id = 6, title = "Goodness of God", lyrics = "f"),
            Song(id = 7, title = "ఆరాధన", lyrics = "g"),
            Song(id = 8, title = "కృప", lyrics = "h"),
        )

        assertTrue(buildSongIndexEntries(songs.take(5), SortOrder.ALPHABETICAL).isEmpty())
        assertTrue(buildSongIndexEntries(songs, SortOrder.RECENT).isEmpty())

        val entries = buildSongIndexEntries(songs, SortOrder.ENGLISH_FIRST)
        assertEquals(listOf("A", "B", "C", "D", "E", "G", "ఆ", "క"), entries.map { it.label })
        assertEquals(1, entries.first().firstSongIndex) // skips pinned at 0
        assertEquals(8, entries.last().firstSongIndex)

        val crowded = (0 until 26).map { IndexEntry(('A' + it).toString(), it) }
        val sampled = sampleVisibleIndexLabels(crowded, maxLabels = 18)
        assertEquals(18, sampled.size)
        assertEquals("A", sampled.first().label)
        assertEquals("Z", sampled.last().label)
    }
}
