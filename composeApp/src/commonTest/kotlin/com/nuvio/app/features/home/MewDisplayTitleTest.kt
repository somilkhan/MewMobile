package com.nuvio.app.features.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class MewDisplayTitleTest {

    private fun assertClean(expected: String, raw: String) = assertEquals(expected, MewDisplayTitle.clean(raw), raw)

    @Test
    fun cloudStreamReleaseNamesFromDeviceScreenshots() {
        assertClean("How to Make a Killing", "How to Make a Killing (2026) Dual Audio {Hindi-ORG 5.1}")
        assertClean("How to Make a Killing", "How to Make a Killing (2026) Dual Audio {Hindi-...")
        assertClean("Ramabanam", "Ramabanam (2023) DS4K UNCUT WEB-DL [Hindi (DD...")
        assertClean("Bhay: The Gaurav Tiwari Mystery", "Bhay: The Gaurav Tiwari Mystery (Season 1) Hindi DD5.1 AMZN Co...")
        assertClean("King", "King (2026) Hindi HDTS")
        assertClean("Adhure Hum Adhure Tum", "Adhure Hum Adhure Tum (2025) Hindi WEB-DL 1080p")
        assertClean("Sahan", "Sahan (2026) Hindi")
    }

    @Test
    fun seasonRangesAndEpisodeAddedTagsKeepTheShowName() {
        assertClean("Panchayat", "Panchayat (Season 1-5) [E08 Added]")
        assertClean("Mirzapur", "Mirzapur Season 3 Hindi 1080p")
        assertClean("Stranger Things", "Stranger Things S04 COMPLETE")
    }

    @Test
    fun sceneAndSiteStyleNames() {
        assertClean("The Boys", "The.Boys.S01.1080p.WEB-DL")
        assertClean("Movie Name", "Movie Name 2023 1080p WEBRip")
        assertClean("Oppenheimer", "[TGx] Oppenheimer 2023 2160p")
        assertClean("Leo", "www.1TamilMV.com - Leo (2023) Tamil HQ HDRip")
        assertClean("Dhurandhar", "Dhurandhar 2025 Hindi 1080p")
        assertClean("Sinners", "Sinners 2025 UNCUT")
    }

    @Test
    fun realTitlesAreLeftAlone() {
        listOf(
            "Blade Runner 2049", "Uncut Gems", "Hindi Medium", "(500) Days of Summer", "The Office (US)",
            "Tron 2.0", "The Line", "1917", "Avengers: Doomsday", "Dune: Part Three", "The Apothecary Diaries",
            "Hello Kadhal", "X", "English Vinglish", "Spider-Man: Across the Spider-Verse",
        ).forEach { assertClean(it, it) }
        assertClean("Mission: Impossible - Dead Reckoning Part One", "Mission: Impossible - Dead Reckoning Part One (2023)")
    }

    @Test
    fun neverBlankAndNeverMutatesTheSource() {
        assertEquals("", MewDisplayTitle.clean(null))
        assertEquals("(2023)", MewDisplayTitle.clean("(2023)"))
        assertEquals("1080p", MewDisplayTitle.clean("  1080p "))
        val item = MetaPreview(id = "cs:1", type = "movie", name = "Ramabanam (2023) DS4K UNCUT WEB-DL")
        val raw = item.name
        assertEquals("Ramabanam", item.mewDisplayName)
        assertSame(raw, item.name)
    }
}
