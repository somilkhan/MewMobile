package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.em
import com.nuvio.app.features.settings.MewDensity
import com.nuvio.app.features.settings.MewDisplayFace
import com.nuvio.app.features.settings.MewEffectsStudio
import com.nuvio.app.features.settings.MewHeaderCase
import com.nuvio.app.features.settings.MewStudioResolved
import com.nuvio.app.features.settings.MewTextScrim
import com.nuvio.app.features.settings.MewTypeStudio
import com.nuvio.app.features.settings.MewVignette

// Consumer helpers for the global categories (Typography / Effects / Comfort). Home and details variants
// call these so every surface reads the same knob the same way. Classic values return the input unchanged.

/** TY-03: display face for Mew hero titles, eyebrows and numerals (never body text). */
internal fun MewDisplayFace.applyTo(base: TextStyle): TextStyle = when (this) {
    MewDisplayFace.Classic -> base
    MewDisplayFace.CondensedCaps -> base.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em)
    MewDisplayFace.LightLarge -> base.copy(
        fontWeight = FontWeight.Light,
        fontSize = base.fontSize.scaledOrSame(1.15f),
        lineHeight = base.lineHeight.scaledOrSame(1.1f),
    )
    MewDisplayFace.SerifDisplay -> base.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold)
}

private fun TextUnit.scaledOrSame(factor: Float): TextUnit = if (isSpecified) this * factor else this

/** TY-03: Condensed caps also upper-cases the text. */
internal fun MewDisplayFace.transformText(text: String): String =
    if (this == MewDisplayFace.CondensedCaps) text.uppercase() else text

/** TY-04: section header case for Mew headers. Small caps = upper case + tracking. */
internal fun MewHeaderCase.transformText(text: String): String =
    if (this == MewHeaderCase.SmallCaps) text.uppercase() else text

internal fun MewHeaderCase.applyTo(base: TextStyle): TextStyle =
    if (this == MewHeaderCase.SmallCaps) base.copy(fontSize = base.fontSize.scaledOrSame(0.85f), letterSpacing = 0.08.em) else base

/** TY-05: tabular numerals for Mew meta lines. */
internal fun MewTypeStudio.metaStyle(base: TextStyle): TextStyle =
    if (tabularNumerals) base.copy(fontFeatureSettings = "tnum") else base

/** TY-02: scales a Mew spacing value. Comfortable = unchanged. */
internal fun MewDensity.scale(spacing: Dp): Dp = when (this) {
    MewDensity.Comfortable -> spacing
    MewDensity.Compact -> spacing * 0.75f
    MewDensity.Spacious -> spacing * 1.3f
}

/** TY-01: font scale to apply. Off = forced 1 (today); on = system scale capped at 1.3. */
internal fun mewFontScale(respectSystemTextSize: Boolean, systemFontScale: Float): Float =
    if (respectSystemTextSize) systemFontScale.coerceIn(0.85f, 1.3f) else 1f

/** EF-01: edge darkening over artwork. */
internal fun Modifier.mewVignette(vignette: MewVignette): Modifier {
    val alpha = when (vignette) {
        MewVignette.Off -> return this
        MewVignette.Soft -> 0.35f
        MewVignette.Strong -> 0.6f
    }
    return drawWithContent {
        drawContent()
        drawRect(
            Brush.radialGradient(
                0.55f to Color.Transparent,
                1f to Color.Black.copy(alpha = alpha),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = maxOf(size.width, size.height) * 0.75f,
            ),
        )
    }
}

/** EF-02: static film grain (deterministic, never animated). */
internal fun Modifier.mewFilmGrain(enabled: Boolean): Modifier {
    if (!enabled) return this
    return drawWithContent {
        drawContent()
        val step = 6f
        val points = ArrayList<Offset>()
        var seed = 0x2545F491
        var y = 0f
        while (y < size.height) {
            var x = 0f
            while (x < size.width) {
                seed = seed xor (seed shl 13)
                seed = seed xor (seed ushr 17)
                seed = seed xor (seed shl 5)
                if (seed and 3 == 0) points += Offset(x + (seed and 7), y + ((seed shr 3) and 7))
                x += step
            }
            y += step
        }
        drawPoints(points, PointMode.Points, Color.White.copy(alpha = 0.06f), strokeWidth = 1.5f)
    }
}

/**
 * EF-04 + CF-03/05: brush for the scrim behind hero copy, or null for none. [auto] is the variant's own
 * default scrim (what "Auto" means for that surface). Progressive blur callers add the blur themselves
 * when [MewMotionScheme.allowsBlur]; the brush is still returned as the fallback/base.
 */
internal fun MewStudioResolved.heroScrimBrush(auto: Brush?, base: Color = Color.Black): Brush? {
    val comfort = comfort
    return when (effects.textScrim) {
        MewTextScrim.Off -> if (comfort.highContrastText) strongScrim(base) else null
        MewTextScrim.Auto -> if (comfort.highContrastText) strongScrim(base) else auto
        MewTextScrim.Always, MewTextScrim.ProgressiveBlur -> strongScrim(base)
    }
}

private fun strongScrim(base: Color): Brush = Brush.verticalGradient(
    0f to Color.Transparent,
    0.45f to base.copy(alpha = 0.55f),
    1f to base.copy(alpha = 0.85f),
)

/** CF-04: minimum target for Mew controls. */
internal fun MewStudioResolved.minTouchTarget(standard: Dp): Dp =
    if (comfort.biggerTouchTargets && standard < MewStudioRowMinHeight) MewStudioRowMinHeight else standard

/** CF-03: whether Mew surfaces must be opaque. */
internal val MewStudioResolved.solidSurfaces: Boolean get() = comfort.reduceTransparency

/** CF-01/02: autoplay / sound gates for Mew-controlled previews. */
internal val MewStudioResolved.allowsAutoplayPreviews: Boolean get() = !comfort.noAutoplayPreviews
internal val MewStudioResolved.previewsStartMuted: Boolean get() = comfort.previewsStartMuted

/** Convenience for effects in composition. */
internal val mewEffects: MewEffectsStudio
    @Composable get() = LocalMewStudio.current.effects
