package com.nuvio.app.features.plugins.cloudstream.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.cloudstream.CloudStreamCompatibility
import com.nuvio.app.features.cloudstream.CloudStreamPlatformSupport
import com.nuvio.app.features.cloudstream.CloudStreamPluginId
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPluginMetadata
import com.nuvio.app.features.cloudstream.CloudStreamPluginStatus
import com.nuvio.app.features.cloudstream.CloudStreamRepositoryItem
import com.nuvio.app.features.cloudstream.CloudStreamRepositoryManifest
import com.nuvio.app.features.cloudstream.CloudStreamRuntimeKind
import com.nuvio.app.features.cloudstream.CloudStreamTvType
import com.nuvio.app.features.cloudstream.CloudStreamUiState
import com.nuvio.app.features.home.CLOUDSTREAM_PROVIDER_PICKER_TAG
import com.nuvio.app.features.home.CloudStreamHomeFab
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubRoute
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubTab
import com.nuvio.app.features.plugins.cloudstream.CloudStreamSort
import com.nuvio.app.features.plugins.cloudstream.buildCloudStreamHubSnapshot
import com.nuvio.app.features.settings.AppLanguage
import com.nuvio.app.features.settings.NuvioCloudStreamHomeMode
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.Test

/**
 * Renders the hub states to PNGs under composeApp/build/cloudstream-hub-screenshots
 * (uploaded by CI) for visual review. Also a smoke test that every state composes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CloudStreamHubScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val copy = CloudStreamHubCopy.forLanguage(AppLanguage.ENGLISH)
    private val repoA = "https://raw.githubusercontent.com/example/cs-repo/builds/repo.json"
    private val repoB = "https://example.org/mega/repo.json"

    private val samplePlugins = listOf(
        plugin("CineStream", repoA, types = listOf(CloudStreamTvType.Movie, CloudStreamTvType.TvSeries), language = "en"),
        plugin("AnimePahe", repoA, types = listOf(CloudStreamTvType.Anime), language = "en", enabled = false),
        plugin("Dizibox", repoA, types = listOf(CloudStreamTvType.TvSeries), language = "tr", version = 4, installedVersion = 3),
        plugin("LiveSports", repoB, types = listOf(CloudStreamTvType.Live), errorMessage = "Plugin load failed: timeout"),
        plugin("DocuHub", repoB, types = listOf(CloudStreamTvType.Documentary), installedVersion = null, enabled = false),
        plugin("KDramaHood", repoB, types = listOf(CloudStreamTvType.AsianDrama), installedVersion = null, enabled = false),
        plugin("OldFlix", repoB, types = listOf(CloudStreamTvType.Movie), status = CloudStreamPluginStatus.Down),
        // Hidden by the default NSFW filter: renders the "1 hidden by NSFW filter" note.
        plugin("AdultHub", repoB, types = listOf(CloudStreamTvType.Nsfw), installedVersion = null, enabled = false),
        plugin(
            "PackFlix",
            repoA,
            types = listOf(CloudStreamTvType.Movie),
            errorMessage = "Installed CloudStream package SHA-256 no longer matches metadata",
        ),
    )

    private val sampleState = CloudStreamUiState(
        repositories = listOf(
            repository(repoA, "Example Repo"),
            repository(repoB, "Mega Repo").copy(errorMessage = "HTTP 404 while loading plugins.json"),
        ),
        plugins = samplePlugins,
        securityWarningAccepted = true,
        isRestored = true,
    )

    @Test
    fun homeTab() = shootSheet("01_home_tab", sampleState, selected = samplePlugins.first().metadata.id.value)

    @Test
    fun extensionsTab() = shootSheet("02_extensions_tab", sampleState) { it.tab = CloudStreamHubTab.Extensions }

    @Test
    fun repositoriesTab() = shootSheet("03_repositories_tab", sampleState) { it.tab = CloudStreamHubTab.Repositories }

    @Test
    fun pluginDetail() = shootSheet("04_plugin_detail", sampleState) {
        it.routeStack.add(CloudStreamHubRoute.Plugin(samplePlugins[3].metadata.id.value))
    }

    @Test
    fun repositoryDetail() = shootSheet("05_repository_detail", sampleState) {
        it.routeStack.add(CloudStreamHubRoute.Repository(repoA))
    }

    @Test
    fun integrityFailureDetail() = shootSheet("12_integrity_failure_detail", sampleState) {
        it.routeStack.add(CloudStreamHubRoute.Plugin(samplePlugins.last().metadata.id.value))
    }

    @Test
    fun emptyOnboarding() = shootSheet("06_empty_onboarding", CloudStreamUiState(isRestored = true))

    @Test
    fun securityWarning() = shootSheet(
        "07_security_warning",
        sampleState.copy(securityWarningAccepted = false),
    ) { it.tab = CloudStreamHubTab.Extensions }

    @Test
    @Config(fontScale = 1.3f)
    fun homeTabLargeFont() = shootSheet("10_home_tab_font130", sampleState, selected = samplePlugins.first().metadata.id.value)

    @Test
    @Config(fontScale = 1.3f)
    fun extensionsTabLargeFont() = shootSheet("11_extensions_tab_font130", sampleState) { it.tab = CloudStreamHubTab.Extensions }

    @Test
    fun settingsSurface() {
        val controller = CloudStreamHubController(CloudStreamHubSurface.Settings)
        val model = model(sampleState, controller, selected = null)
        compose.setContent {
            NuvioTheme {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.nuvio.colors.background),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    cloudStreamHubItems(model, controller, CloudStreamHubRoute.Main, includeTabs = true)
                }
            }
        }
        save("08_settings_surface")
    }

    @Test
    fun fabStates() {
        compose.setContent {
            NuvioTheme {
                Box(Modifier.fillMaxSize().background(MaterialTheme.nuvio.colors.background)) {
                    CloudStreamHomeFab(
                        selectionLabel = "CineStream",
                        isAllExtensions = false,
                        hasSources = true,
                        expanded = true,
                        isLoading = false,
                        updateCount = 1,
                        onClick = {},
                        copy = copy,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                    )
                    CloudStreamHomeFab(
                        selectionLabel = "",
                        isAllExtensions = true,
                        hasSources = false,
                        expanded = true,
                        isLoading = false,
                        updateCount = 0,
                        onClick = {},
                        copy = copy,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(16.dp),
                    )
                    CloudStreamHomeFab(
                        selectionLabel = "CineStream",
                        isAllExtensions = false,
                        hasSources = true,
                        expanded = false,
                        isLoading = false,
                        updateCount = 0,
                        onClick = {},
                        copy = copy,
                        modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                    )
                }
            }
        }
        compose.onAllNodesWithTag(CLOUDSTREAM_PROVIDER_PICKER_TAG).assertCountEquals(3)
        save("09_fab_states")
    }

    private fun shootSheet(
        name: String,
        state: CloudStreamUiState,
        selected: String? = null,
        configure: (CloudStreamHubController) -> Unit = {},
    ) {
        val controller = CloudStreamHubController(CloudStreamHubSurface.HomeSheet).also(configure)
        val model = model(state, controller, selected)
        compose.setContent {
            NuvioTheme {
                Box(Modifier.fillMaxSize().background(MaterialTheme.nuvio.colors.surfacePopover)) {
                    CloudStreamHomeSourceSheetContent(
                        model = model,
                        controller = controller,
                        onClose = {},
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
        }
        save(name)
    }

    private fun model(state: CloudStreamUiState, controller: CloudStreamHubController, selected: String?) =
        CloudStreamHubModel(
            state = state,
            copy = copy,
            snapshot = buildCloudStreamHubSnapshot(
                state = state,
                filter = controller.filter,
                sort = CloudStreamSort.Recommended,
                homeCategory = null,
                homeQuery = "",
                selectedHomeProviderId = selected,
            ),
            pinnedSourceIds = emptySet(),
            homeMode = NuvioCloudStreamHomeMode.Auto,
        ).also { controller.copy = copy }

    private fun save(name: String) {
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = outputDirectory().apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun outputDirectory(): File {
        val cwd = File("").absoluteFile
        val module = generateSequence(cwd) { it.parentFile }
            .firstOrNull { it.name == "composeApp" || it.resolve("composeApp").isDirectory }
            ?.let { if (it.name == "composeApp") it else it.resolve("composeApp") }
            ?: cwd
        return module.resolve("build/cloudstream-hub-screenshots")
    }

    private fun repository(url: String, name: String) = CloudStreamRepositoryItem(
        manifest = CloudStreamRepositoryManifest(
            sourceUrl = url,
            name = name,
            description = "Community CloudStream extensions",
            iconUrl = null,
            manifestVersion = 1,
            pluginListUrls = emptyList(),
        ),
    )

    private fun plugin(
        name: String,
        repositoryUrl: String,
        types: List<CloudStreamTvType>,
        language: String? = null,
        version: Int = 1,
        installedVersion: Int? = 1,
        enabled: Boolean = true,
        errorMessage: String? = null,
        status: CloudStreamPluginStatus = CloudStreamPluginStatus.Ok,
    ) = CloudStreamPluginItem(
        metadata = CloudStreamPluginMetadata(
            id = CloudStreamPluginId(repositoryUrl, internalName = name),
            repositoryManifestUrl = repositoryUrl,
            packageUrl = "$repositoryUrl/$name.cs3",
            status = status,
            version = version,
            name = name,
            internalName = name,
            authors = listOf("example"),
            description = "$name provider for CloudStream.",
            fileSize = 245_000,
            projectUrl = null,
            language = language,
            tvTypes = types,
            rawTvTypes = types.map { it.name },
            iconUrl = null,
            apiVersion = 1,
            fileHash = null,
        ),
        compatibility = CloudStreamCompatibility(
            runtimeKind = CloudStreamRuntimeKind.PrecompiledCrossPlatformAdapter,
            platformSupport = CloudStreamPlatformSupport.AndroidAndIos,
            reason = "",
        ),
        installedVersion = installedVersion,
        enabled = enabled,
        verified = true,
        errorMessage = errorMessage,
    )
}
