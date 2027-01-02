package com.nuvio.app.core.ui

// Mew status-bar scrim (design review cycle 1, X4): once content scrolls under the clock, a vertical
// gradient (black 70% → 0) of status inset + 24dp fades in on the effects-default spring, so posters and
// titles never sit bare under the status bar. Used by every Mew surface (Studio heroes on Home, Mew
// details heroes); Default surfaces are unchanged.

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** Effects-default spring (M3 expressive): critically damped, fast. */
internal const val MEW_EFFECTS_DEFAULT_DAMPING = 1f
internal const val MEW_EFFECTS_DEFAULT_STIFFNESS = 1600f

/** Scrim alpha target: shown once the content has moved at all under the status bar. */
internal fun mewStatusScrimVisible(firstVisibleItemIndex: Int, firstVisibleItemScrollOffset: Int): Boolean =
    firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0

@Composable
internal fun rememberMewStatusScrimVisible(listState: LazyListState): State<Boolean> = remember(listState) {
    derivedStateOf { mewStatusScrimVisible(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) }
}

@Composable
internal fun rememberMewStatusScrimVisible(scrollState: ScrollState): State<Boolean> = remember(scrollState) {
    derivedStateOf { scrollState.value > 0 }
}

/** Place at the top of the screen's root box (e.g. `Modifier.align(Alignment.TopCenter)`). */
@Composable
internal fun MewStatusBarScrim(visible: Boolean, modifier: Modifier = Modifier) {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(MEW_EFFECTS_DEFAULT_DAMPING, MEW_EFFECTS_DEFAULT_STIFFNESS),
        label = "mewStatusScrim",
    )
    val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier
            .fillMaxWidth()
            .height(inset + 24.dp)
            .graphicsLayer { this.alpha = alpha }
            .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.70f), 1f to Color.Transparent)),
    )
}
