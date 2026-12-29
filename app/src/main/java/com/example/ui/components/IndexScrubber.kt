package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Song
import com.example.data.SortOrder
import com.example.data.TeluguTransliterator

data class IndexEntry(
    val label: String,
    val firstSongIndex: Int,
)

fun buildSongIndexEntries(songs: List<Song>, sortOrder: SortOrder): List<IndexEntry> {
    if (songs.size < 8) return emptyList()
    val supported = sortOrder == SortOrder.ALPHABETICAL ||
        sortOrder == SortOrder.ALPHABETICAL_DESC ||
        sortOrder == SortOrder.TELUGU_FIRST ||
        sortOrder == SortOrder.ENGLISH_FIRST ||
        sortOrder == SortOrder.PHONETIC_AZ
    if (!supported) return emptyList()

    val entries = ArrayList<IndexEntry>()
    val seen = HashSet<String>()

    songs.forEachIndexed { index, song ->
        if (song.isPinned) return@forEachIndexed
        val sourceTitle = if (sortOrder == SortOrder.PHONETIC_AZ) {
            TeluguTransliterator.resolvedPhoneticTitle(song)
        } else {
            song.title
        }.trim()
        val label = firstIndexLabel(sourceTitle)
        if (seen.add(label)) {
            entries.add(IndexEntry(label = label, firstSongIndex = index))
        }
    }
    return if (entries.size >= 3) entries else emptyList()
}

internal fun sampleVisibleIndexLabels(entries: List<IndexEntry>, maxLabels: Int = 18): List<IndexEntry> {
    if (entries.size <= maxLabels || maxLabels < 2) return entries
    val last = entries.lastIndex
    return List(maxLabels) { slot ->
        val idx = (slot * last) / (maxLabels - 1)
        entries[idx]
    }
}

private fun firstIndexLabel(title: String): String {
    val first = title.firstOrNull { !it.isWhitespace() } ?: return "#"
    return when {
        first in 'a'..'z' || first in 'A'..'Z' -> first.uppercaseChar().toString()
        first in '\u0C00'..'\u0C7F' -> first.toString()
        else -> "#"
    }
}

/**
 * Slim A–Z / అ–హ side index scrubber with light haptics and a floating preview bubble.
 */
@Composable
fun IndexScrubberBar(
    entries: List<IndexEntry>,
    onSelectSongIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var trackHeightPx by remember { mutableIntStateOf(1) }
    var activeLabel by remember { mutableStateOf<String?>(null) }
    var lastHitIndex by remember { mutableIntStateOf(-1) }

    fun selectAtY(y: Float) {
        if (entries.isEmpty() || trackHeightPx <= 0) return
        val fraction = (y / trackHeightPx.toFloat()).coerceIn(0f, 0.9999f)
        val idx = (fraction * entries.size).toInt().coerceIn(0, entries.lastIndex)
        val entry = entries[idx]
        activeLabel = entry.label
        if (idx != lastHitIndex) {
            lastHitIndex = idx
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectSongIndex(entry.firstSongIndex)
        }
    }

    Box(
        modifier = modifier.fillMaxHeight(),
        contentAlignment = Alignment.CenterEnd,
    ) {
        AnimatedVisibility(
            visible = activeLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.padding(end = 36.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = activeLabel.orEmpty(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        val visibleEntries = remember(entries) { sampleVisibleIndexLabels(entries, maxLabels = 18) }

        Column(
            modifier = Modifier
                .width(48.dp)
                .padding(vertical = 8.dp, horizontal = 2.dp)
                .onSizeChanged { trackHeightPx = it.height.coerceAtLeast(1) }
                .pointerInput(entries) {
                    detectTapGestures(
                        onPress = { offset ->
                            selectAtY(offset.y)
                            tryAwaitRelease()
                            activeLabel = null
                            lastHitIndex = -1
                        },
                    )
                }
                .pointerInput(entries) {
                    detectVerticalDragGestures(
                        onDragStart = { offset -> selectAtY(offset.y) },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            selectAtY(change.position.y)
                        },
                        onDragEnd = {
                            activeLabel = null
                            lastHitIndex = -1
                        },
                        onDragCancel = {
                            activeLabel = null
                            lastHitIndex = -1
                        },
                    )
                }
                .testTag("library_index_scrubber"),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            visibleEntries.forEach { entry ->
                Text(
                    text = entry.label,
                    fontSize = if (visibleEntries.size > 14) 10.sp else 11.sp,
                    fontWeight = if (entry.label == activeLabel) FontWeight.Bold else FontWeight.Medium,
                    color = if (entry.label == activeLabel) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    },
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
        }
    }
}
