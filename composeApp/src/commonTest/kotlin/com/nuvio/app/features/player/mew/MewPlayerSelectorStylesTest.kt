package com.nuvio.app.features.player

import com.nuvio.app.features.settings.NuvioAudioSelectorStyle
import com.nuvio.app.features.settings.NuvioSubtitleSelectorStyle
import kotlin.test.Test
import kotlin.test.assertEquals

class MewPlayerSelectorStylesTest {
    @Test
    fun defaultStylesKeepUpstreamModals() {
        val styles = mewPlayerSelectorStyles(
            NuvioSubtitleSelectorStyle.Enhanced,
            NuvioAudioSelectorStyle.Enhanced,
        )
        assertEquals(MewPlayerSelectorStyles(standardSubtitleRail = false, standardAudioRail = false), styles)
    }

    @Test
    fun standardStylesAreIndependent() {
        assertEquals(
            MewPlayerSelectorStyles(standardSubtitleRail = true, standardAudioRail = false),
            mewPlayerSelectorStyles(NuvioSubtitleSelectorStyle.Nuvio, NuvioAudioSelectorStyle.Enhanced),
        )
        assertEquals(
            MewPlayerSelectorStyles(standardSubtitleRail = false, standardAudioRail = true),
            mewPlayerSelectorStyles(NuvioSubtitleSelectorStyle.Enhanced, NuvioAudioSelectorStyle.Nuvio),
        )
    }
}
