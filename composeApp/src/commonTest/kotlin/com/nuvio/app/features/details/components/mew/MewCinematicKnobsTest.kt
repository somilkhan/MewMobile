package com.nuvio.app.features.details.components

import androidx.compose.ui.unit.dp
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.details.MetaPerson
import com.nuvio.app.features.settings.MewCinematicLayout
import com.nuvio.app.features.details.MewDetailsContext
import com.nuvio.app.features.details.MewDetailsLook
import com.nuvio.app.features.settings.MewBandHeight
import com.nuvio.app.features.details.resolveMewDetailsRender
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MewCinematicKnobsTest {
    private val ctx = MewDetailsContext(false, false, false, cinematicHeaderEnabled = true, isSeries = false, hasBackdrop = true, galleryImageCount = 1, ratingsAvailable = false)
    private val meta = MetaDetails(id = "tt3", type = "movie", name = "M", poster = "p", logo = "l")

    @Test
    fun classicKeepsUpstreamHeight() {
        assertEquals(230.dp, mewCinematicBandHeight(230.dp, 400.dp, MewCinematicLayout.Classic, MewDetailsLook()))
    }

    @Test
    fun letterboxIsScopeRatioAndHeightKnobScales() {
        val h = mewCinematicBandHeight(230.dp, 478.dp, MewCinematicLayout.Letterbox, MewDetailsLook())
        assertEquals(200f, h.value, 0.5f)
        val tall = mewCinematicBandHeight(230.dp, 400.dp, MewCinematicLayout.Classic, MewDetailsLook(cinematicHeight = MewBandHeight.Tall))
        assertTrue(tall > 230.dp)
    }

    @Test
    fun creditsWithoutCrewFallsBackToClassic() {
        val render = resolveMewDetailsRender(MewDetailsLook(cinematicLayout = MewCinematicLayout.Credits), ctx)
        assertEquals(MewCinematicLayout.Classic, mewEffectiveCinematicLayout(render, meta))
        val withCast = meta.copy(cast = listOf(MetaPerson("A"), MetaPerson("B"), MetaPerson("C"), MetaPerson("D")), director = listOf("X"))
        assertEquals(MewCinematicLayout.Credits, mewEffectiveCinematicLayout(render, withCast))
        val lines = mewCreditLines(withCast, "Directed by", "Written by", "Starring")
        assertEquals(listOf("Directed by" to "X", "Starring" to "A, B, C"), lines)
    }

    @Test
    fun spotlightNeedsLogo() {
        val render = resolveMewDetailsRender(MewDetailsLook(cinematicLayout = MewCinematicLayout.LogoSpotlight), ctx)
        assertEquals(MewCinematicLayout.LogoSpotlight, mewEffectiveCinematicLayout(render, meta))
        assertEquals(MewCinematicLayout.Classic, mewEffectiveCinematicLayout(render, meta.copy(logo = null)))
    }
}
