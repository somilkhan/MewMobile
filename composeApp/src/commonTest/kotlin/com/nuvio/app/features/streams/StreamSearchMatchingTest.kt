package com.nuvio.app.features.streams

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StreamSearchMatchingTest {
    @Test
    fun cloudStreamStreamMatchesByName() {
        val group = cloudStreamGroup()
        val stream = stream(name = "Hindi 1080p", addonName = "Provider")

        assertTrue(stream.matchesStreamSearch(listOf("hindi"), group))
    }

    @Test
    fun streamMatchesByAddonName() {
        val stream = stream(addonName = "ProviderX")

        assertTrue(stream.matchesStreamSearch(listOf("providerx"), group(addonName = "Repo")))
    }

    @Test
    fun streamMatchesByBadgeName() {
        val stream = stream(badges = listOf(StreamBadge(name = "1080p")))

        assertTrue(stream.matchesStreamSearch(listOf("1080p"), group()))
    }

    @Test
    fun blankNameFallsBackToStreamLabel() {
        val stream = stream(name = "   ", addonName = "ProviderX", addonId = "addon:x")

        assertEquals("Stream", stream.streamLabel)
        assertTrue(stream.matchesStreamSearch(listOf("stream"), group(addonName = "Repo")))
    }

    @Test
    fun cloudStreamGroupMatchesByGroupName() {
        val group = cloudStreamGroup(addonName = "MyRepository")
        val stream = stream(name = "Title", addonName = "Provider")

        assertTrue(stream.matchesStreamSearch(listOf("myrepository"), group))
        // The group name is not a stream field on its own.
        assertFalse(stream.matchesStreamSearch(listOf("myrepository"), group(addonName = "Other")))
    }

    @Test
    fun cloudStreamGroupsExposeCloudStreamAndCs3Tokens() {
        val stream = stream(name = "Title", addonName = "Provider")

        assertTrue(stream.matchesStreamSearch(listOf("cloudstream"), cloudStreamGroup()))
        assertTrue(stream.matchesStreamSearch(listOf("cs3"), cloudStreamGroup()))
        assertFalse(stream.matchesStreamSearch(listOf("cs3"), group(addonId = "addon:plain")))
    }

    @Test
    fun multipleTermsMustAllMatch() {
        val stream = stream(name = "Hindi 1080p", addonName = "Provider")

        assertTrue(stream.matchesStreamSearch(listOf("hindi", "1080p"), group()))
        assertFalse(stream.matchesStreamSearch(listOf("hindi", "720p"), group()))
    }

    @Test
    fun matchingIgnoresCaseAndExtraSpaces() {
        val stream = stream(name = "Hindi Movie", addonName = "Provider")

        assertEquals(listOf("hindi", "movie"), streamSearchTerms("  HINDI   Movie  ", enabled = true))
        assertTrue(stream.matchesStreamSearch(streamSearchTerms("  HINDI   Movie  ", enabled = true), group()))
        assertTrue(streamSearchTerms("hindi", enabled = false).isEmpty())
    }

    @Test
    fun selectedFilterWithMatchesOnlyOutsideIsEmptyBecauseOfSearch() {
        val cloudStream = stream(name = "Alpha", addonId = "cloudstream:a")
        val addon = stream(name = "Beta", addonName = "OtherAddon", addonId = "addon:b")
        val state = StreamsUiState(
            groups = listOf(
                AddonStreamGroup(addonName = "CS Provider", addonId = "cloudstream:a", streams = listOf(cloudStream)),
                AddonStreamGroup(addonName = "OtherAddon", addonId = "addon:b", streams = listOf(addon)),
            ),
            selectedFilter = "cloudstream:a",
        )

        val result = streamSearchResult(state, query = "beta", enabled = true)

        assertTrue(result.isEmptyBecauseOfSearch)
        // Every group is preserved (empty ones included) so filter rows and headers stay stable.
        assertEquals(listOf("CS Provider", "OtherAddon"), result.uiState.groups.map { it.addonName })
        assertTrue(result.uiState.groups.first { it.addonId == "cloudstream:a" }.streams.isEmpty())
        assertEquals(listOf(addon), result.uiState.groups.first { it.addonId == "addon:b" }.streams)
    }

    @Test
    fun unfilteredSearchKeepsGroupsAndDoesNotReportEmpty() {
        val state = StreamsUiState(
            groups = listOf(
                AddonStreamGroup(
                    addonName = "CS Provider",
                    addonId = "cloudstream:a",
                    streams = listOf(stream(name = "Alpha", addonId = "cloudstream:a")),
                ),
                AddonStreamGroup(
                    addonName = "OtherAddon",
                    addonId = "addon:b",
                    streams = listOf(stream(name = "Beta", addonName = "OtherAddon", addonId = "addon:b")),
                ),
            ),
            selectedFilter = null,
        )

        val result = streamSearchResult(state, query = "beta", enabled = true)

        assertFalse(result.isEmptyBecauseOfSearch)
        assertEquals(2, result.uiState.groups.size)
    }

    private fun stream(
        name: String? = null,
        addonName: String = "Provider",
        addonId: String = "addon:provider",
        badges: List<StreamBadge> = emptyList(),
    ): StreamItem = StreamItem(
        name = name,
        addonName = addonName,
        addonId = addonId,
        badges = badges,
    )

    private fun group(
        addonName: String = "Provider",
        addonId: String = "addon:provider",
    ): AddonStreamGroup = AddonStreamGroup(addonName = addonName, addonId = addonId, streams = emptyList())

    private fun cloudStreamGroup(addonName: String = "CS Provider"): AddonStreamGroup =
        group(addonName = addonName, addonId = "cloudstream:provider")
}
