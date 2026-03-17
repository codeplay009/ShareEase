package com.shareease.offline.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkScheme = darkColorScheme(
    primary = Cyan,
    secondary = Mint,
    background = Night,
    surface = NightSoft,
    surfaceVariant = Slate,
    onPrimary = Night,
    onSecondary = Night,
    onBackground = Sand,
    onSurface = Sand,
    onSurfaceVariant = Muted,
)

@Composable
fun ShareEaseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        content = content,
    )
}
