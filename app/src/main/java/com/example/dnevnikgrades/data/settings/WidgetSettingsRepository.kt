package com.example.dnevnikgrades.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.widgetDataStore: DataStore<Preferences> by preferencesDataStore(name = "widget_settings")

/** Ключи: widget_<appWidgetId>_settings (JSON всех полей) и widget_<appWidgetId>_revealedUntil. */
class WidgetSettingsRepository(context: Context, private val json: Json) {
    private val ds = context.applicationContext.widgetDataStore

    private fun settingsKey(id: Int) = stringPreferencesKey("widget_${id}_settings")
    private fun revealKey(id: Int) = longPreferencesKey("widget_${id}_revealedUntil")
    private val presetsKey = stringPreferencesKey("presets_json")

    private fun decode(raw: String?): WidgetSettings =
        if (raw == null) WidgetSettings()
        else runCatching { json.decodeFromString<WidgetSettings>(raw) }.getOrDefault(WidgetSettings())

    suspend fun get(id: Int): WidgetSettings = decode(ds.data.first()[settingsKey(id)])

    fun observe(id: Int): Flow<WidgetSettings> = ds.data.map { decode(it[settingsKey(id)]) }

    suspend fun save(id: Int, s: WidgetSettings) {
        ds.edit { it[settingsKey(id)] = json.encodeToString(s) }
    }

    suspend fun delete(id: Int) {
        ds.edit {
            it.remove(settingsKey(id))
            it.remove(revealKey(id))
        }
    }

    suspend fun getRevealedUntil(id: Int): Long = ds.data.first()[revealKey(id)] ?: 0L

    suspend fun setRevealedUntil(id: Int, t: Long) {
        ds.edit { it[revealKey(id)] = t }
    }

    // ---- пользовательские пресеты ----
    suspend fun presets(): Map<String, WidgetSettings> {
        val raw = ds.data.first()[presetsKey] ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, WidgetSettings>>(raw) }.getOrDefault(emptyMap())
    }

    suspend fun savePreset(name: String, s: WidgetSettings) {
        val map = presets().toMutableMap()
        map[name] = s
        ds.edit { it[presetsKey] = json.encodeToString<Map<String, WidgetSettings>>(map) }
    }

    suspend fun deletePreset(name: String) {
        val map = presets().toMutableMap()
        map.remove(name)
        ds.edit { it[presetsKey] = json.encodeToString<Map<String, WidgetSettings>>(map) }
    }
}
