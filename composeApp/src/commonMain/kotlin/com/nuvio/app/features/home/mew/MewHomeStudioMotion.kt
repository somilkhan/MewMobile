package com.nuvio.app.features.home

// Mew Studio (home): local copy of the motion tokens from design/motion/SYSTEM.md.
// Every Home/Rows/Nav variant reads motion values from here only, so the switch to the
// foundation tokens (core/ui/mew/MewMotion.kt) is a single-file swap.

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

internal enum class MewHomeSpring(val dampingRatio: Float, val stiffness: Float) {
    Press(1.0f, 1500f),
    Snappy(1.0f, 630f),
    Smooth(1.0f, 320f),
    Bouncy(0.78f, 440f),
    Sheet(0.86f, 440f),
    Gentle(1.0f, 160f),
}

internal object MewHomeEasing {
    val OutStrong: Easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val InOut: Easing = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
    val Drawer: Easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
    val InOutSine: Easing = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)
}

internal object MewHomeDurations {
    const val Micro = 100
    const val Fast = 160
    const val Standard = 220
    const val Emphasized = 300
    const val Cinematic = 550
    const val AmbientHalfCycle = 14_000
    const val SkeletonPulseCycle = 1_800
    const val SkeletonStaggerMs = 65
    const val SkeletonElementStaggerMs = 40
}

internal object MewHomeMotionValues {
    const val PressScale = 0.97f
    val EnterOffset = 16.dp
    const val EnterScale = 0.94f
    const val KenBurnsMaxScale = 1.06f
    val ChromeCollapseDistance = 72.dp
    val ChromeHysteresis = 8.dp
    const val FlingDecay = 0.998f
}

/**
 * Motion level as seen by Home variants. `Reduced` clamps to fades/snaps (system "remove animations"
 * or the Studio motion level); `Lite` drops ambient loops.
 */
@Immutable
internal data class MewHomeMotion(
    val reduced: Boolean = false,
    val lite: Boolean = false,
    val animatorScale: Float = 1f,
) {
    val allowsAmbient: Boolean get() = !reduced && !lite && animatorScale > 0f

    fun <T> spring(token: MewHomeSpring): AnimationSpec<T> =
        if (reduced || animatorScale == 0f) snap() else spring(token.dampingRatio, token.stiffness)

    fun <T> tween(durationMs: Int, easing: Easing = MewHomeEasing.OutStrong): AnimationSpec<T> =
        if (reduced || animatorScale == 0f) snap() else tween(durationMs, easing = easing)
}

internal val LocalMewHomeMotion = compositionLocalOf { MewHomeMotion() }

@Composable
internal fun currentMewHomeMotion(): MewHomeMotion = LocalMewHomeMotion.current
