package com.nuvio.app.features.cloudstream

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CloudStreamSearchRouteIndexTest {
    @Test
    fun `requires an exact normalized title`() {
        val provider = "https://example.com/repo.json#Exact"
        CloudStreamSearchRouteIndex.remember(
            providerId = provider,
            query = "dune",
            items = listOf(
                item(provider, data = "exact", name = "Dune", year = 2021),
                item(provider, data = "sequel", name = "Dune Part Two", year = 2024),
            ),
        )

        assertEquals(
            listOf("exact"),
            CloudStreamSearchRouteIndex.find(provider, listOf("Dune"), "movie", year = 2021)
                .map(CloudStreamSearchItem::data),
        )
        // A prefix is a different title, not a route for the requested one.
        assertTrue(
            CloudStreamSearchRouteIndex.find(provider, listOf("Dun"), "movie", year = null).isEmpty(),
        )
    }

    @Test
    fun `honors the requested type`() {
        val provider = "https://example.com/repo.json#Typed"
        CloudStreamSearchRouteIndex.remember(
            providerId = provider,
            query = "same",
            items = listOf(
                item(provider, data = "movie", name = "Same", type = CloudStreamTvType.Movie),
                item(provider, data = "series", name = "Same", type = CloudStreamTvType.TvSeries),
            ),
        )

        assertEquals(
            listOf("series"),
            CloudStreamSearchRouteIndex.find(provider, listOf("Same"), "series", year = null)
                .map(CloudStreamSearchItem::data),
        )
        assertEquals(
            listOf("movie"),
            CloudStreamSearchRouteIndex.find(provider, listOf("Same"), "movie", year = null)
                .map(CloudStreamSearchItem::data),
        )
    }

    @Test
    fun `rejects an entry without a year when a year is requested`() {
        val provider = "https://example.com/repo.json#Yearless"
        CloudStreamSearchRouteIndex.remember(
            providerId = provider,
            query = "show",
            items = listOf(
                item(provider, data = "no-year", name = "Show", type = CloudStreamTvType.TvSeries),
            ),
        )

        assertTrue(
            CloudStreamSearchRouteIndex.find(provider, listOf("Show"), "series", year = 2024).isEmpty(),
        )
        assertEquals(
            listOf("no-year"),
            CloudStreamSearchRouteIndex.find(provider, listOf("Show"), "series", year = null)
                .map(CloudStreamSearchItem::data),
        )
    }

    @Test
    fun `uses a year written in the title when the field is empty`() {
        val provider = "https://example.com/repo.json#TitleYear"
        CloudStreamSearchRouteIndex.remember(
            providerId = provider,
            query = "show",
            items = listOf(
                item(provider, data = "title-year", name = "Show (2024)", type = CloudStreamTvType.TvSeries),
            ),
        )

        assertEquals(
            listOf("title-year"),
            CloudStreamSearchRouteIndex.find(provider, listOf("Show"), "series", year = 2024)
                .map(CloudStreamSearchItem::data),
        )
        assertTrue(
            CloudStreamSearchRouteIndex.find(provider, listOf("Show"), "series", year = 2023).isEmpty(),
        )
    }

    private fun item(
        providerId: String,
        data: String,
        name: String,
        type: CloudStreamTvType = CloudStreamTvType.Movie,
        year: Int? = null,
    ): CloudStreamSearchItem = CloudStreamSearchItem(
        providerId = providerId,
        data = data,
        name = name,
        type = type,
        year = year,
    )
}
