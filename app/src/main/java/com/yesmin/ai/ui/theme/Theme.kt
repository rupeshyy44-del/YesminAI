package com.yesmin.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val JarvisDarkScheme = darkColorScheme(
    primary = NeonCyan,
    secondary = NeonPurple,
    tertiary = SoftPink,
    background = DarkBg,
    surface = CardBg,
    onPrimary = DarkBg,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun YesminTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = JarvisDarkScheme, content = content)
}
