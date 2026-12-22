package com.chefos.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.chefos.app.data.AuthRepository
import com.chefos.app.data.BackupManager
import com.chefos.app.data.ChefDatabase
import com.chefos.app.data.KitchenRepository
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.ui.ChefOsApp
import com.chefos.app.ui.screens.AuthScreen
import com.chefos.app.ui.theme.ChefOSTheme

/** Survives rotation but not process death, so a restarted app asks for the PIN again. */
class SessionViewModel : ViewModel() {
    var user by mutableStateOf<UserSession?>(null)
    /** Last screen, restored after a configuration change; reset to Overview on sign-out. */
    var route by mutableStateOf("Overview")
}

class MainActivity : ComponentActivity() {
    val session: SessionViewModel by viewModels()
    val database: ChefDatabase by lazy { ChefDatabase.getInstance(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is always dark: light system-bar icons on a transparent bar, on every Android version.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        val repository = KitchenRepository(database, { session.user })
        val auth = AuthRepository(database, { session.user })
        val backup = BackupManager(database) { session.user }
        setContent {
            ChefOSTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val user = session.user
                    if (user == null) {
                        AuthScreen(repository, auth) { session.user = it }
                    } else {
                        ChefOsApp(repository, auth, backup, user, initialRoute = session.route, onOpen = { route -> session.route = route }, onLogout = { session.user = null; session.route = "Overview" })
                    }
                }
            }
        }
    }
}
