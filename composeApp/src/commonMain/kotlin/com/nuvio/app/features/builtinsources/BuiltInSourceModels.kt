package com.nuvio.app.features.builtinsources

// Mew: built-in sources. These ship with the app, need no add-on or plugin install, and
// can each be turned on or off, reordered and tested from Settings > Content > Built-in
// sources. Only sources that serve legally free content are bundled (see docs/DECISIONS.md).

/** What one built-in source is asked to find. */
internal data class BuiltInSourceRequest(
    val title: String,
    val aliases: List<String> = emptyList(),
    /** `movie` or `series`, as used by the stream screens. */
    val type: String,
    val year: Int?,
    val season: Int? = null,
    val episode: Int? = null,
) {
    val titleCandidates: List<String>
        get() = (listOf(title) + aliases).map(String::trim).filter(String::isNotBlank).distinct()
}

/** One playable result from a built-in source. */
internal data class BuiltInStream(
    val title: String,
    val description: String?,
    val url: String,
    val filename: String? = null,
    val sizeBytes: Long? = null,
    val heightPixels: Int? = null,
)

/** Whether a source can run right now, and if not, why in plain words. */
internal sealed interface BuiltInSourceReadiness {
    data object Ready : BuiltInSourceReadiness
    data class NeedsSetup(val reason: String) : BuiltInSourceReadiness
}

/** A source bundled with Mew. [id] is stable forever: saved order and toggles use it. */
internal interface BuiltInSource {
    val id: String
    val name: String
    val description: String
    /** Media types this source can answer for (`movie`, `series`). */
    val mediaTypes: Set<String>
    val timeoutMs: Long
    val enabledByDefault: Boolean

    /** A title the Test button searches for; it should always have results. */
    val testRequest: BuiltInSourceRequest

    fun readiness(): BuiltInSourceReadiness = BuiltInSourceReadiness.Ready

    fun supports(type: String): Boolean = type.trim().lowercase() in mediaTypes

    suspend fun resolve(request: BuiltInSourceRequest): List<BuiltInStream>
}

internal enum class BuiltInSourceStatus {
    /** Never run in this session. */
    Unknown,
    Working,
    NoResults,
    Failed,
    TimedOut,
}

/** The last run of one source in this app session. Not saved; it resets on restart. */
internal data class BuiltInSourceHealth(
    val status: BuiltInSourceStatus = BuiltInSourceStatus.Unknown,
    val resultCount: Int = 0,
    val durationMs: Long = 0L,
    /** Short, redacted error text, never a full URL or response body. */
    val error: String? = null,
    val checkedAtEpochMs: Long = 0L,
)

internal const val BUILT_IN_SOURCE_GROUP_PREFIX = "builtin:"

internal fun builtInSourceGroupId(sourceId: String): String = BUILT_IN_SOURCE_GROUP_PREFIX + sourceId

internal fun isBuiltInSourceGroupId(addonId: String?): Boolean =
    addonId?.startsWith(BUILT_IN_SOURCE_GROUP_PREFIX) == true
