package com.example.ui.components

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ThemeMode

@Composable
fun ThemePickerDialog(
    currentMode: ThemeMode,
    amoledDark: Boolean,
    duplicateGroupCount: Int,
    learnedWordCount: Int,
    onSelectMode: (ThemeMode) -> Unit,
    onToggleAmoled: (Boolean) -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenDictionary: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.theme_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ThemeOptionRow(
                    title = stringResource(R.string.theme_system),
                    subtitle = stringResource(R.string.theme_system_desc),
                    icon = Icons.Outlined.BrightnessAuto,
                    selected = currentMode == ThemeMode.SYSTEM,
                    testTag = "theme_option_system",
                    onClick = { onSelectMode(ThemeMode.SYSTEM) },
                )
                Spacer(modifier = Modifier.height(2.dp))
                ThemeOptionRow(
                    title = stringResource(R.string.theme_light),
                    subtitle = stringResource(R.string.theme_light_desc),
                    icon = Icons.Outlined.LightMode,
                    selected = currentMode == ThemeMode.LIGHT,
                    testTag = "theme_option_light",
                    onClick = { onSelectMode(ThemeMode.LIGHT) },
                )
                Spacer(modifier = Modifier.height(2.dp))
                ThemeOptionRow(
                    title = stringResource(R.string.theme_dark),
                    subtitle = stringResource(R.string.theme_dark_desc),
                    icon = Icons.Outlined.DarkMode,
                    selected = currentMode == ThemeMode.DARK,
                    testTag = "theme_option_dark",
                    onClick = { onSelectMode(ThemeMode.DARK) },
                )

                if (currentMode != ThemeMode.LIGHT) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onToggleAmoled(!amoledDark) }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("theme_amoled_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Contrast,
                            contentDescription = null,
                            tint = if (amoledDark) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.theme_amoled),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.theme_amoled_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = amoledDark,
                            onCheckedChange = onToggleAmoled,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.backup_section_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp, bottom = 4.dp),
                )
                Text(
                    text = stringResource(R.string.backup_section_subtitle_v2),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 10.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onExportBackup()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("backup_export_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.backup_export))
                    }

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onImportBackup()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("backup_import_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.backup_import))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onDismiss()
                            onOpenDuplicates()
                        }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("open_duplicates_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FindReplace,
                        contentDescription = null,
                        tint = if (duplicateGroupCount > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.duplicates_menu_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when (duplicateGroupCount) {
                                0 -> stringResource(R.string.duplicates_menu_none)
                                1 -> stringResource(R.string.duplicates_menu_count_one, duplicateGroupCount)
                                else -> stringResource(R.string.duplicates_menu_count_many, duplicateGroupCount)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (duplicateGroupCount > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onDismiss()
                            onOpenDictionary()
                        }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("open_phonetic_dict_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Translate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.phonetic_dict_menu_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when (learnedWordCount) {
                                0 -> stringResource(R.string.phonetic_dict_menu_empty)
                                1 -> stringResource(R.string.phonetic_dict_menu_count_one, learnedWordCount)
                                else -> stringResource(R.string.phonetic_dict_menu_count_many, learnedWordCount)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("theme_dialog_done_button"),
            ) {
                Text(stringResource(R.string.action_done))
            }
        },
    )
}

@Composable
private fun ThemeOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RadioButton(
            selected = selected,
            onClick = null,
        )
    }
}
