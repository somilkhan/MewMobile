package com.nuvio.app.features.home

// Mew: CloudStream Home floating action button. Opens the "Browse source" sheet
// (CloudStreamHomeSourceSheet), which switches the Home source in one tap and
// reaches install/manage. Kept out of the upstream HomeScreen.kt (same package) to
// keep luq merges conflict-free. See MEW_INTEGRATION.md.

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubCopy
import com.nuvio.app.features.settings.ThemeSettingsRepository

/** Hub copy for the app language; shared by the FAB and its sheet. */
@Composable
internal fun rememberCloudStreamHomeCopy(): CloudStreamHubCopy {
    val language by remember {
        ThemeSettingsRepository.ensureLoaded()
        ThemeSettingsRepository.selectedAppLanguage
    }.collectAsState()
    return remember(language) { CloudStreamHubCopy.forLanguage(language) }
}

internal const val CLOUDSTREAM_PROVIDER_PICKER_TAG = "cloudstream_provider_picker"

/** FAB height; HomeScreen reserves the same footprint at the end of its list. */
internal val CLOUDSTREAM_PROVIDER_PILL_HEIGHT = 56.dp

/**
 * Extended FAB showing the active Home source. It collapses to an icon (never
 * disappears) while Home scrolls down, so the 56dp touch target stays reachable.
 */
@Composable
internal fun CloudStreamHomeFab(
    selectionLabel: String,
    isAllExtensions: Boolean,
    hasSources: Boolean,
    expanded: Boolean,
    isLoading: Boolean,
    updateCount: Int,
    onClick: () -> Unit,
    copy: CloudStreamHubCopy,
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.nuvio
    val label = if (isAllExtensions) copy.allExtensions else selectionLabel
    val description = if (hasSources) copy.fabContentDescription(label) else copy.fabSetupContentDescription
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = CLOUDSTREAM_PROVIDER_PILL_HEIGHT)
            .widthIn(min = CLOUDSTREAM_PROVIDER_PILL_HEIGHT)
            .testTag(CLOUDSTREAM_PROVIDER_PICKER_TAG)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick(label = copy.fabClickLabel) {
                    onClick()
                    true
                }
            },
        shape = CircleShape,
        color = tokens.colors.accent,
        contentColor = tokens.colors.onAccent,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.heightIn(min = CLOUDSTREAM_PROVIDER_PILL_HEIGHT))
            BadgedBox(
                badge = {
                    if (updateCount > 0) Badge(containerColor = tokens.colors.warning)
                },
            ) {
                when {
                    isLoading -> CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = tokens.colors.onAccent,
                    )
                    hasSources -> Icon(Icons.Rounded.Extension, contentDescription = null, modifier = Modifier.size(24.dp))
                    else -> Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(24.dp))
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(10.dp))
                    if (hasSources) {
                        Column(modifier = Modifier.widthIn(max = 200.dp)) {
                            Text(
                                text = copy.fabCaption,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.colors.onAccent.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Text(
                            text = copy.fabSetup,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
