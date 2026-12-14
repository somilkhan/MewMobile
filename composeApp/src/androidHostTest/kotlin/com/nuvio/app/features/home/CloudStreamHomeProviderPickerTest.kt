package com.nuvio.app.features.home

import android.app.Application
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.nuvio.app.core.ui.NuvioTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w390dp-h844dp")
class CloudStreamHomeProviderPickerTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun pickerExposesButtonRoleStateAndContentDescription() {
        compose.setContent {
            NuvioTheme {
                CloudStreamHomeProviderPicker(
                    runnableCloudStreamProviders = emptyList(),
                    selectedCloudStreamProviderId = null,
                    cloudStreamProviderMenuExpanded = false,
                    onCloudStreamProviderMenuExpandedChange = {},
                )
            }
        }

        compose.onNodeWithText("CS3 · All extensions").assertIsDisplayed()
        compose.onNodeWithTag(CLOUDSTREAM_PROVIDER_PICKER_TAG)
            .assertHasClickAction()
            .assertContentDescriptionEquals("CS3 extensions: All extensions")
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    CLOUDSTREAM_ALL_EXTENSIONS_LABEL,
                ),
            )
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Role))
    }
}
