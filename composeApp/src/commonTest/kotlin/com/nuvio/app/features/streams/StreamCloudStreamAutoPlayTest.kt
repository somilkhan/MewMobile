package com.nuvio.app.features.streams

import com.nuvio.app.features.player.PlayerSettingsUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StreamCloudStreamAutoPlayTest {
    @Test
    fun `a CS route auto-plays in manual mode when the setting is on`() {
        val manual = PlayerSettingsUiState(streamAutoPlayMode = StreamAutoPlayMode.MANUAL)

        assertTrue(StreamAutoPlayPolicy.isEffectivelyEnabled(manual, cloudStreamRoute = true))
        assertEquals(
            StreamAutoPlayMode.FIRST_STREAM,
            StreamAutoPlayPolicy.effectiveMode(manual, cloudStreamRoute = true),
        )
    }

    @Test
    fun `the setting turns CS auto-play off without touching other modes`() {
        val manual = PlayerSettingsUiState(streamAutoPlayMode = StreamAutoPlayMode.MANUAL)

        assertFalse(
            StreamAutoPlayPolicy.isEffectivelyEnabled(
                manual,
                cloudStreamRoute = true,
                cloudStreamAutoPlayEnabled = false,
            ),
        )
        assertEquals(
            StreamAutoPlayMode.MANUAL,
            StreamAutoPlayPolicy.effectiveMode(
                manual,
                cloudStreamRoute = true,
                cloudStreamAutoPlayEnabled = false,
            ),
        )
        // Non-CS playback keeps the global MANUAL default.
        assertFalse(StreamAutoPlayPolicy.isEffectivelyEnabled(manual))

        val regex = PlayerSettingsUiState(
            streamAutoPlayMode = StreamAutoPlayMode.REGEX_MATCH,
            streamAutoPlayRegex = "1080p",
        )
        assertEquals(
            StreamAutoPlayMode.REGEX_MATCH,
            StreamAutoPlayPolicy.effectiveMode(regex, cloudStreamRoute = true),
        )
    }

    @Test
    fun `CS route seeds its groups before addon groups`() {
        val addonStream = stream("addon", "https://addon.example/1.mp4")
        val csStream = stream("cloudstream:provider", "https://cs.example/1.mp4")
        val groups = listOf(
            AddonStreamGroup(addonName = "Addon", addonId = "addon:a", streams = listOf(addonStream), isLoading = false),
            AddonStreamGroup(
                addonName = "Provider",
                addonId = "cloudstream:provider",
                streams = listOf(csStream),
                isLoading = false,
            ),
        )

        assertEquals(listOf(csStream, addonStream), groups.autoPlayStreams(cloudStreamFirst = true))
        assertEquals(listOf(addonStream, csStream), groups.autoPlayStreams(cloudStreamFirst = false))
    }

    @Test
    fun `the opened provider group is seeded before other CS groups`() {
        val addonStream = stream("addon", "https://addon.example/1.mp4")
        val firstCs = stream("cloudstream:first", "https://cs.example/first.mp4")
        val openedCs = stream("cloudstream:opened", "https://cs.example/opened.mp4")
        val groups = listOf(
            AddonStreamGroup(addonName = "Addon", addonId = "addon:a", streams = listOf(addonStream), isLoading = false),
            AddonStreamGroup(
                addonName = "First",
                addonId = "cloudstream:first",
                streams = listOf(firstCs),
                isLoading = false,
            ),
            AddonStreamGroup(
                addonName = "Opened",
                addonId = "cloudstream:opened",
                streams = listOf(openedCs),
                isLoading = false,
            ),
        )

        assertEquals(
            listOf(openedCs, firstCs, addonStream),
            groups.autoPlayStreams(
                cloudStreamFirst = true,
                preferredAddonId = "cloudstream:opened",
            ),
        )
    }

    private fun stream(addonId: String, url: String): StreamItem =
        StreamItem(url = url, addonName = addonId, addonId = addonId)
}
