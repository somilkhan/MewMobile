package com.nuvio.app.features.home

// Mew Studio (nav): scroll-aware chrome state (motion M2, SNIPPETS §4). Progress follows the
// finger 1:1 with 8dp hysteresis, then settles with a velocity-projected spring. `progress` is a
// snapshot Float meant to be read in draw/layout lambdas only.

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.MewNavPillBehavior
import com.nuvio.app.core.ui.MewSpringToken
import com.nuvio.app.features.settings.MewNavStyle
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs

@Stable
internal class MewHomeChromeState(
    private val collapseDistancePx: Float,
    private val hysteresisPx: Float,
    private val settleSpec: () -> AnimationSpec<Float>,
    private val snapOnly: () -> Boolean,
) {
    /** 0 = expanded, 1 = collapsed / hidden / minimized. */
    var progress by mutableFloatStateOf(0f)
        private set

    private var slack = 0f
    private var lastDir = 0f

    fun expand() {
        progress = 0f
        slack = 0f
    }

    /** Pure step used by the connection (and tests): consumed list delta → new progress. */
    internal fun onScrollDelta(consumedY: Float) {
        if (consumedY == 0f) return
        val dir = if (consumedY < 0f) 1f else -1f
        if (dir != lastDir) {
            slack = 0f
            lastDir = dir
        }
        slack += abs(consumedY)
        if (slack < hysteresisPx) return
        progress = if (snapOnly()) {
            if (slack >= hysteresisPx * 3f) (if (dir > 0f) 1f else 0f) else progress
        } else {
            (progress + dir * abs(consumedY) / collapseDistancePx).coerceIn(0f, 1f)
        }
    }

    /** Target after a fling, using Apple's projection with deceleration 0.998. */
    internal fun settleTarget(velocityPxPerSec: Float): Float {
        val p = progress
        val d = MewHomeMotionValues.FlingDecay
        val projected = p + (velocityPxPerSec / 1000f) * d / (1f - d) / collapseDistancePx
        return when {
            abs(projected - p) > 0.05f -> if (projected > 0.5f) 1f else 0f
            else -> if (lastDir > 0f) 1f else 0f
        }
    }

    val connection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            // Overscroll at the very top (consumed 0, available > 0) always brings chrome back.
            if (consumed.y == 0f && available.y > 0f) {
                expand()
                return Offset.Zero
            }
            onScrollDelta(consumed.y)
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            val p = progress
            if (p == 0f || p == 1f) return Velocity.Zero
            val v = -consumed.y
            val target = settleTarget(v)
            animate(p, target, initialVelocity = v / collapseDistancePx, animationSpec = settleSpec()) { value, _ ->
                progress = value
            }
            return Velocity.Zero
        }
    }
}

@Composable
internal fun rememberMewHomeChromeState(): MewHomeChromeState {
    val density = LocalDensity.current
    val motion = rememberUpdatedState(currentMewHomeMotion())
    return remember(density) {
        with(density) {
            MewHomeChromeState(
                collapseDistancePx = MewHomeMotionValues.ChromeCollapseDistance.toPx(),
                hysteresisPx = MewHomeMotionValues.ChromeHysteresis.toPx(),
                settleSpec = { motion.value.spring(MewSpringToken.Smooth) },
                snapOnly = { motion.value.reduced },
            )
        }
    }
}

/**
 * App-wide chrome state shared between the tab host (scroll source) and the floating nav (consumer).
 * Null until the tab host composes [mewNavChromeSource].
 */
internal object MewNavChrome {
    var state by mutableStateOf<MewHomeChromeState?>(null)
}

/**
 * One-line hook on the tab host modifier: feeds nested scroll into [MewNavChrome] while a Studio nav
 * style or a scroll-linked pill behaviour (MO-02) is active; otherwise returns the receiver unchanged.
 */
internal fun Modifier.mewNavChromeSource(): Modifier = composed {
    val chrome = rememberMewHomeChromeState()
    DisposableEffect(chrome) {
        MewNavChrome.state = chrome
        onDispose { if (MewNavChrome.state === chrome) MewNavChrome.state = null }
    }
    val studio = LocalMewStudio.current
    val behaviour = resolveMewNavScroll(studio.nav.style, studio.motion.variants.navPill)
    val active = studio.nav.style != MewNavStyle.Classic || behaviour != MewNavPillBehavior.Pinned
    if (!active) {
        LaunchedEffect(Unit) { chrome.expand() }
        this
    } else {
        nestedScroll(chrome.connection)
    }
}

/**
 * One-line hook on the upstream floating pill modifier: applies the MO-02 scroll behaviour to the
 * Classic pill (Shrink / Hide / Recede). Studio nav styles apply it themselves.
 */
internal fun Modifier.mewNavPillBehavior(): Modifier = composed {
    val studio = LocalMewStudio.current
    val chrome = MewNavChrome.state
    if (studio.nav.style != MewNavStyle.Classic || chrome == null) return@composed this
    val behaviour = resolveMewNavScroll(MewNavStyle.Classic, studio.motion.variants.navPill)
    val travel = with(LocalDensity.current) { 96.dp.toPx() }
    mewNavScrollBehaviour(behaviour, chrome) { travel }
}

/** Applies a scroll behaviour to a whole nav container (draw phase only). */
internal fun Modifier.mewNavScrollBehaviour(
    behaviour: MewNavPillBehavior,
    chrome: MewHomeChromeState,
    hideTravelPx: () -> Float,
): Modifier = when (behaviour) {
    MewNavPillBehavior.Classic, MewNavPillBehavior.Pinned, MewNavPillBehavior.MinimizeToOrb -> this
    MewNavPillBehavior.ScrollLinkedShrink -> graphicsLayer {
        val s = 1f - 0.12f * chrome.progress
        scaleX = s
        scaleY = s
        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
    }
    MewNavPillBehavior.HideOnScroll -> graphicsLayer {
        val p = chrome.progress
        translationY = p * hideTravelPx()
        alpha = if (p < 0.7f) 1f else 1f - (p - 0.7f) / 0.3f
    }
    MewNavPillBehavior.Recede -> graphicsLayer {
        val p = chrome.progress
        val s = 1f - 0.08f * p
        scaleX = s
        scaleY = s
        alpha = 1f - 0.28f * p
        translationY = 6f * density * p
    }
}
