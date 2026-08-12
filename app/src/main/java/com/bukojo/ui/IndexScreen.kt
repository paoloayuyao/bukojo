package com.bukojo.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bukojo.data.EntryDao
import com.bukojo.data.fromJson
import com.bukojo.data.toJson
import com.bukojo.data.toMarkdown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    onNav: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val collections by remember { dao.collections() }.collectAsState(emptyList())
    val dates by remember { dao.journalDates() }.collectAsState(emptyList())
    val results by remember(query) { dao.search(query) }.collectAsState(emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun exportTo(uri: android.net.Uri?, render: (List<com.bukojo.data.Entry>) -> String) {
        uri ?: return
        scope.launch(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(render(dao.all()).toByteArray())
            }
        }
    }

    val exportJson = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { exportTo(it, ::toJson) }
    val exportMd = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { exportTo(it, ::toMarkdown) }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val message = try {
                val text = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                    .decodeToString()
                val entries = fromJson(text)
                dao.insertAll(entries)
                "Imported ${entries.size} entries"
            } catch (e: Exception) {
                "Import failed: not a bukojo backup"
            }
            withContext(Dispatchers.Main) { Toast.makeText(context, message, Toast.LENGTH_LONG).show() }
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        ScreenHeader("Index", onBack, current = "index", onNav = onNav)
        TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("Search the journal") },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )

        if (query.isBlank()) {
            val months = dates.groupBy { YearMonth.from(LocalDate.ofEpochDay(it)) }
                .toSortedMap(compareByDescending { it })
            LazyColumn(Modifier.fillMaxSize()) {
                if (collections.isEmpty() && months.isEmpty()) {
                    item {
                        Text(
                            "Nothing indexed yet — months and collections gather here as you write.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
                if (collections.isNotEmpty()) {
                    item { SectionHeader("Collections") }
                    items(collections, key = { "c$it" }) { name ->
                        CollectionIndexRow(name, dao, onClick = { onOpenCollection(name) })
                    }
                }
                if (months.isNotEmpty()) {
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
                item { SectionHeader("Backup") }
                item {
                    val stamp = LocalDate.now().toString()
                    Row(Modifier.padding(horizontal = 8.dp)) {
                        TextButton(onClick = { exportJson.launch("bukojo-$stamp.json") }) { Text("Export JSON") }
                        TextButton(onClick = { exportMd.launch("bukojo-$stamp.md") }) { Text("Export Markdown") }
                        // import only ever adds entries — it cannot overwrite or delete
                        TextButton(onClick = { importJson.launch(arrayOf("application/json")) }) { Text("Import") }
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
private fun SectionHeader(title: String) = Kicker(title)

// A collection row in the index echoes the Collections screen's openable-page feel — its item
// count comes from the same per-collection query (one light Flow per row).
@Composable
private fun CollectionIndexRow(name: String, dao: EntryDao, onClick: () -> Unit) {
    val items by remember(name) { dao.forCollection(name) }.collectAsState(emptyList())
    IndexRow(
        name,
        when (items.size) {
            0 -> "empty"
            1 -> "1 item"
            else -> "${items.size} items"
        },
        onClick,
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
            Text(count, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
        }
        Text("›", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(
        Modifier.padding(horizontal = 20.dp),
        color = MaterialTheme.colorScheme.outline,
    )
}
