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
import com.chefos.app.ui.theme.TextMuted
import com.chefos.app.ui.theme.TextPrimary

/**
 * A metric that reports a fact. There is no green/good colour by default: a number such as
 * "12 resep" or "Rp 4.200.000" is not automatically good or bad, so callers pass the colour
 * only when the status is genuinely a warning or a danger.
 */
@Composable
fun MetricCard(
    label: String,
    value: String,
    note: String,
    accent: androidx.compose.ui.graphics.Color? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Panel,
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, color = TextMuted, style = MaterialTheme.typography.labelMedium, maxLines = 2)
            Text(
                value,
                color = accent ?: TextPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(note, color = TextMuted, style = MaterialTheme.typography.labelSmall, maxLines = 2)
        }
    }
}
