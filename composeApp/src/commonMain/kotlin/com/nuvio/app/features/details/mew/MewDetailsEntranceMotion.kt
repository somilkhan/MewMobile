package com.nuvio.app.features.details

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.MewDetailsEntrance
import kotlin.time.TimeSource

// MO-07 details entrance (Rise / Curtain / Zoom from card / Fade). Runs once per opened title: only the hero
// and sections composed within the entrance window animate, so items scrolled in later appear instantly.

/** Entrances with a consumer. Poster morph needs a shared-element route transition and is not offered. */
internal val MEW_DETAILS_ENTRANCES: List<MewDetailsEntrance> = listOf(
    MewDetailsEntrance.Classic,
    MewDetailsEntrance.Rise,
    MewDetailsEntrance.Curtain,
    MewDetailsEntrance.ZoomFromCard,
    MewDetailsEntrance.Fade,
)

internal object MewDetailsEntranceWindow {
    private const val WINDOW_MS = 900L
    private var titleId: String? = null
    private var openedAt = TimeSource.Monotonic.markNow()

    /** True while [id] was opened less than the window ago (the first call for a new id opens it). */
    fun isOpen(id: String): Boolean {
        if (id != titleId) {
            titleId = id
            openedAt = TimeSource.Monotonic.markNow()
        }
        return openedAt.elapsedNow().inWholeMilliseconds < WINDOW_MS
    }
}

/** Entrance for the item at [index] (0 = hero) of title [titleId]; identity for Classic / motion off. */
@Composable
internal fun Modifier.mewDetailsEntrance(titleId: String, index: Int): Modifier {
    val studio = LocalMewStudio.current
    val motion = studio.motion
    val chosen = LocalMewDetailsRender.current.look.entrance
    if (chosen == MewDetailsEntrance.Classic || chosen == MewDetailsEntrance.PosterMorph || motion.isOff) return this
    // Reduced motion keeps only the opacity part of any entrance.
    val entrance = if (motion.isReduced) MewDetailsEntrance.Fade else chosen
    val animate = remember(titleId) { MewDetailsEntranceWindow.isOpen(titleId) }
    if (!animate) return this
    val progress = remember(titleId) { Animatable(0f) }
    val duration = when {
        motion.isReduced -> 160
        motion.isExpressive -> 420
        else -> 300
    }
    LaunchedEffect(titleId) {
        progress.animateTo(1f, tween(durationMillis = duration, delayMillis = index.coerceIn(0, 6) * 45, easing = FastOutSlowInEasing))
    }
    val risePx = with(LocalDensity.current) { 28.dp.toPx() }
    return when (entrance) {
        MewDetailsEntrance.Curtain -> this.drawWithContent {
            val p = progress.value
            clipRect(bottom = size.height * p) { this@drawWithContent.drawContent() }
        }
        else -> this.graphicsLayer {
            val p = progress.value
            alpha = p
            when (entrance) {
                MewDetailsEntrance.Rise -> translationY = (1f - p) * risePx
                MewDetailsEntrance.ZoomFromCard -> {
                    val s = 0.9f + 0.1f * p
                    scaleX = s
                    scaleY = s
                }
                else -> Unit
            }
        }
    }
}
