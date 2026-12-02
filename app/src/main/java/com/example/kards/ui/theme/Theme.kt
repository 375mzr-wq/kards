package com.example.kards.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Темна палітра
private val DarkBackground = Color(0xFF0E1116)
private val DarkSurface = Color(0xFF161B22)
private val DarkSurfaceVariant = Color(0xFF1F2630)
private val DarkOnBackground = Color(0xFFF0F6FC)
private val DarkOnSurface = Color(0xFFE6EDF3)
private val DarkOnSurfaceVariant = Color(0xFF9BA7B4)
private val DarkOutline = Color(0xFF30363D)
private val DarkPrimary = Color(0xFF58A6FF)
private val DarkOnPrimary = Color(0xFF061629)
private val DarkSecondaryContainer = Color(0xFF1C2D24)
private val DarkOnSecondaryContainer = Color(0xFF7EE787)
private val DarkErrorContainer = Color(0xFF36191D)
private val DarkOnErrorContainer = Color(0xFFFFA198)

// Світла палітра
private val LightBackground = Color(0xFFF6F8FA)
private val LightSurface = Color(0xFFFFFFFF)
private val LightSurfaceVariant = Color(0xFFEAEEF2)
private val LightOnBackground = Color(0xFF1F2328)
private val LightOnSurface = Color(0xFF1F2328)
private val LightOnSurfaceVariant = Color(0xFF57606A)
private val LightOutline = Color(0xFFD0D7DE)
private val LightPrimary = Color(0xFF0969DA)
private val LightOnPrimary = Color(0xFFFFFFFF)
private val LightSecondaryContainer = Color(0xFFDAFBE1)
private val LightOnSecondaryContainer = Color(0xFF116329)
private val LightErrorContainer = Color(0xFFFFEBE9)
private val LightOnErrorContainer = Color(0xFF82071E)

val KardsDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

val KardsLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

val KardsTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun KardsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KardsDarkColorScheme else KardsLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KardsTypography,
        content = content
    )
}
