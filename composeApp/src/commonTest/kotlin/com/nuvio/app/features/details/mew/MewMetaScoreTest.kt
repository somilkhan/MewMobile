package com.nuvio.app.features.details

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import com.nuvio.app.features.settings.MewMetaLayout

class MewMetaScoreTest {
    private val phone = MewDetailsContext(false, false, false, false, false, true, 1, ratingsAvailable = false)

    @Test
    fun scoreFirstWithoutRatingsBecomesTwoTier() {
        val r = resolveMewDetailsRender(MewDetailsLook(meta = MewMetaLayout.ScoreFirst), phone)
        assertEquals(MewMetaLayout.TwoTier, r.meta)
        assertTrue(MewDetailsAdjustment.ScoreFirstNeedsRatings in r.adjustments)
    }

    @Test
    fun scoreFirstKeptWithRatings() {
        val r = resolveMewDetailsRender(MewDetailsLook(meta = MewMetaLayout.ScoreFirst), phone.copy(ratingsAvailable = true))
        assertEquals(MewMetaLayout.ScoreFirst, r.meta)
    }

    @Test
    fun hasScoreRespectsRatingSettings() {
        val meta = MetaDetails(id = "tt1", type = "movie", name = "A", imdbRating = "7.4")
        assertTrue(meta.mewHasScore(showOverallRatings = true, isMdbListActive = false))
        assertFalse(meta.mewHasScore(showOverallRatings = false, isMdbListActive = false))
        assertFalse(meta.mewHasScore(showOverallRatings = true, isMdbListActive = true))
        assertFalse(meta.copy(imdbRating = "0").mewHasScore(true, false))
    }
}
