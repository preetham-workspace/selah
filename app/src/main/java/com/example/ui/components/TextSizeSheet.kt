package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LyricsAlignment
import com.example.data.UserPrefs
import com.example.ui.theme.LoraFontFamily
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextSizeSheet(
    currentSizeSp: Float,
    currentLineSpacing: Float,
    currentAlignment: LyricsAlignment,
    onSizeChange: (Float) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onAlignmentChange: (LyricsAlignment) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val previewAlign = if (currentAlignment == LyricsAlignment.CENTER) {
        TextAlign.Center
    } else {
        TextAlign.Start
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.text_size_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                TextButton(
                    onClick = {
                        onSizeChange(UserPrefs.DEFAULT_READER_FONT_SIZE_SP)
                        onLineSpacingChange(UserPrefs.DEFAULT_LINE_SPACING)
                        onAlignmentChange(LyricsAlignment.LEFT)
                    },
                    modifier = Modifier.testTag("text_size_reset_button"),
                ) {
                    Text(stringResource(R.string.text_size_reset))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Text(
                    text = stringResource(R.string.text_size_sample),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    fontFamily = LoraFontFamily,
                    fontSize = currentSizeSp.sp,
                    lineHeight = (currentSizeSp * currentLineSpacing).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = previewAlign,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FilledTonalIconButton(
                    onClick = {
                        onSizeChange(
                            (currentSizeSp - 1f).coerceAtLeast(UserPrefs.MIN_READER_FONT_SIZE_SP)
                        )
                    },
                    enabled = currentSizeSp > UserPrefs.MIN_READER_FONT_SIZE_SP,
                    modifier = Modifier.testTag("text_size_decrease_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.text_size_decrease),
                    )
                }

                Slider(
                    value = currentSizeSp,
                    onValueChange = { onSizeChange(it.roundToInt().toFloat()) },
                    valueRange = UserPrefs.MIN_READER_FONT_SIZE_SP..UserPrefs.MAX_READER_FONT_SIZE_SP,
                    steps = (UserPrefs.MAX_READER_FONT_SIZE_SP - UserPrefs.MIN_READER_FONT_SIZE_SP).toInt() - 1,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("text_size_slider"),
                )

                FilledTonalIconButton(
                    onClick = {
                        onSizeChange(
                            (currentSizeSp + 1f).coerceAtMost(UserPrefs.MAX_READER_FONT_SIZE_SP)
                        )
                    },
                    enabled = currentSizeSp < UserPrefs.MAX_READER_FONT_SIZE_SP,
                    modifier = Modifier.testTag("text_size_increase_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.text_size_increase),
                    )
                }
            }

            Text(
                text = stringResource(R.string.text_size_value_sp, currentSizeSp.roundToInt()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.text_alignment_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilterChip(
                    selected = currentAlignment == LyricsAlignment.LEFT,
                    onClick = { onAlignmentChange(LyricsAlignment.LEFT) },
                    label = { Text(stringResource(R.string.text_align_left)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FormatAlignLeft,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    modifier = Modifier.testTag("align_left_chip"),
                )
                FilterChip(
                    selected = currentAlignment == LyricsAlignment.CENTER,
                    onClick = { onAlignmentChange(LyricsAlignment.CENTER) },
                    label = { Text(stringResource(R.string.text_align_center)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.FormatAlignCenter,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    modifier = Modifier.testTag("align_center_chip"),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.text_spacing_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val options = listOf(
                    1.38f to R.string.spacing_compact,
                    UserPrefs.DEFAULT_LINE_SPACING to R.string.spacing_normal,
                    1.98f to R.string.spacing_airy,
                )
                for ((value, labelRes) in options) {
                    FilterChip(
                        selected = abs(currentLineSpacing - value) < 0.08f,
                        onClick = { onLineSpacingChange(value) },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.testTag("spacing_chip_${labelRes}"),
                    )
                }
            }
        }
    }
}
