package com.chefos.app

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
        see("Ringkasan dapur")
        nav("Recipes")
        see("Biaya teoretis memakai harga bahan terbaru")
        nav("Inventory")
        see("Bahan baku")
        // The bottom bar also says "Stok", so pick the section tab.
        compose.onNode(hasText("Stok") and !hasTestTag("nav_Inventory")).performClick()
        see("＋ Lokasi baru")
        tap("Pembelian")
        see("0 pesanan menunggu barang")
        nav("Tasks")
        see("0 tugas belum selesai")
        tap("Produksi")
        see("Catat produksi")
        tap("Keamanan")
        see("Pemeriksaan")
        tap("Terbuang")
        see("Catat bahan terbuang")
        nav("Reports")
        see("Periode 30 hari terakhir • data aktual di perangkat ini")
        tap("Penjualan")
        see("Untuk hitung pendapatan. Stok berkurang lewat menu Produksi")
        tap("Kinerja")
        compose.onNodeWithText("30 hari terakhir", substring = true).assertExists()

    }
}
