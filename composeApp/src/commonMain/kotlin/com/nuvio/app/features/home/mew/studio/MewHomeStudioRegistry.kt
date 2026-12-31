package com.nuvio.app.features.home

import com.nuvio.app.features.settings.MewStudioCategoryPage
import com.nuvio.app.features.settings.MewStudioRule

/**
 * Home-owned Mew Studio registry (DECISIONS D7). Foundation reads these lists once; the home agent edits
 * only this file to register category pages and resolver rules.
 */
internal object MewHomeStudioRegistry {
    /**
     * OPTION_MATRIX ids whose consumer is wired in this area (§0 rule: no option without a consumer).
     * Add an id in the same commit as its consumer; unlisted options stay hidden in Studio and search.
     */
    val consumedOptions: Set<String> = setOf(
        "HH-00", "HK-05", "HK-06", "HK-07", "HK-08", "HK-09", "HK-11", "HC-00", "HR-00",
        "RK-01", "RK-02", "RK-03", "RK-04", "RK-05", "RK-06", "RK-07", "RK-08", "RK-09", "FB-00", "SL-01",
        "NV-00", "NK-01", "MO-01", "MO-02", "MO-03", "MO-04", "MO-05", "MO-10",
    )

    /** Category pages in hub order. */
    val pages: List<MewStudioCategoryPage> get() = listOf(MewHomeStudioHeroPage, MewHomeStudioRowsPage, MewHomeStudioNavPage)

    /** Rules that react to upstream home settings (run after Comfort, before Lite). */
    val upstreamRules: List<MewStudioRule> get() = emptyList()

    /** Per-variant rules (run last). */
    val rules: List<MewStudioRule> get() = emptyList()
}
