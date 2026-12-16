package com.chefos.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.chefos.app.data.ChefDatabase
import com.chefos.app.ui.ChefOsApp
import com.chefos.app.ui.theme.ChefOSTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ingredientDao = ChefDatabase.getInstance(applicationContext).ingredientDao()
        setContent {
            ChefOSTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ChefOsApp(ingredientDao = ingredientDao)
                }
            }
        }
    }
}
