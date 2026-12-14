package com.nuvio.app.features.settings

import com.nuvio.app.core.ui.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_brand_logo

class AppIconOptionTest {
    @Test
    fun primaryIconUsesPlatformDefault() {
        assertEquals(null, AppIconOption.ORIGINAL.platformName)
        assertEquals(AppIconOption.ORIGINAL, AppIconOption.fromPlatformName(null))
    }

    @Test
    fun alternateIconNamesRoundTrip() {
        AppIconOption.entries.drop(1).forEach { icon ->
            assertEquals(icon, AppIconOption.fromPlatformName(icon.platformName))
        }
    }

    @Test
    fun shortlistedCatalogueContainsSevenIcons() {
        assertEquals(7, AppIconOption.entries.size)
    }

    @Test
    fun unknownIconFallsBackToOriginal() {
        assertEquals(AppIconOption.ORIGINAL, AppIconOption.fromPlatformName("UnknownIcon"))
    }

    @Test
    fun wordmarkIsAlwaysTheMewBrandLogo() {
        // Mew hook: upstream Nuvio wordmark artwork must never surface, whatever
        // icon or theme is selected.
        AppIconOption.entries.forEach { icon ->
            assertEquals(Res.drawable.mew_brand_logo, icon.wordmarkResource)
        }
        assertEquals(
            Res.drawable.mew_brand_logo,
            AppTheme.GOLD.wordmarkResource(AppIconOption.COPPER),
        )
    }
}
