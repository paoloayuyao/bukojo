package com.bukojo.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.bukojo.data.BulletState
import com.bukojo.data.BulletType
import com.bukojo.data.Entry
import com.bukojo.data.EntryDao
import kotlinx.coroutines.launch
import java.time.LocalDate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import com.bukojo.ui.theme.Amber
import com.bukojo.ui.theme.AmberD

// Analog ">": the task moves forward to the nearest upcoming page.
fun migrateTarget(entryDate: LocalDate, today: LocalDate): LocalDate =
    maxOf(today, entryDate.plusDays(1))

val Entry.glyph: String
    get() = when (state) {
        BulletState.DONE -> "✕"
        BulletState.MIGRATED -> ">"
        BulletState.SCHEDULED -> "<"
        else -> when (type) { BulletType.TASK -> "•"; BulletType.EVENT -> "○"; BulletType.NOTE -> "–" }
    }

// Analog-faithful tint: task = ink, event = sage, note = muted, closed/in-transit = faded.
// Maps onto M3 slots so it flips for dark mode for free.
@Composable
private fun bulletColor(entry: Entry): Color = when {
    entry.state != BulletState.OPEN -> MaterialTheme.colorScheme.onSurfaceVariant
    entry.type == BulletType.EVENT -> MaterialTheme.colorScheme.tertiary
    entry.type == BulletType.NOTE -> MaterialTheme.colorScheme.secondary
    else -> MaterialTheme.colorScheme.onSurface
}

@Composable
private fun signifierColor(s: String?): Color = when (s) {
    "*" -> MaterialTheme.colorScheme.primary                 // priority → terracotta
    "!" -> if (isSystemInDarkTheme()) AmberD else Amber      // inspiration → warm amber
    else -> Color.Transparent
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EntryRow(entry: Entry, dao: EntryDao, modifier: Modifier = Modifier) {
    var menu by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()

    fun moveTo(target: LocalDate, newState: BulletState) = scope.launch {
        dao.update(entry.copy(state = newState))
        // the forward copy always lands on a journal page, even from a collection
        dao.insert(entry.copy(id = 0, state = BulletState.OPEN, date = target.toEpochDay(), collection = null))
    }

    val inactive = entry.state != BulletState.OPEN
    // modifier lets a caller size the row (e.g. the daily dot-grid cell); CenterStart
    // then keeps the text vertically centered within that height. Default = no change.
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {
                        if (entry.type == BulletType.TASK && (entry.state == BulletState.OPEN || entry.state == BulletState.DONE)) {
                            scope.launch {
                                dao.update(entry.copy(state = if (inactive) BulletState.OPEN else BulletState.DONE))
                            }
                        }
                    },
                    onLongClick = { menu = true },
                )
                // 13+13 = 26dp = one dot-gap, so a row is always a whole number of gaps tall
                // (single = 2 gaps, 2-line = 3, 3-line = 4) → every line lands on the dot grid.
                .padding(start = (20 + entry.indent * 24).dp, end = 20.dp, top = 13.dp, bottom = 13.dp),
            // Top-align so the bullet/signifier sit on the FIRST line of a wrapped entry
            // (bujo convention), not centered on the whole block.
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                entry.signifier ?: "",
                style = MaterialTheme.typography.titleMedium,
                color = signifierColor(entry.signifier),
                modifier = Modifier.width(18.dp),
            )
            Text(entry.glyph, style = MaterialTheme.typography.titleMedium, color = bulletColor(entry), modifier = Modifier.width(28.dp))
            Text(
                entry.text,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (entry.state == BulletState.DONE || entry.state == BulletState.STRUCK)
                    TextDecoration.LineThrough else null,
                color = if (inactive) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
            )
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            if (entry.state == BulletState.OPEN) {
                if (entry.type == BulletType.TASK) {
                    DropdownMenuItem(text = { Text("> Migrate") }, onClick = {
                        menu = false
                        moveTo(migrateTarget(LocalDate.ofEpochDay(entry.date), today), BulletState.MIGRATED)
                    })
                }
                DropdownMenuItem(text = { Text("< Schedule…") }, onClick = { menu = false; picker = true })
                DropdownMenuItem(text = { Text("Strike") }, onClick = {
                    menu = false
                    scope.launch { dao.update(entry.copy(state = BulletState.STRUCK)) }
                })
                DropdownMenuItem(text = { Text(if (entry.signifier == "*") "Clear priority" else "* Priority") }, onClick = {
                    menu = false
                    scope.launch { dao.update(entry.copy(signifier = if (entry.signifier == "*") null else "*")) }
                })
                DropdownMenuItem(text = { Text(if (entry.signifier == "!") "Clear inspiration" else "! Inspiration") }, onClick = {
                    menu = false
                    scope.launch { dao.update(entry.copy(signifier = if (entry.signifier == "!") null else "!")) }
                })
                DropdownMenuItem(text = { Text(if (entry.indent > 0) "Outdent" else "Indent") }, onClick = {
                    menu = false
                    scope.launch { dao.update(entry.copy(indent = if (entry.indent > 0) 0 else 1)) }
                })
            } else {
                DropdownMenuItem(text = { Text("Reopen") }, onClick = {
                    // ponytail: reopening a migrated/scheduled entry leaves its forward copy in
                    // place — dedupe is the user's call, same as ink on paper
                    menu = false
                    scope.launch { dao.update(entry.copy(state = BulletState.OPEN)) }
                })
            }
            DropdownMenuItem(text = { Text("Delete") }, onClick = {
                menu = false
                scope.launch { dao.delete(entry) }
            })
        }
    }
    if (picker) {
        PickDateDialog(
            initial = today,
            onDismiss = { picker = false },
            onPick = { picker = false; moveTo(it, BulletState.SCHEDULED) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickDateDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.toEpochDay() * 86_400_000L)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(it / 86_400_000L)) }
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) { DatePicker(state) }
}
