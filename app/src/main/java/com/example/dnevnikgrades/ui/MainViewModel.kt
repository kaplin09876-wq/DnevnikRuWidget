package com.example.dnevnikgrades.ui

import android.app.Application
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dnevnikgrades.data.AppGraph
import com.example.dnevnikgrades.data.SyncResult
import com.example.dnevnikgrades.data.auth.AuthResult
import com.example.dnevnikgrades.data.auth.DnevnikError
import com.example.dnevnikgrades.data.auth.UiError
import com.example.dnevnikgrades.data.auth.toUi
import com.example.dnevnikgrades.data.db.MarkEntity
import com.example.dnevnikgrades.data.db.SyncMetaEntity
import com.example.dnevnikgrades.data.net.ErrorMapper
import com.example.dnevnikgrades.widget.GradesWidget
import com.example.dnevnikgrades.work.SyncScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUi(
    val busy: Boolean = false,
    val error: UiError? = null,
    val needCode: Boolean = false
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val g = AppGraph.get(app)

    val loggedIn = MutableStateFlow(g.authRepository.hasToken())
    val loginUi = MutableStateFlow(LoginUi())
    val syncing = MutableStateFlow(false)
    val syncError = MutableStateFlow<UiError?>(null)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events

    val marks: StateFlow<List<MarkEntity>> =
        g.marksRepository.observeMarks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val meta: StateFlow<SyncMetaEntity?> =
        g.marksRepository.observeMeta().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun login(login: String, password: String) {
        if (login.isBlank() || password.isBlank()) {
            _events.tryEmit("Введите логин и пароль")
            return
        }
        viewModelScope.launch {
            loginUi.update { it.copy(busy = true, error = null) }
            val result = try {
                g.authRepository.login(login.trim(), password)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                AuthResult.Failure(ErrorMapper.map(e))
            }
            handleAuth(result)
        }
    }

    fun submitCode(code: String) {
        viewModelScope.launch {
            loginUi.update { it.copy(busy = true, error = null) }
            val result = try {
                g.authRepository.submitTwoFactor(code.trim())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                AuthResult.Failure(ErrorMapper.map(e))
            }
            handleAuth(result)
        }
    }

    private suspend fun handleAuth(result: AuthResult) {
        when (result) {
            is AuthResult.Success -> {
                loginUi.value = LoginUi()
                loggedIn.value = true
                syncError.value = null
                runCatching { GradesWidget().updateAll(getApplication()) }
                runCatching { SyncScheduler.refreshSchedule(getApplication()) }
                syncManual()
            }
            is AuthResult.Failure -> {
                val err = result.error
                if (err is DnevnikError.InvalidCredentials) {
                    _events.tryEmit("Ошибка авторизации, проверьте логин/пароль")
                }
                loginUi.value = LoginUi(
                    busy = false,
                    error = err.toUi(),
                    needCode = err is DnevnikError.TwoFactorRequired
                )
            }
        }
    }

    fun syncManual() {
        if (syncing.value) return
        viewModelScope.launch {
            syncing.value = true
            val res = g.marksRepository.sync()
            syncing.value = false
            when (res) {
                is SyncResult.Success -> syncError.value = null
                is SyncResult.Failure -> {
                    syncError.value = res.error.toUi()
                    if (res.error is DnevnikError.TokenExpired || res.error is DnevnikError.NotLoggedIn) {
                        loggedIn.value = false
                    }
                }
            }
            runCatching { GradesWidget().updateAll(getApplication()) }
        }
    }

    fun logout() {
        viewModelScope.launch {
            g.authRepository.logout()
            loggedIn.value = false
            loginUi.value = LoginUi()
            runCatching { GradesWidget().updateAll(getApplication()) }
        }
    }

    fun dismissLoginError() {
        loginUi.update { it.copy(error = null) }
    }
}
