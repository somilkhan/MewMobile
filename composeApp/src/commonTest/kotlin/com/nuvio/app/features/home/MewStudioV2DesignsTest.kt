package com.nuvio.app.features.home

import com.nuvio.app.core.ui.MewNavPillBehavior
import com.nuvio.app.features.settings.MewCardStyle
import com.nuvio.app.features.settings.MewDetailsHeroStyle
import com.nuvio.app.features.settings.MewHeroHeight
import com.nuvio.app.features.settings.MewHeroSelection
import com.nuvio.app.features.settings.MewHeroSelectionWrite
import com.nuvio.app.features.settings.MewHeroStyle
import com.nuvio.app.features.settings.MewNavStyle
import com.nuvio.app.features.settings.canonical
import com.nuvio.app.features.settings.MEW_STUDIO_DETAILS_HEROES
import com.nuvio.app.features.settings.isMewStudioStyle
import com.nuvio.app.features.settings.mewHeroItemsNeeded
import com.nuvio.app.features.settings.resolveMewHeroSelection
import com.nuvio.app.features.settings.toWrite
import com.nuvio.app.features.watchprogress.WatchProgressEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MewStudioV2DesignsTest {

    // ------------------------------------------------------------ hero selector

    @Test
    fun mewStyleWinsOverUpstreamHeroSwitch() {
        assertEquals(MewHeroSelection.Mew(MewHeroStyle.PeekCarousel), resolveMewHeroSelection(MewHeroStyle.PeekCarousel, upstreamHeroEnabled = false))
        assertEquals(MewHeroSelection.Mew(MewHeroStyle.PeekCarousel), resolveMewHeroSelection(MewHeroStyle.PeekCarousel, upstreamHeroEnabled = true))
        assertTrue(mewHeroItemsNeeded(MewHeroStyle.BannerStrip, upstreamHeroEnabled = false)) // retired id still needs items
    }

    @Test
    fun existingUsersKeepTheirHero() {
        // Default look unchanged: Classic + upstream on = Default; upstream off = Off.
        assertEquals(MewHeroSelection.Default, resolveMewHeroSelection(MewHeroStyle.Classic, true))
        assertEquals(MewHeroSelection.Off, resolveMewHeroSelection(MewHeroStyle.Classic, false))
        // Legacy tiles are part of Default (they ride the upstream path).
        for (legacy in listOf(MewHeroStyle.MewBanner, MewHeroStyle.OriginalBanner, MewHeroStyle.PosterArt, MewHeroStyle.Showcase)) {
            assertFalse(legacy.isMewStudioStyle)
            assertEquals(MewHeroSelection.Default, resolveMewHeroSelection(legacy, true))
        }
        assertFalse(mewHeroItemsNeeded(MewHeroStyle.Classic, upstreamHeroEnabled = false))
    }

    @Test
    fun mergedHeroIdsMigrateToTheirSuccessor() {
        assertEquals(MewHeroStyle.Marquee, MewHeroStyle.LogoCollapse.canonical())
        // Premium pass retirements: each maps to the nearest kept composition, never to Default/Off.
        assertEquals(MewHeroStyle.Marquee, MewHeroStyle.Editorial.canonical())
        assertEquals(MewHeroStyle.Marquee, MewHeroStyle.LogoStage.canonical())
        assertEquals(MewHeroStyle.Marquee, MewHeroStyle.BannerStrip.canonical())
        assertEquals(MewHeroStyle.Filmstrip, MewHeroStyle.Mosaic.canonical())
        for (retired in listOf(MewHeroStyle.LogoCollapse, MewHeroStyle.Editorial, MewHeroStyle.LogoStage, MewHeroStyle.BannerStrip, MewHeroStyle.Mosaic)) {
            assertTrue(retired.isStudioHero)
            assertFalse(retired in MEW_STUDIO_HERO_STYLES)
            assertTrue(retired.canonical() in MEW_STUDIO_HERO_STYLES)
            assertEquals(MewHeroSelection.Mew(retired.canonical()), resolveMewHeroSelection(retired, upstreamHeroEnabled = true))
        }
        assertEquals(MewHeroSelection.Mew(MewHeroStyle.Marquee), resolveMewHeroSelection(MewHeroStyle.LogoCollapse, false))
        assertTrue(MewHeroStyle.LogoCollapse.isStudioHero)
        assertFalse(MewHeroStyle.LogoCollapse in MEW_STUDIO_HERO_STYLES)
    }

    @Test
    fun selectionWrites() {
        assertEquals(MewHeroSelectionWrite(MewHeroStyle.Classic, false), MewHeroSelection.Off.toWrite())
        assertEquals(MewHeroSelectionWrite(MewHeroStyle.Classic, true), MewHeroSelection.Default.toWrite())
        assertEquals(MewHeroSelectionWrite(MewHeroStyle.Marquee, null), MewHeroSelection.Mew(MewHeroStyle.LogoCollapse).toWrite())
        // Round trip: every canonical style reads back as itself, independent of the upstream flag.
        for (style in MEW_STUDIO_HERO_STYLES) {
            val w = MewHeroSelection.Mew(style).toWrite()
            assertEquals(MewHeroSelection.Mew(style), resolveMewHeroSelection(w.style, upstreamHeroEnabled = false))
        }
        for (sel in listOf(MewHeroSelection.Off, MewHeroSelection.Default)) {
            val w = sel.toWrite()
            assertEquals(sel, resolveMewHeroSelection(w.style, w.upstreamHeroEnabled!!))
        }
    }

    @Test
    fun pickerOffersOffDefaultAndMewStyles() {
        assertEquals(MewHeroStyle.Classic, MEW_HERO_PICKER_STYLES.first())
        assertTrue(MewHeroStyle.MewBanner in MEW_HERO_PICKER_STYLES)
        assertTrue(MEW_HERO_PICKER_STYLES.containsAll(MEW_STUDIO_HERO_STYLES))
        assertEquals(MEW_HERO_PICKER_STYLES.size, MEW_HERO_PICKER_STYLES.toSet().size)
    }

    @Test
    fun everyHeroPagesAndTabletsStayNearDefaultProportions() {
        assertTrue(MEW_STUDIO_HERO_STYLES.all { it.pages })
        assertTrue(MewHeroStyle.Mosaic.pages) // retired Mosaic renders as Filmstrip, which pages
        for (style in MEW_STUDIO_HERO_STYLES) {
            assertTrue(mewHomeHeroHeightDp(style, MewHeroHeight.Tall, 1280f, 800f) <= MEW_HERO_TABLET_MAX_HEIGHT_DP)
        }
    }

    // ------------------------------------------------------------ canonical variant lists

    @Test
    fun canonicalListsAreDistinctAndAtLeastFive() {
        assertTrue(MEW_STUDIO_HERO_STYLES.size in 2..4)
        // Premium surfaces pass: few exceptional variants over many similar ones.
        assertTrue(MEW_STUDIO_CARD_STYLES.size in 3..5)
        assertFalse(MewCardStyle.CaptionOverlay in MEW_STUDIO_CARD_STYLES)
        assertTrue(MEW_STUDIO_NAV_STYLES.size in 2..4)
        assertTrue(MEW_STUDIO_DETAILS_HEROES.all { it.canonical() == it })
        assertEquals(MewCardStyle.ArtOnly, MewCardStyle.Ambient.canonical())
        assertEquals(MewCardStyle.ArtOnly, MewCardStyle.CaptionOverlay.canonical())
        assertEquals(MewCardStyle.BackdropTitle, MewCardStyle.InfoCard.canonical())
        assertEquals(MewCardStyle.BackdropTitle, MewCardStyle.Progress.canonical())
        assertEquals(MewNavStyle.ExpandingLabel, MewNavStyle.IconDock.canonical())
        assertEquals(MewNavStyle.SplitSearch, MewNavStyle.SideRail.canonical())
        assertEquals(MewNavStyle.SplitSearch, MewNavStyle.Orb.canonical())
        assertEquals(MewDetailsHeroStyle.PosterSplit, MewDetailsHeroStyle.CompactBanner.canonical())
        assertEquals(MewDetailsHeroStyle.Classic, MewDetailsHeroStyle.CentredLogo.canonical())
        assertEquals(MewDetailsHeroStyle.ImmersiveSheet, MewDetailsHeroStyle.Gallery.canonical())
        assertEquals(MewDetailsHeroStyle.ImmersiveSheet, MewDetailsHeroStyle.FixedBackdrop.canonical())
        // Every stored id still resolves to an offered style.
        MewCardStyle.entries.forEach { assertTrue(it.canonical() == MewCardStyle.Classic || it.canonical() in MEW_STUDIO_CARD_STYLES) }
        MewNavStyle.entries.forEach { assertTrue(it.canonical() == MewNavStyle.Classic || it.canonical() in MEW_STUDIO_NAV_STYLES) }
        MewDetailsHeroStyle.entries.forEach { assertTrue(it.canonical() in MEW_STUDIO_DETAILS_HEROES) }
        // No merged (non-canonical) id is offered in a picker list.
        assertTrue(MEW_STUDIO_HERO_STYLES.all { it.canonical() == it })
        assertTrue(MEW_STUDIO_CARD_STYLES.all { it.canonical() == it })
        assertTrue(MEW_STUDIO_NAV_STYLES.all { it.canonical() == it })
        assertEquals(MewCardStyle.MetaLine, MewCardStyle.CaptionStrip.canonical())
        assertEquals(MewNavStyle.SplitSearch, MewNavStyle.ProfileEnd.canonical())
        assertTrue(MewCardStyle.BackdropTitle.isWideCard && MewCardStyle.Progress.isWideCard)
    }

    @Test
    fun newIdsAreAppendedNotReordered() {
        assertEquals("banner_strip", MewHeroStyle.entries.last().id)
        assertEquals(listOf("backdrop_title", "progress"), MewCardStyle.entries.takeLast(2).map { it.id })
        assertEquals(listOf("expanding_label", "side_rail"), MewNavStyle.entries.takeLast(2).map { it.id })
        assertEquals("magazine", MewDetailsHeroStyle.entries.last().id)
        assertEquals(0, MewCardStyle.Classic.ordinal)
        assertEquals(0, MewNavStyle.Classic.ordinal)
    }

    @Test
    fun sideRailCannotMinimizeToOrb() {
        assertEquals(MewNavPillBehavior.Pinned, resolveMewNavScroll(MewNavStyle.SideRail, MewNavPillBehavior.MinimizeToOrb))
        assertEquals(MewNavPillBehavior.MinimizeToOrb, resolveMewNavScroll(MewNavStyle.ExpandingLabel, MewNavPillBehavior.MinimizeToOrb))
    }

    // ------------------------------------------------------------ shared progress index

    private fun entry(id: String, pos: Long, dur: Long, at: Long, done: Boolean = false) = WatchProgressEntry(
        contentType = "movie", parentMetaId = id, parentMetaType = "movie", videoId = id, title = id,
        lastPositionMs = pos, durationMs = dur, lastUpdatedEpochMs = at, isCompleted = done,
    )

    @Test
    fun progressIndexPicksLatestUnfinished() {
        val idx = MewCardProgressIndex.build(
            listOf(
                entry("a", 10 * 60_000L, 100 * 60_000L, at = 1),
                entry("a", 50 * 60_000L, 100 * 60_000L, at = 5),
                entry("b", 99, 100, at = 1, done = true),
                entry("c", 1, 1_000, at = 1), // < 2 %: ignored
            ),
        )
        assertEquals(0.5f, idx.getValue("a").fraction, 0.001f)
        assertEquals("50m left", idx.getValue("a").leftLabel())
        assertNull(idx["b"])
        assertNull(idx["c"])
    }

    @Test
    fun progressIndexIsSharedPerSnapshot() {
        val list = listOf(entry("a", 30, 100, at = 1))
        val first = MewCardProgressIndex.of(list)
        assertTrue(first === MewCardProgressIndex.of(list))
    }
}
