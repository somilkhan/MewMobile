package com.nuvio.app.features.home

import com.nuvio.app.features.settings.NuvioCloudStreamHomeMode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamHomeFabVisibilityTest {
    private fun show(hasAddons: Boolean, mode: NuvioCloudStreamHomeMode, plugins: Boolean = true, discovery: Boolean = true) =
        shouldShowCloudStreamHomeFab(
            hasAddonCatalogs = hasAddons,
            discoveryAllowed = discovery,
            mode = mode,
            pluginsEnabled = plugins,
        )

    @Test
    fun alwaysModeShowsFabEvenWithAddonCatalogs() {
        assertTrue(show(hasAddons = true, mode = NuvioCloudStreamHomeMode.Always))
    }

    @Test
    fun autoModeShowsFabOnlyWithoutAddonCatalogs() {
        assertTrue(show(hasAddons = false, mode = NuvioCloudStreamHomeMode.Auto))
        assertFalse(show(hasAddons = true, mode = NuvioCloudStreamHomeMode.Auto))
    }

    @Test
    fun offModeStoreFlavorsAndBlockedDiscoveryHideFab() {
        assertFalse(show(hasAddons = false, mode = NuvioCloudStreamHomeMode.Off))
        assertFalse(show(hasAddons = false, mode = NuvioCloudStreamHomeMode.Always, plugins = false))
        assertFalse(show(hasAddons = false, mode = NuvioCloudStreamHomeMode.Always, discovery = false))
    }
}
