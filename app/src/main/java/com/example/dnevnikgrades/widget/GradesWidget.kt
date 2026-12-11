package com.example.dnevnikgrades.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.dnevnikgrades.R
import com.example.dnevnikgrades.data.AppGraph
import com.example.dnevnikgrades.data.db.MarkEntity
import com.example.dnevnikgrades.data.db.SyncMetaEntity
import com.example.dnevnikgrades.data.settings.LayoutMode
import com.example.dnevnikgrades.data.settings.PrivacyMode
import com.example.dnevnikgrades.data.settings.PrivacyPolicy
import com.example.dnevnikgrades.data.settings.ResolvedStyle
import com.example.dnevnikgrades.data.settings.StyleResolver
import com.example.dnevnikgrades.data.settings.TapAction
import com.example.dnevnikgrades.data.settings.WidgetModel
import com.example.dnevnikgrades.data.settings.WidgetModelBuilder
import com.example.dnevnikgrades.data.settings.WidgetSettings
import com.example.dnevnikgrades.data.settings.shown
import com.example.dnevnikgrades.util.fmtAvg
import com.example.dnevnikgrades.util.fmtDate
import com.example.dnevnikgrades.util.hourNow

/** Всё, что нужно для отрисовки, собирается заранее в provideGlance (в Compose-части — только отрисовка). */
private class Render(
    val context: Context,
    val appWidgetId: Int,
    val s: WidgetSettings,
    val st: ResolvedStyle,
    val model: WidgetModel,
    val bg: Bitmap,
    val loggedIn: Boolean,
    val meta: SyncMetaEntity?,
    val chrono: RemoteViews?
)

class GradesWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val g = AppGraph.get(context)

        val s = runCatching { g.widgetSettings.get(appWidgetId) }.getOrDefault(WidgetSettings())
        val revealedUntil = runCatching { g.widgetSettings.getRevealedUntil(appWidgetId) }.getOrDefault(0L)
        val marks = runCatching { g.marksRepository.currentMarks() }.getOrDefault(emptyList())
        val meta = runCatching { g.marksRepository.currentMeta() }.getOrNull()
        val loggedIn = g.tokenStore.hasToken()

        val now = System.currentTimeMillis()
        val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val st = StyleResolver.resolve(s, night)
        val masked = PrivacyPolicy.isMasked(s, hourNow(), now, revealedUntil)
        val model = WidgetModelBuilder.build(marks, s, masked)
        val bg = BackgroundRenderer.render(st, s.cornerDp, context.resources.displayMetrics.density)

        // Chronometer — единственный «живой» элемент: Glance его не умеет, поэтому встраиваем через AndroidRemoteViews.
        val chrono: RemoteViews? = if (s.showLastUpdate && meta != null && meta.lastSyncAt > 0L) {
            RemoteViews(context.packageName, R.layout.widget_last_update).apply {
                setChronometer(
                    R.id.last_update,
                    SystemClock.elapsedRealtime() - (now - meta.lastSyncAt),
                    "Обновлено %s назад",
                    true
                )
                setTextColor(R.id.last_update, st.date)
                setTextViewTextSize(R.id.last_update, TypedValue.COMPLEX_UNIT_SP, (s.fontSp - 3).coerceAtLeast(8).toFloat())
            }
        } else null

        val r = Render(context, appWidgetId, s, st, model, bg, loggedIn, meta, chrono)
        provideContent { WidgetRoot(r) }
    }
}

// ---------- helpers ----------

private fun ts(color: Int, size: Int, bold: Boolean = false) = TextStyle(
    color = ColorProvider(Color(color)),
    fontSize = size.sp,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
)

private fun bodyAction(r: Render): Action = when {
    !r.loggedIn -> actionStartActivity(openAppIntent(r.context))
    r.model.masked && r.s.privacy == PrivacyMode.TAP -> actionRunCallback<RevealCallback>()
    else -> when (r.s.tapAction) {
        TapAction.OPEN_MARKS -> actionStartActivity(openAppIntent(r.context))
        TapAction.OPEN_SETTINGS -> actionStartActivity(openConfigIntent(r.context, r.appWidgetId))
        TapAction.REFRESH -> actionRunCallback<RefreshCallback>()
    }
}

// ---------- root ----------

@Composable
private fun WidgetRoot(r: Render) {
    val f = r.s.fontSp
    val iconTint = ColorFilter.tint(ColorProvider(Color(r.st.date)))
    val action = bodyAction(r)

    Box(modifier = GlanceModifier.fillMaxSize()) {
        Image(
            provider = ImageProvider(r.bg),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )
        Column(modifier = GlanceModifier.fillMaxSize().padding(r.s.paddingDp.dp)) {
            // Шапка
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Оценки", style = ts(r.st.text, f + 1, true), modifier = GlanceModifier.defaultWeight())
                Image(
                    provider = ImageProvider(R.drawable.ic_refresh),
                    contentDescription = "Обновить",
                    modifier = GlanceModifier.size(24.dp).padding(3.dp).clickable(actionRunCallback<RefreshCallback>()),
                    colorFilter = iconTint
                )
                Spacer(modifier = GlanceModifier.width(4.dp))
                Image(
                    provider = ImageProvider(R.drawable.ic_settings),
                    contentDescription = "Настройки",
                    modifier = GlanceModifier.size(24.dp).padding(3.dp)
                        .clickable(actionStartActivity(openConfigIntent(r.context, r.appWidgetId))),
                    colorFilter = iconTint
                )
            }
            // Тело
            Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                Body(r, action)
            }
            // Подвал
            val err = r.meta?.lastError
            if (err != null) {
                Text("⚠ $err", style = ts(r.st.c2, f - 3), maxLines = 1)
            }
            if (r.chrono != null) {
                AndroidRemoteViews(remoteViews = r.chrono, modifier = GlanceModifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CenterText(text: String, r: Render, action: Action) {
    Box(
        modifier = GlanceModifier.fillMaxSize().clickable(action),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = ts(r.st.text, r.s.fontSp))
    }
}

@Composable
private fun Body(r: Render, action: Action) {
    if (!r.loggedIn) {
        CenterText("Требуется вход\nНажмите, чтобы открыть приложение", r, action)
        return
    }
    if (r.model.marks.isEmpty()) {
        CenterText("Нет оценок\nНажмите ⟳ для обновления", r, action)
        return
    }
    when (r.s.layout) {
        LayoutMode.COMPACT -> CompactBody(r, action)
        LayoutMode.LIST -> ListBody(r, action)
        LayoutMode.GRID -> GridBody(r, action)
        LayoutMode.LAST_ONLY -> LastBody(r, action)
        LayoutMode.AVERAGE_ONLY -> AverageBody(r, action)
        LayoutMode.SPLIT -> SplitBody(r, action)
    }
}

@Composable
private fun CompactBody(r: Render, action: Action) {
    val f = r.s.fontSp
    Row(
        modifier = GlanceModifier.fillMaxSize().clickable(action),
        verticalAlignment = Alignment.CenterVertically
    ) {
        r.model.marks.forEach { m ->
            Column(
                modifier = GlanceModifier.padding(end = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(m.shown(r.model.masked), style = ts(r.st.markColor(m.value), f + 8, true))
                if (r.s.showSubject) Text(m.subject.take(3), style = ts(r.st.subject, f - 3), maxLines = 1)
            }
        }
    }
}

@Composable
private fun MarkRow(m: MarkEntity, r: Render, action: Action) {
    val f = r.s.fontSp
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp).clickable(action),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (r.s.showSubject) {
            Text(m.subject, style = ts(r.st.subject, f), maxLines = 1, modifier = GlanceModifier.defaultWeight())
        } else {
            Spacer(modifier = GlanceModifier.defaultWeight())
        }
        if (r.s.showDate) {
            Text(fmtDate(m.date), style = ts(r.st.date, f - 2), modifier = GlanceModifier.padding(horizontal = 6.dp))
        }
        Text(m.shown(r.model.masked), style = ts(r.st.markColor(m.value), f + 3, true))
    }
}

@Composable
private fun ListBody(r: Render, action: Action) {
    LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
        items(items = r.model.marks, itemId = { it.id.hashCode().toLong() }) { m ->
            MarkRow(m, r, action)
        }
    }
}

@Composable
private fun GridBody(r: Render, action: Action) {
    val f = r.s.fontSp
    Column(modifier = GlanceModifier.fillMaxSize()) {
        r.model.marks.chunked(3).forEach { row ->
            Row(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 4.dp)) {
                row.forEach { m ->
                    Column(
                        modifier = GlanceModifier.defaultWeight().clickable(action),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(m.shown(r.model.masked), style = ts(r.st.markColor(m.value), f + 9, true))
                        if (r.s.showSubject) Text(m.subject, style = ts(r.st.subject, f - 2), maxLines = 1)
                        if (r.s.showDate) Text(fmtDate(m.date), style = ts(r.st.date, f - 3))
                    }
                }
                repeat(3 - row.size) { Spacer(modifier = GlanceModifier.defaultWeight()) }
            }
        }
    }
}

@Composable
private fun LastBody(r: Render, action: Action) {
    val m = r.model.newest ?: return
    val f = r.s.fontSp
    Column(
        modifier = GlanceModifier.fillMaxSize().clickable(action),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(m.shown(r.model.masked), style = ts(r.st.markColor(m.value), f * 3, true))
        if (r.s.showSubject) Text(m.subject, style = ts(r.st.subject, f), maxLines = 1)
        if (r.s.showDate) Text(fmtDate(m.date), style = ts(r.st.date, f - 2))
    }
}

@Composable
private fun AverageBody(r: Render, action: Action) {
    val f = r.s.fontSp
    val avg = r.model.average
    val color = if (avg == null) r.st.text else r.st.markColor(Math.round(avg).toInt())
    Column(
        modifier = GlanceModifier.fillMaxSize().clickable(action),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(if (r.model.masked) "•" else fmtAvg(avg), style = ts(color, f * 3, true))
        Text("средний балл", style = ts(r.st.date, f - 1))
    }
}

@Composable
private fun SplitBody(r: Render, action: Action) {
    val f = r.s.fontSp
    val avg = r.model.average
    val color = if (avg == null) r.st.text else r.st.markColor(Math.round(avg).toInt())
    Row(modifier = GlanceModifier.fillMaxSize()) {
        Column(
            modifier = GlanceModifier.width(84.dp).fillMaxHeight().clickable(action),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(if (r.model.masked) "•" else fmtAvg(avg), style = ts(color, f * 2 + 2, true))
            Text("средний", style = ts(r.st.date, f - 2))
        }
        LazyColumn(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
            items(items = r.model.marks, itemId = { it.id.hashCode().toLong() }) { m ->
                MarkRow(m, r, action)
            }
        }
    }
}
