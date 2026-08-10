package com.bukojo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
fun MonthlyLogScreen(dao: EntryDao, onBack: () -> Unit) {
    var monthStr by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val month = YearMonth.parse(monthStr)
    val entries by remember(month) {
        dao.forRange(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())
    }.collectAsState(emptyList())
    var reviewing by rememberSaveable { mutableStateOf(false) }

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
        }
        HorizontalDivider(
            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.outline,
        )

        LazyColumn(Modifier.weight(1f)) {
            items((1..month.lengthOfMonth()).toList(), key = { it }) { day ->
                val date = month.atDay(day)
                val events = entries.filter {
                    it.date == date.toEpochDay() && it.type == BulletType.EVENT && it.state != BulletState.STRUCK
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 3.dp)) {
                    Text(
                        "$day ${date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(48.dp),
                    )
                    Text(
                        events.joinToString("; ") { it.text },
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("TASKS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                    TextButton(onClick = { reviewing = true }) { Text("Review month") }
                }
            }
            val tasks = entries.filter { it.type == BulletType.TASK }
            if (tasks.isEmpty()) {
                item {
                    Text(
                        "No tasks this month",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }
            items(tasks, key = { "t${it.id}" }) { EntryRow(it, dao) }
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
