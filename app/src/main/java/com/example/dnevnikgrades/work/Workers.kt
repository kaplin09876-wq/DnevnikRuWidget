package com.example.dnevnikgrades.work

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.dnevnikgrades.data.AppGraph
import com.example.dnevnikgrades.data.SyncResult
import com.example.dnevnikgrades.data.auth.DnevnikError
import com.example.dnevnikgrades.util.runAsync
import com.example.dnevnikgrades.widget.GradesWidget
import com.example.dnevnikgrades.widget.GradesWidgetReceiver
import java.util.concurrent.TimeUnit

/** Периодическая и ручная синхронизация: сеть -> Room -> обновление всех виджетов. */
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val result = AppGraph.get(applicationContext).marksRepository.sync()
        runCatching { GradesWidget().updateAll(applicationContext) }
        return when (result) {
            is SyncResult.Success -> Result.success()
            is SyncResult.Failure ->
                if (result.error is DnevnikError.Timeout || result.error is DnevnikError.Network) Result.retry()
                else Result.success()
        }
    }
}

/** Скрывает оценки после временного показа (режим «по нажатию»). */
class HideWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        runCatching { GradesWidget().updateAll(applicationContext) }
        return Result.success()
    }
}

object SyncScheduler {
    private const val PERIODIC = "marks_periodic"
    private const val MANUAL = "marks_manual"
    private const val HIDE = "marks_hide"

    private val netConstraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun syncNow(context: Context) {
        val req = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(netConstraints).build()
        WorkManager.getInstance(context).enqueueUniqueWork(MANUAL, ExistingWorkPolicy.REPLACE, req)
    }

    fun scheduleHide(context: Context, delaySec: Long = 35) {
        val req = OneTimeWorkRequestBuilder<HideWorker>().setInitialDelay(delaySec, TimeUnit.SECONDS).build()
        WorkManager.getInstance(context).enqueueUniqueWork(HIDE, ExistingWorkPolicy.REPLACE, req)
    }

    /** Интервал = минимальный из интервалов всех виджетов (но не меньше 15 минут — лимит WorkManager). */
    suspend fun refreshSchedule(context: Context) {
        val g = AppGraph.get(context)
        val ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, GradesWidgetReceiver::class.java))
        val wm = WorkManager.getInstance(context)
        if (ids.isEmpty()) {
            wm.cancelUniqueWork(PERIODIC)
            return
        }
        val interval = ids.minOf { g.widgetSettings.get(it).updateIntervalMin }.coerceAtLeast(15).toLong()
        val req = PeriodicWorkRequestBuilder<SyncWorker>(interval, TimeUnit.MINUTES)
            .setConstraints(netConstraints)
            .build()
        wm.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, req)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        runAsync {
            SyncScheduler.refreshSchedule(app)
            GradesWidget().updateAll(app)
        }
    }
}
