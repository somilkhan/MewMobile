package com.nuvio.app.features.home

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubCopy
import com.nuvio.app.features.settings.AppLanguage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Home CloudStream FAB: accessible, 56dp+, opens the sheet, collapses on scroll. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w390dp-h844dp")
class CloudStreamHomeProviderPickerTest {
    @get:Rule
    val compose = createComposeRule()

    private val copy = CloudStreamHubCopy.forLanguage(AppLanguage.ENGLISH)

    @Test
    fun fabShowsActiveSourceWithButtonSemantics() {
        compose.setContent {
            NuvioTheme {
                CloudStreamHomeFab(
                    selectionLabel = "CineStream",
                    isAllExtensions = false,
                    hasSources = true,
                    expanded = true,
                    isLoading = false,
                    updateCount = 0,
                    onClick = {},
                    copy = copy,
                )
            }
        }

        compose.onNodeWithTag(CLOUDSTREAM_PROVIDER_PICKER_TAG)
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertContentDescriptionEquals("CloudStream extensions. Home source: CineStream")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(
                SemanticsMatcher("click label") {
                    it.config[SemanticsActions.OnClick].label == copy.fabClickLabel
                },
            )
            .assertHeightIsAtLeast(56.dp)
            .assertWidthIsAtLeast(56.dp)
    }

    @Test
    fun allExtensionsSelectionUsesLocalizedAllLabel() {
        compose.setContent {
            NuvioTheme {
                CloudStreamHomeFab(
                    selectionLabel = CLOUDSTREAM_ALL_EXTENSIONS_LABEL,
                    isAllExtensions = true,
                    hasSources = true,
                    expanded = true,
                    isLoading = false,
                    updateCount = 2,
                    onClick = {},
                    copy = copy,
                )
            }
        }
        compose.onNodeWithTag(CLOUDSTREAM_PROVIDER_PICKER_TAG)
            .assertContentDescriptionEquals(copy.fabContentDescription(copy.allExtensions))
    }

    @Test
    fun withoutExtensionsFabBecomesSetupEntry() {
        compose.setContent {
            NuvioTheme {
                CloudStreamHomeFab(
                    selectionLabel = CLOUDSTREAM_ALL_EXTENSIONS_LABEL,
                    isAllExtensions = true,
                    hasSources = false,
                    expanded = true,
                    isLoading = false,
                    updateCount = 0,
                    onClick = {},
                    copy = copy,
                )
            }
        }
        compose.onNodeWithTag(CLOUDSTREAM_PROVIDER_PICKER_TAG)
            .assertContentDescriptionEquals(copy.fabSetupContentDescription)
    }

    @Test
    fun collapsedFabStaysTappableAndClickInvokesCallback() {
        var clicks by mutableIntStateOf(0)
        compose.setContent {
            NuvioTheme {
                CloudStreamHomeFab(
                    selectionLabel = "CineStream",
                    isAllExtensions = false,
                    hasSources = true,
                    expanded = false,
                    isLoading = false,
                    updateCount = 0,
                    onClick = { clicks += 1 },
                    copy = copy,
                )
            }
        }
        compose.onNodeWithTag(CLOUDSTREAM_PROVIDER_PICKER_TAG)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(56.dp)
            .assertWidthIsAtLeast(56.dp)
            .performClick()
        compose.runOnIdle { assertEquals(1, clicks) }
    }
}
