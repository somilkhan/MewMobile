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
}
