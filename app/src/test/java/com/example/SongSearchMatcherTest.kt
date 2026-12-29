package com.example

import com.example.data.Song
import com.example.data.SongSearchMatcher
import com.example.data.SortOrder
import com.example.ui.screens.LibraryListEntry
import com.example.ui.screens.buildLibraryEntries
import com.example.ui.screens.cleanWebCopiedLyrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongSearchMatcherTest {

    private val sampleSongs = listOf(
        Song(id = 1, title = "Yekkadiki Vellavu", lyrics = "Ekkadiki vellavu naa prabhuva\nNee krupa naaku chaalu", updatedAt = 100L),
        Song(id = 2, title = "Nuvvu Raava", lyrics = "Nuvvu raava Yesayya naa hrudayamuloki", updatedAt = 300L),
        Song(id = 3, title = "Amazing Grace", lyrics = "Amazing grace,how sweet the sound", updatedAt = 200L),
        Song(id = 4, title = "నువ్వు రావా", lyrics = "నువ్వు రావా యేసయ్యా నా హృదయములోకి", updatedAt = 250L),
        Song(id = 5, title = "ఎక్కడికి వెళ్లావు", lyrics = "ఎక్కడికి వెళ్లావు నా ప్రభువా", updatedAt = 150L),
        Song(id = 6, title = "నవ్వు", lyrics = "నవ్వుతో సాగిపోదాం", isPinned = true, updatedAt = 50L),
    )

    @Test
    fun `matches transliterated telugu spelling variation yakadike velalvu`() {
        val results = SongSearchMatcher.filterAndRank(sampleSongs, "yakadike velalvu")
        assertTrue(results.any { it.id == 1L })
        assertTrue(results.any { it.id == 5L })
    }

    @Test
    fun `matches nuvu rava against both romanized and telugu script`() {
        val results = SongSearchMatcher.filterAndRank(sampleSongs, "nuvu rava")
        assertTrue(results.any { it.id == 2L })
        assertTrue(results.any { it.id == 4L })
        assertFalse(results.any { it.id == 6L })
    }

    @Test
    fun `matches mid-word phonetic prefix yakad`() {
        val results = SongSearchMatcher.filterAndRank(sampleSongs, "yakad")
        assertTrue(results.any { it.id == 1L })
        assertTrue(results.any { it.id == 5L })
    }

    @Test
    fun `matches joined unspaced phonetic phrase nuvurava`() {
        val results = SongSearchMatcher.filterAndRank(sampleSongs, "nuvurava")
        assertTrue(results.any { it.id == 2L })
        assertTrue(results.any { it.id == 4L })
    }

    @Test
    fun `matches fuzzy unspaced phrase yakadikevelalvu`() {
        val results = SongSearchMatcher.filterAndRank(sampleSongs, "yakadikevelalvu")
        assertTrue(results.any { it.id == 1L })
        assertTrue(results.any { it.id == 5L })
    }

    @Test
    fun `splits words cleanly across punctuation without gluing`() {
        val results = SongSearchMatcher.filterAndRank(sampleSongs, "how sweet")
        assertEquals(listOf(3L), results.map { it.id })
    }

    @Test
    fun `matches prefix query amaz`() {
        val results = SongSearchMatcher.filterAndRank(sampleSongs, "amaz")
        assertEquals(listOf(3L), results.map { it.id })
    }

    @Test
    fun `does not confuse distinct telugu words nuvvu and navvu`() {
        val results = SongSearchMatcher.filterAndRank(sampleSongs, "నువ్వు")
        assertTrue(results.any { it.id == 4L })
        assertFalse(results.any { it.id == 6L })
    }

    @Test
    fun `does not return unrelated songs`() {
        val results = SongSearchMatcher.filterAndRank(sampleSongs, "yakadike")
        assertTrue(results.none { it.id == 3L || it.id == 2L || it.id == 4L || it.id == 6L })
    }

    @Test
    fun `matches native telugu script and reverse romanized title`() {
        val results = SongSearchMatcher.filterAndRank(sampleSongs, "నువ్వు రావా")
        assertEquals(4L, results.first().id)
        assertTrue(results.any { it.id == 2L })
        assertFalse(results.any { it.id == 6L })
    }

    @Test
    fun `findMatchedSnippet returns matching lyric line instead of first line`() {
        val snippet = SongSearchMatcher.findMatchedSnippet(sampleSongs[0], "krupa chaalu")
        assertEquals("Nee krupa naaku chaalu", snippet)
    }

    @Test
    fun `sortSongs keeps pinned first then sorts by recent or alphabetical`() {
        val recent = SongSearchMatcher.sortSongs(sampleSongs, SortOrder.RECENT)
        assertEquals(6L, recent.first().id)
        assertEquals(2L, recent[1].id)

        val alpha = SongSearchMatcher.sortSongs(sampleSongs, SortOrder.ALPHABETICAL)
        assertEquals(6L, alpha.first().id)
        assertEquals(3L, alpha[1].id) // Amazing Grace
    }

    @Test
    fun `sortSongs supports oldest, reverse alpha, telugu first, english first, and phonetic AZ`() {
        // Oldest: pinned (6) first, then ascending updatedAt -> 1 (100), 5 (150), 3 (200), 4 (250), 2 (300)
        val oldest = SongSearchMatcher.sortSongs(sampleSongs, SortOrder.OLDEST)
        assertEquals(listOf(6L, 1L, 5L, 3L, 4L, 2L), oldest.map { it.id })

        // Z-A: pinned (6) first, then Telugu before Latin descending -> 4 (నువ్వు), 5 (ఎక్కడికి), 1 (Yekkadiki), 2 (Nuvvu), 3 (Amazing)
        val desc = SongSearchMatcher.sortSongs(sampleSongs, SortOrder.ALPHABETICAL_DESC)
        assertEquals(listOf(6L, 4L, 5L, 1L, 2L, 3L), desc.map { it.id })

        // Telugu first: pinned (6) first, then Telugu అ-హ (5 ఎక్కడికి, 4 నువ్వు), then English A-Z (3 Amazing, 2 Nuvvu, 1 Yekkadiki)
        val teluguFirst = SongSearchMatcher.sortSongs(sampleSongs, SortOrder.TELUGU_FIRST)
        assertEquals(listOf(6L, 5L, 4L, 3L, 2L, 1L), teluguFirst.map { it.id })

        // English first: pinned (6) first, then English A-Z (3, 2, 1), then Telugu అ-హ (5, 4)
        val englishFirst = SongSearchMatcher.sortSongs(sampleSongs, SortOrder.ENGLISH_FIRST)
        assertEquals(listOf(6L, 3L, 2L, 1L, 5L, 4L), englishFirst.map { it.id })

        // Phonetic A-Z: mixes Telugu & English by phonetic title so Ekkadiki (5) precedes Nuvvu (2, 4) and Yekkadiki (1)
        val phonetic = SongSearchMatcher.sortSongs(sampleSongs, SortOrder.PHONETIC_AZ)
        assertEquals(6L, phonetic.first().id) // pinned
        assertEquals(3L, phonetic[1].id) // Amazing Grace
        assertEquals(5L, phonetic[2].id) // ఎక్కడికి -> Ekkadiki...
        assertEquals(setOf(2L, 4L), setOf(phonetic[3].id, phonetic[4].id)) // Nuvvu Raava & నువ్వు రావా side-by-side
        assertEquals(1L, phonetic[5].id) // Yekkadiki Vellavu
    }

    @Test
    fun `compareTitles orders Telugu independent vowels before consonants and anusvara before consonants`() {
        assertTrue(SongSearchMatcher.compareTitles("అంకితం", "అరాధన") < 0)
        assertTrue(SongSearchMatcher.compareTitles("అరాధన", "ఆరాధన") < 0)
        assertTrue(SongSearchMatcher.compareTitles("ఆరాధన", "కృప") < 0)
        assertTrue(SongSearchMatcher.compareTitles("ఎక్కడికి", "నువ్వు") < 0)
        assertTrue(SongSearchMatcher.compareTitles("కృప", "హల్లెలూయ") < 0)
    }

    @Test
    fun `cleanWebCopiedLyrics strips boilerplate and collapses blank lines`() {
        val raw = "  Grace abounds   \r\n\r\n\r\n\r\nMercy shines  \nSource: ExampleLyrics\nLyrics powered by Musixmatch\nCopy link\n"
        val cleaned = cleanWebCopiedLyrics(raw)
        assertEquals("Grace abounds\n\nMercy shines", cleaned)
    }

    @Test
    fun `buildLibraryEntries always produces unique header keys even for interleaved songs`() {
        val interleaved = listOf(
            Song(id = 1, title = "నువ్వు రావా", lyrics = "a"),
            Song(id = 2, title = "Amazing Grace", lyrics = "b"),
            Song(id = 3, title = "ఎక్కడికి వెళ్లావు", lyrics = "c"),
            Song(id = 4, title = "Pinned Song", lyrics = "d", isPinned = true),
            Song(id = 5, title = "Be Still", lyrics = "e"),
        )

        for (order in listOf(SortOrder.TELUGU_FIRST, SortOrder.ENGLISH_FIRST)) {
            val entries = buildLibraryEntries(interleaved, order, showGroupHeaders = true)
            val keys = entries.map { it.itemKey }
            assertEquals("Duplicate keys found for $order: $keys", keys.size, keys.toSet().size)
            val headerKeys = entries.filterIsInstance<LibraryListEntry.Header>().map { it.key }
            val expectedOrder = if (order == SortOrder.TELUGU_FIRST) {
                listOf("header_pinned", "header_telugu", "header_english")
            } else {
                listOf("header_pinned", "header_english", "header_telugu")
            }
            assertEquals(expectedOrder, headerKeys)
        }
    }
}
