package com.example.dnevnikgrades.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnevnikgrades.data.auth.ErrorAction
import com.example.dnevnikgrades.util.fmtAvg
import com.example.dnevnikgrades.util.fmtDate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun markColor(v: Int): Color = when (v) {
    5 -> Color(0xFF4CAF50)
    4 -> Color(0xFF8BC34A)
    3 -> Color(0xFFFFC107)
    else -> Color(0xFFF44336)
}

/** Экран подробных оценок. */
@Composable
fun MarksScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    val marks by vm.marks.collectAsState()
    val meta by vm.meta.collectAsState()
    val syncing by vm.syncing.collectAsState()
    val err by vm.syncError.collectAsState()

    val perSubject = marks.groupBy { it.subject }
        .map { (s, list) -> s to list.map { it.value }.average() }
        .sortedBy { it.first }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Оценки", style = MaterialTheme.typography.headlineMedium)
        val last = meta?.lastSyncAt ?: 0L
        Text(
            if (last > 0) "Обновлено: " + SimpleDateFormat("dd.MM HH:mm", Locale("ru")).format(Date(last)) else "Ещё не обновлялось",
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            "Общий средний балл: " + fmtAvg(if (marks.isEmpty()) null else marks.map { it.value }.average()),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.syncManual() }, enabled = !syncing) { Text(if (syncing) "Обновляю…" else "Обновить") }
            OutlinedButton(onClick = { vm.logout() }) { Text("Выйти") }
        }

        val e = err
        if (e != null) {
            Spacer(Modifier.height(8.dp))
            Text(e.text, color = MaterialTheme.colorScheme.error)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                e.actions.forEach { a ->
                    when (a) {
                        ErrorAction.RETRY -> OutlinedButton(onClick = { vm.syncManual() }) { Text("Повторить") }
                        ErrorAction.OPEN_SITE -> OutlinedButton(onClick = { openSite(ctx) }) { Text("Открыть сайт") }
                        else -> {}
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "Чтобы добавить виджет: долгое нажатие на рабочем столе → Виджеты → «Оценки Дневник.ру».",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (perSubject.isNotEmpty()) {
                item { Text("По предметам", style = MaterialTheme.typography.titleMedium) }
                items(perSubject, key = { "avg-" + it.first }) { (subject, avg) ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(subject, modifier = Modifier.weight(1f))
                        Text(fmtAvg(avg), fontWeight = FontWeight.Bold, color = markColor(Math.round(avg).toInt()))
                    }
                }
                item { Spacer(Modifier.height(8.dp)) }
            }
            item { Text("Все оценки", style = MaterialTheme.typography.titleMedium) }
            if (marks.isEmpty()) {
                item { Text("Оценок пока нет. Нажмите «Обновить».") }
            }
            items(marks, key = { it.id }) { m ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.subject, fontWeight = FontWeight.Medium)
                            Text(m.type + " · " + fmtDate(m.date), style = MaterialTheme.typography.bodySmall)
                        }
                        Text(m.value.toString(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = markColor(m.value))
                    }
                }
            }
        }
    }
}
