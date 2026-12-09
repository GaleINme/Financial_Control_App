package com.example.financialcontrolapp.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Dark Palette — AMOLED-friendly Slate
// ============================================================================
val DarkBackground = Color(0xFF0B0E14)
val DarkSurface = Color(0xFF151A23)
val DarkElevatedSurface = Color(0xFF1E2532)
val DarkBorder = Color(0xFF262F40)
val DarkPrimaryAccent = Color(0xFF38BDF8) // Sky Cyan
val DarkSecondaryAccent = Color(0xFF818CF8) // Soft Indigo
val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFF94A3B8)
val DarkTextMuted = Color(0xFF64748B)

// ============================================================================
// Light Palette — Crisp Porcelain
// ============================================================================
val LightBackground = Color(0xFFF3F5F9)
val LightSurface = Color(0xFFFFFFFF)
val LightElevatedSurface = Color(0xFFEEF2F7)
val LightBorder = Color(0xFFE2E8F0)
val LightPrimaryAccent = Color(0xFF0284C7) // Deep Sky
val LightSecondaryAccent = Color(0xFF4F46E5) // Indigo
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF64748B)
val LightTextMuted = Color(0xFF94A3B8)

// ============================================================================
// Semantic Module Accents (WCAG AA tuned for Dark & Light)
// ============================================================================
// Finance / Positive / Income — Emerald
val EmeraldDark = Color(0xFF10B981)
val EmeraldLight = Color(0xFF059669)
val EmeraldContainerDark = Color(0xFF064E3B)
val EmeraldContainerLight = Color(0xFFD1FAE5)

// Expense / Alert / Negative — Rose
val RoseDark = Color(0xFFFB7185)
val RoseLight = Color(0xFFE11D48)
val RoseContainerDark = Color(0xFF4C0519)
val RoseContainerLight = Color(0xFFFFE4E6)

// Food / Calories — Warm Amber
val AmberDark = Color(0xFFFBBF24)
val AmberLight = Color(0xFFD97706)
val AmberContainerDark = Color(0xFF451A03)
val AmberContainerLight = Color(0xFFFEF3C7)

// Health / Recovery — Teal
val TealDark = Color(0xFF2DD4BF)
val TealLight = Color(0xFF0D9488)
val TealContainerDark = Color(0xFF042F2E)
val TealContainerLight = Color(0xFFCCFBF1)

// AI / Insights — Indigo-Sky Gradient Tokens
val AiAccentDark = Color(0xFF818CF8)
val AiAccentLight = Color(0xFF4F46E5)
val AiContainerDark = Color(0xFF1E1B4B)
val AiContainerLight = Color(0xFFE0E7FF)

// Messaging Platform Brand Accents
val WhatsAppGreen = Color(0xFF25D366)
val MessengerBlue = Color(0xFF0084FF)
val InstagramPink = Color(0xFFE1306C)

// Chart Palettes
val ChartPaletteDark = listOf(
    DarkPrimaryAccent,
    EmeraldDark,
    AmberDark,
    DarkSecondaryAccent,
    RoseDark,
    TealDark,
    Color(0xFFA78BFA),
    Color(0xFFF472B6),
)

val ChartPaletteLight = listOf(
    LightPrimaryAccent,
    EmeraldLight,
    AmberLight,
    LightSecondaryAccent,
    RoseLight,
    TealLight,
    Color(0xFF7C3AED),
    Color(0xFFDB2777),
)
