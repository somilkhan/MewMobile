package com.nuvio.app.features.home

// Mew Studio: Home-source control while a Mew Studio hero is active. The floating bottom-end
// "Home source · All extensions" FAB covered hero CTAs and poster rows, so with a Studio hero it moves into
// the header lane. Design review cycle 1 (X6): the earlier 40dp icon-only glass circle floated over the
// artwork, touched the clearlogo and the carousel card, and lost the "All extensions" meaning. It is now a
// text chip `All extensions ▾`: 32dp high inside a 48dp touch target, under the status inset, 16dp from
// the start edge, on an opaque backing, and it sits in the lane above any card's art bounds. It is present
// while the hero is on screen and steps aside once the rows take over. Default / Off heroes keep the
// upstream FAB exactly as before (HomeScreen only switches on `mewStudioHeroPicked`).

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.app.core.ui.nuvio

/** Header-lane Home-source chip used instead of [CloudStreamHomeFab] while a Mew Studio hero is active. */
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
    // Lives in the hero's header lane only: it leaves before any row can scroll under it.
    val hideAfterPx = with(LocalDensity.current) { 200.dp.toPx() }
    val heroOnScreen by remember(listState, hideAfterPx) {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < hideAfterPx }
    }
    val motion = currentMewHomeMotion()
    val colors = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible = heroOnScreen,
        enter = fadeIn(motion.tweenMs(200)),
        exit = fadeOut(motion.tweenMs(160)),
        modifier = modifier.statusBarsPadding().padding(start = 16.dp, top = 4.dp),
    ) {
        // 48dp touch target around the 32dp chip.
        Box(
            Modifier
                .heightIn(min = 48.dp)
                .testTag(CLOUDSTREAM_PROVIDER_PICKER_TAG)
                .clickable(role = Role.Button, onClick = onClick)
                .clearAndSetSemantics {
                    contentDescription = description
                    role = Role.Button
                    onClick(label = copy.fabClickLabel) {
                        onClick()
                        true
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceContainerHigh)
                    .padding(start = 10.dp, end = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    isLoading -> CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.onSurface)
                    hasSources -> Icon(Icons.Rounded.Extension, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(16.dp))
                    else -> Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 200.dp),
                )
                if (updateCount > 0) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.nuvio.colors.warning))
                }
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Floating Home-source FAB while a Mew row/card style is active (design review cycle 2, X6): the icon-only
 * circle it collapsed to on scroll covered poster art and titles (phone/row_two_row_grid_end). It now leaves
 * entirely while Home scrolls down and comes back, expanded, on scroll-up ([visible] = the upstream
 * scroll-direction state). Reduced motion: fade only.
 */
@Composable
internal fun MewHidingHomeFab(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val motion = currentMewHomeMotion()
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(motion.tweenMs(200)),
        exit = fadeOut(motion.tweenMs(160)),
        modifier = modifier,
    ) { content() }
}
