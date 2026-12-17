package com.chefos.app.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds recipes, stock, purchasing, production, safety and audit tables. Existing ingredients are kept. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        STATEMENTS.forEach(db::execSQL)
    }
}

private val STATEMENTS = listOf(
    "CREATE TABLE IF NOT EXISTS `suppliers` (" +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`name` TEXT NOT NULL, " +
        "`phone` TEXT NOT NULL)",
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_suppliers_name` ON `suppliers` (`name`)",
    "CREATE TABLE IF NOT EXISTS `recipes` (" +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`name` TEXT NOT NULL, " +
        "`portions` REAL NOT NULL, " +
        "`sellingPriceRupiah` INTEGER NOT NULL, " +
        "`createdAtEpochMillis` INTEGER NOT NULL)",
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_recipes_name` ON `recipes` (`name`)",
    "CREATE TABLE IF NOT EXISTS `recipe_items` (" +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`recipeId` INTEGER NOT NULL, " +
        "`ingredientId` INTEGER NOT NULL, " +
        "`quantityBaseUnits` REAL NOT NULL, " +
        "`yieldPercent` REAL NOT NULL, " +
        "FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
        "FOREIGN KEY(`ingredientId`) REFERENCES `ingredients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)",
    "CREATE INDEX IF NOT EXISTS `index_recipe_items_recipeId` ON `recipe_items` (`recipeId`)",
    "CREATE INDEX IF NOT EXISTS `index_recipe_items_ingredientId` ON `recipe_items` (`ingredientId`)",
    "CREATE TABLE IF NOT EXISTS `stock_batches` (" +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`ingredientId` INTEGER NOT NULL, " +
        "`quantityRemaining` REAL NOT NULL, " +
        "`unitCost` REAL NOT NULL, " +
        "`receivedAtEpochMillis` INTEGER NOT NULL, " +
        "`expiryEpochDay` INTEGER, " +
        "`reference` TEXT NOT NULL, " +
        "FOREIGN KEY(`ingredientId`) REFERENCES `ingredients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)",
    "CREATE INDEX IF NOT EXISTS `index_stock_batches_ingredientId` ON `stock_batches` (`ingredientId`)",
    "CREATE TABLE IF NOT EXISTS `stock_movements` (" +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`ingredientId` INTEGER NOT NULL, " +
        "`batchId` INTEGER NOT NULL, " +
        "`type` TEXT NOT NULL, " +
        "`quantity` REAL NOT NULL, " +
        "`unit` TEXT NOT NULL, " +
        "`unitCost` REAL NOT NULL, " +
        "`atEpochMillis` INTEGER NOT NULL, " +
        "`reference` TEXT NOT NULL, " +
        "`actor` TEXT NOT NULL, " +
        "FOREIGN KEY(`ingredientId`) REFERENCES `ingredients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)",
    "CREATE INDEX IF NOT EXISTS `index_stock_movements_ingredientId` ON `stock_movements` (`ingredientId`)",
    "CREATE TABLE IF NOT EXISTS `purchase_orders` (" +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`supplierId` INTEGER NOT NULL, " +
        "`status` TEXT NOT NULL, " +
        "`createdAtEpochMillis` INTEGER NOT NULL, " +
        "FOREIGN KEY(`supplierId`) REFERENCES `suppliers`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)",
    "CREATE INDEX IF NOT EXISTS `index_purchase_orders_supplierId` ON `purchase_orders` (`supplierId`)",
    "CREATE TABLE IF NOT EXISTS `purchase_order_lines` (" +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`orderId` INTEGER NOT NULL, " +
        "`ingredientId` INTEGER NOT NULL, " +
        "`quantity` REAL NOT NULL, " +
        "`pricePerUnitRupiah` INTEGER NOT NULL, " +
        "`baseUnitsPerPurchaseUnit` REAL NOT NULL, " +
        "`receivedQuantity` REAL NOT NULL, " +
        "FOREIGN KEY(`orderId`) REFERENCES `purchase_orders`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
        "FOREIGN KEY(`ingredientId`) REFERENCES `ingredients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)",
    "CREATE INDEX IF NOT EXISTS `index_purchase_order_lines_orderId` ON `purchase_order_lines` (`orderId`)",
    "CREATE INDEX IF NOT EXISTS `index_purchase_order_lines_ingredientId` ON `purchase_order_lines` (`ingredientId`)",
    "CREATE TABLE IF NOT EXISTS `productions` (" +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`recipeId` INTEGER NOT NULL, " +
        "`recipeName` TEXT NOT NULL, " +
        "`portions` REAL NOT NULL, " +
        "`totalCost` REAL NOT NULL, " +
        "`atEpochMillis` INTEGER NOT NULL, " +
        "`actor` TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `waste_logs` (" +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`ingredientId` INTEGER NOT NULL, " +
        "`ingredientName` TEXT NOT NULL, " +
        "`quantity` REAL NOT NULL, " +
        "`unit` TEXT NOT NULL, " +
        "`cost` REAL NOT NULL, " +
        "`reason` TEXT NOT NULL, " +
        "`atEpochMillis` INTEGER NOT NULL, " +
        "`actor` TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `tasks` (" +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`title` TEXT NOT NULL, " +
        "`station` TEXT NOT NULL, " +
        "`assignee` TEXT NOT NULL, " +
        "`dueEpochDay` INTEGER, " +
        "`completedAtEpochMillis` INTEGER, " +
        "`completedBy` TEXT)",
    "CREATE TABLE IF NOT EXISTS `food_safety_logs` (" +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`station` TEXT NOT NULL, " +
        "`checkName` TEXT NOT NULL, " +
        "`value` REAL NOT NULL, " +
        "`minValue` REAL NOT NULL, " +
        "`maxValue` REAL NOT NULL, " +
        "`passed` INTEGER NOT NULL, " +
        "`correctiveAction` TEXT NOT NULL, " +
        "`atEpochMillis` INTEGER NOT NULL, " +
        "`actor` TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `audit_events` (" +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`atEpochMillis` INTEGER NOT NULL, " +
        "`actor` TEXT NOT NULL, " +
        "`action` TEXT NOT NULL, " +
        "`detail` TEXT NOT NULL)"
)
