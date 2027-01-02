package com.nuvio.app.features.home

// Mew Studio (nav): opt-in floating navigation variants (NV-01..05). They reuse the upstream
// [FloatingNavigationItem] list (labels, selection, click handlers and the profile switcher
// content), the bar variants stay inside the upstream reserved height (72dp; the orb's menu opens
// upward over content), and use no live blur (a translucent surface works on every API level).

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.app.core.ui.FloatingNavigationItem
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.MewNavPillBehavior
import com.nuvio.app.core.ui.MewSpringToken
import com.nuvio.app.features.settings.MewNavSearchSide
import com.nuvio.app.features.settings.MewNavStyle
import com.nuvio.app.features.settings.canonical
import com.nuvio.app.features.settings.NavBarPosition
import com.nuvio.app.features.settings.ThemeSettingsRepository
import com.nuvio.app.core.ui.nuvio
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_home_nav_close_menu
import nuvio.composeapp.generated.resources.mew_home_nav_expand
import nuvio.composeapp.generated.resources.mew_home_nav_open_menu
import nuvio.composeapp.generated.resources.sidebar_search
import nuvio.composeapp.generated.resources.sidebar_library
import nuvio.composeapp.generated.resources.compose_nav_home
import nuvio.composeapp.generated.resources.compose_nav_search
import nuvio.composeapp.generated.resources.compose_nav_library
import nuvio.composeapp.generated.resources.compose_nav_profile
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val NavBarHeight = 60.dp

/**
 * Labelled pill (Split search, review cycle 2): 28dp icon + 16sp-line label in a ≥48dp item needs 64dp so
 * descenders ("Library") are never clipped by the pill.
 */
internal val MewLabelledNavBarHeight = 64.dp

/** Labelled items: at least 64dp wide and 48dp tall. */
internal val MewLabelledNavItemMinWidth = 64.dp

/** Short visible tab labels (full label stays the TalkBack name): "SportsHub" → "Sports". */
internal fun mewNavShortLabel(label: String): String =
    if (label.replace(" ", "").equals("SportsHub", ignoreCase = true)) "Sports" else label
private val NavOrbSize = 56.dp
internal val MewSplitNavOrbGap = 8.dp

/** Detached items for the split variants. Search is matched by its upstream drawable, profile by its custom content. */
internal fun List<FloatingNavigationItem>.mewSearchIndex(): Int = indexOfFirst { it.drawable == Res.drawable.sidebar_search }
internal fun List<FloatingNavigationItem>.mewProfileIndex(): Int = indexOfLast { it.content != null }

/**
 * Hook target for upstream MainFloatingNavigationBar. Renders the Studio nav variant (NV-01..05) and
 * returns true; returns false for Classic so the upstream pill renders untouched (HOOKS.md). Inert while
 * the floating bar sits at the top (the variants are bottom-anchored designs).
 */
@Composable
internal fun MewHomeStudioNavHook(
    items: List<FloatingNavigationItem>,
    modifier: Modifier,
    contentPadding: PaddingValues,
): Boolean {
    val studio = LocalMewStudio.current
    val style = studio.nav.style.canonical()
    val position by ThemeSettingsRepository.navBarPosition.collectAsState()
    if (position == NavBarPosition.TOP || items.isEmpty()) return false
    val behaviour = resolveMewNavScroll(style, studio.motion.variants.navPill)
    // Classic look + Minimize-to-orb is the only behaviour the upstream pill can't do in place.
    if (style == MewNavStyle.Classic && behaviour != MewNavPillBehavior.MinimizeToOrb) return false
    if (style !in MEW_STUDIO_NAV_STYLES && style != MewNavStyle.Classic) return false
    val chrome = MewNavChrome.state ?: return false
    val density = LocalDensity.current
    val searchStart = studio.nav.searchSide == MewNavSearchSide.Start
    if (style == MewNavStyle.MinimalUnderline) {
        // Docked bar: edge to edge, sitting on the bottom edge; the inset becomes inner padding.
        val bottom = contentPadding.calculateBottomPadding()
        val travel = with(density) { (MewLabelledNavBarHeight + bottom + 8.dp).toPx() }
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            DockedBar(items, Modifier.mewNavScrollBehaviour(behaviour, chrome) { travel }, bottomInset = bottom)
        }
        return true
    }
    if (style == MewNavStyle.SideRail) {
        val travel = with(density) { (NavRailItem * items.size + contentPadding.calculateBottomPadding() + 40.dp).toPx() }
        Box(modifier.fillMaxWidth().padding(contentPadding).padding(horizontal = 12.dp), contentAlignment = Alignment.BottomEnd) {
            SideRail(items, Modifier.align(if (searchStart) Alignment.BottomStart else Alignment.BottomEnd).mewNavScrollBehaviour(behaviour, chrome) { travel })
        }
        return true
    }
    val travel = with(density) { (MewLabelledNavBarHeight + contentPadding.calculateBottomPadding() + 8.dp).toPx() }
    Box(
        modifier
            .fillMaxWidth()
            .padding(contentPadding)
            .padding(horizontal = 16.dp)
            // The orb's menu opens upward, so only the bar variants keep the reserved 72dp cap.
            .then(if (style == MewNavStyle.Orb) Modifier else Modifier.heightIn(max = 72.dp)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (style == MewNavStyle.Orb) {
            OrbNav(
                items,
                Modifier.align(if (searchStart) Alignment.BottomStart else Alignment.BottomEnd)
                    .mewNavScrollBehaviour(behaviour, chrome) { travel },
                alignEnd = !searchStart,
            )
        } else if (behaviour == MewNavPillBehavior.MinimizeToOrb) {
            MinimizeToOrb(chrome, items) { pillModifier -> NavVariantBody(style, items, pillModifier, searchStart) }
        } else {
            NavVariantBody(style, items, Modifier.mewNavScrollBehaviour(behaviour, chrome) { travel }, searchStart)
        }
    }
    return true
}

@Composable
private fun NavVariantBody(style: MewNavStyle, items: List<FloatingNavigationItem>, modifier: Modifier, searchStart: Boolean) {
    when (style) {
        MewNavStyle.IconDock -> IconDock(items, modifier)
        MewNavStyle.MinimalUnderline -> DockedBar(items, modifier, bottomInset = 0.dp)
        MewNavStyle.SplitSearch, MewNavStyle.ProfileEnd -> SplitNav(items, items.mewSearchIndex(), modifier, detachedFirst = searchStart)
        MewNavStyle.ExpandingLabel -> ExpandingLabelNav(items, modifier)
        MewNavStyle.SideRail -> SideRail(items, modifier)
        // Classic look (only reached for Minimize to orb): labelled pill with a thumb, like upstream.
        else -> NavPill(items, modifier, showLabels = true, indicator = NavIndicator.Thumb)
    }
}

private enum class NavIndicator { Disc, Underline, Thumb }

@Composable
private fun navSurfaceColor(): Color = MaterialTheme.nuvio.colors.surfaceElevated.copy(alpha = 0.94f)

@Composable
private fun NavPill(
    items: List<FloatingNavigationItem>,
    modifier: Modifier,
    showLabels: Boolean,
    indicator: NavIndicator,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
) {
    val tokens = MaterialTheme.nuvio
    val accent = tokens.colors.accent
    val hasSelection = items.any { it.selected }
    val selectedIndex = items.indexOfFirst { it.selected }.coerceAtLeast(0)
    val motion = currentMewHomeMotion()
    // Thumb/underline position animates as a Float read only in drawBehind (no recomposition per frame).
    val position = remember { Animatable(selectedIndex.toFloat()) }
    LaunchedEffect(selectedIndex, motion) {
        if (motion.reduced) position.snapTo(selectedIndex.toFloat())
        else position.animateTo(selectedIndex.toFloat(), motion.spring(MewSpringToken.Snappy))
    }
    val count = items.size
    Row(
        modifier = modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .height(if (showLabels) MewLabelledNavBarHeight else NavBarHeight)
            .clip(shape)
            .background(navSurfaceColor())
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .drawBehind {
                if (indicator == NavIndicator.Disc || !hasSelection) return@drawBehind
                val slot = size.width / count
                val p = position.value
                if (indicator == NavIndicator.Thumb) {
                    val inset = 6.dp.toPx()
                    drawRoundRect(
                        color = accent.copy(alpha = 0.22f),
                        topLeft = Offset(slot * p + inset, inset),
                        size = Size(slot - inset * 2, size.height - inset * 2),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                } else {
                    val w = 22.dp.toPx()
                    val h = 2.dp.toPx()
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(slot * p + (slot - w) / 2f, size.height - h - 6.dp.toPx()),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(h),
                    )
                }
            }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            NavSlot(item, Modifier.weight(1f), showLabel = showLabels, disc = indicator == NavIndicator.Disc)
        }
    }
}

@Composable
private fun NavSlot(item: FloatingNavigationItem, modifier: Modifier, showLabel: Boolean, disc: Boolean) {
    val tokens = MaterialTheme.nuvio
    val tint = if (item.selected) tokens.colors.accent else tokens.colors.textSecondary
    val custom = item.content
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (custom != null) {
            // Profile switcher keeps its own click/long-press handling and popup. Its avatar has no text, so
            // the slot carries the tab label for TalkBack (a11y chunk 43eae108a: Expanding label exposed
            // content-desc "Search" and "Library" but nothing for Profile).
            if (showLabel) {
                // Review cycle 2: "Profile" label under the avatar like every other labelled tab; the whole
                // ≥64×48dp item opens the profile tab, the avatar keeps its own click/long-press popup.
                Column(
                    Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = MewLabelledNavItemMinWidth)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(role = Role.Tab, onClick = item.onClick)
                        .semantics(mergeDescendants = true) {
                            selected = item.selected
                            contentDescription = item.label
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { custom(item.onClick, tint) }
                    MewNavLabel(item, tint)
                }
                return@Box
            }
            Box(
                Modifier
                    .size(48.dp)
                    .semantics(mergeDescendants = true) {
                        selected = item.selected
                        contentDescription = item.label
                    },
                contentAlignment = Alignment.Center,
            ) { custom(item.onClick, tint) }
            return@Box
        }
        Column(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .widthIn(min = if (showLabel) MewLabelledNavItemMinWidth else 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(role = Role.Tab, onClick = item.onClick)
                .semantics(mergeDescendants = true) {
                    selected = item.selected
                    contentDescription = item.label
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier
                    .size(if (disc) 40.dp else 28.dp)
                    .clip(CircleShape)
                    .background(if (disc && item.selected) tokens.colors.accent.copy(alpha = 0.2f) else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                NavItemIcon(item, tint)
            }
            if (showLabel) MewNavLabel(item, tint)
        }
    }
}

/**
 * Tab label: 11sp Medium on a 16sp line (review cycle 2; was 14sp and clipped descenders), one line, never
 * ellipsized mid-word; the short form keeps "SportsHub" from being clipped on both sides.
 */
@Composable
private fun MewNavLabel(item: FloatingNavigationItem, tint: Color) {
    Text(
        mewNavShortLabel(item.label),
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            lineHeight = 16.sp,
            fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium,
        ),
        color = tint,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible,
        modifier = Modifier.clearAndSetSemantics { },
    )
}

@Composable
private fun NavItemIcon(item: FloatingNavigationItem, tint: Color, size: Dp = 24.dp) {
    val icon = item.icon
    val drawable = item.drawable
    when {
        icon != null -> Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size))
        drawable != null -> Icon(painterResource(drawable), contentDescription = null, tint = tint, modifier = Modifier.size(size))
    }
}

// ---------------------------------------------------------------- Icon dock (compact, wraps its icons)

@Composable
private fun IconDock(items: List<FloatingNavigationItem>, modifier: Modifier) {
    val tokens = MaterialTheme.nuvio
    Row(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(navSurfaceColor())
            .border(1.dp, tokens.colors.textPrimary.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEach { item ->
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                NavSlot(item, Modifier, showLabel = false, disc = true)
                if (item.selected) {
                    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).size(4.dp).clip(CircleShape).background(tokens.colors.accent))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Docked bar (edge to edge)

@Composable
private fun DockedBar(items: List<FloatingNavigationItem>, modifier: Modifier, bottomInset: Dp) {
    val tokens = MaterialTheme.nuvio
    val accent = tokens.colors.accent
    val selectedIndex = items.indexOfFirst { it.selected }
    val motion = currentMewHomeMotion()
    val position = remember { Animatable(selectedIndex.coerceAtLeast(0).toFloat()) }
    LaunchedEffect(selectedIndex, motion) {
        if (selectedIndex < 0) return@LaunchedEffect
        if (motion.reduced) position.snapTo(selectedIndex.toFloat())
        else position.animateTo(selectedIndex.toFloat(), motion.spring(MewSpringToken.Snappy))
    }
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    val count = items.size
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.colors.surfaceElevated)
            .drawBehind {
                // Hairline + accent segment above the selected tab, read in draw only.
                drawRect(tokens.colors.textPrimary.copy(alpha = 0.08f), size = Size(size.width, 1.dp.toPx()))
                if (selectedIndex >= 0) {
                    val slot = size.width / count
                    val w = slot * 0.42f
                    drawRoundRect(
                        accent,
                        topLeft = Offset(slot * position.value + (slot - w) / 2f, 0f),
                        size = Size(w, 3.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }
            }
            .padding(bottom = bottomInset)
            .height(NavBarHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item -> NavSlot(item, Modifier.weight(1f), showLabel = true, disc = false) }
    }
}

// ---------------------------------------------------------------- Expanding label

@Composable
private fun ExpandingLabelNav(items: List<FloatingNavigationItem>, modifier: Modifier) {
    val tokens = MaterialTheme.nuvio
    val motion = currentMewHomeMotion()
    Row(
        modifier
            .height(NavBarHeight)
            .clip(CircleShape)
            .background(navSurfaceColor())
            .border(1.dp, tokens.colors.textPrimary.copy(alpha = 0.08f), CircleShape)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEach { item ->
            if (item.content != null) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { NavSlot(item, Modifier, showLabel = false, disc = false) }
            } else {
                ExpandingSlot(item, reduced = motion.reduced)
            }
        }
    }
}

/**
 * One slot of the Expanding label pill. A single [updateTransition] drives the capsule tint, icon tint
 * and the label's [AnimatedVisibility] together, so selection reads as one object transforming
 * (spring 0.9 / 700, no overshoot). Active state is a quiet 12 % capsule, not a neon accent fill.
 * Reduced motion: ≤150 ms fades, no width travel.
 */
@OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)
@Composable
private fun ExpandingSlot(item: FloatingNavigationItem, reduced: Boolean) {
    val tokens = MaterialTheme.nuvio
    val transition = updateTransition(targetState = item.selected, label = "mewNavSlot")
    val capsule by transition.animateColor(
        transitionSpec = { if (reduced) tween(150) else spring(dampingRatio = 1f, stiffness = 700f) },
        label = "capsule",
    ) { on -> if (on) tokens.colors.textPrimary.copy(alpha = 0.12f) else Color.Transparent }
    val ink by transition.animateColor(
        transitionSpec = { if (reduced) tween(150) else spring(dampingRatio = 1f, stiffness = 700f) },
        label = "ink",
    ) { on -> if (on) tokens.colors.textPrimary else tokens.colors.textSecondary }
    Row(
        Modifier
            .height(46.dp)
            .widthIn(min = 48.dp)
            .clip(CircleShape)
            .background(capsule)
            .clickable(role = Role.Tab, onClick = item.onClick)
            .semantics(mergeDescendants = true) { selected = item.selected; contentDescription = item.label }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        NavItemIcon(item, ink, size = 22.dp)
        transition.AnimatedVisibility(
            visible = { it },
            enter = if (reduced) fadeIn(tween(150)) else
                expandHorizontally(spring(dampingRatio = 0.9f, stiffness = 700f), expandFrom = Alignment.Start) + fadeIn(tween(160, delayMillis = 40)),
            exit = if (reduced) fadeOut(tween(120)) else
                shrinkHorizontally(spring(dampingRatio = 0.9f, stiffness = 700f), shrinkTowards = Alignment.Start) + fadeOut(tween(90)),
        ) {
            Text(
                item.label,
                modifier = Modifier.padding(start = 8.dp),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = ink,
                maxLines = 1,
            )
        }
    }
}

// ---------------------------------------------------------------- Side rail

private val NavRailItem = 52.dp

@Composable
private fun SideRail(items: List<FloatingNavigationItem>, modifier: Modifier) {
    val tokens = MaterialTheme.nuvio
    Column(
        modifier
            .clip(RoundedCornerShape(26.dp))
            .background(navSurfaceColor())
            .border(1.dp, tokens.colors.textPrimary.copy(alpha = 0.08f), RoundedCornerShape(26.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEach { item ->
            Box(
                Modifier
                    .size(48.dp, NavRailItem - 2.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (item.selected) tokens.colors.accent.copy(alpha = 0.20f) else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                NavSlot(item, Modifier, showLabel = false, disc = false)
            }
        }
    }
}

// ---------------------------------------------------------------- Split (search / profile)

@Composable
private fun SplitNav(items: List<FloatingNavigationItem>, detachedIndex: Int, modifier: Modifier, detachedFirst: Boolean) {
    val detached = items.getOrNull(detachedIndex)
    if (detached == null) {
        NavPill(items, modifier, showLabels = false, indicator = NavIndicator.Disc)
        return
    }
    val rest = items.filterIndexed { index, _ -> index != detachedIndex }
    // Review cycle 1: an 11sp Medium label under every tab icon (items ≥ 48×48dp), search orb 56dp, 8dp gap.
    Row(modifier.widthIn(max = 480.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MewSplitNavOrbGap), verticalAlignment = Alignment.CenterVertically) {
        if (detachedFirst) DetachedOrb(detached)
        NavPill(rest, Modifier.weight(1f), showLabels = true, indicator = NavIndicator.Thumb)
        if (!detachedFirst) DetachedOrb(detached)
    }
}

@Composable
private fun DetachedOrb(detached: FloatingNavigationItem) {
    Box(
        Modifier
            .size(NavOrbSize)
            .clip(CircleShape)
            .background(if (detached.selected) MaterialTheme.nuvio.colors.accent.copy(alpha = 0.3f) else navSurfaceColor())
            .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        NavSlot(detached, Modifier, showLabel = false, disc = false)
    }
}

// ---------------------------------------------------------------- Orb (accessible list menu)

@Composable
private fun OrbNav(items: List<FloatingNavigationItem>, modifier: Modifier, alignEnd: Boolean) {
    var open by remember { mutableStateOf(false) }
    val motion = currentMewHomeMotion()
    val tokens = MaterialTheme.nuvio
    val current = items.firstOrNull { it.selected } ?: items.first()
    Column(modifier, horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Menu grows up from the orb (scale + fade from its corner); Reduced/Off = fade / instant.
        val origin = TransformOrigin(if (alignEnd) 1f else 0f, 1f)
        AnimatedVisibility(
            visible = open,
            enter = if (motion.reduced) fadeIn(motion.tweenMs(120)) else fadeIn(motion.tweenMs(160)) + scaleIn(motion.spring(MewSpringToken.Snappy), initialScale = 0.6f, transformOrigin = origin),
            exit = if (motion.reduced) fadeOut(motion.tweenMs(100)) else fadeOut(motion.tweenMs(120)) + scaleOut(motion.tweenMs(140), targetScale = 0.6f, transformOrigin = origin),
        ) {
            // Plain vertical list: reachable, labelled and TalkBack-friendly (no gesture-only radial picks).
            Column(
                Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(navSurfaceColor())
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                    .padding(vertical = 6.dp),
            ) {
                items.forEach { item ->
                    val custom = item.content
                    Row(
                        Modifier
                            .heightIn(min = 48.dp)
                            .widthIn(min = 180.dp)
                            .then(
                                if (custom == null) {
                                    Modifier.clickable(role = Role.Tab) {
                                        open = false
                                        item.onClick()
                                    }.semantics(mergeDescendants = true) { selected = item.selected }
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val tint = if (item.selected) tokens.colors.accent else tokens.colors.textPrimary
                        if (custom != null) {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { custom({ open = false; item.onClick() }, tint) }
                        } else {
                            NavItemIcon(item, tint)
                        }
                        Text(item.label, style = MaterialTheme.typography.labelLarge, color = tint, maxLines = 1)
                    }
                }
            }
        }
        val orbLabel = stringResource(if (open) Res.string.mew_home_nav_close_menu else Res.string.mew_home_nav_open_menu)
        Box(
            Modifier
                .size(NavOrbSize)
                .clip(CircleShape)
                .background(tokens.colors.accent)
                .clickable(role = Role.Button) { open = !open }
                .semantics { contentDescription = "$orbLabel, ${current.label}" },
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = open, animationSpec = motion.tweenMs(160), label = "mewOrbIcon") { isOpen ->
                if (isOpen) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = tokens.colors.onAccent)
                } else {
                    // Profile uses custom content (avatar) and has no icon; show it so the orb is never blank.
                    val custom = current.content
                    if (custom != null) {
                        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { custom({ open = !open }, tokens.colors.onAccent) }
                    } else {
                        NavItemIcon(current, tokens.colors.onAccent)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Minimize to orb (two-layer fold)

@Composable
private fun MinimizeToOrb(
    chrome: MewHomeChromeState,
    items: List<FloatingNavigationItem>,
    pill: @Composable (Modifier) -> Unit,
) {
    val minimized by remember(chrome) { derivedStateOf { chrome.progress >= 0.5f } }
    // Fully minimized → the pill leaves composition so its (invisible) targets can't be hit.
    val pillGone by remember(chrome) { derivedStateOf { chrome.progress >= 0.999f } }
    val tokens = MaterialTheme.nuvio
    val current = items.firstOrNull { it.selected } ?: items.first()
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        val pillWidthPx = with(LocalDensity.current) { maxWidth.coerceAtMost(420.dp).toPx() }
        val orbPx = with(LocalDensity.current) { NavOrbSize.toPx() }
        // Layer 1: the pill folds toward the orb (scaleX) and fades over progress 0.4 → 1.
        if (!pillGone) pill(
            Modifier
                .graphicsLayer {
                    val p = chrome.progress
                    val fold = ((p - 0.4f) / 0.6f).coerceIn(0f, 1f)
                    scaleX = 1f - (1f - orbPx / pillWidthPx) * p
                    alpha = 1f - fold
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.5f)
                }
                .then(if (minimized) Modifier.clearAndSetSemantics { } else Modifier),
        )
        // Layer 2: the orb is always composed; alpha/scale 0.6 → 1 over progress 0.5 → 1.
        val expandLabel = stringResource(Res.string.mew_home_nav_expand)
        Box(
            Modifier
                .size(NavOrbSize)
                .graphicsLayer {
                    val k = ((chrome.progress - 0.5f) / 0.5f).coerceIn(0f, 1f)
                    alpha = k
                    val s = 0.6f + 0.4f * k
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(navSurfaceColor())
                .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                .then(
                    if (minimized) {
                        Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) { chrome.expand() }
                            .semantics { contentDescription = "$expandLabel, ${current.label}" }
                    } else {
                        Modifier.clearAndSetSemantics { }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            NavItemIcon(current, tokens.colors.accent)
        }
    }
}

/**
 * Static Studio preview of a nav look (no scroll chrome): the real variant bodies with the app's own
 * Home / Search / Library / Profile destinations. Classic renders nothing (the page shows the upstream note).
 */
@Composable
internal fun MewHomeStudioNavPreview(style: MewNavStyle, searchSide: MewNavSearchSide, modifier: Modifier = Modifier) {
    val style = style.canonical()
    if (style == MewNavStyle.Classic || style !in MEW_STUDIO_NAV_STYLES) return
    val tint = MaterialTheme.nuvio.colors.textPrimary
    val items = listOf(
        FloatingNavigationItem(
            label = stringResource(Res.string.compose_nav_home), selected = true, onClick = {},
            icon = Icons.Filled.Home,
        ),
        FloatingNavigationItem(
            label = stringResource(Res.string.compose_nav_search), selected = false, onClick = {},
            drawable = Res.drawable.sidebar_search,
        ),
        FloatingNavigationItem(
            label = stringResource(Res.string.compose_nav_library), selected = false, onClick = {},
            drawable = Res.drawable.sidebar_library,
        ),
        FloatingNavigationItem(
            label = stringResource(Res.string.compose_nav_profile), selected = false, onClick = {},
            content = { _, color ->
                androidx.compose.material3.Icon(
                    Icons.Filled.AccountCircle,
                    contentDescription = null,
                    tint = color ?: tint,
                )
            },
        ),
    )
    val searchStart = searchSide == MewNavSearchSide.Start
    Box(modifier.fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.BottomCenter) {
        if (style == MewNavStyle.Orb) {
            OrbNav(items, Modifier.align(if (searchStart) Alignment.BottomStart else Alignment.BottomEnd), alignEnd = !searchStart)
        } else if (style == MewNavStyle.SideRail) {
            SideRail(items, Modifier.align(if (searchStart) Alignment.BottomStart else Alignment.BottomEnd))
        } else {
            NavVariantBody(style, items, Modifier, searchStart)
        }
    }
}
