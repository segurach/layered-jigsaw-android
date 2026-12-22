package com.layeredjigsaw.app.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// 60% — Surfaces Papier Crème
val PaperCream = Color(0xFFF9F7F2)
val PaperCard = Color(0xFFFCFBF8)
val PaperIvory = Color(0xFFF2EDE2)
val PaperParchment = Color(0xFFE7DFCE)

// 30% — Encre & Structure
val InkCharcoal = Color(0xFF24211D)
val InkSlate = Color(0xFF3F3F3F)
val InkMuted = Color(0xFF6B655D)
val PaperOutline = Color(0xFFD6CCB8)
val PaperOutlineSubtle = Color(0xFFE6DEC9)

// 10% — Accents & Rangs
val AccentGold = Color(0xFFC89B3C)
val AccentGoldSoft = Color(0xFFF5E9CE)
val AccentBronze = Color(0xFFA66E4E)
val AccentBronzeSoft = Color(0xFFF0E0D6)
val AccentSilver = Color(0xFF7B848C)
val AccentSilverSoft = Color(0xFFE4E8EB)
val AccentSage = Color(0xFF4F7A65)
val AccentSageSoft = Color(0xFFDCECE3)
val AccentTerracotta = Color(0xFFB85A4A)
val AccentTerracottaSoft = Color(0xFFF6DFDB)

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

val LocalLayeredJigsawColors = staticCompositionLocalOf { LayeredJigsawExtendedColors() }
