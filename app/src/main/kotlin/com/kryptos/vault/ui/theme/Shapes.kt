package com.kryptos.vault.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Kryptos shape system — consistent, tactile rounded geometry across
 * wallet cards, grouped containers, inputs, pills, and bottom sheets.
 */
val Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val AppShapeCard = RoundedCornerShape(22.dp)       // Wallet & hero cards
val AppShapeContainer = RoundedCornerShape(20.dp)  // Grouped settings / detail containers
val AppShapeSheet = RoundedCornerShape(28.dp)      // Bottom sheets & dialogs
val AppShapeInput = RoundedCornerShape(16.dp)      // Text fields & search bar
val AppShapeChip = RoundedCornerShape(100.dp)      // Full-pill filter chips
val AppShapeButton = RoundedCornerShape(16.dp)     // Standard action buttons
