package com.nuvio.app.features.streams

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
            isEpisode = false,
        )

        assertEquals("selected", result.best?.stream?.addonId)
        assertEquals(listOf("selected"), result.listState.filteredGroups.map { it.addonId })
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
            isEpisode = false,
        )

        assertNull(result.best)
    }
}
