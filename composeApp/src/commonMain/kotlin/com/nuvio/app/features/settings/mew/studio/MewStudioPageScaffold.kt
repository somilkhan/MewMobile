package com.nuvio.app.features.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.MewDuration
import com.nuvio.app.core.ui.LocalMewStudioPreview
import com.nuvio.app.core.ui.MewStudioPreviewViewport
import com.nuvio.app.core.ui.MewStudioActionRow
import com.nuvio.app.core.ui.MewStudioSwitchRow
import com.nuvio.app.core.ui.NuvioScreenHeader
import com.nuvio.app.core.ui.mewSwallowTouches
import com.nuvio.app.core.ui.mewPreviewHold
import com.nuvio.app.core.ui.LocalMewStudioPreviewHeld
import com.nuvio.app.core.ui.nuvio
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonObject
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_studio_advanced_show
import nuvio.composeapp.generated.resources.mew_studio_classic
import nuvio.composeapp.generated.resources.mew_studio_preview_collapse
import nuvio.composeapp.generated.resources.mew_studio_preview_expand
import nuvio.composeapp.generated.resources.mew_studio_preview_label
import nuvio.composeapp.generated.resources.mew_studio_preview_split
import nuvio.composeapp.generated.resources.mew_studio_preview_split_off
import nuvio.composeapp.generated.resources.mew_studio_preview_yours
import nuvio.composeapp.generated.resources.mew_studio_reset_done
import nuvio.composeapp.generated.resources.mew_studio_reset_page
import nuvio.composeapp.generated.resources.mew_studio_saved_on_device
import nuvio.composeapp.generated.resources.mew_studio_undo
import org.jetbrains.compose.resources.stringResource

private const val MEW_UNDO_MILLIS = 8_000L
private const val MEW_HIGHLIGHT_MILLIS = 1_500L

/** Process-wide page chrome state (phone pages are separate nav entries; this survives between them). */
internal object MewStudioPageUiState {
    val splitCompare = mutableStateOf(false)

    /** Set by registry search before navigating; the page scrolls/highlights and clears it. */
    val highlightedOptionId = mutableStateOf<String?>(null)
}

@Immutable
internal class MewStudioUndoEntry(
    val message: String,
    val previousStudio: MewStudioSettings,
    val previousLegacyPayload: String?,
)

/** Undo for page / global resets (IA §3 "Reset": Snackbar "… reset · Undo", 8 s). */
internal object MewStudioUndo {
    val entry = mutableStateOf<MewStudioUndoEntry?>(null)

    fun offer(message: String, previousStudio: MewStudioSettings, previousLegacyPayload: String?) {
        entry.value = MewStudioUndoEntry(message, previousStudio, previousLegacyPayload)
    }

    fun undo() {
        val current = entry.value ?: return
        entry.value = null
        MewStudioSettingsRepository.replace(current.previousStudio)
        current.previousLegacyPayload?.let { NuvioEnhancedSettingsRepository.importPayload(it) }
    }

    fun dismiss() {
        entry.value = null
    }
}

/** Resets one category page (studio sections + optional legacy write-back) and offers Undo. */
internal fun resetMewStudioCategory(category: MewStudioCategoryPage, message: String) {
    MewStudioSettingsRepository.ensureLoaded()
    val previous = MewStudioSettingsRepository.uiState.value
    val legacyReset = category.resetLegacy()
    val previousLegacy = legacyReset?.let { NuvioEnhancedSettingsRepository.exportPayload() }
    MewStudioSettingsRepository.update { MewStudioLookOps.reset(it, category.lookKeys) }
    legacyReset?.invoke()
    MewStudioUndo.offer(message, previous, previousLegacy)
}

/**
 * Phone sticky header for Studio pages (one `// Mew hook` in SettingsScreen replaces the upstream title
 * sticky for these pages): title + back + pinned preview + undo bar.
 */
@Composable
internal fun MewStudioStickyHeader(page: SettingsPage, onBack: () -> Unit) {
    val category = MewStudioCategories.forPage(page)
    Column(Modifier.fillMaxWidth().background(MaterialTheme.nuvio.colors.background)) {
        NuvioScreenHeader(title = stringResource(page.titleRes), onBack = onBack)
        if (category != null && category.hasPreview) MewStudioPreviewPanel(category) else MewStudioUndoBar()
    }
}

/** Renders a Studio category page. Called from [mewSettingsPageContent]. */
@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.mewStudioPageContent(
    category: MewStudioCategoryPage,
    isTablet: Boolean,
    onPageChange: (SettingsPage) -> Unit,
) {
    if (isTablet) {
        stickyHeader(key = "mew_studio_preview") {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.nuvio.colors.background)) {
                if (category.hasPreview) MewStudioPreviewPanel(category) else MewStudioUndoBar()
            }
        }
    }
    item(key = "mew_studio_body_${category.page.name}") {
        MewStudioPageBody(category = category, isTablet = isTablet, onPageChange = onPageChange)
    }
    with(category) { extraContent(isTablet, onPageChange) }
}

@Composable
private fun MewStudioPageBody(
    category: MewStudioCategoryPage,
    isTablet: Boolean,
    onPageChange: (SettingsPage) -> Unit,
) {
    LaunchedEffect(Unit) { mewRunStudioMigrations() }
    val tokens = MaterialTheme.nuvio
    val resolved = LocalMewStudio.current
    val ui = resolved.stored.ui
    val highlighted by MewStudioPageUiState.highlightedOptionId
    val highlightedOption = category.options.firstOrNull { it.id == highlighted }
    LaunchedEffect(highlighted) {
        if (highlighted != null) {
            delay(MEW_HIGHLIGHT_MILLIS)
            MewStudioPageUiState.highlightedOptionId.value = null
        }
    }
    val scope = MewStudioPageScope(
        category = category,
        isTablet = isTablet,
        resolved = resolved,
        showAdvanced = ui.showAdvanced || highlightedOption?.advanced == true,
        pickerAsList = ui.pickerAsList || resolved.context.screenReaderEnabled,
        highlightedOptionId = highlightedOption?.id,
        onPageChange = onPageChange,
    )
    val title = stringResource(category.titleRes)
    val resetMessage = stringResource(Res.string.mew_studio_reset_done, title)
    val optionIds = remember(category) { category.options.map { it.id }.toSet() }
    val notes = resolved.adjustments.filter { it.optionId in optionIds }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (notes.isNotEmpty()) {
            SettingsGroup(isTablet = isTablet) {
                notes.forEach { note ->
                    Text(
                        text = stringResource(note.reason),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.colors.textMuted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
        category.Content(scope)
        // Pages without look keys (Presets) have their own global reset; no dead "Reset this page" row.
        if (category.lookKeys.isNotEmpty() || category.options.any { it.advanced }) SettingsGroup(isTablet = isTablet) {
            if (category.options.any { it.advanced }) {
                MewStudioSwitchRow(
                    title = stringResource(Res.string.mew_studio_advanced_show),
                    checked = ui.showAdvanced,
                    onCheckedChange = { show ->
                        MewStudioSettingsRepository.update { it.copy(ui = it.ui.copy(showAdvanced = show)) }
                    },
                    isTablet = isTablet,
                )
                SettingsGroupDivider(isTablet = isTablet)
            }
            if (category.lookKeys.isNotEmpty()) MewStudioActionRow(
                title = stringResource(Res.string.mew_studio_reset_page),
                onClick = { resetMewStudioCategory(category, resetMessage) },
                isTablet = isTablet,
                enabled = MewStudioLookOps.isChanged(resolved.stored, category.lookKeys),
            )
        }
        Text(
            text = stringResource(Res.string.mew_studio_saved_on_device),
            style = MaterialTheme.typography.bodySmall,
            color = tokens.colors.textMuted,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

/** Stage heights of the pinned preview. Large is capped to 45 % of the window so small phones keep room for rows. */
private val MewPreviewCompactHeight = 248.dp
private val MewPreviewLargeHeight = 420.dp

/**
 * Pinned live preview (OPTION_MATRIX G-08), rebuilt for stability:
 * - the stage has a fixed height per size; nothing inside it (labels, compare, undo) changes the page height;
 * - the category preview renders at its own virtual size and is only scaled (see MewStudioPreviewViewport);
 * - a selection change cross-fades once (≤180 ms, instant with motion off) keyed on this page's look only,
 *   so unrelated recompositions never restart a transition;
 * - Compare shows Default and Yours side by side (no press-and-hold re-composition, no clip dragging).
 */
@Composable
internal fun MewStudioPreviewPanel(category: MewStudioCategoryPage, modifier: Modifier = Modifier) {
    if (!category.hasPreview) return
    val tokens = MaterialTheme.nuvio
    val resolved = LocalMewStudio.current
    val size = resolved.stored.ui.previewSize
    var compare by MewStudioPageUiState.splitCompare
    val summary = category.summary(resolved) ?: stringResource(Res.string.mew_studio_classic)
    val previewLabel = stringResource(Res.string.mew_studio_preview_label)
    val setSize: (MewPreviewSize) -> Unit = { next ->
        MewStudioSettingsRepository.update { it.copy(ui = it.ui.copy(previewSize = next)) }
    }
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (size == MewPreviewSize.Collapsed) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.colors.surface)
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$previewLabel · $summary",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = { setSize(MewPreviewSize.Compact) }) {
                    Icon(Icons.Rounded.ExpandMore, contentDescription = stringResource(Res.string.mew_studio_preview_expand))
                }
            }
            MewStudioUndoBar()
            return@Column
        }
        val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
        val stageHeight = when (size) {
            MewPreviewSize.Large -> if (windowHeight > 0.dp) minOf(MewPreviewLargeHeight, windowHeight * 0.45f) else MewPreviewLargeHeight
            else -> if (windowHeight > 0.dp) minOf(MewPreviewCompactHeight, windowHeight * 0.32f) else MewPreviewCompactHeight
        }.coerceAtLeast(160.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight)
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.colors.background)
                .semantics { contentDescription = "$previewLabel. $summary" },
            contentAlignment = Alignment.Center,
        ) {
            MewStudioPreviewStage(category = category, current = resolved, compare = compare)
            Box(Modifier.align(Alignment.BottomCenter)) { MewStudioUndoBar() }
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.colors.textMuted,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = { compare = !compare }) {
                Icon(
                    Icons.Rounded.VerticalSplit,
                    contentDescription = stringResource(
                        if (compare) Res.string.mew_studio_preview_split_off else Res.string.mew_studio_preview_split,
                    ),
                    tint = if (compare) tokens.colors.accent else tokens.colors.textPrimary,
                )
            }
            IconButton(
                onClick = {
                    setSize(if (size == MewPreviewSize.Compact) MewPreviewSize.Large else MewPreviewSize.Collapsed)
                },
            ) {
                Icon(
                    if (size == MewPreviewSize.Compact) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = stringResource(
                        if (size == MewPreviewSize.Compact) Res.string.mew_studio_preview_expand else Res.string.mew_studio_preview_collapse,
                    ),
                )
            }
        }
    }
}

/**
 * The frames inside the fixed stage: Yours, or Default | Yours when comparing. Frames keep the category's
 * aspect ratio ([MewStudioCategoryPage.previewAspect]) and are centred, so the stage never reflows.
 */
@Composable
internal fun MewStudioPreviewStage(
    category: MewStudioCategoryPage,
    current: MewStudioResolved,
    compare: Boolean,
    modifier: Modifier = Modifier,
) {
    val classic = remember(current.stored, current.legacy, current.context, category) {
        resolveMewStudio(MewStudioLookOps.reset(current.stored, category.lookKeys), current.legacy, current.context)
    }
    Row(
        modifier = modifier.fillMaxSize().padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (compare) {
            MewStudioPreviewFrame(
                category = category,
                shown = classic,
                label = stringResource(Res.string.mew_studio_classic),
                modifier = Modifier.weight(1f, fill = category.previewAspect == null),
            )
        }
        MewStudioPreviewFrame(
            category = category,
            shown = current,
            label = if (compare) stringResource(Res.string.mew_studio_preview_yours) else null,
            modifier = Modifier.weight(1f, fill = category.previewAspect == null),
        )
    }
}

/** One device-like frame rendering [category]'s preview for [shown], cross-fading only when its look changes. */
@Composable
internal fun MewStudioPreviewFrame(
    category: MewStudioCategoryPage,
    shown: MewStudioResolved,
    label: String?,
    modifier: Modifier = Modifier,
    corner: Dp = 14.dp,
) {
    val tokens = MaterialTheme.nuvio
    val shape = RoundedCornerShape(corner)
    val aspect = category.previewAspect
    val staticShown = remember(shown) { shown.forStaticPreview() }
    val instant = shown.motion.isOff
    // Press-and-hold compare is detected here, above the touch shields (see LocalMewStudioPreviewHeld).
    val held = remember { mutableStateOf(false) }
    val frameModifier = if (aspect != null) {
        modifier.fillMaxHeight().aspectRatio(aspect, matchHeightConstraintsFirst = true)
    } else {
        modifier.fillMaxSize()
    }
    Box(
        modifier = frameModifier
            .clip(shape)
            .background(tokens.colors.surface)
            .border(1.dp, tokens.colors.borderSubtle, shape)
            .clearAndSetSemantics { }
            .mewPreviewHold(held),
    ) {
        AnimatedContent(
            targetState = staticShown,
            contentKey = { mewPreviewLookKey(category, it) },
            transitionSpec = {
                val transform = if (instant) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(shown.motion.tween(MewDuration.Fast)) togetherWith fadeOut(shown.motion.tween(MewDuration.Micro))
                }
                transform using SizeTransform(clip = true) { _, _ -> snap() }
            },
            modifier = Modifier.fillMaxSize(),
            label = "mewStudioPreviewFrame",
        ) { target ->
            CompositionLocalProvider(
                LocalMewStudio provides target,
                LocalMewStudioPreview provides true,
                LocalMewStudioPreviewHeld provides held,
            ) {
                // Render on a phone-width virtual canvas with the frame's own aspect, then scale down, so
                // fixed-dp renderers (legacy live previews) look like the real screen instead of clipping.
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val w = maxWidth
                    val h = maxHeight
                    val virtualWidth = if (w > h) 640.dp else 360.dp
                    val virtualHeight = if (w.value > 0f) virtualWidth * (h.value / w.value) else virtualWidth
                    MewStudioPreviewViewport(
                        modifier = Modifier.fillMaxSize(),
                        virtualWidth = virtualWidth,
                        virtualHeight = virtualHeight,
                    ) {
                        category.Preview(target, Modifier.fillMaxSize())
                    }
                }
            }
        }
        Box(Modifier.matchParentSize().mewSwallowTouches())
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.colors.textPrimary,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(tokens.colors.surfacePopover)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

/** Identity of what a preview frame shows: this page's look sections + legacy look fields. */
internal fun mewPreviewLookKey(category: MewStudioCategoryPage, resolved: MewStudioResolved): Any {
    val look = MewStudioCodec.encodeLook(resolved.settings)
    return listOf(
        category.page,
        if (category.lookKeys.isEmpty()) look else JsonObject(look.filterKeys { it in category.lookKeys }),
        resolved.legacy.originalNuvioHeroBannerEnabled,
        resolved.legacy.posterArtHeroEnabled,
        resolved.legacy.streamingShowcaseHeroEnabled,
        resolved.legacy.cinematicDetailHeaderEnabled,
        resolved.context.upstreamHeroActive,
    )
}

/** Inline Undo bar (8 s) shown under the pinned preview; announced politely. */
@Composable
internal fun MewStudioUndoBar() {
    val entry = MewStudioUndo.entry.value ?: return
    val tokens = MaterialTheme.nuvio
    LaunchedEffect(entry) {
        delay(MEW_UNDO_MILLIS)
        if (MewStudioUndo.entry.value === entry) MewStudioUndo.dismiss()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.colors.surfacePopover)
            .padding(start = 16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = entry.message,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { MewStudioUndo.undo() }) {
            Text(stringResource(Res.string.mew_studio_undo), color = tokens.colors.accent)
        }
    }
}
