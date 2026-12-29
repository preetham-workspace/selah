package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppDatabase
import com.example.data.SetlistRepository
import com.example.data.SongRepository
import com.example.data.UserPreferencesRepository
import com.example.ui.DeepLinkRequest
import com.example.ui.LyricsViewModel
import com.example.ui.SelahApp
import com.example.ui.theme.SelahTheme
import com.example.widget.WidgetIntents

class MainActivity : ComponentActivity() {

    private val viewModel: LyricsViewModel by viewModels {
        val db = AppDatabase.getInstance(applicationContext)
        LyricsViewModel.Factory(
            songRepository = SongRepository(db.songDao(), applicationContext),
            setlistRepository = SetlistRepository(db.setlistDao(), db.songDao()),
            prefsRepository = UserPreferencesRepository(applicationContext),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            handleWidgetIntent(intent)
        }

        setContent {
            val prefs by viewModel.userPrefs.collectAsStateWithLifecycle()
            SelahTheme(
                themeMode = prefs.themeMode,
                amoledDark = prefs.amoledDark,
            ) {
                SelahApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.getStringExtra(WidgetIntents.EXTRA_ACTION) ?: return
        when (action) {
            WidgetIntents.ACTION_SEARCH -> viewModel.submitDeepLink(DeepLinkRequest.FocusSearch)
            WidgetIntents.ACTION_ADD -> viewModel.submitDeepLink(DeepLinkRequest.OpenAddSong)
            WidgetIntents.ACTION_OPEN_SONG -> {
                val songId = intent.getLongExtra(WidgetIntents.EXTRA_SONG_ID, -1L)
                if (songId > 0L) {
                    viewModel.submitDeepLink(DeepLinkRequest.OpenSong(songId))
                }
            }
        }
        intent.removeExtra(WidgetIntents.EXTRA_ACTION)
    }
}
