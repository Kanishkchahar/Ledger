package com.ledger.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val light = lightColorScheme(
    primary = Color(0xFF00694F), onPrimary = Color.White,
    primaryContainer = Color(0xFFD4F6E7), onPrimaryContainer = Color(0xFF00513E),
    secondary = Color(0xFF366757), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBF4E9), onSecondaryContainer = Color(0xFF005B43),
    tertiary = Color(0xFF466485), tertiaryContainer = Color(0xFFDFEAFA),
    error = Color(0xFFBB4933), errorContainer = Color(0xFFFFE9E3),
    background = Color(0xFFF5F7F5), onBackground = Color(0xFF15211F),
    surface = Color(0xFFF5F7F5), onSurface = Color(0xFF15211F),
    surfaceVariant = Color(0xFFE8EEEB), onSurfaceVariant = Color(0xFF5C6D68),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFF0F4F2),
    surfaceContainerHighest = Color(0xFFE9EFEC),
    outline = Color(0xFF879A93), outlineVariant = Color(0xFFDBE4DF)
)

private val dark = darkColorScheme(
    primary = Color(0xFF8AEAC4), onPrimary = Color(0xFF003D30),
    primaryContainer = Color(0xFF153F35), onPrimaryContainer = Color(0xFFA4F6D6),
    secondary = Color(0xFFB3D4C6), onSecondary = Color(0xFF103A30),
    secondaryContainer = Color(0xFF1B4036), onSecondaryContainer = Color(0xFF91EBCB),
    tertiary = Color(0xFFABCAF1), tertiaryContainer = Color(0xFF20354C),
    error = Color(0xFFFFA38B), errorContainer = Color(0xFF492D28),
    background = Color(0xFF0D1214), onBackground = Color(0xFFF0F5F3),
    surface = Color(0xFF0D1214), onSurface = Color(0xFFF0F5F3),
    surfaceVariant = Color(0xFF26312F), onSurfaceVariant = Color(0xFFA4B5B0),
    surfaceContainerLowest = Color(0xFF0A0F10), surfaceContainerLow = Color(0xFF141B1C),
    surfaceContainer = Color(0xFF171F21), surfaceContainerHigh = Color(0xFF20292B),
    surfaceContainerHighest = Color(0xFF293535),
    outline = Color(0xFF687C78), outlineVariant = Color(0xFF2B3637)
)

@Composable
fun LedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoled: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = when {
        amoled -> dark.copy(surface = Color.Black, background = Color.Black,
            surfaceContainer = Color(0xFF101415), surfaceContainerLow = Color.Black)
        darkTheme -> dark
        else -> light
    }
    MaterialTheme(
        colorScheme = colors,
        typography = LedgerTypography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(22.dp),
            extraLarge = RoundedCornerShape(28.dp)
        ),
        content = content
    )
}
