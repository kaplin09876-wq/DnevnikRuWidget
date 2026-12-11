package com.example.dnevnikgrades.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import com.example.dnevnikgrades.data.AppGraph
import com.example.dnevnikgrades.data.net.DemoData
import com.example.dnevnikgrades.data.settings.BgMode
import com.example.dnevnikgrades.data.settings.LayoutMode
import com.example.dnevnikgrades.data.settings.PrivacyMode
import com.example.dnevnikgrades.data.settings.SortMode
import com.example.dnevnikgrades.data.settings.TapAction
import com.example.dnevnikgrades.data.settings.ThemeMode
import com.example.dnevnikgrades.data.settings.ThemePresets
import com.example.dnevnikgrades.data.settings.WidgetSettings
import com.example.dnevnikgrades.widget.GradesWidget
import com.example.dnevnikgrades.work.SyncScheduler
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

@Composable
fun WidgetSettingsScreen(appWidgetId: Int, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val g = remember { AppGraph.get(ctx) }
    val scope = rememberCoroutineScope()
    val dbMarks by g.marksRepository.observeMarks().collectAsState(initial = emptyList())
    val demo = remember { DemoData.entities() }
    var settings by remember { mutableStateOf<WidgetSettings?>(null) }
    var presets by remember { mutableStateOf<Map<String, WidgetSettings>>(emptyMap()) }
    var presetName by remember { mutableStateOf("") }
    var jsonText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        settings = g.widgetSettings.get(appWidgetId)
        presets = g.widgetSettings.presets()
    }

    val cur = settings
    if (cur == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    fun upd(f: (WidgetSettings) -> WidgetSettings) {
        settings = f(cur)
    }

    val marks = if (dbMarks.isEmpty()) demo else dbMarks
    val subjects = (marks.map { it.subject } + cur.subjectFilter).distinct().sorted()
    val types = (marks.map { it.type } + cur.typeFilter).distinct().sorted()

    Column(modifier = Modifier.fillMaxSize()) {
        WidgetPreview(cur, marks)
        if (dbMarks.isEmpty()) {
            Text("В предпросмотре — демо-оценки (реальных пока нет)", modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp))
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
        ) {
            SectionTitle("Компоновка")
            ChipRow(LayoutMode.values().toList(), cur.layout, { it.label }) { v -> upd { it.copy(layout = v) } }
            LabeledSlider("Количество оценок", cur.count, 1..20) { v -> upd { it.copy(count = v) } }
            Text("Сортировка")
            ChipRow(SortMode.values().toList(), cur.sort, { it.label }) { v -> upd { it.copy(sort = v) } }
            SwitchRow("Показывать дату", cur.showDate) { v -> upd { it.copy(showDate = v) } }
            SwitchRow("Показывать предмет", cur.showSubject) { v -> upd { it.copy(showSubject = v) } }
            SwitchRow("Показывать домашние работы", cur.showHomework) { v -> upd { it.copy(showHomework = v) } }

            SectionTitle("Фильтр по предметам (пусто = все)")
            subjects.forEach { sub ->
                CheckRow(sub, sub in cur.subjectFilter) { on ->
                    upd { it.copy(subjectFilter = if (on) it.subjectFilter + sub else it.subjectFilter - sub) }
                }
            }
            SectionTitle("Фильтр по типу оценки (пусто = все)")
            types.forEach { t ->
                CheckRow(t, t in cur.typeFilter) { on ->
                    upd { it.copy(typeFilter = if (on) it.typeFilter + t else it.typeFilter - t) }
                }
            }

            SectionTitle("Тема")
            ChipRow(ThemeMode.values().toList(), cur.theme, { it.label }) { v -> upd { it.copy(theme = v, customColors = false) } }
            Text("Пресеты")
            ChipRow(ThemePresets.builtIn().keys.toList(), "", { it }) { name ->
                ThemePresets.builtIn()[name]?.let { p ->
                    // Пресет меняет только внешний вид; компоновку, фильтры и приватность оставляем.
                    upd {
                        p.copy(
                            layout = it.layout, count = it.count, subjectFilter = it.subjectFilter, typeFilter = it.typeFilter,
                            showDate = it.showDate, showSubject = it.showSubject, showHomework = it.showHomework, sort = it.sort,
                            privacy = it.privacy, hideFromHour = it.hideFromHour, hideToHour = it.hideToHour,
                            updateIntervalMin = it.updateIntervalMin, showLastUpdate = it.showLastUpdate, tapAction = it.tapAction
                        )
                    }
                }
            }

            SectionTitle("Внешний вид")
            ChipRow(BgMode.values().toList(), cur.bgMode, { it.label }) { v -> upd { it.copy(bgMode = v) } }
            LabeledSlider("Прозрачность фона, % непрозрачности", cur.bgAlpha, 0..100) { v -> upd { it.copy(bgAlpha = v) } }
            LabeledSlider("Скругление, dp", cur.cornerDp, 0..40) { v -> upd { it.copy(cornerDp = v) } }
            LabeledSlider("Отступы, dp", cur.paddingDp, 0..24) { v -> upd { it.copy(paddingDp = v) } }
            LabeledSlider("Размер шрифта, sp", cur.fontSp, 9..24) { v -> upd { it.copy(fontSp = v) } }
            SwitchRow("Свои цвета (иначе — из темы)", cur.customColors) { v -> upd { it.copy(customColors = v) } }
            if (cur.customColors) {
                ColorField("Фон 1", cur.bgColor1) { c -> upd { it.copy(bgColor1 = c) } }
                if (cur.bgMode == BgMode.GRADIENT) ColorField("Фон 2 (градиент)", cur.bgColor2) { c -> upd { it.copy(bgColor2 = c) } }
                ColorField("Цвет текста", cur.textColor) { c -> upd { it.copy(textColor = c) } }
                ColorField("Цвет даты", cur.dateColor) { c -> upd { it.copy(dateColor = c) } }
                ColorField("Цвет предмета", cur.subjectColor) { c -> upd { it.copy(subjectColor = c) } }
            }
            ColorField("Цвет оценки 5", cur.color5) { c -> upd { it.copy(color5 = c) } }
            ColorField("Цвет оценки 4", cur.color4) { c -> upd { it.copy(color4 = c) } }
            ColorField("Цвет оценки 3", cur.color3) { c -> upd { it.copy(color3 = c) } }
            ColorField("Цвет оценки 2", cur.color2) { c -> upd { it.copy(color2 = c) } }

            SectionTitle("Приватность")
            ChipRow(PrivacyMode.values().toList(), cur.privacy, { it.label }) { v -> upd { it.copy(privacy = v) } }
            Text("Оценки скрываются точками «•» (настоящее размытие в виджетах недоступно).")
            if (cur.privacy == PrivacyMode.SCHEDULE) {
                LabeledSlider("Скрывать с (час)", cur.hideFromHour, 0..23) { v -> upd { it.copy(hideFromHour = v) } }
                LabeledSlider("Скрывать до (час)", cur.hideToHour, 0..23) { v -> upd { it.copy(hideToHour = v) } }
            }

            SectionTitle("Обновление")
            ChipRow(listOf(30, 60, 120, 360), cur.updateIntervalMin, { if (it < 60) "$it мин" else "${it / 60} ч" }) { v ->
                upd { it.copy(updateIntervalMin = v) }
            }
            SwitchRow("Показывать «Обновлено … назад»", cur.showLastUpdate) { v -> upd { it.copy(showLastUpdate = v) } }
            OutlinedButton(onClick = {
                SyncScheduler.syncNow(ctx)
                Toast.makeText(ctx, "Обновление запущено", Toast.LENGTH_SHORT).show()
            }) { Text("Обновить сейчас") }

            SectionTitle("Нажатие на виджет")
            ChipRow(TapAction.values().toList(), cur.tapAction, { it.label }) { v -> upd { it.copy(tapAction = v) } }

            SectionTitle("Мои пресеты")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = presetName, onValueChange = { presetName = it }, label = { Text("Название") },
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    val name = presetName.trim()
                    if (name.isNotEmpty()) scope.launch {
                        g.widgetSettings.savePreset(name, cur)
                        presets = g.widgetSettings.presets()
                        presetName = ""
                    }
                }) { Text("Сохранить") }
            }
            presets.forEach { (name, p) ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(name, modifier = Modifier.weight(1f))
                    TextButton(onClick = { settings = p }) { Text("Применить") }
                    TextButton(onClick = {
                        scope.launch {
                            g.widgetSettings.deletePreset(name)
                            presets = g.widgetSettings.presets()
                        }
                    }) { Text("Удалить") }
                }
            }
            OutlinedButton(onClick = { settings = WidgetSettings() }) { Text("Сбросить настройки") }

            SectionTitle("Экспорт / импорт (JSON)")
            OutlinedTextField(
                value = jsonText, onValueChange = { jsonText = it }, label = { Text("JSON настроек") },
                modifier = Modifier.fillMaxWidth().height(140.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { jsonText = g.json.encodeToString(cur) }) { Text("Экспорт") }
                OutlinedButton(onClick = {
                    try {
                        settings = g.json.decodeFromString<WidgetSettings>(jsonText)
                    } catch (e: Exception) {
                        Toast.makeText(ctx, "Некорректный JSON", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Импорт") }
            }
            Spacer(Modifier.height(24.dp))
        }

        Button(
            onClick = {
                scope.launch {
                    g.widgetSettings.save(appWidgetId, cur)
                    g.widgetSettings.setRevealedUntil(appWidgetId, 0L)
                    runCatching { GradesWidget().updateAll(ctx) }
                    runCatching { SyncScheduler.refreshSchedule(ctx) }
                    onDone()
                }
            },
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        ) { Text("Готово") }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label)
    }
}
