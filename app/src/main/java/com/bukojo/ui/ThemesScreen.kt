package com.bukojo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.bukojo.ui.theme.BUKO_THEMES
import com.bukojo.ui.theme.BukoTheme

// Pick your look: light/dark (manual, not the system setting) + the page you write on.
// Both apply live and are remembered across launches.
@Composable
fun ThemesScreen(
    current: String,
    dark: Boolean,
    onBack: () -> Unit,
    onSelect: (String) -> Unit,
    onToggleDark: (Boolean) -> Unit,
    onNav: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        ScreenHeader("Themes", onBack, current = "themes", onNav = onNav)

        Kicker("Appearance")
        // Comfy selected tint — the M3-default FilterChip container is lavender (violates the
        // "no purple anywhere" rule), so pin it to terracotta primary with a cream label.
        val chipColors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        )
        Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 6.dp)) {
            FilterChip(selected = !dark, onClick = { onToggleDark(false) }, label = { Text("Light") }, colors = chipColors)
            Spacer(Modifier.width(10.dp))
            FilterChip(selected = dark, onClick = { onToggleDark(true) }, label = { Text("Dark") }, colors = chipColors)
        }

        Kicker("Paper")
        LazyColumn(Modifier.fillMaxSize()) {
            items(BUKO_THEMES, key = { it.id }) { theme ->
                ThemeRow(theme, selected = theme.id == current) { onSelect(theme.id) }
            }
        }
    }
}

@Composable
private fun ThemeRow(theme: BukoTheme, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant
        else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            // a little page preview
            val dotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
            Box(
                Modifier
                    .size(46.dp, 60.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
            ) {
                if (theme.lightBackdrop != null) {
                    Image(
                        painter = painterResource(theme.lightBackdrop),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    // plain = dotted paper: hint the dot grid so the preview isn't a blank box
                    Canvas(Modifier.fillMaxSize()) {
                        val gap = 7.dp.toPx()
                        var y = gap
                        while (y < size.height) {
                            var x = gap
                            while (x < size.width) {
                                drawCircle(dotColor, radius = 0.9.dp.toPx(), center = Offset(x, y))
                                x += gap
                            }
                            y += gap
                        }
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(theme.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    theme.blurb,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selected) {
                Text("✓", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
