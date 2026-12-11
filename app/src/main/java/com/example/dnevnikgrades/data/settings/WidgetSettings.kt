package com.example.dnevnikgrades.data.settings

import com.example.dnevnikgrades.data.db.HOMEWORK_TYPE
import com.example.dnevnikgrades.data.db.MarkEntity
import kotlinx.serialization.Serializable

@Serializable
enum class LayoutMode(val label: String) {
    COMPACT("Компактный"), LIST("Список"), GRID("Сетка"),
    LAST_ONLY("Только последняя"), AVERAGE_ONLY("Только средний"), SPLIT("Средний + список")
}

@Serializable
enum class SortMode(val label: String) {
    NEWEST_FIRST("Новые сверху"), OLDEST_FIRST("Старые сверху"), BY_SUBJECT("По предмету"), BY_VALUE("По значению")
}

@Serializable
enum class ThemeMode(val label: String) { LIGHT("Светлая"), DARK("Тёмная"), SYSTEM("Системная") }

@Serializable
enum class BgMode(val label: String) { SOLID("Однотонный"), GRADIENT("Градиент") }

@Serializable
enum class PrivacyMode(val label: String) { NONE("Выключено"), TAP("Скрыто, показ по нажатию"), SCHEDULE("Скрывать по расписанию") }

@Serializable
enum class TapAction(val label: String) { OPEN_MARKS("Открыть оценки"), OPEN_SETTINGS("Настройки виджета"), REFRESH("Обновить данные") }

@Serializable
data class WidgetSettings(
    val layout: LayoutMode = LayoutMode.LIST,
    val count: Int = 6,
    val subjectFilter: Set<String> = emptySet(),
    val typeFilter: Set<String> = emptySet(),
    val showDate: Boolean = true,
    val showSubject: Boolean = true,
    val showHomework: Boolean = true,
    val sort: SortMode = SortMode.NEWEST_FIRST,

    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** false -> цвета фона/текста берутся из темы; true -> из полей ниже */
    val customColors: Boolean = false,
    val bgMode: BgMode = BgMode.SOLID,
    val bgColor1: Int = 0xFF1E1E2E.toInt(),
    val bgColor2: Int = 0xFF3A2E5E.toInt(),
    val bgAlpha: Int = 90,
    val cornerDp: Int = 16,
    val paddingDp: Int = 10,
    val fontSp: Int = 13,
    val textColor: Int = 0xFFEDEDF4.toInt(),
    val dateColor: Int = 0xFFA0A0B0.toInt(),
    val subjectColor: Int = 0xFF9FA8DA.toInt(),
    val color5: Int = 0xFF4CAF50.toInt(),
    val color4: Int = 0xFF8BC34A.toInt(),
    val color3: Int = 0xFFFFC107.toInt(),
    val color2: Int = 0xFFF44336.toInt(),

    val privacy: PrivacyMode = PrivacyMode.NONE,
    val hideFromHour: Int = 22,
    val hideToHour: Int = 7,

    val updateIntervalMin: Int = 60,
    val showLastUpdate: Boolean = true,
    val tapAction: TapAction = TapAction.OPEN_MARKS
)

data class ResolvedStyle(
    val bg1: Int, val bg2: Int, val gradient: Boolean, val alphaPct: Int,
    val text: Int, val date: Int, val subject: Int,
    val c5: Int, val c4: Int, val c3: Int, val c2: Int
) {
    fun markColor(v: Int): Int = when (v) { 5 -> c5; 4 -> c4; 3 -> c3; else -> c2 }
}

object StyleResolver {
    private data class Palette(val bg1: Int, val bg2: Int, val text: Int, val date: Int, val subject: Int)

    private val light = Palette(0xFFFFFFFF.toInt(), 0xFFE8EAF6.toInt(), 0xFF1B1B1F.toInt(), 0xFF6B6B76.toInt(), 0xFF3F51B5.toInt())
    private val dark = Palette(0xFF1E1E2E.toInt(), 0xFF2D2B55.toInt(), 0xFFEDEDF4.toInt(), 0xFFA0A0B0.toInt(), 0xFF9FA8DA.toInt())

    fun resolve(s: WidgetSettings, systemNight: Boolean): ResolvedStyle {
        val isDark = when (s.theme) { ThemeMode.DARK -> true; ThemeMode.LIGHT -> false; ThemeMode.SYSTEM -> systemNight }
        val p = if (isDark) dark else light
        val gradient = s.bgMode == BgMode.GRADIENT
        return if (s.customColors) {
            ResolvedStyle(s.bgColor1, s.bgColor2, gradient, s.bgAlpha, s.textColor, s.dateColor, s.subjectColor, s.color5, s.color4, s.color3, s.color2)
        } else {
            ResolvedStyle(p.bg1, p.bg2, gradient, s.bgAlpha, p.text, p.date, p.subject, s.color5, s.color4, s.color3, s.color2)
        }
    }
}

object ThemePresets {
    fun builtIn(): Map<String, WidgetSettings> = linkedMapOf(
        "Светлый минимализм" to WidgetSettings(
            theme = ThemeMode.LIGHT, customColors = true, bgMode = BgMode.SOLID,
            bgColor1 = 0xFFFFFFFF.toInt(), bgColor2 = 0xFFFFFFFF.toInt(), bgAlpha = 95,
            textColor = 0xFF1B1B1F.toInt(), dateColor = 0xFF6B6B76.toInt(), subjectColor = 0xFF3F51B5.toInt()
        ),
        "Тёмная ночь" to WidgetSettings(
            theme = ThemeMode.DARK, customColors = true, bgMode = BgMode.SOLID,
            bgColor1 = 0xFF121212.toInt(), bgColor2 = 0xFF121212.toInt(), bgAlpha = 92,
            textColor = 0xFFEEEEEE.toInt(), dateColor = 0xFF9E9E9E.toInt(), subjectColor = 0xFFB0BEC5.toInt()
        ),
        "Закат" to WidgetSettings(
            theme = ThemeMode.DARK, customColors = true, bgMode = BgMode.GRADIENT,
            bgColor1 = 0xFFFF7043.toInt(), bgColor2 = 0xFF6A1B9A.toInt(), bgAlpha = 90, cornerDp = 24,
            textColor = 0xFFFFFFFF.toInt(), dateColor = 0xFFFFE0B2.toInt(), subjectColor = 0xFFFFFFFF.toInt(),
            color5 = 0xFFB9F6CA.toInt(), color4 = 0xFFE6EE9C.toInt(), color3 = 0xFFFFE082.toInt(), color2 = 0xFFFF8A80.toInt()
        )
    )
}

object PrivacyPolicy {
    fun isMasked(s: WidgetSettings, hour: Int, now: Long, revealedUntil: Long): Boolean = when (s.privacy) {
        PrivacyMode.NONE -> false
        PrivacyMode.TAP -> now >= revealedUntil
        PrivacyMode.SCHEDULE ->
            if (s.hideFromHour <= s.hideToHour) hour in s.hideFromHour until s.hideToHour
            else hour >= s.hideFromHour || hour < s.hideToHour
    }
}

data class WidgetModel(
    val marks: List<MarkEntity>,
    val newest: MarkEntity?,
    val average: Double?,
    val masked: Boolean
)

object WidgetModelBuilder {
    /**
     * 1) фильтры; 2) берём N самых свежих по дате; 3) сортируем только эти N для показа.
     * Средний балл считается по всем отфильтрованным оценкам.
     */
    fun build(all: List<MarkEntity>, s: WidgetSettings, masked: Boolean): WidgetModel {
        val filtered = all.filter {
            (s.subjectFilter.isEmpty() || it.subject in s.subjectFilter) &&
                (s.typeFilter.isEmpty() || it.type in s.typeFilter) &&
                (s.showHomework || it.type != HOMEWORK_TYPE)
        }
        val byDate = filtered.sortedByDescending { it.date }
        val picked = byDate.take(s.count.coerceIn(1, 20))
        val sorted = when (s.sort) {
            SortMode.NEWEST_FIRST -> picked
            SortMode.OLDEST_FIRST -> picked.reversed()
            SortMode.BY_SUBJECT -> picked.sortedWith(compareBy<MarkEntity> { it.subject }.thenByDescending { it.date })
            SortMode.BY_VALUE -> picked.sortedByDescending { it.value }
        }
        val avg = if (filtered.isEmpty()) null else filtered.map { it.value }.average()
        return WidgetModel(sorted, byDate.firstOrNull(), avg, masked)
    }
}

fun MarkEntity.shown(masked: Boolean): String = if (masked) "•" else value.toString()
