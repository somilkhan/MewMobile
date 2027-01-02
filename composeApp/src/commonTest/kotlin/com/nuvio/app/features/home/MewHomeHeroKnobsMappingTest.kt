package com.nuvio.app.features.home

import com.nuvio.app.features.settings.MewHeroCta
import com.nuvio.app.features.settings.MewHeroHeight
import com.nuvio.app.features.settings.MewHeroStudio
import com.nuvio.app.features.settings.MewHeroStyle
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.settings.MewMetaScope
import com.nuvio.app.features.settings.MewMetaStudio
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Home hook and Studio previews share one knob mapping (preview/screen parity). */
class MewHomeHeroKnobsMappingTest {
    @Test
    fun defaultsMapToDefaultKnobs() {
        assertEquals(MewHomeHeroKnobs(), mewHomeHeroKnobsOf(MewHeroStudio(), MewMetaStudio()))
    }

    @Test
    fun storedHeroKnobsAreCarriedThrough() {
        val knobs = mewHomeHeroKnobsOf(
            MewHeroStudio(style = MewHeroStyle.Editorial, height = MewHeroHeight.Tall, cta = MewHeroCta.PlayOnly),
            MewMetaStudio(layout = MewMetaLayout.ChipRow),
        )
        assertEquals(MewHeroHeight.Tall, knobs.height)
        assertEquals(MewHeroCta.PlayOnly, knobs.cta)
        assertEquals(MewMetaLayout.ChipRow, knobs.meta)
    }

    @Test
    fun detailsOnlyMetaLeavesHomeHeroOnVariantDefault() {
        val meta = MewMetaStudio(layout = MewMetaLayout.ChipRow, scope = MewMetaScope.DetailsOnly)
        assertEquals(MewMetaLayout.Classic, mewHomeHeroKnobsOf(MewHeroStudio(), meta).meta)
        val home = meta.copy(scope = MewMetaScope.HomeOnly)
        assertEquals(MewMetaLayout.ChipRow, mewHomeHeroKnobsOf(MewHeroStudio(), home).meta)
    }

    @Test
    fun heroHeightsAreCappedOnTabletsSoNoWallOfArt() {
        // 800x1280dp tablet: art-led heroes stay near Default's proportions.
        listOf(MewHeroHeight.Short, MewHeroHeight.VariantDefault, MewHeroHeight.Tall).forEach { h ->
            assertTrue(mewHomeHeroHeightDp(MewHeroStyle.Marquee, h, 1280f, 800f) <= MEW_HERO_TABLET_MAX_HEIGHT_DP)
        }
        // Phones use the viewport fraction.
        assertEquals(780f * 0.72f, mewHomeHeroHeightDp(MewHeroStyle.Marquee, MewHeroHeight.VariantDefault, 780f, 360f))
        // A retired id takes its successor's height (no reserved-space jump after migration).
        assertEquals(
            mewHomeHeroHeightDp(MewHeroStyle.Marquee, MewHeroHeight.VariantDefault, 780f, 360f),
            mewHomeHeroHeightDp(MewHeroStyle.Editorial, MewHeroHeight.VariantDefault, 780f, 360f),
        )
    }

    @Test
    fun previewSampleItemsCarryMetadataSoLayoutsAreVisible() {
        val items = mewStudioSampleHeroItems("T", "O")
        assertTrue(items.size >= 2, "need 2+ pages so the indicator shows")
        items.forEach { assertTrue(it.mewMetaTokens().size >= 3, "sample metadata too thin: ${it.mewMetaTokens()}") }
    }
}
