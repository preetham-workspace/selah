package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Setlist
import com.example.data.SetlistWithSongs
import com.example.data.Song
import com.example.data.SongSearchMatcher
import com.example.ui.theme.LoraFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetlistsSheet(
    setlists: List<SetlistWithSongs>,
    allSongs: List<Song>,
    onCreateSetlist: (String) -> Unit,
    onRenameSetlist: (Setlist, String) -> Unit,
    onDeleteSetlist: (SetlistWithSongs) -> Unit,
    onAddSongsToSetlist: (setlistId: Long, songIds: List<Long>) -> Unit,
    onOpenSetlistSong: (setlistId: Long, songId: Long) -> Unit,
    onMoveSong: (setlistId: Long, fromIndex: Int, toIndex: Int) -> Unit,
    onRemoveSong: (setlistId: Long, songId: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeSetlistId by remember { mutableStateOf<Long?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var renamingSetlist by remember { mutableStateOf<Setlist?>(null) }
    var pendingDeleteSetlist by remember { mutableStateOf<SetlistWithSongs?>(null) }
    var pickingSongsFor by remember { mutableStateOf<SetlistWithSongs?>(null) }

    val activeDetail = setlists.firstOrNull { it.setlist.id == activeSetlistId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("setlists_sheet"),
        ) {
            if (activeDetail != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { activeSetlistId = null },
                        modifier = Modifier.testTag("setlist_detail_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                    Text(
                        text = activeDetail.setlist.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { renamingSetlist = activeDetail.setlist },
                        modifier = Modifier.testTag("setlist_rename_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.setlists_rename),
                        )
                    }
                    IconButton(
                        onClick = { pendingDeleteSetlist = activeDetail },
                        modifier = Modifier.testTag("setlist_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.setlists_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (activeDetail.songs.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.setlists_no_songs_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { pickingSongsFor = activeDetail },
                            modifier = Modifier.testTag("setlist_add_songs_empty_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.setlists_action_add_songs))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenSetlistSong(activeDetail.setlist.id, activeDetail.songs.first().id)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setlist_open_reader_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.setlists_open_in_reader))
                        }
                        OutlinedButton(
                            onClick = { pickingSongsFor = activeDetail },
                            modifier = Modifier.testTag("setlist_add_songs_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.setlists_action_add_songs))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(
                            items = activeDetail.songs,
                            key = { _, song -> song.id },
                        ) { index, song ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onDismiss()
                                        onOpenSetlistSong(activeDetail.setlist.id, song.id)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${index + 1}.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(24.dp),
                                    )
                                    Text(
                                        text = song.title,
                                        fontFamily = LoraFontFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { onMoveSong(activeDetail.setlist.id, index, index - 1) },
                                        enabled = index > 0,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = stringResource(R.string.cd_move_song_up),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveSong(activeDetail.setlist.id, index, index + 1) },
                                        enabled = index < activeDetail.songs.lastIndex,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = stringResource(R.string.cd_move_song_down),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveSong(activeDetail.setlist.id, song.id) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_remove_from_setlist),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.setlists_title),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    TextButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("setlists_new_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.setlists_new))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (setlists.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.setlists_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.setlists_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(items = setlists, key = { it.setlist.id }) { item ->
                            val countText = when (item.songs.size) {
                                0 -> stringResource(R.string.setlists_songs_count_zero)
                                1 -> stringResource(R.string.setlists_songs_count_one, 1)
                                else -> stringResource(R.string.setlists_songs_count_many, item.songs.size)
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { activeSetlistId = item.setlist.id }
                                    .testTag("setlist_row_${item.setlist.id}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.setlist.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = countText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

    if (showCreateDialog) {
        SetlistNameDialog(
            title = stringResource(R.string.setlists_new),
            initialName = "",
            confirmLabel = stringResource(R.string.setlists_create),
            onConfirm = { name ->
                showCreateDialog = false
                onCreateSetlist(name)
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    renamingSetlist?.let { target ->
        SetlistNameDialog(
            title = stringResource(R.string.setlists_rename),
            initialName = target.name,
            confirmLabel = stringResource(R.string.action_save),
            onConfirm = { newName ->
                renamingSetlist = null
                onRenameSetlist(target, newName)
            },
            onDismiss = { renamingSetlist = null },
        )
    }

    pendingDeleteSetlist?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSetlist = null },
            title = { Text(stringResource(R.string.setlists_delete_confirm_title)) },
            text = {
                Text(stringResource(R.string.setlists_delete_confirm_message, target.setlist.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteSetlist = null
                        activeSetlistId = null
                        onDeleteSetlist(target)
                    },
                    modifier = Modifier.testTag("setlist_delete_confirm_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSetlist = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    pickingSongsFor?.let { target ->
        val existingIds = remember(target) { target.songs.mapTo(HashSet()) { it.id } }
        val candidates = remember(allSongs, existingIds) {
            allSongs.filter { it.id !in existingIds }
        }
        AddSongsToSetlistDialog(
            availableSongs = candidates,
            onConfirmAdd = { selectedIds ->
                pickingSongsFor = null
                onAddSongsToSetlist(target.setlist.id, selectedIds)
            },
            onDismiss = { pickingSongsFor = null },
        )
    }
}

@Composable
private fun AddSongsToSetlistDialog(
    availableSongs: List<Song>,
    onConfirmAdd: (List<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    var filterQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val filteredSongs = remember(availableSongs, filterQuery) {
        if (filterQuery.isBlank()) availableSongs else SongSearchMatcher.filterAndRank(availableSongs, filterQuery)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.setlists_picker_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (availableSongs.isEmpty()) {
                    Text(
                        text = stringResource(R.string.setlists_picker_all_added),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = { Text(stringResource(R.string.setlists_picker_search)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setlist_picker_search"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                    ) {
                        items(items = filteredSongs, key = { it.id }) { song ->
                            val isChecked = song.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedIds = if (isChecked) {
                                            selectedIds - song.id
                                        } else {
                                            selectedIds + song.id
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        selectedIds = if (checked) selectedIds + song.id else selectedIds - song.id
                                    },
                                )
                                Text(
                                    text = song.title,
                                    fontFamily = LoraFontFamily,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirmAdd(selectedIds.toList()) },
                enabled = selectedIds.isNotEmpty(),
                modifier = Modifier.testTag("setlist_picker_confirm_button"),
            ) {
                Text(stringResource(R.string.setlists_picker_done, selectedIds.size))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToSetlistSheet(
    setlists: List<SetlistWithSongs>,
    onSelectSetlist: (Setlist) -> Unit,
    onCreateAndAdd: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCreateDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("add_to_setlist_sheet"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.setlists_add_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                TextButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("add_to_setlist_create_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.setlists_new))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (setlists.isEmpty()) {
                Text(
                    text = stringResource(R.string.setlists_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 18.dp),
                )
            } else {
                setlists.forEachIndexed { idx, item ->
                    if (idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onDismiss()
                                onSelectSetlist(item.setlist)
                            }
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                            .testTag("pick_setlist_${item.setlist.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = item.setlist.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = item.songs.size.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        SetlistNameDialog(
            title = stringResource(R.string.setlists_new),
            initialName = "",
            confirmLabel = stringResource(R.string.setlists_create),
            onConfirm = { name ->
                showCreateDialog = false
                onDismiss()
                onCreateAndAdd(name)
            },
            onDismiss = { showCreateDialog = false },
        )
    }
}

@Composable
private fun SetlistNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text(stringResource(R.string.setlists_name_placeholder)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setlist_name_input"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim()) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("setlist_name_confirm_button"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
