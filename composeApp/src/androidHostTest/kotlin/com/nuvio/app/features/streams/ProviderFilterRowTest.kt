package com.nuvio.app.features.streams

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.features.player.PlayerProviderFilterRow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w900dp-h600dp-land")
class ProviderFilterRowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun overflowHintAppearsWhenTheChipRowCanScroll() {
        val groups = List(6) { index ->
            AddonStreamGroup("Provider $index", "provider-$index", emptyList(), isLoading = true)
        }
        compose.setContent {
            NuvioTheme {
                Box(Modifier.width(180.dp)) {
                    ProviderFilterRow(
                        groups = groups,
                        selectedFilter = null,
                        onFilterSelected = {},
                    )
                }
            }
        }

        compose.onNodeWithContentDescription("More sources").assertIsDisplayed()
    }

    @Test
    fun manualSelectionTracksProviderResults() {
        verifyProviderResults(inPlayer = false)
    }

    @Test
    fun playerSelectionTracksProviderResults() {
        verifyProviderResults(inPlayer = true)
    }

    private fun verifyProviderResults(inPlayer: Boolean) {
        val stream = StreamItem(url = "https://example.com/video.mp4", addonName = "Ready", addonId = "ready")
        val ready = AddonStreamGroup("Ready", "ready", listOf(stream))
        val pending = AddonStreamGroup("Pending", "pending", emptyList(), isLoading = true)
        val state = mutableStateOf(
            StreamsUiState(
                groups = listOf(
                    ready,
                    AddonStreamGroup("Empty", "empty", emptyList()),
                    AddonStreamGroup("Failed", "failed", emptyList(), error = "Unavailable"),
                    pending,
                ),
                isAnyLoading = true,
            ),
        )
        var refreshes = 0
        compose.setContent {
            NuvioTheme {
                val onFilterSelected: (String?) -> Unit = { state.value = state.value.copy(selectedFilter = it) }
                if (inPlayer) {
                    PlayerProviderFilterRow(state.value, onFilterSelected)
                } else {
                    ProviderFilterRow(
                        groups = state.value.groups,
                        selectedFilter = state.value.selectedFilter,
                        onFilterSelected = onFilterSelected,
                        onRefresh = { refreshes++ },
                    )
                }
            }
        }

        compose.onNodeWithText("Ready").assertIsDisplayed()
        compose.onNodeWithText("Empty").assertDoesNotExist()
        // Failed groups are kept so their chip can be selected (the error row is then
        // rendered by StreamsScreen for an empty group with an error message).
        compose.onNodeWithText("Failed").assertIsDisplayed()
        compose.onNodeWithText("Pending").performClick()
        compose.runOnIdle {
            assertEquals("pending", state.value.selectedFilter)
            state.value = state.value.copy(
                groups = listOf(ready, pending.copy(streams = listOf(stream.copy(addonId = "pending")), isLoading = false)),
                isAnyLoading = false,
            )
        }
        compose.onNodeWithText("Pending").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals("pending", state.value.selectedFilter)
            state.value = state.value.copy(groups = listOf(ready, pending), isAnyLoading = true)
        }
        compose.onNodeWithText("Pending").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals("pending", state.value.selectedFilter)
            state.value = state.value.copy(groups = listOf(ready, pending.copy(isLoading = false)), isAnyLoading = false)
        }
        compose.onNodeWithText("Pending").assertDoesNotExist()
        compose.runOnIdle { assertNull(state.value.selectedFilter) }
        compose.onNodeWithText("Ready").performClick()
        compose.runOnIdle {
            assertEquals("ready", state.value.selectedFilter)
            state.value = state.value.copy(groups = emptyList())
        }
        compose.onNodeWithText("Ready").assertDoesNotExist()
        compose.runOnIdle { assertNull(state.value.selectedFilter) }
        if (!inPlayer) {
            compose.onNodeWithContentDescription("Refresh streams").performClick()
            compose.runOnIdle { assertEquals(1, refreshes) }
        }

        // An error-only provider stays selectable: the auto-reset effect must not clear a
        // selection whose group has an error but no streams.
        compose.runOnIdle {
            state.value = state.value.copy(
                groups = listOf(AddonStreamGroup("Failed", "failed", emptyList(), error = "Unavailable")),
                selectedFilter = null,
                isAnyLoading = false,
            )
        }
        compose.onNodeWithText("Failed").performClick()
        compose.onNodeWithText("Failed").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals("failed", state.value.selectedFilter)
            // The selected group keeps its error so the list shows the error row instead
            // of a silently empty list.
            val selectedGroups = state.value.filteredGroups
            assertEquals(listOf("failed"), selectedGroups.map { it.addonId })
            assertEquals("Unavailable", selectedGroups.single().error)
        }
    }
}
