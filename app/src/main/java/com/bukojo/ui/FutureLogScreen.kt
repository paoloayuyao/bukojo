package com.bukojo.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bukojo.data.BulletState
import com.bukojo.data.Entry
import com.bukojo.data.EntryDao
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy")
private val rangeFormat = DateTimeFormatter.ofPattern("MMM yyyy")

// A rendered block: a month that has upcoming items, or a collapsed run of clear months.
private sealed interface FlBlock {
    data class Month(val month: YearMonth, val entries: List<Entry>) : FlBlock
    data class Clear(val months: List<YearMonth>) : FlBlock
}

// Analog future log: the twelve months AHEAD (the current month lives on Daily/Month), showing
// only still-open items. Empty months collapse so the plan reads at a glance. Entries arrive
// via "< Schedule".
@Composable
fun FutureLogScreen(dao: EntryDao, onBack: () -> Unit, onOpenDay: (LocalDate) -> Unit, onNav: (String) -> Unit) {
    val today = remember { LocalDate.now() }
    val start = remember { YearMonth.from(today).plusMonths(1) }
    val months = remember { (0L..11L).map { start.plusMonths(it) } }
    val entries by remember {
        dao.forRange(start.atDay(1).toEpochDay(), months.last().atEndOfMonth().toEpochDay())
    }.collectAsState(emptyList())

    // Group still-open items by month, then fold empty months into collapsed "clear" runs.
    val blocks = remember(entries) {
        val byMonth = entries
            .filter { it.state == BulletState.OPEN }
            .groupBy { YearMonth.from(LocalDate.ofEpochDay(it.date)) }
        buildList {
            val clear = ArrayList<YearMonth>()
            months.forEach { m ->
                val es = byMonth[m].orEmpty().sortedBy { it.date }
                if (es.isEmpty()) {
                    clear.add(m)
                } else {
                    if (clear.isNotEmpty()) { add(FlBlock.Clear(clear.toList())); clear.clear() }
                    add(FlBlock.Month(m, es))
                }
            }
            if (clear.isNotEmpty()) add(FlBlock.Clear(clear.toList()))
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        ScreenHeader("Future log", onBack, current = "future", onNav = onNav)
        LazyColumn(Modifier.fillMaxSize()) {
            blocks.forEach { block ->
                when (block) {
                    is FlBlock.Clear -> item(key = "clear-${block.months.first()}") {
                        ClearMonthsLine(block.months)
                    }
                    is FlBlock.Month -> {
                        item(key = "m-${block.month}") { Kicker(block.month.atDay(1).format(monthFormat)) }
                        block.entries.forEachIndexed { i, entry ->
                            val prevDay = if (i == 0) -1
                            else LocalDate.ofEpochDay(block.entries[i - 1].date).dayOfMonth
                            item(key = entry.id) {
                                FutureEntry(LocalDate.ofEpochDay(entry.date), prevDay, entry, dao, onOpenDay)
                            }
                        }
                    }
                }
            }
        }
    }
}

// One entry row. The weekday+day sits in a left column, blanked when it repeats the entry above
// so multiple items on the same day read as a group.
@Composable
private fun FutureEntry(date: LocalDate, prevDay: Int, entry: Entry, dao: EntryDao, onOpenDay: (LocalDate) -> Unit) {
    val showDay = date.dayOfMonth != prevDay
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (showDay) "${date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${date.dayOfMonth}" else "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .width(72.dp)
                .padding(start = 20.dp)
                .clickable { onOpenDay(date) },
        )
        Box(Modifier.weight(1f)) { EntryRow(entry, dao) }
    }
}

// A quiet line standing in for one or more months with nothing scheduled.
@Composable
private fun ClearMonthsLine(months: List<YearMonth>) {
    val label = if (months.size == 1) {
        months.first().atDay(1).format(monthFormat)
    } else {
        "${months.first().atDay(1).format(rangeFormat)} – ${months.last().atDay(1).format(rangeFormat)}"
    }
    Text(
        "$label · nothing scheduled",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
    )
}
