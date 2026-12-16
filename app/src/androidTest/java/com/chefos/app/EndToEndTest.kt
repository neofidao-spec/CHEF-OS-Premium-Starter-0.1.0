package com.chefos.app

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Drives the real forms on a device: ingredient, stock, recipe, then production. */
@RunWith(AndroidJUnit4::class)
class EndToEndTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun waitFor(text: String) = compose.waitUntil(15_000) {
        compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tap(text: String) {
        waitFor(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun type(label: String, value: String) {
        waitFor(label)
        compose.onNodeWithText(label).performTextInput(value)
    }

    private fun nav(name: String) = compose.onNodeWithTag("nav_$name").performClick()

    private fun save() {
        tap("Simpan")
        compose.waitUntil(15_000) { compose.onAllNodes(hasText("Simpan")).fetchSemanticsNodes().isEmpty() }
    }

    @Test fun ingredientToProduction() {
        tap("⚠ Isi nama petugas untuk mulai mencatat")
        type("Nama", "Fany")
        save()

        nav("Inventory")
        tap("+  Tambah bahan baku")
        type("Nama bahan", "Ayam")
        type("Harga beli (Rp)", "60000")
        save()
        waitFor("par 0 g")

        tap("Stok")
        tap("Stok awal")
        type("Jumlah (g)", "1000")
        save()
        waitFor("Tersedia 1.000 g")

        nav("Recipes")
        tap("+  Buat resep")
        type("Nama resep", "Ayam goreng")
        tap("Pilih…")
        tap("Ayam (g)")
        type("Jumlah bersih (g)", "200")
        compose.onNodeWithText("Tambah ke resep").performScrollTo().performClick()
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
        waitFor("Ringkasan")
    }
}
