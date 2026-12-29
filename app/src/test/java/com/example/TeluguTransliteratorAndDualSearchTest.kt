package com.example

import com.example.data.BackupHelper
import com.example.data.Song
import com.example.data.SongSearchMatcher
import com.example.data.TeluguTransliterator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TeluguTransliteratorAndDualSearchTest {

    @Test
    fun `transliterates common telugu lyrics into readable phonetic english`() {
        val result = TeluguTransliterator.transliterateToPhoneticEnglish(
            "నువ్వు రావా యేసయ్యా\nఎక్కడికి వెళ్లావు నా ప్రభువా"
        )
        val lines = result.lines()
        assertEquals(2, lines.size)
        assertTrue(lines[0].equals("Nuvvu raava yesayya", ignoreCase = true))
        assertTrue(lines[1].equals("Ekkadiki vellaavu naa prabhuva", ignoreCase = true))
    }

    @Test
    fun `handles anusvara context as m before labials and word end, n otherwise`() {
        assertEquals("Sampoorna", TeluguTransliterator.transliterateToPhoneticEnglish("సంపూర్ణ"))
        assertEquals("Santosham", TeluguTransliterator.transliterateToPhoneticEnglish("సంతోషం"))
    }

    @Test
    fun `preserves mixed numbers, punctuation, and english words`() {
        val result = TeluguTransliterator.transliterateToPhoneticEnglish("2. Praise - నా ప్రభువా!")
        assertTrue(result.startsWith("2. Praise - "))
        assertTrue(result.endsWith("!"))
        assertTrue(result.contains("naa prabhuva", ignoreCase = true))
    }

    @Test
    fun `searches and shows matching snippet across both original and custom phonetic versions`() {
        val songs = listOf(
            Song(
                id = 1,
                title = "నువ్వు రావా",
                lyrics = "నువ్వు రావా యేసయ్యా\nనా హృదయములోకి",
            ),
            Song(
                id = 2,
                title = "Grace Song",
                lyrics = "Original English verse",
                phoneticLyrics = "Nee krupa chaalu prabhuva",
            ),
        )

        // Auto-generated phonetic English search hits Telugu song.
        val autoHits = SongSearchMatcher.filterAndRank(songs, "hrudayamuloki")
        assertEquals(listOf(1L), autoHits.map { it.id })
        val autoSnippet = SongSearchMatcher.findMatchedSnippet(songs[0], "hrudayamuloki")
        assertTrue(autoSnippet.contains("hrudayamuloki", ignoreCase = true))

        // Telugu query hits original Telugu line.
        val teluguSnippet = SongSearchMatcher.findMatchedSnippet(songs[0], "హృదయములోకి")
        assertEquals("నా హృదయములోకి", teluguSnippet)

        // Custom phoneticLyrics on non-Telugu song is searchable and returned in snippet.
        val customHits = SongSearchMatcher.filterAndRank(songs, "krupa chaalu")
        assertEquals(listOf(2L), customHits.map { it.id })
        assertEquals("Nee krupa chaalu prabhuva", SongSearchMatcher.findMatchedSnippet(songs[1], "krupa"))
    }

    @Test
    fun `backup preserves phoneticLyrics and accepts legacy backups without it`() {
        val withPhonetic = listOf(
            Song(
                id = 1,
                title = "Test",
                lyrics = "Original",
                phoneticLyrics = "Custom phonetic text",
                isPinned = true,
                updatedAt = 42L,
            )
        )
        val roundTrip = BackupHelper.parseSongsFromJson(BackupHelper.exportToJson(withPhonetic)).getOrThrow()
        assertEquals("Custom phonetic text", roundTrip[0].phoneticLyrics)

        val legacyJson = """{"app":"Selah","version":1,"songs":[{"title":"Old Song","lyrics":"Kept safely","isPinned":true,"updatedAt":99}]}"""
        val legacyParsed = BackupHelper.parseSongsFromJson(legacyJson).getOrThrow()
        assertEquals(1, legacyParsed.size)
        assertEquals("Old Song", legacyParsed[0].title)
        assertEquals("", legacyParsed[0].phoneticLyrics)
    }

    @Test
    fun `buildBilingualLines pairs lines, keeps stanza breaks, and avoids duplicating english lines`() {
        val original = "నువ్వు రావా యేసయ్యా\n\nHallelujah\nనా ప్రభువా"
        val phonetic = "Nuvvu raava yesayya\n\nHallelujah\nNaa prabhuva"

        val lines = TeluguTransliterator.buildBilingualLines(original, phonetic)
        assertEquals(4, lines.size)
        assertEquals("నువ్వు రావా యేసయ్యా", lines[0].original)
        assertEquals("Nuvvu raava yesayya", lines[0].phonetic)
        assertEquals("", lines[1].original)
        assertEquals("", lines[1].phonetic)
        assertEquals("Hallelujah", lines[2].original)
        assertEquals("", lines[2].phonetic)
        assertEquals("నా ప్రభువా", lines[3].original)
        assertEquals("Naa prabhuva", lines[3].phonetic)
    }

    @Test
    fun `uses curated worship dictionary and learns custom word overrides`() {
        TeluguTransliterator.setCustomWordOverrides(emptyMap())
        try {
            assertEquals("Hallelujah", TeluguTransliterator.transliterateToPhoneticEnglish("హల్లెలూయ"))
            assertEquals("Aaraadhana", TeluguTransliterator.transliterateToPhoneticEnglish("ఆరాధన"))
            assertEquals("Krupa", TeluguTransliterator.transliterateToPhoneticEnglish("కృప"))

            val learned = TeluguTransliterator.learnWordCorrections(
                originalLyrics = "నువ్వు రావా యేసయ్యా",
                editedPhonetic = "Neavu ravaa yesayyaa",
            )
            assertEquals("neavu", learned["నువ్వు"])
            assertEquals("ravaa", learned["రావా"])
            assertEquals("yesayyaa", learned["యేసయ్యా"])

            TeluguTransliterator.setCustomWordOverrides(learned)
            assertEquals("Neavu ravaa yesayyaa", TeluguTransliterator.transliterateToPhoneticEnglish("నువ్వు రావా యేసయ్యా"))
        } finally {
            TeluguTransliterator.setCustomWordOverrides(emptyMap())
        }
    }
}
