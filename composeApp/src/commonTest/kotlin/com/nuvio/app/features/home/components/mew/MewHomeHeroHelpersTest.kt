package com.nuvio.app.features.home.components.mew

import kotlin.test.Test
import kotlin.test.assertEquals

class MewHomeHeroHelpersTest {
    @Test
    fun selectHomeHeroDisplayTitleRespectsOriginalTitlePreference() {
        assertEquals(
            "Shingeki no Kyojin",
            selectHomeHeroDisplayTitle(
                itemTitle = "Shingeki no Kyojin",
                detailTitle = "Attack on Titan",
                preferItemTitle = true,
            ),
        )
        assertEquals(
            "Attack on Titan",
            selectHomeHeroDisplayTitle(
                itemTitle = "Shingeki no Kyojin",
                detailTitle = "Attack on Titan",
                preferItemTitle = false,
            ),
        )
    }

    @Test
    fun selectHomeHeroLogoUrlFallsBackWhenPreferredBlank() {
        assertEquals(
            "https://example.test/detail-logo.png",
            selectHomeHeroLogoUrl(
                itemLogo = " ",
                detailLogo = "https://example.test/detail-logo.png",
                preferItemLogo = true,
            ),
        )
        assertEquals(
            "https://example.test/item-logo.png",
            selectHomeHeroLogoUrl(
                itemLogo = "https://example.test/item-logo.png",
                detailLogo = "https://example.test/detail-logo.png",
                preferItemLogo = true,
            ),
        )
    }
}
