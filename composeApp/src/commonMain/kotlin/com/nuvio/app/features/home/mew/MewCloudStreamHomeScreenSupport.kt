package com.nuvio.app.features.home

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioTokens
import com.nuvio.app.core.ui.glass.ambientLiquidGlass
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.nuvioKeyboardFocusIndicator
import com.nuvio.app.core.ui.nuvioSafeBottomPadding
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem

@Composable
internal fun BoxScope.CloudStreamHomeProviderPicker(
    runnableCloudStreamProviders: List<CloudStreamPluginItem>,
    selectedCloudStreamProviderId: String?,
    cloudStreamProviderMenuExpanded: Boolean,
    onCloudStreamProviderMenuExpandedChange: (Boolean) -> Unit,
    nativeBottomNavigationOverlayHeight: Dp,
) {
    val tokens = MaterialTheme.nuvio
    val shape = tokens.shapes.chip
    val selectedCloudStreamProvider = runnableCloudStreamProviders.firstOrNull {
        it.metadata.id.value == selectedCloudStreamProviderId
    }
    val sourceLabel = selectedCloudStreamProvider?.metadata?.name ?: "All extensions"

    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(
                end = tokens.spacing.screenHorizontal,
                bottom = nuvioSafeBottomPadding(NuvioTokens.Space.s16),
            ),
    ) {
        DropdownMenu(
            expanded = cloudStreamProviderMenuExpanded,
            onDismissRequest = { onCloudStreamProviderMenuExpandedChange(false) },
        ) {
            DropdownMenuItem(
                text = { Text("All extensions") },
                leadingIcon = if (selectedCloudStreamProviderId == null) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = tokens.colors.accent,
                            modifier = Modifier.size(NuvioTokens.Icon.sm),
                        )
                    }
                } else null,
                onClick = {
                    onCloudStreamProviderMenuExpandedChange(false)
                    HomeRepository.setSelectedCloudStreamProvider(null)
                },
            )
            runnableCloudStreamProviders.forEach { provider ->
                val isSelected = provider.metadata.id.value == selectedCloudStreamProviderId
                DropdownMenuItem(
                    text = {
                        Text(
                            text = provider.metadata.name,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = tokens.colors.accent,
                                modifier = Modifier.size(NuvioTokens.Icon.sm),
                            )
                        }
                    } else null,
                    onClick = {
                        onCloudStreamProviderMenuExpandedChange(false)
                        HomeRepository.setSelectedCloudStreamProvider(provider.metadata.id.value)
                    },
                )
            }
        }

        Row(
            modifier = Modifier
                .heightIn(min = NuvioTokens.Space.s48)
                .clip(shape)
                .ambientLiquidGlass(
                    shape = shape,
                    tint = tokens.colors.surfaceCard.copy(alpha = tokens.opacity.medium),
                    fallback = tokens.colors.surfaceElevated.copy(alpha = tokens.opacity.overlayHeavy),
                    blurRadius = 18.dp,
                    refractionHeight = 10.dp,
                    refractionAmount = 14.dp,
                )
                .border(tokens.borders.hairline, tokens.colors.borderDefault, shape)
                .nuvioKeyboardFocusIndicator(shape, rememberAsContentFocus = false)
                .semantics { contentDescription = "CloudStream source: $sourceLabel" }
                .clickable(role = Role.Button) { onCloudStreamProviderMenuExpandedChange(true) }
                .padding(horizontal = NuvioTokens.Space.s14, vertical = NuvioTokens.Space.s10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.controlGap),
        ) {
            Icon(
                imageVector = Icons.Rounded.Extension,
                contentDescription = null,
                tint = tokens.colors.accent,
                modifier = Modifier.size(NuvioTokens.Icon.md),
            )
            Text(
                text = sourceLabel,
                color = tokens.colors.textPrimary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 160.dp),
            )
        }
    }
}
