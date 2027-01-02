package com.nuvio.app.features.home

// Mew Studio (home): building blocks shared by the hero variants — artwork, title/logo,
// metadata layouts (IA §5.4), CTA rows, page indicators and auto-advance.
// Rules: pager offsets are read only inside graphicsLayer/layout/draw lambdas; no live blur.

import com.nuvio.app.core.ui.mewPreviewImageModel
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.luminance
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
import androidx.compose.material.icons.rounded.CalendarMonth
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
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.MewHeroTransition
import com.nuvio.app.core.ui.MewMetaFormat
import com.nuvio.app.core.ui.MewMetaToken
import com.nuvio.app.core.ui.MewMotionScheme
import com.nuvio.app.core.ui.displayLabel
import com.nuvio.app.features.settings.MewAgeBadge
import com.nuvio.app.features.settings.MewHeroCta
import com.nuvio.app.features.settings.MewHeroPageIndicator
import com.nuvio.app.features.settings.MewMaxGenres
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.settings.MewMetaScope
import com.nuvio.app.features.settings.MewMetaSeparator
import com.nuvio.app.features.settings.MewMetaStudio
import com.nuvio.app.features.settings.MewTitleDisplay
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
        model = mewPreviewImageModel(url),
        contentDescription = null,
        contentScale = contentScale,
        modifier = modifier,
    )
}

/**
 * Thumbnail/card art with a placeholder underneath: a tinted surface and the title (12sp by default), so a
 * missing, loading or failed image never leaves an empty slot (review cycle 2; design-taste "remove empty
 * slots"). The image draws over the placeholder once loaded.
 */
@Composable
internal fun MewTitledThumbnail(
    url: String?,
    title: String,
    modifier: Modifier = Modifier,
    titleSp: Float = 12f,
) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        androidx.compose.material3.Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = titleSp.sp,
                lineHeight = (titleSp * 1.33f).sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 6.dp)
                .clearAndSetSemantics {},
        )
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
internal fun MewHeroTitle(
    item: MetaPreview,
    title: MewTitleDisplay,
    modifier: Modifier = Modifier,
    maxLogoHeight: Dp = 64.dp,
    maxLogoWidth: Dp = 260.dp,
    textStyle: TextStyle = MaterialTheme.typography.headlineMedium,
    color: Color = Color.White,
    textAlign: TextAlign = TextAlign.Start,
    logoAlignment: Alignment = Alignment.CenterStart,
) {
    val logo = item.logo?.takeIf(String::isNotBlank)
    if (title == MewTitleDisplay.LogoWhenAvailable && logo != null) {
        AsyncImage(
            model = mewPreviewImageModel(logo),
            contentDescription = item.name,
            contentScale = ContentScale.Fit,
            alignment = logoAlignment,
            modifier = modifier.heightIn(max = maxLogoHeight).widthIn(max = maxLogoWidth),
        )
    } else {
        Text(
            text = item.mewDisplayName,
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

/** `studio.meta` as it applies to Home (MK-01 scope); separator and genre cap follow the user's pick. */
@Composable
private fun homeMetaStudio(): MewMetaStudio? {
    val meta = LocalMewStudio.current.meta
    return meta.takeIf { it.scope != MewMetaScope.DetailsOnly }
}

@Composable
internal fun MewHeroMetadata(
    item: MetaPreview,
    style: MewMetaLayout,
    modifier: Modifier = Modifier,
    color: Color = Color.White.copy(alpha = 0.82f),
    centered: Boolean = false,
) {
    val metaStudio = homeMetaStudio()
    val separator = metaStudio?.separator ?: MewMetaSeparator.Dot
    val maxGenres = when (metaStudio?.maxGenres) {
        MewMaxGenres.One -> 1
        MewMaxGenres.Three -> 3
        else -> 2
    }
    val outlinedAge = metaStudio?.ageBadge == MewAgeBadge.Outlined
    val raw = remember(item, maxGenres) { item.mewMetaTokens(maxGenres) }
    if (raw.isEmpty()) return
    val tokens = raw.map { it to it.displayLabel() }
    fun List<Pair<MewMetaToken, String>>.joined(sep: MewMetaSeparator = separator) = MewMetaFormat.join(map { it.second }, sep)
    val arrangement = if (centered) Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(8.dp)
    val align = if (centered) TextAlign.Center else TextAlign.Start
    when (style.effectiveFor(item)) {
        MewMetaLayout.Classic, MewMetaLayout.DotLine -> Text(
            text = tokens.joined(),
            style = MaterialTheme.typography.labelLarge,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = align,
            modifier = modifier,
        )
        MewMetaLayout.Minimal -> Text(
            text = tokens.filter { it.first.kind == MewMetaToken.Kind.Year || it.first.kind == MewMetaToken.Kind.Runtime }
                .take(2).joined(),
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = align,
            modifier = modifier,
        )
        MewMetaLayout.ChipRow -> Row(modifier, horizontalArrangement = arrangement) {
            tokens.take(5).forEach { (token, label) -> MewMetaChip(label, highlighted = token.kind == MewMetaToken.Kind.Rating) }
        }
        MewMetaLayout.TwoTier -> Column(
            modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            val primary = tokens.filter { it.first.kind != MewMetaToken.Kind.Genre && it.first.kind != MewMetaToken.Kind.Age }
            val age = tokens.firstOrNull { it.first.kind == MewMetaToken.Kind.Age }?.second
            val genres = tokens.filter { it.first.kind == MewMetaToken.Kind.Genre }
            if (primary.isNotEmpty()) {
                Text(
                    text = primary.joined(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (genres.isNotEmpty() || age != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    age?.let { MewAgeLabel(it, outlinedAge, color) }
                    if (genres.isNotEmpty()) {
                        Text(
                            text = genres.joined(MewMetaSeparator.Slash).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = color.copy(alpha = color.alpha * 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        MewMetaLayout.IconRail -> Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start), verticalAlignment = Alignment.CenterVertically) {
            tokens.filter { it.first.kind != MewMetaToken.Kind.Genre }.take(4).forEach { (token, label) ->
                val icon: ImageVector? = when (token.kind) {
                    MewMetaToken.Kind.Rating -> Icons.Rounded.Star
                    MewMetaToken.Kind.Runtime -> Icons.Rounded.Schedule
                    MewMetaToken.Kind.Year -> Icons.Rounded.CalendarMonth
                    else -> null
                }
                if (token.kind == MewMetaToken.Kind.Age) {
                    MewAgeLabel(label, outlinedAge, color)
                } else {
                    // Icon is decorative: one merged node reads only the text.
                    Row(
                        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (icon != null) Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                        Text(label, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
                    }
                }
            }
        }
        MewMetaLayout.ScoreFirst -> Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            val score = tokens.firstOrNull { it.first.kind == MewMetaToken.Kind.Rating }
            if (score != null) {
                Text(
                    text = score.second,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, fontFeatureSettings = "tnum"),
                    color = MewImdbYellow,
                )
            }
            Text(
                text = tokens.filter { it.first.kind != MewMetaToken.Kind.Rating }.take(3).joined(),
                style = MaterialTheme.typography.labelLarge,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val MewImdbYellow = Color(0xFFF5C518)

@Composable
private fun MewAgeLabel(text: String, outlined: Boolean, color: Color) {
    if (!outlined) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
        return
    }
    val shape = RoundedCornerShape(4.dp)
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = color,
        maxLines = 1,
        modifier = Modifier.border(1.dp, color.copy(alpha = 0.7f), shape).padding(horizontal = 6.dp, vertical = 1.dp),
    )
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

/**
 * Ink for hero buttons. White over artwork (default); heroes drawn on the themed page colour
 * (Spotlight, 3D carousel, Poster card) provide `textPrimary` so buttons stay legible in light themes.
 */
internal val LocalMewHeroInk = androidx.compose.runtime.staticCompositionLocalOf { Color.White }

@Composable
internal fun MewHeroCtaRow(
    item: MetaPreview,
    cta: MewHeroCta,
    actions: MewHomeHeroActions,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    val saved = actions.isSaved(item)
    Row(
        modifier = modifier,
        horizontalArrangement = if (centered) Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val playLabel = stringResource(Res.string.mew_home_play_title, item.name)
        val detailsLabel = stringResource(Res.string.mew_home_details_title, item.name)
        when (cta) {
            MewHeroCta.PlayOnly -> MewHeroGlassPill(
                text = stringResource(Res.string.mew_home_play),
                icon = Icons.Rounded.PlayArrow,
                label = playLabel,
                filled = true,
                onClick = { actions.onPlayClick?.invoke(item) },
            )
            MewHeroCta.IconButtons -> {
                MewHeroRoundButton(Icons.Rounded.PlayArrow, playLabel, filled = true) { actions.onPlayClick?.invoke(item) }
                MewHeroRoundButton(Icons.Rounded.Info, detailsLabel, filled = false) { actions.onItemClick?.invoke(item) }
            }
            MewHeroCta.VariantDefault, MewHeroCta.PlayAndInfo -> {
                MewHeroRoundButton(
                    icon = Icons.Rounded.PlayArrow,
                    label = playLabel,
                    filled = true,
                    onClick = { actions.onPlayClick?.invoke(item) },
                )
                MewHeroGlassPill(
                    text = stringResource(Res.string.mew_home_details),
                    icon = Icons.Rounded.Info,
                    label = detailsLabel,
                    onClick = { actions.onItemClick?.invoke(item) },
                )
            }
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
    val ink = LocalMewHeroInk.current
    val onInk = if (ink.luminance() > 0.5f) Color.Black else Color.White
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (filled) ink else ink.copy(alpha = 0.16f))
            .border(1.dp, ink.copy(alpha = if (filled) 0f else 0.22f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (filled) onInk else ink, modifier = Modifier.size(26.dp))
    }
}

@Composable
internal fun MewHeroGlassPill(text: String, icon: ImageVector, label: String, onClick: () -> Unit, filled: Boolean = false) {
    val ink = LocalMewHeroInk.current
    val onInk = if (ink.luminance() > 0.5f) Color.Black else Color.White
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (filled) ink else ink.copy(alpha = 0.16f))
            .border(1.dp, ink.copy(alpha = if (filled) 0f else 0.22f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val tint = if (filled) onInk else ink
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = tint)
    }
}

// ---------------------------------------------------------------- Indicators

@Composable
internal fun MewHeroPageIndicator(
    style: MewHeroPageIndicator,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) {
    val count = pagerState.pageCount
    if (count <= 1 || style == MewHeroPageIndicator.None) return
    val scope = rememberCoroutineScope()
    val current = pagerState.currentPage
    if (style == MewHeroPageIndicator.Counter) {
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
        horizontalArrangement = Arrangement.spacedBy(if (style == MewHeroPageIndicator.Bars) 4.dp else 0.dp),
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
                    .padding(horizontal = if (style == MewHeroPageIndicator.Bars) 0.dp else 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (style == MewHeroPageIndicator.Bars) {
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
        // Reduced motion: no auto-advance at all (HIG "make motion optional"; brief §9).
        if (!enabled || intervalMs == null || dragged || motion.reduced || pagerState.pageCount <= 1) return@LaunchedEffect
        while (isActive) {
            delay(intervalMs)
            if (pagerState.isScrollInProgress) continue
            val next = (pagerState.currentPage + 1) % pagerState.pageCount
            pagerState.animateScrollToPage(next)
        }
    }
}

/**
 * Backdrop layer of pager page [page] for the MO-03 hero transition. Classic keeps each variant's own
 * parallax; Reduced/Off fall back to a plain dissolve with no travel (motion REVIEW I7). Draw phase only.
 */
internal fun Modifier.mewHeroBackdropLayer(
    pagerState: PagerState,
    page: Int,
    motion: MewMotionScheme,
    ambient: State<Float>? = null,
): Modifier {
    val transition = when {
        motion.isOff -> null
        motion.isReduced -> MewHeroTransition.Dissolve
        else -> motion.variants.hero
    }
    return graphicsLayer {
        val o = pagerState.mewPageOffset(page)
        val d = abs(o).coerceIn(0f, 1f)
        var s = 1.04f
        val a = ambient?.value
        if (a != null) s *= 1f + (MewHomeMotionValues.KenBurnsMaxScale - 1f) * a
        when (transition) {
            null -> Unit
            MewHeroTransition.Classic, MewHeroTransition.KenBurns -> translationX = o * size.width * 0.6f
            MewHeroTransition.ParallaxDepth -> {
                translationX = o * size.width * 0.75f
                s *= 1f + 0.08f * d
            }
            MewHeroTransition.Dissolve -> {
                // Pin the art in place and cross-fade instead of sliding.
                translationX = o * size.width
                alpha = 1f - d
            }
            MewHeroTransition.WipeReveal -> {
                translationX = o * size.width
                if (o < 0f) {
                    val revealedFrom = size.width * d
                    shape = GenericShape { sz, _ -> addRect(Rect(revealedFrom, 0f, sz.width, sz.height)) }
                    clip = true
                }
            }
            MewHeroTransition.DepthStack -> {
                if (o > 0f) {
                    // Leaving page sinks back under the incoming one.
                    translationX = o * size.width
                    s *= 1f - 0.12f * d
                    alpha = 1f - 0.6f * d
                }
            }
        }
        scaleX = s
        scaleY = s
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
internal fun MewHeroOverview(
    item: MetaPreview,
    show: Boolean,
    maxLines: Int = 3,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    color: Color = Color.White.copy(alpha = 0.78f),
) {
    val text = item.description?.trim()?.takeIf(String::isNotEmpty)
    if (!show || text == null) return
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = modifier,
    )
}

@Composable
internal fun MewHeroSpacer(height: Dp) = Spacer(Modifier.fillMaxWidth().heightIn(min = height, max = height).width(0.dp))
