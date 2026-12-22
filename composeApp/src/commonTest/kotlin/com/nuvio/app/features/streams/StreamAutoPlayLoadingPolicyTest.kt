package com.nuvio.app.features.streams

import com.nuvio.app.features.player.PlayerSettingsUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StreamAutoPlayLoadingPolicyTest {

    private val autoPlaySettings = PlayerSettingsUiState(streamAutoPlayMode = StreamAutoPlayMode.FIRST_STREAM)

    @Test
    fun `autoplay shows loading before the stream request starts`() {
        assertTrue(StreamsUiState().shouldShowAutoPlayLoading("new", autoPlaySettings, false))
        assertTrue(
            StreamsUiState(requestToken = "new")
                .shouldShowAutoPlayLoading("new", autoPlaySettings, false),
        )
    }

    @Test
    fun `previous request cannot hide a new autoplay loading screen`() {
        val previous = StreamsUiState(requestToken = "old", autoPlayDecided = true)
        assertTrue(previous.shouldShowAutoPlayLoading("new", autoPlaySettings, false))
    }

    @Test
    fun `manual selection and invalid regex do not start autoplay loading`() {
        val initial = StreamsUiState()
        assertFalse(initial.shouldShowAutoPlayLoading("new", autoPlaySettings, true))
        assertFalse(initial.shouldShowAutoPlayLoading("new", PlayerSettingsUiState(), false))
        assertFalse(initial.shouldShowAutoPlayLoading(
            "new",
            PlayerSettingsUiState(streamAutoPlayMode = StreamAutoPlayMode.REGEX_MATCH, streamAutoPlayRegex = "["),
            false,
        ))
    }

    @Test
    fun `settled autoplay fallback reveals the stream picker`() {
        val loading = StreamsUiState(
            requestToken = "new",
            autoPlayDecided = true,
            showDirectAutoPlayOverlay = true,
        )
        assertTrue(loading.shouldShowAutoPlayLoading("new", autoPlaySettings, false))
        assertFalse(
            loading.copy(showDirectAutoPlayOverlay = false)
                .shouldShowAutoPlayLoading("new", autoPlaySettings, false),
        )
    }

    @Test
    fun `last link reuse starts with loading even in manual mode`() {
        assertTrue(
            StreamsUiState().shouldShowAutoPlayLoading(
                "new", PlayerSettingsUiState(streamReuseLastLinkEnabled = true), false,
            ),
        )
    }

    @Test
    fun `predicted autoplay loading does not rotate before the request starts`() {
        val state = StreamsUiState()
        val settings = listOf(
            autoPlaySettings,
            PlayerSettingsUiState(streamReuseLastLinkEnabled = true),
            PlayerSettingsUiState(streamAutoPlayReuseBingeGroup = true),
        )

        settings.forEach { playerSettings ->
            assertTrue(state.shouldShowAutoPlayLoading("new", playerSettings, false))
            assertFalse(state.shouldUseLandscapeAutoPlayLoading("new", playerSettings, false))
        }
    }

    @Test
    fun `confirmed autoplay loading rotates only for the current automatic request`() {
        val state = StreamsUiState(
            requestToken = "new",
            autoPlayDecided = true,
            isDirectAutoPlayFlow = true,
            showDirectAutoPlayOverlay = true,
        )

        assertTrue(state.shouldUseLandscapeAutoPlayLoading("new", autoPlaySettings, false))
        assertFalse(state.shouldUseLandscapeAutoPlayLoading("other", autoPlaySettings, false))
        assertFalse(state.shouldUseLandscapeAutoPlayLoading("new", autoPlaySettings, true))
        assertFalse(state.copy(autoPlayDecided = false).shouldUseLandscapeAutoPlayLoading("new", autoPlaySettings, false))
        assertFalse(state.copy(showDirectAutoPlayOverlay = false).shouldUseLandscapeAutoPlayLoading("new", autoPlaySettings, false))
    }

    @Test
    fun `manual binge group reuse waits for playback before rotating`() {
        val settings = PlayerSettingsUiState(streamAutoPlayReuseBingeGroup = true)
        val state = StreamsUiState(
            requestToken = "new",
            autoPlayDecided = true,
            isDirectAutoPlayFlow = true,
            showDirectAutoPlayOverlay = true,
        )

        assertTrue(state.shouldShowAutoPlayLoading("new", settings, false))
        assertFalse(state.shouldUseLandscapeAutoPlayLoading("new", settings, false))
        val stream = StreamItem(url = "https://example.com/episode.mp4", addonName = "Test", addonId = "test")
        assertFalse(
            state.copy(autoPlayStream = stream)
                .shouldUseLandscapeAutoPlayLoading("new", settings, false),
        )
    }

    @Test
    fun `stream picker and external preparation overlays do not rotate`() {
        val state = StreamsUiState(requestToken = "new", autoPlayDecided = true)

        assertFalse(state.shouldUseLandscapeAutoPlayLoading("new", autoPlaySettings, false))
        assertFalse(state.shouldUseLandscapeAutoPlayLoading("new", autoPlaySettings, true))
        assertFalse(
            state.copy(showDirectAutoPlayOverlay = true)
                .shouldUseLandscapeAutoPlayLoading("new", autoPlaySettings, false),
        )
    }

    @Test
    fun `installed addons are loaded while plugins are still loading`() {
        val groups = listOf(
            group(addonId = "addon:torrentio", isLoading = false),
            group(addonId = "plugin:comet", isLoading = true),
        )

        assertTrue(
            groups.areAutoPlaySourcesLoaded(
                source = StreamAutoPlaySource.INSTALLED_ADDONS_ONLY,
                installedAddonIds = setOf("addon:torrentio"),
            ),
        )
    }

    @Test
    fun `installed addons remain loading until every addon finishes`() {
        val groups = listOf(
            group(addonId = "addon:torrentio", isLoading = false),
            group(addonId = "addon:comet", isLoading = true),
            group(addonId = "plugin:mediafusion", isLoading = false),
        )

        assertFalse(
            groups.areAutoPlaySourcesLoaded(
                source = StreamAutoPlaySource.INSTALLED_ADDONS_ONLY,
                installedAddonIds = setOf("addon:torrentio", "addon:comet"),
            ),
        )
    }

    @Test
    fun `enabled plugins are loaded while addons are still loading`() {
        val groups = listOf(
            group(addonId = "addon:torrentio", isLoading = true),
            group(addonId = "plugin:comet", isLoading = false),
        )

        assertTrue(
            groups.areAutoPlaySourcesLoaded(
                source = StreamAutoPlaySource.ENABLED_PLUGINS_ONLY,
                installedAddonIds = setOf("addon:torrentio"),
            ),
        )
    }

    @Test
    fun `all sources wait for addons and plugins`() {
        val groups = listOf(
            group(addonId = "addon:torrentio", isLoading = false),
            group(addonId = "plugin:comet", isLoading = true),
        )

        assertFalse(
            groups.areAutoPlaySourcesLoaded(
                source = StreamAutoPlaySource.ALL_SOURCES,
                installedAddonIds = setOf("addon:torrentio"),
            ),
        )
    }

    @Test
    fun `one settled cloudstream group releases autoplay`() {
        val groups = listOf(
            group(addonId = "addon:torrentio", isLoading = false),
            group(addonId = "cloudstream:provider-a", isLoading = false, streamCount = 2),
            group(addonId = "cloudstream:provider-b", isLoading = true),
        )

        assertTrue(
            groups.areAutoPlaySourcesLoaded(
                source = StreamAutoPlaySource.ALL_SOURCES,
                installedAddonIds = setOf("addon:torrentio"),
                cloudStreamSettled = groups.hasSettledCloudStreamGroup(),
            ),
        )
        // Nothing settled yet: the remaining CS groups still count as loading.
        assertFalse(
            groups.areAutoPlaySourcesLoaded(
                source = StreamAutoPlaySource.ALL_SOURCES,
                installedAddonIds = setOf("addon:torrentio"),
                cloudStreamSettled = false,
            ),
        )
    }

    @Test
    fun `a settled CS group does not release non-CS plugin work`() {
        val groups = listOf(
            group(addonId = "cloudstream:provider-a", isLoading = false, streamCount = 1),
            group(addonId = "plugin:comet", isLoading = true),
        )

        assertFalse(
            groups.areAutoPlaySourcesLoaded(
                source = StreamAutoPlaySource.ENABLED_PLUGINS_ONLY,
                installedAddonIds = emptySet(),
                cloudStreamSettled = groups.hasSettledCloudStreamGroup(),
            ),
        )
    }

    @Test
    fun `settled CS group needs streams and a finished load`() {
        assertTrue(
            listOf(group(addonId = "cloudstream:a", isLoading = false, streamCount = 1))
                .hasSettledCloudStreamGroup(),
        )
        assertFalse(
            listOf(group(addonId = "cloudstream:a", isLoading = true, streamCount = 1))
                .hasSettledCloudStreamGroup(),
        )
        assertFalse(
            listOf(group(addonId = "cloudstream:a", isLoading = false))
                .hasSettledCloudStreamGroup(),
        )
        assertFalse(
            listOf(group(addonId = "addon:torrentio", isLoading = false, streamCount = 3))
                .hasSettledCloudStreamGroup(),
        )
    }

    @Test
    fun `a CS direct flow waits at least ten seconds before the timeout fallback`() {
        assertEquals(10_000L, autoPlayWaitMs(timeoutSeconds = 3, cloudStreamDirect = true))
        assertEquals(10_000L, autoPlayWaitMs(timeoutSeconds = 0, cloudStreamDirect = true))
        assertEquals(20_000L, autoPlayWaitMs(timeoutSeconds = 20, cloudStreamDirect = true))
        // Non-CS flows keep the configured delay (0 stays instant).
        assertEquals(3_000L, autoPlayWaitMs(timeoutSeconds = 3, cloudStreamDirect = false))
        assertEquals(0L, autoPlayWaitMs(timeoutSeconds = 0, cloudStreamDirect = false))
    }

    @Test
    fun `autoplay is abandoned only when nothing can produce a stream`() {
        val loading = listOf(group(addonId = "addon:a", isLoading = true))
        val finishedEmpty = listOf(group(addonId = "addon:a", isLoading = false))
        val withStream = listOf(group(addonId = "addon:a", isLoading = true, streamCount = 1))

        assertFalse(shouldAbandonAutoPlay(loading, timeoutElapsed = false))
        assertTrue(shouldAbandonAutoPlay(loading, timeoutElapsed = true))
        assertTrue(shouldAbandonAutoPlay(finishedEmpty, timeoutElapsed = false))
        assertFalse(shouldAbandonAutoPlay(withStream, timeoutElapsed = true))
    }

    private fun group(
        addonId: String,
        isLoading: Boolean,
        streamCount: Int = 0,
    ): AddonStreamGroup =
        AddonStreamGroup(
            addonName = addonId,
            addonId = addonId,
            streams = List(streamCount) { index ->
                StreamItem(
                    url = "https://example.com/$addonId/$index.mp4",
                    addonName = addonId,
                    addonId = addonId,
                )
            },
            isLoading = isLoading,
        )
}
