package com.lagradost.cloudstream3.ui

/**
 * Host shim for upstream CloudStream app-module enums (recloudstream @ 3496e5f,
 * `ui/WatchType.kt`). Resource ids are inert placeholders: Mew never renders
 * CloudStream's own sync UI, but extensions reference these types in signatures.
 */
enum class WatchType(val internalId: Int, val stringRes: Int = 0, val iconRes: Int = 0) {
    WATCHING(0),
    COMPLETED(1),
    ONHOLD(2),
    DROPPED(3),
    PLANTOWATCH(4),
    NONE(5);

    companion object {
        fun fromInternalId(id: Int?) = entries.find { it.internalId == id } ?: NONE
    }
}

enum class SyncWatchType(val internalId: Int, val stringRes: Int = 0, val iconRes: Int = 0) {
    NONE(-1),
    WATCHING(0),
    COMPLETED(1),
    ONHOLD(2),
    DROPPED(3),
    PLANTOWATCH(4),
    REWATCHING(5);

    companion object {
        fun fromInternalId(id: Int?) = entries.find { it.internalId == id } ?: NONE
    }
}
