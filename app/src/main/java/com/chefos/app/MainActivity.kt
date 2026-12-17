package com.chefos.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.chefos.app.data.BackupManager
import com.chefos.app.data.ChefDatabase
import com.chefos.app.data.KitchenRepository
import com.chefos.app.ui.ChefOsApp
import com.chefos.app.ui.theme.ChefOSTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = ChefDatabase.getInstance(applicationContext)
        val preferences = getSharedPreferences("chef-os", Context.MODE_PRIVATE)
        val repository = KitchenRepository(database, { preferences.getString("actor", "").orEmpty() })
        val backup = BackupManager(database)
        setContent {
            ChefOSTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ChefOsApp(
                        repo = repository,
                        backup = backup,
                        initialActor = preferences.getString("actor", "").orEmpty(),
                        saveActor = { preferences.edit().putString("actor", it).apply() }
                    )
                }
            }
        }
    }
}
