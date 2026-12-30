package com.nuvio.app.features.details

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.nuvio.app.features.settings.MewDetailsHeroStyle
import com.nuvio.app.features.settings.MewCinematicLayout
import com.nuvio.app.features.settings.MewDetailsBodyStyle

class MewDetailsLookResolverTest {
    private val phone = MewDetailsContext(
        isTabletLayout = false, isLandscape = false, tabLayout = false, cinematicHeaderEnabled = false,
        isSeries = true, hasBackdrop = true, galleryImageCount = 4, ratingsAvailable = true,
    )

    @Test
    fun classicLookResolvesToClassicRender() {
        assertEquals(MewDetailsRender.Classic, resolveMewDetailsRender(MewDetailsLook.Classic, phone))
        assertTrue(MewDetailsRender.Classic.isClassic)
    }

    @Test
    fun cinematicLegacyFlagWinsOverMewHero() {
        val r = resolveMewDetailsRender(
            MewDetailsLook(hero = MewDetailsHeroStyle.FixedBackdrop),
            phone.copy(cinematicHeaderEnabled = true),
        )
        assertNull(r.hero)
        assertTrue(MewDetailsAdjustment.MewHeroYieldsToCinematic in r.adjustments)
    }

    @Test
    fun immersiveWithTabsBecomesCompact() {
        val r = resolveMewDetailsRender(MewDetailsLook(hero = MewDetailsHeroStyle.ImmersiveSheet), phone.copy(tabLayout = true))
        assertEquals(MewDetailsHeroStyle.CompactBanner, r.hero)
    }

    @Test
    fun tabletLandscapeCompactBecomesPosterSplit() {
        val r = resolveMewDetailsRender(
            MewDetailsLook(hero = MewDetailsHeroStyle.CompactBanner),
            phone.copy(isTabletLayout = true, isLandscape = true),
        )
        assertEquals(MewDetailsHeroStyle.PosterSplit, r.hero)
    }

    @Test
    fun heroWithoutBackdropFallsBackToColorField() {
        val r = resolveMewDetailsRender(MewDetailsLook(hero = MewDetailsHeroStyle.CentredLogo), phone.copy(hasBackdrop = false))
        assertEquals(MewDetailsHeroStyle.ColorField, r.hero)
        assertTrue(r.heroOwnsMeta)
    }

    @Test
    fun bodyYieldsToTabsAndTwoPaneNeedsWideScreen() {
        assertEquals(
            MewDetailsBodyStyle.Classic,
            resolveMewDetailsRender(MewDetailsLook(body = MewDetailsBodyStyle.Magazine), phone.copy(tabLayout = true)).body,
        )
        assertEquals(
            MewDetailsBodyStyle.GroupedCards,
            resolveMewDetailsRender(MewDetailsLook(body = MewDetailsBodyStyle.TwoPane), phone).body,
        )
        assertEquals(
            MewDetailsBodyStyle.TwoPane,
            resolveMewDetailsRender(MewDetailsLook(body = MewDetailsBodyStyle.TwoPane), phone.copy(isTabletLayout = true)).body,
        )
    }

    @Test
    fun cinematicLayoutOnlyWithCinematicHeader() {
        val look = MewDetailsLook(cinematicLayout = MewCinematicLayout.Letterbox)
        assertEquals(MewCinematicLayout.Classic, resolveMewDetailsRender(look, phone).cinematicLayout)
        assertEquals(
            MewCinematicLayout.Letterbox,
            resolveMewDetailsRender(look, phone.copy(cinematicHeaderEnabled = true)).cinematicLayout,
        )
    }

    @Test
    fun fixedBackdropYieldsToUpstreamCinematicBackground() {
        val r = resolveMewDetailsRender(
            MewDetailsLook(hero = MewDetailsHeroStyle.FixedBackdrop),
            phone.copy(cinematicBackground = true),
        )
        assertEquals(MewDetailsHeroStyle.CentredLogo, r.hero)
        assertTrue(MewDetailsAdjustment.FixedBackdropYieldsToBackground in r.adjustments)
    }
}
