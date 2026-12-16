package com.chefos.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.chefos.app.domain.ingredients.IngredientDraft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KitchenRepositoryTest {
    private lateinit var db: ChefDatabase
    private lateinit var repo: KitchenRepository
    private var actor = "Fany"

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ChefDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = KitchenRepository(db, { actor })
    }

    @After fun tearDown() = db.close()

    private suspend fun chicken(): Long {
        repo.saveIngredient(0, IngredientDraft("Ayam", "Meat & Poultry", "kg", "g", 60_000, 1000.0, 500.0))
        return repo.ingredients.observeAll().first().single().id
    }

    private suspend fun onHand(id: Long) = repo.kitchen.batches(id).sumOf { it.quantityRemaining }

    private suspend fun recipe(ingredientId: Long): Long {
        repo.saveRecipe(0, "Ayam bakar", 4.0, 50_000, listOf(RecipeLineDraft(ingredientId, 800.0, 80.0)))
        return repo.kitchen.observeRecipes().first().single().id
    }

    @Test fun receivingThenProducingMovesStockAndSnapshotsCost() = runBlocking {
        val id = chicken()
        repo.addSupplier("Pasar Kedonganan", "")
        val supplier = repo.kitchen.observeSuppliers().first().single().id
        repo.createOrder(supplier, listOf(OrderLineDraft(id, 3.0, 70_000)))
        val line = repo.kitchen.observeOrderLines().first().single()

        repo.receive(line.id, 3.0, null)
        assertEquals(3000.0, onHand(id), 1e-6)
        assertEquals(OrderStatus.RECEIVED, repo.kitchen.observeOrders().first().single().status)
        assertEquals(70_000L, repo.ingredients.byId(id)!!.purchasePriceRupiah)
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.receive(line.id, 1.0, null) } }

        repo.produce(recipe(id), 4.0)
        assertEquals(2000.0, onHand(id), 1e-6)
        assertEquals(70_000.0, repo.kitchen.observeProductions().first().single().totalCost, 0.01)
        assertEquals(2, repo.kitchen.allMovements().size)
    }

    @Test fun insufficientStockRollsBackProduction() = runBlocking {
        val id = chicken()
        repo.addOpeningStock(id, 100.0, null)
        val recipeId = recipe(id)
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.produce(recipeId, 4.0) } }
        assertEquals(100.0, onHand(id), 1e-6)
        assertEquals(0, repo.kitchen.observeProductions().first().size)
        assertEquals(1, repo.kitchen.allMovements().size)
    }

    @Test fun stockCountAndWasteAreRecordedAsMovements() = runBlocking {
        val id = chicken()
        repo.stockCount(id, 1000.0)
        repo.stockCount(id, 750.0)
        repo.recordWaste(id, 250.0, "Rusak")
        assertEquals(500.0, onHand(id), 1e-6)
        assertEquals(500.0, repo.kitchen.allMovements().sumOf { it.quantity }, 1e-6)
        assertEquals(15_000.0, repo.kitchen.observeWaste().first().single().cost, 0.01)
    }

    @Test fun usedIngredientCannotBeDeletedAndActorIsRequired() = runBlocking {
        val id = chicken()
        recipe(id)
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.deleteIngredient(id) } }
        actor = ""
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.addOpeningStock(id, 10.0, null) } }
        assertEquals(0.0, onHand(id), 0.0)
    }

    @Test fun backupRestoresEverything() = runBlocking {
        val id = chicken()
        repo.addOpeningStock(id, 100.0, 30_000L)
        recipe(id)
        repo.addTask("Prep saus", "Hot kitchen", "Fany", null)
        val backup = BackupManager(db)
        val json = backup.export()

        repo.recordWaste(id, 100.0, "Tumpah")
        backup.restore(json)

        assertEquals(100.0, onHand(id), 1e-6)
        assertEquals(30_000L, repo.kitchen.batches(id).single().expiryEpochDay)
        assertEquals(0, repo.kitchen.observeWaste().first().size)
        assertEquals(1, repo.kitchen.observeTasks().first().size)
        assertThrows(IllegalArgumentException::class.java) { backup.restore("{}") }
        assertEquals("\"'=1+1\"", CsvExport.text("=1+1"))
    }
}
