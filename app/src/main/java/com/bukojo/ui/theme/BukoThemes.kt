package com.bukojo.ui.theme

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import com.bukojo.R

// A page theme. Palette stays the shared comfy scheme for now; a theme currently varies the
// faint page BACKDROP (light + dark partner). Adding a new theme = one entry here plus its
// WebP(s) in res/drawable — that's the whole extension point. Later a theme could also carry
// its own colorScheme without changing any call sites.
data class BukoTheme(
    val id: String,
    val name: String,
    val blurb: String,         // one-line descriptor shown under the name in the picker
    val lightBackdrop: Int?,   // drawable res, or null for plain dotted paper
    val darkBackdrop: Int?,
)

val BUKO_THEMES: List<BukoTheme> = listOf(
    BukoTheme("plain", "Plain paper", "Just the dot grid — nothing behind your words.", null, null),
    BukoTheme("bloom", "Bloom", "Watercolor botanicals, ghosted faint behind the page.", R.drawable.page_backdrop, R.drawable.page_backdrop_dark),
)

const val DEFAULT_THEME_ID = "bloom"

fun bukoThemeOf(id: String?): BukoTheme =
    BUKO_THEMES.firstOrNull { it.id == id } ?: BUKO_THEMES.first { it.id == DEFAULT_THEME_ID }

// The chosen theme id lives in the same SharedPreferences the app already uses (no data/ Room).
object ThemePrefs {
    private const val FILE = "bukojo"
    private const val KEY = "themeId"
    fun get(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, DEFAULT_THEME_ID)
            ?: DEFAULT_THEME_ID
    fun set(context: Context, id: String) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, id).apply()
}

// Provided at the app root so any screen's PageBackdrop can read the active theme.
val LocalBukoTheme = compositionLocalOf { bukoThemeOf(DEFAULT_THEME_ID) }

// Light/Dark is a MANUAL choice, not the system setting — persisted in the same prefs.
// Default is light (the warm-paper comfy identity), so a fresh install doesn't follow the phone.
object AppearancePrefs {
    private const val FILE = "bukojo"
    private const val KEY = "darkMode"
    fun isDark(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)
    fun setDark(context: Context, dark: Boolean) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, dark).apply()
}

// The active dark/light flag, provided app-wide so backdrops and glyph tints follow the manual
// choice instead of isSystemInDarkTheme(). Kept in sync with BukojoTheme's colorScheme.
val LocalDarkTheme = compositionLocalOf { false }
