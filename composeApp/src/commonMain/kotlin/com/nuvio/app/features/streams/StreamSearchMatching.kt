package com.nuvio.app.features.streams

// Mew: pure stream-search matching shared by the phone and tablet layouts.
// Kept out of StreamsScreen.kt so it can be host-tested and both layouts search
// exactly the same fields.

private const val CLOUDSTREAM_SEARCH_TOKEN = "cloudstream cs3"

internal fun streamSearchTerms(query: String, enabled: Boolean): List<String> =
    if (!enabled) {
        emptyList()
    } else {
        query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    }

/**
 * Matches one stream against [terms]; every term must match (AND), case-insensitively.
 *
 * Besides the stream's own fields the owning [group]'s addon name is searched, and
 * CloudStream groups also expose generic "cloudstream"/"cs3" tokens: a CS stream card
 * often shows only a quality label, so searching for the provider group name or the
 * extension kind used to find nothing inside a CS group.
 */
internal fun StreamItem.matchesStreamSearch(
    terms: List<String>,
    group: AddonStreamGroup,
): Boolean {
    if (terms.isEmpty()) return true
    val haystack = buildString {
        name?.let { append(it).append(' ') }
        title?.let { append(it).append(' ') }
        description?.let { append(it).append(' ') }
        sourceName?.let { append(it).append(' ') }
        append(addonName).append(' ')
        append(streamLabel).append(' ')
        behaviorHints.filename?.let { append(it).append(' ') }
        badges.forEach { badge -> append(badge.name).append(' ') }
        append(group.addonName).append(' ')
        if (group.isCloudStreamGroup) append(CLOUDSTREAM_SEARCH_TOKEN).append(' ')
    }.lowercase()
    return terms.all { term -> haystack.contains(term) }
}

/**
 * Applies the search to every group and decides whether the *shown* list is empty
 * because of it. [StreamsUiState.filteredGroups] respects the selected provider
 * filter, so a selected group whose streams were all filtered out reports "no
 * results" even when another (hidden) group still has matches.
 */
internal fun streamSearchResult(
    uiState: StreamsUiState,
    query: String,
    enabled: Boolean,
): StreamSearchResult {
    val terms = streamSearchTerms(query, enabled)
    if (terms.isEmpty()) return StreamSearchResult(uiState, isEmptyBecauseOfSearch = false)
    val groups = uiState.groups.map { group ->
        group.copy(
            streams = group.streams.filter { stream ->
                stream.matchesStreamSearch(terms = terms, group = group)
            },
        )
    }
    val filtered = uiState.copy(groups = groups)
    val shownHasStreams = uiState.filteredGroups.any { group -> group.streams.isNotEmpty() }
    val filteredShownHasStreams = filtered.filteredGroups.any { group -> group.streams.isNotEmpty() }
    return StreamSearchResult(
        uiState = filtered,
        isEmptyBecauseOfSearch = shownHasStreams && !filteredShownHasStreams,
    )
}
