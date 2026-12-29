package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.LyricsAlignment
import com.example.data.ReaderScriptMode
import com.example.data.Song
import com.example.ui.screens.ReaderScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReaderPagerCrashTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `reader handles shrinking from multiple songs to singleton fallback while on page 1`() {
        val song1 = Song(id = 1L, title = "Song One", lyrics = "First line")
        val song2 = Song(id = 2L, title = "Song Two", lyrics = "Second line")

        var songsList by mutableStateOf(listOf(song1, song2))
        var fallbackSong by mutableStateOf<Song?>(song2)

        composeTestRule.setContent {
            MaterialTheme {
                ReaderScreen(
                    initialSongId = 2L,
                    fallbackSong = fallbackSong,
                    songsList = songsList,
                    readerFontSizeSp = 18f,
                    lineSpacingMultiplier = 1.4f,
                    lyricsAlignment = LyricsAlignment.LEFT,
                    autoScrollSpeed = 30f,
                    readerScriptMode = ReaderScriptMode.ORIGINAL,
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onEdit = {},
                    onSavePhoneticLyrics = { _, _, _, _ -> },
                    onScriptModeChange = {},
                    onTogglePin = {},
                    onAddToSetlist = {},
                    onDelete = {},
                    onShare = { _, _ -> },
                    onCopy = { _, _ -> },
                    onFontSizeChange = {},
                    onLineSpacingChange = {},
                    onAlignmentChange = {},
                    onAutoScrollSpeedChange = {},
                    onShowMessage = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Simulate songsList becoming empty while viewing index 1 so pagerSongs shrinks to SingletonList(song2)
        composeTestRule.runOnIdle {
            songsList = emptyList()
            fallbackSong = song2
        }
        composeTestRule.waitForIdle()

        // Simulate restoring full list again
        composeTestRule.runOnIdle {
            songsList = listOf(song1, song2)
        }
        composeTestRule.waitForIdle()

        // Simulate shrinking to a different single song
        composeTestRule.runOnIdle {
            songsList = listOf(song1)
            fallbackSong = song1
        }
        composeTestRule.waitForIdle()
    }
}
