package com.nuvio.app.features.home

// Mew: CloudStream Home provider picker (the "CS3" button shown when no add-on
// catalogs are enabled). Kept out of the upstream HomeScreen.kt (same package) to
// keep luq merges conflict-free. See MEW_INTEGRATION.md.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.nuvio.app.core.ui.NuvioAsyncImage
import com.nuvio.app.core.ui.NuvioInputField
import com.nuvio.app.core.ui.NuvioToastController
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPluginStatus
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_cs_picker_all_extensions
import nuvio.composeapp.generated.resources.mew_cs_picker_clear_search
import nuvio.composeapp.generated.resources.mew_cs_picker_loading
import nuvio.composeapp.generated.resources.mew_cs_picker_manage_extensions
import nuvio.composeapp.generated.resources.mew_cs_picker_no_extensions
import nuvio.composeapp.generated.resources.mew_cs_picker_open_menu
import nuvio.composeapp.generated.resources.mew_cs_picker_pill_description
import nuvio.composeapp.generated.resources.mew_cs_picker_search_empty
import nuvio.composeapp.generated.resources.mew_cs_picker_search_placeholder
import nuvio.composeapp.generated.resources.mew_cs_picker_section_extensions
import nuvio.composeapp.generated.resources.mew_cs_picker_showing_all
import nuvio.composeapp.generated.resources.mew_cs_picker_showing_provider
import nuvio.composeapp.generated.resources.mew_cs_picker_status_beta_only
import nuvio.composeapp.generated.resources.mew_cs_picker_status_down
import nuvio.composeapp.generated.resources.mew_cs_picker_status_slow
import org.jetbrains.compose.resources.stringResource

internal const val CLOUDSTREAM_PROVIDER_PICKER_TAG = "cloudstream_provider_picker"
internal const val CLOUDSTREAM_PROVIDER_SEARCH_TAG = "cloudstream_provider_search"

/** Pill height; HomeScreen reserves the same footprint at the end of its list. */
internal val CLOUDSTREAM_PROVIDER_PILL_HEIGHT = 52.dp
private val PROVIDER_MENU_GAP = 8.dp
private val PROVIDER_ICON_SIZE = 24.dp

@Composable
internal fun CloudStreamHomeProviderPicker(
    runnableCloudStreamProviders: List<CloudStreamPluginItem>,
    selectedCloudStreamProviderId: String?,
    cloudStreamProviderMenuExpanded: Boolean,
    onCloudStreamProviderMenuExpandedChange: (Boolean) -> Unit,
    onManageCloudStreamExtensionsClick: (() -> Unit)? = null,
    repositoryNames: Map<String, String> = emptyMap(),
    isLoading: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.nuvio
    BoxWithConstraints(
        modifier = modifier,
    ) {
        // The popup hangs above the pill: only the space left above it can hold
        // the search field, the list and the footer.
        val menuMaxHeight = cloudStreamPickerMenuMaxHeight(
            availableHeight = maxHeight - CLOUDSTREAM_PROVIDER_PILL_HEIGHT - PROVIDER_MENU_GAP,
        )
        // One resolver drives the button label, the checked row and the applied
        // provider, so a stale repository id can never show as "All sources"
        // with no row checked.
        val selection = resolveCloudStreamPickerSelection(
            runnableProviders = runnableCloudStreamProviders,
            selectedProviderId = selectedCloudStreamProviderId,
        )
        val allExtensionsLabel = stringResource(Res.string.mew_cs_picker_all_extensions)
        val pickerLabel = if (selection.checkedProviderId == null) allExtensionsLabel else selection.label
        val pillDescription = stringResource(Res.string.mew_cs_picker_pill_description, pickerLabel)
        var providerQuery by remember { mutableStateOf("") }
        val filteredProviders = remember(
            runnableCloudStreamProviders,
            providerQuery,
            selection.checkedProviderId,
        ) {
            buildCloudStreamPickerMenuProviders(
                runnableProviders = runnableCloudStreamProviders,
                query = providerQuery,
                selectedProviderId = selection.checkedProviderId,
            )
        }
        val menuGroups = remember(filteredProviders, repositoryNames) {
            buildCloudStreamPickerMenuGroups(
                providers = filteredProviders,
                repositoryNames = repositoryNames,
            )
        }
        val menuEntries = remember(menuGroups) {
            buildCloudStreamPickerMenuEntries(menuGroups)
        }
        val providerListState = rememberLazyListState()
        LaunchedEffect(cloudStreamProviderMenuExpanded) {
            if (cloudStreamProviderMenuExpanded) {
                // Opening the menu on a 48-row list should land on what is applied.
                providerListState.scrollToItem(
                    cloudStreamPickerSelectedRowIndex(menuEntries),
                )
            } else {
                // The search is a per-opening affordance, not a remembered filter.
                providerQuery = ""
            }
        }

        if (cloudStreamProviderMenuExpanded) {
            val menuOffsetY = with(LocalDensity.current) {
                -(CLOUDSTREAM_PROVIDER_PILL_HEIGHT + PROVIDER_MENU_GAP).roundToPx()
            }
            Popup(
                alignment = Alignment.BottomEnd,
                offset = IntOffset(x = 0, y = menuOffsetY),
                onDismissRequest = { onCloudStreamProviderMenuExpandedChange(false) },
                properties = PopupProperties(focusable = true),
            ) {
                Surface(
                    modifier = Modifier.widthIn(min = 256.dp, max = 340.dp),
                    shape = tokens.shapes.card,
                    color = tokens.colors.surface,
                    border = BorderStroke(tokens.borders.thin, tokens.colors.borderDefault),
                    shadowElevation = tokens.elevation.overlay,
                ) {
                    Column {
                        if (shouldShowCloudStreamPickerSearch(runnableCloudStreamProviders.size)) {
                            NuvioInputField(
                                value = providerQuery,
                                onValueChange = { providerQuery = it },
                                placeholder = stringResource(Res.string.mew_cs_picker_search_placeholder),
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag(CLOUDSTREAM_PROVIDER_SEARCH_TAG),
                                trailingContent = if (providerQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { providerQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                tint = tokens.colors.textMuted,
                                            )
                                        }
                                    }
                                } else {
                                    null
                                },
                            )
                        }

                        LazyColumn(
                            state = providerListState,
                            modifier = Modifier.heightIn(max = menuMaxHeight),
                        ) {
                            items(menuEntries, key = { it.key }) { entry ->
                                when (entry) {
                                    CloudStreamPickerMenuEntry.AllExtensions -> {
                                        val showingAll = stringResource(Res.string.mew_cs_picker_showing_all)
                                        Column {
                                            DropdownMenuItem(
                                                modifier = Modifier.semantics {
                                                    role = Role.RadioButton
                                                    selected = selection.checkedProviderId == null
                                                },
                                                leadingIcon = {
                                                    ProviderMenuIconBox {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Apps,
                                                            contentDescription = null,
                                                            tint = tokens.colors.textSecondary,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                },
                                                text = {
                                                    Text(
                                                        text = allExtensionsLabel,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                },
                                                trailingIcon = {
                                                    if (selection.checkedProviderId == null) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = tokens.colors.accent,
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    onCloudStreamProviderMenuExpandedChange(false)
                                                    HomeRepository.setSelectedCloudStreamProvider(null)
                                                    NuvioToastController.show(showingAll)
                                                },
                                            )
                                            HorizontalDivider(color = tokens.colors.borderSubtle)
                                        }
                                    }

                                    is CloudStreamPickerMenuEntry.RepositoryHeader -> {
                                        ProviderMenuSectionHeader(
                                            title = entry.group.displayName.ifEmpty {
                                                stringResource(Res.string.mew_cs_picker_section_extensions)
                                            },
                                        )
                                    }

                                    is CloudStreamPickerMenuEntry.ProviderRow -> {
                                        val provider = entry.provider
                                        val showingProvider = stringResource(
                                            Res.string.mew_cs_picker_showing_provider,
                                            provider.name,
                                        )
                                        DropdownMenuItem(
                                            modifier = Modifier.semantics {
                                                role = Role.RadioButton
                                                selected = provider.isSelected
                                            },
                                            leadingIcon = { ProviderMenuIcon(iconUrl = provider.iconUrl) },
                                            text = {
                                                Text(
                                                    text = provider.name,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            },
                                            trailingIcon = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    ProviderStatusIndicator(status = provider.status)
                                                    if (provider.isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = tokens.colors.accent,
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                onCloudStreamProviderMenuExpandedChange(false)
                                                HomeRepository.setSelectedCloudStreamProvider(provider.id)
                                                NuvioToastController.show(showingProvider)
                                            },
                                        )
                                    }
                                }
                            }
                            if (filteredProviders.isEmpty()) {
                                if (isLoading && runnableCloudStreamProviders.isEmpty()) {
                                    item(key = "providers_loading") {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                            )
                                            Text(
                                                text = stringResource(Res.string.mew_cs_picker_loading),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = tokens.colors.textMuted,
                                            )
                                        }
                                    }
                                } else {
                                    item(key = "no_matches") {
                                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                            Text(
                                                text = if (providerQuery.isBlank()) {
                                                    stringResource(Res.string.mew_cs_picker_no_extensions)
                                                } else {
                                                    stringResource(Res.string.mew_cs_picker_search_empty)
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = tokens.colors.textMuted,
                                            )
                                            if (providerQuery.isNotBlank()) {
                                                TextButton(onClick = { providerQuery = "" }) {
                                                    Text(stringResource(Res.string.mew_cs_picker_clear_search))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (onManageCloudStreamExtensionsClick != null) {
                            // Sticky footer: stays reachable instead of being buried after 48 rows.
                            HorizontalDivider(color = tokens.colors.borderSubtle)
                            DropdownMenuItem(
                                leadingIcon = {
                                    ProviderMenuIconBox {
                                        Icon(
                                            imageVector = Icons.Rounded.Extension,
                                            contentDescription = null,
                                            tint = tokens.colors.textMuted,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                },
                                text = {
                                    Text(
                                        text = stringResource(Res.string.mew_cs_picker_manage_extensions),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                onClick = {
                                    onCloudStreamProviderMenuExpandedChange(false)
                                    onManageCloudStreamExtensionsClick()
                                },
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .height(CLOUDSTREAM_PROVIDER_PILL_HEIGHT)
                .shadow(
                    elevation = tokens.elevation.modal,
                    shape = CircleShape,
                )
                .clip(CircleShape)
                .background(tokens.colors.surface)
                .border(
                    width = tokens.borders.thin,
                    color = tokens.colors.borderDefault.copy(alpha = 0.45f),
                    shape = CircleShape,
                )
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(Res.string.mew_cs_picker_open_menu),
                ) { onCloudStreamProviderMenuExpandedChange(true) }
                // Merge the label into the button node so screen readers read one
                // control, and spell out role/state/content for automation trees.
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    stateDescription = pickerLabel
                    contentDescription = pillDescription
                }
                .testTag(CLOUDSTREAM_PROVIDER_PICKER_TAG)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Extension,
                    contentDescription = null,
                    tint = tokens.colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "CS3 · $pickerLabel",
                    color = tokens.colors.textPrimary.copy(alpha = 0.94f),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isLoading) {
                    // Home's existing isLoading drives this: the pill spins only
                    // while the CS shelves for the new selection are loading.
                    val loadingLabel = stringResource(Res.string.mew_cs_picker_loading)
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(16.dp)
                            .semantics { contentDescription = loadingLabel },
                        strokeWidth = 2.dp,
                        color = tokens.colors.accent,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = tokens.colors.textPrimary.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderMenuIcon(iconUrl: String?) {
    if (iconUrl != null) {
        NuvioAsyncImage(
            imageUrl = iconUrl,
            contentDescription = "",
            modifier = Modifier
                .size(PROVIDER_ICON_SIZE)
                .clip(CircleShape),
        )
    } else {
        ProviderMenuIconBox {
            Icon(
                imageVector = Icons.Rounded.Extension,
                contentDescription = null,
                tint = MaterialTheme.nuvio.colors.textMuted,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun ProviderMenuIconBox(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(PROVIDER_ICON_SIZE)
            .clip(CircleShape)
            .background(MaterialTheme.nuvio.colors.surfaceCard),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun ProviderMenuSectionHeader(title: String) {
    val tokens = MaterialTheme.nuvio
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = tokens.colors.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .semantics { heading() }
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
    )
}

/**
 * Registry health beside the dot, with the label as visible text. The dot itself is
 * decorative (no content description), so TalkBack announces the status once.
 * Ok/Unknown rows stay clean instead of showing a meaningless dot.
 */
@Composable
private fun ProviderStatusIndicator(status: CloudStreamPluginStatus) {
    val tokens = MaterialTheme.nuvio
    val (label, color) = when (status) {
        CloudStreamPluginStatus.Down ->
            stringResource(Res.string.mew_cs_picker_status_down) to tokens.colors.danger

        CloudStreamPluginStatus.Slow ->
            stringResource(Res.string.mew_cs_picker_status_slow) to tokens.colors.warning

        CloudStreamPluginStatus.BetaOnly ->
            stringResource(Res.string.mew_cs_picker_status_beta_only) to tokens.colors.info

        else -> return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.colors.textSecondary,
            maxLines = 1,
        )
    }
}
