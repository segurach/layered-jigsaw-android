package com.layeredjigsaw.app.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light — 60% Surfaces Papier Crème
val PaperCream = Color(0xFFF9F7F2)
val PaperCard = Color(0xFFFCFBF8)
val PaperIvory = Color(0xFFF2EDE2)
val PaperParchment = Color(0xFFE7DFCE)

// Light — 30% Encre & Structure
val InkCharcoal = Color(0xFF24211D)
val InkSlate = Color(0xFF3F3F3F)
val InkMuted = Color(0xFF6B655D)
val PaperOutline = Color(0xFFD6CCB8)
val PaperOutlineSubtle = Color(0xFFE6DEC9)

// Dark — Atelier de Nuit (charbon chaud & encre crème)
val NightStudioBg = Color(0xFF171512)
val NightStudioCard = Color(0xFF221F1B)
val NightStudioSurface = Color(0xFF2B2722)
val NightStudioParchment = Color(0xFF342F29)
val NightInkPrimary = Color(0xFFF3EEE3)
val NightInkMuted = Color(0xFFB5ADA0)
val NightOutline = Color(0xFF474037)
val NightOutlineSubtle = Color(0xFF38322B)

// 10% — Accents & Rangs
val AccentGold = Color(0xFFC89B3C)
val AccentGoldBright = Color(0xFFDEB355)
val AccentGoldSoft = Color(0xFFF5E9CE)
val AccentGoldDarkContainer = Color(0xFF3A301A)
val AccentBronze = Color(0xFFA66E4E)
val AccentBronzeBright = Color(0xFFC98C6A)
val AccentBronzeSoft = Color(0xFFF0E0D6)
val AccentBronzeDarkContainer = Color(0xFF3A2920)
val AccentSilver = Color(0xFF7B848C)
val AccentSilverBright = Color(0xFFAAB3BC)
val AccentSilverSoft = Color(0xFFE4E8EB)
val AccentSilverDarkContainer = Color(0xFF2B3035)
val AccentSage = Color(0xFF4F7A65)
val AccentSageBright = Color(0xFF72A38B)
val AccentSageSoft = Color(0xFFDCECE3)
val AccentSageDarkContainer = Color(0xFF203329)
val AccentTerracotta = Color(0xFFB85A4A)
val AccentTerracottaBright = Color(0xFFD97D6C)
val AccentTerracottaSoft = Color(0xFFF6DFDB)
val AccentTerracottaDarkContainer = Color(0xFF3E2420)

@Immutable
data class LayeredJigsawExtendedColors(
    val paperCard: Color = PaperCard,
    val paperIvory: Color = PaperIvory,
    val paperParchment: Color = PaperParchment,
    val inkSlate: Color = InkSlate,
    val inkMuted: Color = InkMuted,
    val rankBronze: Color = AccentBronze,
    val rankBronzeContainer: Color = AccentBronzeSoft,
    val rankSilver: Color = AccentSilver,
    val rankSilverContainer: Color = AccentSilverSoft,
    val rankGold: Color = AccentGold,
    val rankGoldContainer: Color = AccentGoldSoft,
    val success: Color = AccentSage,
    val successContainer: Color = AccentSageSoft
)

val LightExtendedColors = LayeredJigsawExtendedColors()

val DarkExtendedColors = LayeredJigsawExtendedColors(
    paperCard = NightStudioCard,
    paperIvory = NightStudioSurface,
    paperParchment = NightStudioParchment,
    inkSlate = NightInkPrimary,
    inkMuted = NightInkMuted,
    rankBronze = AccentBronzeBright,
    rankBronzeContainer = AccentBronzeDarkContainer,
    rankSilver = AccentSilverBright,
    rankSilverContainer = AccentSilverDarkContainer,
    rankGold = AccentGoldBright,
    rankGoldContainer = AccentGoldDarkContainer,
    success = AccentSageBright,
    successContainer = AccentSageDarkContainer
)

val LocalLayeredJigsawColors = staticCompositionLocalOf { LightExtendedColors }
