package com.nuvio.app.features.home

import com.nuvio.app.features.settings.NuvioEnhancedSettingsUiState
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MewDeadOptionGatesTest {
    @Test
    fun smartShelvesHiddenByDefault() {
        assertFalse(NuvioEnhancedSettingsUiState().mewSmartShelvesVisible())
    }

    @Test
    fun smartShelvesVisibleWhenEnabled() {
        assertTrue(NuvioEnhancedSettingsUiState(smartShelvesEnabled = true).mewSmartShelvesVisible())
    }

    @Test
    fun smartShelvesRespectQuietHomeAndMasterSwitch() {
        assertFalse(
            NuvioEnhancedSettingsUiState(smartShelvesEnabled = true, quietHomeModeEnabled = true)
                .mewSmartShelvesVisible(),
        )
        assertFalse(
            NuvioEnhancedSettingsUiState(smartShelvesEnabled = true, enhancedHomeFeaturesEnabled = false)
                .mewSmartShelvesVisible(),
        )
    }
}
