package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.BackupHelper
import com.example.data.Song
import com.example.ui.components.AddToSetlistSheet
import com.example.ui.components.DuplicateSongsSheet
import com.example.ui.components.PhoneticDictionarySheet
import com.example.ui.components.SetlistsSheet
import com.example.ui.components.ThemePickerDialog
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.WebSearchScreen
import com.example.ui.util.SongShareHelper
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object Routes {
    const val LIBRARY = "library"
    const val READER = "reader/{songId}?setlistId={setlistId}"
    const val EDITOR = "editor?songId={songId}"
    const val WEB_SEARCH = "web_search?query={query}"

    fun reader(songId: Long, setlistId: Long = -1L) = "reader/$songId?setlistId=$setlistId"
    fun editorNew() = "editor?songId=-1"
    fun editorEdit(songId: Long) = "editor?songId=$songId"
    fun webSearch(query: String) = "web_search?query=${Uri.encode(query.trim())}"
}

@Composable
fun SelahApp(
    viewModel: LyricsViewModel,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val userPrefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val setlists by viewModel.setlists.collectAsStateWithLifecycle()
    val duplicateGroups by viewModel.duplicateGroups.collectAsStateWithLifecycle()
    val focusSearchTrigger by viewModel.focusSearchTrigger.collectAsStateWithLifecycle()
    val deepLink by viewModel.deepLinkRequest.collectAsStateWithLifecycle()

    var showThemeDialog by remember { mutableStateOf(false) }
    var showSetlistsSheet by remember { mutableStateOf(false) }
    var showDuplicatesSheet by remember { mutableStateOf(false) }
    var showDictionarySheet by remember { mutableStateOf(false) }
    var pendingAddToSetlistSongs by remember { mutableStateOf<List<Song>?>(null) }
    var pendingExportSongs by remember { mutableStateOf<List<Song>?>(null) }

    val songSavedMsg = stringResource(R.string.snackbar_song_saved)
    val songUpdatedMsg = stringResource(R.string.snackbar_song_updated)
    val pinnedMsg = stringResource(R.string.snackbar_pinned)
    val unpinnedMsg = stringResource(R.string.snackbar_unpinned)
    val pinnedManyFormat = stringResource(R.string.snackbar_pinned_many)
    val unpinnedManyFormat = stringResource(R.string.snackbar_unpinned_many)
    val copiedMsg = stringResource(R.string.snackbar_copied)
    val phoneticSavedMsg = stringResource(R.string.snackbar_phonetic_saved)
    val phoneticLearnedFormat = stringResource(R.string.snackbar_phonetic_learned)
    val phoneticResetMsg = stringResource(R.string.snackbar_phonetic_reset)
    val addedToSetlistFormat = stringResource(R.string.setlists_added_toast)
    val setlistDeletedFormat = stringResource(R.string.setlists_deleted_snackbar)
    val dupIgnoredMsg = stringResource(R.string.duplicates_ignored_toast)
    val dupIgnoredResetMsg = stringResource(R.string.duplicates_ignored_reset_toast)
    val shareChooserTitle = stringResource(R.string.share_chooser_title)
    val undoLabel = stringResource(R.string.snackbar_undo)
    val deletedFormat = stringResource(R.string.snackbar_song_deleted)
    val deletedManyFormat = stringResource(R.string.snackbar_songs_deleted_many)
    val defaultBackupName = stringResource(R.string.backup_default_filename)
    val exportedOneFormat = stringResource(R.string.snackbar_backup_exported_one)
    val exportedManyFormat = stringResource(R.string.snackbar_backup_exported_many)
    val importedNoneMsg = stringResource(R.string.snackbar_backup_imported_none)
    val importedOneFormat = stringResource(R.string.snackbar_backup_imported_one)
    val importedManyFormat = stringResource(R.string.snackbar_backup_imported_many)
    val importedFullFormat = stringResource(R.string.snackbar_backup_imported_full)
    val backupErrorMsg = stringResource(R.string.snackbar_backup_error)

    fun showShortSnackbar(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        val selectedForExport = pendingExportSongs
        pendingExportSongs = null
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val (count, json) = viewModel.exportBackupJson(selectedForExport)
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Output stream unavailable")
                    count
                }
            }
            result.onSuccess { count ->
                val message = if (count == 1) {
                    String.format(exportedOneFormat, count)
                } else {
                    String.format(exportedManyFormat, count)
                }
                showShortSnackbar(message)
            }.onFailure {
                showShortSnackbar(backupErrorMsg)
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val jsonResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val buffer = ByteArray(8 * 1024)
                        val out = ByteArrayOutputStream()
                        var totalBytes = 0
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            totalBytes += read
                            if (totalBytes > BackupHelper.MAX_BACKUP_BYTES) {
                                throw IllegalArgumentException("Backup file exceeds size limit")
                            }
                            out.write(buffer, 0, read)
                        }
                        out.toString(Charsets.UTF_8.name())
                    } ?: error("Input stream unavailable")
                }
            }

            val rawJson = jsonResult.getOrElse {
                showShortSnackbar(backupErrorMsg)
                return@launch
            }

            viewModel.importBackupJson(rawJson)
                .onSuccess { summary ->
                    val message = when {
                        summary.setlistsAdded > 0 || summary.wordsAdded > 0 ->
                            String.format(
                                importedFullFormat,
                                summary.songsAdded,
                                summary.setlistsAdded,
                                summary.wordsAdded,
                            )
                        summary.songsAdded == 0 -> importedNoneMsg
                        summary.songsAdded == 1 -> String.format(importedOneFormat, summary.songsAdded)
                        else -> String.format(importedManyFormat, summary.songsAdded)
                    }
                    showShortSnackbar(message)
                }
                .onFailure {
                    showShortSnackbar(backupErrorMsg)
                }
        }
    }

    fun handleDeleteWithUndo(song: Song, popToLibrary: Boolean) {
        viewModel.deleteSong(song) {
            if (popToLibrary) {
                navController.popBackStack(Routes.LIBRARY, inclusive = false)
            }
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = String.format(deletedFormat, song.title),
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.undoLastDelete()
                }
            }
        }
    }

    fun handleBulkDeleteWithUndo(songs: List<Song>) {
        if (songs.isEmpty()) return
        viewModel.deleteSongs(songs) {
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val message = if (songs.size == 1) {
                    String.format(deletedFormat, songs.first().title)
                } else {
                    String.format(deletedManyFormat, songs.size)
                }
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.undoLastDelete()
                }
            }
        }
    }

    fun handleTogglePin(song: Song) {
        viewModel.togglePin(song) { isPinnedNow ->
            showShortSnackbar(if (isPinnedNow) pinnedMsg else unpinnedMsg)
        }
    }

    fun handleBulkSetPinned(songs: List<Song>, pinned: Boolean) {
        if (songs.isEmpty()) return
        viewModel.setPinnedForSongs(songs, pinned) { count, isPinnedNow ->
            val message = if (count == 1) {
                if (isPinnedNow) pinnedMsg else unpinnedMsg
            } else {
                String.format(if (isPinnedNow) pinnedManyFormat else unpinnedManyFormat, count)
            }
            showShortSnackbar(message)
        }
    }

    fun handleCopySong(song: Song) {
        if (SongShareHelper.copySongToClipboard(context, song)) {
            showShortSnackbar(copiedMsg)
        }
    }

    fun handleShareSong(song: Song) {
        SongShareHelper.shareSong(context, song, shareChooserTitle)
    }

    // Consume deep-link requests coming from home screen widgets
    LaunchedEffect(deepLink) {
        val request = deepLink ?: return@LaunchedEffect
        when (request) {
            DeepLinkRequest.FocusSearch -> {
                navController.popBackStack(Routes.LIBRARY, inclusive = false)
                viewModel.requestSearchFocus()
            }

            DeepLinkRequest.OpenAddSong -> {
                navController.navigate(Routes.editorNew()) {
                    launchSingleTop = true
                }
            }

            is DeepLinkRequest.OpenSong -> {
                navController.popBackStack(Routes.LIBRARY, inclusive = false)
                navController.navigate(Routes.reader(request.songId)) {
                    launchSingleTop = true
                }
            }
        }
        viewModel.consumeDeepLink()
    }

    NavHost(
        navController = navController,
        startDestination = Routes.LIBRARY,
        enterTransition = {
            fadeIn(animationSpec = tween(220)) +
                slideInHorizontally(animationSpec = tween(220)) { it / 14 }
        },
        exitTransition = {
            fadeOut(animationSpec = tween(180))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(200))
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(180)) +
                slideOutHorizontally(animationSpec = tween(180)) { it / 14 }
        },
    ) {
        composable(Routes.LIBRARY) {
            LibraryScreen(
                uiState = libraryState,
                themeMode = userPrefs.themeMode,
                libraryLayout = userPrefs.libraryLayout,
                sortOrder = userPrefs.sortOrder,
                focusSearchTrigger = focusSearchTrigger,
                snackbarHostState = snackbarHostState,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onClearSearch = viewModel::clearSearch,
                onOpenThemePicker = { showThemeDialog = true },
                onOpenSetlists = { showSetlistsSheet = true },
                onToggleLayout = viewModel::toggleLibraryLayout,
                onSelectSortOrder = viewModel::setSortOrder,
                onAddSongClick = { navController.navigate(Routes.editorNew()) },
                onSongClick = { song -> navController.navigate(Routes.reader(song.id)) },
                onTogglePin = ::handleTogglePin,
                onEditSong = { song -> navController.navigate(Routes.editorEdit(song.id)) },
                onShareSong = ::handleShareSong,
                onCopySong = ::handleCopySong,
                onDeleteSong = { song -> handleDeleteWithUndo(song, popToLibrary = false) },
                onBulkSetPinned = ::handleBulkSetPinned,
                onBulkAddToSetlist = { songs -> pendingAddToSetlistSongs = songs },
                onBulkExport = { songs ->
                    pendingExportSongs = songs
                    exportBackupLauncher.launch(defaultBackupName)
                },
                onBulkDelete = ::handleBulkDeleteWithUndo,
                onSearchWebClick = { query ->
                    navController.navigate(Routes.webSearch(query))
                },
                onShowMessage = ::showShortSnackbar,
                voiceSearchTelugu = userPrefs.voiceSearchTelugu,
                onToggleVoiceLanguage = viewModel::toggleVoiceSearchTelugu,
            )
        }

        composable(
            route = Routes.READER,
            arguments = listOf(
                navArgument("songId") { type = NavType.LongType },
                navArgument("setlistId") {
                    type = NavType.LongType
                    defaultValue = -1L
                },
            ),
        ) { backStackEntry ->
            val songId = backStackEntry.arguments?.getLong("songId") ?: -1L
            val setlistId = backStackEntry.arguments?.getLong("setlistId") ?: -1L
            val songFlow = remember(songId) { viewModel.observeSong(songId) }
            val song by songFlow.collectAsStateWithLifecycle()
            val activeSetlist = if (setlistId > 0L) {
                setlists.firstOrNull { it.setlist.id == setlistId }
            } else {
                null
            }
            val pagerSongs = activeSetlist?.songs
                ?: (libraryState as? LibraryUiState.Content)?.songs.orEmpty()

            ReaderScreen(
                initialSongId = songId,
                fallbackSong = song,
                songsList = pagerSongs,
                setlistName = activeSetlist?.setlist?.name,
                readerFontSizeSp = userPrefs.readerFontSizeSp,
                lineSpacingMultiplier = userPrefs.lineSpacingMultiplier,
                lyricsAlignment = userPrefs.lyricsAlignment,
                autoScrollSpeed = userPrefs.autoScrollSpeed,
                readerScriptMode = userPrefs.readerScriptMode,
                snackbarHostState = snackbarHostState,
                onBack = { navController.popBackStack() },
                onEdit = { s -> navController.navigate(Routes.editorEdit(s.id)) },
                onSavePhoneticLyrics = { id, orig, phon, isReset ->
                    viewModel.updatePhoneticLyrics(id, orig, phon) { learned ->
                        val msg = when {
                            isReset -> phoneticResetMsg
                            learned > 0 -> String.format(phoneticLearnedFormat, learned)
                            else -> phoneticSavedMsg
                        }
                        showShortSnackbar(msg)
                    }
                },
                onScriptModeChange = viewModel::setReaderScriptMode,
                onTogglePin = ::handleTogglePin,
                onAddToSetlist = { s -> pendingAddToSetlistSongs = listOf(s) },
                onDelete = { s -> handleDeleteWithUndo(s, popToLibrary = true) },
                onShare = { title, lyrics ->
                    SongShareHelper.shareText(context, title, lyrics, shareChooserTitle)
                },
                onCopy = { title, lyrics ->
                    if (SongShareHelper.copyTextToClipboard(context, title, lyrics)) {
                        showShortSnackbar(copiedMsg)
                    }
                },
                onFontSizeChange = viewModel::setReaderFontSizeSp,
                onLineSpacingChange = viewModel::setLineSpacingMultiplier,
                onAlignmentChange = viewModel::setLyricsAlignment,
                onAutoScrollSpeedChange = viewModel::setAutoScrollSpeed,
                onShowMessage = ::showShortSnackbar,
                keepScreenAwake = userPrefs.keepScreenAwake,
                onKeepScreenAwakeChange = viewModel::setKeepScreenAwake,
            )
        }

        composable(
            route = Routes.EDITOR,
            arguments = listOf(
                navArgument("songId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            ),
        ) { backStackEntry ->
            val songId = backStackEntry.arguments?.getLong("songId") ?: -1L
            val isEditing = songId > 0L

            val loadedSong by produceState<Song?>(initialValue = null, songId) {
                value = if (isEditing) viewModel.getSongOnce(songId) else null
            }

            if (!isEditing || loadedSong != null) {
                EditorScreen(
                    existingSong = loadedSong,
                    isEditing = isEditing,
                    onBack = { navController.popBackStack() },
                    onSave = { title, lyrics ->
                        val current = loadedSong
                        if (isEditing && current != null) {
                            viewModel.updateSong(current, title, lyrics) {
                                navController.popBackStack()
                                showShortSnackbar(songUpdatedMsg)
                            }
                        } else {
                            viewModel.addSong(title, lyrics) {
                                navController.popBackStack()
                                showShortSnackbar(songSavedMsg)
                            }
                        }
                    },
                )
            }
        }

        composable(
            route = Routes.WEB_SEARCH,
            arguments = listOf(
                navArgument("query") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            ),
        ) { backStackEntry ->
            val query = backStackEntry.arguments?.getString("query").orEmpty()

            WebSearchScreen(
                query = query,
                onClose = { navController.popBackStack() },
                onSaveCopiedLyrics = { title, lyrics, onSaved ->
                    viewModel.addSong(title, lyrics) { newId ->
                        onSaved(newId)
                    }
                },
                onRenameSavedSong = { songId, newTitle, onRenamed ->
                    viewModel.renameSong(songId, newTitle, onRenamed)
                },
                onViewSavedSong = { songId ->
                    viewModel.clearSearch()
                    navController.popBackStack(Routes.LIBRARY, inclusive = false)
                    navController.navigate(Routes.reader(songId)) {
                        launchSingleTop = true
                    }
                },
                onUndoSavedSong = { songId ->
                    viewModel.deleteSongById(songId)
                },
            )
        }
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            currentMode = userPrefs.themeMode,
            amoledDark = userPrefs.amoledDark,
            duplicateGroupCount = duplicateGroups.size,
            learnedWordCount = userPrefs.customPhoneticWords.size,
            onSelectMode = viewModel::setThemeMode,
            onToggleAmoled = viewModel::setAmoledDark,
            onOpenDuplicates = { showDuplicatesSheet = true },
            onOpenDictionary = { showDictionarySheet = true },
            onExportBackup = {
                pendingExportSongs = null
                exportBackupLauncher.launch(defaultBackupName)
            },
            onImportBackup = {
                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onDismiss = { showThemeDialog = false },
        )
    }

    if (showDuplicatesSheet) {
        DuplicateSongsSheet(
            groups = duplicateGroups,
            ignoredPairCount = userPrefs.ignoredDuplicatePairs.size,
            onRemoveSongs = ::handleBulkDeleteWithUndo,
            onIgnoreGroup = { group ->
                viewModel.ignoreDuplicateGroup(group)
                showShortSnackbar(dupIgnoredMsg)
            },
            onResetIgnored = {
                viewModel.resetIgnoredDuplicates()
                showShortSnackbar(dupIgnoredResetMsg)
            },
            onDismiss = { showDuplicatesSheet = false },
        )
    }

    if (showDictionarySheet) {
        PhoneticDictionarySheet(
            words = userPrefs.customPhoneticWords,
            onUpsertWord = viewModel::upsertCustomPhoneticWord,
            onDeleteWord = viewModel::removeCustomPhoneticWord,
            onClearAll = viewModel::clearCustomPhoneticWords,
            onDismiss = { showDictionarySheet = false },
        )
    }

    if (showSetlistsSheet) {
        val allLibrarySongs by viewModel.allSongs.collectAsStateWithLifecycle()
        SetlistsSheet(
            setlists = setlists,
            allSongs = allLibrarySongs,
            onCreateSetlist = { name -> viewModel.createSetlist(name) },
            onRenameSetlist = viewModel::renameSetlist,
            onDeleteSetlist = { item ->
                viewModel.deleteSetlist(item) {
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        val result = snackbarHostState.showSnackbar(
                            message = String.format(setlistDeletedFormat, item.setlist.name),
                            actionLabel = undoLabel,
                            duration = SnackbarDuration.Long,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.undoLastSetlistDelete()
                        }
                    }
                }
            },
            onAddSongsToSetlist = { slId, songIds ->
                viewModel.addSongsToSetlist(slId, songIds)
            },
            onOpenSetlistSong = { slId, sId ->
                showSetlistsSheet = false
                navController.navigate(Routes.reader(sId, slId))
            },
            onMoveSong = viewModel::moveSongInSetlist,
            onRemoveSong = viewModel::removeSongFromSetlist,
            onDismiss = { showSetlistsSheet = false },
        )
    }

    pendingAddToSetlistSongs?.let { targets ->
        AddToSetlistSheet(
            setlists = setlists,
            onSelectSetlist = { sl ->
                viewModel.addSongsToSetlist(sl.id, targets.map { it.id }) {
                    showShortSnackbar(String.format(addedToSetlistFormat, sl.name))
                }
                pendingAddToSetlistSongs = null
            },
            onCreateAndAdd = { name ->
                viewModel.createSetlist(name, targets.map { it.id }) {
                    showShortSnackbar(String.format(addedToSetlistFormat, name))
                }
                pendingAddToSetlistSongs = null
            },
            onDismiss = { pendingAddToSetlistSongs = null },
        )
    }
}
