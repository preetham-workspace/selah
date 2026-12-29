package com.example.ui.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.example.data.Song

object SongShareHelper {
    fun formatSongText(song: Song): String = formatText(song.title, song.lyrics)

    fun formatText(title: String, lyrics: String): String =
        "${title.trim()}\n\n${lyrics.trimEnd()}"

    fun copySongToClipboard(context: Context, song: Song): Boolean =
        copyTextToClipboard(context, song.title, song.lyrics)

    fun copyTextToClipboard(context: Context, title: String, lyrics: String): Boolean {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            val clip = ClipData.newPlainText(title, formatText(title, lyrics))
            clipboard.setPrimaryClip(clip)
            true
        }.getOrDefault(false)
    }

    fun shareSong(context: Context, song: Song, chooserTitle: String) =
        shareText(context, song.title, song.lyrics, chooserTitle)

    fun shareText(context: Context, title: String, lyrics: String, chooserTitle: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, formatText(title, lyrics))
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(chooser)
        }
    }
}
