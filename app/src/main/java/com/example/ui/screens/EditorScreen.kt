package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Song
import com.example.ui.theme.LoraFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    existingSong: Song?,
    isEditing: Boolean,
    onBack: () -> Unit,
    onSave: (title: String, lyrics: String) -> Unit,
) {
    var title by rememberSaveable(existingSong?.id) {
        mutableStateOf(existingSong?.title.orEmpty())
    }
    var lyrics by rememberSaveable(existingSong?.id) {
        mutableStateOf(existingSong?.lyrics.orEmpty())
    }
    var titleError by rememberSaveable { mutableStateOf(false) }
    var lyricsError by rememberSaveable { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val titleFocusRequester = remember { FocusRequester() }
    val lyricsFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isEditing) {
        if (!isEditing) {
            runCatching { titleFocusRequester.requestFocus() }
        }
    }

    val initialTitle = existingSong?.title.orEmpty()
    val initialLyrics = existingSong?.lyrics.orEmpty()
    val hasUnsavedChanges = title != initialTitle || lyrics != initialLyrics

    val handleBackAttempt = {
        if (hasUnsavedChanges) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(enabled = hasUnsavedChanges) {
        showDiscardDialog = true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = handleBackAttempt,
                        modifier = Modifier.testTag("editor_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.editor_edit_title else R.string.editor_new_title
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                actions = {
                    Button(
                        onClick = {
                            val tEmpty = title.trim().isEmpty()
                            val lEmpty = lyrics.trim().isEmpty()
                            titleError = tEmpty
                            lyricsError = lEmpty
                            if (!tEmpty && !lEmpty) {
                                onSave(title.trim(), lyrics.trimEnd())
                            }
                        },
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("editor_save_button"),
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 32.dp),
            ) {
                TextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError && it.trim().isNotEmpty()) titleError = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester)
                        .testTag("editor_title_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.editor_title_placeholder),
                            fontFamily = LoraFontFamily,
                            fontSize = 26.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 26.sp,
                        lineHeight = 34.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    isError = titleError,
                    supportingText = if (titleError) {
                        { Text(stringResource(R.string.editor_error_title_required)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { lyricsFocusRequester.requestFocus() },
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        errorContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        errorIndicatorColor = Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                Spacer(modifier = Modifier.height(6.dp))

                TextField(
                    value = lyrics,
                    onValueChange = {
                        lyrics = it
                        if (lyricsError && it.trim().isNotEmpty()) lyricsError = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(lyricsFocusRequester)
                        .testTag("editor_lyrics_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.editor_lyrics_placeholder),
                            fontFamily = LoraFontFamily,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 18.sp,
                        lineHeight = 29.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    isError = lyricsError,
                    supportingText = if (lyricsError) {
                        { Text(stringResource(R.string.editor_error_lyrics_required)) }
                    } else {
                        null
                    },
                    minLines = 14,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        errorContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        errorIndicatorColor = Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.discard_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.discard_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    },
                    modifier = Modifier.testTag("confirm_discard_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_discard),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDiscardDialog = false },
                    modifier = Modifier.testTag("keep_editing_button"),
                ) {
                    Text(stringResource(R.string.action_keep_editing))
                }
            },
        )
    }
}
