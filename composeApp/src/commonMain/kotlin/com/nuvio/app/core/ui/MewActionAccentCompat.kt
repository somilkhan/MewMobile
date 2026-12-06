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

internal data class AutomaticActionBrush(
    val brush: Brush,
    val glowColor: Color? = null,
)

@Composable
internal fun rememberAutomaticActionBrush(): AutomaticActionBrush? =
    AutomaticActionBrush(
        brush = MaterialTheme.themePalette.accentBrush(),
        glowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
    )

@Composable
internal fun rememberAnimatedSoftBrush(): Brush? {
    val theme = MaterialTheme.appTheme
    if (!theme.isEnhanced && theme != AppTheme.CUSTOM) return null
    val palette = MaterialTheme.themePalette
    return Brush.horizontalGradient(
        colors = listOf(
            palette.secondary.copy(alpha = 0.24f),
            palette.secondaryVariant.copy(alpha = 0.14f),
            Color.Transparent,
        ),
    )
}

@Composable
internal fun rememberAnimatedLineBrush(): Brush? {
    val theme = MaterialTheme.appTheme
    if (!theme.isEnhanced && theme != AppTheme.CUSTOM) return null
    return MaterialTheme.themePalette.accentBrush()
}
