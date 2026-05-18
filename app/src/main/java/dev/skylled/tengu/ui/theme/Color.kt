package dev.skylled.tengu.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Tengu's brand is a deep green (matches the launcher icon). Used as the static
// fallback palette when Material You dynamic color is unavailable (API < 31).

private val Green40 = Color(0xFF1F6F4A)
private val Green80 = Color(0xFF8FD9B6)
private val Green90 = Color(0xFFB9F0D2)
private val Green20 = Color(0xFF0B3F28)
private val Green10 = Color(0xFF042415)

private val Teal40 = Color(0xFF3C6B5E)
private val Teal80 = Color(0xFFA8D5C8)

private val Sand40 = Color(0xFF7A5B2E)
private val Sand80 = Color(0xFFE8C58E)

val LightColors = lightColorScheme(
    primary = Green40,
    onPrimary = Color.White,
    primaryContainer = Green90,
    onPrimaryContainer = Green10,
    secondary = Teal40,
    onSecondary = Color.White,
    tertiary = Sand40,
    background = Color(0xFFFBFDF8),
    onBackground = Color(0xFF191C1A),
    surface = Color(0xFFFBFDF8),
    onSurface = Color(0xFF191C1A),
    surfaceVariant = Color(0xFFDCE5DC),
    onSurfaceVariant = Color(0xFF404943),
)

val DarkColors = darkColorScheme(
    primary = Green80,
    onPrimary = Green20,
    primaryContainer = Green40,
    onPrimaryContainer = Green90,
    secondary = Teal80,
    onSecondary = Color(0xFF073B2E),
    tertiary = Sand80,
    background = Color(0xFF111412),
    onBackground = Color(0xFFE1E3DE),
    surface = Color(0xFF111412),
    onSurface = Color(0xFFE1E3DE),
    surfaceVariant = Color(0xFF404943),
    onSurfaceVariant = Color(0xFFC0C9C0),
)
