package com.bukojo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Headings/dates get the "journal" voice. Swap Heading to a bundled serif (Fraunces)
// once the .ttf lands in res/font — see DESIGN.md §4. Until then it's the system font
// and still reads comfy via the calmer scale + the palette.
val Heading: FontFamily = FontFamily.Default

val BukoTypography = Typography(
    headlineMedium = TextStyle(fontFamily = Heading, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = Heading, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),   // "Today", screen titles
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 24.sp),                          // glyph column
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 26.sp),   // entry text — legibility first
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),  // date subheader
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),  // buttons
)
