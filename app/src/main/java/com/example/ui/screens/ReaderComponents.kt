package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Abc
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ReaderScriptMode
import com.example.data.UserPrefs
import com.example.ui.theme.LoraFontFamily

@Composable
internal fun ScriptSymbolToggle(
    hasTeluguOriginal: Boolean,
    activeMode: ReaderScriptMode,
    onSelectMode: (ReaderScriptMode) -> Unit,
) {
    val firstLabel = stringResource(
        if (hasTeluguOriginal) R.string.reader_tab_telugu else R.string.reader_tab_original
    )
    val secondLabel = stringResource(R.string.reader_tab_phonetic)
    val thirdLabel = stringResource(R.string.reader_tab_bilingual)

    val trackColor = MaterialTheme.colorScheme.surfaceContainerLow
    val activeBg = MaterialTheme.colorScheme.primaryContainer
    val activeFg = MaterialTheme.colorScheme.onPrimaryContainer
    val inactiveFg = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier.testTag("reader_script_switcher"),
        contentAlignment = Alignment.Center,
    ) {
        // Unified pill track behind the three 44x48dp accessible symbol targets
        Box(
            modifier = Modifier
                .width(130.dp)
                .height(34.dp)
                .clip(CircleShape)
                .background(trackColor),
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            SymbolSegmentItem(
                label = firstLabel,
                selected = activeMode == ReaderScriptMode.ORIGINAL,
                testTag = "reader_tab_original",
                activeBg = activeBg,
                inactiveBg = trackColor,
                onClick = { onSelectMode(ReaderScriptMode.ORIGINAL) },
            ) { isSelected ->
                if (hasTeluguOriginal) {
                    Text(
                        text = "తె",
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) activeFg else inactiveFg,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Abc,
                        contentDescription = null,
                        tint = if (isSelected) activeFg else inactiveFg,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            SymbolSegmentItem(
                label = secondLabel,
                selected = activeMode == ReaderScriptMode.PHONETIC,
                testTag = "reader_tab_phonetic",
                activeBg = activeBg,
                inactiveBg = trackColor,
                onClick = { onSelectMode(ReaderScriptMode.PHONETIC) },
            ) { isSelected ->
                if (hasTeluguOriginal) {
                    Text(
                        text = "A",
                        fontFamily = LoraFontFamily,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) activeFg else inactiveFg,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Translate,
                        contentDescription = null,
                        tint = if (isSelected) activeFg else inactiveFg,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            SymbolSegmentItem(
                label = thirdLabel,
                selected = activeMode == ReaderScriptMode.BILINGUAL,
                testTag = "reader_tab_bilingual",
                activeBg = activeBg,
                inactiveBg = trackColor,
                onClick = { onSelectMode(ReaderScriptMode.BILINGUAL) },
            ) { isSelected ->
                Icon(
                    imageVector = Icons.Rounded.ViewStream,
                    contentDescription = null,
                    tint = if (isSelected) activeFg else inactiveFg,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun SymbolSegmentItem(
    label: String,
    selected: Boolean,
    testTag: String,
    activeBg: androidx.compose.ui.graphics.Color,
    inactiveBg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    content: @Composable (Boolean) -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = label
                this.selected = selected
                role = Role.RadioButton
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 38.dp, height = 28.dp)
                .clip(CircleShape)
                .background(if (selected) activeBg else inactiveBg),
            contentAlignment = Alignment.Center,
        ) {
            content(selected)
        }
    }
}

@Composable
internal fun AutoScrollControlPill(
    isPlaying: Boolean,
    speed: Float,
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier = Modifier
            .widthIn(max = 380.dp)
            .fillMaxWidth()
            .testTag("auto_scroll_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.testTag("auto_scroll_play_pause_button"),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.cd_auto_scroll_pause else R.string.cd_auto_scroll_play
                    ),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }

            IconButton(
                onClick = {
                    onSpeedChange(
                        (speed - 8f).coerceAtLeast(UserPrefs.MIN_AUTO_SCROLL_SPEED)
                    )
                },
                modifier = Modifier.testTag("auto_scroll_slower_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.cd_auto_scroll_slower),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Slider(
                value = speed,
                onValueChange = onSpeedChange,
                valueRange = UserPrefs.MIN_AUTO_SCROLL_SPEED..UserPrefs.MAX_AUTO_SCROLL_SPEED,
                modifier = Modifier
                    .weight(1f)
                    .testTag("auto_scroll_speed_slider"),
            )

            IconButton(
                onClick = {
                    onSpeedChange(
                        (speed + 8f).coerceAtMost(UserPrefs.MAX_AUTO_SCROLL_SPEED)
                    )
                },
                modifier = Modifier.testTag("auto_scroll_faster_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_auto_scroll_faster),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("auto_scroll_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_auto_scroll_close),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhoneticLyricsEditorSheet(
    initialText: String,
    canResetToAuto: Boolean,
    onSave: (String) -> Unit,
    onResetToAuto: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initialText) { mutableStateOf(initialText) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.phonetic_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (canResetToAuto) {
                    TextButton(
                        onClick = onResetToAuto,
                        modifier = Modifier.testTag("phonetic_reset_auto_button"),
                    ) {
                        Text(stringResource(R.string.phonetic_dialog_reset_auto))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(stringResource(R.string.phonetic_dialog_placeholder)) },
                minLines = 7,
                maxLines = 14,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phonetic_editor_input"),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("phonetic_editor_cancel"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onSave(draft) },
                    modifier = Modifier.testTag("phonetic_editor_save"),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

@Composable
internal fun PullToAwakeIndicator(
    pullFraction: Float,
    willTurnOn: Boolean,
    offsetY: Dp,
    modifier: Modifier = Modifier,
) {
    val clamped = pullFraction.coerceIn(0f, 1f)
    val reached = clamped >= 1f
    val containerColor = if (reached) {
        if (willTurnOn) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (reached && willTurnOn) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else if (reached) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val hintText = when {
        reached && willTurnOn -> stringResource(R.string.pull_awake_on_hint)
        reached && !willTurnOn -> stringResource(R.string.pull_awake_off_hint)
        willTurnOn -> stringResource(R.string.pull_awake_drag_on)
        else -> stringResource(R.string.pull_awake_drag_off)
    }

    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 4.dp,
        shadowElevation = if (reached) 6.dp else 2.dp,
        modifier = modifier
            .graphicsLayer {
                translationY = offsetY.toPx()
                alpha = (clamped * 1.6f).coerceIn(0f, 1f)
                val s = 0.85f + (clamped * 0.15f)
                scaleX = s
                scaleY = s
            }
            .testTag("reader_pull_awake_indicator"),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier.size(26.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    progress = { clamped },
                    strokeWidth = 2.5.dp,
                    color = if (willTurnOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    trackColor = contentColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(26.dp),
                )
                Icon(
                    imageVector = if (reached && willTurnOn) Icons.Rounded.WbSunny else Icons.Outlined.WbSunny,
                    contentDescription = null,
                    tint = if (reached && willTurnOn) MaterialTheme.colorScheme.primary else contentColor,
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer { rotationZ = clamped * 120f },
                )
            }
            Text(
                text = hintText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (reached) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
internal fun FindInSongBar(
    query: String,
    matchCount: Int,
    activeMatchIndex: Int,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    otherScriptHint: String? = null,
    onSwitchToOtherScript: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("reader_find_bar"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.find_in_song_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("reader_find_input"),
                    )
                }
                if (query.isNotEmpty()) {
                    Text(
                        text = if (matchCount > 0) {
                            stringResource(R.string.find_in_song_count, activeMatchIndex + 1, matchCount)
                        } else {
                            stringResource(R.string.find_in_song_none)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (matchCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    IconButton(
                        onClick = onPrev,
                        enabled = matchCount > 0,
                        modifier = Modifier.testTag("reader_find_prev"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.cd_find_prev),
                            tint = if (matchCount > 0) MaterialTheme.colorScheme.onSurface else Color.Gray.copy(alpha = 0.4f),
                        )
                    }
                    IconButton(
                        onClick = onNext,
                        enabled = matchCount > 0,
                        modifier = Modifier.testTag("reader_find_next"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_find_next),
                            tint = if (matchCount > 0) MaterialTheme.colorScheme.onSurface else Color.Gray.copy(alpha = 0.4f),
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("reader_find_close"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_find_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (query.isNotEmpty() && matchCount == 0 && otherScriptHint != null && onSwitchToOtherScript != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onSwitchToOtherScript)
                        .testTag("reader_find_other_script_button"),
                ) {
                    Text(
                        text = otherScriptHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}
