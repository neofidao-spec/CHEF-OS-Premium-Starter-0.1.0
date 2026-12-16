package com.chefos.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chefos.app.ui.theme.Champagne
import com.chefos.app.ui.theme.TextMuted
import com.chefos.app.ui.theme.TextPrimary

@Composable
fun PlaceholderScreen(title: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("CHEF OS", color = Champagne, fontSize = 12.sp, letterSpacing = 3.sp)
        Spacer(Modifier.height(12.dp))
        Text(title, color = TextPrimary, fontSize = 26.sp)
        Spacer(Modifier.height(8.dp))
        Text("This workspace is planned for the next development milestone.", color = TextMuted, fontSize = 13.sp)
    }
}
