package com.nuvio.app.features.home

// Mew Studio (home): every Home/Rows/Nav variant reads motion from the foundation scheme
// (core/ui/mew/MewMotion.kt) through these helpers, so the effective motion level (Off / Reduced
// from the OS, Lite, Comfort "follow device") always takes effect.

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.MewEasing
import com.nuvio.app.core.ui.MewMotionScheme
import com.nuvio.app.core.ui.mewMotion

internal object MewHomeMotionValues {
    const val EnterScale = 0.94f
    const val KenBurnsMaxScale = 1.06f
    const val AmbientHalfCycleMs = 14_000
    val ChromeCollapseDistance = 72.dp
    val ChromeHysteresis = 8.dp
    const val FlingDecay = 0.998f
}

@Composable
internal fun currentMewHomeMotion(): MewMotionScheme = mewMotion

/** Reduced or Off: fades/snaps only. */
internal val MewMotionScheme.reduced: Boolean get() = isReduced

/** Raw-duration tween honouring the effective level (Off → snap, Reduced → capped at 150 ms). */
internal fun <T> MewMotionScheme.tweenMs(durationMs: Int, easing: Easing = MewEasing.OutStrong): FiniteAnimationSpec<T> = when {
    isOff -> snap()
    isReduced -> androidx.compose.animation.core.tween(durationMs.coerceAtMost(150), easing = easing)
    else -> androidx.compose.animation.core.tween(durationMs, easing = easing)
}
