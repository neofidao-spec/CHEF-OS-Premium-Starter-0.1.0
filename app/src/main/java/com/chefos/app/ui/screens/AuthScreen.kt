package com.chefos.app.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chefos.app.data.AuthRepository
import com.chefos.app.data.KitchenRepository
import com.chefos.app.data.UserEntity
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
            Text("CHEF OS", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, letterSpacing = 3.sp)
            Text("Memuat data dapur…", color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp)
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
            Text("Menyiapkan akun dan data lokal.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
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
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("CHEF OS", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, letterSpacing = 3.sp)
            Text("Dapur rapi, kerja lebih ringan.", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall)
            Text("Resep, stok, dan tugas dapur dalam satu aplikasi.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (users.isEmpty()) {
                    Text("Siapkan akun pemilik", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge)
                    Text("Hanya sekali, oleh pemilik atau kepala dapur. Akun ini menjadi Admin; staf tidak mendaftar di sini. Catat PIN-nya karena tidak bisa dipulihkan.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Field(name, { name = it }, "Nama")
                    Field(pin, { pin = it }, "PIN (6–8 digit)", secret = true)
                    Field(repeat, { repeat = it }, "Ulangi PIN", secret = true)
                    PrimaryButton("Buat akun pemilik", enabled = !busy, icon = null) {
                        if (pin != repeat) error = "PIN tidak sama." else submit { auth.createFirstAdmin(name, pin) }
                    }
                } else {
                    Text("Selamat datang", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge)
                    Picker("Pengguna", active, account, { it.name }) { selected = it }
                    Field(pin, { pin = it }, "PIN", secret = true)
                    PrimaryButton("Masuk", enabled = !busy && account != null, icon = null) {
                        account?.let { user -> submit { auth.login(user.id, pin) } }
                    }
                    FormNote("Belum punya akun atau lupa PIN? Minta Admin dapur.")
                }
                error?.let { Text(it, color = Negative, fontSize = 12.sp) }
            }
        }
        Text("Data dapur disimpan secara lokal di perangkat ini.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
    }
}
