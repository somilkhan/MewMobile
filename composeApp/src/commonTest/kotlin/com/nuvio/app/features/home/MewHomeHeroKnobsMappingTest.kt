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
    fun spotlightKeepsRoomForCopyAboveCtaSlotAndRibbonOnSmallPhones() {
        // 360x640 phone, Short height: status bar 24 + top 28 + CTA slot 56 + ribbon 88 + bottom 16 + 2 gaps.
        val height = mewHomeHeroHeightDp(MewHeroStyle.Editorial, MewHeroHeight.Short, 640f, 360f)
        val fixed = 24f + 28f + 56f + 88f + 16f + 2 * 12f
        assertTrue(height - fixed >= 96f, "copy block too small: ${height - fixed}dp")
    }

    @Test
    fun spotlightHeightIsCappedOnTabletsSoNoEmptyBand() {
        // 1600x2560 @ d320 = 800x1280dp tablet (QA tab_02): was 820dp with a ~600dp empty band.
        listOf(MewHeroHeight.Short, MewHeroHeight.VariantDefault, MewHeroHeight.Tall).forEach { h ->
            assertTrue(mewHomeHeroHeightDp(MewHeroStyle.Editorial, h, 1280f, 800f) <= MEW_SPOTLIGHT_MAX_HEIGHT_DP)
        }
        // Art-led heroes keep their old cap.
        assertEquals(820f, mewHomeHeroHeightDp(MewHeroStyle.Marquee, MewHeroHeight.VariantDefault, 1280f, 800f))
        // Phones are unchanged.
        assertEquals(640f * 0.64f, mewHomeHeroHeightDp(MewHeroStyle.Editorial, MewHeroHeight.VariantDefault, 640f, 360f))
    }

    @Test
    fun spotlightRibbonScalesWithWidth() {
        assertEquals(88f, mewSpotlightRibbonHeightDp(360f))
        assertEquals(176f, mewSpotlightRibbonHeightDp(800f))
        assertEquals(176f, mewSpotlightRibbonHeightDp(1400f))
    }

    @Test
    fun previewSampleItemsCarryMetadataSoLayoutsAreVisible() {
        val items = mewStudioSampleHeroItems("T", "O")
        assertTrue(items.size >= 2, "need 2+ pages so the indicator shows")
        items.forEach { assertTrue(it.mewMetaTokens().size >= 3, "sample metadata too thin: ${it.mewMetaTokens()}") }
    }
}
