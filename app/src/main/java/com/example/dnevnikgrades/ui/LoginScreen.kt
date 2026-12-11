package com.example.dnevnikgrades.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.dnevnikgrades.data.auth.ErrorAction

@Composable
fun LoginScreen(vm: MainViewModel) {
    val ui by vm.loginUi.collectAsState()
    val ctx = LocalContext.current
    var login by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var showCaptcha by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Дневник.ру", style = MaterialTheme.typography.headlineMedium)
        Text("Войдите, чтобы виджет показывал ваши оценки", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = login, onValueChange = { login = it }, label = { Text("Логин") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = pass, onValueChange = { pass = it }, label = { Text("Пароль") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        Button(onClick = { vm.login(login, pass) }, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) {
            if (ui.busy) CircularProgressIndicator(modifier = Modifier.height(18.dp)) else Text("Войти")
        }
        TextButton(
            onClick = { vm.login("demo", "demo") },
            enabled = !ui.busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Демо-режим (проверить виджет без входа)") }

        val err = ui.error
        if (err != null) {
            Spacer(Modifier.height(12.dp))
            Text(err.text, color = MaterialTheme.colorScheme.error)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                err.actions.forEach { a ->
                    when (a) {
                        ErrorAction.RETRY -> OutlinedButton(onClick = { vm.login(login, pass) }) { Text("Повторить") }
                        ErrorAction.OPEN_SITE -> OutlinedButton(onClick = { openSite(ctx) }) { Text("Открыть сайт") }
                        ErrorAction.ENTER_CAPTCHA -> OutlinedButton(onClick = { showCaptcha = true }) { Text("Ввести капчу") }
                        ErrorAction.ENTER_2FA, ErrorAction.RELOGIN -> {}
                    }
                }
            }
        }

        if (ui.needCode) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = code, onValueChange = { code = it }, label = { Text("Код подтверждения") },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = { vm.submitCode(code) }, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) {
                Text("Отправить код")
            }
        }
    }

    if (showCaptcha) {
        AlertDialog(
            onDismissRequest = { showCaptcha = false },
            confirmButton = { TextButton(onClick = { showCaptcha = false }) { Text("Понятно") } },
            dismissButton = { TextButton(onClick = { openSite(ctx); showCaptcha = false }) { Text("Открыть сайт") } },
            title = { Text("Капча") },
            text = {
                // TODO: показать картинку капчи и поле ввода, когда появится реальный адаптер.
                Text("Ввод капчи прямо в приложении пока не поддерживается (заглушка). Откройте сайт в браузере, пройдите проверку и повторите вход.")
            }
        )
    }
}
