package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.example.R

object WidgetUpdater {
    @Suppress("DEPRECATION")
    fun refreshPinnedWidgets(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val component = ComponentName(appContext, PinnedSongsWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return

        manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_pinned_list)
        PinnedSongsWidgetProvider.updateWidgets(appContext, manager, ids)
    }
}
