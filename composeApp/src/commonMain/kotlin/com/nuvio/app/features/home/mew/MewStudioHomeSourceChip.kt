package com.nuvio.app.features.home

// Mew Studio: Home-source control while a Mew Studio hero is active. The floating bottom-end
// "Home source · All extensions" FAB covered hero CTAs and poster rows; with a Studio hero it moves into
// the header lane (top-end, under the status bar) as a quiet 40dp glass button that is present while the
// hero is on screen and steps aside once the rows take over. Default / Off heroes keep the upstream FAB
// exactly as before (HomeScreen only switches on `mewStudioHeroPicked`).
//
// Skill rules: apple-design "controls recede when content leads"; mobile-android-design 48dp target
// (40dp visual inside a 48dp touch box), content description + Role.Button; emil-design-eng
// opacity/scale-only enter/exit, short (160–200ms) and interruptible.

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.nuvio
import androidx.compose.material3.MaterialTheme

/** Header-lane Home-source button used instead of [CloudStreamHomeFab] while a Mew Studio hero is active. */
@Composable
internal fun MewStudioHomeSourceChip(
    listState: LazyListState,
    selectionLabel: String,
    isAllExtensions: Boolean,
    hasSources: Boolean,
    isLoading: Boolean,
    updateCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = rememberCloudStreamHomeCopy()
    val label = if (isAllExtensions) copy.allExtensions else selectionLabel
    val description = if (hasSources) copy.fabContentDescription(label) else copy.fabSetupContentDescription
    // Lives in the hero's header lane only: it leaves before any row can scroll under it, so it never
    // shares a region with content cards or the nav pill (brief §6/§15: one glass object per region).
    val hideAfterPx = with(LocalDensity.current) { 200.dp.toPx() }
    val heroOnScreen by remember(listState, hideAfterPx) {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < hideAfterPx }
    }
    val motion = currentMewHomeMotion()
    AnimatedVisibility(
        visible = heroOnScreen,
        enter = fadeIn(motion.tweenMs(200)) + scaleIn(motion.tweenMs(200), initialScale = 0.9f),
        exit = fadeOut(motion.tweenMs(160)) + scaleOut(motion.tweenMs(160), targetScale = 0.9f),
        modifier = modifier.statusBarsPadding().padding(top = 4.dp, end = 8.dp),
    ) {
        Box(
            Modifier
                .size(48.dp)
                .testTag(CLOUDSTREAM_PROVIDER_PICKER_TAG)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .clearAndSetSemantics {
                    contentDescription = description
                    role = Role.Button
                    onClick(label = copy.fabClickLabel) {
                        onClick()
                        true
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.40f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isLoading -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    hasSources -> Icon(Icons.Rounded.Extension, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    else -> Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            if (updateCount > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.nuvio.colors.warning),
                )
            }
        }
    }
}
