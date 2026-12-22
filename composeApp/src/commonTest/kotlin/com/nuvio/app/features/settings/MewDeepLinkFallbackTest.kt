package com.nuvio.app.features.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class MewDeepLinkFallbackTest {
    @Test
    fun disabledMewPageResolvesToTheHub() {
        assertEquals(
            SettingsPage.NuvioEnhanced,
            resolveDeepLinkTarget(
                target = SettingsPage.MewDiagnostics,
                isEnabled = { false },
                isMewPage = { it == SettingsPage.MewDiagnostics },
            ),
        )
    }

    @Test
    fun enabledPageKeepsItself() {
        assertEquals(
            SettingsPage.MewDiagnostics,
            resolveDeepLinkTarget(
                target = SettingsPage.MewDiagnostics,
                isEnabled = { true },
                isMewPage = { it == SettingsPage.MewDiagnostics },
            ),
        )
    }

    @Test
    fun disabledNonMewPageKeepsTheRootFallback() {
        assertEquals(
            SettingsPage.Root,
            resolveDeepLinkTarget(
                target = SettingsPage.CloudStream,
                isEnabled = { false },
                isMewPage = { false },
            ),
        )
    }
}
