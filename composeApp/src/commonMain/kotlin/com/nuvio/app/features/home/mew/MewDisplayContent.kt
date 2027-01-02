package com.nuvio.app.features.home

// Mew display content: the shared "content foundation" every Mew hero (Home and Details) draws with,
// so they read like the Default hero: logo art first, a cleaned title fallback, the Default metadata
// rows, one CTA cluster and the Default stretching dots. Surfaces outside heroes may reuse the same
// primitives (see MewDisplayTitle.kt for the pure title cleaner).
//
// Skill rules applied (see PR body): apple-design §3 interruptibility / §4 springs / §14 reduced motion /
// §15 negative tracking on display type; emil-design-eng "press feedback 0.97", "transform + opacity only";
// mobile-android-design 48dp targets + content descriptions.

import com.nuvio.app.core.ui.mewPreviewImageModel
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.MewHapticsLevel
import com.nuvio.app.core.ui.MewSpringToken
import com.nuvio.app.features.home.components.HomeHeroMetaRows
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.home_view_details
import nuvio.composeapp.generated.resources.mew_home_details_title
import nuvio.composeapp.generated.resources.mew_home_go_to_page
import nuvio.composeapp.generated.resources.mew_home_save_title
import nuvio.composeapp.generated.resources.mew_home_saved_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

/** Horizontal alignment of a hero's copy block. Phones centre like Default; editorial looks start-align. */
internal enum class MewDisplayAlign { Start, Center }

/** Rating flags the Default hero uses; provided once by the hero slot so every primitive matches Default. */
@Immutable
internal data class MewHeroDisplayFlags(
    val showImdbRating: Boolean = true,
    val showMdbListRatings: Boolean = false,
    val ratingOrder: List<String> = emptyList(),
)

internal val LocalMewHeroDisplayFlags = staticCompositionLocalOf { MewHeroDisplayFlags() }

/**
 * Hero items enriched exactly like Default (details logo, genres, rating, runtime, age) via the upstream
 * HomeHeroMetaRepository cache, plus the Default rating flags. Read-only: source items are not mutated.
 */
@Composable
internal fun rememberMewHeroDisplay(items: List<MetaPreview>): Pair<List<MetaPreview>, MewHeroDisplayFlags> {
    val state = rememberHomeHeroState(items)
    val flags = remember(state.showImdbRating, state.showMdbListRatings, state.ratingOrder) {
        MewHeroDisplayFlags(state.showImdbRating, state.showMdbListRatings, state.ratingOrder)
    }
    return state.items to flags
}

/**
 * Title art: the item's logo when it has one (same source and 2.6:1 box as Default), otherwise the
 * cleaned display name in heavy display type. A logo that fails to load falls back to the text.
 */
@Composable
internal fun MewDisplayTitleArt(
    item: MetaPreview,
    modifier: Modifier = Modifier,
    align: MewDisplayAlign = MewDisplayAlign.Center,
    preferLogo: Boolean = true,
    logoWidthFraction: Float = 0.62f,
    maxLogoWidth: Dp = 320.dp,
    maxLogoHeight: Dp = 124.dp,
    textStyle: TextStyle = MaterialTheme.typography.displaySmall,
    color: Color = Color.White,
    maxLines: Int = 2,
    textWeight: FontWeight = FontWeight.Black,
    letterSpacing: TextUnit = (-0.5).sp,
) {
    val logo = item.logo?.takeIf(String::isNotBlank)
    var logoFailed by remember(logo) { mutableStateOf(false) }
    val name = remember(item.name) { item.mewDisplayName }
    if (preferLogo && logo != null && !logoFailed) {
        AsyncImage(
            model = mewPreviewImageModel(logo),
            contentDescription = name,
            contentScale = ContentScale.Fit,
            alignment = if (align == MewDisplayAlign.Center) Alignment.Center else Alignment.CenterStart,
            onError = { logoFailed = true },
            modifier = modifier
                .fillMaxWidth(logoWidthFraction)
                .widthIn(max = maxLogoWidth)
                .heightIn(max = maxLogoHeight)
                .aspectRatio(2.6f),
        )
    } else {
        Text(
            text = name,
            // Display sizes want tight leading and negative tracking (apple-design §15).
            style = textStyle.copy(fontWeight = textWeight, letterSpacing = letterSpacing, lineHeight = textStyle.fontSize * 1.08f),
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (align == MewDisplayAlign.Center) TextAlign.Center else TextAlign.Start,
            modifier = modifier,
        )
    }
}

/** The Default hero's metadata rows (type · genre · runtime · year · IMDb, age/status badge) for any Mew hero. */
@Composable
internal fun MewDisplayMeta(item: MetaPreview, align: MewDisplayAlign = MewDisplayAlign.Center) {
    val flags = LocalMewHeroDisplayFlags.current
    HomeHeroMetaRows(
        item = item,
        isTablet = align == MewDisplayAlign.Start,
        showImdbRating = flags.showImdbRating,
        showMdbListRatings = flags.showMdbListRatings,
        ratingOrder = flags.ratingOrder,
    )
}

/**
 * One CTA cluster: a single filled "View Details" pill (the Default action) and, when saving is
 * available, a quiet round "+ / ✓" My List button. Press feedback scales to 0.97 on a Press spring.
 */
@Composable
internal fun MewDisplayCtaCluster(
    item: MetaPreview,
    actions: MewHomeHeroActions,
    modifier: Modifier = Modifier,
    align: MewDisplayAlign = MewDisplayAlign.Center,
    ink: Color = LocalMewHeroInk.current,
) {
    val onInk = if (ink.luminance() > 0.5f) Color.Black else Color.White
    val detailsLabel = stringResource(Res.string.mew_home_details_title, item.mewDisplayName)
    Row(
        modifier = modifier,
        horizontalArrangement = if (align == MewDisplayAlign.Center) Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MewPressable(
            onClick = { actions.onItemClick?.invoke(item) },
            label = detailsLabel,
            // Exactly 48dp tall on every size class (design review: the tablet CTA read as 28dp).
            modifier = Modifier.height(48.dp).clip(CircleShape).background(ink.copy(alpha = 0.92f)),
        ) {
            Text(
                text = stringResource(Res.string.home_view_details),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
                color = onInk,
                modifier = Modifier.padding(horizontal = 28.dp),
            )
        }
        val onSave = actions.onSaveClick
        if (onSave != null) {
            val saved = actions.isSaved(item)
            val saveLabel = stringResource(if (saved) Res.string.mew_home_saved_title else Res.string.mew_home_save_title, item.mewDisplayName)
            MewPressable(
                onClick = { onSave(item) },
                label = saveLabel,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.14f))
                    .border(1.dp, ink.copy(alpha = 0.22f), CircleShape),
            ) {
                Icon(if (saved) Icons.Rounded.Check else Icons.Rounded.Add, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun MewPressable(onClick: () -> Unit, label: String, modifier: Modifier, content: @Composable () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val motion = currentMewHomeMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !motion.reduced) 0.97f else 1f,
        animationSpec = spring(MewSpringToken.Press.dampingRatio, MewSpringToken.Press.stiffness),
        label = "mewPress",
    )
    Box(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(modifier)
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * Default's page indicator: 8dp dots, the active one stretching to 32dp, alpha 0.35 → 0.92. Width is
 * resolved in the layout phase from the pager position so swiping never recomposes; 24dp-tall targets.
 */
@Composable
internal fun MewDisplayPageDots(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
) {
    val count = pagerState.pageCount
    if (count <= 1) return
    val scope = rememberCoroutineScope()
    val motion = currentMewHomeMotion()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { page ->
            val goLabel = stringResource(Res.string.mew_home_go_to_page, page + 1)
            Box(
                Modifier
                    .heightIn(min = 24.dp)
                    .clickable(role = Role.Tab) {
                        scope.launch { if (motion.reduced) pagerState.scrollToPage(page) else pagerState.animateScrollToPage(page) }
                    }
                    .semantics { contentDescription = goLabel },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .layout { measurable, _ ->
                            val active = (1f - abs(pagerState.mewPageOffset(page))).coerceIn(0f, 1f)
                            val w = (8.dp.toPx() + 24.dp.toPx() * active).roundToInt()
                            val h = 8.dp.roundToPx()
                            val p = measurable.measure(Constraints.fixed(w, h))
                            layout(w, h) { p.place(0, 0) }
                        }
                        .graphicsLayer { alpha = 0.35f + 0.57f * (1f - abs(pagerState.mewPageOffset(page))).coerceIn(0f, 1f) }
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Motion primitives

/**
 * Backdrop of pager page [page]: parallax (art travels at half the page speed) plus a crossfade, so the
 * incoming art dissolves over the outgoing one. Reduced motion pins the art and only crossfades.
 * Driven by the pager position, so it tracks the finger 1:1 and is interruptible (apple-design §2/§3).
 */
internal fun Modifier.mewBackdropParallax(pagerState: PagerState, page: Int, reduced: Boolean): Modifier = graphicsLayer {
    val o = pagerState.mewPageOffset(page)
    val d = abs(o).coerceIn(0f, 1f)
    translationX = if (reduced) o * size.width else o * size.width * 0.5f
    alpha = if (reduced) 1f - d else 1f - 0.65f * d
    val s = 1.04f + if (reduced) 0f else 0.04f * d
    scaleX = s; scaleY = s
}

/**
 * Staged copy: title (stage 0), metadata (1) and CTA (2) fade and drift with slightly different travel,
 * so a page change reads title-first without timers (no keyframes, nothing to interrupt).
 */
internal fun Modifier.mewStagedContent(pagerState: PagerState, page: Int, stage: Int, reduced: Boolean): Modifier = graphicsLayer {
    val o = pagerState.mewPageOffset(page)
    val speed = 2f + 0.7f * stage
    alpha = (1f - abs(o) * speed).coerceIn(0f, 1f)
    if (!reduced) translationX = -o * size.width * (0.10f + 0.06f * stage)
}

/**
 * Scroll-linked scrim: as the hero scrolls under the page, a flat dark layer rises to 55% so the copy
 * never fights the rows below. One drawRect per frame, no blur (60fps-minded).
 */
internal fun Modifier.mewScrollScrim(scrollPx: () -> Float, heroHeightPx: Float, color: Color = Color.Black): Modifier = drawWithContent {
    drawContent()
    val p = (scrollPx() / (heroHeightPx * 0.7f)).coerceIn(0f, 1f)
    if (p > 0.001f) drawRect(color.copy(alpha = 0.55f * p))
}

/**
 * Light tick when a hero page *the user dragged* settles. Auto-advance and programmatic scrolls stay
 * silent; honours the Studio haptics level and reduced motion (apple-design §13 causality/utility).
 */
@Composable
internal fun MewHeroSnapHaptic(pagerState: PagerState) {
    val motion = currentMewHomeMotion()
    if (motion.isOff || motion.variants.haptics == MewHapticsLevel.Off) return
    val haptics = LocalHapticFeedback.current
    val dragged by pagerState.interactionSource.collectIsDraggedAsState()
    var userDriven by remember { mutableStateOf(false) }
    LaunchedEffect(dragged) { if (dragged) userDriven = true }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.distinctUntilChanged().drop(1).collect {
            if (userDriven) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            userDriven = false
        }
    }
}
