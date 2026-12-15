package com.nuvio.app.features.home

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.features.cloudstream.CloudStreamCompatibility
import com.nuvio.app.features.cloudstream.CloudStreamPlatformSupport
import com.nuvio.app.features.cloudstream.CloudStreamPluginId
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPluginMetadata
import com.nuvio.app.features.cloudstream.CloudStreamPluginStatus
import com.nuvio.app.features.cloudstream.CloudStreamRuntimeKind
import com.nuvio.app.features.cloudstream.CloudStreamTvType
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

    @Test
    fun clickingPickerOpensMenuWithProviderRows() {
        compose.setContent {
            NuvioTheme {
                var expanded by remember { mutableStateOf(false) }
                CloudStreamHomeProviderPicker(
                    runnableCloudStreamProviders = (1..3).map { testProvider(it) },
                    selectedCloudStreamProviderId = null,
                    cloudStreamProviderMenuExpanded = expanded,
                    onCloudStreamProviderMenuExpandedChange = { expanded = it },
                )
            }
        }

        compose.onNodeWithTag(CLOUDSTREAM_PROVIDER_PICKER_TAG).performClick()

        // Regression: the menu was a LazyColumn inside DropdownMenu, which
        // Material3 measures with IntrinsicSize.Max and crashes when opened.
        compose.onNodeWithText("Provider 1").assertExists()
        compose.onNodeWithText("All extensions").assertExists()
    }

    @Test
    fun providerMenuHidesSearchForShortLists() {
        compose.setContent {
            NuvioTheme {
                CloudStreamHomeProviderPicker(
                    runnableCloudStreamProviders = (1..3).map { testProvider(it) },
                    selectedCloudStreamProviderId = null,
                    cloudStreamProviderMenuExpanded = true,
                    onCloudStreamProviderMenuExpandedChange = {},
                )
            }
        }

        compose.onNodeWithTag(CLOUDSTREAM_PROVIDER_SEARCH_TAG).assertDoesNotExist()
        compose.onNodeWithText("Provider 1").assertExists()
    }

    @Test
    fun providerMenuSearchFiltersRowsLive() {
        compose.setContent {
            NuvioTheme {
                CloudStreamHomeProviderPicker(
                    runnableCloudStreamProviders = (1..12).map { testProvider(it) },
                    selectedCloudStreamProviderId = null,
                    cloudStreamProviderMenuExpanded = true,
                    onCloudStreamProviderMenuExpandedChange = {},
                )
            }
        }

        compose.onNodeWithTag(CLOUDSTREAM_PROVIDER_SEARCH_TAG)
            .assertExists()
            .performTextInput("provider 12")

        compose.onNodeWithText("Provider 12").assertExists()
        compose.onNodeWithText("Provider 1").assertDoesNotExist()
    }

    private fun testProvider(index: Int): CloudStreamPluginItem {
        val name = "Provider $index"
        val repositoryUrl = "https://example.com/repo.json"
        return CloudStreamPluginItem(
            metadata = CloudStreamPluginMetadata(
                id = CloudStreamPluginId(repositoryUrl, internalName = name),
                repositoryManifestUrl = repositoryUrl,
                packageUrl = "$repositoryUrl/$name.cs3",
                status = CloudStreamPluginStatus.Ok,
                version = 1,
                name = name,
                internalName = name,
                authors = emptyList(),
                description = null,
                fileSize = null,
                projectUrl = null,
                language = null,
                tvTypes = listOf(CloudStreamTvType.Movie),
                rawTvTypes = listOf(CloudStreamTvType.Movie.name),
                iconUrl = null,
                apiVersion = 1,
                fileHash = null,
            ),
            compatibility = CloudStreamCompatibility(
                runtimeKind = CloudStreamRuntimeKind.PrecompiledCrossPlatformAdapter,
                platformSupport = CloudStreamPlatformSupport.AndroidAndIos,
                reason = "",
            ),
            installedVersion = 1,
            enabled = true,
            verified = true,
        )
    }
}
