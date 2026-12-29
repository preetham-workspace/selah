package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.example.R

class QuickSearchWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_quick_search).apply {
                setOnClickPendingIntent(
                    R.id.widget_quick_home,
                    WidgetIntents.homePendingIntent(context),
                )
                setOnClickPendingIntent(
                    R.id.widget_quick_search_pill,
                    WidgetIntents.searchPendingIntent(context),
                )
                setOnClickPendingIntent(
                    R.id.widget_quick_add,
                    WidgetIntents.addSongPendingIntent(context),
                )
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
