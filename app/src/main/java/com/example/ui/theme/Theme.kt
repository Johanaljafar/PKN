package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AkidahExtendedColors(
    val boardFrame: Color,
    val emptyCell: Color,
    val gold: Color,
    val goldContainer: Color,
    val success: Color,
    val isDark: Boolean,
)

val LocalAkidahColors = staticCompositionLocalOf {
    AkidahExtendedColors(
        boardFrame = LightBoardFrame,
        emptyCell = LightEmptyCell,
        gold = LightGold,
        goldContainer = LightGoldContainer,
        success = LightSuccess,
        isDark = false,
    )
}

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = Color(0xFFFADAD9),
    onPrimaryContainer = Color(0xFF41080B),
    secondary = LightGold,
    onSecondary = Color.White,
    secondaryContainer = LightGoldContainer,
    onSecondaryContainer = Color(0xFF3B2A00),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightBoardFrame,
    error = LightError,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = Color(0xFF5C151B),
    onPrimaryContainer = Color(0xFFFFD9D9),
    secondary = DarkGold,
    onSecondary = Color(0xFF2B2000),
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = Color(0xFFF6DF9E),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkBoardFrame,
    error = DarkError,
    onError = Color.White,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BlockBlastAkidahTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        AkidahExtendedColors(
            boardFrame = DarkBoardFrame,
            emptyCell = DarkEmptyCell,
            gold = DarkGold,
            goldContainer = DarkGoldContainer,
            success = DarkSuccess,
            isDark = true,
        )
    } else {
        AkidahExtendedColors(
            boardFrame = LightBoardFrame,
            emptyCell = LightEmptyCell,
            gold = LightGold,
            goldContainer = LightGoldContainer,
            success = LightSuccess,
            isDark = false,
        )
    }

    CompositionLocalProvider(LocalAkidahColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
