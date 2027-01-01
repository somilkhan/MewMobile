package com.nuvio.app.features.plugins

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h800dp")
class MewCloudStreamAddonMetadataToggleTest {
    @get:Rule
    val compose = createComposeRule()

    private val title = "Use add-on metadata for CloudStream titles"
    private val description = "Replace CloudStream details with your metadata add-ons."

    private fun show(initial: Boolean = false): () -> List<Boolean> {
        val changes = mutableListOf<Boolean>()
        compose.setContent {
            var checked by remember { mutableStateOf(initial) }
            NuvioTheme {
                CloudStreamAddonMetadataToggleRow(
                    title = title,
                    description = description,
                    checked = checked,
                    onCheckedChange = { changes += it; checked = it },
                )
            }
        }
        return { changes.toList() }
    }

    @Test
    fun tappingTitleTogglesSwitch() {
        val changes = show()
        compose.onNodeWithTag(CLOUDSTREAM_ADDON_METADATA_TOGGLE_TAG).assertIsOff()
        compose.onNodeWithText(title, useUnmergedTree = true).performClick()
        compose.onNodeWithTag(CLOUDSTREAM_ADDON_METADATA_TOGGLE_TAG).assertIsOn()
        compose.onNodeWithText(description, useUnmergedTree = true).performClick()
        compose.onNodeWithTag(CLOUDSTREAM_ADDON_METADATA_TOGGLE_TAG).assertIsOff()
        assertEquals(listOf(true, false), changes())
    }

    @Test
    fun rowIsSingleSwitchRoleNodeWithMinTouchTarget() {
        show(initial = true)
        compose.onNodeWithTag(CLOUDSTREAM_ADDON_METADATA_TOGGLE_TAG)
            .assert(isToggleable())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertIsOn()
            .assertHeightIsAtLeast(48.dp)
        // Only one toggleable node: the inner Switch is display-only, so TalkBack reads one control.
        assertEquals(1, compose.onAllNodesToggleable().size)
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesToggleable() =
        onAllNodes(isToggleable()).fetchSemanticsNodes()
}
