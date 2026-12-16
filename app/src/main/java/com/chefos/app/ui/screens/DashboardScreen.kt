package com.chefos.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chefos.app.ui.components.MetricCard
import com.chefos.app.ui.theme.*

@Composable
fun DashboardScreen(ingredientCount: Int, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(26.dp))
        Text("CHEF OS", color = Champagne, fontSize = 12.sp, letterSpacing = 3.sp)
        Spacer(Modifier.height(5.dp))
        Text("Kitchen overview", color = TextPrimary, fontSize = 26.sp)
        Text("Executive command center", color = TextMuted, fontSize = 12.sp)
        Spacer(Modifier.height(28.dp))
        Text("MASTER DATA", color = TextMuted, fontSize = 10.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Ingredients", ingredientCount.toString(), "Saved on this device", true, Modifier.weight(1f))
            MetricCard("Recipes", "—", "Not configured yet", true, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Food cost", "—", "Needs recipe & sales data", true, Modifier.weight(1f))
            MetricCard("Stock value", "—", "Needs stock movements", true, Modifier.weight(1f))
        }
        Spacer(Modifier.height(28.dp))
        Text("NEXT OPERATIONAL STEPS", color = TextMuted, fontSize = 10.sp, letterSpacing = 1.8.sp)
        Spacer(Modifier.height(12.dp))
        DashboardStep("01", "Build ingredient master", "Add ingredients, categories, units and purchase prices.", ingredientCount > 0)
        DashboardStep("02", "Create standard recipes", "Connect ingredients to yield, portions and recipe cost.", false)
        DashboardStep("03", "Set up inventory", "Record opening stock, batches and stock movements.", false)
        DashboardStep("04", "Track kitchen performance", "Use real purchasing, sales, labour and waste data.", false)
        Spacer(Modifier.height(20.dp))
        Text("All financial KPIs will remain blank until real operational data is recorded.", color = TextMuted, fontSize = 11.sp)
    }
}

@Composable
private fun DashboardStep(number: String, title: String, detail: String, complete: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(14.dp))
            .background(Panel).padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(number, color = Champagne, fontSize = 12.sp)
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Text(detail, color = TextMuted, fontSize = 11.sp, lineHeight = 16.sp)
        }
        Text(if (complete) "DONE" else "NEXT", color = if (complete) Positive else TextMuted, fontSize = 9.sp)
    }
}
