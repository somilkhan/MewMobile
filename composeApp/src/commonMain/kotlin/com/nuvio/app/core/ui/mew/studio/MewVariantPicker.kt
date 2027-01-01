package com.nuvio.app.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.BoxWithConstraints
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_studio_changed
import nuvio.composeapp.generated.resources.mew_studio_classic
import nuvio.composeapp.generated.resources.mew_studio_picker_next
import nuvio.composeapp.generated.resources.mew_studio_picker_position
import nuvio.composeapp.generated.resources.mew_studio_picker_previous
import nuvio.composeapp.generated.resources.mew_studio_picker_selected
import org.jetbrains.compose.resources.stringResource

/** Tile geometry (IA §4): vertical surfaces 112×200 in a 360×640 viewport, horizontal 168×96 in 640×360. */
internal enum class MewPickerTileShape(val tileWidth: Dp, val tileHeight: Dp, val viewportWidth: Dp, val viewportHeight: Dp) {
    Portrait(112.dp, 200.dp, 360.dp, 640.dp),
    Landscape(168.dp, 96.dp, 640.dp, 360.dp),

    /** Knob value tiles (smaller, no stepper chevrons, no description line). */
    PortraitMini(84.dp, 150.dp, 360.dp, 640.dp),
    LandscapeMini(128.dp, 72.dp, 640.dp, 360.dp),
    ;

    val isMini: Boolean get() = this == PortraitMini || this == LandscapeMini
}

/** One picker value. [isClassic] marks the no-op tile (badge "Classic", always first). */
@Immutable
internal data class MewPickerItem<T>(
    val value: T,
    val label: String,
    val description: String? = null,
    val isClassic: Boolean = false,
    /** "Needs …" caption from a resolver adjustment; the tile stays selectable but is dimmed. */
    val needs: String? = null,
)

/**
 * Style picker (OPTION_MATRIX G-09): carousel of live mini previews with radio semantics and ‹ › stepping,
 * or a plain radio list ([asList], also used for TalkBack / large fonts).
 *
 * [tile] renders the real variant composable for a value inside the fixed virtual viewport; it is composed
 * with motion Off, no haptics and no shared elements, and is hidden from accessibility (the tile's
 * radio semantics describe it instead). Tiles must use real loaded content or skeleton silhouettes.
 */
@Composable
internal fun <T> MewStylePicker(
    items: List<MewPickerItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    shape: MewPickerTileShape = MewPickerTileShape.Portrait,
    asList: Boolean = false,
    tile: (@Composable BoxScope.(T) -> Unit)? = null,
) {
    if (items.isEmpty()) return
    if (asList || tile == null) {
        MewStyleRadioList(items, selected, onSelect, modifier)
    } else {
        MewStyleCarousel(items, selected, onSelect, modifier, shape, tile)
    }
}

@Composable
private fun <T> MewStyleCarousel(
    items: List<MewPickerItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier,
    shape: MewPickerTileShape,
    tile: @Composable BoxScope.(T) -> Unit,
) {
    val selectedIndex = items.indexOfFirst { it.value == selected }.coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val current = LocalMewStudio.current
    val instant = current.motion.isOff
    LaunchedEffect(selectedIndex) {
        // Keep the selected tile fully visible without jumping when it already is.
        val info = listState.layoutInfo
        val tileInfo = info.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
        val fullyVisible = tileInfo != null &&
            tileInfo.offset >= info.viewportStartOffset &&
            tileInfo.offset + tileInfo.size <= info.viewportEndOffset
        if (!fullyVisible) {
            if (instant) listState.scrollToItem(selectedIndex) else listState.animateScrollToItem(selectedIndex)
        }
    }
    val staticStudio = remember(current) { current.forStaticPreview() }
    val mini = shape.isMini
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!mini) {
                IconButton(
                    onClick = { onSelect(items[(selectedIndex - 1).coerceAtLeast(0)].value) },
                    enabled = selectedIndex > 0,
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = stringResource(Res.string.mew_studio_picker_previous))
                }
            }
            BoxWithConstraints(Modifier.weight(1f)) {
            val rowPadding = if (mini) 16.dp else 4.dp
            val rowGap = if (mini) 10.dp else 12.dp
            // Review cycle 1: full tiles are ≥140dp wide and show 2.2 per row (the 0.2 peek says "scroll").
            val tileWidth = if (mini) shape.tileWidth else mewPickerTileWidth(maxWidth, rowPadding, rowGap)
            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(rowGap),
                contentPadding = PaddingValues(horizontal = rowPadding),
            ) {
                itemsIndexed(items, key = { _, item -> item.value.toString() }) { index, item ->
                    MewStyleTile(
                        item = item,
                        index = index,
                        count = items.size,
                        selected = item.value == selected,
                        shape = shape,
                        tileWidth = tileWidth,
                        onClick = { onSelect(item.value) },
                    ) {
                        val boxScope = this
                        CompositionLocalProvider(
                            LocalMewStudio provides staticStudio,
                            LocalMewStudioPreview provides true,
                        ) {
                            boxScope.tile(item.value)
                        }
                    }
                }
            }
            }
            if (!mini) {
                IconButton(
                    onClick = { onSelect(items[(selectedIndex + 1).coerceAtMost(items.lastIndex)].value) },
                    enabled = selectedIndex < items.lastIndex,
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = stringResource(Res.string.mew_studio_picker_next))
                }
            }
        }
        if (!mini && items.any { !it.description.isNullOrBlank() }) {
            // Fixed two-line slot: changing the selection never changes the page height.
            Text(
                text = items.getOrNull(selectedIndex)?.description.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.nuvio.colors.textMuted,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun <T> MewStyleTile(
    item: MewPickerItem<T>,
    index: Int,
    count: Int,
    selected: Boolean,
    shape: MewPickerTileShape,
    tileWidth: Dp,
    onClick: () -> Unit,
    preview: @Composable BoxScope.() -> Unit,
) {
    val tileHeight = shape.tileHeight * (tileWidth / shape.tileWidth)
    val tokens = MaterialTheme.nuvio
    val corner = RoundedCornerShape(if (shape.isMini) 10.dp else 14.dp)
    val ringColor by animateColorAsState(
        targetValue = if (selected) tokens.colors.accent else tokens.colors.borderSubtle,
        animationSpec = mewMotion.tween(MewDuration.Fast),
        label = "mewTileRing",
    )
    val position = stringResource(Res.string.mew_studio_picker_position, index + 1, count)
    val classicLabel = stringResource(Res.string.mew_studio_classic)
    val selectedLabel = stringResource(Res.string.mew_studio_picker_selected)
    val changedLabel = stringResource(Res.string.mew_studio_changed)
    val spoken = buildList {
        add(item.label)
        add(position)
        if (!item.isClassic && selected) add(changedLabel)
        item.needs?.let(::add)
    }.joinToString(", ")
    Column(
        modifier = Modifier
            .width(tileWidth)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = spoken
                if (selected) stateDescription = selectedLabel
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Render budget: a tile composes its live preview only while some of it is on screen. The tile body
        // sits in one tall Studio page item, so without this every knob row below the fold composed a full
        // hero per visible tile (LazyRow only limits the horizontal axis).
        var onScreen by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .size(tileWidth, tileHeight)
                .onGloballyPositioned { onScreen = mewTileOnScreen(it.boundsInWindow()) }
                .clip(corner)
                .background(tokens.colors.surface)
                .alpha(if (item.needs != null) 0.55f else 1f),
        ) {
            val scale = tileWidth / shape.viewportWidth
            // Render budget: the tile's content bounds its images to the tile's on-screen pixels.
            val cumulative = LocalMewStudioPreviewScale.current * scale
            val bound = with(LocalDensity.current) {
                mewPreviewBound(shape.viewportWidth.toPx(), shape.viewportHeight.toPx(), cumulative)
            }
            if (onScreen) CompositionLocalProvider(
                LocalMewStudioPreviewScale provides cumulative,
                LocalMewStudioPreviewBound provides bound,
            ) {
            Box(
                modifier = Modifier
                    .wrapContentSize(align = Alignment.TopStart, unbounded = true)
                    .requiredSize(shape.viewportWidth, shape.viewportHeight)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                    .clearAndSetSemantics { },
                content = preview,
            )
            }
            // Swallows touches so preview content never reacts; the Column handles selection.
            Box(Modifier.matchParentSize().mewSwallowTouches().clearAndSetSemantics { })
            // Ring drawn above the content (a border under scaled content can be painted over).
            Box(Modifier.matchParentSize().border(if (selected) 2.dp else 1.dp, ringColor, corner))
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(tokens.colors.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = tokens.colors.onAccent, modifier = Modifier.size(14.dp))
                }
            }
            if (item.isClassic) {
                Text(
                    text = classicLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.colors.textPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(tokens.colors.surfacePopover)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = if (shape.isMini) 12.sp else 13.sp),
            color = if (selected) tokens.colors.textPrimary else tokens.colors.textMuted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        item.needs?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.colors.warning,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** True when a tile's window bounds (already clipped by every scrolling ancestor) are non-empty. */
/** Full picker tile width: 2.2 tiles per row in [available], never below 140dp. */
internal fun mewPickerTileWidth(available: Dp, rowPadding: Dp, gap: Dp): Dp =
    ((available - rowPadding * 2 - gap * 2) / 2.2f).coerceAtLeast(MewPickerMinTileWidth)

internal val MewPickerMinTileWidth: Dp = 140.dp

internal fun mewTileOnScreen(bounds: Rect): Boolean = bounds.width > 0f && bounds.height > 0f

@Composable
private fun <T> MewStyleRadioList(
    items: List<MewPickerItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier,
) {
    val tokens = MaterialTheme.nuvio
    Column(modifier = modifier.fillMaxWidth().selectableGroup()) {
        items.forEach { item ->
            val isSelected = item.value == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MewStudioRowMinHeight)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(item.value) })
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = tokens.colors.accent),
                )
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.colors.textPrimary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    val secondary = item.needs ?: item.description
                    if (!secondary.isNullOrBlank()) {
                        Text(
                            text = secondary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (item.needs != null) tokens.colors.warning else tokens.colors.textMuted,
                        )
                    }
                }
            }
        }
    }
}
