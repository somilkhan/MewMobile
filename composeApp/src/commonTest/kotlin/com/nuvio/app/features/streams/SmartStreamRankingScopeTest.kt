package com.nuvio.app.features.streams

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SmartStreamRankingScopeTest {
    private val device = SmartDeviceProfile(
        screen = SmartScreenInfo(
            longSidePx = 1920,
            shortSidePx = 1080,
            hdrFormats = emptySet(),
            hevcHardware = true,
            av1Hardware = false,
            decodes4k = false,
            externalDisplay = false,
            isTablet = false,
        ),
        onWifi = true,
        memoryMb = 4096,
    )

    private fun stream(addonId: String, name: String) = StreamItem(
        name = name,
        url = "https://example.com/$addonId/video.mp4",
        addonName = addonId.uppercase(),
        addonId = addonId,
    )

    @Test
    fun bestPickStaysInsideTheSelectedGroup() {
        val selected = AddonStreamGroup("Selected", "selected", listOf(stream("selected", "Selected 1080p")))
        val other = AddonStreamGroup("Other", "other", listOf(stream("other", "Other 4K HDR")))

        val result = SmartStreamRanking.compute(
            listState = StreamsUiState(groups = listOf(other, selected), selectedFilter = "selected"),
            settings = SmartStreamSettings(),
            device = device,
            debridEnabled = false,
            runtimeSeconds = SmartStreamRanking.runtimeSeconds(isEpisode = false),
        )

        assertEquals("selected", result.best?.stream?.addonId)
        assertEquals(listOf("selected"), result.listState.filteredGroups.map { it.addonId })
    }

    @Test
    fun autoPlayRankingPinsPreferredAddonAheadOfHigherScore() {
        val preferred = stream("cloudstream:opened", "Preferred 480p")
        val other = stream("cloudstream:other", "Other 1080p HEVC WEBDL")

        val unpinned = SmartStreamRanking.rankForAutoPlay(
            streams = listOf(preferred, other),
            settings = SmartStreamSettings(),
            device = device,
            debridEnabled = false,
            runtimeSeconds = SmartStreamRanking.runtimeSeconds(isEpisode = false),
        )
        assertEquals("cloudstream:other", unpinned.ranked.first().stream.addonId)

        val pinned = SmartStreamRanking.rankForAutoPlay(
            streams = listOf(preferred, other),
            settings = SmartStreamSettings(),
            device = device,
            debridEnabled = false,
            runtimeSeconds = SmartStreamRanking.runtimeSeconds(isEpisode = false),
            preferredAddonIds = setOf("cloudstream:opened"),
        )

        assertEquals(
            listOf("cloudstream:opened", "cloudstream:other"),
            pinned.ranked.map { it.stream.addonId },
        )
        // The pin (not the score) is what put the preferred stream first.
        assertTrue(pinned.ranked[1].score > pinned.ranked[0].score)
    }

    @Test
    fun bestPickPinsGroupedProviderByProviderAddonId() {
        val preferred = stream("cloudstream:opened", "Preferred 480p")
        val other = stream("cloudstream:other", "Shared 1080p HEVC WEBDL")
        // Grouped streams carry per-provider addon ids under a
        // cloudstream-repo: group id; only the provider id can match them.
        val grouped = AddonStreamGroup(
            "Repo",
            "cloudstream-repo:abc123",
            listOf(other, preferred),
        )

        val pinned = SmartStreamRanking.compute(
            listState = StreamsUiState(
                groups = listOf(grouped),
                preferredCloudStreamGroupAddonId = "cloudstream-repo:abc123",
                preferredCloudStreamProviderAddonId = "cloudstream:opened",
            ),
            settings = SmartStreamSettings(),
            device = device,
            debridEnabled = false,
            runtimeSeconds = SmartStreamRanking.runtimeSeconds(isEpisode = false),
        )
        assertEquals("cloudstream:opened", pinned.best?.stream?.addonId)

        // Group id alone never equals a grouped stream's addon id, so without
        // the provider id the pick falls back to score.
        val unpinned = SmartStreamRanking.compute(
            listState = StreamsUiState(
                groups = listOf(grouped),
                preferredCloudStreamGroupAddonId = "cloudstream-repo:abc123",
            ),
            settings = SmartStreamSettings(),
            device = device,
            debridEnabled = false,
            runtimeSeconds = SmartStreamRanking.runtimeSeconds(isEpisode = false),
        )
        assertEquals("cloudstream:other", unpinned.best?.stream?.addonId)
    }

    @Test
    fun noBestPickWhenTheSelectedGroupHasNoStreams() {
        val empty = AddonStreamGroup("Empty", "empty", emptyList())
        val other = AddonStreamGroup("Other", "other", listOf(stream("other", "Other 4K HDR")))

        val result = SmartStreamRanking.compute(
            listState = StreamsUiState(groups = listOf(other, empty), selectedFilter = "empty"),
            settings = SmartStreamSettings(),
            device = device,
            debridEnabled = false,
            runtimeSeconds = SmartStreamRanking.runtimeSeconds(isEpisode = false),
        )

        assertNull(result.best)
    }
}
