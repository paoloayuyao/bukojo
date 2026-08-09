package com.bukojo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

// Deliberately no dynamicColor: the comfy identity overrides Material You by default.
// Everything is expressed through colorScheme + the Material type scale, so a dynamic /
// dark variant can be added later without touching call sites.
@Composable
fun BukojoTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (dark) BukoDark else BukoLight,
        typography = BukoTypography,
        shapes = BukoShapes,
        content = content,
    )
}
