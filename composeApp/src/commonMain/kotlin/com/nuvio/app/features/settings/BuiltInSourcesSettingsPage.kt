package com.nuvio.app.features.settings

// Mew: Settings > Content > Built-in sources. One master switch, then one card per
// bundled source with its own switch, order buttons, a Test button and its last health.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.NuvioActionLabel
import com.nuvio.app.core.ui.NuvioIconActionButton
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.builtinsources.BuiltInSource
import com.nuvio.app.features.builtinsources.BuiltInSourceHealth
import com.nuvio.app.features.builtinsources.BuiltInSourceReadiness
import com.nuvio.app.features.builtinsources.BuiltInSourceStatus
import com.nuvio.app.features.builtinsources.BuiltInSourcesRepository
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.built_in_sources_about
import nuvio.composeapp.generated.resources.built_in_sources_action_move_down
import nuvio.composeapp.generated.resources.built_in_sources_action_move_up
import nuvio.composeapp.generated.resources.built_in_sources_action_test
import nuvio.composeapp.generated.resources.built_in_sources_master_description
import nuvio.composeapp.generated.resources.built_in_sources_master_title
import nuvio.composeapp.generated.resources.built_in_sources_media_movies
import nuvio.composeapp.generated.resources.built_in_sources_media_movies_series
import nuvio.composeapp.generated.resources.built_in_sources_media_series
import nuvio.composeapp.generated.resources.built_in_sources_needs_setup
import nuvio.composeapp.generated.resources.built_in_sources_section_about
import nuvio.composeapp.generated.resources.built_in_sources_section_sources
import nuvio.composeapp.generated.resources.built_in_sources_status_failed
import nuvio.composeapp.generated.resources.built_in_sources_status_no_results
import nuvio.composeapp.generated.resources.built_in_sources_status_testing
import nuvio.composeapp.generated.resources.built_in_sources_status_timed_out
import nuvio.composeapp.generated.resources.built_in_sources_status_unknown
import nuvio.composeapp.generated.resources.built_in_sources_status_working
import org.jetbrains.compose.resources.stringResource

internal fun LazyListScope.builtInSourcesSettingsContent(isTablet: Boolean) {
    item(key = "built_in_sources_master") {
        val state by remember { BuiltInSourcesRepository.uiState }.collectAsStateWithLifecycle()
        SettingsGroup(isTablet = isTablet) {
            SettingsSwitchRow(
                title = stringResource(Res.string.built_in_sources_master_title),
                description = stringResource(Res.string.built_in_sources_master_description),
                checked = state.preferences.enabled,
                isTablet = isTablet,
                onCheckedChange = BuiltInSourcesRepository::setAllEnabled,
            )
        }
    }

    item(key = "built_in_sources_list") {
        val state by remember { BuiltInSourcesRepository.uiState }.collectAsStateWithLifecycle()
        SettingsSection(title = stringResource(Res.string.built_in_sources_section_sources), isTablet = isTablet) {
            SettingsGroup(isTablet = isTablet) {
                state.sources.forEachIndexed { index, source ->
                    if (index > 0) SettingsGroupDivider(isTablet = isTablet)
                    BuiltInSourceRow(
                        source = source,
                        enabled = state.preferences.isSourceEnabled(source),
                        allEnabled = state.preferences.enabled,
                        health = state.health[source.id] ?: BuiltInSourceHealth(),
                        testing = source.id in state.testing,
                        canMoveUp = index > 0,
                        canMoveDown = index < state.sources.lastIndex,
                        isTablet = isTablet,
                    )
                }
            }
        }
    }

    item(key = "built_in_sources_about") {
        SettingsSection(title = stringResource(Res.string.built_in_sources_section_about), isTablet = isTablet) {
            SettingsGroup(isTablet = isTablet) {
                Text(
                    text = stringResource(Res.string.built_in_sources_about),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.nuvio.colors.textMuted,
                    modifier = Modifier.padding(horizontal = if (isTablet) 20.dp else 16.dp, vertical = 14.dp),
                )
            }
        }
    }
}

@Composable
private fun BuiltInSourceRow(
    source: BuiltInSource,
    enabled: Boolean,
    allEnabled: Boolean,
    health: BuiltInSourceHealth,
    testing: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isTablet: Boolean,
) {
    val tokens = MaterialTheme.nuvio
    val scope = rememberCoroutineScope()
    val mediaLabel = stringResource(
        when {
            "movie" in source.mediaTypes && "series" in source.mediaTypes -> Res.string.built_in_sources_media_movies_series
            "series" in source.mediaTypes -> Res.string.built_in_sources_media_series
            else -> Res.string.built_in_sources_media_movies
        },
    )
    val readiness = source.readiness()
    val statusLine = when {
        readiness is BuiltInSourceReadiness.NeedsSetup -> stringResource(Res.string.built_in_sources_needs_setup, readiness.reason)
        testing -> stringResource(Res.string.built_in_sources_status_testing)
        else -> healthText(health, source)
    }
    SettingsSwitchRow(
        title = source.name,
        description = "${source.description}\n$mediaLabel · $statusLine",
        checked = enabled,
        enabled = allEnabled,
        isTablet = isTablet,
        onCheckedChange = { BuiltInSourcesRepository.setSourceEnabled(source.id, it) },
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (isTablet) 20.dp else 16.dp, end = if (isTablet) 20.dp else 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NuvioActionLabel(
            text = stringResource(Res.string.built_in_sources_action_test),
            onClick = if (testing || readiness != BuiltInSourceReadiness.Ready) null else {
                { scope.launch { BuiltInSourcesRepository.test(source.id) } }
            },
        )
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
            if (canMoveUp) {
                NuvioIconActionButton(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(Res.string.built_in_sources_action_move_up),
                    tint = tokens.colors.textPrimary,
                    onClick = { BuiltInSourcesRepository.move(source.id, -1) },
                )
            }
            if (canMoveDown) {
                NuvioIconActionButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(Res.string.built_in_sources_action_move_down),
                    tint = tokens.colors.textPrimary,
                    onClick = { BuiltInSourcesRepository.move(source.id, 1) },
                )
            }
        }
    }
}

@Composable
private fun healthText(health: BuiltInSourceHealth, source: BuiltInSource): String = when (health.status) {
    BuiltInSourceStatus.Unknown -> stringResource(Res.string.built_in_sources_status_unknown)
    BuiltInSourceStatus.Working -> stringResource(
        Res.string.built_in_sources_status_working,
        health.resultCount,
        health.durationMs.toInt(),
    )
    BuiltInSourceStatus.NoResults -> stringResource(Res.string.built_in_sources_status_no_results)
    BuiltInSourceStatus.Failed -> stringResource(Res.string.built_in_sources_status_failed, health.error.orEmpty())
    BuiltInSourceStatus.TimedOut -> stringResource(
        Res.string.built_in_sources_status_timed_out,
        (source.timeoutMs / 1000).toInt(),
    )
}
