package com.example.dnevnikgrades.data.auth

import com.example.dnevnikgrades.data.net.DnevnikApi
import com.example.dnevnikgrades.data.net.ErrorMapper
import com.example.dnevnikgrades.data.net.LoginRequestDto
import com.example.dnevnikgrades.data.net.LoginResponseDto
import com.example.dnevnikgrades.data.net.ResponseGuard
import com.example.dnevnikgrades.data.net.TwoFactorRequestDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

/**
 * TODO: adapter for unofficial Dnevnik API
 *
 * Это ЗАГЛУШКА: адреса/поля/формат ответа ниже выдуманы. Логика обработки ошибок (401, HTML, капча,
 * 2FA, таймаут, пустой ответ) рабочая — подгоните только вызовы api.* и DTO под реальный сайт.
 */
class UnofficialDnevnikAuthRepository(
    private val api: DnevnikApi,
    private val json: Json,
    private val tokenStore: TokenStore
) : DnevnikAuthRepository {

    private var pendingTwoFactorId: String? = null

    private suspend fun guarded(block: suspend () -> AuthResult): AuthResult = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            AuthResult.Failure(ErrorMapper.map(e))
        }
    }

    override suspend fun login(login: String, password: String): AuthResult = guarded {
        val resp = api.login(LoginRequestDto(login, password))
        val body = ResponseGuard.requireJson(resp, DnevnikError.InvalidCredentials)
        val dto = json.decodeFromString<LoginResponseDto>(body)
        when {
            dto.captchaRequired == true -> AuthResult.Failure(DnevnikError.CaptchaRequired(dto.captchaUrl))
            dto.twoFactorRequired == true -> {
                pendingTwoFactorId = dto.twoFactorId
                AuthResult.Failure(DnevnikError.TwoFactorRequired)
            }
            dto.token.isNullOrBlank() -> AuthResult.Failure(DnevnikError.InvalidCredentials)
            else -> {
                tokenStore.save(dto.token)
                AuthResult.Success(dto.token)
            }
        }
    }

    override suspend fun submitTwoFactor(code: String): AuthResult = guarded {
        val resp = api.twoFactor(TwoFactorRequestDto(pendingTwoFactorId, code))
        val body = ResponseGuard.requireJson(resp, DnevnikError.InvalidCredentials)
        val dto = json.decodeFromString<LoginResponseDto>(body)
        if (dto.token.isNullOrBlank()) {
            AuthResult.Failure(DnevnikError.Unknown("неверный код подтверждения"))
        } else {
            tokenStore.save(dto.token)
            AuthResult.Success(dto.token)
        }
    }

    override suspend fun logout() {
        tokenStore.clear()
        pendingTwoFactorId = null
    }

    override fun hasToken(): Boolean = tokenStore.hasToken()
    override fun currentToken(): String? = tokenStore.get()
}

/** Обёртка: логин demo/demo включает демо-режим с вымышленными оценками. Остальное — в реальную реализацию. */
class DemoAwareAuthRepository(
    private val real: DnevnikAuthRepository,
    private val tokenStore: TokenStore
) : DnevnikAuthRepository by real {
    override suspend fun login(login: String, password: String): AuthResult {
        if (login == "demo" && password == "demo") {
            tokenStore.save(TokenStore.DEMO_TOKEN)
            return AuthResult.Success(TokenStore.DEMO_TOKEN)
        }
        return real.login(login, password)
    }
}
