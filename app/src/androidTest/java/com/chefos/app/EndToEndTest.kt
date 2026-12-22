package com.chefos.app

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Drives the real forms on a device, from the first account to the performance report. */
@RunWith(AndroidJUnit4::class)
class EndToEndTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private var stage = "launching application"

    private fun waitFor(text: String) {
        stage = "waiting for visible text: $text"
        try {
            compose.waitUntil(30_000) {
                compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (error: Exception) {
            throw AssertionError("E2E timed out while $stage", error)
        }
    }

    private fun tap(text: String) {
        stage = "tapping: $text"
        waitFor(text)
        val node = compose.onNodeWithText(text, substring = true)
        try {
            node.performClick()
        } catch (_: AssertionError) {
            node.performScrollTo().performClick()
        }
    }

    private fun type(label: String, value: String) {
        stage = "entering text in: $label"
        waitFor(label)
        compose.onNodeWithText(label).performTextInput(value)
    }

    private fun nav(name: String) {
        stage = "opening navigation: $name"
        compose.onNodeWithTag("nav_$name").performClick()
    }

    private fun save() {
        stage = "saving form"
        compose.waitUntil(30_000) {
            compose.onAllNodes(hasText("Simpan resep", substring = false)).fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodes(hasText("Simpan", substring = false)).fetchSemanticsNodes().isNotEmpty()
        }
        val recipeSave = compose.onAllNodes(hasText("Simpan resep", substring = false))
        if (recipeSave.fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText("Simpan resep", substring = false).performClick()
        } else {
            compose.onNodeWithText("Simpan", substring = false).performClick()
        }
        stage = "waiting for form to close after save"
        compose.waitUntil(30_000) {
            compose.onAllNodes(hasText("Simpan resep", substring = false)).fetchSemanticsNodes().isEmpty() &&
                compose.onAllNodes(hasText("Simpan", substring = false)).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test fun ingredientToProduction() {
        type("Nama", "Fany")
        type("PIN (6–8 digit)", "123456")
        type("Ulangi PIN", "123456")
        stage = "creating first admin account"
        compose.onNodeWithText("Buat akun admin").performScrollTo().performClick()
        waitFor("Ringkasan dapur")

        nav("Inventory")
        tap("+  Tambah bahan baku")
        type("Nama bahan", "Ayam")
        type("Harga beli (Rp)", "60000")
        save()
        waitFor("par 0 g")

        stage = "opening the stock tab"
        compose.onNode(hasText("Stok") and !hasTestTag("nav_Inventory")).performClick()
        tap("Stok awal")
        type("Jumlah (g)", "1000")
        save()
        waitFor("Tersedia 1.000 g")

        nav("Recipes")
        tap("+  Buat resep")
        type("Nama resep", "Ayam goreng")
        tap("Pilih…")
        tap("Ayam • g")
        type("Jumlah digunakan (g)", "200")
        compose.onNodeWithText("Tambah bahan").performScrollTo().performClick()
        save()
        waitFor("Total Rp")

        nav("Tasks")
        tap("Produksi")
        tap("+  Catat produksi")
        tap("Pilih…")
        tap("Ayam goreng")
        save()
        waitFor("Ayam goreng • 10 porsi")

        nav("Inventory")
        waitFor("Tersedia 800 g")

        nav("Reports")
        tap("Penjualan")
        tap("+  Catat penjualan")
        tap("Pilih…")
        tap("Ayam goreng")
        type("Porsi terjual", "10")
        type("Harga per porsi (Rp)", "30000")
        save()
        waitFor("Ayam goreng • 10 porsi")
        tap("Kinerja")
        waitFor("Food cost aktual: 4%")

        nav("Overview")
        tap("Keluar")
        type("PIN", "123456")
        tap("Masuk")
        waitFor("Ringkasan dapur")
    }
}
