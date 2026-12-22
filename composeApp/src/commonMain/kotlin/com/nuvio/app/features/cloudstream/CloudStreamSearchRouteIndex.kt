package com.nuvio.app.features.cloudstream

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Keeps the exact provider routes returned by CloudStream search endpoints.
 *
 * A normal Nuvio poster only has external metadata, while a CloudStream search card
 * already contains the provider-specific URL required by MainAPI.load. Remembering
 * that URL makes both entry paths resolve through the same CloudStream contract.
 */
internal object CloudStreamSearchRouteIndex {
    private data class Entry(
        val providerId: String,
        val query: String,
        val item: CloudStreamSearchItem,
    )

    private val entries = MutableStateFlow<List<Entry>>(emptyList())

    fun remember(
        providerId: String,
        query: String,
        items: List<CloudStreamSearchItem>,
    ) {
        if (items.isEmpty()) return
        val additions = items.map { item ->
            Entry(providerId = providerId, query = query.normalizedRouteTitle(), item = item)
        }
        entries.update { current ->
            (additions + current)
                .distinctBy { entry -> entry.providerId to entry.item.data }
                .take(MAX_ENTRIES)
        }
    }

    fun find(
        providerId: String,
        titles: List<String>,
        type: String,
        year: Int?,
    ): List<CloudStreamSearchItem> {
        val titleKeys = titles.map { title -> title.routeTitleKey() }
            .filter(String::isNotBlank)
            .toSet()
        if (titleKeys.isEmpty()) return emptyList()
        return entries.value.asSequence()
            .filter { entry -> entry.providerId == providerId }
            .filter { entry -> entry.item.type.matchesRouteType(type) }
            .filter { entry ->
                if (year == null) return@filter true
                // A year-less entry cannot be verified against a requested year.
                val entryYear = entry.item.year ?: entry.item.name.routeTrailingYear()
                entryYear == year
            }
            // Exact normalized title only: a prefix ("Dune" vs "Dune Part Two")
            // is a different title, not a route for the one the user opened.
            .filter { entry -> entry.item.name.routeTitleKey() in titleKeys }
            .map(Entry::item)
            .distinctBy(CloudStreamSearchItem::data)
            .take(MAX_MATCHES)
            .toList()
    }

    private fun CloudStreamTvType.matchesRouteType(type: String): Boolean {
        fun normalize(value: String): String = when (val trimmed = value.trim().lowercase()) {
            "tv", "show", "tvshow" -> "series"
            "livetv", "channel" -> "live"
            else -> trimmed
        }
        val requested = normalize(type)
        val produced = normalize(nuvioType)
        return requested.isBlank() || produced == "other" || produced == requested
    }

    private fun String.normalizedRouteTitle(): String = lowercase()
        .map { char -> if (char.isLetterOrDigit()) char else ' ' }
        .joinToString("")
        .trim()
        .split(Regex("\\s+"))
        .filter(String::isNotBlank)
        .joinToString(" ")

    /** Title identity for route matching: trailing year and leading article dropped. */
    private fun String.routeTitleKey(): String =
        normalizedRouteTitle()
            .replace(Regex("\\s(19|20)\\d{2}$"), "")
            .split(' ')
            .filterNot { word -> word in setOf("the", "a", "an") }
            .joinToString(" ")

    private fun String.routeTrailingYear(): Int? =
        Regex("(19|20)\\d{2}").findAll(this).lastOrNull()?.value?.toIntOrNull()

    private const val MAX_ENTRIES = 1_000
    private const val MAX_MATCHES = 5
}
