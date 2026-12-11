package com.example.dnevnikgrades.data.net

import com.example.dnevnikgrades.data.auth.DnevnikError
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody
import retrofit2.Response
import java.io.InterruptedIOException
import java.net.SocketTimeoutException

object ResponseGuard {
    /**
     * Проверяет ответ и возвращает тело как текст JSON.
     * Бросает DnevnikError для: 401, HTML вместо JSON, капчи, пустого ответа, прочих HTTP-ошибок.
     */
    fun requireJson(resp: Response<ResponseBody>, onUnauthorized: DnevnikError): String {
        val raw = (if (resp.isSuccessful) resp.body()?.string() else resp.errorBody()?.string()).orEmpty()
        val code = resp.code()
        if (code == 401) throw onUnauthorized
        val contentType = resp.headers()["Content-Type"].orEmpty()
        val looksHtml = contentType.contains("html", ignoreCase = true) || raw.trimStart().startsWith("<")
        if (looksHtml) {
            throw if (raw.contains("captcha", ignoreCase = true)) DnevnikError.CaptchaRequired() else DnevnikError.HtmlInsteadOfJson
        }
        if (code == 403 && raw.contains("captcha", ignoreCase = true)) throw DnevnikError.CaptchaRequired()
        if (code == 429) throw DnevnikError.Unknown("слишком много запросов, повторите позже")
        if (!resp.isSuccessful) throw DnevnikError.Unknown("HTTP $code")
        if (raw.isBlank()) throw DnevnikError.EmptyResponse
        return raw
    }
}

object ErrorMapper {
    fun map(t: Throwable): DnevnikError = when (t) {
        is DnevnikError -> t
        is SocketTimeoutException, is InterruptedIOException -> DnevnikError.Timeout
        is java.io.IOException -> DnevnikError.Network
        is SerializationException -> DnevnikError.Unknown("не удалось разобрать ответ сервера")
        else -> DnevnikError.Unknown(t.message ?: t.javaClass.simpleName)
    }
}
