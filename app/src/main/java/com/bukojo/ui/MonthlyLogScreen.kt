package com.bukojo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukojo.data.BulletState
import com.bukojo.data.BulletType
import com.bukojo.data.Entry
import com.bukojo.data.EntryDao
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy")

@Composable
fun MonthlyLogScreen(dao: EntryDao, onBack: () -> Unit, onOpenDay: (LocalDate) -> Unit, onNav: (String) -> Unit) {
    var monthStr by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val month = YearMonth.parse(monthStr)
    val entries by remember(month) {
        dao.forRange(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())
    }.collectAsState(emptyList())
    var reviewing by rememberSaveable { mutableStateOf(false) }
    var showHandled by rememberSaveable { mutableStateOf(false) }

    if (reviewing) {
        // Snapshot the open tasks once so acting on one doesn't reshuffle the deck mid-review.
        val openTasks = remember {
            entries.filter { it.type == BulletType.TASK && it.state == BulletState.OPEN }
        }
        ReviewFlow(openTasks, dao, month) { reviewing = false }
        return
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("‹ Days") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { monthStr = month.minusMonths(1).toString() }) { Text("‹") }
            Text(month.atDay(1).format(monthFormat), style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { monthStr = month.plusMonths(1).toString() }) { Text("›") }
            NavMenu(current = "month", onNav = onNav)
        }
        HorizontalDivider(
            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.outline,
        )

        LazyColumn(Modifier.weight(1f)) {
            val today = LocalDate.now()
            items((1..month.lengthOfMonth()).toList(), key = { it }) { day ->
                val date = month.atDay(day)
                val events = entries.filter {
                    it.date == date.toEpochDay() && it.type == BulletType.EVENT && it.state != BulletState.STRUCK
                }
                val hasEvents = events.isNotEmpty()
                val isToday = date == today
                // Empty days recede to a faint ledger; days with events (and today) carry weight.
                val labelColor = when {
                    isToday -> MaterialTheme.colorScheme.primary
                    hasEvents -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                }
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { onOpenDay(date) }
                        .padding(
                            horizontal = 20.dp,
                            vertical = if (hasEvents || isToday) 5.dp else 1.5.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "$day ${date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = labelColor,
                        fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.width(48.dp),
                    )
                    if (hasEvents) {
                        // Show the first event; a muted "+N" stands in for the rest so a busy
                        // day never clips silently. Tap into the day for the full list.
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                events.first().text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (events.size > 1) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "+${events.size - 1}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }

            val tasks = entries.filter { it.type == BulletType.TASK }
            val openTasks = tasks.filter { it.state == BulletState.OPEN }
            val handledTasks = tasks.filter { it.state != BulletState.OPEN }

            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("TASKS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                    TextButton(onClick = { reviewing = true }) {
                        Text(if (openTasks.isEmpty()) "Review month" else "Review ${openTasks.size} open ›")
                    }
                }
            }

            if (tasks.isEmpty()) {
                item {
                    Text(
                        "No tasks this month",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            } else {
                // Count summary — open first, then only the states that actually occur.
                item {
                    val doneN = tasks.count { it.state == BulletState.DONE }
                    val movedN = tasks.count { it.state == BulletState.MIGRATED || it.state == BulletState.SCHEDULED }
                    val struckN = tasks.count { it.state == BulletState.STRUCK }
                    val parts = buildList {
                        add("${openTasks.size} open")
                        if (doneN > 0) add("$doneN done")
                        if (movedN > 0) add("$movedN moved")
                        if (struckN > 0) add("$struckN struck")
                    }
                    Text(
                        parts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp),
                    )
                }
                // The live review set — its own raised panel.
                item {
                    if (openTasks.isEmpty()) {
                        Text(
                            "No open tasks — all handled.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    } else {
                        TaskPanel {
                            openTasks.forEach { EntryRow(it, dao) }
                        }
                    }
                }

                // Handled tasks fold away by default — their own quieter panel.
                if (handledTasks.isNotEmpty()) {
                    item {
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { showHandled = !showHandled }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                (if (showHandled) "Hide handled" else "Show ${handledTasks.size} handled") +
                                    (if (showHandled) "  ▴" else "  ▾"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (showHandled) {
                        item {
                            TaskPanel {
                                handledTasks.forEach { EntryRow(it, dao) }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun ReviewFlow(tasks: List<Entry>, dao: EntryDao, month: YearMonth, onDone: () -> Unit) {
    var idx by rememberSaveable { mutableIntStateOf(0) }
    var picker by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()

    if (idx >= tasks.size) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Month reviewed", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                if (tasks.isEmpty()) "No open tasks to review." else "All ${tasks.size} open tasks handled.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onDone) { Text("Done") }
        }
        return
    }

    val entry = tasks[idx]
    fun moveTo(target: LocalDate, newState: BulletState) {
        scope.launch {
            dao.update(entry.copy(state = newState))
            dao.insert(entry.copy(id = 0, state = BulletState.OPEN, date = target.toEpochDay()))
        }
        idx++
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("${idx + 1} of ${tasks.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Text("• ${entry.text}", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text("Does this still matter?", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { moveTo(maxOf(month.plusMonths(1).atDay(1), today), BulletState.MIGRATED) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("> Migrate to next month") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { picker = true }, modifier = Modifier.fillMaxWidth()) {
            Text("< Schedule for a date")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                scope.launch { dao.update(entry.copy(state = BulletState.STRUCK)) }
                idx++
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Strike — no longer matters") }
        Spacer(Modifier.height(24.dp))
        TextButton(onClick = onDone) { Text("Stop reviewing") }
    }

    if (picker) {
        PickDateDialog(
            initial = today,
            onDismiss = { picker = false },
            onPick = { picker = false; moveTo(it, BulletState.SCHEDULED) },
        )
    }
}

// A bordered, transparent-filled card that groups a set of task rows so open vs handled
// read as separate outlines while the themed page backdrop shows through. The rows bring
// their own inset, so the panel just supplies the border.
@Composable
private fun TaskPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(content = content)
    }
}
