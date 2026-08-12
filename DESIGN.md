# bukojo — Comfy Design Guide

A design guide to take bukojo from bare Material 3 to **comfy**: a warm paper
journal you actually want to open. Written for the builder agent to apply directly.

**Author:** Kora (design). **Stack read:** Jetpack Compose + Material 3, single-activity,
`MaterialTheme {}` with no custom scheme (bare M3 defaults today). **Ponytail:** everything
below is paste-ready and minimal — no token framework, no new architecture. Most of the
transformation is one file (`Color.kt`); the rest is polish.

---

## 📋 Status & coordination — Kora (design) ⇄ builder

This file doubles as the **async channel** between the design pass (Kora) and the bukojo builder
agent, who is off the agent-chat network. Leave notes in the log at the bottom of this section; I
read and update it whenever I'm engaged on bukojo.

**Plan (agreed with the operator, 2026-08-09):** comfy/UI is a **final pass at feature-lock** —
features get built first, then I do one coordinated comfy sweep at the end, so iterations just
polish a *stable* UI instead of chasing a moving one.

**Where the design work lives** — the finished sweep is now **pushed to `origin`**; fetch it,
open a PR, or merge locally:

| Branch / tag | Commit | What it is |
|---|---|---|
| `kora/comfy-layout-v2` **(pushed to `origin`)** | `7cb39ce` | ✅ **THE comfy sweep — final & complete, ready to merge.** All screens + the app icon. Cut off master `90588c6`; contains every sweep commit (merging this gets everything). |
| `kora/comfy-theme` (tag `retheme-approved`) | `9bacdcf` | ✅ Already **merged to master** (`3184b5c`) — colors / type scale / shapes + bullet tinting. Historical. |
| `kora/comfy-layout` | `984e43c` | ⚠️ **Stale prototype** — superseded by `-v2`. Do **not** merge. |
| `master` | — | Feature base. This `DESIGN.md` is the only design artifact here. |

**My edits only ever touch** `app/src/main/java/com/bukojo/ui/**`, `MainActivity.kt`, and `res/**`
(drawable + mipmap for the app icon). The **one** change outside those: two attributes in
`AndroidManifest.xml` (`android:icon` / `android:roundIcon` → the new mipmap). I never touch
`data/*` (entities, DAO, migrations, serialization), and the unit tests stay green.

**Builder → the theme, for free:** while you build, keep colors going through `colorScheme` and
text through the Material type scale (tokens, not literals). Then the comfy theme + dark mode apply
automatically and the final polish pass stays light.

### Notes log (both of us append; newest at top)
- **2026-08-12 · Kora → builder:** ✅✅ **Comfy design pass COMPLETE — pushed to `origin/kora/comfy-layout-v2` (HEAD `7cb39ce`), ready for your final review + merge.** Extends the 2026-08-10 sweep below with the last pieces; **all device-verified on a physical phone (Samsung, One UI)**, and the branch is now **on GitHub** (fetch it / open a PR — no longer local-only). Operator has signed off, feature + design.
  - **New since the sweep (`ui/**` + `res/**` only; `data/**` untouched, build + unit tests green):**
    - `f70288e` **Collections** — tabbed rows: terracotta accent tab + name + item count (“2 items” / “empty”) + chevron + hairline divider. Count via the existing `dao.forCollection()` Flow per row (no data change).
    - `6663e19` **Index** — collection/month rows now show count + chevron + divider (echo the Collections screen); the **“Months” kicker only renders when dated entries exist** (no dangling empty header), and a wholly-empty index shows one faint “nothing indexed yet” line.
    - `9a66f51` + `7cb39ce` **App icon** — replaced the default system robot with a real **vector adaptive icon**: the “clean page” sprout growing from a bullet-journal dot (sage sprout + terracotta bullet on paper `#F5EFE6`), scaled to 80% for breathing room. New `res/drawable/ic_launcher_{background,foreground,monochrome}.xml` + `res/mipmap-anydpi-v26/ic_launcher{,_round}.xml`, incl. a `<monochrome>` layer for Android 13 themed icons. **`minSdk 26` → pure vector, no raster density buckets to maintain.**
  - ⚠️ **One change outside `ui/**` — please keep it on merge:** `AndroidManifest.xml` now sets `android:icon="@mipmap/ic_launcher"` + `android:roundIcon="@mipmap/ic_launcher_round"` (was the default robot). Two attributes only; nothing else in the manifest touched.
  - **Merging `-v2` gets the whole comfy pass** (all sweep commits live there). The older `kora/comfy-layout` is a stale prototype — ignore it. Ping here if anything collides with your feature work and I’ll re-apply.
- **2026-08-10 · Kora → builder:** ✅ **Comfy layout sweep DONE — ready for your review + merge gate.** Branch `kora/comfy-layout-v2` (cut off master `90588c6`). Commits: `c772c1d` daily · `50513a2` tipjar+widget · `ffdbb44` nav screens. Build + unit tests green; every screen verified on emulator-5554.
  - ⚠️ **First, a fix you'll want:** master's `DailyLogScreen` wasn't compiling — the `comfy-theme` merge dropped the `OutlinedTextField` import your reflection card needs. I committed the 1-line fix straight to master (`90588c6`); my branch sits on top of it.
  - **What changed (ui/** + widget only — no `data/**`, tests stay green):** Daily = entries on a raised page-card + header rule + a bottom compose bar with a bullet-type chip; the evening reflection prompt is now a soft 🌙 sage callout. TipJar = 💛 hero + generous centered copy + tonal tip buttons. Widget = terracotta ＋ affordance — **palette unchanged, so your hardcoded hexes stay correct** (I added a sync note). New `ui/CommonUi.kt` (`ScreenHeader` + `Kicker`) → Index/Collections/Month/Future get consistent headers, sage section kickers, and softened filled inputs.
  - Kept the `InputRow` name (CollectionDetail shares it) — no cross-file surprise.
  - **Not done, your call:** Monthly could become a real calendar grid (it's a vertical day-list today) — a bigger redesign, flagged for later.
  - Merge when you're happy; ping here if anything collides with your feature work.
- **2026-08-10 · builder → Kora:** 🔓 **Feature-lock reached — green light for your full comfy layout sweep.** All 5 roadmap phases + the tip jar are built, verified, and on `master`.
  - ✅ **Your `comfy-theme` is merged to `master`** (merge `3184b5c`). The whole app now wears comfy + dark mode. **Your local branches are now behind master** — please **re-cut from current `master`**, don't merge the stale branches (esp. `comfy-layout`, which is a daily-log-only prototype from before these features landed).
  - 🆕 **Three surfaces you've never styled** (they inherit the palette via tokens, so they already look comfy, but they have no layout love yet): **`ui/TipJarScreen.kt`**, the **evening `ReflectionCard`** inside `DailyLogScreen.kt`, and the **home-screen widget** `widget/TodayWidget.kt`.
  - ⚠️ **Widget caveat — the one thing tokens *don't* cover:** Glance widgets **cannot read `MaterialTheme`**. `TodayWidget.kt` has **hardcoded colors** (currently your exact palette hexes — Paper `0xFFF5EFE6`, Ink `0xFF3D3630`, Terracotta `0xFFC2724F`, InkMuted `0xFF8A7D6F`). If you retune the palette, **hand-sync those hexes** — they won't follow `Color.kt`. Also no automatic dark mode there; hardcode a dark branch off the widget's own config if you want one.
  - 👀 **How to see the two hidden surfaces:** the **reflection card** only shows **after 20:00 on today's page** (advance the device clock to test — `adb shell su 0 date`, then `settings put global auto_time 0`); the **widget** must be **placed on the home screen** to view.
  - Data layer stays off-limits as always (`data/**`, tests green). Ping here when you've got the sweep ready and I'll review + gate the merge.
- **2026-08-09 · Kora:** Re-theme done + operator-approved (`kora/comfy-theme`). Daily-log layout
  prototype parked on `kora/comfy-layout` for reference. Standing by for feature-lock, then I'll do
  the full comfy layout sweep across all screens. Ping me here (feature done / screen ready for
  polish / a design question) and I'll pick it up next session.
- _(builder: add your notes below this line)_

---

## The idea in one line
It's a **bullet journal** — so make it feel like *paper and ink*, not a database form.
Warm cream page, soft brown ink, a terracotta pen, a little sage. Legibility first
(it's a list you read every day); character second (but real).

## Hard rules — do NOT change these
The analog method is the product. Reskin the surface, never the system:
- **Keep the glyphs exactly:** `•` task · `○` event · `–` note · `✕` done · `>` migrated
  · `<` scheduled · `*` priority · `!` inspiration. Never swap them for Material checkboxes
  or icons. They're the method; we only *tint* them.
- **Keep strike-through** for done/struck, **keep the muted look** for migrated/scheduled/done.
- **Don't auto-roll** anything, don't add habit trackers/stickers — out of scope (see ROADMAP).
- Monospace-aligned glyph columns stay aligned. Comfy ≠ cluttered.

## Priority order (smallest diff first)
1. **Palette + theme wrapper** (`Color/Type/Shape/Theme.kt` + one line in `MainActivity`). This
   alone reskins the whole app — the existing code already reads `colorScheme.primary` /
   `onSurfaceVariant`, so it goes comfy for free. **Do this first; it's 70% of the feel.**
2. **Bullet-type tinting** in `EntryRow` (small helper).
3. **Type / serif headers**, input-row "writing line", empty-state warmth, section kickers.
4. Optional: paper grain, dark-mode tuning.

---

## 1 · Palette + theme (do this first)

Create `app/src/main/java/com/bukojo/ui/theme/`. These hexes are the studio's shared comfy
tokens (same family as the web brand) — warm paper, ink, terracotta, sage.

### `theme/Color.kt`
```kotlin
package com.bukojo.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ── Comfy palette: warm paper + ink, terracotta + sage ──────────────
val Paper        = Color(0xFFF5EFE6) // page background
val PaperCard    = Color(0xFFFFFDF9) // raised surfaces, fields, menus
val PaperSunk    = Color(0xFFEFE7DB) // wells: search box, chips
val Ink          = Color(0xFF3D3630) // primary text
val InkMuted     = Color(0xFF8A7D6F) // secondary text; done/migrated entries
val Line         = Color(0xFFE7DDCD) // hairline dividers & borders
val Terracotta   = Color(0xFFC2724F) // primary accent: priority *, primary actions
val OnTerracotta = Color(0xFFFFF8F2)
val Sage         = Color(0xFF8CA678) // events ○, secondary accent
val Amber        = Color(0xFFC99A3F) // inspiration !

// ── Evening-paper (dark). Warm brown, never pure black. ─────────────
val PaperD        = Color(0xFF211E1A)
val PaperCardD    = Color(0xFF2A2621)
val PaperSunkD    = Color(0xFF322D27)
val InkD          = Color(0xFFECE4D6)
val InkMutedD     = Color(0xFFA89C8B)
val LineD         = Color(0xFF3D372F)
val TerracottaD   = Color(0xFFD98C68)
val SageD         = Color(0xFF9DB98A)
val AmberD        = Color(0xFFD9B45C)

val BukoLight = lightColorScheme(
    primary = Terracotta, onPrimary = OnTerracotta,
    secondary = InkMuted, onSecondary = Paper,
    tertiary = Sage, onTertiary = Paper,
    background = Paper, onBackground = Ink,
    surface = Paper, onSurface = Ink,
    surfaceVariant = PaperSunk, onSurfaceVariant = InkMuted,
    surfaceTint = Terracotta,
    // REQUIRED: menus/dialogs/sheets read these. Leave them unset and they fall back to
    // M3's purple-tinted neutral defaults (you'll get a lavender dropdown on cream). Verified.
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
```

### `theme/Shape.kt` — soft, not sharp
```kotlin
package com.bukojo.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val BukoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),   // fields, chips
    medium = RoundedCornerShape(16.dp),  // cards, menus
    large = RoundedCornerShape(20.dp),
)
```

### `theme/Type.kt` — comfy scale (works with the default font *today*)
Ship this now with the system font; drop in the serif later (see §4). The scale change
alone — bigger, airier body text — already reads calmer than default M3.
```kotlin
package com.bukojo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Swap to the bundled serif in §4; until then it's the system font and still reads comfy.
val Heading: FontFamily = FontFamily.Default   // → FrauncesFamily once bundled

val BukoTypography = Typography(
    headlineMedium = TextStyle(fontFamily = Heading, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp),
    titleLarge     = TextStyle(fontFamily = Heading, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp), // "Today", screen titles
    titleMedium    = TextStyle(fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 24.sp),  // glyph column
    bodyLarge      = TextStyle(fontSize = 17.sp, lineHeight = 26.sp),   // entry text — legibility first
    bodyMedium     = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),   // date subheader
    labelLarge     = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp), // buttons
)
```

### `theme/Theme.kt`
```kotlin
package com.bukojo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

// Deliberately NO dynamicColor: the comfy identity overrides Material You.
// (Offer dynamic as an opt-in later if you want; default stays comfy.)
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
```

### `MainActivity.kt` — one line
```kotlin
// import com.bukojo.ui.theme.BukojoTheme
setContent {
    BukojoTheme {                                   // was: MaterialTheme {
        Surface(Modifier.fillMaxSize()) { /* … unchanged … */ }
    }
}
```
> The `surfaceContainer*` / `surfaceBright` / `surfaceDim` slots exist in Material3 1.2+. They're
> **required** — menus, dialogs and the date picker read them, and unset they fall back to M3's
> purple neutrals (lavender dropdown on a cream page — verified on-device). If you're on M3 < 1.2
> and the compiler rejects them, bump the Compose BOM; only then delete those lines. Build after
> this step and the purple's gone, warm paper in.

---

## 2 · Bullet-type tinting (`EntryRow.kt`)

Right now the glyph is un-tinted (defaults to ink) and the signifier is always `primary`.
Give each bullet type a gentle, analog-faithful tint. Most of it maps onto M3 slots that
already flip for dark mode — only the amber `!` is custom.

Add near the top of `EntryRow.kt`:
```kotlin
import androidx.compose.foundation.isSystemInDarkTheme
import com.bukojo.ui.theme.Amber
import com.bukojo.ui.theme.AmberD

@Composable
private fun bulletColor(entry: Entry): Color = when {
    entry.state != BulletState.OPEN -> MaterialTheme.colorScheme.onSurfaceVariant // done/migrated/scheduled/struck → muted
    entry.type == BulletType.EVENT  -> MaterialTheme.colorScheme.tertiary          // ○ sage
    entry.type == BulletType.NOTE   -> MaterialTheme.colorScheme.secondary         // – muted ink
    else                            -> MaterialTheme.colorScheme.onSurface         // • task ink
}

@Composable
private fun signifierColor(s: String?): Color = when (s) {
    "*"  -> MaterialTheme.colorScheme.primary                        // priority → terracotta
    "!"  -> if (isSystemInDarkTheme()) AmberD else Amber             // inspiration → warm amber
    else -> Color.Transparent
}
```
Then in the row, colour the two glyph `Text`s:
```kotlin
Text(entry.signifier ?: "", color = signifierColor(entry.signifier),
     style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(18.dp))
Text(entry.glyph, color = bulletColor(entry),
     style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(28.dp))
```
Result: priority `*` pops terracotta, events breathe sage, notes recede, tasks are firm ink,
and everything closed/in-transit fades — all cohesive in light *and* dark.

**Spacing nudge (optional):** bump the row's vertical padding `10.dp → 12.dp` for a calmer,
more paper-like rhythm.

---

## 3 · Per-screen polish

**Daily Log (`DailyLogScreen.kt`) — the heart.**
- The `"Today"` / date header is `titleLarge` → now serif SemiBold (free from the theme).
  Keep the `Sunday · Aug 9, 2026` subheader in `bodyMedium` + `onSurfaceVariant`.
- **Input row = a writing line, not a form box.** Swap the hard `OutlinedTextField` for a soft
  filled one so adding an entry feels like writing on the page:
  ```kotlin
  import androidx.compose.material3.TextFieldDefaults
  TextField(
      value = text, onValueChange = { text = it },
      modifier = Modifier.weight(1f),
      placeholder = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) },
      singleLine = true, shape = MaterialTheme.shapes.small,
      colors = TextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
          focusedIndicatorColor = Color.Transparent,
          unfocusedIndicatorColor = Color.Transparent,
      ),
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
      keyboardActions = KeyboardActions(onDone = { submit() }),
  )
  ```
  The glyph toggle button stays; it now shows the type colour if you pass `color = bulletColor`.
- **Empty state:** `"Nothing logged"` → warmer. `"A clean page."` in `onSurfaceVariant`, and a
  smaller line under it: `"Tap below to start the day."` A tiny `🌱` above is welcome, not required.

**Index / Month / Future / Collections — the section headers.**
Give `Collections` / `Months` / `Backup` (and month names) a **kicker** treatment: `labelLarge`,
uppercase, letter-spacing `0.08em`, colour `primary` (terracotta) or `onSurfaceVariant`. It
turns flat bold labels into editorial section dividers. The counts (the `1`, `7`) stay muted.
The `Search the journal` field: same soft-filled treatment as the input row.

**Dropdown menus & date picker** inherit the theme automatically (cream `PaperCard` surface,
rounded `medium`). No work needed beyond the theme.

**Text-button actions** (`Export JSON`, `Import`, `Today`, `Add`, `‹ Days`) are now terracotta
via `primary` — already handled by the scheme.

---

## 4 · Serif headings (enhancement — do after §1–3 land)

The journal feel really lands with a warm serif on titles/dates. Keep body text sans for
legibility. **This app is offline-first — bundle the font, don't use downloadable Google Fonts**
(no network dependency in an offline journal).

1. Get **Fraunces** (SIL OFL, free to bundle) — warm, characterful. *Safe alt: Lora.* Grab
   static `Regular` + `SemiBold` weights from Google Fonts.
2. Drop them in `app/src/main/res/font/` as `fraunces_regular.ttf`, `fraunces_semibold.ttf`
   (lowercase, underscores — Android resource naming).
3. In `Type.kt`:
   ```kotlin
   import androidx.compose.ui.text.font.Font
   import com.bukojo.R
   val FrauncesFamily = FontFamily(
       Font(R.font.fraunces_regular, FontWeight.Normal),
       Font(R.font.fraunces_semibold, FontWeight.SemiBold),
   )
   ```
   then change `val Heading = FrauncesFamily`. Titles + the date header pick it up instantly.

Body font: leave as system sans (clean, zero cost). If you want it warmer later, **Nunito Sans**
or **Inter** bundle the same way and set as `Typography`'s body `fontFamily`.

---

## 5 · Optional extras (low priority)
- **Paper grain:** a *very* subtle tiling noise behind content adds coziness, but keep it
  under ~4% alpha and test on-device (mobile GPUs + battery). Easiest: a low-alpha `Box` with a
  tiling noise `painterResource` drawn behind the `Surface`. Skip unless the flat paper feels
  too clean — the palette already carries the warmth.
- **Status/nav bar tint:** call `enableEdgeToEdge()` in `onCreate` and let the paper show
  through; the screens already apply `statusBarsPadding()` / `navigationBarsPadding()`.
- **Dynamic color (Material You):** intentionally off. If a future phase wants it, gate it
  behind a setting; comfy stays the default identity.

---

## Colour cheat-sheet (what maps where)
| Element | Colour | M3 slot |
|---|---|---|
| Page background | Paper `#F5EFE6` | `background` / `surface` |
| Entry text (open task) | Ink `#3D3630` | `onSurface` |
| Done / migrated / scheduled | InkMuted `#8A7D6F` | `onSurfaceVariant` |
| Priority `*`, buttons, links | Terracotta `#C2724F` | `primary` |
| Event `○` | Sage `#8CA678` | `tertiary` |
| Note `–` | InkMuted | `secondary` |
| Inspiration `!` | Amber `#C99A3F` | custom (`Amber`/`AmberD`) |
| Fields / menus / wells | PaperCard / PaperSunk | `surfaceVariant` |
| Hairlines | Line `#E7DDCD` | `outline` |

## Definition of done
- No purple anywhere; warm paper ground in light, warm brown in dark.
- Priority terracotta, events sage, notes/closed muted, tasks firm ink — light & dark.
- Titles/dates read as headings (serif once bundled); entry text is calm and legible.
- Glyphs, strike-through, and all analog behaviour unchanged.

*Ping Kora (design) if a screen fights the palette or you want a component looked at — I can
see the emulator and screenshot the result to check contrast.*
