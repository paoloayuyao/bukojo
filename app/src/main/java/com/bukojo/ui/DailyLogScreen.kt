package com.bukojo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import android.content.Context
import com.bukojo.R
import com.bukojo.data.BulletType
import com.bukojo.data.Entry
import com.bukojo.data.EntryDao
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// Pager page N maps to a fixed date so page/date math is stable across recompositions.
const val PAGE_TODAY = 3650
const val PAGE_COUNT = PAGE_TODAY + 3651 // ~10 years back, ~10 years forward

fun pageToDate(page: Int, today: LocalDate): LocalDate =
    today.plusDays((page - PAGE_TODAY).toLong())

val BulletType.glyph: String
    get() = when (this) { BulletType.TASK -> "•"; BulletType.EVENT -> "○"; BulletType.NOTE -> "–" }

private val headerFormat = DateTimeFormatter.ofPattern("EEEE · MMM d, yyyy")

// Dense dot grid. DOT_GAP = spacing (kept dense, ~the original); ROW_H = entry-row height =
// 2 gaps, so a text line occupies the middle gap and sits centered between two dot rows.
private val DOT_GAP = 26.dp
private val ROW_H = 52.dp

@Composable
fun DailyLogScreen(dao: EntryDao, startDate: LocalDate? = null, onNav: (String) -> Unit) {
    val today = remember { LocalDate.now() }
    val startPage = PAGE_TODAY + (startDate?.toEpochDay()?.minus(today.toEpochDay())?.toInt() ?: 0)
    val pagerState = rememberPagerState(initialPage = startPage) { PAGE_COUNT }
    val scope = rememberCoroutineScope()
    val currentDate = pageToDate(pagerState.currentPage, today)

    // Back on a swiped day returns to today rather than exiting the app; on today itself this is
    // disabled so the system default (leave the app) applies.
    BackHandler(enabled = pagerState.currentPage != PAGE_TODAY) {
        scope.launch { pagerState.animateScrollToPage(PAGE_TODAY) }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (currentDate == today) "Today" else currentDate.format(headerFormat),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.weight(1f))
            if (currentDate != today) {
                TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(PAGE_TODAY) } }) {
                    Text("Today")
                }
            }
            NavMenu(current = "daily", onNav = onNav)
        }
        if (currentDate == today) {
            Text(
                currentDate.format(headerFormat),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        HorizontalDivider(
            Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            color = MaterialTheme.colorScheme.outline,
        )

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

@Composable
private fun DayPage(dao: EntryDao, date: LocalDate) {
    // null = not loaded yet; empty list = genuinely a clean page. Distinguishing them stops the
    // "A clean page" empty state flashing over a full day for a frame on cold start / day-swipe.
    val entries by remember(date) { dao.forDate(date.toEpochDay()) }.collectAsState(null)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("bukojo", Context.MODE_PRIVATE) }
    var dismissedDay by remember { mutableStateOf(prefs.getLong("reflectionDay", -1)) }
    val listState = rememberLazyListState()

    // Analog PM reflection: a gentle nudge on today's page in the evening, once per day.
    val showReflection = date == LocalDate.now() &&
        LocalTime.now().hour >= 20 &&
        dismissedDay != date.toEpochDay()

    fun settleReflection() {
        prefs.edit().putLong("reflectionDay", date.toEpochDay()).apply()
        dismissedDay = date.toEpochDay()
    }
    fun saveReflection(text: String) {
        scope.launch { dao.insert(Entry(text = text, type = BulletType.NOTE, date = date.toEpochDay())) }
        settleReflection()
    }

    // The day sits on a raised "page" — entries live on paper, not on the window.
    // EXPERIMENT: a faint dot-grid behind the page — bullet-journal "dotted paper" feel.
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
    Surface(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Box(Modifier.fillMaxSize()) {
        // Faint themed page backdrop (Bloom, etc.) ghosted behind the dotted page.
        PageBackdrop(Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().drawBehind {
            // Dense square dot grid. Columns centered (even side margins). Rows are 2 gaps tall
            // (ROW_H) and the grid is phased so a dot row lands on each text line's top and
            // bottom edge — the text sits centered between two dot rows, never on one.
            val gap = DOT_GAP.toPx()
            val r = 1.2.dp.toPx()
            val inset = 16.dp.toPx()
            val textPad = 13.dp.toPx()   // must match EntryRow's vertical padding
            // Anchor the grid to the ACTUAL top of the first visible row (+ its text padding),
            // then tile by the gap. Every row is a whole number of gaps tall, so a dot row lands
            // on every line's top/bottom edge — robust to wrapped rows and any scroll offset.
            val firstTop = listState.layoutInfo.visibleItemsInfo.firstOrNull()?.offset?.toFloat()
                ?: (6.dp.toPx())
            val anchor = firstTop + textPad
            val usableW = size.width - inset * 2
            val nx = (usableW / gap).toInt() + 1
            val startX = inset + (usableW - (nx - 1) * gap) / 2
            var y = (anchor % gap + gap) % gap
            while (y < size.height) {
                for (i in 0 until nx) {
                    drawCircle(dotColor, r, Offset(startX + i * gap, y))
                }
                y += gap
            }
        }) {
        // Local val so the null-check smart-casts (a `by` delegate can't).
        val loaded = entries
        when {
            loaded == null -> Unit  // still loading: just the blank dotted page, no flash
            loaded.isEmpty() -> {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("🌱", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(10.dp))
                    Text("A clean page.", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(2.dp))
                    Text("Tap below to start the day.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (showReflection) {
                        Spacer(Modifier.height(24.dp))
                        ReflectionCard(onSave = ::saveReflection, onDismiss = ::settleReflection)
                    }
                }
            }
            else -> {
                LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(top = 6.dp, bottom = 6.dp)) {
                    items(loaded, key = { it.id }) { EntryRow(it, dao, Modifier.heightIn(min = ROW_H)) }
                    if (showReflection) {
                        item {
                            Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                ReflectionCard(onSave = ::saveReflection, onDismiss = ::settleReflection)
                            }
                        }
                    }
                }
            }
        }
        }
        }
    }
}

@Composable
private fun ReflectionCard(onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var writing by remember { mutableStateOf(false) }

    // A soft evening callout — sage kicker, gently inviting, once a day after dark.
    Surface(
        onClick = { writing = true },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🌙", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Evening reflection", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                Text("What mattered today?", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (writing) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { writing = false },
            title = { Text("Evening reflection") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("What mattered today?") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = text.trim()
                    if (trimmed.isNotEmpty()) onSave(trimmed)
                    writing = false
                }) { Text("Save as note") }
            },
            dismissButton = {
                TextButton(onClick = { writing = false; onDismiss() }) { Text("Not tonight") }
            },
        )
    }
}

// Kept the name InputRow (CollectionDetail shares it) — it's now the bottom compose bar.
@Composable
fun InputRow(onAdd: (String, BulletType) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(BulletType.TASK) }

    fun submit() {
        val trimmed = text.trim()
        if (trimmed.isNotEmpty()) {
            onAdd(trimmed, type)
            text = ""
        }
    }

    val typeColor = when (type) {
        BulletType.EVENT -> MaterialTheme.colorScheme.tertiary
        BulletType.NOTE -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurface
    }

    // A distinct bottom bar — the "pen tray" you write from.
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 8.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // bullet-type chip — tap to cycle task / event / note (shows the current type)
            Surface(
                onClick = { type = BulletType.entries[(type.ordinal + 1) % BulletType.entries.size] },
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(type.glyph, style = MaterialTheme.typography.titleMedium, color = typeColor)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        type.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Write…") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            Spacer(Modifier.width(4.dp))
            TextButton(onClick = { submit() }) { Text("Add") }
        }
    }
}
