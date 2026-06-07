package com.adrianmoreno.desconecta.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Scheme = darkColorScheme(
    primary = Color(0xFF64FFDA),
    onPrimary = Color(0xFF0A192F),
    background = Color(0xFF0A192F),
    onBackground = Color(0xFFCCD6F6),
    surface = Color(0xFF112240),
    onSurface = Color(0xFFCCD6F6),
    surfaceVariant = Color(0xFF1E3A5F),
)

@Composable
fun DesconectaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
