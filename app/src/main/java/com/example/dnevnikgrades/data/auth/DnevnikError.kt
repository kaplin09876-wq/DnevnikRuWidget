package com.example.dnevnikgrades.data.auth

/** Все ожидаемые ошибки работы с «Дневник.ру». Приложение не должно падать ни на одной из них. */
sealed class DnevnikError(message: String) : Exception(message) {
    object InvalidCredentials : DnevnikError("Неверный логин или пароль")
    object TokenExpired : DnevnikError("Сессия истекла, войдите снова")
    object NotLoggedIn : DnevnikError("Требуется вход")
    data class CaptchaRequired(val url: String? = null) : DnevnikError("Сайт требует ввод капчи")
    object TwoFactorRequired : DnevnikError("Требуется код подтверждения (2FA)")
    object HtmlInsteadOfJson : DnevnikError("Сервер вернул веб-страницу вместо данных (изменился API или включена защита)")
    object Timeout : DnevnikError("Сервер не отвечает (таймаут)")
    object Network : DnevnikError("Нет соединения с сетью")
    object EmptyResponse : DnevnikError("Сервер вернул пустой ответ")
    data class Unknown(val details: String) : DnevnikError("Ошибка: $details")
}

enum class ErrorAction { RETRY, OPEN_SITE, ENTER_CAPTCHA, ENTER_2FA, RELOGIN }

data class UiError(val text: String, val actions: List<ErrorAction>)

/** Понятный текст + предлагаемые действия для UI. */
fun DnevnikError.toUi(): UiError = when (this) {
    is DnevnikError.InvalidCredentials -> UiError("Неверный логин или пароль. Проверьте данные и попробуйте снова.", listOf(ErrorAction.RETRY))
    is DnevnikError.TokenExpired -> UiError("Сессия истекла. Войдите снова.", listOf(ErrorAction.RELOGIN))
    is DnevnikError.NotLoggedIn -> UiError("Вы не вошли в аккаунт.", listOf(ErrorAction.RELOGIN))
    is DnevnikError.CaptchaRequired -> UiError("Сайт просит ввести капчу. Откройте сайт, пройдите проверку и повторите.", listOf(ErrorAction.ENTER_CAPTCHA, ErrorAction.OPEN_SITE, ErrorAction.RETRY))
    is DnevnikError.TwoFactorRequired -> UiError("Введите код подтверждения (2FA).", listOf(ErrorAction.ENTER_2FA))
    is DnevnikError.HtmlInsteadOfJson -> UiError("Сайт вернул страницу вместо данных. Возможно, он изменился или включил защиту.", listOf(ErrorAction.OPEN_SITE, ErrorAction.RETRY))
    is DnevnikError.Timeout -> UiError("Сервер долго не отвечает.", listOf(ErrorAction.RETRY))
    is DnevnikError.Network -> UiError("Нет интернета.", listOf(ErrorAction.RETRY))
    is DnevnikError.EmptyResponse -> UiError("Сервер вернул пустой ответ.", listOf(ErrorAction.RETRY, ErrorAction.OPEN_SITE))
    is DnevnikError.Unknown -> UiError(message ?: "Неизвестная ошибка", listOf(ErrorAction.RETRY, ErrorAction.OPEN_SITE))
}
