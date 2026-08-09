package com.bukojo.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ── Comfy palette: warm paper + ink, terracotta + sage ──────────────
val Paper = Color(0xFFF5EFE6)        // page background
val PaperCard = Color(0xFFFFFDF9)    // raised surfaces, fields, menus
val PaperSunk = Color(0xFFEFE7DB)    // wells: search box, chips
val Ink = Color(0xFF3D3630)          // primary text
val InkMuted = Color(0xFF8A7D6F)     // secondary text; done/migrated entries
val Line = Color(0xFFE7DDCD)         // hairline dividers & borders
val Terracotta = Color(0xFFC2724F)   // primary accent: priority *, primary actions
val OnTerracotta = Color(0xFFFFF8F2)
val Sage = Color(0xFF8CA678)         // events ○, secondary accent
val Amber = Color(0xFFC99A3F)        // inspiration !

// ── Evening-paper (dark). Warm brown, never pure black. ─────────────
val PaperD = Color(0xFF211E1A)
val PaperCardD = Color(0xFF2A2621)
val PaperSunkD = Color(0xFF322D27)
val InkD = Color(0xFFECE4D6)
val InkMutedD = Color(0xFFA89C8B)
val LineD = Color(0xFF3D372F)
val TerracottaD = Color(0xFFD98C68)
val SageD = Color(0xFF9DB98A)
val AmberD = Color(0xFFD9B45C)

val BukoLight = lightColorScheme(
    primary = Terracotta, onPrimary = OnTerracotta,
    secondary = InkMuted, onSecondary = Paper,
    tertiary = Sage, onTertiary = Paper,
    background = Paper, onBackground = Ink,
    surface = Paper, onSurface = Ink,
    surfaceVariant = PaperSunk, onSurfaceVariant = InkMuted,
    surfaceTint = Terracotta,
    // menus, dialogs, sheets read these — keep them warm, not the M3 purple defaults
    surfaceBright = Color(0xFFFCF8F1), surfaceDim = Color(0xFFE7DECF),
    surfaceContainerLowest = Color(0xFFFFFDF9),
    surfaceContainerLow = Color(0xFFFBF6EE),
    surfaceContainer = Color(0xFFF7F1E7),
    surfaceContainerHigh = Color(0xFFF1EADD),
    surfaceContainerHighest = Color(0xFFEBE3D4),
    outline = Line, outlineVariant = Line,
    error = Color(0xFFB3403A), onError = OnTerracotta,
)

val BukoDark = darkColorScheme(
    primary = TerracottaD, onPrimary = Color(0xFF2A1810),
    secondary = InkMutedD, onSecondary = PaperD,
    tertiary = SageD, onTertiary = PaperD,
    background = PaperD, onBackground = InkD,
    surface = PaperD, onSurface = InkD,
    surfaceVariant = PaperSunkD, onSurfaceVariant = InkMutedD,
    surfaceTint = TerracottaD,
    surfaceBright = Color(0xFF413A31), surfaceDim = Color(0xFF1B1815),
    surfaceContainerLowest = Color(0xFF1B1815),
    surfaceContainerLow = Color(0xFF242019),
    surfaceContainer = Color(0xFF2A2621),
    surfaceContainerHigh = Color(0xFF352F28),
    surfaceContainerHighest = Color(0xFF403930),
    outline = LineD, outlineVariant = LineD,
    error = Color(0xFFE0796F), onError = Color(0xFF2A1810),
)
