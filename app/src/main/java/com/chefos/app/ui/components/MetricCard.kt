package com.chefos.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chefos.app.ui.theme.*

@Composable
fun MetricCard(label: String, value: String, change: String, positive: Boolean = true, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Panel).padding(14.dp)
    ) {
        Text(label, color = TextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(9.dp))
        Text(value, color = TextPrimary, fontSize = 23.sp, lineHeight = 27.sp)
        Spacer(Modifier.height(6.dp))
        Text(change, color = if (positive) Positive else Warning, fontSize = 10.sp)
    }
}
