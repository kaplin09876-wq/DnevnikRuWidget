package com.example.dnevnikgrades.data.net

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * TODO: adapter for unofficial Dnevnik API.
 * Пути ниже — заглушки. Возвращаем сырой ResponseBody, чтобы самим отличить JSON от HTML/пустого ответа.
 */
interface DnevnikApi {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): Response<ResponseBody>

    @POST("auth/2fa")
    suspend fun twoFactor(@Body body: TwoFactorRequestDto): Response<ResponseBody>

    @GET("marks")
    suspend fun marks(@Header("Access-Token") token: String): Response<ResponseBody>
}
