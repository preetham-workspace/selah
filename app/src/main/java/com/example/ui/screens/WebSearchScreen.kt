package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R

private const val WEBVIEW_DESTROYED_TAG = "selah_webview_destroyed"

private data class SavedClipBanner(
    val songId: Long,
    val title: String,
    val lyrics: String,
)

private val BOILERPLATE_PREFIXES = listOf(
    "source:",
    "lyrics powered by",
    "lyrics provided by",
    "submit corrections",
    "copy link",
    "report a problem",
    "share lyrics",
    "print lyrics",
    "embed lyrics",
    "you might also like",
)

/**
 * Cleans up raw text copied from web pages by normalizing line endings,
 * trimming trailing spaces, removing common lyrics-site boilerplate lines,
 * and collapsing extra blank lines.
 */
internal fun cleanWebCopiedLyrics(raw: String): String {
    val normalizedLineEndings = raw.replace("\r\n", "\n").replace('\r', '\n')
    val filteredLines = normalizedLineEndings
        .lineSequence()
        .map { it.trimEnd() }
        .filter { line ->
            val trimmedLower = line.trim().lowercase()
            if (trimmedLower.isEmpty()) return@filter true
            if (trimmedLower == "read more" || trimmedLower == "show more" || trimmedLower == "show less") {
                return@filter false
            }
            BOILERPLATE_PREFIXES.none { prefix -> trimmedLower.startsWith(prefix) }
        }
        .joinToString("\n")

    return filteredLines
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}

/**
 * Derives a short, readable song title from the opening words of copied lyrics.
 * Uses the first non-empty line, capped at 5 words (max 48 characters), stripping
 * trailing punctuation. Falls back to [fallbackQuery] if needed.
 */
internal fun extractTitleFromLyrics(
    rawLyrics: String,
    fallbackQuery: String,
    untitledFallback: String,
): String {
    val firstLine = rawLyrics
        .lineSequence()
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() }
        .orEmpty()

    val words = firstLine
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(5)

    val cleaned = words
        .joinToString(" ")
        .trimEnd(',', '.', ';', ':', '!', '?', '—', '-', '"', '\'', ')', ']')
        .take(48)
        .trim()

    return when {
        cleaned.isNotEmpty() -> cleaned
        fallbackQuery.trim().isNotEmpty() -> fallbackQuery.trim().take(48)
        else -> untitledFallback
    }
}

private fun buildLyricsSearchUrl(query: String): String {
    val searchTerm = "${query.trim()} song lyrics"
    return "https://www.google.com/search?q=${Uri.encode(searchTerm)}"
}

private fun isAllowedWebScheme(uri: Uri?): Boolean {
    val scheme = uri?.scheme?.lowercase() ?: return false
    return scheme == "https" || scheme == "http"
}

private fun isEmulatorEnvironment(): Boolean {
    val fingerprint = Build.FINGERPRINT.lowercase()
    val model = Build.MODEL.lowercase()
    val hardware = Build.HARDWARE.lowercase()
    val product = Build.PRODUCT.lowercase()
    val device = Build.DEVICE.lowercase()
    val board = Build.BOARD.lowercase()
    val manufacturer = Build.MANUFACTURER.lowercase()

    return fingerprint.startsWith("generic") ||
        fingerprint.startsWith("unknown") ||
        fingerprint.contains("emulator") ||
        fingerprint.contains("cuttlefish") ||
        fingerprint.contains("vsoc") ||
        model.contains("google_sdk") ||
        model.contains("emulator") ||
        model.contains("android sdk built for x86") ||
        model.contains("cuttlefish") ||
        hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        hardware.contains("cutf") ||
        hardware.contains("vsoc") ||
        product.contains("sdk") ||
        product.contains("emulator") ||
        product.contains("cf_") ||
        product.contains("cuttlefish") ||
        device.contains("vsoc") ||
        device.contains("emu") ||
        board.contains("goldfish") ||
        board.contains("ranchu") ||
        board.contains("cutf") ||
        manufacturer.contains("genymotion")
}

private fun destroyWebViewSafely(webView: WebView?, rendererAlreadyGone: Boolean) {
    if (webView == null || webView.tag == WEBVIEW_DESTROYED_TAG) return
    webView.tag = WEBVIEW_DESTROYED_TAG
    runCatching {
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.webChromeClient = null
        webView.webViewClient = WebViewClient()
        if (!rendererAlreadyGone) {
            webView.onPause()
            webView.stopLoading()
        }
        webView.removeAllViews()
        if (rendererAlreadyGone) {
            // Destroy after Chromium unwinds the onRenderProcessGone callback frame.
            webView.post { runCatching { webView.destroy() } }
        } else {
            webView.destroy()
        }
    }
}

private fun WebView?.isAlive(): Boolean {
    return this != null && this.tag != WEBVIEW_DESTROYED_TAG
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebSearchScreen(
    query: String,
    onClose: () -> Unit,
    onSaveCopiedLyrics: (title: String, lyrics: String, onSaved: (Long) -> Unit) -> Unit,
    onRenameSavedSong: (songId: Long, newTitle: String, onRenamed: () -> Unit) -> Unit,
    onViewSavedSong: (Long) -> Unit,
    onUndoSavedSong: (Long) -> Unit,
) {
    val context = LocalContext.current
    val initialUrl = remember(query) { buildLyricsSearchUrl(query) }
    val untitledFallback = stringResource(R.string.web_search_untitled)

    var pageTitle by remember { mutableStateOf("$query song lyrics") }
    var pageUrl by remember { mutableStateOf(initialUrl) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var rendererCrashed by remember { mutableStateOf(false) }
    val isEmulator = remember { isEmulatorEnvironment() }
    var useSoftwareLayer by remember { mutableStateOf(isEmulator) }
    var autoRecoveredCount by remember { mutableIntStateOf(0) }
    var webViewInstanceKey by remember { mutableIntStateOf(0) }
    var savedBanner by remember { mutableStateOf<SavedClipBanner?>(null) }
    var renameDialogDraft by remember { mutableStateOf<String?>(null) }

    val webViewHolder = remember { mutableStateOf<WebView?>(null) }
    val latestOnSave by rememberUpdatedState(onSaveCopiedLyrics)
    val latestQuery by rememberUpdatedState(query)
    val lifecycleOwner = LocalLifecycleOwner.current

    // Pause/resume WebView cleanly with the Activity lifecycle so the renderer
    // isn't terminated abruptly while backgrounded.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewHolder.value ?: return@LifecycleEventObserver
            if (wv.tag == WEBVIEW_DESTROYED_TAG) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { wv.onResume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { wv.onPause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Listen to clipboard changes only while this browser screen is active.
    // Ignore whatever was already on the clipboard before the screen opened.
    DisposableEffect(context) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        var lastHandledClip: String? = runCatching {
            clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
        }.getOrNull()

        val listener = ClipboardManager.OnPrimaryClipChangedListener {
            val copiedRaw = runCatching {
                val clip = clipboard?.primaryClip
                if (clip != null && clip.itemCount > 0) {
                    clip.getItemAt(0).coerceToText(context)?.toString()
                } else {
                    null
                }
            }.getOrNull()

            val rawTrimmed = copiedRaw?.trim().orEmpty()
            if (rawTrimmed.length < 2 || rawTrimmed == lastHandledClip) {
                return@OnPrimaryClipChangedListener
            }
            lastHandledClip = rawTrimmed

            val cleanedLyrics = cleanWebCopiedLyrics(copiedRaw.orEmpty())
            if (cleanedLyrics.length < 2) {
                return@OnPrimaryClipChangedListener
            }

            val derivedTitle = extractTitleFromLyrics(
                rawLyrics = cleanedLyrics,
                fallbackQuery = latestQuery,
                untitledFallback = untitledFallback,
            )

            latestOnSave(derivedTitle, cleanedLyrics) { newSongId ->
                savedBanner = SavedClipBanner(
                    songId = newSongId,
                    title = derivedTitle,
                    lyrics = cleanedLyrics,
                )
            }
        }

        clipboard?.addPrimaryClipChangedListener(listener)
        onDispose {
            clipboard?.removePrimaryClipChangedListener(listener)
        }
    }

    // Back button steps back through WebView history first before exiting.
    BackHandler {
        val webView = webViewHolder.value
        if (!rendererCrashed && webView.isAlive() && webView!!.canGoBack()) {
            webView.goBack()
        } else {
            onClose()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("web_search_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.web_search_cd_close),
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = pageTitle,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = runCatching { Uri.parse(pageUrl).host }.getOrNull() ?: pageUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                val wv = webViewHolder.value
                                if (wv.isAlive()) wv!!.goBack()
                            },
                            enabled = !rendererCrashed && canGoBack,
                            modifier = Modifier.testTag("web_search_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.web_search_cd_back),
                            )
                        }
                        IconButton(
                            onClick = {
                                val wv = webViewHolder.value
                                if (wv.isAlive()) wv!!.goForward()
                            },
                            enabled = !rendererCrashed && canGoForward,
                            modifier = Modifier.testTag("web_search_forward_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = stringResource(R.string.web_search_cd_forward),
                            )
                        }
                        IconButton(
                            onClick = {
                                if (rendererCrashed) {
                                    useSoftwareLayer = true
                                    rendererCrashed = false
                                    isLoading = true
                                    webViewInstanceKey += 1
                                } else {
                                    val wv = webViewHolder.value
                                    if (wv.isAlive()) wv!!.reload()
                                }
                            },
                            modifier = Modifier.testTag("web_search_reload_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.web_search_cd_reload),
                            )
                        }
                        IconButton(
                            onClick = {
                                val safeUri = Uri.parse(
                                    if (isAllowedWebScheme(Uri.parse(pageUrl))) pageUrl else initialUrl
                                )
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, safeUri))
                                }
                            },
                            modifier = Modifier.testTag("web_search_external_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = stringResource(R.string.web_search_action_open_external),
                            )
                        }
                    },
                )

                // Subtle instructional strip so users know copying auto-saves lyrics
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.web_search_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (!rendererCrashed && isLoading && loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                    )
                } else {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (rendererCrashed) {
                RendererRecoveryView(
                    onRetry = {
                        useSoftwareLayer = true
                        rendererCrashed = false
                        isLoading = true
                        webViewInstanceKey += 1
                    },
                    onOpenExternal = {
                        val safeUri = Uri.parse(
                            if (isAllowedWebScheme(Uri.parse(pageUrl))) pageUrl else initialUrl
                        )
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, safeUri))
                        }
                    },
                )
            } else {
                key(webViewInstanceKey) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("web_search_webview"),
                        factory = { viewContext ->
                            WebView(viewContext).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )

                                // Use software rendering on emulators or after a renderer crash
                                // to avoid missing GPU rendernode crashes in Chromium.
                                if (useSoftwareLayer) {
                                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                                }

                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                settings.setSupportMultipleWindows(false)
                                settings.javaScriptCanOpenWindowsAutomatically = false
                                settings.mediaPlaybackRequiresUserGesture = true
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                settings.offscreenPreRaster = false
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    // Avoid unnecessary GMS SafeBrowsing renderer checks on emulators
                                    // while keeping full protection enabled on physical devices.
                                    settings.safeBrowsingEnabled = !isEmulator
                                    setRendererPriorityPolicy(
                                        WebView.RENDERER_PRIORITY_IMPORTANT,
                                        true,
                                    )
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loadProgress = newProgress
                                        isLoading = newProgress < 100
                                    }

                                    override fun onReceivedTitle(view: WebView?, title: String?) {
                                        if (!title.isNullOrBlank()) {
                                            pageTitle = title
                                        }
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val targetUri = request?.url ?: return true
                                        // Keep navigation strictly restricted to http/https schemes.
                                        return !isAllowedWebScheme(targetUri)
                                    }

                                    override fun onPageStarted(
                                        view: WebView?,
                                        url: String?,
                                        favicon: Bitmap?,
                                    ) {
                                        isLoading = true
                                        if (url != null) pageUrl = url
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        if (url != null) pageUrl = url
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?,
                                    ): Boolean {
                                        // Prevent the host app from terminating when Chromium's
                                        // renderer process crashes or is killed by the OS.
                                        destroyWebViewSafely(view, rendererAlreadyGone = true)
                                        if (webViewHolder.value === view) {
                                            webViewHolder.value = null
                                        }
                                        canGoBack = false
                                        canGoForward = false
                                        useSoftwareLayer = true

                                        val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            detail?.didCrash() == true
                                        } else {
                                            true
                                        }
                                        if (!didCrash && autoRecoveredCount < 1) {
                                            // Reclaim happened under memory pressure: silently recreate once.
                                            autoRecoveredCount += 1
                                            isLoading = true
                                            webViewInstanceKey += 1
                                        } else {
                                            isLoading = false
                                            rendererCrashed = true
                                        }
                                        return true
                                    }
                                }

                                val resumeUrl = if (isAllowedWebScheme(Uri.parse(pageUrl))) {
                                    pageUrl
                                } else {
                                    initialUrl
                                }
                                loadUrl(resumeUrl)
                                webViewHolder.value = this
                            }
                        },
                        onRelease = { view ->
                            if (webViewHolder.value === view) {
                                webViewHolder.value = null
                            }
                            destroyWebViewSafely(view, rendererAlreadyGone = false)
                        },
                    )
                }
            }

            // Floating confirmation card after lyrics are auto-saved from copy
            AnimatedVisibility(
                visible = savedBanner != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                savedBanner?.let { banner ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        tonalElevation = 6.dp,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("web_search_saved_banner"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.inversePrimary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { renameDialogDraft = banner.title }
                                    .padding(vertical = 4.dp)
                                    .testTag("web_search_rename_trigger"),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.web_search_saved_title, banner.title),
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.web_search_rename_title),
                                        tint = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.78f),
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.web_search_saved_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(
                                onClick = {
                                    onUndoSavedSong(banner.songId)
                                    savedBanner = null
                                },
                                modifier = Modifier.testTag("web_search_undo_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.snackbar_undo),
                                    color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.85f),
                                )
                            }
                            TextButton(
                                onClick = {
                                    val id = banner.songId
                                    savedBanner = null
                                    onViewSavedSong(id)
                                },
                                modifier = Modifier.testTag("web_search_view_saved_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.web_search_action_view),
                                    color = MaterialTheme.colorScheme.inversePrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val activeBanner = savedBanner
    val draftTitle = renameDialogDraft
    if (activeBanner != null && draftTitle != null) {
        AlertDialog(
            onDismissRequest = { renameDialogDraft = null },
            title = {
                Text(
                    text = stringResource(R.string.web_search_rename_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { renameDialogDraft = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.web_search_rename_placeholder)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("web_search_rename_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = draftTitle.trim()
                        if (cleaned.isNotEmpty()) {
                            onRenameSavedSong(activeBanner.songId, cleaned) {
                                savedBanner = activeBanner.copy(title = cleaned)
                            }
                        }
                        renameDialogDraft = null
                    },
                    enabled = draftTitle.isNotBlank(),
                    modifier = Modifier.testTag("web_search_rename_confirm"),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { renameDialogDraft = null },
                    modifier = Modifier.testTag("web_search_rename_cancel"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun RendererRecoveryView(
    onRetry: () -> Unit,
    onOpenExternal: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.size(64.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(18.dp),
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.web_search_error_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.web_search_error_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onOpenExternal,
                modifier = Modifier.testTag("web_search_open_external_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.web_search_action_open_external))
            }

            Button(
                onClick = onRetry,
                modifier = Modifier.testTag("web_search_retry_button"),
            ) {
                Text(stringResource(R.string.web_search_action_retry))
            }
        }
    }
}
