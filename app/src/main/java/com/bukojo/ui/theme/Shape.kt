package com.bukojo.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Soft, not sharp — paper corners.
val BukoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),   // fields, chips
    medium = RoundedCornerShape(16.dp),  // cards, menus
    large = RoundedCornerShape(20.dp),
)
