package com.example.financialcontrolapp.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private const val THEME_TRANSITION_MS = 250

@Immutable
data class AppColorTokens(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val border: Color,
    val accent: Color,
    val secondaryAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val positive: Color,
    val positiveContainer: Color,
    val negative: Color,
    val negativeContainer: Color,
    val food: Color,
    val foodContainer: Color,
    val health: Color,
    val healthContainer: Color,
    val ai: Color,
    val aiContainer: Color,
    val whatsApp: Color,
    val messenger: Color,
    val instagram: Color,
    val chartPalette: List<Color>,
)

val DarkAppColorTokens = AppColorTokens(
    isDark = true,
    background = DarkBackground,
    surface = DarkSurface,
    elevatedSurface = DarkElevatedSurface,
    border = DarkBorder,
    accent = DarkPrimaryAccent,
    secondaryAccent = DarkSecondaryAccent,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    positive = EmeraldDark,
    positiveContainer = EmeraldContainerDark,
    negative = RoseDark,
    negativeContainer = RoseContainerDark,
    food = AmberDark,
    foodContainer = AmberContainerDark,
    health = TealDark,
    healthContainer = TealContainerDark,
    ai = AiAccentDark,
    aiContainer = AiContainerDark,
    whatsApp = WhatsAppGreen,
    messenger = MessengerBlue,
    instagram = InstagramPink,
    chartPalette = ChartPaletteDark,
)

val LightAppColorTokens = AppColorTokens(
    isDark = false,
    background = LightBackground,
    surface = LightSurface,
    elevatedSurface = LightElevatedSurface,
    border = LightBorder,
    accent = LightPrimaryAccent,
    secondaryAccent = LightSecondaryAccent,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    positive = EmeraldLight,
    positiveContainer = EmeraldContainerLight,
    negative = RoseLight,
    negativeContainer = RoseContainerLight,
    food = AmberLight,
    foodContainer = AmberContainerLight,
    health = TealLight,
    healthContainer = TealContainerLight,
    ai = AiAccentLight,
    aiContainer = AiContainerLight,
    whatsApp = WhatsAppGreen,
    messenger = MessengerBlue,
    instagram = InstagramPink,
    chartPalette = ChartPaletteLight,
)

val LocalAppColors = staticCompositionLocalOf { DarkAppColorTokens }

object AppTheme {
    val colors: AppColorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.isDark
}

@Composable
private fun animateThemeColor(target: Color, label: String): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = THEME_TRANSITION_MS),
        label = label,
    )
    return animated
}

@Composable
fun AppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    AppTheme(darkTheme = useDark, content = content)
}

@Composable
fun AppTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val target = if (darkTheme) DarkAppColorTokens else LightAppColorTokens

    val animatedBackground = animateThemeColor(target.background, "bg")
    val animatedSurface = animateThemeColor(target.surface, "surface")
    val animatedElevated = animateThemeColor(target.elevatedSurface, "elevated")
    val animatedBorder = animateThemeColor(target.border, "border")
    val animatedAccent = animateThemeColor(target.accent, "accent")
    val animatedSecondary = animateThemeColor(target.secondaryAccent, "secondary")
    val animatedTextPrimary = animateThemeColor(target.textPrimary, "textPrimary")
    val animatedTextSecondary = animateThemeColor(target.textSecondary, "textSecondary")
    val animatedTextMuted = animateThemeColor(target.textMuted, "textMuted")
    val animatedPositive = animateThemeColor(target.positive, "positive")
    val animatedPositiveContainer = animateThemeColor(target.positiveContainer, "positiveContainer")
    val animatedNegative = animateThemeColor(target.negative, "negative")
    val animatedNegativeContainer = animateThemeColor(target.negativeContainer, "negativeContainer")
    val animatedFood = animateThemeColor(target.food, "food")
    val animatedFoodContainer = animateThemeColor(target.foodContainer, "foodContainer")
    val animatedHealth = animateThemeColor(target.health, "health")
    val animatedHealthContainer = animateThemeColor(target.healthContainer, "healthContainer")
    val animatedAi = animateThemeColor(target.ai, "ai")
    val animatedAiContainer = animateThemeColor(target.aiContainer, "aiContainer")

    val tokens = AppColorTokens(
        isDark = darkTheme,
        background = animatedBackground,
        surface = animatedSurface,
        elevatedSurface = animatedElevated,
        border = animatedBorder,
        accent = animatedAccent,
        secondaryAccent = animatedSecondary,
        textPrimary = animatedTextPrimary,
        textSecondary = animatedTextSecondary,
        textMuted = animatedTextMuted,
        positive = animatedPositive,
        positiveContainer = animatedPositiveContainer,
        negative = animatedNegative,
        negativeContainer = animatedNegativeContainer,
        food = animatedFood,
        foodContainer = animatedFoodContainer,
        health = animatedHealth,
        healthContainer = animatedHealthContainer,
        ai = animatedAi,
        aiContainer = animatedAiContainer,
        whatsApp = target.whatsApp,
        messenger = target.messenger,
        instagram = target.instagram,
        chartPalette = target.chartPalette,
    )

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = animatedAccent,
            onPrimary = Color(0xFF042230),
            primaryContainer = Color(0xFF0C4A6E),
            onPrimaryContainer = Color(0xFFE0F2FE),
            secondary = animatedSecondary,
            onSecondary = Color(0xFF1E1B4B),
            secondaryContainer = animatedAiContainer,
            onSecondaryContainer = Color(0xFFE0E7FF),
            tertiary = animatedHealth,
            onTertiary = Color(0xFF042F2E),
            tertiaryContainer = animatedHealthContainer,
            onTertiaryContainer = Color(0xFFCCFBF1),
            background = animatedBackground,
            onBackground = animatedTextPrimary,
            surface = animatedSurface,
            onSurface = animatedTextPrimary,
            surfaceVariant = animatedElevated,
            onSurfaceVariant = animatedTextSecondary,
            surfaceContainer = animatedSurface,
            surfaceContainerHigh = animatedElevated,
            surfaceContainerHighest = animatedElevated,
            outline = animatedBorder,
            outlineVariant = animatedBorder,
            error = animatedNegative,
            onError = Color.White,
            errorContainer = animatedNegativeContainer,
            onErrorContainer = Color(0xFFFFE4E6),
        )
    } else {
        lightColorScheme(
            primary = animatedAccent,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE0F2FE),
            onPrimaryContainer = Color(0xFF0C4A6E),
            secondary = animatedSecondary,
            onSecondary = Color.White,
            secondaryContainer = animatedAiContainer,
            onSecondaryContainer = Color(0xFF312E81),
            tertiary = animatedHealth,
            onTertiary = Color.White,
            tertiaryContainer = animatedHealthContainer,
            onTertiaryContainer = Color(0xFF115E59),
            background = animatedBackground,
            onBackground = animatedTextPrimary,
            surface = animatedSurface,
            onSurface = animatedTextPrimary,
            surfaceVariant = animatedElevated,
            onSurfaceVariant = animatedTextSecondary,
            surfaceContainer = animatedSurface,
            surfaceContainerHigh = animatedElevated,
            surfaceContainerHighest = animatedElevated,
            outline = animatedBorder,
            outlineVariant = animatedBorder,
            error = animatedNegative,
            onError = Color.White,
            errorContainer = animatedNegativeContainer,
            onErrorContainer = Color(0xFF881337),
        )
    }

    CompositionLocalProvider(LocalAppColors provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}

@Composable
fun FinancialControlAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    AppTheme(darkTheme = darkTheme, content = content)
}
