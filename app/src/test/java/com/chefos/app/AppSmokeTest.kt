package com.chefos.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.chefos.app.domain.auth.Role
import com.chefos.app.domain.auth.UserSession
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Forms are covered on an emulator (EndToEndTest): under Robolectric a Material 3 dialog
// that contains a text field never reports idle.
class AppSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun everySectionOpens() {
        fun see(text: String) = compose.onNodeWithText(text).assertExists()
        fun tap(text: String) = compose.onNodeWithText(text).performClick()
        fun nav(name: String) = compose.onNodeWithTag("nav_$name").performClick()

        compose.runOnUiThread { compose.activity.session.user = UserSession(1, "Tes", Role.ADMIN) }
        see("Selamat datang, Tes")
        nav("Recipes")
        see("COSTING")
        nav("Inventory")
        see("MASTER DATA")
        compose.onAllNodesWithText("Stok").onFirst().performClick()
        see("INVENTORY")
        tap("Pembelian")
        see("PURCHASING")
        nav("Tasks")
        see("TEAM")
        tap("Produksi")
        see("PRODUCTION")
        tap("Safety")
        see("FOOD SAFETY")
        tap("Waste")
        see("LOSS")
        nav("Reports")
        see("Ringkasan")
        tap("Penjualan")
        see("REVENUE")
        tap("Kinerja")
        see("ANALYTICS")
    }
}
