package com.nuvio.app.features.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.app.core.ui.LocalVerticalBarPadding
import com.nuvio.app.features.settings.MewSectionHeaders
import com.nuvio.app.features.settings.MewDetailsBodyStyle
import com.nuvio.app.features.settings.MewSectionSpacing

/*
 * Mew DB-01…05 — details body frames. Hooked into the screen's private `DetailSectionContainer`; with the
 * Classic body that hook returns false and nothing here is composed. Frames only apply with the upstream
 * tab layout off (resolver), and the lazy episode list (List card style) stays unframed.
 */

/** Sections whose header the frame draws itself (upstream header suppressed via [LocalMewSuppressSectionHeader]). */
internal val mewFrameOwnedHeaders = setOf(
    MetaScreenSectionKey.CAST,
    MetaScreenSectionKey.TRAILERS,
    MetaScreenSectionKey.DETAILS,
    MetaScreenSectionKey.PRODUCTION,
)

/**
 * Sections the Accordion can fold: the ones whose header the frame owns. Actions, overview, episodes and
 * rails whose upstream header carries extra info (collection name, "powered by" attribution) stay open.
 */
internal val mewAccordionFoldable = mewFrameOwnedHeaders

/** True while a Mew frame draws the header for the section currently rendering. */
internal val LocalMewSuppressSectionHeader = staticCompositionLocalOf { false }

/** DB-05 order rule: episodes directly after the actions (or first, if actions are off). */
internal fun mewOrderDetailSections(
    items: List<MetaScreenSectionItem>,
    body: MewDetailsBodyStyle,
): List<MetaScreenSectionItem> {
    if (body != MewDetailsBodyStyle.EpisodesFirst) return items
    val episodes = items.firstOrNull { it.key == MetaScreenSectionKey.EPISODES } ?: return items
    val rest = items.filterNot { it.key == MetaScreenSectionKey.EPISODES }
    val actionsIndex = rest.indexOfFirst { it.key == MetaScreenSectionKey.ACTIONS }
    return if (actionsIndex < 0) {
        listOf(episodes) + rest
    } else {
        rest.take(actionsIndex + 1) + episodes + rest.drop(actionsIndex + 1)
    }
}

/**
 * DB-03 open/closed state. Session-wide when "Remember expanded" (BK-04) is on, so a section the user
 * opened stays open on the next title; otherwise keyed per title.
 */
internal object MewAccordionState {
    private val expanded = mutableStateMapOf<String, Boolean>()

    fun stateKey(section: MetaScreenSectionKey, titleId: String, remember: Boolean): String =
        if (remember) section.name else "$titleId/${section.name}"

    fun isExpanded(key: String, default: Boolean = false): Boolean = expanded[key] ?: default

    fun setExpanded(key: String, value: Boolean) {
        expanded[key] = value
    }

    internal fun clear() = expanded.clear()
}

/** Default open state: cast opens, everything else starts folded. */
internal fun mewAccordionDefaultExpanded(section: MetaScreenSectionKey): Boolean =
    section == MetaScreenSectionKey.CAST

/** Hook target replacing the upstream section container: Mew frame, or the classic container. */
@Composable
internal fun MewDetailSectionContainer(
    sections: List<MetaScreenSectionItem>,
    titleId: String,
    horizontalPadding: Dp,
    contentMaxWidth: Dp,
    content: @Composable () -> Unit,
) {
    androidx.compose.foundation.layout.Box(Modifier.mewDetailsEntrance(titleId, 1 + (sections.firstOrNull()?.order ?: 0))) {
        if (sections.isNotEmpty() && mewDetailSectionFrame(sections, titleId, horizontalPadding, contentMaxWidth, content)) return@Box
        MewSectionContainer(horizontalPadding, contentMaxWidth, 20.dp, content)
    }
}

/**
 * Hook target. Returns false for Classic (caller renders its own container); otherwise renders the
 * section inside the chosen frame and returns true.
 */
@Composable
internal fun mewDetailSectionFrame(
    sections: List<MetaScreenSectionItem>,
    titleId: String,
    horizontalPadding: Dp,
    contentMaxWidth: Dp,
    content: @Composable () -> Unit,
): Boolean {
    val render = LocalMewDetailsRender.current
    val look = render.look
    val body = render.body
    if (sections.size != 1) {
        if (body == MewDetailsBodyStyle.Classic && look.sectionSpacing == MewSectionSpacing.Default) return false
        MewSectionContainer(horizontalPadding, contentMaxWidth, look.sectionSpacing.bottomDp.dp, content)
        return true
    }
    val section = sections.single()
    val spacingOnly = body == MewDetailsBodyStyle.Classic || body == MewDetailsBodyStyle.EpisodesFirst
    if (spacingOnly && look.sectionSpacing == MewSectionSpacing.Default && !look.sectionDividers) return false

    val ownsHeader = section.key in mewFrameOwnedHeaders && !spacingOnly
    val bottom = when (body) {
        MewDetailsBodyStyle.Magazine -> maxOf(look.sectionSpacing.bottomDp, 32).dp
        else -> look.sectionSpacing.bottomDp.dp
    }
    val framed: @Composable () -> Unit = {
        CompositionLocalProvider(LocalMewSuppressSectionHeader provides ownsHeader, content = content)
    }
    MewSectionContainer(horizontalPadding, contentMaxWidth, bottom) {
        val showsHeader = ownsHeader
        val divider = look.sectionDividers && section.key != MetaScreenSectionKey.ACTIONS
        when (body) {
            MewDetailsBodyStyle.GroupedCards -> if (section.key == MetaScreenSectionKey.ACTIONS) {
                framed()
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = if (look.reduceTransparency) 1f else 0.72f))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (showsHeader) MewSectionHeader(section.title, look.sectionHeaders)
                    framed()
                }
            }
            MewDetailsBodyStyle.Magazine -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (section.key != MetaScreenSectionKey.ACTIONS && section.key != MetaScreenSectionKey.OVERVIEW) {
                    MewHairline()
                }
                if (showsHeader) {
                    MewSectionHeader(
                        section.title,
                        if (look.sectionHeaders == MewSectionHeaders.Default) MewSectionHeaders.Large else look.sectionHeaders,
                        magazine = true,
                    )
                }
                framed()
            }
            MewDetailsBodyStyle.Accordion -> if (section.key in mewAccordionFoldable) {
                MewAccordionSection(section, titleId, look, divider, framed)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (divider) MewHairline()
                    framed()
                }
            }
            MewDetailsBodyStyle.TwoPane -> if (showsHeader) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Box(Modifier.weight(0.28f).padding(top = 4.dp)) {
                        MewSectionHeader(section.title, look.sectionHeaders)
                    }
                    Box(Modifier.weight(0.72f)) { framed() }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (divider) MewHairline()
                    framed()
                }
            }
            MewDetailsBodyStyle.Classic, MewDetailsBodyStyle.EpisodesFirst -> Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (divider) MewHairline()
                framed()
            }
        }
    }
    return true
}

@Composable
private fun MewAccordionSection(
    section: MetaScreenSectionItem,
    titleId: String,
    look: MewDetailsLook,
    divider: Boolean,
    content: @Composable () -> Unit,
) {
    val key = MewAccordionState.stateKey(section.key, titleId, look.rememberExpanded)
    val expanded = MewAccordionState.isExpanded(key, mewAccordionDefaultExpanded(section.key))
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(if (look.reducedMotion) 0 else 200),
        label = "mew_accordion_chevron",
    )
    Column {
        if (divider) MewHairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(12.dp))
                .toggleable(
                    value = expanded,
                    role = Role.Switch,
                    onValueChange = { MewAccordionState.setExpanded(key, it) },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) { MewSectionHeader(section.title, look.sectionHeaders) }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = rotation },
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = if (look.reducedMotion) fadeIn(tween(120)) else fadeIn(tween(180)) + expandVertically(tween(240)),
            exit = if (look.reducedMotion) fadeOut(tween(120)) else fadeOut(tween(120)) + shrinkVertically(tween(200)),
        ) {
            Box(Modifier.padding(top = 4.dp, bottom = 8.dp)) { content() }
        }
    }
}

@Composable
private fun MewSectionContainer(
    horizontalPadding: Dp,
    contentMaxWidth: Dp,
    bottom: Dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .padding(bottom = bottom),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (contentMaxWidth == Dp.Unspecified) Modifier else Modifier.widthIn(max = contentMaxWidth)),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalVerticalBarPadding provides PaddingValues(), content)
        }
    }
}

@Composable
internal fun MewSectionHeader(title: String, style: MewSectionHeaders, magazine: Boolean = false) {
    val base = MaterialTheme.typography
    val textStyle = when (style) {
        MewSectionHeaders.Default -> base.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        MewSectionHeaders.Large -> base.headlineSmall.copy(fontWeight = FontWeight.Bold)
        MewSectionHeaders.SmallCaps -> base.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
    }
    Text(
        text = if (style == MewSectionHeaders.SmallCaps) title.uppercase() else title,
        modifier = Modifier.semantics { heading() },
        style = if (magazine) textStyle.copy(letterSpacing = (-0.2).sp) else textStyle,
        color = if (style == MewSectionHeaders.SmallCaps) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onBackground
        },
    )
}

@Composable
private fun MewHairline() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f)),
    )
}
