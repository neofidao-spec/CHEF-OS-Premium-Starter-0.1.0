package com.chefos.app

import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.chefos.app.data.AuthRepository
import com.chefos.app.data.BackupManager
import com.chefos.app.data.ChefDatabase
import com.chefos.app.data.KitchenRepository
import com.chefos.app.data.OrderLineDraft
import com.chefos.app.data.RecipeLineDraft
import com.chefos.app.domain.auth.Role
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.domain.ingredients.IngredientDraft
import com.chefos.app.ui.ChefOsApp
import com.chefos.app.ui.screens.AuthScreen
import com.chefos.app.ui.theme.ChefOSTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Renders every screen with sample data and saves device screenshots for visual review.
 * It uses its own in-memory database, so it never touches the data of other tests.
 */
@RunWith(AndroidJUnit4::class)
class ScreenshotTour {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private var shots = 0

    private fun shell(command: String) {
        ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
            .use { it.readBytes() }
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        Thread.sleep(600)
        shots += 1
        shell("screencap -p $DIRECTORY/%02d_%s.png".format(shots, name))
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()
    private fun tapTab(text: String) = compose.onNodeWithTag("tab_$text").performClick()
    private fun nav(name: String) = compose.onNodeWithTag("nav_$name").performClick()
    private fun tab(text: String) = compose.onNode(hasText(text) and !hasTestTag("nav_Inventory")).performClick()
    private fun scroll() {
        val list = compose.onNodeWithTag("screen_list")
        // Scroll near the bottom when the list is long enough; fall back to a gesture
        // on short lists so the screenshots still show the lower part of the content.
        try {
            list.performScrollToIndex(24)
        } catch (_: Exception) {
            compose.onRoot().performTouchInput { swipeUp(startY = 0.7f, endY = 0.15f) }
        }
    }

    private fun dialog(name: String, opener: String) {
        tap(opener)
        shot(name)
        tap("Batal")
    }

    @Test fun captureEveryScreen() {
        shell("rm -rf $DIRECTORY")
        shell("mkdir -p $DIRECTORY")
        val context = instrumentation.targetContext
        val db = ChefDatabase.configure(Room.inMemoryDatabaseBuilder(context, ChefDatabase::class.java)).build()
        var user: UserSession? = null
        val repo = KitchenRepository(db, { user })
        val auth = AuthRepository(db, { user })
        val backup = BackupManager(db) { user }
        var signedIn by mutableStateOf(false)

        compose.setContent {
            ChefOSTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val session = user
                    if (!signedIn || session == null) AuthScreen(repo, auth) {}
                    else ChefOsApp(repo, auth, backup, session, onLogout = {}, onOpen = {})
                }
            }
        }
        shot("setup")
        user = runBlocking { auth.createFirstAdmin("Fany", "123456") }
        shot("login")
        runBlocking { seed(repo, auth) }
        signedIn = true

        shot("overview")
        scroll()
        shot("overview_more")
        nav("Recipes")
        shot("recipes")
        tap("Buat resep")
        shot("recipe_form")
        tap("Pilih bahan")
        shot("recipe_choose")
        compose.onNodeWithTag("choose_Ayam fillet").performClick()
        compose.onNodeWithTag("choose_Minyak goreng").performClick()
        tap("Pakai (2)")
        shot("recipe_filled")
        compose.onNodeWithContentDescription("Tutup").performClick()
        tap("Buang")
        nav("Inventory")
        shot("ingredients")
        dialog("ingredient_form", "Tambah bahan baku")
        tapTab("Stok")
        shot("stock")
        scroll()
        shot("stock_more")
        tapTab("Pembelian")
        shot("purchasing")
        dialog("order_form", "Buat purchase order")
        nav("Tasks")
        shot("tasks")
        dialog("task_form", "Tambah tugas")
        tapTab("Produksi")
        shot("production")
        tapTab("Keamanan")
        shot("safety")
        dialog("safety_form", "Catat pemeriksaan")
        tapTab("Waste")
        shot("waste")
        tapTab("Tim")
        shot("team")
        nav("Reports")
        shot("reports")
        scroll()
        shot("reports_more")
        tapTab("Penjualan")
        shot("sales")
        tapTab("Kinerja")
        shot("performance")
        scroll()
        shot("performance_more")
        db.close()
    }

    private suspend fun seed(repo: KitchenRepository, auth: AuthRepository) {
        val today = repo.today()
        listOf(
            IngredientDraft("Ayam fillet", "Meat & Poultry", "kg", "g", 65_000, 1000.0, 5_000.0),
            IngredientDraft("Beras premium", "Dry Goods", "kg", "g", 16_000, 1000.0, 10_000.0),
            IngredientDraft("Minyak goreng", "Dry Goods", "L", "ml", 19_000, 1000.0, 3_000.0),
            IngredientDraft("Cabai merah", "Vegetables", "kg", "g", 55_000, 1000.0, 1_000.0),
            IngredientDraft("Susu segar", "Dairy", "L", "ml", 21_000, 1000.0, 2_000.0)
        ).forEach { repo.saveIngredient(0, it) }
        val ids = repo.ingredients.observeAll().first().associate { it.name to it.id }
        val ayam = ids.getValue("Ayam fillet")
        val beras = ids.getValue("Beras premium")
        val minyak = ids.getValue("Minyak goreng")
        val cabai = ids.getValue("Cabai merah")
        val susu = ids.getValue("Susu segar")
        repo.addLocation("Chiller 1")
        repo.addOpeningStock(ayam, 8_000.0, today + 3)
        repo.addOpeningStock(beras, 500_000.0, null)
        repo.addOpeningStock(minyak, 2_000.0, null)
        repo.addOpeningStock(cabai, 1_200.0, today + 1)
        repo.addOpeningStock(susu, 1_500.0, today - 1)

        repo.addSupplier("CV Sumber Pangan", "0812-3456-7890")
        val supplier = repo.kitchen.observeSuppliers().first().first().id
        repo.createOrder(supplier, listOf(OrderLineDraft(cabai, 3.0, 55_000), OrderLineDraft(minyak, 10.0, 19_000)))

        repo.saveRecipe(0, "Nasi Goreng Spesial", 10.0, 35_000, listOf(
            RecipeLineDraft(beras, 1_500.0, 100.0), RecipeLineDraft(ayam, 800.0, 85.0),
            RecipeLineDraft(minyak, 150.0, 100.0), RecipeLineDraft(cabai, 200.0, 90.0)
        ))
        repo.saveRecipe(0, "Ayam Goreng Rempah", 10.0, 30_000, listOf(
            RecipeLineDraft(ayam, 2_000.0, 90.0), RecipeLineDraft(minyak, 400.0, 100.0)
        ))
        val recipes = repo.kitchen.observeRecipes().first().associate { it.name to it.id }
        repo.produce(recipes.getValue("Nasi Goreng Spesial"), 20.0)
        repo.recordWaste(ayam, 200.0, "Trim berlebih")
        repo.recordSale(recipes.getValue("Nasi Goreng Spesial"), 18.0, 35_000, today)
        repo.recordSale(recipes.getValue("Ayam Goreng Rempah"), 12.0, 30_000, today - 1)
        repo.addShift("Budi", "Hot Kitchen", today, 8.0, 20_000)
        repo.addTraining("Sari", "HACCP dasar", today, "Lulus evaluasi")
        repo.addTask("Bersihkan chiller", "Cold Kitchen", "Budi", today - 1)
        repo.addTask("Prep bumbu dasar", "Hot Kitchen", "Sari", today)
        repo.addTask("Cek stok pagi", "Gudang", "Budi", today)
        repo.setTaskDone(repo.kitchen.observeTasks().first().last().id, true)
        repo.recordSafety("Chiller 1", "Suhu chiller (°C)", 3.0, 0.0, 5.0, "")
        repo.recordSafety("Chiller 2", "Suhu chiller (°C)", 8.0, 0.0, 5.0, "Pindahkan bahan, panggil teknisi")
        auth.createUser("Budi", Role.STAFF, "111111")
    }

    private companion object {
        const val DIRECTORY = "/data/local/tmp/chefos_shots"
    }
}
