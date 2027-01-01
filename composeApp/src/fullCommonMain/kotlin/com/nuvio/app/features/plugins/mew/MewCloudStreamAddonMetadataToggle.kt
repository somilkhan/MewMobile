package com.nuvio.app.features.plugins

// Mew: "Use add-on metadata for CloudStream titles" settings row (PR #108). Kept out of the
// upstream CloudStreamSettingsSection.kt, which only carries a `// Mew hook` item line.

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.details.MewCloudStreamAddonMetadataSettings
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubCard
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubCopy
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubHorizontalPadding
import com.nuvio.app.features.plugins.cloudstream.ui.cloudStreamSwitchColors

internal const val CLOUDSTREAM_ADDON_METADATA_TOGGLE_KEY = "cs_hub_addon_metadata"
internal const val CLOUDSTREAM_ADDON_METADATA_TOGGLE_TAG = "cloudstream_addon_metadata_toggle"

/** Mew: opt-in add-on metadata for CloudStream titles (default OFF, persisted). */
@Composable
internal fun CloudStreamAddonMetadataToggle(copy: CloudStreamHubCopy) {
    val enabled by remember {
        MewCloudStreamAddonMetadataSettings.ensureLoaded()
        MewCloudStreamAddonMetadataSettings.enabled
    }.collectAsStateWithLifecycle()
    CloudStreamHubCard(modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding)) {
        CloudStreamAddonMetadataToggleRow(
            title = copy.addonMetadataTitle,
            description = copy.addonMetadataDescription,
            checked = enabled,
            onCheckedChange = MewCloudStreamAddonMetadataSettings::setEnabled,
        )
    }
}

/**
 * Whole row is one Switch-role toggle (same pattern as MewTrackingProviderCards): tapping the
 * title, description or switch flips it, TalkBack reads one "title, description, switch, on/off"
 * node, and the touch target is at least 48dp. The Switch itself is display-only.
 */
@Composable
internal fun CloudStreamAddonMetadataToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .testTag(CLOUDSTREAM_ADDON_METADATA_TOGGLE_TAG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.nuvio.colors.textSecondary,
            )
        }
        Switch(
            colors = cloudStreamSwitchColors(),
            checked = checked,
            onCheckedChange = null,
        )
    }
}
