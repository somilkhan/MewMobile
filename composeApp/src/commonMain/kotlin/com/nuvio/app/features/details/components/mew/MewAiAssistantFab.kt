package com.nuvio.app.features.details.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioTokens
import com.nuvio.app.core.ui.accentBrush
import com.nuvio.app.core.ui.glass.ambientLiquidGlass
import com.nuvio.app.core.ui.gradientMask
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.nuvioKeyboardFocusIndicator
import com.nuvio.app.core.ui.themePalette
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.ai_chat_title
import org.jetbrains.compose.resources.stringResource

/** Height of the AI assistant button; the details list reserves this much space below its last row. */
internal val MewAiAssistantFabHeight: Dp = 48.dp

/** Space the details list must leave at the bottom so the assistant button never covers content. */
internal val MewAiAssistantFabClearance: Dp = MewAiAssistantFabHeight + 18.dp

@Composable
internal fun MewAiAssistantFab(
    listState: LazyListState,
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val expanded by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 48
        }
    }
    val label = stringResource(Res.string.ai_chat_title)
    val tokens = MaterialTheme.nuvio
    val palette = MaterialTheme.themePalette
    val useGradient = palette.accentGradient.size >= 2
    val shape = tokens.shapes.chip

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(tokens.motion.normalMillis, easing = tokens.motion.standard)) +
            scaleIn(tween(tokens.motion.normalMillis, easing = tokens.motion.standard), initialScale = 0.85f),
        exit = fadeOut(tween(tokens.motion.fastMillis, easing = tokens.motion.accelerate)) +
            scaleOut(tween(tokens.motion.fastMillis, easing = tokens.motion.accelerate), targetScale = 0.85f),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = MewAiAssistantFabHeight)
                .clip(shape)
                .ambientLiquidGlass(
                    shape = shape,
                    tint = tokens.colors.surfaceCard.copy(alpha = tokens.opacity.medium),
                    fallback = tokens.colors.surfaceElevated.copy(alpha = tokens.opacity.overlayHeavy),
                    blurRadius = 18.dp,
                    refractionHeight = 10.dp,
                    refractionAmount = 14.dp,
                )
                .border(tokens.borders.hairline, tokens.colors.borderDefault, shape)
                .nuvioKeyboardFocusIndicator(shape, rememberAsContentFocus = false)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = NuvioTokens.Space.s14, vertical = NuvioTokens.Space.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = if (expanded) null else label,
                tint = if (useGradient) tokens.colors.textPrimary else tokens.colors.accent,
                modifier = Modifier
                    .size(NuvioTokens.Icon.md)
                    .then(if (useGradient) Modifier.gradientMask(palette.accentBrush()) else Modifier),
            )
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(tokens.motion.fastMillis)) + expandHorizontally(tween(tokens.motion.normalMillis)),
                exit = fadeOut(tween(tokens.motion.fastMillis)) + shrinkHorizontally(tween(tokens.motion.normalMillis)),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.colors.textPrimary,
                    maxLines = 1,
                    modifier = Modifier.padding(start = tokens.spacing.controlGap, end = NuvioTokens.Space.s4),
                )
            }
        }
    }
}
