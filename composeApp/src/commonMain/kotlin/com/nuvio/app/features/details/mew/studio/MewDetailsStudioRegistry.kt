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
    val consumedOptions: Set<String> = setOf(
        "MT-00", "MK-01", "MK-03", "MK-04", "MK-05",
        "DH-00", /* DK-01 hidden: no consumer; Mew heroes share MewDetailActions */ "DK-02", "DK-03", "DK-04", "DK-05", "CH-00", "CK-02", "CK-03", "CK-04",
        "DB-00", "BK-01", "BK-02", "BK-03", "BK-04",
        "MO-07", // MewDetailsEntranceMotion (hero + sections)
    )

    /** Category pages in hub order. */
    val pages: List<MewStudioCategoryPage> get() = listOf(MewDetailsStudioLookPage, MewDetailsStudioMetaPage)

    /** Rules that react to upstream details settings (run after Comfort, before Lite). */
    val upstreamRules: List<MewStudioRule> get() = emptyList()

    /** Per-variant rules (run last). */
    val rules: List<MewStudioRule> get() = emptyList()
}
