package com.nuvio.app.features.details

import com.nuvio.app.features.settings.MewStudioCategoryPage
import com.nuvio.app.features.settings.MewStudioRule

/**
 * Details-owned Mew Studio registry (DECISIONS D7). Foundation reads these lists once; the details agent edits
 * only this file to register category pages and resolver rules.
 */
internal object MewDetailsStudioRegistry {
    /**
     * OPTION_MATRIX ids whose consumer is wired in this area (§0 rule: no option without a consumer).
     * Add an id in the same commit as its consumer; unlisted options stay hidden in Studio and search.
     */
    val consumedOptions: Set<String> get() = emptySet()

    /** Category pages in hub order. */
    val pages: List<MewStudioCategoryPage> get() = emptyList()

    /** Rules that react to upstream details settings (run after Comfort, before Lite). */
    val upstreamRules: List<MewStudioRule> get() = emptyList()

    /** Per-variant rules (run last). */
    val rules: List<MewStudioRule> get() = emptyList()
}
