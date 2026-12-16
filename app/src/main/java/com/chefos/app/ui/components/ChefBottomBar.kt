package com.chefos.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chefos.app.ui.theme.Champagne
import com.chefos.app.ui.theme.Panel

private val items = listOf("Overview" to "⌂", "Recipes" to "◈", "Inventory" to "▤", "Tasks" to "✓", "Reports" to "▥")

@Composable
fun ChefBottomBar(selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Panel).navigationBarsPadding().padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (name, symbol) ->
            val active = selected == name
            Column(
                Modifier.weight(1f).testTag("nav_$name").clickable { onSelect(name) }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(symbol, color = if (active) Champagne else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 20.sp)
                Spacer(Modifier.height(3.dp))
                Text(name, color = if (active) Champagne else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}
