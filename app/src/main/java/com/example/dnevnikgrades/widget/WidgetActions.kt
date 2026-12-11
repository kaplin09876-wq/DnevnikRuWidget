package com.example.dnevnikgrades.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import com.example.dnevnikgrades.data.AppGraph
import com.example.dnevnikgrades.ui.MainActivity
import com.example.dnevnikgrades.ui.WidgetConfigActivity
import com.example.dnevnikgrades.work.SyncScheduler

class RefreshCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        SyncScheduler.syncNow(context)
    }
}

/** Режим приватности «по нажатию»: показать оценки на ~30 секунд, затем HideWorker скроет их снова. */
class RevealCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        AppGraph.get(context).widgetSettings.setRevealedUntil(id, System.currentTimeMillis() + 30_000)
        GradesWidget().update(context, glanceId)
        SyncScheduler.scheduleHide(context)
    }
}

fun openAppIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

fun openConfigIntent(context: Context, appWidgetId: Int): Intent =
    Intent(context, WidgetConfigActivity::class.java).apply {
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        data = Uri.parse("dnevnik://widget/$appWidgetId/config") // уникальный Intent для каждого виджета
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
