package com.example.dnevnikgrades.util

import android.content.BroadcastReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Выполняет suspend-блок внутри BroadcastReceiver, не давая системе убить процесс раньше времени. */
fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.Default + SupervisorJob()).launch {
        try {
            block()
        } catch (e: Throwable) {
            // ничего: ресиверы не должны падать
        } finally {
            pending.finish()
        }
    }
}

fun fmtDate(ms: Long): String = SimpleDateFormat("dd.MM", Locale("ru")).format(Date(ms))

fun fmtAvg(v: Double?): String = if (v == null) "–" else String.format(Locale("ru"), "%.2f", v)

fun hourNow(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
