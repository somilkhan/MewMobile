package com.nuvio.app.features.settings

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.nuvio.app.core.ui.MewMotionIntensity
import com.nuvio.app.core.ui.MewPerformanceMode
import com.nuvio.app.core.ui.MewSkeletonStyle
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// G-11 Presets (DECISIONS D4). A preset is a complete look: it starts from the Classic look (keeping ui prefs,
// saved looks and snapshots) and sets only look fields; motion intensity (M1) is always explicit.
// Applying also returns the Mew-owned legacy hero / cinematic switches to off so the preset's heroes show.

internal enum class MewStudioPreset(
    val titleRes: StringResource,
    val descriptionRes: StringResource,
    private val build: (MewStudioSettings) -> MewStudioSettings,
) {
    Classic(Res.string.mew_studio_preset_classic, Res.string.mew_studio_preset_classic_desc, { it }),
    Premiere(Res.string.mew_studio_preset_premiere, Res.string.mew_studio_preset_premiere_desc, {
        it.copy(
            hero = it.hero.copy(style = MewHeroStyle.LogoCollapse),
            cards = it.cards.copy(style = MewCardStyle.ArtOnly),
            rows = it.rows.copy(style = MewRowStyle.CentrePeek),
            details = it.details.copy(hero = MewDetailsHeroStyle.CentredLogo, body = MewDetailsBodyStyle.Magazine),
            meta = it.meta.copy(layout = MewMetaLayout.TwoTier),
            motion = it.motion.copy(intensity = MewMotionIntensity.Expressive),
        )
    }),
    Glass(Res.string.mew_studio_preset_glass, Res.string.mew_studio_preset_glass_desc, {
        it.copy(
            hero = it.hero.copy(style = MewHeroStyle.Filmstrip),
            cards = it.cards.copy(style = MewCardStyle.CaptionStrip),
            nav = it.nav.copy(style = MewNavStyle.IconDock),
            details = it.details.copy(hero = MewDetailsHeroStyle.ImmersiveSheet, body = MewDetailsBodyStyle.GroupedCards),
            meta = it.meta.copy(layout = MewMetaLayout.ChipRow),
            motion = it.motion.copy(intensity = MewMotionIntensity.Standard),
        )
    }),
    Midnight(Res.string.mew_studio_preset_midnight, Res.string.mew_studio_preset_midnight_desc, {
        it.copy(
            hero = it.hero.copy(style = MewHeroStyle.Marquee),
            cards = it.cards.copy(style = MewCardStyle.MetaLine),
            nav = it.nav.copy(style = MewNavStyle.SplitSearch),
            details = it.details.copy(hero = MewDetailsHeroStyle.FixedBackdrop),
            meta = it.meta.copy(layout = MewMetaLayout.DotLine),
            motion = it.motion.copy(intensity = MewMotionIntensity.Standard),
        )
    }),
    Minimal(Res.string.mew_studio_preset_minimal, Res.string.mew_studio_preset_minimal_desc, {
        it.copy(
            hero = it.hero.copy(style = MewHeroStyle.SplitSpotlight),
            cards = it.cards.copy(style = MewCardStyle.ArtOnly),
            nav = it.nav.copy(style = MewNavStyle.MinimalUnderline),
            details = it.details.copy(hero = MewDetailsHeroStyle.CompactBanner),
            meta = it.meta.copy(layout = MewMetaLayout.Minimal),
            motion = it.motion.copy(intensity = MewMotionIntensity.Reduced),
        )
    }),
    Gallery(Res.string.mew_studio_preset_gallery, Res.string.mew_studio_preset_gallery_desc, {
        it.copy(
            hero = it.hero.copy(style = MewHeroStyle.Mosaic),
            cards = it.cards.copy(style = MewCardStyle.CaptionOverlay),
            rows = it.rows.copy(style = MewRowStyle.Wall),
            details = it.details.copy(hero = MewDetailsHeroStyle.Gallery),
            meta = it.meta.copy(layout = MewMetaLayout.ChipRow),
            motion = it.motion.copy(intensity = MewMotionIntensity.Standard),
        )
    }),
    Spotlight(Res.string.mew_studio_preset_spotlight, Res.string.mew_studio_preset_spotlight_desc, {
        it.copy(
            hero = it.hero.copy(style = MewHeroStyle.PeekCarousel),
            cards = it.cards.copy(style = MewCardStyle.Ambient),
            rows = it.rows.copy(style = MewRowStyle.SpotlightFirst, topTen = MewTopTen.FirstRow),
            details = it.details.copy(hero = MewDetailsHeroStyle.PosterSplit),
            motion = it.motion.copy(intensity = MewMotionIntensity.Expressive),
        )
    }),
    EasyView(Res.string.mew_studio_preset_easy, Res.string.mew_studio_preset_easy_desc, {
        it.copy(
            cards = it.cards.copy(style = MewCardStyle.CaptionStrip),
            rows = it.rows.copy(
                titleLines = MewCardTitleLines.Two,
                spacing = MewRowSpacing.Airy,
                headerStyle = MewRowHeaderStyle.Large,
            ),
            details = it.details.copy(
                heroKnobs = it.details.heroKnobs.copy(actions = MewDetailsActions.Stacked, overviewLength = MewOverviewLength.Full),
            ),
            meta = it.meta.copy(layout = MewMetaLayout.DotLine),
            motion = it.motion.copy(intensity = MewMotionIntensity.Reduced),
        )
    }),
    Lite(Res.string.mew_studio_preset_lite, Res.string.mew_studio_preset_lite_desc, {
        it.copy(
            motion = it.motion.copy(
                intensity = MewMotionIntensity.Reduced,
                performance = MewPerformanceMode.Lite,
                skeleton = MewSkeletonStyle.Static,
            ),
        )
    }),
    ;

    /** [current] with its look replaced by this preset (ui prefs, saved looks and snapshots kept). */
    fun applyTo(current: MewStudioSettings): MewStudioSettings = build(current.withoutLook())

    fun isApplied(current: MewStudioSettings, legacy: NuvioEnhancedSettingsUiState): Boolean =
        applyTo(current) == current.copy(schemaVersion = MewStudioSettings.CURRENT_SCHEMA_VERSION) &&
            !legacy.originalNuvioHeroBannerEnabled && !legacy.posterArtHeroEnabled &&
            !legacy.streamingShowcaseHeroEnabled && !legacy.cinematicDetailHeaderEnabled
}

internal fun mewApplyStudioPreset(preset: MewStudioPreset) {
    MewStudioSettingsRepository.update { preset.applyTo(it) }
    val legacy = NuvioEnhancedSettingsRepository
    legacy.setOriginalNuvioHeroBannerEnabled(false)
    legacy.setPosterArtHeroEnabled(false)
    legacy.setStreamingShowcaseHeroEnabled(false)
    legacy.setCinematicDetailHeaderEnabled(false)
}

internal object MewStudioPresetsPage : MewStudioCategoryPage {
    override val page: SettingsPage = SettingsPage.MewStudioPresets
    override val titleRes: StringResource = Res.string.mew_studio_page_presets
    override val descriptionRes: StringResource = Res.string.mew_studio_page_presets_desc
    override val icon: ImageVector get() = Icons.Rounded.AutoAwesome
    override val group: MewStudioCategoryGroup get() = MewStudioCategoryGroup.Global
    override val lookKeys: List<String> = emptyList()
    override val hasPreview: Boolean get() = false

    override val options: List<MewStudioOption> = listOf(
        MewStudioOption("G-11", Res.string.mew_studio_page_presets),
    )

    @Composable
    override fun summary(resolved: MewStudioResolved): String? =
        MewStudioPreset.entries.firstOrNull { it != MewStudioPreset.Classic && it.isApplied(resolved.stored, resolved.legacy) }
            ?.let { stringResource(it.titleRes) }

    @Composable
    override fun Preview(resolved: MewStudioResolved, modifier: Modifier) = Unit

    @Composable
    override fun Content(scope: MewStudioPageScope) {
        SettingsGroup(isTablet = scope.isTablet) {
            MewStudioPreset.entries.forEach { preset ->
                val applied = preset.isApplied(scope.stored, scope.legacy)
                SettingsNavigationRow(
                    title = stringResource(preset.titleRes),
                    description = stringResource(preset.descriptionRes),
                    isTablet = scope.isTablet,
                    highlighted = applied,
                    trailingContent = if (applied) {
                        { MewPresetAppliedMark() }
                    } else {
                        null
                    },
                    onClick = { mewApplyStudioPreset(preset) },
                )
            }
        }
        SettingsGroup(isTablet = scope.isTablet) {
            SettingsNavigationRow(
                title = stringResource(Res.string.mew_studio_preset_reset_all),
                description = stringResource(Res.string.mew_studio_preset_reset_all_desc),
                icon = Icons.Rounded.RestartAlt,
                isTablet = scope.isTablet,
                onClick = { mewApplyStudioPreset(MewStudioPreset.Classic) },
            )
        }
    }
}

@Composable
private fun RowScope.MewPresetAppliedMark() {
    Icon(
        imageVector = Icons.Rounded.CheckCircle,
        contentDescription = stringResource(Res.string.mew_studio_preset_applied),
        tint = MaterialTheme.colorScheme.primary,
    )
}
