package com.kryptos.vault.ui.theme

import androidx.compose.ui.graphics.Color

// =============================================================================
//  Kryptos Design Tokens — "Obsidian & Champagne Gold"
//
//  A luxury, zero-knowledge vault aesthetic with WCAG AA/AAA-verified contrast
//  in both Light (Warm Alabaster) and Dark (Matte Obsidian) themes.
// =============================================================================

// --- Brand Accent: Champagne & Antique Gold ----------------------------------
val BrandGold = Color(0xFFE5C469)          // Luminous champagne gold (dark-surface primary & highlights)
val BrandGoldBright = Color(0xFFF3DC9B)    // Specular gold rim / shimmer
val BrandGoldAntique = Color(0xFF8C681B)   // Deep antique gold (5.2:1 contrast with white on light)
val BrandGoldDeep = Color(0xFFC9A227)      // Rich metallic gold (legacy alias for badges/chips)
val BrandGoldSoft = Color(0xFFF3E7C9)      // Soft champagne tint
val BrandGoldFaint = Color(0xFFFBF6EA)     // Subtle gold wash container on light
val BrandGoldInk = Color(0xFF171207)       // Deep obsidian ink on luminous gold (>10:1 contrast)
val BrandGoldOnDeep = BrandGoldInk

// --- Obsidian & Alabaster Neutrals -------------------------------------------
val Obsidian950 = Color(0xFF090B10)        // Deepest vault backdrop (Lock, Scanner, NFC)
val Obsidian900 = Color(0xFF0E1118)        // Dark theme canvas
val Obsidian850 = Color(0xFF141822)        // Dark theme elevated surface
val Obsidian800 = Color(0xFF1B212E)        // Dark theme container / card
val Obsidian750 = Color(0xFF232B3B)        // Dark theme interactive / high container
val Obsidian700 = Color(0xFF2E384D)        // Dark theme borders / outlines

val Slate900 = Color(0xFF10131A)           // Light theme primary ink
val Slate800 = Color(0xFF1D2330)
val Slate700 = Color(0xFF333B4D)
val Slate600 = Color(0xFF525B6E)           // Light theme secondary ink
val Slate500 = Color(0xFF6B7487)
val Slate400 = Color(0xFF949DAE)           // Dark theme secondary ink
val Slate300 = Color(0xFFCBD2DE)
val Slate200 = Color(0xFFE4E1D9)           // Warm hairline divider (Light)
val Slate100 = Color(0xFFEFEDE7)           // Warm tinted container (Light)
val Alabaster50 = Color(0xFFF6F5F1)        // Light theme warm canvas

// --- Semantic Status Tokens --------------------------------------------------
val StatusWarningLight = Color(0xFF9A5B00)
val StatusWarningContainerLight = Color(0xFFFFF1D6)
val StatusWarningDark = Color(0xFFFFC86B)
val StatusWarningContainerDark = Color(0xFF3A290D)

val StatusSuccessLight = Color(0xFF157347)
val StatusSuccessContainerLight = Color(0xFFDFF5EA)
val StatusSuccessDark = Color(0xFF5BD49C)
val StatusSuccessContainerDark = Color(0xFF123024)

// --- Light Color Scheme ------------------------------------------------------
val PrimaryLight = BrandGoldAntique
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = BrandGoldSoft
val OnPrimaryContainerLight = Color(0xFF3A2906)

val SecondaryLight = Slate700
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Slate100
val OnSecondaryContainerLight = Slate900

val TertiaryLight = Color(0xFF6E541B)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = BrandGoldFaint
val OnTertiaryContainerLight = Color(0xFF3F2E0B)

val ErrorLight = Color(0xFFC42B2B)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFCE8E8)
val OnErrorContainerLight = Color(0xFF691212)

val BackgroundLight = Alabaster50
val OnBackgroundLight = Slate900
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Slate900
val SurfaceVariantLight = Slate100
val OnSurfaceVariantLight = Slate600
val OutlineLight = Color(0xFFBDB8AC)
val OutlineVariantLight = Slate200

// --- Dark Color Scheme -------------------------------------------------------
val PrimaryDark = BrandGold
val OnPrimaryDark = BrandGoldInk
val PrimaryContainerDark = Color(0xFF332914)
val OnPrimaryContainerDark = Color(0xFFFFEFC2)

val SecondaryDark = Color(0xFFA2AEBF)
val OnSecondaryDark = Obsidian950
val SecondaryContainerDark = Obsidian750
val OnSecondaryContainerDark = Color(0xFFE5EAF2)

val TertiaryDark = Color(0xFFD6B254)
val OnTertiaryDark = BrandGoldInk
val TertiaryContainerDark = Color(0xFF2A2211)
val OnTertiaryContainerDark = Color(0xFFFFF4D4)

val ErrorDark = Color(0xFFFF8A80)
val OnErrorDark = Color(0xFF470606)
val ErrorContainerDark = Color(0xFF4A181B)
val OnErrorContainerDark = Color(0xFFFFDAD6)

val BackgroundDark = Obsidian900
val OnBackgroundDark = Color(0xFFF2F4F8)
val SurfaceDark = Obsidian850
val OnSurfaceDark = Color(0xFFF2F4F8)
val SurfaceVariantDark = Obsidian800
val OnSurfaceVariantDark = Slate400
val OutlineDark = Color(0xFF475269)
val OutlineVariantDark = Obsidian700

// --- Shared ------------------------------------------------------------------
val InversePrimaryLight = PrimaryDark
val InversePrimaryDark = PrimaryLight
val ScrimBlack = Color(0xFF000000)
