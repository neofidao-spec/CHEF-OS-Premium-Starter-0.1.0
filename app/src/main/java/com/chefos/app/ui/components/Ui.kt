package com.chefos.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.chefos.app.domain.common.Input
import com.chefos.app.ui.StatusLabel
import com.chefos.app.ui.theme.Ink
import com.chefos.app.ui.theme.Champagne
import com.chefos.app.ui.theme.Info
import com.chefos.app.ui.theme.Negative
import com.chefos.app.ui.theme.Neutral
import com.chefos.app.ui.theme.OutlineSubtle
import com.chefos.app.ui.theme.Panel
import com.chefos.app.ui.theme.PanelElevated
import com.chefos.app.ui.theme.TextMuted
import com.chefos.app.ui.theme.TextPrimary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

@Composable
fun <T> rememberList(key: Any, flow: () -> Flow<List<T>>): List<T> {
    val source = remember(key) { flow() }
    val state by source.collectAsState(initial = emptyList())
    return state
}

fun userMessage(error: Throwable): String = when (error) {
    is IllegalArgumentException, is IllegalStateException -> error.message ?: "Data tidak valid."
    is android.database.sqlite.SQLiteConstraintException -> "Nama sudah dipakai atau data masih terhubung dengan catatan lain."
    else -> "Gagal menyimpan. Coba lagi."
}

@Composable
fun ScreenList(modifier: Modifier = Modifier, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp).testTag("screen_list"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        content = content
    )
}

@Composable
fun Header(overline: String, title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(overline.uppercase(), color = Champagne, style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
        Text(title, color = TextPrimary, style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ExecutiveHero(title: String, subtitle: String, identity: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = PanelElevated,
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "EXECUTIVE OVERVIEW",
                    color = Champagne,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                StatusBadge(identity, Champagne)
            }
            Text(
                title,
                color = TextPrimary,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text.uppercase(),
            color = TextMuted,
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.3.sp,
            fontWeight = FontWeight.SemiBold
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = OutlineSubtle)
    }
}

@Composable
fun EmptyState(text: String, icon: ImageVector = Icons.Outlined.Inbox) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Panel,
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Champagne.copy(alpha = 0.8f), modifier = Modifier.size(28.dp))
            Text(text, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Main call to action of a screen. Pass icon = null for actions that do not create something. */
@Composable
fun PrimaryButton(
    text: String,
    enabled: Boolean = true,
    icon: ImageVector? = Icons.Rounded.Add,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Champagne,
            contentColor = Ink,
            disabledContainerColor = PanelElevated,
            disabledContentColor = TextMuted
        ),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Secondary, less prominent full-width action (exports, backups, extra creates). */
@Composable
fun SecondaryButton(text: String, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (enabled) Champagne.copy(alpha = 0.55f) else OutlineSubtle),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Champagne, disabledContentColor = TextMuted)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun StatusBadge(text: String, color: Color = Champagne) {
    Surface(shape = CircleShape, color = color.copy(alpha = 0.14f)) {
        Text(
            text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun StatusBadge(label: StatusLabel) = StatusBadge(label.text, label.color)

@Composable
fun InfoCard(
    title: String,
    lines: List<String>,
    badge: Any? = null,
    badgeColor: Color = Champagne,
    body: (@Composable ColumnScope.() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Panel,
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (actions != null) 8.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(title, color = TextPrimary, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                when (val b = badge) {
                    is StatusLabel -> StatusBadge(b)
                    is String -> StatusBadge(b, badgeColor)
                    else -> Unit
                }
            }
            lines.forEach { line ->
                Text(line, color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
            body?.invoke(this)
            if (actions != null) {
                HorizontalDivider(color = OutlineSubtle, modifier = Modifier.padding(top = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }
        }
    }
}

/** Quiet supporting card for context or a source note. */
@Composable
fun HelperCard(text: String, title: String? = null) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Panel,
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (title != null) {
                Text(title, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
            }
            Text(text, color = TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** A shortcut tile on the dashboard, opening another part of the app. */
@Composable
fun ShortcutTile(
    label: String,
    description: String,
    icon: ImageVector,
    tint: Color = Champagne,
    tag: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 88.dp).then(
            if (tag != null) Modifier.testTag(tag) else Modifier
        ),
        shape = RoundedCornerShape(16.dp),
        color = Panel,
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(shape = CircleShape, color = tint.copy(alpha = 0.14f)) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(9.dp).size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(label, color = TextPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(description, color = TextMuted, style = MaterialTheme.typography.bodySmall, maxLines = 2)
            }
        }
    }
}

@Composable
fun ShortcutRow(
    items: List<Triple<String, String, ImageVector>>,
    onClick: (String) -> Unit,
    tags: Map<String, String> = emptyMap()
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (label, description, icon) ->
                    ShortcutTile(label, description, icon, tag = tags[label],
                        modifier = Modifier.weight(1f), onClick = { onClick(label) })
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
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
        // Wider than the platform default so long forms are comfortable on phones.
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).widthIn(max = 560.dp),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
                error?.let {
                    Text(it, color = Negative, style = MaterialTheme.typography.bodyMedium)
                }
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
            }) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(17.dp), strokeWidth = 2.dp, color = Champagne)
                    Spacer(Modifier.width(8.dp))
                    Text("Menyimpan…", color = Champagne)
                } else {
                    Text(confirmLabel, color = Champagne, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text("Batal", color = TextMuted) }
        },
        shape = RoundedCornerShape(22.dp),
        containerColor = Panel,
        titleContentColor = TextPrimary,
        textContentColor = TextMuted
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    confirmLabel: String = "Lanjutkan",
    onConfirm: suspend () -> Unit
) {
    FormDialog(title, onDismiss, onConfirm, confirmLabel = confirmLabel) {
        Text(message, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Champagne,
    focusedLabelColor = Champagne,
    cursorColor = Champagne,
    unfocusedBorderColor = OutlineSubtle,
    focusedTrailingIconColor = Champagne,
    unfocusedTrailingIconColor = TextMuted
)

/**
 * Text input. Number fields warn while the user types something ambiguous such as "1.500",
 * instead of guessing whether it means 1,5 or 1500.
 */
@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    number: Boolean = false,
    secret: Boolean = false,
    hint: String? = null
) {
    val ambiguous = number && Input.isAmbiguous(value)
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        isError = ambiguous,
        supportingText = when {
            ambiguous -> ({ Text("Pakai koma untuk desimal (12,5) atau tulis tanpa titik (12500).") })
            hint != null -> ({ Text(hint) })
            else -> null
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = when {
                secret -> KeyboardType.NumberPassword
                number -> KeyboardType.Decimal
                else -> KeyboardType.Text
            }
        ),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = fieldColors()
    )
}

/**
 * Date input backed by the Material date picker. [value] is ISO yyyy-mm-dd or blank;
 * the field shows a readable date such as "17 Des 2026".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(value: String, onChange: (String) -> Unit, label: String, optional: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    val epochDay = runCatching { LocalDate.parse(value).toEpochDay() }.getOrNull()
    val interaction = remember { MutableInteractionSource() }
    LaunchedEffect(interaction) {
        interaction.interactions.collect { if (it is PressInteraction.Release) open = true }
    }
    OutlinedTextField(
        value = epochDay?.let(Input::displayDate) ?: "",
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        placeholder = { Text(if (optional) "Tidak diisi" else "Pilih tanggal") },
        singleLine = true,
        interactionSource = interaction,
        trailingIcon = {
            if (optional && epochDay != null) {
                IconButton(onClick = { onChange("") }) { Icon(Icons.Rounded.Close, contentDescription = "Hapus tanggal") }
            } else {
                IconButton(onClick = { open = true }) { Icon(Icons.Outlined.CalendarMonth, contentDescription = "Pilih tanggal") }
            }
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = fieldColors()
    )
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = epochDay?.let { it * MILLIS_PER_DAY })
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(Input.date(Math.floorDiv(it, MILLIS_PER_DAY))) }
                    open = false
                }) { Text("Pilih", color = Champagne, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Batal", color = TextMuted) } }
        ) {
            DatePicker(state = state, showModeToggle = true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Picker(label: String, options: List<T>, selected: T?, text: (T) -> String, onSelect: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.let(text) ?: "Pilih…",
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (options.isEmpty()) {
                DropdownMenuItem(text = { Text("Belum ada pilihan", color = TextMuted) }, onClick = { expanded = false }, enabled = false)
            }
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(text(option), maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    onClick = { onSelect(option); expanded = false }
                )
            }
        }
    }
}

/** A line already added to a draft (recipe ingredient, PO line) that can be removed with ✕. */
@Composable
fun DraftLine(text: String, onRemove: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = PanelElevated
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = "Hapus $text", tint = TextMuted)
            }
        }
    }
}

/** Inline secondary action inside a form, e.g. "Tambah ke resep". */
@Composable
fun InlineAction(text: String, icon: ImageVector = Icons.Rounded.Add, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = Champagne)
        Spacer(Modifier.width(6.dp))
        Text(text, color = Champagne, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun FormNote(text: String, color: Color = TextMuted) {
    Text(text, color = color, style = MaterialTheme.typography.bodySmall)
}

@Composable
fun SectionTabs(titles: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    ScrollableTabRow(
        selectedTabIndex = selected.coerceIn(titles.indices),
        edgePadding = 12.dp,
        containerColor = Ink,
        contentColor = Champagne,
        divider = { HorizontalDivider(color = OutlineSubtle) }
    ) {
        titles.forEachIndexed { index, title ->
            Tab(
                selected = index == selected,
                onClick = { onSelect(index) },
                modifier = Modifier.testTag("tab_$title"),
                text = {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        fontWeight = if (index == selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                },
                selectedContentColor = Champagne,
                unselectedContentColor = TextMuted
            )
        }
    }
}
