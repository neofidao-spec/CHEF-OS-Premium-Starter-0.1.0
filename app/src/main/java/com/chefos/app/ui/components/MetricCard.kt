package com.chefos.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chefos.app.ui.theme.OutlineSubtle
import com.chefos.app.ui.theme.Panel
import com.chefos.app.ui.theme.Positive
import com.chefos.app.ui.theme.TextMuted
import com.chefos.app.ui.theme.TextPrimary
import com.chefos.app.ui.theme.Warning

@Composable
fun MetricCard(
    label: String,
    value: String,
    change: String,
    positive: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Panel,
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                label,
                color = TextMuted,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2
            )
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                color = TextPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                change,
                color = if (positive) Positive else Warning,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2
            )
        }
    }
}
