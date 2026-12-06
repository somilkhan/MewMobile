package com.nuvio.app.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

internal data class ActionAccentStyle(
    val brush: Brush,
    val contentColor: Color,
)

@Composable
internal fun rememberActionAccentStyle(enabled: Boolean = true): ActionAccentStyle {
    val tokens = MaterialTheme.nuvio
    val brush = MaterialTheme.themePalette.accentBrush()
    val contentColor = if (enabled) tokens.colors.onAccent else tokens.colors.textMuted
    return ActionAccentStyle(brush = brush, contentColor = contentColor)
}
