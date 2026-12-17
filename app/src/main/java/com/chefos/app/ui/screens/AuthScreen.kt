package com.chefos.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chefos.app.data.AuthRepository
import com.chefos.app.data.KitchenRepository
import com.chefos.app.data.UserEntity
import com.chefos.app.domain.auth.Role
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** First start creates the admin account; afterwards everyone signs in with a PIN. */
@Composable
fun AuthScreen(repo: KitchenRepository, auth: AuthRepository, onSignedIn: (UserSession) -> Unit) {
    val flow = remember(repo) { repo.kitchen.observeUsers() }
    val loaded by flow.collectAsState(initial = null)
    if (loaded == null) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("CHEF OS", color = Champagne, fontSize = 12.sp, letterSpacing = 3.sp)
            Text("Memuat data dapur…", color = TextPrimary, fontSize = 20.sp)
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Champagne)
            Text("Menyiapkan akun dan data lokal.", color = TextMuted, fontSize = 12.sp)
        }
        return
    }
    val users = loaded.orEmpty()
    var name by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<UserEntity?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val active = users.filter { it.active }
    val account = selected ?: active.singleOrNull()

    fun submit(block: suspend () -> UserSession) {
        busy = true
        error = null
        scope.launch {
            try {
                onSignedIn(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = userMessage(e)
                pin = ""
                repeat = ""
            } finally {
                busy = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("CHEF OS", color = Champagne, fontSize = 12.sp, letterSpacing = 3.sp)
        if (users.isEmpty()) {
            Text("Akun admin pertama", color = TextPrimary, fontSize = 24.sp)
            Text("Catat PIN ini. PIN admin yang hilang tidak bisa dipulihkan.", color = TextMuted, fontSize = 12.sp)
            Field(name, { name = it }, "Nama")
            Field(pin, { pin = it }, "PIN (6–8 digit)", secret = true)
            Field(repeat, { repeat = it }, "Ulangi PIN", secret = true)
            PrimaryButton("Buat akun admin", enabled = !busy) {
                if (pin != repeat) error = "PIN tidak sama." else submit { auth.createFirstAdmin(name, pin) }
            }
        } else {
            Text("Selamat datang", color = TextPrimary, fontSize = 24.sp)
            Picker("Pengguna", active, account, { "${it.name} (${Role.valueOf(it.role).label})" }) { selected = it }
            Field(pin, { pin = it }, "PIN", secret = true)
            PrimaryButton("Masuk", enabled = !busy && account != null) {
                account?.let { user -> submit { auth.login(user.id, pin) } }
            }
        }
        error?.let { Text(it, color = Negative, fontSize = 12.sp) }
    }
}
