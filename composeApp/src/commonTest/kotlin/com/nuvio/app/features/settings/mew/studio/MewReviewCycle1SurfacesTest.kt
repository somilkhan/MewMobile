package com.nuvio.app.features.settings

import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.MewMetaFormat
import com.nuvio.app.core.ui.MewMetaToken
import com.nuvio.app.core.ui.MewPickerMinTileWidth
import com.nuvio.app.core.ui.mewPickerTileWidth
import com.nuvio.app.features.details.MewDetailsContext
import com.nuvio.app.features.details.MewDetailsLook
import com.nuvio.app.features.details.components.MewImmersiveMinStage
import com.nuvio.app.features.details.components.MewMagazineTitleBottom
import com.nuvio.app.features.details.components.mewImmersiveStageHeight
import com.nuvio.app.features.details.components.mewMagazineFactParts
import com.nuvio.app.features.details.resolveMewDetailsRender
import com.nuvio.app.features.home.MEW_STUDIO_NAV_STYLES
import com.nuvio.app.features.home.MewBackdropCardRadius
import com.nuvio.app.features.home.MewSplitNavOrbGap
import com.nuvio.app.features.home.mewHeroFactLine
import com.nuvio.app.features.home.mewMetaLineCardLine
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Design review cycle 1 (docs/review/VERDICTS.md on notes/design-review): surfaces REMOVE + REDESIGN rules. */
class MewReviewCycle1SurfacesTest {

    // ------------------------------------------------------------ REMOVE: Color field → Poster split

    @Test
    fun storedColorFieldRendersAndMigratesToPosterSplit() {
        val stored = Json.decodeFromString(MewDetailsHeroStyleSerializer, "\"color_field\"")
        assertEquals(MewDetailsHeroStyle.ColorField, stored) // old id still decodes
        assertEquals(MewDetailsHeroStyle.PosterSplit, stored.canonical())
        assertFalse(MewDetailsHeroStyle.ColorField in MEW_STUDIO_DETAILS_HEROES)
        val r = resolveMewDetailsRender(MewDetailsLook(hero = MewDetailsHeroStyle.ColorField), phone)
        assertEquals(MewDetailsHeroStyle.PosterSplit, r.hero)
    }

    @Test
    fun noBackdropFallsBackToPosterSplitNotColorField() {
        listOf(MewDetailsHeroStyle.ImmersiveSheet, MewDetailsHeroStyle.PosterSplit).forEach { hero ->
            val r = resolveMewDetailsRender(MewDetailsLook(hero = hero), phone.copy(hasBackdrop = false))
            assertEquals(MewDetailsHeroStyle.PosterSplit, r.hero)
        }
    }

    // ------------------------------------------------------------ REMOVE: Minimal underline → Expanding label

    @Test
    fun storedMinimalUnderlineRendersAsExpandingLabel() {
        val stored = Json.decodeFromString(MewNavStyleSerializer, "\"minimal_underline\"")
        assertEquals(MewNavStyle.MinimalUnderline, stored)
        assertEquals(MewNavStyle.ExpandingLabel, stored.canonical())
        assertFalse(MewNavStyle.MinimalUnderline in MEW_STUDIO_NAV_STYLES)
        assertEquals(listOf(MewNavStyle.ExpandingLabel, MewNavStyle.SplitSearch), MEW_STUDIO_NAV_STYLES)
    }

    @Test
    fun migrationRewritesRemovedIdsOnceAndLeavesOthers() {
        val old = MewStudioSettings(
            hero = MewHeroStudio(style = MewHeroStyle.SplitSpotlight),
            details = MewDetailsStudio(hero = MewDetailsHeroStyle.ColorField),
            nav = MewNavStudio(style = MewNavStyle.MinimalUnderline),
        ).let { it.copy(ui = it.ui.copy(migrationLevel = MewStudioMigrations.UNIFIED_HUB)) }
        assertTrue(MewStudioMigrations.needsMigration(old))
        val legacy = NuvioEnhancedSettingsUiState()
        val migrated = MewStudioMigrations.migrate(old, legacy)
        assertEquals(MewHeroStyle.PeekCarousel, migrated.hero.style)
        assertEquals(MewDetailsHeroStyle.PosterSplit, migrated.details.hero)
        assertEquals(MewNavStyle.ExpandingLabel, migrated.nav.style)
        assertEquals(MewStudioMigrations.REVIEW_CYCLE_1, migrated.ui.migrationLevel)
        assertFalse(MewStudioMigrations.needsMigration(migrated))
        assertEquals(migrated, MewStudioCodec.decode(MewStudioCodec.encode(migrated)))

        val kept = MewStudioSettings(details = MewDetailsStudio(hero = MewDetailsHeroStyle.Magazine))
        assertEquals(MewDetailsHeroStyle.Magazine, MewStudioMigrations.migrate(kept, legacy).details.hero)
    }

    @Test
    fun minimalPresetNoLongerPicksARemovedNav() {
        MewStudioPreset.entries.forEach { preset ->
            val applied = preset.applyTo(MewStudioSettings())
            assertTrue(applied.nav.style == MewNavStyle.Classic || applied.nav.style.canonical() in MEW_STUDIO_NAV_STYLES, preset.name)
            assertTrue(applied.nav.style != MewNavStyle.MinimalUnderline, preset.name)
            // Presets may keep premium-pass stored ids (e.g. centred_logo); what renders is canonical().
            assertTrue(applied.details.hero.canonical() in MEW_STUDIO_DETAILS_HEROES, preset.name)
            assertTrue(applied.details.hero != MewDetailsHeroStyle.ColorField, preset.name)
        }
    }

    // ------------------------------------------------------------ X3 / Magazine / Immersive / cards

    @Test
    fun detailsReleaseRangesUseEnDash() {
        assertEquals("2008–2013", MewMetaFormat.normalizeYearRange("2008 - 2013"))
        assertEquals("2019–", MewMetaFormat.normalizeYearRange("2019 -"))
        assertEquals("2026", MewMetaFormat.normalizeYearRange("2026"))
        assertEquals("TBA", MewMetaFormat.normalizeYearRange("TBA"))
    }

    @Test
    fun magazineFactRowIsYearTypeRating() {
        assertEquals("2026 · Movie · IMDb 6.5", mewHeroFactLine(mewMagazineFactParts("2026", "Movie", "6.5")))
        assertEquals("2026 · IMDb 6.5", mewHeroFactLine(mewMagazineFactParts("2026", null, "6.5")))
        assertEquals("", mewHeroFactLine(mewMagazineFactParts(null, " ", null)))
        assertTrue(MewMagazineTitleBottom in 0.64f..0.72f)
    }

    @Test
    fun immersiveStageLeavesPlayAndActionsVisible() {
        // viewport − (56 + 16 + 64 + 16) − nav inset
        assertEquals(800.dp - 152.dp - 24.dp, mewImmersiveStageHeight(800.dp, 24.dp, 1f))
        assertEquals(MewImmersiveMinStage, mewImmersiveStageHeight(400.dp, 48.dp, 1f))
        // The height knob only shrinks (factor capped at 1) and never below 280dp.
        assertEquals(800.dp - 152.dp - 24.dp, mewImmersiveStageHeight(800.dp, 24.dp, 1.3f))
        assertEquals(280.dp, MewImmersiveMinStage)
    }

    @Test
    fun metaLineCardSecondLineIsYearThenImdb() {
        val tokens = listOf(
            MewMetaToken(MewMetaToken.Kind.Rating, "6.5"),
            MewMetaToken(MewMetaToken.Kind.Year, "2026"),
            MewMetaToken(MewMetaToken.Kind.Runtime, "98 min"),
        )
        assertEquals("2026 · IMDb 6.5", mewMetaLineCardLine(tokens, showYear = true, showRating = true))
        assertEquals("2026", mewMetaLineCardLine(tokens, showYear = true, showRating = false))
        assertEquals("", mewMetaLineCardLine(emptyList(), showYear = true, showRating = true))
        assertEquals(12.dp, MewBackdropCardRadius)
    }

    @Test
    fun pickerTilesAreWideEnoughAndPeek() {
        val w = mewPickerTileWidth(360.dp, 4.dp, 12.dp)
        assertTrue(w >= MewPickerMinTileWidth)
        val tablet = mewPickerTileWidth(700.dp, 4.dp, 12.dp)
        assertEquals((700.dp - 8.dp - 24.dp) / 2.2f, tablet)
        assertEquals(8.dp, MewSplitNavOrbGap)
    }

    @Test
    fun hubBottomClearsThePill() {
        assertEquals(MewHubPillHeight + 16.dp + 24.dp, mewHubBottomClearance(24.dp))
    }

    private val phone = MewDetailsContext(
        isTabletLayout = false,
        isLandscape = false,
        tabLayout = false,
        cinematicHeaderEnabled = false,
        isSeries = false,
        hasBackdrop = true,
        galleryImageCount = 0,
        ratingsAvailable = true,
    )
}
