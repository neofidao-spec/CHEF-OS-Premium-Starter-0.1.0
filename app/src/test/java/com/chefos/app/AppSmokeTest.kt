package com.chefos.app

import android.app.Application
import androidx.room.Room
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.chefos.app.data.ChefDatabase
import com.chefos.app.data.UserEntity
import com.chefos.app.domain.auth.Role
import com.chefos.app.domain.auth.UserSession
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Uses framework SQLite only in Robolectric; device builds always use SQLCipher. */
class TestChefApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ChefDatabase.testDatabaseFactory = { context ->
            ChefDatabase.configure(
                Room.databaseBuilder(context, ChefDatabase::class.java, "chef-os-robolectric.db")
            ).build()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(application = TestChefApplication::class, sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Forms are covered on an emulator (EndToEndTest): under Robolectric a Material 3 dialog
// that contains a text field never reports idle.
class AppSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun everySectionOpens() {
        fun see(text: String) = compose.onNodeWithText(text).assertExists()
        fun tap(text: String) = compose.onNodeWithText(text).performClick()
        fun nav(name: String) = compose.onNodeWithTag("nav_$name").performClick()

        runBlocking {
            compose.activity.database.kitchenDao().insertUser(UserEntity(
                id = 1, name = "Tes", role = Role.ADMIN.name, pinSalt = "test", pinHash = "test",
                active = true, failedAttempts = 0, lockedUntilEpochMillis = 0
            ))
        }
        compose.runOnUiThread { compose.activity.session.user = UserSession(1, "Tes", Role.ADMIN) }
        see("Ringkasan dapur")
        nav("Recipes")
        see("COSTING")
        nav("Inventory")
        see("MASTER DATA")
        // The bottom bar also says "Stok", so pick the section tab.
        compose.onNode(hasText("Stok") and !hasTestTag("nav_Inventory")).performClick()
        see("INVENTORY")
        tap("Pembelian")
        see("PEMBELIAN")
        nav("Tasks")
        see("TEAM OPERASIONAL")
        tap("Produksi")
        see("PRODUKSI")
        tap("Safety")
        see("KEAMANAN MAKANAN")
        tap("Waste")
        see("LOSS")
        nav("Reports")
        see("REPORTS")
        tap("Penjualan")
        see("PENJUALAN")
        tap("Kinerja")
        see("KINERJA")

    }
}
