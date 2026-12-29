package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.example.R

class PinnedSongsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        @Suppress("DEPRECATION")
        fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            for (widgetId in appWidgetIds) {
                val serviceIntent = Intent(context, PinnedSongsWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }

                val views = RemoteViews(context.packageName, R.layout.widget_pinned_songs).apply {
                    setRemoteAdapter(R.id.widget_pinned_list, serviceIntent)
                    setEmptyView(R.id.widget_pinned_list, R.id.widget_pinned_empty)
                    setPendingIntentTemplate(
                        R.id.widget_pinned_list,
                        WidgetIntents.openSongTemplatePendingIntent(context),
                    )
                    setOnClickPendingIntent(
                        R.id.widget_pinned_header_bar,
                        WidgetIntents.homePendingIntent(context),
                    )
                    setOnClickPendingIntent(
                        R.id.widget_pinned_add,
                        WidgetIntents.addSongPendingIntent(context),
                    )
                    setOnClickPendingIntent(
                        R.id.widget_pinned_empty,
                        WidgetIntents.homePendingIntent(context),
                    )
                }

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
