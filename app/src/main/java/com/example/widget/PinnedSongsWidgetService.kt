package com.example.widget

import android.content.Context
import android.content.Intent
import android.os.Binder
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.R
import com.example.data.AppDatabase
import com.example.data.Song

class PinnedSongsWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return PinnedSongsRemoteViewsFactory(applicationContext)
    }
}

private class PinnedSongsRemoteViewsFactory(
    private val context: Context,
) : RemoteViewsService.RemoteViewsFactory {

    private var pinnedSongs: List<Song> = emptyList()

    override fun onCreate() {
        loadSongs()
    }

    override fun onDataSetChanged() {
        val token = Binder.clearCallingIdentity()
        try {
            loadSongs()
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    private fun loadSongs() {
        pinnedSongs = runCatching {
            AppDatabase.getInstance(context).songDao().getPinnedSongsSync()
        }.getOrDefault(emptyList())
    }

    override fun onDestroy() {
        pinnedSongs = emptyList()
    }

    override fun getCount(): Int = pinnedSongs.size

    override fun getViewAt(position: Int): RemoteViews? {
        val song = pinnedSongs.getOrNull(position) ?: return null
        val preview = song.previewLine

        return RemoteViews(context.packageName, R.layout.widget_pinned_song_item).apply {
            setTextViewText(R.id.widget_song_item_title, song.title)
            if (preview.isNotEmpty()) {
                setViewVisibility(R.id.widget_song_item_preview, View.VISIBLE)
                setTextViewText(R.id.widget_song_item_preview, preview)
            } else {
                setViewVisibility(R.id.widget_song_item_preview, View.GONE)
            }

            val fillInIntent = Intent().apply {
                putExtra(WidgetIntents.EXTRA_ACTION, WidgetIntents.ACTION_OPEN_SONG)
                putExtra(WidgetIntents.EXTRA_SONG_ID, song.id)
            }
            setOnClickFillInIntent(R.id.widget_song_item_root, fillInIntent)
        }
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = pinnedSongs.getOrNull(position)?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
