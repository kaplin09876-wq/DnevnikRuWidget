package com.example.dnevnikgrades.data.net

import kotlinx.serialization.Serializable

// TODO: adapter for unofficial Dnevnik API — подгоните DTO под реальный формат ответов.

@Serializable
data class LoginRequestDto(val login: String, val password: String)

@Serializable
data class LoginResponseDto(
    val token: String? = null,
    val captchaRequired: Boolean? = null,
    val captchaUrl: String? = null,
    val twoFactorRequired: Boolean? = null,
    val twoFactorId: String? = null
)

@Serializable
data class TwoFactorRequestDto(val twoFactorId: String? = null, val code: String)

@Serializable
data class MarksResponseDto(val marks: List<MarkDto> = emptyList())

@Serializable
data class MarkDto(
    val id: String,
    val subject: String,
    /** "5", "4", "3", "2" (допускаются "5+", "4-" — берётся первая цифра) */
    val value: String,
    /** ISO: yyyy-MM-dd (или yyyy-MM-ddTHH:mm...) */
    val date: String,
    val type: String = "Оценка"
)
