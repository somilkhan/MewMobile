package com.nuvio.app.features.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Device pass c740972fe (ci/emu-out3 design_20270102/c740972fe/phone/row_top10.png): with rows.topTen =
 * first_row the first Home row stayed Classic, because every shelf on a CloudStream-only Home is an orphan
 * (no settings item) and the first-row key only looked at settings rows.
 */
class MewFirstCatalogRowTest {
    @Test
    fun settingsRowWinsWhenOneHasItems() {
        assertEquals("addon:top", mewFirstRenderedCatalogKey(listOf("addon:top", "addon:new"), listOf("cloudstream:home")))
    }

    @Test
    fun cloudStreamOnlyHomeUsesTheFirstOrphanShelf() {
        assertEquals("cloudstream:home", mewFirstRenderedCatalogKey(emptyList(), listOf("cloudstream:home", "cloudstream:bollywood")))
    }

    @Test
    fun emptyHomeHasNoFirstRow() {
        assertNull(mewFirstRenderedCatalogKey(emptyList(), emptyList()))
    }
}
