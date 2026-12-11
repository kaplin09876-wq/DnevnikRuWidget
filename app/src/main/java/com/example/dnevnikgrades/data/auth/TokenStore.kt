package com.example.dnevnikgrades.data.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Токен хранится только в EncryptedSharedPreferences. Пароль не сохраняется нигде. */
class TokenStore(private val context: Context) {
    private val prefs: SharedPreferences? by lazy { create() }

    private fun open(): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            context,
            FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private fun create(): SharedPreferences? = try {
        open()
    } catch (e: Exception) {
        // Бывает на некоторых прошивках после восстановления/смены ключей Keystore: пересоздаём файл.
        try {
            context.deleteSharedPreferences(FILE)
            open()
        } catch (e2: Exception) {
            null
        }
    }

    fun save(token: String) {
        prefs?.edit()?.putString(KEY_TOKEN, token)?.apply()
    }

    fun get(): String? = try {
        prefs?.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        null
    }

    fun clear() {
        prefs?.edit()?.remove(KEY_TOKEN)?.apply()
    }

    fun hasToken(): Boolean = get() != null

    companion object {
        private const val FILE = "dnevnik_secure_prefs"
        private const val KEY_TOKEN = "access_token"
        const val DEMO_TOKEN = "demo-token"
    }
}
