package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Abc
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LibraryLayout
import com.example.data.Song
import com.example.data.SongSearchMatcher
import com.example.data.SortOrder
import com.example.data.ThemeMode
import com.example.ui.LibraryUiState
import com.example.ui.components.EmptyLibraryView
import com.example.ui.components.EmptySearchView
import com.example.ui.components.IndexScrubberBar
import com.example.ui.components.buildSongIndexEntries
import com.example.ui.theme.LoraFontFamily
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    themeMode: ThemeMode,
    libraryLayout: LibraryLayout,
    sortOrder: SortOrder,
    focusSearchTrigger: Int,
    snackbarHostState: SnackbarHostState,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onOpenSetlists: () -> Unit,
    onToggleLayout: () -> Unit,
    onSelectSortOrder: (SortOrder) -> Unit,
    onAddSongClick: () -> Unit,
    onSongClick: (Song) -> Unit,
    onTogglePin: (Song) -> Unit,
    onEditSong: (Song) -> Unit,
    onShareSong: (Song) -> Unit,
    onCopySong: (Song) -> Unit,
    onDeleteSong: (Song) -> Unit,
    onBulkSetPinned: (List<Song>, Boolean) -> Unit,
    onBulkAddToSetlist: (List<Song>) -> Unit,
    onBulkExport: (List<Song>) -> Unit,
    onBulkDelete: (List<Song>) -> Unit,
    onSearchWebClick: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    voiceSearchTelugu: Boolean = false,
    onToggleVoiceLanguage: () -> Unit = {},
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val voicePrompt = stringResource(R.string.voice_search_prompt)
    val voiceUnavailableMsg = stringResource(R.string.voice_search_unavailable)
    var pendingDeleteSong by remember { mutableStateOf<Song?>(null) }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                onSearchQueryChange(spoken)
            }
        }
    }

    val voiceLangSwitchedTe = stringResource(R.string.voice_lang_switched_te)
    val voiceLangSwitchedEn = stringResource(R.string.voice_lang_switched_en)

    fun launchVoiceSearch() {
        val langTag = if (voiceSearchTelugu) "te-IN" else "en-IN"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, voicePrompt)
        }
        runCatching { voiceSearchLauncher.launch(intent) }
            .onFailure { onShowMessage(voiceUnavailableMsg) }
    }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }

    val visibleSongs = (uiState as? LibraryUiState.Content)?.songs.orEmpty()
    val selectedSongs = remember(visibleSongs, selectedIds) {
        visibleSongs.filter { it.id in selectedIds }
    }
    val inSelectionMode = selectedSongs.isNotEmpty()

    LaunchedEffect(visibleSongs) {
        if (selectedIds.isNotEmpty()) {
            val validIds = visibleSongs.mapTo(HashSet()) { it.id }
            val filtered = selectedIds.intersect(validIds)
            if (filtered.size != selectedIds.size) {
                selectedIds = filtered
            }
        }
    }

    BackHandler(enabled = inSelectionMode) {
        selectedIds = emptySet()
    }

    fun toggleSelection(songId: Long) {
        selectedIds = if (songId in selectedIds) {
            selectedIds - songId
        } else {
            selectedIds + songId
        }
    }

    LaunchedEffect(focusSearchTrigger) {
        if (focusSearchTrigger > 0) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val totalCount = (uiState as? LibraryUiState.Content)?.totalSongCount ?: 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            AnimatedVisibility(
                visible = totalCount > 0 && !inSelectionMode,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                FloatingActionButton(
                    onClick = onAddSongClick,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("add_song_fab"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_song),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
            ) {
                AnimatedContent(
                    targetState = inSelectionMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "library_header_transition",
                ) { selecting ->
                    if (selecting) {
                        val allSelected = visibleSongs.isNotEmpty() && selectedSongs.size == visibleSongs.size
                        val shouldPin = selectedSongs.any { !it.isPinned }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("selection_top_bar"),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            tonalElevation = 2.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { selectedIds = emptySet() },
                                    modifier = Modifier.testTag("selection_close_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_close_selection),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                Text(
                                    text = "${selectedSongs.size}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 2.dp),
                                )
                                IconButton(
                                    onClick = {
                                        selectedIds = if (allSelected) {
                                            emptySet()
                                        } else {
                                            visibleSongs.mapTo(LinkedHashSet()) { it.id }
                                        }
                                    },
                                    modifier = Modifier.testTag("selection_select_all_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SelectAll,
                                        contentDescription = stringResource(R.string.cd_select_all),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val targets = selectedSongs.toList()
                                        selectedIds = emptySet()
                                        onBulkAddToSetlist(targets)
                                    },
                                    modifier = Modifier.testTag("selection_setlist_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                        contentDescription = stringResource(R.string.cd_add_to_setlist),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val targets = selectedSongs.toList()
                                        selectedIds = emptySet()
                                        onBulkSetPinned(targets, shouldPin)
                                    },
                                    modifier = Modifier.testTag("selection_pin_button"),
                                ) {
                                    Icon(
                                        imageVector = if (shouldPin) Icons.Outlined.PushPin else Icons.Rounded.PushPin,
                                        contentDescription = stringResource(R.string.cd_pin_selected),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val targets = selectedSongs.toList()
                                        selectedIds = emptySet()
                                        onBulkExport(targets)
                                    },
                                    modifier = Modifier.testTag("selection_export_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FileUpload,
                                        contentDescription = stringResource(R.string.cd_export_selected),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                IconButton(
                                    onClick = { showBulkDeleteDialog = true },
                                    modifier = Modifier.testTag("selection_delete_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.cd_delete_selected),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    } else {
                        // Minimal Top Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 24.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    fontFamily = LoraFontFamily,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                if (totalCount > 0) {
                                    Spacer(modifier = Modifier.width(12.dp))
                                    OfflineReadyChip()
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AnimatedVisibility(
                                    visible = totalCount > 0,
                                    enter = fadeIn(),
                                    exit = fadeOut(),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = onOpenSetlists,
                                            modifier = Modifier.testTag("setlists_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                                contentDescription = stringResource(R.string.cd_open_setlists),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = onToggleLayout,
                                            modifier = Modifier.testTag("layout_toggle_button"),
                                        ) {
                                            val isGrid = libraryLayout == LibraryLayout.GRID
                                            Icon(
                                                imageVector = if (isGrid) {
                                                    Icons.AutoMirrored.Outlined.ViewList
                                                } else {
                                                    Icons.Outlined.GridView
                                                },
                                                contentDescription = stringResource(
                                                    if (isGrid) R.string.cd_switch_to_list else R.string.cd_switch_to_grid
                                                ),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = onOpenThemePicker,
                                    modifier = Modifier.testTag("theme_picker_button"),
                                ) {
                                    val themeIcon = when (themeMode) {
                                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                                        ThemeMode.SYSTEM -> Icons.Outlined.Palette
                                    }
                                    Icon(
                                        imageVector = themeIcon,
                                        contentDescription = stringResource(R.string.cd_theme_settings),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Content
                when (uiState) {
                    LibraryUiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize())
                    }

                    is LibraryUiState.Content -> {
                        val highlightTerms = remember(uiState.searchQuery) {
                            SongSearchMatcher.highlightTermsForQuery(uiState.searchQuery)
                        }

                        SearchPillBar(
                            query = uiState.searchQuery,
                            voiceSearchTelugu = voiceSearchTelugu,
                            onToggleVoiceLanguage = {
                                val nextTelugu = !voiceSearchTelugu
                                onToggleVoiceLanguage()
                                onShowMessage(if (nextTelugu) voiceLangSwitchedTe else voiceLangSwitchedEn)
                            },
                            onQueryChange = onSearchQueryChange,
                            onVoiceClick = ::launchVoiceSearch,
                            onClear = {
                                onClearSearch()
                                focusManager.clearFocus()
                            },
                            onSearchDone = { focusManager.clearFocus() },
                            focusRequester = focusRequester,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                        )

                        if (uiState.totalSongCount > 0 && uiState.searchQuery.isBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 24.dp, end = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (uiState.totalSongCount == 1) {
                                        stringResource(R.string.songs_count_one, uiState.totalSongCount)
                                    } else {
                                        stringResource(R.string.songs_count_many, uiState.totalSongCount)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                SortPickerButton(
                                    sortOrder = sortOrder,
                                    onSelectSortOrder = onSelectSortOrder,
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = Triple(
                                uiState.totalSongCount == 0 && uiState.searchQuery.isBlank(),
                                uiState.songs.isEmpty(),
                                uiState.songs,
                            ),
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "library_content_transition",
                            modifier = Modifier.fillMaxSize(),
                        ) { (isLibraryEmpty, isListEmpty, songs) ->
                            when {
                                isLibraryEmpty -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        EmptyLibraryView(
                                            themeMode = themeMode,
                                            onAddSongClick = onAddSongClick,
                                        )
                                    }
                                }

                                isListEmpty -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.TopCenter,
                                    ) {
                                        EmptySearchView(
                                            query = uiState.searchQuery,
                                            onSearchWeb = { onSearchWebClick(uiState.searchQuery) },
                                            onClearSearch = onClearSearch,
                                        )
                                    }
                                }

                                else -> {
                                    AnimatedContent(
                                        targetState = libraryLayout,
                                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                                        label = "library_layout_transition",
                                        modifier = Modifier.fillMaxSize(),
                                    ) { layoutMode ->
                                        val appliedSortOrder = uiState.appliedSortOrder
                                        val entries = remember(songs, appliedSortOrder, uiState.searchQuery) {
                                            buildLibraryEntries(
                                                songs = songs,
                                                sortOrder = appliedSortOrder,
                                                showGroupHeaders = uiState.searchQuery.isBlank() &&
                                                    (appliedSortOrder == SortOrder.TELUGU_FIRST || appliedSortOrder == SortOrder.ENGLISH_FIRST),
                                            )
                                        }
                                        val indexEntries = remember(songs, appliedSortOrder, uiState.searchQuery) {
                                            if (uiState.searchQuery.isBlank()) {
                                                buildSongIndexEntries(songs, appliedSortOrder)
                                            } else {
                                                emptyList()
                                            }
                                        }
                                        val songToEntryIndex = remember(entries) {
                                            val map = HashMap<Long, Int>(entries.size)
                                            entries.forEachIndexed { idx, entry ->
                                                if (entry is LibraryListEntry.SongItem) {
                                                    map[entry.song.id] = idx
                                                }
                                            }
                                            map
                                        }
                                        val listState = rememberLazyListState()
                                        val gridState = rememberLazyStaggeredGridState()
                                        val endPadding = if (indexEntries.isNotEmpty()) 34.dp else 20.dp

                                        Box(modifier = Modifier.fillMaxSize()) {
                                            if (layoutMode == LibraryLayout.GRID) {
                                                LazyVerticalStaggeredGrid(
                                                    state = gridState,
                                                    columns = StaggeredGridCells.Adaptive(minSize = 136.dp),
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .testTag("songs_grid"),
                                                    contentPadding = PaddingValues(
                                                        start = 20.dp,
                                                        end = endPadding,
                                                        top = 8.dp,
                                                        bottom = 96.dp,
                                                    ),
                                                    verticalItemSpacing = 12.dp,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                ) {
                                                    staggeredItems(
                                                        items = entries,
                                                        key = { entry ->
                                                            when (entry) {
                                                                is LibraryListEntry.Header -> entry.key
                                                                is LibraryListEntry.SongItem -> entry.song.id
                                                            }
                                                        },
                                                        span = { entry ->
                                                            if (entry is LibraryListEntry.Header) {
                                                                StaggeredGridItemSpan.FullLine
                                                            } else {
                                                                StaggeredGridItemSpan.SingleLane
                                                            }
                                                        },
                                                    ) { entry ->
                                                        when (entry) {
                                                            is LibraryListEntry.Header -> {
                                                                LibrarySectionHeader(
                                                                    label = stringResource(entry.labelRes),
                                                                    modifier = Modifier.padding(top = 6.dp),
                                                                )
                                                            }

                                                            is LibraryListEntry.SongItem -> {
                                                                val song = entry.song
                                                                SongGridCard(
                                                                    song = song,
                                                                    searchQuery = uiState.searchQuery,
                                                                    highlightTerms = highlightTerms,
                                                                    inSelectionMode = inSelectionMode,
                                                                    isSelected = song.id in selectedIds,
                                                                    onClick = { onSongClick(song) },
                                                                    onSelectToggle = { toggleSelection(song.id) },
                                                                    onEnterSelectionMode = { selectedIds = selectedIds + song.id },
                                                                    onTogglePin = { onTogglePin(song) },
                                                                    onEdit = { onEditSong(song) },
                                                                    onShare = { onShareSong(song) },
                                                                    onCopy = { onCopySong(song) },
                                                                    onRequestDelete = { pendingDeleteSong = song },
                                                                    modifier = Modifier.animateItem(),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                LazyColumn(
                                                    state = listState,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .testTag("songs_list"),
                                                    contentPadding = PaddingValues(
                                                        start = 20.dp,
                                                        end = endPadding,
                                                        top = 8.dp,
                                                        bottom = 96.dp,
                                                    ),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    items(
                                                        items = entries,
                                                        key = { entry ->
                                                            when (entry) {
                                                                is LibraryListEntry.Header -> entry.key
                                                                is LibraryListEntry.SongItem -> entry.song.id
                                                            }
                                                        },
                                                    ) { entry ->
                                                        when (entry) {
                                                            is LibraryListEntry.Header -> {
                                                                LibrarySectionHeader(
                                                                    label = stringResource(entry.labelRes),
                                                                    modifier = Modifier.padding(top = 6.dp),
                                                                )
                                                            }

                                                            is LibraryListEntry.SongItem -> {
                                                                val song = entry.song
                                                                SongLibraryCard(
                                                                    song = song,
                                                                    searchQuery = uiState.searchQuery,
                                                                    highlightTerms = highlightTerms,
                                                                    inSelectionMode = inSelectionMode,
                                                                    isSelected = song.id in selectedIds,
                                                                    onClick = { onSongClick(song) },
                                                                    onSelectToggle = { toggleSelection(song.id) },
                                                                    onEnterSelectionMode = { selectedIds = selectedIds + song.id },
                                                                    onTogglePin = { onTogglePin(song) },
                                                                    onEdit = { onEditSong(song) },
                                                                    onShare = { onShareSong(song) },
                                                                    onCopy = { onCopySong(song) },
                                                                    onRequestDelete = { pendingDeleteSong = song },
                                                                    modifier = Modifier.animateItem(),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            if (indexEntries.isNotEmpty() && !inSelectionMode) {
                                                IndexScrubberBar(
                                                    entries = indexEntries,
                                                    onSelectSongIndex = { songIndex ->
                                                        val targetSong = songs.getOrNull(songIndex) ?: return@IndexScrubberBar
                                                        val entryIdx = songToEntryIndex[targetSong.id] ?: return@IndexScrubberBar
                                                        coroutineScope.launch {
                                                            if (layoutMode == LibraryLayout.GRID) {
                                                                gridState.scrollToItem(entryIdx)
                                                            } else {
                                                                listState.scrollToItem(entryIdx)
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .align(Alignment.CenterEnd)
                                                        .padding(end = 2.dp, top = 8.dp, bottom = 92.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteSong?.let { songToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSong = null },
            title = {
                Text(
                    text = stringResource(R.string.delete_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_dialog_message, songToDelete.title),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteSong = null
                        onDeleteSong(songToDelete)
                    },
                    modifier = Modifier.testTag("library_confirm_delete_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteSong = null },
                    modifier = Modifier.testTag("library_cancel_delete_button"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showBulkDeleteDialog && selectedSongs.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteDialog = false },
            title = {
                Text(
                    text = if (selectedSongs.size == 1) {
                        stringResource(R.string.delete_dialog_title)
                    } else {
                        stringResource(R.string.delete_selected_title, selectedSongs.size)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    text = if (selectedSongs.size == 1) {
                        stringResource(R.string.delete_dialog_message, selectedSongs.first().title)
                    } else {
                        stringResource(R.string.delete_selected_message)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val targets = selectedSongs.toList()
                        showBulkDeleteDialog = false
                        selectedIds = emptySet()
                        onBulkDelete(targets)
                    },
                    modifier = Modifier.testTag("library_confirm_bulk_delete_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBulkDeleteDialog = false },
                    modifier = Modifier.testTag("library_cancel_bulk_delete_button"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

internal sealed interface LibraryListEntry {
    val itemKey: Any
    data class Header(val key: String, val labelRes: Int) : LibraryListEntry {
        override val itemKey: Any get() = key
    }
    data class SongItem(val song: Song) : LibraryListEntry {
        override val itemKey: Any get() = song.id
    }
}

internal fun buildLibraryEntries(
    songs: List<Song>,
    sortOrder: SortOrder,
    showGroupHeaders: Boolean,
): List<LibraryListEntry> {
    if (!showGroupHeaders || songs.isEmpty()) {
        return songs.map { LibraryListEntry.SongItem(it) }
    }

    val pinned = ArrayList<Song>()
    val telugu = ArrayList<Song>()
    val english = ArrayList<Song>()
    for (song in songs) {
        when {
            song.isPinned -> pinned.add(song)
            SongSearchMatcher.isTeluguSong(song) -> telugu.add(song)
            else -> english.add(song)
        }
    }

    val distinctGroupCount = listOf(pinned.isNotEmpty(), telugu.isNotEmpty(), english.isNotEmpty()).count { it }
    if (distinctGroupCount <= 1) {
        return songs.map { LibraryListEntry.SongItem(it) }
    }

    val entries = ArrayList<LibraryListEntry>(songs.size + 3)
    if (pinned.isNotEmpty()) {
        entries.add(LibraryListEntry.Header(key = "header_pinned", labelRes = R.string.sort_section_pinned))
        pinned.forEach { entries.add(LibraryListEntry.SongItem(it)) }
    }
    val languageGroups = if (sortOrder == SortOrder.ENGLISH_FIRST) {
        listOf(
            Triple("header_english", R.string.sort_section_english, english),
            Triple("header_telugu", R.string.sort_section_telugu, telugu),
        )
    } else {
        listOf(
            Triple("header_telugu", R.string.sort_section_telugu, telugu),
            Triple("header_english", R.string.sort_section_english, english),
        )
    }
    for ((key, labelRes, group) in languageGroups) {
        if (group.isNotEmpty()) {
            entries.add(LibraryListEntry.Header(key = key, labelRes = labelRes))
            group.forEach { entries.add(LibraryListEntry.SongItem(it)) }
        }
    }
    return entries
}

@Composable
private fun LibrarySectionHeader(
    label: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Medium,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

@Composable
private fun SortPickerButton(
    sortOrder: SortOrder,
    onSelectSortOrder: (SortOrder) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    val shortLabelRes = when (sortOrder) {
        SortOrder.RECENT -> R.string.sort_recent
        SortOrder.OLDEST -> R.string.sort_oldest
        SortOrder.ALPHABETICAL -> R.string.sort_alpha
        SortOrder.ALPHABETICAL_DESC -> R.string.sort_alpha_desc
        SortOrder.TELUGU_FIRST -> R.string.sort_telugu_first_short
        SortOrder.ENGLISH_FIRST -> R.string.sort_english_first_short
        SortOrder.PHONETIC_AZ -> R.string.sort_phonetic_az_short
    }

    Box {
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .combinedClickable(
                    onClick = { expanded = true },
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.cd_toggle_sort),
                )
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("sort_toggle_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Sort,
                contentDescription = stringResource(R.string.cd_toggle_sort),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(shortLabelRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.testTag("sort_options_menu"),
        ) {
            SortMenuItem(
                label = stringResource(R.string.sort_recent),
                subtitle = null,
                icon = Icons.Rounded.Schedule,
                selected = sortOrder == SortOrder.RECENT,
                tag = "sort_option_recent",
                onClick = {
                    expanded = false
                    onSelectSortOrder(SortOrder.RECENT)
                },
            )
            SortMenuItem(
                label = stringResource(R.string.sort_oldest),
                subtitle = null,
                icon = Icons.Rounded.History,
                selected = sortOrder == SortOrder.OLDEST,
                tag = "sort_option_oldest",
                onClick = {
                    expanded = false
                    onSelectSortOrder(SortOrder.OLDEST)
                },
            )
            SortMenuItem(
                label = stringResource(R.string.sort_alpha),
                subtitle = null,
                icon = Icons.Rounded.SortByAlpha,
                selected = sortOrder == SortOrder.ALPHABETICAL,
                tag = "sort_option_alpha_asc",
                onClick = {
                    expanded = false
                    onSelectSortOrder(SortOrder.ALPHABETICAL)
                },
            )
            SortMenuItem(
                label = stringResource(R.string.sort_alpha_desc),
                subtitle = null,
                icon = Icons.AutoMirrored.Rounded.Sort,
                selected = sortOrder == SortOrder.ALPHABETICAL_DESC,
                tag = "sort_option_alpha_desc",
                onClick = {
                    expanded = false
                    onSelectSortOrder(SortOrder.ALPHABETICAL_DESC)
                },
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            SortMenuItem(
                label = stringResource(R.string.sort_telugu_first),
                subtitle = stringResource(R.string.sort_telugu_first_desc),
                icon = Icons.Rounded.Translate,
                selected = sortOrder == SortOrder.TELUGU_FIRST,
                tag = "sort_option_telugu_first",
                onClick = {
                    expanded = false
                    onSelectSortOrder(SortOrder.TELUGU_FIRST)
                },
            )
            SortMenuItem(
                label = stringResource(R.string.sort_english_first),
                subtitle = stringResource(R.string.sort_english_first_desc),
                icon = Icons.Rounded.Abc,
                selected = sortOrder == SortOrder.ENGLISH_FIRST,
                tag = "sort_option_english_first",
                onClick = {
                    expanded = false
                    onSelectSortOrder(SortOrder.ENGLISH_FIRST)
                },
            )
            SortMenuItem(
                label = stringResource(R.string.sort_phonetic_az),
                subtitle = stringResource(R.string.sort_phonetic_az_desc),
                icon = Icons.Rounded.Language,
                selected = sortOrder == SortOrder.PHONETIC_AZ,
                tag = "sort_option_phonetic_az",
                onClick = {
                    expanded = false
                    onSelectSortOrder(SortOrder.PHONETIC_AZ)
                },
            )
        }
    }
}

@Composable
private fun SortMenuItem(
    label: String,
    subtitle: String?,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val contentTint = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryTint = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    DropdownMenuItem(
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = contentTint,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = secondaryTint,
                modifier = Modifier.size(20.dp),
            )
        },
        trailingIcon = {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
        onClick = onClick,
        modifier = Modifier.testTag(tag),
    )
}

@Composable
private fun OfflineReadyChip() {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
            Text(
                text = stringResource(R.string.offline_ready_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SearchPillBar(
    query: String,
    voiceSearchTelugu: Boolean,
    onToggleVoiceLanguage: () -> Unit,
    onQueryChange: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onClear: () -> Unit,
    onSearchDone: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .focusRequester(focusRequester)
            .testTag("search_input"),
        placeholder = {
            Text(
                text = stringResource(R.string.search_placeholder),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.cd_search),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("search_clear_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val langCd = stringResource(R.string.cd_voice_lang_toggle)
                    Surface(
                        shape = CircleShape,
                        color = if (voiceSearchTelugu) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onToggleVoiceLanguage)
                            .semantics { contentDescription = langCd }
                            .testTag("search_voice_lang_button"),
                    ) {
                        Text(
                            text = stringResource(
                                if (voiceSearchTelugu) R.string.voice_lang_te else R.string.voice_lang_en
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (voiceSearchTelugu) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    IconButton(
                        onClick = onVoiceClick,
                        modifier = Modifier.testTag("search_voice_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.cd_voice_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearchDone() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            cursorColor = MaterialTheme.colorScheme.primary,
        ),
    )
}

@Composable
private fun rememberHighlightedText(
    text: String,
    terms: List<String>,
): AnnotatedString {
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    val highlightFg = MaterialTheme.colorScheme.onPrimaryContainer

    return remember(text, terms, highlightBg, highlightFg) {
        if (terms.isEmpty() || text.isEmpty()) {
            AnnotatedString(text)
        } else {
            val lowerText = text.lowercase()
            buildAnnotatedString {
                append(text)
                val highlightStyle = SpanStyle(
                    background = highlightBg,
                    color = highlightFg,
                    fontWeight = FontWeight.SemiBold,
                )
                for (term in terms) {
                    var startIndex = 0
                    while (startIndex < lowerText.length) {
                        val hit = lowerText.indexOf(term, startIndex)
                        if (hit < 0) break
                        addStyle(highlightStyle, hit, (hit + term.length).coerceAtMost(text.length))
                        startIndex = hit + term.length
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongLibraryCard(
    song: Song,
    searchQuery: String,
    highlightTerms: List<String>,
    inSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onSelectToggle: () -> Unit,
    onEnterSelectionMode: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }

    val snippet = remember(song.lyrics, song.previewLine, searchQuery) {
        if (searchQuery.isNotBlank()) {
            SongSearchMatcher.findMatchedSnippet(song, searchQuery)
        } else {
            song.previewLine
        }
    }

    val titleAnnotated = rememberHighlightedText(song.title, highlightTerms)
    val snippetAnnotated = rememberHighlightedText(snippet, highlightTerms)

    val containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        song.isPinned -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .semantics {
                    if (inSelectionMode) {
                        selected = isSelected
                    }
                }
                .combinedClickable(
                    onClick = if (inSelectionMode) onSelectToggle else onClick,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (inSelectionMode) {
                            onSelectToggle()
                        } else {
                            showMenu = true
                        }
                    },
                )
                .testTag("song_card_${song.id}"),
            shape = RoundedCornerShape(22.dp),
            color = containerColor,
            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
            tonalElevation = if (song.isPinned || isSelected) 1.dp else 0.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleAnnotated,
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (snippet.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = snippetAnnotated,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (isSelected) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        SongCardQuickMenu(
            expanded = showMenu,
            isPinned = song.isPinned,
            onDismiss = { showMenu = false },
            onSelect = onEnterSelectionMode,
            onTogglePin = onTogglePin,
            onEdit = onEdit,
            onShare = onShare,
            onCopy = onCopy,
            onDelete = onRequestDelete,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongGridCard(
    song: Song,
    searchQuery: String,
    highlightTerms: List<String>,
    inSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onSelectToggle: () -> Unit,
    onEnterSelectionMode: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }

    val lyricsPreview = remember(song.lyrics, searchQuery) {
        val full = song.lyrics.trim()
        if (searchQuery.isNotBlank()) {
            val matched = SongSearchMatcher.findMatchedSnippet(song, searchQuery)
            if (matched.isNotEmpty() && !full.startsWith(matched)) {
                "$matched\n$full"
            } else {
                full
            }
        } else {
            full
        }
    }

    val titleAnnotated = rememberHighlightedText(song.title, highlightTerms)
    val previewAnnotated = rememberHighlightedText(lyricsPreview, highlightTerms)

    val containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        song.isPinned -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 196.dp, max = 280.dp)
                .clip(RoundedCornerShape(22.dp))
                .semantics {
                    if (inSelectionMode) {
                        selected = isSelected
                    }
                }
                .combinedClickable(
                    onClick = if (inSelectionMode) onSelectToggle else onClick,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (inSelectionMode) {
                            onSelectToggle()
                        } else {
                            showMenu = true
                        }
                    },
                )
                .testTag("song_grid_card_${song.id}"),
            shape = RoundedCornerShape(22.dp),
            color = containerColor,
            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
            tonalElevation = if (song.isPinned || isSelected) 1.dp else 0.dp,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                ) {
                    Text(
                        text = titleAnnotated,
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (isSelected) Modifier.padding(end = 26.dp) else Modifier,
                    )
                    if (lyricsPreview.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = previewAnnotated,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 10,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .size(20.dp),
                    )
                }
            }
        }

        SongCardQuickMenu(
            expanded = showMenu,
            isPinned = song.isPinned,
            onDismiss = { showMenu = false },
            onSelect = onEnterSelectionMode,
            onTogglePin = onTogglePin,
            onEdit = onEdit,
            onShare = onShare,
            onCopy = onCopy,
            onDelete = onRequestDelete,
        )
    }
}

@Composable
private fun SongCardQuickMenu(
    expanded: Boolean,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onSelect: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("song_card_quick_menu"),
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.menu_select_songs)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            onClick = {
                onDismiss()
                onSelect()
            },
            modifier = Modifier.testTag("card_menu_select"),
        )
        DropdownMenuItem(
            text = {
                Text(
                    stringResource(
                        if (isPinned) R.string.menu_unpin_song else R.string.menu_pin_song
                    )
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                    contentDescription = null,
                    tint = if (isPinned) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            },
            onClick = {
                onDismiss()
                onTogglePin()
            },
            modifier = Modifier.testTag("card_menu_pin"),
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.menu_edit)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            onClick = {
                onDismiss()
                onEdit()
            },
            modifier = Modifier.testTag("card_menu_edit"),
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.menu_share)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            onClick = {
                onDismiss()
                onShare()
            },
            modifier = Modifier.testTag("card_menu_share"),
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.menu_copy)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            onClick = {
                onDismiss()
                onCopy()
            },
            modifier = Modifier.testTag("card_menu_copy"),
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        )
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.menu_delete),
                    color = MaterialTheme.colorScheme.error,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            onClick = {
                onDismiss()
                onDelete()
            },
            modifier = Modifier.testTag("card_menu_delete"),
        )
    }
}
