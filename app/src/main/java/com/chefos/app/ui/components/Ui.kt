package com.chefos.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chefos.app.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun <T> rememberList(key: Any, flow: () -> Flow<List<T>>): List<T> {
    val source = remember(key) { flow() }
    val state by source.collectAsState(initial = emptyList())
    return state
}

fun userMessage(error: Throwable): String = when (error) {
    is IllegalArgumentException, is IllegalStateException -> error.message ?: "Data tidak valid."
    is android.database.sqlite.SQLiteConstraintException -> "Nama sudah dipakai atau data masih terhubung."
    else -> "Gagal menyimpan. Coba lagi."
}

@Composable
fun ScreenList(modifier: Modifier = Modifier, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
        contentPadding = PaddingValues(vertical = 18.dp),
        content = content
    )
}

@Composable
fun Header(overline: String, title: String, subtitle: String) {
    Column {
        Text(overline, color = Champagne, fontSize = 11.sp, letterSpacing = 2.sp)
        Text(title, color = TextPrimary, fontSize = 26.sp)
        Text(subtitle, color = TextMuted, fontSize = 12.sp)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, color = TextMuted, fontSize = 11.sp, letterSpacing = 2.sp, modifier = Modifier.padding(top = 10.dp))
}

@Composable
fun EmptyState(text: String) {
    Text(text, color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 18.dp))
}

@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = Champagne, contentColor = Ink),
        shape = RoundedCornerShape(12.dp)
    ) { Text(text) }
}

@Composable
fun InfoCard(
    title: String,
    lines: List<String>,
    badge: String? = null,
    badgeColor: Color = Champagne,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(14.dp)) {
        Row {
            Text(title, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
            if (badge != null) Text(badge, color = badgeColor, fontSize = 10.sp)
        }
        lines.forEach { Text(it, color = TextMuted, fontSize = 11.sp, lineHeight = 16.sp) }
        if (actions != null) Row(content = actions)
    }
}

/** A dialog that validates through [onSubmit], shows its error, and blocks double taps. */
@Composable
fun FormDialog(
    title: String,
    onDismiss: () -> Unit,
    onSubmit: suspend () -> Unit,
    confirmLabel: String = "Simpan",
    content: @Composable ColumnScope.() -> Unit
) {
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                content()
                error?.let { Text(it, color = Negative, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                busy = true
                error = null
                scope.launch {
                    try {
                        onSubmit()
                        onDismiss()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = userMessage(e)
                    } finally {
                        busy = false
                    }
                }
            }) { Text(confirmLabel, color = Champagne) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun ConfirmDialog(title: String, message: String, onDismiss: () -> Unit, onConfirm: suspend () -> Unit) {
    FormDialog(title, onDismiss, onConfirm, confirmLabel = "Lanjutkan") { Text(message) }
}

@Composable
fun Field(value: String, onChange: (String) -> Unit, label: String, number: Boolean = false, secret: Boolean = false) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = when {
                secret -> KeyboardType.NumberPassword
                number -> KeyboardType.Decimal
                else -> KeyboardType.Text
            }
        ),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Picker(label: String, options: List<T>, selected: T?, text: (T) -> String, onSelect: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.let(text) ?: "Pilih…", onValueChange = {}, readOnly = true,
            label = { Text(label) }, modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(text(option)) }, onClick = { onSelect(option); expanded = false })
            }
        }
    }
}

@Composable
fun SectionTabs(titles: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    ScrollableTabRow(selectedTabIndex = selected, edgePadding = 0.dp) {
        titles.forEachIndexed { index, title ->
            Tab(selected = index == selected, onClick = { onSelect(index) }, text = { Text(title, fontSize = 12.sp, maxLines = 1) })
        }
    }
}
