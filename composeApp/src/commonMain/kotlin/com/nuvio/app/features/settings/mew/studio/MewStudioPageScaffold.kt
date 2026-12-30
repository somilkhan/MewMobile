package com.nuvio.app.features.settings

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.MewStudioActionRow
import com.nuvio.app.core.ui.MewStudioSwitchRow
import com.nuvio.app.core.ui.NuvioScreenHeader
import com.nuvio.app.core.ui.nuvio
import kotlinx.coroutines.delay
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_studio_advanced_show
import nuvio.composeapp.generated.resources.mew_studio_classic
import nuvio.composeapp.generated.resources.mew_studio_preview_collapse
import nuvio.composeapp.generated.resources.mew_studio_preview_compare_hint
import nuvio.composeapp.generated.resources.mew_studio_preview_comparing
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
import kotlin.math.roundToInt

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
        if (category != null) MewStudioPreviewPanel(category)
        MewStudioUndoBar()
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
                MewStudioPreviewPanel(category)
                MewStudioUndoBar()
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
        SettingsGroup(isTablet = isTablet) {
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
            MewStudioActionRow(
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

/** Pinned live preview with hold-to-compare, split compare and size toggle (OPTION_MATRIX G-08). */
@Composable
internal fun MewStudioPreviewPanel(category: MewStudioCategoryPage, modifier: Modifier = Modifier) {
    if (!category.hasPreview) return
    val tokens = MaterialTheme.nuvio
    val resolved = LocalMewStudio.current
    val classic = remember(resolved, category) {
        resolveMewStudio(MewStudioLookOps.reset(resolved.stored, category.lookKeys), resolved.legacy, resolved.context)
    }
    val size = resolved.stored.ui.previewSize
    var comparing by remember { mutableStateOf(false) }
    var split by MewStudioPageUiState.splitCompare
    val summary = category.summary(resolved) ?: stringResource(Res.string.mew_studio_classic)
    val previewLabel = stringResource(Res.string.mew_studio_preview_label)
    val compareHint = stringResource(Res.string.mew_studio_preview_compare_hint)
    val comparingLabel = stringResource(Res.string.mew_studio_preview_comparing)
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
                )
                IconButton(onClick = { setSize(MewPreviewSize.Compact) }) {
                    Icon(Icons.Rounded.ExpandMore, contentDescription = stringResource(Res.string.mew_studio_preview_expand))
                }
            }
            return@Column
        }
        val height = if (size == MewPreviewSize.Large) 360.dp else 200.dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.colors.surface),
        ) {
            if (split) {
                MewSplitCompare(category = category, classic = classic, current = resolved)
            } else {
                val instant = resolved.motion.isOff
                Crossfade(
                    targetState = comparing,
                    animationSpec = if (instant) snap() else tween(150),
                    label = "mewStudioCompare",
                ) { showClassic ->
                    val shown = if (showClassic) classic else resolved
                    CompositionLocalProvider(LocalMewStudio provides shown) {
                        Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
                            category.Preview(shown, Modifier.fillMaxSize())
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    comparing = true
                                    tryAwaitRelease()
                                    comparing = false
                                },
                            )
                        }
                        .semantics {
                            contentDescription = "$previewLabel. $summary"
                            customActions = listOf(
                                CustomAccessibilityAction(compareHint) {
                                    comparing = !comparing
                                    true
                                },
                            )
                        },
                )
                if (comparing) {
                    Text(
                        text = comparingLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.colors.textPrimary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.colors.surfacePopover)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (split) summary else compareHint,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.colors.textMuted,
                modifier = Modifier.weight(1f),
                maxLines = 2,
            )
            IconButton(onClick = { split = !split }) {
                Icon(
                    Icons.Rounded.VerticalSplit,
                    contentDescription = stringResource(
                        if (split) Res.string.mew_studio_preview_split_off else Res.string.mew_studio_preview_split,
                    ),
                    tint = if (split) tokens.colors.accent else tokens.colors.textPrimary,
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

/** Split compare: left = Classic, right = current; 48 dp draggable divider. Pure preview state. */
@Composable
private fun MewSplitCompare(
    category: MewStudioCategoryPage,
    classic: MewStudioResolved,
    current: MewStudioResolved,
) {
    val tokens = MaterialTheme.nuvio
    var fraction by remember { mutableFloatStateOf(0.5f) }
    val classicLabel = stringResource(Res.string.mew_studio_classic)
    val yoursLabel = stringResource(Res.string.mew_studio_preview_yours)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val handleHalfPx = with(LocalDensity.current) { 24.dp.toPx() }
        CompositionLocalProvider(LocalMewStudio provides current) {
            Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
                category.Preview(current, Modifier.fillMaxSize())
            }
        }
        CompositionLocalProvider(LocalMewStudio provides classic) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics { }
                    .drawWithContent {
                        clipRect(right = size.width * fraction) { this@drawWithContent.drawContent() }
                    },
            ) {
                category.Preview(classic, Modifier.fillMaxSize())
            }
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(48.dp)
                .offset { IntOffset((widthPx * fraction - handleHalfPx).roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        fraction = (fraction + delta / widthPx).coerceIn(0.05f, 0.95f)
                    },
                )
                .semantics { contentDescription = "$classicLabel | $yoursLabel" },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.fillMaxHeight().width(2.dp).background(tokens.colors.accent))
        }
        Text(
            text = classicLabel,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.colors.textPrimary,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(tokens.colors.surfacePopover)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
        Text(
            text = yoursLabel,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.colors.textPrimary,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(tokens.colors.surfacePopover)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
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
