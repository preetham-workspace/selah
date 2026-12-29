package com.example.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity

object WidgetIntents {
    const val EXTRA_ACTION = "com.example.selah.EXTRA_ACTION"
    const val EXTRA_SONG_ID = "com.example.selah.EXTRA_SONG_ID"

    const val ACTION_OPEN_HOME = "open_home"
    const val ACTION_SEARCH = "focus_search"
    const val ACTION_ADD = "open_add_song"
    const val ACTION_OPEN_SONG = "open_song"

    private const val REQ_HOME = 100
    private const val REQ_SEARCH = 101
    private const val REQ_ADD = 102
    private const val REQ_PINNED_TEMPLATE = 200

    fun homePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ACTION, ACTION_OPEN_HOME)
        }
        return PendingIntent.getActivity(
            context,
            REQ_HOME,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun searchPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ACTION, ACTION_SEARCH)
        }
        return PendingIntent.getActivity(
            context,
            REQ_SEARCH,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun addSongPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ACTION, ACTION_ADD)
        }
        return PendingIntent.getActivity(
            context,
            REQ_ADD,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /**
     * Mutable template required by Android 12+ so each ListView row can supply its own
     * song ID via RemoteViews.setOnClickFillInIntent.
     */
    fun openSongTemplatePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ACTION, ACTION_OPEN_SONG)
        }
        val mutabilityFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        return PendingIntent.getActivity(
            context,
            REQ_PINNED_TEMPLATE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or mutabilityFlag,
        )
    }
}
