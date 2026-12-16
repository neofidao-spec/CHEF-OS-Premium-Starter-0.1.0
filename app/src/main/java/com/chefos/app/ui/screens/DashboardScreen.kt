package com.chefos.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
fun DashboardScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("CHEF OS", color = Champagne, fontSize = 12.sp, letterSpacing = 3.sp)
                Spacer(Modifier.height(5.dp))
                Text("Kitchen overview", color = TextPrimary, fontSize = 25.sp)
                Text("Tuesday • Executive summary", color = TextMuted, fontSize = 12.sp)
            }
            Box(Modifier.size(42.dp).clip(CircleShape).background(PanelElevated), contentAlignment = Alignment.Center) {
                Text("EC", color = Champagne, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(25.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("PERFORMANCE", color = TextMuted, fontSize = 10.sp, letterSpacing = 2.sp)
            Spacer(Modifier.weight(1f))
            Text("THIS MONTH  ▾", color = Champagne, fontSize = 10.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Food cost", "28.4%", "↓ 1.2% vs last month", true, Modifier.weight(1f))
            MetricCard("Revenue", "Rp 84.6M", "↑ 8.6% vs last month", true, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Food waste", "2.1%", "↑ 0.3% needs attention", false, Modifier.weight(1f))
            MetricCard("Labour cost", "18.2%", "On target", true, Modifier.weight(1f))
        }
        Spacer(Modifier.height(25.dp))
        SectionHeading("ATTENTION REQUIRED", "03 ITEMS")
        Spacer(Modifier.height(12.dp))
        AlertRow("Low stock", "Chicken breast", "2.4 kg remaining", Warning)
        AlertRow("Expiry watch", "Fresh cream", "Expires in 2 days", Negative)
        AlertRow("Production", "Dinner prep list", "4 tasks not completed", Champagne)
        Spacer(Modifier.height(25.dp))
        SectionHeading("KITCHEN PULSE", "TODAY")
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).padding(16.dp)) {
            PulseLine("Prep completion", "78%", 0.78f)
            Spacer(Modifier.height(17.dp))
            PulseLine("Receiving checks", "100%", 1f)
            Spacer(Modifier.height(17.dp))
            PulseLine("Temperature logs", "65%", 0.65f)
        }
        Spacer(Modifier.height(24.dp))
        Text("Your command center for a better kitchen.", color = TextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun SectionHeading(title: String, trailing: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = TextMuted, fontSize = 10.sp, letterSpacing = 1.6.sp)
        Spacer(Modifier.weight(1f))
        Text(trailing, color = Champagne, fontSize = 10.sp)
    }
}

@Composable
private fun AlertRow(title: String, item: String, detail: String, accent: androidx.compose.ui.graphics.Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(4.dp, 38.dp).clip(RoundedCornerShape(4.dp)).background(accent))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextMuted, fontSize = 10.sp)
            Text(item, color = TextPrimary, fontSize = 14.sp)
        }
        Text(detail, color = TextMuted, fontSize = 10.sp)
    }
}

@Composable
private fun PulseLine(label: String, value: String, progress: Float) {
    Column {
        Row {
            Text(label, color = TextPrimary, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(value, color = Champagne, fontSize = 12.sp)
        }
        Spacer(Modifier.height(8.dp))
        androidx.compose.material3.LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            color = Champagne,
            trackColor = PanelElevated
        )
    }
}
