package com.nuvio.app.features.home

// Mew Studio (home): building blocks shared by the hero variants — artwork, title/logo,
// metadata layouts (IA §5.4), CTA rows, page indicators and auto-advance.
// Rules: pager offsets are read only inside graphicsLayer/layout/draw lambdas; no live blur.

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_home_details
import nuvio.composeapp.generated.resources.mew_home_details_title
import nuvio.composeapp.generated.resources.mew_home_go_to_page
import nuvio.composeapp.generated.resources.mew_home_page_counter
import nuvio.composeapp.generated.resources.mew_home_page_indicator
import nuvio.composeapp.generated.resources.mew_home_play
import nuvio.composeapp.generated.resources.mew_home_play_title
import nuvio.composeapp.generated.resources.mew_home_save_title
import nuvio.composeapp.generated.resources.mew_home_saved_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

/** Callbacks shared by every hero variant (same contract as the existing Mew hero). */
internal class MewHomeHeroActions(
    val onItemClick: ((MetaPreview) -> Unit)?,
    val onPlayClick: ((MetaPreview) -> Unit)?,
    val onSaveClick: ((MetaPreview) -> Unit)?,
    val isSaved: (MetaPreview) -> Boolean,
)

internal fun MetaPreview.mewBackdropUrl(): String? =
    banner?.takeIf(String::isNotBlank) ?: landscapePoster?.takeIf(String::isNotBlank) ?: poster?.takeIf(String::isNotBlank)

internal fun MetaPreview.mewPosterUrl(): String? =
    poster?.takeIf(String::isNotBlank) ?: banner?.takeIf(String::isNotBlank)

internal fun MetaPreview.mewLandscapeUrl(): String? =
    landscapePoster?.takeIf(String::isNotBlank) ?: banner?.takeIf(String::isNotBlank) ?: poster?.takeIf(String::isNotBlank)

/** Pager position of [page] relative to the settled page; draw/layout phase only. */
internal fun PagerState.mewPageOffset(page: Int): Float = (currentPage - page) + currentPageOffsetFraction

@Composable
internal fun MewHeroArtwork(
    url: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (url == null) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
        return
    }
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = contentScale,
        modifier = modifier,
    )
}

@Composable
internal fun MewHeroTitle(
    item: MetaPreview,
    title: MewHomeHeroTitle,
    modifier: Modifier = Modifier,
    maxLogoHeight: Dp = 64.dp,
    maxLogoWidth: Dp = 260.dp,
    textStyle: TextStyle = MaterialTheme.typography.headlineMedium,
    color: Color = Color.White,
    textAlign: TextAlign = TextAlign.Start,
    logoAlignment: Alignment = Alignment.CenterStart,
) {
    val logo = item.logo?.takeIf(String::isNotBlank)
    if (title == MewHomeHeroTitle.Logo && logo != null) {
        AsyncImage(
            model = logo,
            contentDescription = item.name,
            contentScale = ContentScale.Fit,
            alignment = logoAlignment,
            modifier = modifier.heightIn(max = maxLogoHeight).widthIn(max = maxLogoWidth),
        )
    } else {
        Text(
            text = item.name,
            style = textStyle.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            modifier = modifier,
        )
    }
}

// ---------------------------------------------------------------- Metadata layouts

@Composable
internal fun MewHeroMetadata(
    item: MetaPreview,
    style: MewHomeMetaStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.White.copy(alpha = 0.82f),
    centered: Boolean = false,
) {
    val tokens = item.mewMetaTokens()
    if (tokens.isEmpty()) return
    val arrangement = if (centered) Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(8.dp)
    when (style.effectiveFor(item)) {
        MewHomeMetaStyle.Variant, MewHomeMetaStyle.DotLine -> Text(
            text = tokens.joinToString(" • ") { it.label },
            style = MaterialTheme.typography.labelLarge,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            modifier = modifier,
        )
        MewHomeMetaStyle.Minimal -> Text(
            text = tokens.filter { it.kind == MewHomeMetaToken.Kind.Year || it.kind == MewHomeMetaToken.Kind.Genre }
                .take(2).joinToString(" • ") { it.label },
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            modifier = modifier,
        )
        MewHomeMetaStyle.ChipRow -> Row(modifier, horizontalArrangement = arrangement) {
            tokens.take(4).forEach { token -> MewMetaChip(token.label, highlighted = token.kind == MewHomeMetaToken.Kind.Rating) }
        }
        MewHomeMetaStyle.TwoTier -> Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val primary = tokens.filter { it.kind != MewHomeMetaToken.Kind.Genre }
            val genres = tokens.filter { it.kind == MewHomeMetaToken.Kind.Genre }
            if (primary.isNotEmpty()) {
                Text(
                    text = primary.joinToString("   ") { it.label },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (genres.isNotEmpty()) {
                Text(
                    text = genres.joinToString(" / ") { it.label }.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = color.copy(alpha = color.alpha * 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        MewHomeMetaStyle.IconRail -> Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            tokens.filter { it.kind != MewHomeMetaToken.Kind.Genre }.take(3).forEach { token ->
                val icon: ImageVector? = when (token.kind) {
                    MewHomeMetaToken.Kind.Rating -> Icons.Rounded.Star
                    MewHomeMetaToken.Kind.Runtime -> Icons.Rounded.Schedule
                    else -> null
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (icon != null) Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                    Text(token.label, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
                }
            }
        }
        MewHomeMetaStyle.ScoreFirst -> Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            val score = tokens.firstOrNull { it.kind == MewHomeMetaToken.Kind.Rating }
            if (score != null) {
                Text(
                    text = score.label,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = Color(0xFFF5C518),
                )
            }
            Text(
                text = tokens.filter { it.kind != MewHomeMetaToken.Kind.Rating }.take(3).joinToString(" • ") { it.label },
                style = MaterialTheme.typography.labelLarge,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MewMetaChip(label: String, highlighted: Boolean) {
    val shape = RoundedCornerShape(8.dp)
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = if (highlighted) Color.Black else Color.White,
        maxLines = 1,
        modifier = Modifier
            .clip(shape)
            .background(if (highlighted) Color(0xFFF5C518) else Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = if (highlighted) 0f else 0.12f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

// ---------------------------------------------------------------- CTA

@Composable
internal fun MewHeroCtaRow(
    item: MetaPreview,
    cta: MewHomeHeroCta,
    actions: MewHomeHeroActions,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    if (cta == MewHomeHeroCta.None) return
    val saved = actions.isSaved(item)
    Row(
        modifier = modifier,
        horizontalArrangement = if (centered) Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val playLabel = stringResource(Res.string.mew_home_play_title, item.name)
        when (cta) {
            MewHomeHeroCta.Full -> {
                MewHeroRoundButton(
                    icon = Icons.Rounded.PlayArrow,
                    label = playLabel,
                    filled = true,
                    onClick = { actions.onPlayClick?.invoke(item) },
                )
                MewHeroGlassPill(
                    text = stringResource(Res.string.mew_home_details),
                    icon = Icons.Rounded.Info,
                    label = stringResource(Res.string.mew_home_details_title, item.name),
                    onClick = { actions.onItemClick?.invoke(item) },
                )
            }
            else -> MewHeroGlassPill(
                text = stringResource(Res.string.mew_home_play),
                icon = Icons.Rounded.PlayArrow,
                label = playLabel,
                filled = true,
                onClick = { actions.onPlayClick?.invoke(item) },
            )
        }
        if (actions.onSaveClick != null) {
            MewHeroRoundButton(
                icon = if (saved) Icons.Rounded.Check else Icons.Rounded.Add,
                label = stringResource(if (saved) Res.string.mew_home_saved_title else Res.string.mew_home_save_title, item.name),
                filled = false,
                onClick = { actions.onSaveClick.invoke(item) },
            )
        }
    }
}

@Composable
internal fun MewHeroRoundButton(icon: ImageVector, label: String, filled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (filled) Color.White else Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = if (filled) 0f else 0.18f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (filled) Color.Black else Color.White, modifier = Modifier.size(26.dp))
    }
}

@Composable
internal fun MewHeroGlassPill(text: String, icon: ImageVector, label: String, onClick: () -> Unit, filled: Boolean = false) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (filled) Color.White else Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = if (filled) 0f else 0.18f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val tint = if (filled) Color.Black else Color.White
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = tint)
    }
}

// ---------------------------------------------------------------- Indicators

@Composable
internal fun MewHeroPageIndicator(
    style: MewHomeHeroIndicator,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) {
    val count = pagerState.pageCount
    if (count <= 1 || style == MewHomeHeroIndicator.None) return
    val scope = rememberCoroutineScope()
    val current = pagerState.currentPage
    if (style == MewHomeHeroIndicator.Counter) {
        val label = stringResource(Res.string.mew_home_page_indicator, current + 1, count)
        Text(
            text = stringResource(Res.string.mew_home_page_counter, current + 1, count),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp),
            color = color.copy(alpha = 0.86f),
            modifier = modifier.semantics { contentDescription = label },
        )
        return
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (style == MewHomeHeroIndicator.Bars) 4.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { page ->
            val goLabel = stringResource(Res.string.mew_home_go_to_page, page + 1)
            // 48dp-tall touch target (dots get 24dp width each so a 10-item row stays reasonable).
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Tab) { scope.launch { pagerState.animateScrollToPage(page) } }
                    .semantics { contentDescription = goLabel }
                    .padding(horizontal = if (style == MewHomeHeroIndicator.Bars) 0.dp else 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (style == MewHomeHeroIndicator.Bars) {
                    Box(
                        Modifier
                            .layout { measurable, constraints ->
                                val active = (1f - abs(pagerState.mewPageOffset(page))).coerceIn(0f, 1f)
                                val w = (14.dp.toPx() + 14.dp.toPx() * active).roundToInt()
                                val h = 3.dp.roundToPx()
                                val p = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(w, h))
                                layout(w, h) { p.place(0, 0) }
                            }
                            .graphicsLayer {
                                alpha = 0.35f + 0.65f * (1f - abs(pagerState.mewPageOffset(page))).coerceIn(0f, 1f)
                            }
                            .clip(CircleShape)
                            .background(color),
                    )
                } else {
                    Box(
                        Modifier
                            .size(7.dp)
                            .graphicsLayer {
                                val active = (1f - abs(pagerState.mewPageOffset(page))).coerceIn(0f, 1f)
                                alpha = 0.35f + 0.65f * active
                                scaleX = 1f + 0.3f * active
                                scaleY = scaleX
                            }
                            .clip(CircleShape)
                            .background(color),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Auto-advance

/** Advances the pager every [intervalMs]; pauses while the user drags; no-op when null or reduced motion. */
@Composable
internal fun MewHeroAutoAdvance(pagerState: PagerState, intervalMs: Long?, enabled: Boolean) {
    val dragged by pagerState.interactionSource.collectIsDraggedAsState()
    val motion = currentMewHomeMotion()
    LaunchedEffect(pagerState, intervalMs, enabled, dragged, pagerState.pageCount, motion.reduced) {
        if (!enabled || intervalMs == null || dragged || pagerState.pageCount <= 1) return@LaunchedEffect
        while (isActive) {
            delay(intervalMs)
            if (pagerState.isScrollInProgress) continue
            val next = (pagerState.currentPage + 1) % pagerState.pageCount
            if (motion.reduced) pagerState.scrollToPage(next) else pagerState.animateScrollToPage(next)
        }
    }
}

/** Content plane fade/parallax for pager page [page]. */
internal fun Modifier.mewHeroContentLayer(pagerState: PagerState, page: Int, factor: Float = 0.18f, reduced: Boolean = false): Modifier =
    graphicsLayer {
        val o = pagerState.mewPageOffset(page)
        alpha = (1f - abs(o) * 2f).coerceIn(0f, 1f)
        if (!reduced) translationX = -o * size.width * factor
    }

@Composable
internal fun MewHeroOverview(item: MetaPreview, show: Boolean, maxLines: Int = 3, modifier: Modifier = Modifier, centered: Boolean = false) {
    val text = item.description?.trim()?.takeIf(String::isNotEmpty)
    if (!show || text == null) return
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.78f),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = modifier,
    )
}

@Composable
internal fun MewHeroSpacer(height: Dp) = Spacer(Modifier.fillMaxWidth().heightIn(min = height, max = height).width(0.dp))
