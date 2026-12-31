package com.nuvio.app.features.plugins.cloudstream.ui

// Mew: small building blocks of the CloudStream hub (cards, chips, pills, bars).
// Everything uses MaterialTheme.nuvio tokens so the hub follows the app theme.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioAsyncImage
import com.nuvio.app.core.ui.NuvioTokens
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.plugins.cloudstream.CloudStreamPluginState

internal val CloudStreamHubCardShape = RoundedCornerShape(22.dp)
internal val CloudStreamHubHorizontalPadding = 16.dp

/** Big rounded card used for Home sources, extensions and repositories. Active cards get an accent outline. */
@Composable
internal fun CloudStreamHubCard(
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    val border = if (active) {
        BorderStroke(1.5.dp, tokens.colors.accent)
    } else {
        BorderStroke(tokens.borders.thin, tokens.colors.borderSubtle)
    }
    val color = if (active) tokens.colors.overlaySelected.compositeOver(tokens.colors.surfaceCard) else tokens.colors.surfaceCard
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = CloudStreamHubCardShape,
            color = color,
            contentColor = tokens.colors.textPrimary,
            border = border,
        ) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = CloudStreamHubCardShape,
            color = color,
            contentColor = tokens.colors.textPrimary,
            border = border,
        ) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}

/** Square-rounded icon with an extension glyph fallback. */
@Composable
internal fun CloudStreamHubIcon(
    iconUrl: String?,
    size: Dp = 44.dp,
    fallback: ImageVector = Icons.Rounded.Extension,
) {
    val tokens = MaterialTheme.nuvio
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 4))
            .background(tokens.colors.surfaceElevated),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = fallback,
            contentDescription = null,
            tint = tokens.colors.textMuted,
            modifier = Modifier.size(size / 2),
        )
        if (!iconUrl.isNullOrBlank()) {
            NuvioAsyncImage(
                imageUrl = iconUrl,
                contentDescription = "",
                modifier = Modifier.size(size),
            )
        }
    }
}

/** Selectable chip with an optional count, e.g. "Movies 12". */
@Composable
internal fun CloudStreamCountChip(
    label: String,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    val tokens = MaterialTheme.nuvio
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 40.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(NuvioTokens.Radius.full),
        color = if (selected) tokens.colors.accent else tokens.colors.surfaceCard,
        contentColor = if (selected) tokens.colors.onAccent else tokens.colors.textPrimary,
        border = if (selected) null else BorderStroke(tokens.borders.thin, tokens.colors.borderDefault),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            if (count != null) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) tokens.colors.onAccent.copy(alpha = 0.8f) else tokens.colors.textMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Horizontally scrolling chip row with screen padding. */
@Composable
internal fun CloudStreamChipRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = CloudStreamHubHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Segmented control for the hub tabs. */
@Composable
internal fun CloudStreamSegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.nuvio
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CloudStreamHubHorizontalPadding)
            .clip(RoundedCornerShape(NuvioTokens.Radius.full))
            .background(tokens.colors.surfaceCard)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Surface(
                selected = selected,
                onClick = { onSelect(index) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag("cloudstream_hub_tab_$index")
                    .semantics { role = Role.Tab },
                shape = RoundedCornerShape(NuvioTokens.Radius.full),
                color = if (selected) tokens.colors.accent else Color.Transparent,
                contentColor = if (selected) tokens.colors.onAccent else tokens.colors.textSecondary,
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Colour of a plugin state pill. */
@Composable
internal fun cloudStreamStateColor(state: CloudStreamPluginState): Color {
    val colors = MaterialTheme.nuvio.colors
    return when (state) {
        CloudStreamPluginState.Installing -> colors.info
        CloudStreamPluginState.Error,
        CloudStreamPluginState.Unverified,
        CloudStreamPluginState.Incompatible,
        -> colors.danger
        CloudStreamPluginState.Unavailable -> colors.warning
        CloudStreamPluginState.UpdateAvailable -> colors.info
        CloudStreamPluginState.Enabled -> colors.success
        CloudStreamPluginState.Disabled,
        CloudStreamPluginState.NotInstalled,
        -> colors.textMuted
    }
}

/** Small coloured status label. */
@Composable
internal fun CloudStreamStatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(NuvioTokens.Radius.full))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

/** Section title inside the hub list. */
@Composable
internal fun CloudStreamHubSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = CloudStreamHubHorizontalPadding + 4.dp, end = CloudStreamHubHorizontalPadding, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.nuvio.colors.textMuted,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailing?.invoke(this)
    }
}

/** Accent pill button (primary) used in sheets and empty states. */
@Composable
internal fun CloudStreamPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    busy: Boolean = false,
    icon: ImageVector? = null,
    testTag: String? = null,
) {
    val tokens = MaterialTheme.nuvio
    val tagged = modifier
        .heightIn(min = 48.dp)
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    val content: @Composable RowScope.() -> Unit = {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = if (primary) tokens.colors.onAccent else tokens.colors.accent,
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
    if (primary) {
        Button(
            onClick = onClick,
            enabled = enabled && !busy,
            modifier = tagged,
            shape = RoundedCornerShape(NuvioTokens.Radius.full),
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.colors.accent,
                contentColor = tokens.colors.onAccent,
            ),
            content = content,
        )
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled && !busy,
            modifier = tagged,
            shape = RoundedCornerShape(NuvioTokens.Radius.full),
            border = BorderStroke(tokens.borders.thin, tokens.colors.borderStrong),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.colors.textPrimary),
            content = content,
        )
    }
}

/** Compact action used at the end of a row (Install / Update / Retry). */
@Composable
internal fun CloudStreamRowAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val tokens = MaterialTheme.nuvio
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 36.dp)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        shape = RoundedCornerShape(NuvioTokens.Radius.full),
        color = tokens.colors.accent.copy(alpha = 0.16f),
        contentColor = tokens.colors.accent,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/** Empty / onboarding / error state card. */
@Composable
internal fun CloudStreamHubStateCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Extension,
    isError: Boolean = false,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val tokens = MaterialTheme.nuvio
    CloudStreamHubCard(modifier = modifier, contentPadding = PaddingValues(20.dp)) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background((if (isError) tokens.colors.danger else tokens.colors.accent).copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (isError) tokens.colors.danger else tokens.colors.accent)
        }
        Spacer(Modifier.size(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.size(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = tokens.colors.textSecondary)
        if (actions != null) {
            Spacer(Modifier.size(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        }
    }
}

/** Inline spinner + text used while restoring/discovering. */
@Composable
internal fun CloudStreamHubLoadingRow(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CloudStreamHubHorizontalPadding + 4.dp, vertical = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.nuvio.colors.accent)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.nuvio.colors.textSecondary)
    }
}

/** Bottom message bar with an optional action (Undo / Retry). */
@Composable
internal fun CloudStreamHubMessageBar(
    message: CloudStreamHubMessage,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String,
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.nuvio
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CloudStreamHubHorizontalPadding, vertical = 8.dp)
            .testTag("cloudstream_hub_message")
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(16.dp),
        color = tokens.colors.surfacePopover,
        contentColor = tokens.colors.textPrimary,
        border = BorderStroke(tokens.borders.thin, tokens.colors.borderDefault),
        shadowElevation = tokens.elevation.overlay,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp).heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (message.isError) {
                Icon(Icons.Rounded.ErrorOutline, null, tint = tokens.colors.danger, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = message.text,
                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (message.actionLabel != null && message.action != null) {
                TextButton(onClick = onAction) {
                    Text(message.actionLabel, color = tokens.colors.accent, fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(dismissLabel, color = tokens.colors.textSecondary)
                }
            }
        }
    }
}

/** Key/value line of the plugin details card. */
@Composable
internal fun CloudStreamDetailLine(label: String, value: String, valueColor: Color? = null) {
    val tokens = MaterialTheme.nuvio
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, modifier = Modifier.weight(0.42f), style = MaterialTheme.typography.bodyMedium, color = tokens.colors.textMuted)
        Text(
            value,
            modifier = Modifier.weight(0.58f),
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor ?: tokens.colors.textPrimary,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** Marks a node as selected for accessibility (used on Home source cards). */
internal fun Modifier.cloudStreamSelectedSemantics(isSelected: Boolean): Modifier =
    semantics { selected = isSelected }

/** Same switch colors as the Settings rows (SettingsComponents), so hub toggles match the app. */
@Composable
internal fun cloudStreamSwitchColors(): SwitchColors {
    val colors = MaterialTheme.nuvio.colors
    return SwitchDefaults.colors(
        checkedThumbColor = colors.onAccent,
        checkedTrackColor = colors.accent,
        uncheckedThumbColor = colors.textMuted,
        uncheckedTrackColor = colors.borderDefault,
    )
}
