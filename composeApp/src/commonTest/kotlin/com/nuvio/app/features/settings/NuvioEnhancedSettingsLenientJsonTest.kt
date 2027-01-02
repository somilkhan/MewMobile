package com.nuvio.app.features.settings

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NuvioEnhancedSettingsLenientJsonTest {
    @AfterTest
    fun reset() {
        NuvioEnhancedSettingsRepository.importPayload("{}")
    }

    @Test
    fun unknownEnumValueOnlyResetsThatField() {
        val payload = """
            {
              "heroDisplayMode": "Wobbly",
              "cinematicHeaderContentMode": "FutureMode",
              "posterArtHeroEnabled": true,
              "seasonBatchDownloadEnabled": true,
              "releaseRadarWindowDays": 14,
              "someFieldFromANewerBuild": {"x": 1}
            }
        """.trimIndent()

        assertTrue(NuvioEnhancedSettingsRepository.importPayload(payload))
        val state = NuvioEnhancedSettingsRepository.uiState.value
        assertEquals(NuvioHeroDisplayMode.Balanced, state.heroDisplayMode)
        assertEquals(CinematicHeaderContentMode.Productions, state.cinematicHeaderContentMode)
        assertTrue(state.posterArtHeroEnabled)
        assertTrue(state.seasonBatchDownloadEnabled)
        assertEquals(14, state.releaseRadarWindowDays)
    }

    @Test
    fun nullForNonNullableFieldFallsBackToDefault() {
        assertTrue(
            NuvioEnhancedSettingsRepository.importPayload(
                """{"heroArtworkSource": null, "showHeroRatings": false}""",
            ),
        )
        val state = NuvioEnhancedSettingsRepository.uiState.value
        assertEquals(NuvioHeroArtworkSource.Backdrop, state.heroArtworkSource)
        assertEquals(false, state.showHeroRatings)
    }
}
