package com.nuvio.app.features.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.MewChangedDot
import com.nuvio.app.core.ui.MewPickerItem
import com.nuvio.app.core.ui.MewStylePicker
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.nuvio.app.core.ui.MewStudioChoice
import com.nuvio.app.core.ui.MewStudioChoiceRow
import com.nuvio.app.core.ui.MewStudioSwitchRow
import com.nuvio.app.core.ui.nuvio
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Registry-aware knob wrappers for Studio pages: Changed dot, search highlight (scroll + 1.5 s tint) and
// resolver adjustment as the disabled/notice reason. Surface pages can use these too.

@Composable
internal fun MewKnobColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(content = content)
}

/** "A · B · C" outcome summary (max three parts), or null when nothing changed. */
internal fun mewSummary(parts: List<String>): String? =
    parts.takeIf { it.isNotEmpty() }?.take(3)?.joinToString(" · ")

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.mewSearchHighlight(scope: MewStudioPageScope, optionId: String): Modifier {
    val highlighted = scope.isHighlighted(optionId)
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(highlighted) {
        if (highlighted) runCatching { requester.bringIntoView() }
    }
    val tint = MaterialTheme.nuvio.colors.accent.copy(alpha = 0.12f)
    return this
        .bringIntoViewRequester(requester)
        .then(if (highlighted) Modifier.background(tint) else Modifier)
}

@Composable
internal fun <T> MewEnumKnob(
    scope: MewStudioPageScope,
    optionId: String,
    title: String,
    description: String?,
    values: List<T>,
    label: (T) -> StringResource,
    selected: T,
    default: T,
    onSelect: (T) -> Unit,
    enabled: Boolean = true,
    /**
     * Optional: how [value] would change the stored settings. When given (and the page has a preview), each
     * value is shown as a thumbnail of this page's real preview so the difference is visible before selecting.
     */
    preview: ((MewStudioSettings, T) -> MewStudioSettings)? = null,
) {
    if (!MewStudioAvailability.isAvailable(optionId)) return
    val adjustment = scope.adjustmentFor(optionId)
    if (preview != null && enabled && scope.category.hasPreview && !scope.pickerAsList) {
        MewKnobThumbnails(
            scope = scope,
            optionId = optionId,
            title = title,
            description = adjustment?.let { stringResource(it.reason) } ?: description,
            values = values,
            label = label,
            selected = selected,
            default = default,
            onSelect = onSelect,
            preview = preview,
        )
        return
    }
    MewStudioChoiceRow(
        title = title,
        choices = values.map { MewStudioChoice(it, stringResource(label(it))) },
        selected = selected,
        onSelect = onSelect,
        isTablet = scope.isTablet,
        modifier = Modifier.mewSearchHighlight(scope, optionId),
        description = adjustment?.let { stringResource(it.reason) } ?: description,
        changed = selected != default,
        enabled = enabled,
    )
}

@Composable
internal fun MewSwitchKnob(
    scope: MewStudioPageScope,
    optionId: String,
    title: String,
    description: String?,
    checked: Boolean,
    default: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    disabledReason: String? = null,
) {
    if (!MewStudioAvailability.isAvailable(optionId)) return
    val adjustment = scope.adjustmentFor(optionId)
    MewStudioSwitchRow(
        title = title,
        checked = checked,
        onCheckedChange = onCheckedChange,
        isTablet = scope.isTablet,
        modifier = Modifier.mewSearchHighlight(scope, optionId),
        description = adjustment?.let { stringResource(it.reason) } ?: description,
        changed = checked != default,
        enabled = enabled,
        disabledReason = disabledReason,
    )
}

/** Knob with one live thumbnail per value (rendered by the page's own preview with that value applied). */
@Composable
private fun <T> MewKnobThumbnails(
    scope: MewStudioPageScope,
    optionId: String,
    title: String,
    description: String?,
    values: List<T>,
    label: (T) -> StringResource,
    selected: T,
    default: T,
    onSelect: (T) -> Unit,
    preview: (MewStudioSettings, T) -> MewStudioSettings,
) {
    val tokens = MaterialTheme.nuvio
    val category = scope.category
    val resolved = scope.resolved
    val byValue = remember(resolved.stored, resolved.legacy, resolved.context, values) {
        values.associateWith { value ->
            resolveMewStudio(preview(resolved.stored, value), resolved.legacy, resolved.context).forStaticPreview()
        }
    }
    val items = values.map { value ->
        MewPickerItem(value = value, label = stringResource(label(value)), isClassic = value == default)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .mewSearchHighlight(scope, optionId)
            .padding(vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (scope.isTablet) 20.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.colors.textPrimary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (selected != default) {
                Spacer(Modifier.width(8.dp))
                MewChangedDot()
            }
        }
        if (!description.isNullOrBlank()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.textMuted,
                modifier = Modifier.padding(horizontal = if (scope.isTablet) 20.dp else 16.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        MewStylePicker(
            items = items,
            selected = selected,
            onSelect = onSelect,
            shape = category.knobTileShape,
            tile = { value ->
                val shown = byValue[value] ?: resolved
                CompositionLocalProvider(LocalMewStudio provides shown) {
                    Box(Modifier.fillMaxSize()) { category.Preview(shown, Modifier.fillMaxSize()) }
                }
            },
        )
    }
}
