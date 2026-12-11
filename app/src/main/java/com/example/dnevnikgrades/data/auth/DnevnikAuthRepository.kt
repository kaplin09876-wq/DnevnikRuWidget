package com.example.dnevnikgrades.data.auth

sealed interface AuthResult {
    data class Success(val token: String) : AuthResult
    data class Failure(val error: DnevnikError) : AuthResult
}

/**
 * Изолированный слой авторизации. Реализацию можно подменить целиком
 * (см. AppGraph), не трогая остальное приложение.
 */
interface DnevnikAuthRepository {
    suspend fun login(login: String, password: String): AuthResult
    suspend fun submitTwoFactor(code: String): AuthResult
    suspend fun logout()
    fun hasToken(): Boolean
    fun currentToken(): String?
}
