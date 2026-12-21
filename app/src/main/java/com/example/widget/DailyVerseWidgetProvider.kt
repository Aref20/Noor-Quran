package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.NoorDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DailyVerseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)

        // Refresh from verified Room DB in case the calendar day rolled over
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = NoorDatabase.getInstance(context).quranDao()
                val daily = DailyVerseCatalog.loadTodayVerse(dao)
                if (daily != null) {
                    DailyVerseCatalog.cacheAndRefreshWidgets(context, daily)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_SURAH = "extra_open_surah"
        const val EXTRA_AYAH = "extra_open_ayah"

        fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val cached = DailyVerseCatalog.readCachedWidgetVerse(context)
            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_daily_verse)
                if (cached != null) {
                    views.setTextViewText(R.id.widget_arabic, cached.arabic)
                    views.setTextViewText(R.id.widget_translation, cached.translation)
                    views.setTextViewText(R.id.widget_reference, cached.reference)
                } else {
                    views.setTextViewText(R.id.widget_arabic, context.getString(R.string.app_name))
                    views.setTextViewText(
                        R.id.widget_translation,
                        context.getString(R.string.widget_daily_verse_description)
                    )
                    views.setTextViewText(R.id.widget_reference, "")
                }

                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    if (cached != null) {
                        putExtra(EXTRA_SURAH, cached.surah)
                        putExtra(EXTRA_AYAH, cached.ayah)
                    }
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    widgetId,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
