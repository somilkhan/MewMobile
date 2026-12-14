package com.nuvio.app.features.home

// Mew: CloudStream Home provider picker (the "CS3" button shown when no add-on
// catalogs are enabled). Kept out of the upstream HomeScreen.kt (same package) to
// keep luq merges conflict-free. See MEW_INTEGRATION.md.

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem

internal const val CLOUDSTREAM_PROVIDER_PICKER_TAG = "cloudstream_provider_picker"

@Composable
internal fun CloudStreamHomeProviderPicker(
    runnableCloudStreamProviders: List<CloudStreamPluginItem>,
    selectedCloudStreamProviderId: String?,
    cloudStreamProviderMenuExpanded: Boolean,
    onCloudStreamProviderMenuExpandedChange: (Boolean) -> Unit,
    onManageCloudStreamExtensionsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
    ) {
        // One resolver drives the button label, the checked row and the applied
        // provider, so a stale repository id can never show as "All sources"
        // with no row checked.
        val selection = resolveCloudStreamPickerSelection(
            runnableProviders = runnableCloudStreamProviders,
            selectedProviderId = selectedCloudStreamProviderId,
        )

        DropdownMenu(
            expanded = cloudStreamProviderMenuExpanded,
            onDismissRequest = { onCloudStreamProviderMenuExpandedChange(false) },
        ) {
            DropdownMenuItem(
                modifier = Modifier.semantics {
                    role = Role.Button
                    selected = selection.checkedProviderId == null
                },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selection.checkedProviderId == null) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Box(Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(CLOUDSTREAM_ALL_EXTENSIONS_LABEL)
                    }
                },
                onClick = {
                    onCloudStreamProviderMenuExpandedChange(false)
                    HomeRepository.setSelectedCloudStreamProvider(null)
                },
            )
            runnableCloudStreamProviders.forEach { provider ->
                val isSelectedProvider = provider.metadata.id.value == selection.checkedProviderId
                DropdownMenuItem(
                    modifier = Modifier.semantics {
                        role = Role.Button
                        selected = isSelectedProvider
                    },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSelectedProvider) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Box(Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(provider.metadata.name)
                        }
                    },
                    onClick = {
                        onCloudStreamProviderMenuExpandedChange(false)
                        HomeRepository.setSelectedCloudStreamProvider(provider.metadata.id.value)
                    },
                )
            }
            if (onManageCloudStreamExtensionsClick != null) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Extension,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text("Manage extensions")
                        }
                    },
                    onClick = {
                        onCloudStreamProviderMenuExpandedChange(false)
                        onManageCloudStreamExtensionsClick()
                    },
                )
            }
        }

        Box(
            modifier = Modifier
                .height(52.dp)
                .clip(CircleShape)
                .background(
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.30f),
                    shape = CircleShape,
                )
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Change extension",
                ) { onCloudStreamProviderMenuExpandedChange(true) }
                // Merge the label into the button node so screen readers read one
                // control, and spell out role/state/content for automation trees.
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    stateDescription = selection.label
                    contentDescription = "CS3 extensions: ${selection.label}"
                }
                .testTag(CLOUDSTREAM_PROVIDER_PICKER_TAG)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "CS3 · ${selection.label}",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.94f),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
