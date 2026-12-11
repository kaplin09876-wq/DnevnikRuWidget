package com.example.dnevnikgrades.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.example.dnevnikgrades.data.AppGraph
import com.example.dnevnikgrades.util.runAsync
import com.example.dnevnikgrades.work.SyncScheduler

class GradesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GradesWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        val app = context.applicationContext
        runAsync {
            SyncScheduler.refreshSchedule(app)
            SyncScheduler.syncNow(app)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val app = context.applicationContext
        runAsync {
            val repo = AppGraph.get(app).widgetSettings
            appWidgetIds.forEach { repo.delete(it) }
            SyncScheduler.refreshSchedule(app)
        }
    }
}
