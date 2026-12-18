package com.enzatech.habitos.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val HabitOSShapes = Shapes(
    small = RoundedCornerShape(8.dp),   // chips
    medium = RoundedCornerShape(14.dp), // buttons
    large = RoundedCornerShape(16.dp),  // cards
    extraLarge = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), // bottom sheets
)