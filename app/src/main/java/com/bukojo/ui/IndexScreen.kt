package com.bukojo.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bukojo.data.EntryDao
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy")
private val dayFormat = DateTimeFormatter.ofPattern("MMM d, yyyy")

// The analog index, minus the hand-writing: collections and months as a table of
// contents, plus the search paper can't do.
@Composable
fun IndexScreen(
    dao: EntryDao,
    onBack: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onOpenCollection: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val collections by remember { dao.collections() }.collectAsState(emptyList())
    val dates by remember { dao.journalDates() }.collectAsState(emptyList())
    val results by remember(query) { dao.search(query) }.collectAsState(emptyList())

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("‹ Days") }
            Spacer(Modifier.width(8.dp))
            Text("Index", style = MaterialTheme.typography.titleLarge)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            placeholder = { Text("Search the journal") },
            singleLine = true,
        )

        if (query.isBlank()) {
            val months = dates.groupBy { YearMonth.from(LocalDate.ofEpochDay(it)) }
                .toSortedMap(compareByDescending { it })
            LazyColumn(Modifier.fillMaxSize()) {
                if (collections.isNotEmpty()) {
                    item { SectionHeader("Collections") }
                    items(collections, key = { "c$it" }) { name ->
                        IndexRow(name, "", onClick = { onOpenCollection(name) })
                    }
                }
                item { SectionHeader("Months") }
                months.forEach { (month, entryDates) ->
                    item(key = month.toString()) {
                        IndexRow(
                            month.atDay(1).format(monthFormat),
                            "${entryDates.size}",
                            onClick = { onOpenDay(month.atDay(1)) },
                        )
                    }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                if (results.isEmpty()) {
                    item {
                        Text(
                            "No matches",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
                items(results, key = { it.id }) { entry ->
                    val label = entry.collection ?: LocalDate.ofEpochDay(entry.date).format(dayFormat)
                    Column {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(start = 20.dp, top = 8.dp)
                                .clickable {
                                    entry.collection?.let(onOpenCollection)
                                        ?: onOpenDay(LocalDate.ofEpochDay(entry.date))
                                },
                        )
                        Box { EntryRow(entry, dao) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun IndexRow(title: String, count: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (count.isNotEmpty()) {
            Text(count, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
