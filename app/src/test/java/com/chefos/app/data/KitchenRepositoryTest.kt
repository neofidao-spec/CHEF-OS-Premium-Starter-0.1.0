package com.chefos.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.chefos.app.domain.auth.Role
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.domain.ingredients.IngredientDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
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
    private var user: UserSession? = UserSession(1, "Fany", Role.ADMIN)
    private val staff = UserSession(2, "Made", Role.STAFF)

    @Before fun setUp() {
        db = ChefDatabase.configure(
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ChefDatabase::class.java)
        ).allowMainThreadQueries().build()
        runBlocking {
            db.kitchenDao().insertUser(UserEntity(
                name = "Fany", role = Role.ADMIN.name, pinSalt = "test", pinHash = "test",
                active = true, failedAttempts = 0, lockedUntilEpochMillis = 0
            ))
            db.kitchenDao().insertUser(UserEntity(
                name = "Made", role = Role.STAFF.name, pinSalt = "test", pinHash = "test",
                active = true, failedAttempts = 0, lockedUntilEpochMillis = 0
            ))
            db.kitchenDao().insertUser(UserEntity(
                name = "Chef", role = Role.CHEF.name, pinSalt = "test", pinHash = "test",
                active = true, failedAttempts = 0, lockedUntilEpochMillis = 0
            ))
        }
        repo = KitchenRepository(db, { user })
    }

    private fun clearTestUsers() {
        db.openHelper.writableDatabase.execSQL("DELETE FROM users")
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


    @Test fun activeSessionObserverEmitsAccountDeactivation() = runBlocking<Unit> {
        val account = requireNotNull(repo.kitchen.user(1))
        assertTrue(repo.kitchen.observeUser(1).first()!!.active)

        db.kitchenDao().updateUser(account.copy(active = false))

        val revoked = repo.kitchen.observeUser(1).first { it?.active == false }
        assertFalse(revoked!!.active)
    }

    @Test fun staffCanReceiveGoodsButCannotChangeInvoicePrice() = runBlocking<Unit> {
        val id = chicken()
        repo.addSupplier("Pasar", "")
        val supplierId = repo.kitchen.observeSuppliers().first().single().id
        repo.createOrder(supplierId, listOf(OrderLineDraft(id, 1.0, 60_000)))
        val line = repo.kitchen.observeOrderLines().first().single()

        user = staff
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.receive(line.id, 1.0, null, invoicePriceRupiah = 80_000, invoiceNumber = "INV-STAFF") }
        }
        assertEquals(0.0, onHand(id), 0.0)
        assertEquals(60_000L, repo.ingredients.byId(id)!!.purchasePriceRupiah)
        assertEquals(0, repo.kitchen.observeReceipts().first().size)

        repo.receive(line.id, 1.0, null)
        assertEquals(1000.0, onHand(id), 1e-6)
        assertEquals(60_000L, repo.ingredients.byId(id)!!.purchasePriceRupiah)
        assertEquals(60_000L, repo.kitchen.observeReceipts().first().single().invoicePriceRupiah)
    }

    @Test fun receivingThenProducingMovesStockAndSnapshotsCost() = runBlocking<Unit> {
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

    @Test fun insufficientStockRollsBackProduction() = runBlocking<Unit> {
        val id = chicken()
        repo.addOpeningStock(id, 100.0, null)
        val recipeId = recipe(id)
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.produce(recipeId, 4.0) } }
        assertEquals(100.0, onHand(id), 1e-6)
        assertEquals(0, repo.kitchen.observeProductions().first().size)
        assertEquals(1, repo.kitchen.allMovements().size)
    }

    @Test fun stockCountAndWasteAreRecordedAsMovements() = runBlocking<Unit> {
        val id = chicken()
        repo.stockCount(id, 1000.0)
        repo.stockCount(id, 750.0)
        repo.recordWaste(id, 250.0, "Rusak")
        assertEquals(500.0, onHand(id), 1e-6)
        assertEquals(500.0, repo.kitchen.allMovements().sumOf { it.quantity }, 1e-6)
        assertEquals(15_000.0, repo.kitchen.observeWaste().first().single().cost, 0.01)
    }

    @Test fun ingredientCannotBeDeletedWhileWasteOrSalesReferenceIt() = runBlocking<Unit> {
        val id = chicken()
        val saleId = repo.kitchen.insertSale(
            SaleEntity(recipeId = 0, recipeName = "Snapshot", portions = 1.0,
                pricePerPortionRupiah = 10_000, theoreticalCost = 2_000.0,
                epochDay = repo.today(), actor = "Fany")
        )
        repo.kitchen.insertSaleLines(listOf(SaleLineEntity(
            saleId = saleId, ingredientId = id, quantity = 100.0, cost = 6_000.0
        )))
        repo.kitchen.insertWaste(WasteEntity(
            ingredientId = id, ingredientName = "Ayam", quantity = 10.0, unit = "g",
            cost = 600.0, reason = "Menunggu persetujuan", atEpochMillis = 1_000,
            actor = "Made", status = WasteStatus.PENDING
        ))

        assertEquals(2, repo.ingredients.usageCount(id))
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.deleteIngredient(id) }
        }
        assertEquals("Ayam", repo.ingredients.byId(id)!!.name)
    }

    @Test fun usedIngredientCannotBeDeletedAndSignInIsRequired() = runBlocking<Unit> {
        val id = chicken()
        recipe(id)
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.deleteIngredient(id) } }
        user = null
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.addOpeningStock(id, 10.0, null) } }
        assertEquals(0.0, onHand(id), 0.0)
    }

    @Test fun backupRestoresEverything() = runBlocking<Unit> {
        val id = chicken()
        repo.addOpeningStock(id, 100.0, 30_000L)
        recipe(id)
        repo.addTask("Prep saus", "Hot kitchen", "Fany", null)
        clearTestUsers()
        user = AuthRepository(db, { user }).createFirstAdmin("Fany", "123456")
        val backup = BackupManager(db) { user }
        val password = "chef-backup-password-2026"
        val json = backup.export(password)

        repo.recordWaste(id, 100.0, "Tumpah")
        assertTrue(backup.restore(json, password))

        assertEquals(100.0, onHand(id), 1e-6)
        assertEquals(30_000L, repo.kitchen.batches(id).single().expiryEpochDay)
        assertEquals(0, repo.kitchen.observeWaste().first().size)
        assertEquals(1, repo.kitchen.observeTasks().first().size)
        assertThrows(IllegalArgumentException::class.java) { runBlocking { backup.restore("{}", password) } }
        assertEquals("\"'=1+1\"", CsvExport.text("=1+1"))
    }

    @Test fun staffWasteWaitsForApproval() = runBlocking<Unit> {
        val id = chicken()
        repo.addOpeningStock(id, 100.0, null)
        val admin = user

        user = staff
        assertFalse(repo.recordWaste(id, 40.0, "Rusak"))
        assertEquals(100.0, onHand(id), 1e-6)
        val pending = repo.kitchen.observeWaste().first().single()
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.decideWaste(pending.id, true) } }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.addOpeningStock(id, 1.0, null) } }

        user = admin
        repo.decideWaste(pending.id, true)
        assertEquals(60.0, onHand(id), 1e-6)
        assertEquals(WasteStatus.APPROVED, repo.kitchen.observeWaste().first().single().status)
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.decideWaste(pending.id, false) } }
    }

    @Test fun transferKeepsExpiryAndCountIsPerLocation() = runBlocking<Unit> {
        val id = chicken()
        repo.addLocation("Chiller")
        val chiller = repo.kitchen.observeLocations().first().last().id
        repo.addOpeningStock(id, 100.0, 30_000L)

        repo.transfer(id, 30.0, DEFAULT_LOCATION_ID, chiller)
        val moved = repo.kitchen.batches(id).single { it.locationId == chiller }
        assertEquals(30.0, moved.quantityRemaining, 1e-6)
        assertEquals(30_000L, moved.expiryEpochDay)

        repo.stockCount(id, 10.0, chiller)
        assertEquals(80.0, onHand(id), 1e-6)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.transfer(id, 11.0, chiller, DEFAULT_LOCATION_ID) }
        }
    }

    @Test fun salesInvoiceAndLabourFeedPerformance() = runBlocking<Unit> {
        val id = chicken()
        repo.addSupplier("Pasar", "")
        repo.createOrder(repo.kitchen.observeSuppliers().first().single().id, listOf(OrderLineDraft(id, 2.0, 60_000)))
        repo.receive(repo.kitchen.observeOrderLines().first().single().id, 2.0, null, 66_000, "INV-1")
        val receipt = repo.kitchen.observeReceipts().first().single()
        assertEquals(6_000L, receipt.invoicePriceRupiah - receipt.orderedPriceRupiah)

        val recipeId = recipe(id)
        repo.produce(recipeId, 4.0)
        repo.recordSale(recipeId, 2.0, 50_000, repo.today())
        repo.addShift("Made", "Hot", repo.today(), 2.0, 10_000)

        val result = Summaries.performance(
            repo.kitchen.observeSales().first(), repo.kitchen.allMovements().filter { it.type != MovementType.RECEIPT.name },
            repo.kitchen.observeShifts().first(), repo.today() - 29
        )
        assertEquals(100_000.0, result.revenue, 0.01)
        assertEquals(33_000.0, result.theoreticalCost, 0.01)
        assertEquals(66_000.0, result.actualCost, 0.01)
        assertEquals(20_000.0, result.labourCost, 0.01)

        val usage = Summaries.usage(
            repo.kitchen.observeSales().first(), repo.kitchen.observeSaleLines().first(),
            repo.kitchen.allMovements(), repo.today() - 29
        ).single()
        assertEquals(500.0, usage.theoretical, 1e-6)
        assertEquals(1000.0, usage.actual, 1e-6)
    }

    @Test fun pinLocksAfterFiveFailuresAndAdminCannotBeRemoved() = runBlocking<Unit> {
        var now = 1_000L
        clearTestUsers()
        val auth = AuthRepository(db, { user }, { now })
        val admin = auth.createFirstAdmin("Fany", "123456")
        user = admin
        assertThrows(IllegalArgumentException::class.java) { runBlocking { auth.createFirstAdmin("Lain", "123456") } }
        repeat(5) {
            assertThrows(IllegalArgumentException::class.java) { runBlocking { auth.login(admin.userId, "000000") } }
        }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { auth.login(admin.userId, "123456") } }
        now += 61_000
        assertEquals(Role.ADMIN, auth.login(admin.userId, "123456").role)
        assertThrows(IllegalArgumentException::class.java) { runBlocking { auth.setActive(admin.userId, false) } }

        user = staff
        assertThrows(IllegalArgumentException::class.java) { runBlocking { auth.createUser("X", Role.ADMIN, "123456") } }
    }

    @Test fun concurrentInvalidPinsStillTriggerLockout() = runBlocking<Unit> {
        var now = 1_000L
        clearTestUsers()
        val auth = AuthRepository(db, { user }, { now })
        val admin = auth.createFirstAdmin("Fany", "123456")
        user = admin

        val attempts = (1..5).map {
            async(Dispatchers.Default) {
                runCatching { auth.login(admin.userId, "000000") }.isFailure
            }
        }.awaitAll()
        assertTrue(attempts.all { it })
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { auth.login(admin.userId, "123456") }
        }

        now += 61_000
        assertEquals(Role.ADMIN, auth.login(admin.userId, "123456").role)
    }

    @Test fun invalidRestoreRollsBackAndBackupRequiresAdmin() = runBlocking<Unit> {
        val id = chicken()
        repo.addOpeningStock(id, 100.0, null)
        clearTestUsers()
        user = AuthRepository(db, { user }).createFirstAdmin("Fany", "123456")
        val backup = BackupManager(db) { user }
        val password = "chef-backup-password-2026"
        val validJson = backup.export(password)

        val corrupted = org.json.JSONObject(BackupCrypto.decryptOrLegacy(validJson, password))
        corrupted.getJSONObject("tables").getJSONArray("ingredients")
            .getJSONObject(0).put("unexpectedColumn", true)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { backup.restore(corrupted.toString(), password) }
        }

        // Restore must be atomic: the original ingredient and stock remain intact.
        assertEquals("Ayam", repo.ingredients.observeAll().first().single().name)
        assertEquals(100.0, onHand(id), 1e-6)

        user = staff
        assertThrows(IllegalArgumentException::class.java) { runBlocking { backup.export(password) } }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { backup.restore(validJson, password) } }
    }

    @Test fun deactivatedAdminSessionCannotWriteManageUsersOrBackup() = runBlocking<Unit> {
        clearTestUsers()
        val auth = AuthRepository(db, { user })
        val firstAdmin = auth.createFirstAdmin("Admin Satu", "123456")
        user = firstAdmin
        auth.createUser("Admin Dua", Role.ADMIN, "654321")
        val secondAdmin = repo.kitchen.observeUsers().first().single { it.name == "Admin Dua" }
        val backup = BackupManager(db) { user }
        val password = "chef-backup-password-2026"
        val validBackup = backup.export(password)

        user = UserSession(secondAdmin.id, secondAdmin.name, Role.ADMIN)
        auth.setActive(firstAdmin.userId, false)

        // The in-memory session still claims Admin, but the database says inactive.
        user = firstAdmin
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.addLocation("Lokasi ilegal") } }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { auth.createUser("Akun ilegal", Role.STAFF, "123456") }
        }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { auth.setPin(secondAdmin.id, "222222") } }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { backup.export(password) } }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { backup.restore(validBackup, password) } }

        assertEquals(0, repo.kitchen.observeLocations().first().count { it.name == "Lokasi ilegal" })
        assertEquals(2, repo.kitchen.userCount())
    }

    @Test fun encryptedBackupRejectsWrongPasswordAndTampering() {
        val password = "chef-backup-password-2026"
        val plain = """{"app":"CHEF OS","version":3,"tables":{}}"""
        val encrypted = BackupCrypto.encrypt(plain, password)
        assertEquals(plain, BackupCrypto.decryptOrLegacy(encrypted, password))
        assertThrows(IllegalArgumentException::class.java) {
            BackupCrypto.decryptOrLegacy(encrypted, "incorrect-password")
        }
        val tampered = org.json.JSONObject(encrypted)
            .put("ciphertext", android.util.Base64.encodeToString("tampered".toByteArray(), android.util.Base64.NO_WRAP))
            .toString()
        assertThrows(IllegalArgumentException::class.java) {
            BackupCrypto.decryptOrLegacy(tampered, password)
        }
        assertThrows(IllegalArgumentException::class.java) { BackupCrypto.encrypt(plain, "short") }
    }

    @Test fun backupFromPreviousReleaseKeepsAccounts() = runBlocking<Unit> {
        val id = chicken()
        repo.addOpeningStock(id, 100.0, null)
        clearTestUsers()
        user = AuthRepository(db, { user }).createFirstAdmin("Fany", "123456")
        val backup = BackupManager(db) { user }

        val password = "chef-backup-password-2026"
        val old = org.json.JSONObject(BackupCrypto.decryptOrLegacy(backup.export(password), password)).put("version", 2)
        val tables = old.getJSONObject("tables")
        listOf("locations", "users", "purchase_receipts", "sales", "sale_lines", "shifts", "training_records")
            .forEach { tables.remove(it) }
        listOf("stock_batches", "stock_movements").forEach { name ->
            val rows = tables.getJSONArray(name)
            for (i in 0 until rows.length()) rows.getJSONObject(i).remove("locationId")
        }

        assertFalse(backup.restore(old.toString(), ""))
        assertEquals(DEFAULT_LOCATION_ID, repo.kitchen.batches(id).single().locationId)
        assertEquals(1, repo.kitchen.userCount())
        assertEquals(DEFAULT_LOCATION_NAME, repo.kitchen.location(DEFAULT_LOCATION_ID)?.name)
    }


    @Test fun staffCanOperateTasksAndSafetyButCannotChangeMasterStockPurchasingSalesOrLabour() = runBlocking<Unit> {
        val id = chicken()
        val recipeId = recipe(id)
        val admin = user
        user = staff

        repo.addTask("Cek chiller", "Cold kitchen", "Made", null)
        repo.recordSafety("Cold kitchen", "Suhu chiller", 3.0, 0.0, 5.0, "")
        assertEquals(1, repo.kitchen.observeTasks().first().size)
        assertEquals(1, repo.kitchen.observeSafetyLogs().first().size)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.saveIngredient(0, IngredientDraft("Susu", "Dairy", "L", "ml", 20_000, 1000.0, 500.0)) }
        }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.addSupplier("Supplier", "") } }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.stockCount(id, 10.0) } }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.recordSale(recipeId, 1.0, 50_000, repo.today()) } }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.addShift("Made", "Cold", repo.today(), 8.0, 10_000) } }

        assertEquals(0, repo.kitchen.observeSuppliers().first().size)
        assertEquals(0, repo.kitchen.observeSales().first().size)
        assertEquals(0, repo.kitchen.observeShifts().first().size)
        assertEquals(0.0, onHand(id), 0.0)
        user = admin
    }

    @Test fun chefCanManageKitchenPurchasingStockAndSalesButCannotManageLabour() = runBlocking<Unit> {
        val id = chicken()
        val recipeId = recipe(id)
        user = UserSession(3, "Chef", Role.CHEF)

        repo.saveIngredient(0, IngredientDraft("Susu", "Dairy", "L", "ml", 20_000, 1000.0, 500.0))
        repo.addSupplier("Supplier", "")
        val supplierId = repo.kitchen.observeSuppliers().first().single().id
        repo.createOrder(supplierId, listOf(OrderLineDraft(id, 1.0, 60_000)))
        repo.stockCount(id, 100.0)
        repo.recordSale(recipeId, 2.0, 50_000, repo.today())

        assertEquals(2, repo.ingredients.observeAll().first().size)
        assertEquals(1, repo.kitchen.observeOrders().first().size)
        assertEquals(100.0, onHand(id), 1e-6)
        assertEquals(1, repo.kitchen.observeSales().first().size)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.addShift("Made", "Hot", repo.today(), 8.0, 10_000) }
        }
        assertEquals(0, repo.kitchen.observeShifts().first().size)
    }

    @Test fun futureShiftIsRejectedAndFutureActivityIsExcludedFromPerformance() = runBlocking<Unit> {
        val today = repo.today()
        val tomorrow = today + 1
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.addShift("Made", "Hot", tomorrow, 8.0, 10_000) }
        }
        assertTrue(repo.kitchen.observeShifts().first().isEmpty())

        val untilExclusive = java.time.LocalDate.ofEpochDay(today).plusDays(1)
            .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val sales = listOf(
            SaleEntity(recipeId = 1, recipeName = "Hari ini", portions = 1.0,
                pricePerPortionRupiah = 10_000, theoreticalCost = 3_000.0, epochDay = today, actor = "Admin"),
            SaleEntity(recipeId = 2, recipeName = "Besok", portions = 1.0,
                pricePerPortionRupiah = 90_000, theoreticalCost = 20_000.0, epochDay = tomorrow, actor = "Admin")
        )
        val movements = listOf(
            StockMovementEntity(ingredientId = 1, batchId = 1, type = MovementType.PRODUCTION.name,
                quantity = -2.0, unit = "g", unitCost = 250.0, atEpochMillis = untilExclusive - 1,
                reference = "today", actor = "Admin"),
            StockMovementEntity(ingredientId = 1, batchId = 1, type = MovementType.PRODUCTION.name,
                quantity = -100.0, unit = "g", unitCost = 250.0, atEpochMillis = untilExclusive + 1,
                reference = "future", actor = "Admin")
        )
        val shifts = listOf(
            ShiftEntity(personName = "Made", station = "Hot", epochDay = today, hours = 2.0, hourlyRateRupiah = 1_000),
            ShiftEntity(personName = "Future", station = "Hot", epochDay = tomorrow, hours = 8.0, hourlyRateRupiah = 10_000)
        )

        val result = Summaries.performance(sales, movements, shifts, today - 29, today, untilExclusive)
        assertEquals(10_000.0, result.revenue, 0.01)
        assertEquals(3_000.0, result.theoreticalCost, 0.01)
        assertEquals(500.0, result.actualCost, 0.01)
        assertEquals(2_000.0, result.labourCost, 0.01)
    }

}
