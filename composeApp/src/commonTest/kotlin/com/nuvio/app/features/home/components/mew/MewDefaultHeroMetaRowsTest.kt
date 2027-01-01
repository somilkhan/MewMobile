package com.nuvio.app.features.home.components

import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.settings.NuvioEnhancedSettingsRepository
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Owner parity (2027-01): the Default Mew hero shows what upstream's hero shows. */
class MewDefaultHeroMetaRowsTest {
    @AfterTest
    fun reset() {
        NuvioEnhancedSettingsRepository.importPayload("{}")
    }

    private val friscoKing = MetaPreview(
        id = "tt0000001",
        type = "series",
        name = "Frisco King",
        releaseInfo = "2026-",
        imdbRating = "7.1",
        genres = listOf("Crime", "Drama"),
        status = "Returning Series",
        ageRating = "TV-MA",
        language = "en",
    )

    @Test
    fun rowsItemKeepsAgeRatingStatusAndLanguage() {
        val rows = mewDefaultHeroRowsItem(friscoKing, null, "series", listOf("Crime"), friscoKing.releaseInfo, "7.1")
        assertEquals("TV-MA", rows.ageRating)
        assertEquals("Returning Series", rows.status)
        assertEquals("en", rows.language)
        assertEquals("7.1", rows.imdbRating)
        assertEquals(listOf("Crime"), rows.genres)
        assertEquals("2026", rows.releaseInfo)
    }

    @Test
    fun rowsItemFillsGapsFromDetails() {
        val bare = friscoKing.copy(status = null, ageRating = null, language = null)
        val details = MetaDetails(
            id = bare.id,
            type = "series",
            name = bare.name,
            status = "Ended",
            ageRating = "TV-14",
            language = "ja",
            lastAirDate = "2013-09-29",
        )
        val rows = mewDefaultHeroRowsItem(bare, details, "series", listOf("Crime"), "2008", "9.5")
        assertEquals("TV-14", rows.ageRating)
        assertEquals("Ended", rows.status)
        assertEquals("ja", rows.language)
        assertEquals("2008–2013", rows.releaseInfo)
    }

    @Test
    fun yearRangeFormat() {
        assertEquals("2026", mewHeroReleaseLabel("2026-", "Returning Series", null))
        assertEquals("2026", mewHeroReleaseLabel("2026–", null, null))
        assertEquals("2008–2013", mewHeroReleaseLabel("2008 - 2013", "Ended", null))
        assertEquals("2008–2013", mewHeroReleaseLabel("2008-2013", null, null))
        assertEquals("2008–2013", mewHeroReleaseLabel("2008", "Ended", "2013-09-29"))
        assertEquals("2019", mewHeroReleaseLabel("2019-2019", null, null))
        assertEquals("2026-05-01", mewHeroReleaseLabel("2026-05-01", "Released", null))
        assertEquals("2026", mewHeroReleaseLabel("2026", null, null))
        assertEquals(null, mewHeroReleaseLabel("  ", null, null))
        assertFalse(mewHeroReleaseLabel("2026-", null, null)!!.endsWith("-"))
    }

    @Test
    fun seasonCountOnlyWhenCompactMetadataIsOff() {
        assertEquals(emptyList(), mewDefaultHeroExtras(true, listOf("Crime", "Drama"), "1 season"))
        assertEquals(listOf("Drama", "1 season"), mewDefaultHeroExtras(false, listOf("Crime", "Drama"), "1 season"))
    }

    @Test
    fun heroOverviewDefaultsOnAndKeepsUserChoice() {
        assertTrue(NuvioEnhancedSettingsRepository.importPayload("{}"))
        assertTrue(NuvioEnhancedSettingsRepository.uiState.value.showHeroOverview)
        assertTrue(
            NuvioEnhancedSettingsRepository.importPayload(
                """{"showHeroOverview": false, "heroOverviewUserConfigured": true}""",
            ),
        )
        assertFalse(NuvioEnhancedSettingsRepository.uiState.value.showHeroOverview)
    }
}
