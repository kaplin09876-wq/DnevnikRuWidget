package com.example.dnevnikgrades.data.net

import com.example.dnevnikgrades.data.auth.DnevnikError
import com.example.dnevnikgrades.data.db.MarkEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.ZoneId

/** Источник оценок. Бросает DnevnikError. */
interface DnevnikMarksSource {
    suspend fun fetchMarks(token: String): List<MarkDto>
}

/** TODO: adapter for unofficial Dnevnik API — сейчас запрос уходит на плейсхолдер-адрес из DnevnikConfig. */
class UnofficialMarksSource(private val api: DnevnikApi, private val json: Json) : DnevnikMarksSource {
    override suspend fun fetchMarks(token: String): List<MarkDto> = withContext(Dispatchers.IO) {
        val resp = api.marks(token)
        val body = ResponseGuard.requireJson(resp, DnevnikError.TokenExpired)
        json.decodeFromString<MarksResponseDto>(body).marks
    }
}

/** Демо-данные: позволяют проверить виджет и настройки без реального API (логин demo / пароль demo). */
class DemoMarksSource : DnevnikMarksSource {
    override suspend fun fetchMarks(token: String): List<MarkDto> = DemoData.dtos()
}

object DemoData {
    private data class Row(val subject: String, val value: String, val daysAgo: Long, val type: String)

    private val rows = listOf(
        Row("Математика", "5", 0, "Контрольная"),
        Row("Русский язык", "4", 1, "Ответ на уроке"),
        Row("Физика", "5", 1, "Самостоятельная"),
        Row("История", "3", 2, "Домашняя работа"),
        Row("Английский язык", "5", 3, "Ответ на уроке"),
        Row("Литература", "4", 3, "Домашняя работа"),
        Row("Химия", "2", 4, "Контрольная"),
        Row("Математика", "4", 5, "Самостоятельная"),
        Row("Биология", "5", 6, "Домашняя работа"),
        Row("География", "4", 7, "Ответ на уроке"),
        Row("Физика", "4", 8, "Контрольная"),
        Row("Русский язык", "5", 9, "Самостоятельная"),
        Row("Информатика", "5", 10, "Ответ на уроке"),
        Row("История", "4", 11, "Ответ на уроке"),
        Row("Английский язык", "3", 12, "Домашняя работа"),
        Row("Математика", "5", 13, "Ответ на уроке"),
        Row("Литература", "5", 14, "Самостоятельная"),
        Row("Химия", "4", 15, "Домашняя работа"),
        Row("Биология", "4", 16, "Контрольная"),
        Row("География", "5", 17, "Домашняя работа"),
        Row("Информатика", "4", 18, "Самостоятельная"),
        Row("Физика", "3", 19, "Домашняя работа"),
        Row("Русский язык", "4", 20, "Контрольная"),
        Row("Математика", "5", 21, "Домашняя работа")
    )

    fun dtos(): List<MarkDto> = rows.mapIndexed { i, r ->
        MarkDto("demo-$i", r.subject, r.value, LocalDate.now().minusDays(r.daysAgo).toString(), r.type)
    }

    fun entities(): List<MarkEntity> = dtos().mapNotNull { MarkMapper.toEntity(it) }
}

object MarkMapper {
    fun toEntity(d: MarkDto): MarkEntity? {
        val v = d.value.trim().firstOrNull()?.digitToIntOrNull()?.takeIf { it in 2..5 } ?: return null
        val dateMs = try {
            LocalDate.parse(d.date.take(10)).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        } catch (e: Exception) {
            return null
        }
        return MarkEntity(d.id, d.subject.ifBlank { "—" }, v, dateMs, d.type)
    }
}
