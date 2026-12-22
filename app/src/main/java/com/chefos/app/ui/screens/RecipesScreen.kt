package com.chefos.app.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.chefos.app.data.*
import com.chefos.app.domain.auth.Permission
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.domain.common.Input
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.Negative

@Composable
fun RecipesScreen(repo: KitchenRepository, user: UserSession, modifier: Modifier = Modifier) {
    val canEdit = user.can(Permission.MANAGE_MASTER)
    val finance = user.can(Permission.VIEW_FINANCE)
    val recipes = rememberList(repo) { repo.kitchen.observeRecipes() }
    val items = rememberList(repo) { repo.kitchen.observeRecipeItems() }
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    val byId = ingredients.associateBy { it.id }
    var editing by remember { mutableStateOf<RecipeEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<RecipeEntity?>(null) }

    ScreenList(modifier) {
        item { Header("Resep", "Biaya teoretis memakai harga bahan terbaru") }
        if (canEdit) item { PrimaryButton("Buat resep") { adding = true } }
        if (recipes.isEmpty()) item { EmptyState("Belum ada resep. Tekan Buat resep untuk memulai.") }
        items(recipes, key = { it.id }) { recipe ->
            val cost = Summaries.recipeCost(recipe, items, byId)
            val details = buildList {
                if (cost != null && finance) {
                    add("Total ${Input.rupiah(cost.ingredientTotal.toDouble())} • ${Input.rupiah(cost.portionCost.toDouble())} per porsi")
                    add(
                        cost.foodCostPercent?.let {
                            "Harga jual ${Input.rupiah(recipe.sellingPriceRupiah.toDouble())} • food cost ${Input.quantity(it.toDouble())}%"
                        } ?: "Harga jual belum diisi"
                    )
                }
                items.filter { it.recipeId == recipe.id }.forEach { line ->
                    val item = byId[line.ingredientId] ?: return@forEach
                    add("• ${item.name}: ${Input.quantity(line.quantityBaseUnits)} ${item.baseUnit} ${if (line.yieldPercent < 100) " (terpakai ${Input.quantity(line.yieldPercent)}%)" else ""}")
                }
            }
            InfoCard(
                recipe.name, details, badge = "${Input.quantity(recipe.portions)} porsi",
                actions = if (!canEdit) null else {
                    {
                        TextButton(onClick = { editing = recipe }) { Text("Ubah") }
                        TextButton(onClick = { deleting = recipe }) { Text("Hapus", color = Negative) }
                    }
                }
            )
        }
    }

    if (adding) RecipeEditor(repo, null, emptyList(), ingredients, finance) { adding = false }
    editing?.let { recipe ->
        RecipeEditor(repo, recipe, items.filter { it.recipeId == recipe.id }, ingredients, finance) { editing = null }
    }
    deleting?.let { recipe ->
        ConfirmDialog("Hapus resep", "Hapus ${recipe.name}?", { deleting = null }, confirmLabel = "Hapus") { repo.deleteRecipe(recipe.id) }
    }
}
