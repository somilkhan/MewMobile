package com.nuvio.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_studio_changed
import nuvio.composeapp.generated.resources.mew_studio_stepper_decrease
import nuvio.composeapp.generated.resources.mew_studio_stepper_increase
import org.jetbrains.compose.resources.stringResource

// Shared Mew Studio knob rows (IA §3 "Rows"). One focus stop per row, 56 dp minimum height, ≥ 48 dp targets,
// a "Changed" dot when the value differs from Classic, and a spoken reason when a row is disabled.

/** Minimum row height; Comfort "Bigger touch targets" raises Mew controls to 56 dp everywhere else too. */
internal val MewStudioRowMinHeight: Dp = 56.dp

private fun rowPadding(isTablet: Boolean) =
    Modifier.padding(horizontal = if (isTablet) 20.dp else 16.dp, vertical = if (isTablet) 14.dp else 12.dp)

/** Small accent dot meaning "differs from Classic"; announced once by the row. */
@Composable
internal fun MewChangedDot(modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.mew_studio_changed)
    Box(
        modifier = modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(MaterialTheme.nuvio.colors.accent)
            .semantics { contentDescription = label },
    )
}

@Composable
private fun RowText(
    title: String,
    description: String?,
    changed: Boolean,
    disabledReason: String?,
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.nuvio
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.colors.textPrimary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (changed) {
                Spacer(Modifier.width(8.dp))
                MewChangedDot()
            }
        }
        val secondary = disabledReason ?: description
        if (!secondary.isNullOrBlank()) {
            Text(
                text = secondary,
                style = MaterialTheme.typography.bodyMedium,
                color = if (disabledReason != null) tokens.colors.warning else tokens.colors.textMuted,
            )
        }
    }
}

/** Switch row: whole row toggles (`Role.Switch`), the Switch itself is not a separate focus stop. */
@Composable
internal fun MewStudioSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isTablet: Boolean,
    modifier: Modifier = Modifier,
    description: String? = null,
    changed: Boolean = false,
    enabled: Boolean = true,
    disabledReason: String? = null,
) {
    val tokens = MaterialTheme.nuvio
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MewStudioRowMinHeight)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .then(rowPadding(isTablet)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(
            title = title,
            description = description,
            changed = changed,
            disabledReason = if (enabled) null else disabledReason,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
                .alpha(if (enabled) 1f else tokens.opacity.medium),
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.colors.onAccent,
                checkedTrackColor = tokens.colors.accent,
                uncheckedThumbColor = tokens.colors.textMuted,
                uncheckedTrackColor = tokens.colors.borderDefault,
            ),
        )
    }
}

/** One value of a [MewStudioChoiceRow]. */
internal data class MewStudioChoice<T>(val value: T, val label: String)

/** Enum knob as a wrap-around set of radio chips (`selectableGroup` + `Role.RadioButton`). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> MewStudioChoiceRow(
    title: String,
    choices: List<MewStudioChoice<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    isTablet: Boolean,
    modifier: Modifier = Modifier,
    description: String? = null,
    changed: Boolean = false,
    enabled: Boolean = true,
    disabledReason: String? = null,
) {
    val tokens = MaterialTheme.nuvio
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MewStudioRowMinHeight)
            .then(rowPadding(isTablet))
            .alpha(if (enabled) 1f else tokens.opacity.medium),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RowText(title, description, changed, if (enabled) null else disabledReason)
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            choices.forEach { choice ->
                val isSelected = choice.value == selected
                val shape = RoundedCornerShape(50)
                Box(
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp, minWidth = 48.dp)
                        .clip(shape)
                        .background(if (isSelected) tokens.colors.accent else tokens.colors.surface)
                        .border(1.dp, if (isSelected) tokens.colors.accent else tokens.colors.borderDefault, shape)
                        .selectable(
                            selected = isSelected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onSelect(choice.value) },
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = choice.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) tokens.colors.onAccent else tokens.colors.textPrimary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Number knob with − / + buttons (48 dp) and a spoken value. */
@Composable
internal fun MewStudioStepperRow(
    title: String,
    valueLabel: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    isTablet: Boolean,
    modifier: Modifier = Modifier,
    description: String? = null,
    canDecrement: Boolean = true,
    canIncrement: Boolean = true,
    changed: Boolean = false,
) {
    val tokens = MaterialTheme.nuvio
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MewStudioRowMinHeight)
            .then(rowPadding(isTablet)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(title, description, changed, null, Modifier.weight(1f).padding(end = 8.dp))
        IconButton(onClick = onDecrement, enabled = canDecrement) {
            Icon(
                Icons.Rounded.Remove,
                contentDescription = stringResource(Res.string.mew_studio_stepper_decrease, title),
                tint = tokens.colors.textPrimary,
            )
        }
        Text(
            text = valueLabel,
            style = MaterialTheme.typography.titleMedium,
            color = tokens.colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .widthIn(min = 48.dp, max = 112.dp)
                .widthIn48()
                .semantics { stateDescription = valueLabel },
        )
        IconButton(onClick = onIncrement, enabled = canIncrement) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = stringResource(Res.string.mew_studio_stepper_increase, title),
                tint = tokens.colors.textPrimary,
            )
        }
    }
}

private fun Modifier.widthIn48(): Modifier = this.sizeIn(minWidth = 48.dp).padding(horizontal = 4.dp)

/** Plain clickable row used for actions such as "Reset this page". */
@Composable
internal fun MewStudioActionRow(
    title: String,
    onClick: () -> Unit,
    isTablet: Boolean,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
) {
    val tokens = MaterialTheme.nuvio
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MewStudioRowMinHeight)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(rowPadding(isTablet))
            .alpha(if (enabled) 1f else tokens.opacity.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(title, description, changed = false, disabledReason = null, modifier = Modifier.weight(1f))
    }
}
