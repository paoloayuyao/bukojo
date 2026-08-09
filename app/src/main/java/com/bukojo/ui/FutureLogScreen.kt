package com.bukojo.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bukojo.data.EntryDao
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy")

// Analog future log: the next 12 months at a glance; entries arrive via "< Schedule".
@Composable
fun FutureLogScreen(dao: EntryDao, onBack: () -> Unit, onOpenDay: (LocalDate) -> Unit) {
    val today = remember { LocalDate.now() }
    val months = remember { (0L..11L).map { YearMonth.from(today).plusMonths(it) } }
    val entries by remember {
        dao.forRange(today.toEpochDay(), months.last().atEndOfMonth().toEpochDay())
    }.collectAsState(emptyList())

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("‹ Days") }
            Spacer(Modifier.width(8.dp))
            Text("Future log", style = MaterialTheme.typography.titleLarge)
        }
        LazyColumn(Modifier.fillMaxSize()) {
            months.forEach { month ->
                item(key = month.toString()) {
                    Text(
                        month.atDay(1).format(monthFormat),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
                val monthEntries = entries.filter {
                    YearMonth.from(LocalDate.ofEpochDay(it.date)) == month
                }
                if (monthEntries.isEmpty()) {
                    item(key = "${month}-empty") {
                        Text(
                            "—",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
                        )
                    }
                }
                monthEntries.forEach { entry ->
                    item(key = entry.id) {
                        val date = LocalDate.ofEpochDay(entry.date)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${date.dayOfMonth}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .width(44.dp)
                                    .padding(start = 20.dp)
                                    .clickable { onOpenDay(date) },
                            )
                            Box(Modifier.weight(1f)) { EntryRow(entry, dao) }
                        }
                    }
                }
            }
        }
    }
}
