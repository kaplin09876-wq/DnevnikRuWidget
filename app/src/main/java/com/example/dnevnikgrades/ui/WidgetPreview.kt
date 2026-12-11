package com.example.dnevnikgrades.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnevnikgrades.data.db.MarkEntity
import com.example.dnevnikgrades.data.settings.LayoutMode
import com.example.dnevnikgrades.data.settings.ResolvedStyle
import com.example.dnevnikgrades.data.settings.StyleResolver
import com.example.dnevnikgrades.data.settings.WidgetModelBuilder
import com.example.dnevnikgrades.data.settings.WidgetSettings
import com.example.dnevnikgrades.data.settings.shown
import com.example.dnevnikgrades.util.fmtAvg
import com.example.dnevnikgrades.util.fmtDate

/** Приблизительный живой предпросмотр на Compose (настоящий виджет рисуется Glance'ом). */
@Composable
fun WidgetPreview(s: WidgetSettings, marks: List<MarkEntity>, modifier: Modifier = Modifier) {
    val st = StyleResolver.resolve(s, isSystemInDarkTheme())
    val model = WidgetModelBuilder.build(marks, s, false)
    val a = st.alphaPct / 100f
    val c1 = Color(st.bg1).copy(alpha = a)
    val c2 = Color(st.bg2).copy(alpha = a)
    val brush = if (st.gradient) Brush.linearGradient(listOf(c1, c2)) else Brush.linearGradient(listOf(c1, c1))
    val f = s.fontSp

    Box(modifier = modifier.fillMaxWidth().background(Color(0xFF8E8E93)).padding(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(s.cornerDp.dp))
                .background(brush)
                .padding(s.paddingDp.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Оценки", color = Color(st.text), fontSize = (f + 1).sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("⟳  ⚙", color = Color(st.date), fontSize = f.sp)
                }
                Spacer(Modifier.height(4.dp))
                when (s.layout) {
                    LayoutMode.COMPACT -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        model.marks.take(8).forEach { m ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(m.shown(false), color = Color(st.markColor(m.value)), fontSize = (f + 8).sp, fontWeight = FontWeight.Bold)
                                if (s.showSubject) Text(m.subject.take(3), color = Color(st.subject), fontSize = (f - 3).sp)
                            }
                        }
                    }
                    LayoutMode.LIST -> PreviewList(model.marks, s, st, Modifier.fillMaxWidth())
                    LayoutMode.GRID -> Column {
                        model.marks.chunked(3).take(3).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                                row.forEach { m ->
                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(m.shown(false), color = Color(st.markColor(m.value)), fontSize = (f + 9).sp, fontWeight = FontWeight.Bold)
                                        if (s.showSubject) Text(m.subject, color = Color(st.subject), fontSize = (f - 2).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (s.showDate) Text(fmtDate(m.date), color = Color(st.date), fontSize = (f - 3).sp)
                                    }
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    LayoutMode.LAST_ONLY -> Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        model.newest?.let { m ->
                            Text(m.shown(false), color = Color(st.markColor(m.value)), fontSize = (f * 3).sp, fontWeight = FontWeight.Bold)
                            if (s.showSubject) Text(m.subject, color = Color(st.subject), fontSize = f.sp)
                            if (s.showDate) Text(fmtDate(m.date), color = Color(st.date), fontSize = (f - 2).sp)
                        }
                    }
                    LayoutMode.AVERAGE_ONLY -> Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        val avg = model.average
                        Text(fmtAvg(avg), color = Color(if (avg == null) st.text else st.markColor(Math.round(avg).toInt())), fontSize = (f * 3).sp, fontWeight = FontWeight.Bold)
                        Text("средний балл", color = Color(st.date), fontSize = (f - 1).sp)
                    }
                    LayoutMode.SPLIT -> Row(modifier = Modifier.fillMaxSize()) {
                        val avg = model.average
                        Column(modifier = Modifier.width(84.dp).fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(fmtAvg(avg), color = Color(if (avg == null) st.text else st.markColor(Math.round(avg).toInt())), fontSize = (f * 2 + 2).sp, fontWeight = FontWeight.Bold)
                            Text("средний", color = Color(st.date), fontSize = (f - 2).sp)
                        }
                        PreviewList(model.marks, s, st, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewList(marks: List<MarkEntity>, s: WidgetSettings, st: ResolvedStyle, modifier: Modifier) {
    val f = s.fontSp
    Column(modifier = modifier) {
        marks.take(6).forEach { m ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (s.showSubject) {
                    Text(m.subject, color = Color(st.subject), fontSize = f.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (s.showDate) Text(fmtDate(m.date), color = Color(st.date), fontSize = (f - 2).sp, modifier = Modifier.padding(horizontal = 6.dp))
                Text(m.shown(false), color = Color(st.markColor(m.value)), fontSize = (f + 3).sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
