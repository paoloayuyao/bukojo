package com.bukojo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.bukojo.data.Entry
import com.bukojo.data.EntryDao
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun CollectionsScreen(dao: EntryDao, onBack: () -> Unit, onOpen: (String) -> Unit, onNav: (String) -> Unit) {
    val names by remember { dao.collections() }.collectAsState(emptyList())
    var newName by rememberSaveable { mutableStateOf("") }

    fun create() {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            newName = ""
            onOpen(trimmed)
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        ScreenHeader("Collections", onBack, current = "collections", onNav = onNav)
        LazyColumn(Modifier.weight(1f)) {
            if (names.isEmpty()) {
                item {
                    Text(
                        "No collections yet — books to read, project plans, anything worth its own page.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
            items(names, key = { it }) { name ->
                CollectionRow(name, dao) { onOpen(name) }
            }
        }
        // ponytail: a collection exists once it has an entry — no empty-collection bookkeeping
        Surface(color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 8.dp) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = newName,
                    onValueChange = { newName = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("New collection") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { create() }),
                )
                Spacer(Modifier.width(4.dp))
                TextButton(onClick = { create() }) { Text("Create") }
            }
        }
    }
}

// A collection reads as an openable page: a terracotta tab, the name, its item count, and a
// chevron, with a hairline divider below. Count comes from the existing per-collection query
// (one light Flow per row — fine for a handful of collections).
@Composable
private fun CollectionRow(name: String, dao: EntryDao, onOpen: () -> Unit) {
    val items by remember(name) { dao.forCollection(name) }.collectAsState(emptyList())
    val count = items.size
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(4.dp).height(22.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(14.dp))
        Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            when (count) {
                0 -> "empty"
                1 -> "1 item"
                else -> "$count items"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(10.dp))
        Text("›", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(
        Modifier.padding(start = 38.dp, end = 20.dp),
        color = MaterialTheme.colorScheme.outline,
    )
}

@Composable
fun CollectionDetailScreen(name: String, dao: EntryDao, onBack: () -> Unit, onRenamed: (String) -> Unit, onNav: (String) -> Unit) {
    val entries by remember(name) { dao.forCollection(name) }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var renaming by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        ScreenHeader(name, onBack, backLabel = "‹", current = "collections", onNav = onNav) {
            TextButton(onClick = { renaming = true }) { Text("Rename") }
        }
        LazyColumn(Modifier.weight(1f)) {
            items(entries, key = { it.id }) { EntryRow(it, dao) }
        }
        InputRow { text, type ->
            scope.launch {
                dao.insert(
                    Entry(text = text, type = type, date = LocalDate.now().toEpochDay(), collection = name)
                )
            }
        }
    }

    if (renaming) {
        var newName by remember { mutableStateOf(name) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Rename collection") },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = newName.trim()
                    if (trimmed.isNotEmpty() && trimmed != name) {
                        scope.launch { dao.renameCollection(name, trimmed) }
                        onRenamed(trimmed)
                    }
                    renaming = false
                }) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("Cancel") } },
        )
    }
}
