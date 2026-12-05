package com.example.equipmentleasing.common.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class RolePalette(val primary: Color, val accent: Color, val background: Color, val card: Color, val text: Color, val muted: Color, val soft: Color, val navigation: Color)

val RenterPalette = RolePalette(Color(0xFF123D2B), Color(0xFFF27632), Color(0xFFF7F4EE), Color.White, Color(0xFF1E2923), Color(0xFF77817B), Color(0xFFE4F1E8), Color(0xFF123D2B))
val ManagerPalette = RolePalette(Color(0xFFF27632), Color(0xFFFF7A28), Color(0xFF101411), Color(0xFF202722), Color(0xFFF5F4F0), Color(0xFFA1AAA3), Color(0xFF34302A), Color(0xFF0A0D0B))
val AdminPalette = RolePalette(Color(0xFF5636BC), Color(0xFF7557DB), Color(0xFFF5F2FF), Color.White, Color(0xFF292443), Color(0xFF817B99), Color(0xFFECE7FF), Color.White)
val LocalRolePalette = staticCompositionLocalOf { RenterPalette }

val Forest: Color @Composable get() = LocalRolePalette.current.primary
val ForestDark: Color @Composable get() = LocalRolePalette.current.navigation
val Orange: Color @Composable get() = LocalRolePalette.current.accent
val Canvas: Color @Composable get() = LocalRolePalette.current.background
val CardSurface: Color @Composable get() = LocalRolePalette.current.card
val Ink: Color @Composable get() = LocalRolePalette.current.text
val Muted: Color @Composable get() = LocalRolePalette.current.muted
val Mint: Color @Composable get() = LocalRolePalette.current.soft

@Composable
fun LeasingTheme(content: @Composable () -> Unit) {
    val palette = LocalRolePalette.current
    MaterialTheme(colorScheme = lightColorScheme(
        primary = palette.primary, secondary = palette.accent, background = palette.background, surface = palette.card,
        onPrimary = Color.White, onBackground = palette.text, onSurface = palette.text
    ), content = content)
}
