package com.bukojo.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.bukojo.ui.theme.LocalBukoTheme
import com.bukojo.ui.theme.LocalDarkTheme

// A consistent screen header across the nav/detail screens: back link, title, an
// optional trailing action, and a hairline "page rule" underneath.
@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    backLabel: String = "‹ Days",
    current: String = "",
    onNav: ((String) -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onBack) { Text(backLabel) }
        Spacer(Modifier.width(4.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        trailing()
        if (onNav != null) NavMenu(current, onNav)
    }
    HorizontalDivider(
        Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.outline,
    )
}

private val NAV_DESTINATIONS = listOf(
    "month" to "Month",
    "future" to "Future log",
    "collections" to "Collections",
    "index" to "Index",
    "themes" to "Themes",
    "tips" to "Tip jar",
)

// The shared nav dropdown (☰). Dropping it on every screen's header means you can jump
// straight to any section instead of routing back through Daily. Omits the current screen.
@Composable
fun NavMenu(current: String, onNav: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) { Text("☰") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            NAV_DESTINATIONS.forEach { (key, label) ->
                if (key != current) {
                    DropdownMenuItem(text = { Text(label) }, onClick = { open = false; onNav(key) })
                }
            }
        }
    }
}

// Section eyebrow — small, uppercase, sage. The editorial rhythm cue between list groups.
@Composable
fun Kicker(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.tertiary,
        modifier = modifier.padding(start = 20.dp, top = 22.dp, bottom = 6.dp),
    )
}

// Faint page backdrop for the active theme — picks the light or dark art automatically,
// and draws nothing for the "plain" theme (null backdrop). Reusable on every screen.
@Composable
fun PageBackdrop(modifier: Modifier = Modifier, alpha: Float = 0.35f) {
    val theme = LocalBukoTheme.current
    val dark = LocalDarkTheme.current
    val res = if (dark) theme.darkBackdrop else theme.lightBackdrop
    if (res != null) {
        Image(
            painter = painterResource(res),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            // Dark Bloom reads louder against a near-black page — ghost it a touch fainter so it
            // stays a whisper. ponytail: 0.72 multiplier, eyeball on-device and tune if needed.
            alpha = if (dark) alpha * 0.72f else alpha,
        )
    }
}
