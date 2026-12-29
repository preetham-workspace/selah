package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.data.LyricsAlignment
import com.example.data.ReaderScriptMode
import com.example.data.Song
import com.example.data.TeluguTransliterator
import com.example.data.UserPrefs
import com.example.ui.components.TextSizeSheet
import com.example.ui.theme.LoraFontFamily
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    initialSongId: Long,
    fallbackSong: Song?,
    songsList: List<Song>,
    setlistName: String? = null,
    readerFontSizeSp: Float,
    lineSpacingMultiplier: Float,
    lyricsAlignment: LyricsAlignment,
    autoScrollSpeed: Float,
    readerScriptMode: ReaderScriptMode,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onEdit: (Song) -> Unit,
    onSavePhoneticLyrics: (songId: Long, originalLyrics: String, phoneticLyrics: String, isReset: Boolean) -> Unit,
    onScriptModeChange: (ReaderScriptMode) -> Unit,
    onTogglePin: (Song) -> Unit,
    onAddToSetlist: (Song) -> Unit,
    onDelete: (Song) -> Unit,
    onShare: (title: String, lyrics: String) -> Unit,
    onCopy: (title: String, lyrics: String) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onAlignmentChange: (LyricsAlignment) -> Unit,
    onAutoScrollSpeedChange: (Float) -> Unit,
    onShowMessage: (String) -> Unit,
    keepScreenAwake: Boolean = false,
    onKeepScreenAwakeChange: (Boolean) -> Unit = {},
) {
    val pagerSongs = remember(songsList, fallbackSong) {
        when {
            songsList.isNotEmpty() -> songsList
            fallbackSong != null -> listOf(fallbackSong)
            else -> emptyList()
        }
    }
    val latestPagerSongs by rememberUpdatedState(pagerSongs)

    val initialPageIndex = remember(pagerSongs, initialSongId) {
        val idx = pagerSongs.indexOfFirst { it.id == initialSongId }
        if (idx >= 0) idx else 0
    }

    val pagerState = rememberPagerState(
        initialPage = initialPageIndex,
        pageCount = { latestPagerSongs.size },
    )

    var syncedInitialId by remember { mutableStateOf(-1L) }
    LaunchedEffect(initialSongId, pagerSongs) {
        if (pagerSongs.isEmpty()) return@LaunchedEffect
        if (initialSongId > 0L && syncedInitialId != initialSongId) {
            val target = pagerSongs.indexOfFirst { it.id == initialSongId }
            if (target >= 0) {
                pagerState.scrollToPage(target.coerceIn(0, pagerSongs.lastIndex))
                syncedInitialId = initialSongId
            }
        } else if (pagerState.currentPage > pagerSongs.lastIndex) {
            pagerState.scrollToPage(pagerSongs.lastIndex)
        }
    }

    val song = pagerSongs.getOrNull(pagerState.currentPage) ?: fallbackSong

    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showTextSizeSheet by remember { mutableStateOf(false) }
    var showPhoneticEditor by remember { mutableStateOf(false) }
    var keepScreenOn by remember(keepScreenAwake) { mutableStateOf(keepScreenAwake) }
    var autoScrollActive by remember { mutableStateOf(false) }
    var autoScrollPlaying by remember { mutableStateOf(false) }
    var pinchPreviewSp by remember { mutableStateOf<Float?>(null) }

    // Stage / Focus mode (#6)
    var isStageMode by remember { mutableStateOf(false) }
    var stageChromeVisible by remember { mutableStateOf(true) }

    // Find in song (#9)
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var activeMatchIndex by remember { mutableIntStateOf(0) }
    val findFocusRequester = remember { FocusRequester() }

    val pageScrollStates = remember { mutableStateMapOf<Long, ScrollState>() }
    val activeScrollState = song?.let { pageScrollStates.getOrPut(it.id) { ScrollState(0) } }

    val effectiveFontSizeSp = pinchPreviewSp ?: readerFontSizeSp

    val hasTeluguOriginal = remember(song?.title, song?.lyrics) {
        song != null && (TeluguTransliterator.containsTelugu(song.title) ||
            TeluguTransliterator.containsTelugu(song.lyrics))
    }
    val resolvedPhoneticTitle = remember(song?.title) {
        song?.let { TeluguTransliterator.resolvedPhoneticTitle(it) }.orEmpty()
    }
    val resolvedPhoneticLyrics = remember(song?.lyrics, song?.phoneticLyrics) {
        song?.let { TeluguTransliterator.resolvedPhoneticLyrics(it) }.orEmpty()
    }
    val hasCustomPhonetic = song?.phoneticLyrics?.isNotBlank() == true
    val hasPhoneticContent = resolvedPhoneticLyrics.isNotBlank()

    var activeScriptMode by remember(song?.id) {
        mutableStateOf(
            if (readerScriptMode != ReaderScriptMode.ORIGINAL && hasPhoneticContent) {
                readerScriptMode
            } else {
                ReaderScriptMode.ORIGINAL
            }
        )
    }
    LaunchedEffect(song?.id, readerScriptMode, hasPhoneticContent) {
        if (song != null && readerScriptMode != ReaderScriptMode.ORIGINAL && hasPhoneticContent) {
            activeScriptMode = readerScriptMode
        }
    }

    LaunchedEffect(showFindBar) {
        if (showFindBar) {
            runCatching { findFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(findQuery, song?.id, activeScriptMode) {
        activeMatchIndex = 0
    }

    BackHandler(enabled = isStageMode || showFindBar) {
        when {
            isStageMode -> isStageMode = false
            showFindBar -> {
                showFindBar = false
                findQuery = ""
            }
        }
    }

    val activeTitle = remember(song, activeScriptMode, resolvedPhoneticTitle, hasPhoneticContent) {
        if (song == null) return@remember ""
        if (activeScriptMode == ReaderScriptMode.PHONETIC && hasPhoneticContent) {
            resolvedPhoneticTitle.ifBlank { song.title }
        } else {
            song.title
        }
    }

    val activeLyricsForShare = remember(song, activeScriptMode, resolvedPhoneticLyrics, hasPhoneticContent) {
        if (song == null) return@remember ""
        when {
            activeScriptMode == ReaderScriptMode.PHONETIC && hasPhoneticContent -> resolvedPhoneticLyrics
            activeScriptMode == ReaderScriptMode.BILINGUAL && hasPhoneticContent -> {
                TeluguTransliterator.buildBilingualLines(song.lyrics, resolvedPhoneticLyrics)
                    .joinToString("\n") { pair ->
                        if (pair.original.isBlank() && pair.phonetic.isBlank()) {
                            ""
                        } else if (pair.phonetic.isBlank()) {
                            pair.original
                        } else {
                            "${pair.original}\n${pair.phonetic}"
                        }
                    }
            }
            else -> song.lyrics
        }
    }

    val findMatchLocations = remember(activeLyricsForShare, findQuery) {
        findMatchCharIndices(activeLyricsForShare, findQuery)
    }

    val otherScriptTarget = remember(song, activeScriptMode, findQuery, findMatchLocations.size, hasPhoneticContent) {
        if (song == null || !hasPhoneticContent || findQuery.isBlank() || findMatchLocations.isNotEmpty()) {
            null
        } else {
            val checkMode = when (activeScriptMode) {
                ReaderScriptMode.ORIGINAL -> ReaderScriptMode.PHONETIC
                ReaderScriptMode.PHONETIC -> ReaderScriptMode.ORIGINAL
                ReaderScriptMode.BILINGUAL -> return@remember null
            }
            val otherText = if (checkMode == ReaderScriptMode.PHONETIC) resolvedPhoneticLyrics else song.lyrics
            val hits = findMatchCharIndices(otherText, findQuery).size
            if (hits > 0) checkMode to hits else null
        }
    }
    val scriptTeluguLabel = stringResource(R.string.script_name_telugu)
    val scriptOriginalLabel = stringResource(R.string.script_name_original)
    val scriptPhoneticLabel = stringResource(R.string.script_name_phonetic)
    val otherScriptHint = otherScriptTarget?.let { (mode, count) ->
        val label = when (mode) {
            ReaderScriptMode.PHONETIC -> scriptPhoneticLabel
            ReaderScriptMode.ORIGINAL -> if (hasTeluguOriginal) scriptTeluguLabel else scriptOriginalLabel
            ReaderScriptMode.BILINGUAL -> scriptOriginalLabel
        }
        if (count == 1) {
            stringResource(R.string.find_other_script_hint_one, count, label)
        } else {
            stringResource(R.string.find_other_script_hint_many, count, label)
        }
    }

    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val latestSpeed by rememberUpdatedState(autoScrollSpeed)

    val awakeOnMessage = stringResource(R.string.screen_awake_on)
    val awakeOffMessage = stringResource(R.string.screen_awake_off)

    // Pull-down gesture to toggle Keep Screen Awake with smooth elastic drag animation
    val thresholdPx = with(density) { 68.dp.toPx() }
    val maxPullPx = with(density) { 112.dp.toPx() }
    val pullOffsetPx = remember { Animatable(0f) }
    var rawPullPx by remember { mutableFloatStateOf(0f) }
    var thresholdHapticFired by remember { mutableStateOf(false) }

    val latestKeepScreenOn by rememberUpdatedState(keepScreenOn)
    val latestIsStageMode by rememberUpdatedState(isStageMode)
    val latestActiveScrollState by rememberUpdatedState(activeScrollState)

    val pullToAwakeConnection = remember(thresholdPx, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && rawPullPx > 0f && available.y < 0f) {
                    val consumedY = available.y.coerceAtLeast(-rawPullPx)
                    rawPullPx = (rawPullPx + consumedY).coerceAtLeast(0f)
                    if (rawPullPx < thresholdPx) {
                        thresholdHapticFired = false
                    }
                    coroutineScope.launch { pullOffsetPx.snapTo(rawPullPx) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (latestIsStageMode || source != NestedScrollSource.UserInput) return Offset.Zero
                val atTop = (latestActiveScrollState?.value ?: 0) == 0
                if (atTop && available.y > 0f) {
                    val resistance = if (rawPullPx >= thresholdPx) 0.28f else 0.52f
                    val next = (rawPullPx + available.y * resistance).coerceIn(0f, maxPullPx)
                    if (next != rawPullPx) {
                        rawPullPx = next
                        if (next >= thresholdPx && !thresholdHapticFired) {
                            thresholdHapticFired = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        coroutineScope.launch { pullOffsetPx.snapTo(next) }
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (rawPullPx > 0f) {
                    val shouldToggle = rawPullPx >= thresholdPx
                    rawPullPx = 0f
                    thresholdHapticFired = false
                    if (shouldToggle) {
                        val nextAwake = !latestKeepScreenOn
                        keepScreenOn = nextAwake
                        onKeepScreenAwakeChange(nextAwake)
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onShowMessage(if (nextAwake) awakeOnMessage else awakeOffMessage)
                    }
                    coroutineScope.launch {
                        pullOffsetPx.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        )
                    }
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }
        }
    }

    val shouldKeepAwake = keepScreenOn || isStageMode || (autoScrollActive && autoScrollPlaying)
    val view = LocalView.current
    DisposableEffect(shouldKeepAwake, isStageMode, view) {
        val window = (view.context as? Activity)?.window
        if (shouldKeepAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (isStageMode) {
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(autoScrollActive, autoScrollPlaying, song?.id) {
        val scrollState = activeScrollState ?: return@LaunchedEffect
        if (!autoScrollActive || !autoScrollPlaying) return@LaunchedEffect
        var lastFrameNanos = withFrameNanos { it }
        while (autoScrollActive && autoScrollPlaying) {
            val frameNanos = withFrameNanos { it }
            val dtSeconds = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
            lastFrameNanos = frameNanos

            if (scrollState.value >= scrollState.maxValue && scrollState.maxValue > 0) {
                autoScrollPlaying = false
                break
            }

            val pxPerSec = with(density) { latestSpeed.dp.toPx() }
            val deltaPx = pxPerSec * dtSeconds
            if (deltaPx > 0f) {
                scrollState.scrollBy(deltaPx)
            }
        }
    }

    val screenBg = if (isStageMode) Color.Black else MaterialTheme.colorScheme.background

    Scaffold(
        containerColor = screenBg,
        contentWindowInsets = if (isStageMode) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
        snackbarHost = {
            if (!isStageMode) {
                SnackbarHost(hostState = snackbarHostState)
            }
        },
        topBar = {
            if (!isStageMode) {
                Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                        title = {
                            if (setlistName != null && pagerSongs.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.reader_setlist_badge,
                                            setlistName,
                                            (pagerState.currentPage + 1).coerceIn(1, pagerSongs.size),
                                            pagerSongs.size,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("reader_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                )
                            }
                        },
                        actions = {
                            if (song != null) {
                                // Always-visible Keep Screen Awake status indicator (tappable too)
                                IconButton(
                                    onClick = {
                                        val nextAwake = !keepScreenOn
                                        keepScreenOn = nextAwake
                                        onKeepScreenAwakeChange(nextAwake)
                                        onShowMessage(if (nextAwake) awakeOnMessage else awakeOffMessage)
                                    },
                                    modifier = Modifier.testTag("reader_awake_status_icon"),
                                ) {
                                    Icon(
                                        imageVector = if (keepScreenOn) Icons.Rounded.WbSunny else Icons.Outlined.WbSunny,
                                        contentDescription = stringResource(
                                            if (keepScreenOn) R.string.cd_keep_awake_status_on else R.string.cd_keep_awake_status_off
                                        ),
                                        tint = if (keepScreenOn) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                ScriptSymbolToggle(
                                    hasTeluguOriginal = hasTeluguOriginal,
                                    activeMode = activeScriptMode,
                                    onSelectMode = { mode ->
                                        activeScriptMode = mode
                                        if (mode == ReaderScriptMode.ORIGINAL || hasPhoneticContent) {
                                            onScriptModeChange(mode)
                                        }
                                    },
                                )

                                Box {
                                    IconButton(
                                        onClick = { showMenu = true },
                                        modifier = Modifier.testTag("reader_menu_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = stringResource(R.string.cd_reader_menu),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showMenu,
                                        onDismissRequest = { showMenu = false },
                                        modifier = Modifier.testTag("reader_options_menu"),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_find_in_song)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Search,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                showFindBar = true
                                            },
                                            modifier = Modifier.testTag("reader_find_menu_item"),
                                        )

                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_stage_mode)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Fullscreen,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                isStageMode = true
                                                stageChromeVisible = true
                                            },
                                            modifier = Modifier.testTag("reader_stage_mode_menu_item"),
                                        )

                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    stringResource(
                                                        if (song.isPinned) R.string.menu_unpin_song else R.string.menu_pin_song
                                                    )
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (song.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                                    contentDescription = null,
                                                    tint = if (song.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                onTogglePin(song)
                                            },
                                            modifier = Modifier.testTag("reader_pin_menu_item"),
                                        )

                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_add_to_setlist)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                onAddToSetlist(song)
                                            },
                                            modifier = Modifier.testTag("reader_add_setlist_menu_item"),
                                        )

                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    stringResource(
                                                        if (keepScreenOn) R.string.menu_keep_awake_on else R.string.menu_keep_awake
                                                    )
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (keepScreenOn) Icons.Rounded.Lightbulb else Icons.Outlined.Lightbulb,
                                                    contentDescription = null,
                                                    tint = if (keepScreenOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                val nextAwake = !keepScreenOn
                                                keepScreenOn = nextAwake
                                                onKeepScreenAwakeChange(nextAwake)
                                                onShowMessage(if (nextAwake) awakeOnMessage else awakeOffMessage)
                                            },
                                            modifier = Modifier.testTag("reader_keep_awake_menu_item"),
                                        )

                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    stringResource(
                                                        if (autoScrollActive) R.string.menu_auto_scroll_stop else R.string.menu_auto_scroll
                                                    )
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (autoScrollActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = if (autoScrollActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                autoScrollActive = !autoScrollActive
                                                autoScrollPlaying = autoScrollActive
                                            },
                                            modifier = Modifier.testTag("reader_auto_scroll_menu_item"),
                                        )

                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_text_size)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.FormatSize,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                showTextSizeSheet = true
                                            },
                                            modifier = Modifier.testTag("reader_text_size_menu_item"),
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
                                                showMenu = false
                                                onShare(activeTitle, activeLyricsForShare)
                                            },
                                            modifier = Modifier.testTag("reader_share_menu_item"),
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
                                                showMenu = false
                                                onCopy(activeTitle, activeLyricsForShare)
                                            },
                                            modifier = Modifier.testTag("reader_copy_menu_item"),
                                        )

                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_edit_phonetic)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Translate,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                showPhoneticEditor = true
                                            },
                                            modifier = Modifier.testTag("reader_edit_phonetic_menu_item"),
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
                                                showMenu = false
                                                onEdit(song)
                                            },
                                            modifier = Modifier.testTag("reader_edit_menu_item"),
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
                                                showMenu = false
                                                showDeleteDialog = true
                                            },
                                            modifier = Modifier.testTag("reader_delete_menu_item"),
                                        )
                                    }
                                }
                            }
                        },
                    )

                    AnimatedVisibility(
                        visible = showFindBar && song != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        FindInSongBar(
                            query = findQuery,
                            matchCount = findMatchLocations.size,
                            activeMatchIndex = activeMatchIndex,
                            focusRequester = findFocusRequester,
                            onQueryChange = { findQuery = it },
                            onPrev = {
                                if (findMatchLocations.isNotEmpty()) {
                                    activeMatchIndex = if (activeMatchIndex == 0) {
                                        findMatchLocations.lastIndex
                                    } else {
                                        activeMatchIndex - 1
                                    }
                                }
                            },
                            onNext = {
                                if (findMatchLocations.isNotEmpty()) {
                                    activeMatchIndex = (activeMatchIndex + 1) % findMatchLocations.size
                                }
                            },
                            onClose = {
                                showFindBar = false
                                findQuery = ""
                            },
                            otherScriptHint = otherScriptHint,
                            onSwitchToOtherScript = otherScriptTarget?.let { (targetMode, _) ->
                                {
                                    onScriptModeChange(targetMode)
                                    activeMatchIndex = 0
                                }
                            },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .nestedScroll(pullToAwakeConnection)
                .pinchToResize(
                    currentSizeSp = readerFontSizeSp,
                    onSizePreview = { pinchPreviewSp = it },
                    onSizeCommit = onFontSizeChange,
                )
                .then(
                    if (isStageMode) {
                        Modifier.clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                        ) { stageChromeVisible = !stageChromeVisible }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (pagerSongs.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.reader_not_found_title),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.reader_not_found_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_not_found_back_button"),
                    ) {
                        Text(stringResource(R.string.action_back_to_library))
                    }
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    key = { index -> latestPagerSongs.getOrNull(index)?.id ?: (-1L - index.toLong()) },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = pullOffsetPx.value * 0.48f
                        }
                        .testTag("reader_song_pager"),
                ) { pageIndex ->
                    val pageSong = latestPagerSongs.getOrNull(pageIndex) ?: return@HorizontalPager
                    val pageScrollState = pageScrollStates.getOrPut(pageSong.id) { ScrollState(0) }
                    val pageIsCurrent = pageIndex == pagerState.currentPage
                    val pageMode = if (pageIsCurrent) {
                        activeScriptMode
                    } else {
                        val hasPhon = TeluguTransliterator.resolvedPhoneticLyrics(pageSong).isNotBlank()
                        if (readerScriptMode != ReaderScriptMode.ORIGINAL && hasPhon) readerScriptMode else ReaderScriptMode.ORIGINAL
                    }

                    ReaderSongPage(
                        song = pageSong,
                        scrollState = pageScrollState,
                        scriptMode = pageMode,
                        fontSizeSp = effectiveFontSizeSp,
                        lineSpacingMultiplier = lineSpacingMultiplier,
                        lyricsAlignment = lyricsAlignment,
                        bottomPaddingDp = if (autoScrollActive) 128 else 72,
                        isStageMode = isStageMode,
                        findQuery = if (pageIsCurrent && showFindBar) findQuery else "",
                        activeMatchIndex = if (pageIsCurrent) activeMatchIndex else 0,
                        onOpenPhoneticEditor = { showPhoneticEditor = true },
                    )
                }

                // Smooth pull-down Keep Screen Awake indicator
                if (pullOffsetPx.value > 2f && !isStageMode) {
                    val progress = (pullOffsetPx.value / thresholdPx).coerceIn(0f, 1f)
                    val offsetDp = with(density) { (pullOffsetPx.value * 0.35f).toDp() }
                    PullToAwakeIndicator(
                        pullFraction = progress,
                        willTurnOn = !keepScreenOn,
                        offsetY = offsetDp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp),
                    )
                }

                // Stage mode exit pill
                AnimatedVisibility(
                    visible = isStageMode && stageChromeVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 24.dp, end = 20.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1E1E1E).copy(alpha = 0.88f),
                        contentColor = Color(0xFFF0F0EA),
                        modifier = Modifier
                            .clickable { isStageMode = false }
                            .testTag("reader_stage_exit_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = stringResource(R.string.cd_exit_stage_mode),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.action_done),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }

                // Floating text-size pill while pinching with two fingers
                AnimatedVisibility(
                    visible = pinchPreviewSp != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (isStageMode) 28.dp else 12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.9f),
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.testTag("reader_pinch_size_badge"),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.text_size_value_sp,
                                (pinchPreviewSp ?: readerFontSizeSp).roundToInt(),
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }

                // Floating auto-scroll controller pill
                AnimatedVisibility(
                    visible = autoScrollActive && (!isStageMode || stageChromeVisible),
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    AutoScrollControlPill(
                        isPlaying = autoScrollPlaying,
                        speed = autoScrollSpeed,
                        onTogglePlay = {
                            val scrollState = activeScrollState
                            if (scrollState != null &&
                                !autoScrollPlaying &&
                                scrollState.value >= scrollState.maxValue &&
                                scrollState.maxValue > 0
                            ) {
                                coroutineScope.launch {
                                    scrollState.scrollTo(0)
                                    autoScrollPlaying = true
                                }
                            } else {
                                autoScrollPlaying = !autoScrollPlaying
                            }
                        },
                        onSpeedChange = onAutoScrollSpeedChange,
                        onClose = {
                            autoScrollActive = false
                            autoScrollPlaying = false
                        },
                    )
                }
            }
        }
    }

    if (showTextSizeSheet) {
        TextSizeSheet(
            currentSizeSp = readerFontSizeSp,
            currentLineSpacing = lineSpacingMultiplier,
            currentAlignment = lyricsAlignment,
            onSizeChange = onFontSizeChange,
            onLineSpacingChange = onLineSpacingChange,
            onAlignmentChange = onAlignmentChange,
            onDismiss = { showTextSizeSheet = false },
        )
    }

    if (showPhoneticEditor && song != null) {
        PhoneticLyricsEditorSheet(
            initialText = resolvedPhoneticLyrics,
            canResetToAuto = hasTeluguOriginal && hasCustomPhonetic,
            onSave = { updated ->
                showPhoneticEditor = false
                onSavePhoneticLyrics(song.id, song.lyrics, updated, false)
                if (updated.isNotBlank() && activeScriptMode == ReaderScriptMode.ORIGINAL) {
                    activeScriptMode = ReaderScriptMode.PHONETIC
                }
            },
            onResetToAuto = {
                showPhoneticEditor = false
                onSavePhoneticLyrics(song.id, song.lyrics, "", true)
                if (activeScriptMode == ReaderScriptMode.ORIGINAL) {
                    activeScriptMode = ReaderScriptMode.PHONETIC
                }
            },
            onDismiss = { showPhoneticEditor = false },
        )
    }

    if (showDeleteDialog && song != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.delete_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_dialog_message, song.title),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(song)
                    },
                    modifier = Modifier.testTag("confirm_delete_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier.testTag("cancel_delete_button"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ReaderSongPage(
    song: Song,
    scrollState: ScrollState,
    scriptMode: ReaderScriptMode,
    fontSizeSp: Float,
    lineSpacingMultiplier: Float,
    lyricsAlignment: LyricsAlignment,
    bottomPaddingDp: Int,
    isStageMode: Boolean,
    findQuery: String,
    activeMatchIndex: Int,
    onOpenPhoneticEditor: () -> Unit,
) {
    val resolvedPhoneticTitle = remember(song.title) {
        TeluguTransliterator.resolvedPhoneticTitle(song)
    }
    val resolvedPhoneticLyrics = remember(song.lyrics, song.phoneticLyrics) {
        TeluguTransliterator.resolvedPhoneticLyrics(song)
    }
    val hasCustomPhonetic = song.phoneticLyrics.isNotBlank()
    val hasPhoneticContent = resolvedPhoneticLyrics.isNotBlank()

    val pageTitle = if (scriptMode == ReaderScriptMode.PHONETIC && hasPhoneticContent) {
        resolvedPhoneticTitle.ifBlank { song.title }
    } else {
        song.title
    }
    val contentAlign = if (lyricsAlignment == LyricsAlignment.CENTER) TextAlign.Center else TextAlign.Start
    val horizontalAlign = if (lyricsAlignment == LyricsAlignment.CENTER) Alignment.CenterHorizontally else Alignment.Start

    val titleColor = if (isStageMode) Color(0xFFF7F7F2) else MaterialTheme.colorScheme.onBackground
    val bodyColor = if (isStageMode) Color(0xFFF2F2EC) else MaterialTheme.colorScheme.onSurface
    val secondaryColor = if (isStageMode) Color(0xFFB5B5AA) else MaterialTheme.colorScheme.onSurfaceVariant
    val matchBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val matchFg = MaterialTheme.colorScheme.onPrimaryContainer
    val activeBg = MaterialTheme.colorScheme.primary
    val activeFg = MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        SelectionContainer {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 28.dp)
                    .padding(top = if (isStageMode) 36.dp else 12.dp, bottom = bottomPaddingDp.dp),
                horizontalAlignment = horizontalAlign,
            ) {
                Text(
                    text = pageTitle,
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 30.sp,
                    lineHeight = 38.sp,
                    textAlign = contentAlign,
                    color = titleColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reader_song_title"),
                )

                Spacer(modifier = Modifier.height(20.dp))

                HorizontalDivider(
                    color = if (isStageMode) Color(0xFF333330) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    thickness = 1.dp,
                    modifier = Modifier.fillMaxWidth(0.22f),
                )

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedContent(
                    targetState = scriptMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "reader_script_transition",
                    modifier = Modifier.fillMaxWidth(),
                ) { mode ->
                    if (mode != ReaderScriptMode.ORIGINAL && !hasPhoneticContent) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(R.string.reader_phonetic_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = bodyColor,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.reader_phonetic_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryColor,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = onOpenPhoneticEditor,
                                modifier = Modifier.testTag("reader_add_phonetic_button"),
                            ) {
                                Text(stringResource(R.string.reader_action_add_phonetic))
                            }
                        }
                    } else if (mode == ReaderScriptMode.BILINGUAL) {
                        val bilingualLines = remember(song.lyrics, resolvedPhoneticLyrics) {
                            TeluguTransliterator.buildBilingualLines(song.lyrics, resolvedPhoneticLyrics)
                        }
                        val phoneticSizeSp = (fontSizeSp * 0.78f).coerceAtLeast(12f)
                        val matchTracker = remember(bilingualLines, findQuery, activeMatchIndex) {
                            var count = 0
                            bilingualLines.map { pair ->
                                val origHits = findMatchCharIndices(pair.original, findQuery)
                                val origStartOrdinal = count
                                count += origHits.size
                                val phonHits = findMatchCharIndices(pair.phonetic, findQuery)
                                val phonStartOrdinal = count
                                count += phonHits.size
                                origStartOrdinal to phonStartOrdinal
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reader_song_lyrics_bilingual"),
                            horizontalAlignment = horizontalAlign,
                        ) {
                            if (!isStageMode) {
                                Text(
                                    text = stringResource(
                                        if (hasCustomPhonetic) R.string.reader_phonetic_custom_note else R.string.reader_phonetic_auto_note
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = secondaryColor,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(onClick = onOpenPhoneticEditor)
                                        .padding(vertical = 4.dp)
                                        .testTag("reader_phonetic_note"),
                                )
                            }
                            bilingualLines.forEachIndexed { idx, pair ->
                                val (origBase, phonBase) = matchTracker[idx]
                                if (pair.original.isBlank() && pair.phonetic.isBlank()) {
                                    Spacer(modifier = Modifier.height((fontSizeSp * 0.9f).dp))
                                } else {
                                    val origHitsCount = remember(pair.original, findQuery) {
                                        findMatchCharIndices(pair.original, findQuery).size
                                    }
                                    val phonHitsCount = remember(pair.phonetic, findQuery) {
                                        findMatchCharIndices(pair.phonetic, findQuery).size
                                    }
                                    val lineHasActiveMatch = findQuery.isNotBlank() && (
                                        (activeMatchIndex in origBase until (origBase + origHitsCount)) ||
                                            (activeMatchIndex in phonBase until (phonBase + phonHitsCount))
                                        )
                                    val lineBringIntoView = remember { BringIntoViewRequester() }
                                    LaunchedEffect(lineHasActiveMatch, activeMatchIndex, findQuery) {
                                        if (lineHasActiveMatch) {
                                            lineBringIntoView.bringIntoView()
                                        }
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bringIntoViewRequester(lineBringIntoView)
                                            .padding(bottom = (fontSizeSp * (lineSpacingMultiplier - 1.15f)).coerceAtLeast(6f).dp),
                                        horizontalAlignment = horizontalAlign,
                                    ) {
                                        if (pair.original.isNotBlank()) {
                                            Text(
                                                text = highlightLyricsMatches(
                                                    text = pair.original,
                                                    query = findQuery,
                                                    baseOrdinal = origBase,
                                                    activeMatchIndex = activeMatchIndex,
                                                    matchBg = matchBg,
                                                    matchFg = matchFg,
                                                    activeBg = activeBg,
                                                    activeFg = activeFg,
                                                ),
                                                fontFamily = LoraFontFamily,
                                                fontSize = fontSizeSp.sp,
                                                lineHeight = (fontSizeSp * 1.32f).sp,
                                                textAlign = contentAlign,
                                                color = bodyColor,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                        if (pair.phonetic.isNotBlank()) {
                                            Text(
                                                text = highlightLyricsMatches(
                                                    text = pair.phonetic,
                                                    query = findQuery,
                                                    baseOrdinal = phonBase,
                                                    activeMatchIndex = activeMatchIndex,
                                                    matchBg = matchBg,
                                                    matchFg = matchFg,
                                                    activeBg = activeBg,
                                                    activeFg = activeFg,
                                                ),
                                                fontFamily = LoraFontFamily,
                                                fontSize = phoneticSizeSp.sp,
                                                lineHeight = (phoneticSizeSp * 1.32f).sp,
                                                textAlign = contentAlign,
                                                color = secondaryColor,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 1.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val displayLyrics = if (mode == ReaderScriptMode.PHONETIC) resolvedPhoneticLyrics else song.lyrics
                        val lyricsHits = remember(displayLyrics, findQuery) {
                            findMatchCharIndices(displayLyrics, findQuery)
                        }
                        val bringIntoViewRequester = remember { BringIntoViewRequester() }
                        var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

                        LaunchedEffect(activeMatchIndex, lyricsHits, textLayoutResult, findQuery) {
                            if (findQuery.isBlank()) return@LaunchedEffect
                            val charIdx = lyricsHits.getOrNull(activeMatchIndex) ?: return@LaunchedEffect
                            val layout = textLayoutResult ?: return@LaunchedEffect
                            val safeIdx = charIdx.coerceIn(0, (layout.layoutInput.text.length - 1).coerceAtLeast(0))
                            val box = layout.getBoundingBox(safeIdx).inflate(48f)
                            bringIntoViewRequester.bringIntoView(box)
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = horizontalAlign,
                        ) {
                            if (mode == ReaderScriptMode.PHONETIC && !isStageMode) {
                                Text(
                                    text = stringResource(
                                        if (hasCustomPhonetic) R.string.reader_phonetic_custom_note else R.string.reader_phonetic_auto_note
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = secondaryColor,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(onClick = onOpenPhoneticEditor)
                                        .padding(vertical = 4.dp)
                                        .testTag("reader_phonetic_note"),
                                )
                            }
                            Text(
                                text = highlightLyricsMatches(
                                    text = displayLyrics,
                                    query = findQuery,
                                    baseOrdinal = 0,
                                    activeMatchIndex = activeMatchIndex,
                                    matchBg = matchBg,
                                    matchFg = matchFg,
                                    activeBg = activeBg,
                                    activeFg = activeFg,
                                ),
                                fontFamily = LoraFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * lineSpacingMultiplier).sp,
                                textAlign = contentAlign,
                                color = bodyColor,
                                onTextLayout = { textLayoutResult = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(bringIntoViewRequester)
                                    .testTag("reader_song_lyrics"),
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun findMatchCharIndices(text: String, query: String): List<Int> {
    val q = query.trim()
    if (q.isEmpty() || text.isEmpty()) return emptyList()
    val result = mutableListOf<Int>()
    var start = 0
    while (start < text.length) {
        val hit = text.indexOf(q, startIndex = start, ignoreCase = true)
        if (hit < 0) break
        result.add(hit)
        start = hit + q.length.coerceAtLeast(1)
    }
    return result
}

private fun highlightLyricsMatches(
    text: String,
    query: String,
    baseOrdinal: Int,
    activeMatchIndex: Int,
    matchBg: Color,
    matchFg: Color,
    activeBg: Color,
    activeFg: Color,
): AnnotatedString {
    val q = query.trim()
    if (q.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    val hits = findMatchCharIndices(text, q)
    if (hits.isEmpty()) return AnnotatedString(text)

    return buildAnnotatedString {
        append(text)
        hits.forEachIndexed { idx, hitStart ->
            val isActive = (baseOrdinal + idx) == activeMatchIndex
            addStyle(
                style = SpanStyle(
                    background = if (isActive) activeBg else matchBg,
                    color = if (isActive) activeFg else matchFg,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                ),
                start = hitStart,
                end = (hitStart + q.length).coerceAtMost(text.length),
            )
        }
    }
}

private fun Modifier.pinchToResize(
    currentSizeSp: Float,
    onSizePreview: (Float?) -> Unit,
    onSizeCommit: (Float) -> Unit,
): Modifier = pointerInput(currentSizeSp) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var pinchActive = false
        var liveSize = currentSizeSp

        do {
            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
            val pressedCount = event.changes.count { it.pressed }
            if (pressedCount >= 2) {
                val zoom = event.calculateZoom()
                if (zoom != 1f) {
                    pinchActive = true
                    liveSize = (liveSize * zoom).coerceIn(
                        UserPrefs.MIN_READER_FONT_SIZE_SP,
                        UserPrefs.MAX_READER_FONT_SIZE_SP,
                    )
                    onSizePreview(liveSize)
                    event.changes.forEach { it.consume() }
                }
            }
        } while (event.changes.any { it.pressed })

        if (pinchActive) {
            onSizeCommit(liveSize.roundToInt().toFloat())
            onSizePreview(null)
        }
    }
}
