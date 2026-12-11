package com.example.dnevnikgrades.data

import android.content.Context
import androidx.room.Room
import com.example.dnevnikgrades.data.auth.DemoAwareAuthRepository
import com.example.dnevnikgrades.data.auth.DnevnikAuthRepository
import com.example.dnevnikgrades.data.auth.TokenStore
import com.example.dnevnikgrades.data.auth.UnofficialDnevnikAuthRepository
import com.example.dnevnikgrades.data.db.AppDatabase
import com.example.dnevnikgrades.data.net.DemoMarksSource
import com.example.dnevnikgrades.data.net.NetworkFactory
import com.example.dnevnikgrades.data.net.UnofficialMarksSource
import com.example.dnevnikgrades.data.settings.WidgetSettingsRepository
import kotlinx.serialization.json.Json

/** Простейший service locator (без Hilt, чтобы сборка была максимально простой). */
class AppGraph private constructor(context: Context) {
    private val appContext = context.applicationContext

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }
    val tokenStore = TokenStore(appContext)
    private val db = Room.databaseBuilder(appContext, AppDatabase::class.java, "dnevnik.db")
        .fallbackToDestructiveMigration()
        .build()
    private val api = NetworkFactory.createApi(json)

    val widgetSettings = WidgetSettingsRepository(appContext, json)

    // Чтобы подменить реализацию авторизации — замените UnofficialDnevnikAuthRepository здесь.
    val authRepository: DnevnikAuthRepository =
        DemoAwareAuthRepository(UnofficialDnevnikAuthRepository(api, json, tokenStore), tokenStore)

    val marksRepository = MarksRepository(
        db.marksDao(), tokenStore, UnofficialMarksSource(api, json), DemoMarksSource()
    )

    companion object {
        @Volatile
        private var instance: AppGraph? = null

        fun get(context: Context): AppGraph =
            instance ?: synchronized(this) {
                instance ?: AppGraph(context).also { instance = it }
            }
    }
}
