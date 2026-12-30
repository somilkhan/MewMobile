package com.nuvio.app.features.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
) {
    if (!MewStudioAvailability.isAvailable(optionId)) return
    val adjustment = scope.adjustmentFor(optionId)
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
