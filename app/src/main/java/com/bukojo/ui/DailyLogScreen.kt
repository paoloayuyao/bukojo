package com.bukojo.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.bukojo.data.BulletState
import com.bukojo.data.BulletType
import com.bukojo.data.Entry
import com.bukojo.data.EntryDao
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Pager page N maps to a fixed date so page/date math is stable across recompositions.
const val PAGE_TODAY = 3650
const val PAGE_COUNT = PAGE_TODAY + 3651 // ~10 years back, ~10 years forward

fun pageToDate(page: Int, today: LocalDate): LocalDate =
    today.plusDays((page - PAGE_TODAY).toLong())

val BulletType.glyph: String
    get() = when (this) { BulletType.TASK -> "•"; BulletType.EVENT -> "○"; BulletType.NOTE -> "–" }

private val headerFormat = DateTimeFormatter.ofPattern("EEEE · MMM d, yyyy")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DailyLogScreen(dao: EntryDao) {
    val today = remember { LocalDate.now() }
    val pagerState = rememberPagerState(initialPage = PAGE_TODAY) { PAGE_COUNT }
    val scope = rememberCoroutineScope()
    val currentDate = pageToDate(pagerState.currentPage, today)

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (currentDate == today) "Today" else currentDate.format(headerFormat),
                style = MaterialTheme.typography.titleLarge,
            )
            if (currentDate != today) {
                TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(PAGE_TODAY) } }) {
                    Text("Today")
                }
            }
        }
        if (currentDate == today) {
            Text(
                currentDate.format(headerFormat),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        HorizontalPager(pagerState, Modifier.weight(1f)) { page ->
            DayPage(dao, pageToDate(page, today))
        }

        InputRow { text, type ->
            scope.launch {
                dao.insert(Entry(text = text, type = type, date = currentDate.toEpochDay()))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DayPage(dao: EntryDao, date: LocalDate) {
    val entries by remember(date) { dao.forDate(date.toEpochDay()) }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()

    if (entries.isEmpty()) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Nothing logged", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)) {
        items(entries, key = { it.id }) { entry ->
            val done = entry.state == BulletState.DONE
            Row(
                Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            if (entry.type == BulletType.TASK) scope.launch {
                                dao.update(entry.copy(state = if (done) BulletState.OPEN else BulletState.DONE))
                            }
                        },
                        // ponytail: long-press = delete; Phase 2 replaces this with the migrate/schedule/strike menu
                        onLongClick = { scope.launch { dao.delete(entry) } },
                    )
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (done) "✕" else entry.type.glyph,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.width(28.dp),
                )
                Text(
                    entry.text,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun InputRow(onAdd: (String, BulletType) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(BulletType.TASK) }

    fun submit() {
        val trimmed = text.trim()
        if (trimmed.isNotEmpty()) {
            onAdd(trimmed, type)
            text = ""
        }
    }

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = {
            type = BulletType.entries[(type.ordinal + 1) % BulletType.entries.size]
        }) {
            Text(type.glyph, style = MaterialTheme.typography.titleLarge)
        }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            placeholder = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
        )
        TextButton(onClick = { submit() }) { Text("Add") }
    }
}
