package com.nuvio.app.features.settings

// Foundation-owned global category pages (OPTION_MATRIX §12). Generated layout, hand-checked: every knob has
// a registry option (id = QA id), a Changed dot, and a consumer listed in OPTION_MATRIX.

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.nuvio.app.core.ui.MewCardPress
import com.nuvio.app.core.ui.MewCarouselSnap
import com.nuvio.app.core.ui.MewDetailsEntrance
import com.nuvio.app.core.ui.MewFabExpand
import com.nuvio.app.core.ui.MewHapticsLevel
import com.nuvio.app.core.ui.MewHeroTransition
import com.nuvio.app.core.ui.MewMotionIntensity
import com.nuvio.app.core.ui.MewNavPillBehavior
import com.nuvio.app.core.ui.MewNavTransition
import com.nuvio.app.core.ui.MewPerformanceMode
import com.nuvio.app.core.ui.MewSheetPresentation
import com.nuvio.app.core.ui.MewSkeletonStyle
import com.nuvio.app.core.ui.MewStateTransition
import com.nuvio.app.core.ui.MewStudioChoice
import com.nuvio.app.core.ui.MewStudioChoiceRow
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal fun MewDensity.studioLabel(): StringResource = when (this) {
    MewDensity.Comfortable -> Res.string.mew_studio_type_density_comfortable
    MewDensity.Compact -> Res.string.mew_studio_type_density_compact
    MewDensity.Spacious -> Res.string.mew_studio_type_density_spacious
}

internal fun MewDisplayFace.studioLabel(): StringResource = when (this) {
    MewDisplayFace.Classic -> Res.string.mew_studio_classic
    MewDisplayFace.CondensedCaps -> Res.string.mew_studio_type_face_condensed
    MewDisplayFace.LightLarge -> Res.string.mew_studio_type_face_light
    MewDisplayFace.SerifDisplay -> Res.string.mew_studio_type_face_serif
}

internal fun MewHeaderCase.studioLabel(): StringResource = when (this) {
    MewHeaderCase.AsIs -> Res.string.mew_studio_type_header_as_is
    MewHeaderCase.SmallCaps -> Res.string.mew_studio_type_header_small_caps
}

internal fun MewVignette.studioLabel(): StringResource = when (this) {
    MewVignette.Off -> Res.string.mew_studio_fx_off
    MewVignette.Soft -> Res.string.mew_studio_fx_soft
    MewVignette.Strong -> Res.string.mew_studio_fx_strong
}

internal fun MewTextScrim.studioLabel(): StringResource = when (this) {
    MewTextScrim.Auto -> Res.string.mew_studio_fx_scrim_auto
    MewTextScrim.Always -> Res.string.mew_studio_fx_scrim_always
    MewTextScrim.Off -> Res.string.mew_studio_fx_off
    MewTextScrim.ProgressiveBlur -> Res.string.mew_studio_fx_scrim_blur
}

internal fun MewAccentSource.studioLabel(): StringResource = when (this) {
    MewAccentSource.Theme -> Res.string.mew_studio_fx_accent_theme
    MewAccentSource.Artwork -> Res.string.mew_studio_fx_accent_artwork
}

internal fun MewPerformanceMode.studioLabel(): StringResource = when (this) {
    MewPerformanceMode.Auto -> Res.string.mew_studio_fx_performance_auto
    MewPerformanceMode.Full -> Res.string.mew_studio_fx_performance_full
    MewPerformanceMode.Lite -> Res.string.mew_studio_fx_performance_lite
}

internal fun MewMotionIntensity.studioLabel(): StringResource = when (this) {
    MewMotionIntensity.Classic -> Res.string.mew_studio_classic
    MewMotionIntensity.Off -> Res.string.mew_studio_mo_off
    MewMotionIntensity.Reduced -> Res.string.mew_studio_mo_reduced
    MewMotionIntensity.Standard -> Res.string.mew_studio_mo_standard
    MewMotionIntensity.Expressive -> Res.string.mew_studio_mo_expressive
}

internal fun MewNavPillBehavior.studioLabel(): StringResource = when (this) {
    MewNavPillBehavior.Classic -> Res.string.mew_studio_classic
    MewNavPillBehavior.ScrollLinkedShrink -> Res.string.mew_studio_mo_nav_pill_shrink
    MewNavPillBehavior.HideOnScroll -> Res.string.mew_studio_mo_nav_pill_hide
    MewNavPillBehavior.MinimizeToOrb -> Res.string.mew_studio_mo_nav_pill_orb
    MewNavPillBehavior.Recede -> Res.string.mew_studio_mo_nav_pill_recede
    MewNavPillBehavior.Pinned -> Res.string.mew_studio_mo_nav_pill_pinned
}

internal fun MewHeroTransition.studioLabel(): StringResource = when (this) {
    MewHeroTransition.Classic -> Res.string.mew_studio_classic
    MewHeroTransition.Dissolve -> Res.string.mew_studio_mo_hero_dissolve
    MewHeroTransition.ParallaxDepth -> Res.string.mew_studio_mo_hero_parallax
    MewHeroTransition.WipeReveal -> Res.string.mew_studio_mo_hero_wipe
    MewHeroTransition.DepthStack -> Res.string.mew_studio_mo_hero_stack
    MewHeroTransition.KenBurns -> Res.string.mew_studio_mo_hero_kenburns
}

internal fun MewCardPress.studioLabel(): StringResource = when (this) {
    MewCardPress.Classic -> Res.string.mew_studio_classic
    MewCardPress.Sink -> Res.string.mew_studio_mo_card_sink
    MewCardPress.Lift -> Res.string.mew_studio_mo_card_lift
    MewCardPress.Tilt -> Res.string.mew_studio_mo_card_tilt
    MewCardPress.GlowRing -> Res.string.mew_studio_mo_card_glow
    MewCardPress.Dim -> Res.string.mew_studio_mo_card_dim
}

internal fun MewCarouselSnap.studioLabel(): StringResource = when (this) {
    MewCarouselSnap.Classic -> Res.string.mew_studio_classic
    MewCarouselSnap.SnapToStart -> Res.string.mew_studio_mo_carousel_start
    MewCarouselSnap.CenterPeek -> Res.string.mew_studio_mo_carousel_center
    MewCarouselSnap.Paged -> Res.string.mew_studio_mo_carousel_paged
    MewCarouselSnap.MomentumProjected -> Res.string.mew_studio_mo_carousel_momentum
}

internal fun MewSheetPresentation.studioLabel(): StringResource = when (this) {
    MewSheetPresentation.Classic -> Res.string.mew_studio_classic
    MewSheetPresentation.SpringSheet -> Res.string.mew_studio_mo_sheet_spring
    MewSheetPresentation.RecedeStack -> Res.string.mew_studio_mo_sheet_recede
    MewSheetPresentation.AnchoredPop -> Res.string.mew_studio_mo_sheet_anchored
    MewSheetPresentation.FadeScale -> Res.string.mew_studio_mo_sheet_fade
}

internal fun MewDetailsEntrance.studioLabel(): StringResource = when (this) {
    MewDetailsEntrance.Classic -> Res.string.mew_studio_classic
    MewDetailsEntrance.PosterMorph -> Res.string.mew_studio_mo_details_morph
    MewDetailsEntrance.Rise -> Res.string.mew_studio_mo_details_rise
    MewDetailsEntrance.Curtain -> Res.string.mew_studio_mo_details_curtain
    MewDetailsEntrance.ZoomFromCard -> Res.string.mew_studio_mo_details_zoom
    MewDetailsEntrance.Fade -> Res.string.mew_studio_mo_details_fade
}

internal fun MewFabExpand.studioLabel(): StringResource = when (this) {
    MewFabExpand.Classic -> Res.string.mew_studio_classic
    MewFabExpand.SpeedDial -> Res.string.mew_studio_mo_fab_dial
    MewFabExpand.RadialArc -> Res.string.mew_studio_mo_fab_radial
    MewFabExpand.MorphToPanel -> Res.string.mew_studio_mo_fab_panel
    MewFabExpand.PillExtend -> Res.string.mew_studio_mo_fab_pill
}

internal fun MewStateTransition.studioLabel(): StringResource = when (this) {
    MewStateTransition.Classic -> Res.string.mew_studio_classic
    MewStateTransition.Crossfade -> Res.string.mew_studio_mo_state_crossfade
    MewStateTransition.SlideFade -> Res.string.mew_studio_mo_state_slide
    MewStateTransition.BlurCrossfade -> Res.string.mew_studio_mo_state_blur
    MewStateTransition.ScaleFade -> Res.string.mew_studio_mo_state_scale
    MewStateTransition.Instant -> Res.string.mew_studio_mo_state_instant
}

internal fun MewSkeletonStyle.studioLabel(): StringResource = when (this) {
    MewSkeletonStyle.Classic -> Res.string.mew_studio_classic
    MewSkeletonStyle.Pulse -> Res.string.mew_studio_mo_skeleton_pulse
    MewSkeletonStyle.Wave -> Res.string.mew_studio_mo_skeleton_wave
    MewSkeletonStyle.Glint -> Res.string.mew_studio_mo_skeleton_glint
    MewSkeletonStyle.Static -> Res.string.mew_studio_mo_skeleton_static
}

internal fun MewHapticsLevel.studioLabel(): StringResource = when (this) {
    MewHapticsLevel.Classic -> Res.string.mew_studio_classic
    MewHapticsLevel.Off -> Res.string.mew_studio_mo_off
    MewHapticsLevel.Subtle -> Res.string.mew_studio_mo_haptics_subtle
    MewHapticsLevel.Standard -> Res.string.mew_studio_mo_haptics_standard
    MewHapticsLevel.Rich -> Res.string.mew_studio_mo_haptics_rich
}

internal fun MewNavTransition.studioLabel(): StringResource = when (this) {
    MewNavTransition.Classic -> Res.string.mew_studio_classic
    MewNavTransition.Slide -> Res.string.mew_studio_mo_nav_slide
    MewNavTransition.FadeThrough -> Res.string.mew_studio_mo_nav_fade_through
    MewNavTransition.SharedAxisZ -> Res.string.mew_studio_mo_nav_axis
    MewNavTransition.Lift -> Res.string.mew_studio_mo_nav_lift
}

internal object MewStudioTypographyPage : MewStudioCategoryPage {
    override val knobTileShape: com.nuvio.app.core.ui.MewPickerTileShape get() = com.nuvio.app.core.ui.MewPickerTileShape.LandscapeMini
    override val page: SettingsPage = SettingsPage.MewStudioTypography
    override val titleRes: StringResource = Res.string.mew_studio_page_typography
    override val descriptionRes: StringResource = Res.string.mew_studio_page_typography_desc
    override val icon: ImageVector get() = Icons.Rounded.TextFields
    override val group: MewStudioCategoryGroup = MewStudioCategoryGroup.Global
    override val lookKeys: List<String> = listOf("type")

    override val options: List<MewStudioOption> = listOf(
        MewStudioOption(
            id = "TY-02",
            titleRes = Res.string.mew_studio_type_density,
            descriptionRes = Res.string.mew_studio_type_density_desc,
            advanced = false,
            isChanged = { it.type.density != MewStudioSettings().type.density },
        ),
        MewStudioOption(
            id = "TY-03",
            titleRes = Res.string.mew_studio_type_face,
            descriptionRes = Res.string.mew_studio_type_face_desc,
            advanced = false,
            isChanged = { it.type.displayFace != MewStudioSettings().type.displayFace },
        ),
        MewStudioOption(
            id = "TY-04",
            titleRes = Res.string.mew_studio_type_header_case,
            descriptionRes = null,
            advanced = false,
            isChanged = { it.type.headerCase != MewStudioSettings().type.headerCase },
        ),
        MewStudioOption(
            id = "TY-01",
            titleRes = Res.string.mew_studio_type_system_size,
            descriptionRes = Res.string.mew_studio_type_system_size_desc,
            advanced = true,
            isChanged = { it.type.respectSystemTextSize != MewStudioSettings().type.respectSystemTextSize },
        ),
        MewStudioOption(
            id = "TY-06",
            titleRes = Res.string.mew_studio_type_overview,
            descriptionRes = Res.string.mew_studio_type_overview_desc,
            isChanged = { it.type.overviewLines != MewStudioSettings().type.overviewLines },
        ),
        MewStudioOption(
            id = "TY-05",
            titleRes = Res.string.mew_studio_type_tabular,
            descriptionRes = Res.string.mew_studio_type_tabular_desc,
            advanced = false,
            isChanged = { it.type.tabularNumerals != MewStudioSettings().type.tabularNumerals },
        ),
    )

    @Composable
    override fun summary(resolved: MewStudioResolved): String? {
        val s = resolved.stored
        val d = MewStudioSettings()
        val parts = buildList {
        if (s.type.density != d.type.density) add(stringResource(s.type.density.studioLabel()))
        if (s.type.displayFace != d.type.displayFace) add(stringResource(s.type.displayFace.studioLabel()))
        if (s.type.headerCase != d.type.headerCase) add(stringResource(s.type.headerCase.studioLabel()))
        if (s.type.respectSystemTextSize != d.type.respectSystemTextSize) add(stringResource(Res.string.mew_studio_type_system_size))
        if (s.type.tabularNumerals != d.type.tabularNumerals) add(stringResource(Res.string.mew_studio_type_tabular))
        }
        val lines = if (s.type.overviewLines != d.type.overviewLines) {
            stringResource(Res.string.mew_studio_type_overview_lines, s.type.overviewLines.count)
        } else {
            null
        }
        return mewSummary(if (lines != null) parts + lines else parts)
    }

    @Composable
    override fun Preview(resolved: MewStudioResolved, modifier: Modifier) {
        MewStudioSpecimen(resolved, headerText = stringResource(titleRes), modifier = modifier)
    }

    @Composable
    override fun Content(scope: MewStudioPageScope) {
        SettingsGroup(isTablet = scope.isTablet) {
            MewKnobColumn {
                MewEnumKnob(
                    scope = scope,
                    optionId = "TY-02",
                    title = stringResource(Res.string.mew_studio_type_density),
                    description = stringResource(Res.string.mew_studio_type_density_desc),
                    values = MewDensity.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.type.density,
                    default = MewStudioSettings().type.density,
                    onSelect = { value -> scope.update { it.copy(type = it.type.copy(density = value)) } },
                    preview = { s, value -> s.copy(type = s.type.copy(density = value)) },
                )
                MewEnumKnob(
                    scope = scope,
                    optionId = "TY-03",
                    title = stringResource(Res.string.mew_studio_type_face),
                    description = stringResource(Res.string.mew_studio_type_face_desc),
                    values = MewDisplayFace.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.type.displayFace,
                    default = MewStudioSettings().type.displayFace,
                    onSelect = { value -> scope.update { it.copy(type = it.type.copy(displayFace = value)) } },
                    preview = { s, value -> s.copy(type = s.type.copy(displayFace = value)) },
                )
                MewEnumKnob(
                    scope = scope,
                    optionId = "TY-04",
                    title = stringResource(Res.string.mew_studio_type_header_case),
                    description = null,
                    values = MewHeaderCase.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.type.headerCase,
                    default = MewStudioSettings().type.headerCase,
                    onSelect = { value -> scope.update { it.copy(type = it.type.copy(headerCase = value)) } },
                    preview = { s, value -> s.copy(type = s.type.copy(headerCase = value)) },
                )
                if (MewStudioAvailability.isAvailable("TY-06")) MewStudioChoiceRow(
                    title = stringResource(Res.string.mew_studio_type_overview),
                    choices = MewOverviewLines.entries.map {
                        MewStudioChoice(it, stringResource(Res.string.mew_studio_type_overview_lines, it.count))
                    },
                    selected = scope.stored.type.overviewLines,
                    onSelect = { value -> scope.update { it.copy(type = it.type.copy(overviewLines = value)) } },
                    isTablet = scope.isTablet,
                    modifier = Modifier.mewSearchHighlight(scope, "TY-06"),
                    description = stringResource(Res.string.mew_studio_type_overview_desc),
                    changed = scope.stored.type.overviewLines != MewStudioSettings().type.overviewLines,
                )
                MewSwitchKnob(
                    scope = scope,
                    optionId = "TY-05",
                    title = stringResource(Res.string.mew_studio_type_tabular),
                    description = stringResource(Res.string.mew_studio_type_tabular_desc),
                    checked = scope.stored.type.tabularNumerals,
                    default = MewStudioSettings().type.tabularNumerals,
                    onCheckedChange = { value -> scope.update { it.copy(type = it.type.copy(tabularNumerals = value)) } },
                )
                if (scope.showAdvanced) {
                    MewSwitchKnob(
                        scope = scope,
                        optionId = "TY-01",
                        title = stringResource(Res.string.mew_studio_type_system_size),
                        description = stringResource(Res.string.mew_studio_type_system_size_desc),
                        checked = scope.stored.type.respectSystemTextSize,
                        default = MewStudioSettings().type.respectSystemTextSize,
                        onCheckedChange = { value -> scope.update { it.copy(type = it.type.copy(respectSystemTextSize = value)) } },
                    )
                }
            }
        }
    }
}

internal object MewStudioEffectsPage : MewStudioCategoryPage {
    override val knobTileShape: com.nuvio.app.core.ui.MewPickerTileShape get() = com.nuvio.app.core.ui.MewPickerTileShape.LandscapeMini
    override val page: SettingsPage = SettingsPage.MewStudioEffects
    override val titleRes: StringResource = Res.string.mew_studio_page_effects
    override val descriptionRes: StringResource = Res.string.mew_studio_page_effects_desc
    override val icon: ImageVector get() = Icons.Rounded.AutoAwesome
    override val group: MewStudioCategoryGroup = MewStudioCategoryGroup.Global
    override val lookKeys: List<String> = listOf("effects")

    override val options: List<MewStudioOption> = listOf(
        MewStudioOption(
            id = "EF-01",
            titleRes = Res.string.mew_studio_fx_vignette,
            descriptionRes = Res.string.mew_studio_fx_vignette_desc,
            advanced = false,
            isChanged = { it.effects.vignette != MewStudioSettings().effects.vignette },
        ),
        MewStudioOption(
            id = "EF-04",
            titleRes = Res.string.mew_studio_fx_scrim,
            descriptionRes = Res.string.mew_studio_fx_scrim_desc,
            advanced = false,
            isChanged = { it.effects.textScrim != MewStudioSettings().effects.textScrim },
        ),
        MewStudioOption(
            id = "EF-06",
            titleRes = Res.string.mew_studio_fx_accent,
            descriptionRes = Res.string.mew_studio_fx_accent_desc,
            advanced = true,
            isChanged = { it.effects.accentSource != MewStudioSettings().effects.accentSource },
        ),
        MewStudioOption(
            id = "EF-07",
            titleRes = Res.string.mew_studio_fx_performance,
            descriptionRes = Res.string.mew_studio_fx_performance_desc,
            advanced = false,
            isChanged = { it.motion.performance != MewStudioSettings().motion.performance },
        ),
        MewStudioOption(
            id = "EF-02",
            titleRes = Res.string.mew_studio_fx_grain,
            descriptionRes = Res.string.mew_studio_fx_grain_desc,
            advanced = false,
            isChanged = { it.effects.filmGrain != MewStudioSettings().effects.filmGrain },
        ),
        MewStudioOption(
            id = "EF-03",
            titleRes = Res.string.mew_studio_fx_glow,
            descriptionRes = Res.string.mew_studio_fx_glow_desc,
            advanced = false,
            isChanged = { it.effects.ambientGlow != MewStudioSettings().effects.ambientGlow },
        ),
        MewStudioOption(
            id = "EF-05",
            titleRes = Res.string.mew_studio_fx_edge_fade,
            descriptionRes = Res.string.mew_studio_fx_edge_fade_desc,
            advanced = true,
            isChanged = { it.effects.rowEdgeFade != MewStudioSettings().effects.rowEdgeFade },
        ),
    )

    @Composable
    override fun summary(resolved: MewStudioResolved): String? {
        val s = resolved.stored
        val d = MewStudioSettings()
        val parts = buildList {
        if (s.effects.vignette != d.effects.vignette) add(stringResource(s.effects.vignette.studioLabel()))
        if (s.effects.textScrim != d.effects.textScrim) add(stringResource(s.effects.textScrim.studioLabel()))
        if (s.effects.accentSource != d.effects.accentSource) add(stringResource(s.effects.accentSource.studioLabel()))
        if (s.motion.performance != d.motion.performance) add(stringResource(s.motion.performance.studioLabel()))
        if (s.effects.filmGrain != d.effects.filmGrain) add(stringResource(Res.string.mew_studio_fx_grain))
        if (s.effects.ambientGlow != d.effects.ambientGlow) add(stringResource(Res.string.mew_studio_fx_glow))
        if (s.effects.rowEdgeFade != d.effects.rowEdgeFade) add(stringResource(Res.string.mew_studio_fx_edge_fade))
        }
        return mewSummary(parts)
    }

    @Composable
    override fun Preview(resolved: MewStudioResolved, modifier: Modifier) {
        MewStudioSpecimen(resolved, headerText = stringResource(titleRes), modifier = modifier)
    }

    @Composable
    override fun Content(scope: MewStudioPageScope) {
        SettingsGroup(isTablet = scope.isTablet) {
            MewKnobColumn {
                MewEnumKnob(
                    scope = scope,
                    optionId = "EF-01",
                    title = stringResource(Res.string.mew_studio_fx_vignette),
                    description = stringResource(Res.string.mew_studio_fx_vignette_desc),
                    values = MewVignette.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.effects.vignette,
                    default = MewStudioSettings().effects.vignette,
                    onSelect = { value -> scope.update { it.copy(effects = it.effects.copy(vignette = value)) } },
                    preview = { s, value -> s.copy(effects = s.effects.copy(vignette = value)) },
                )
                MewEnumKnob(
                    scope = scope,
                    optionId = "EF-04",
                    title = stringResource(Res.string.mew_studio_fx_scrim),
                    description = stringResource(Res.string.mew_studio_fx_scrim_desc),
                    values = MewTextScrim.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.effects.textScrim,
                    default = MewStudioSettings().effects.textScrim,
                    onSelect = { value -> scope.update { it.copy(effects = it.effects.copy(textScrim = value)) } },
                    preview = { s, value -> s.copy(effects = s.effects.copy(textScrim = value)) },
                )
                MewSwitchKnob(
                    scope = scope,
                    optionId = "EF-03",
                    title = stringResource(Res.string.mew_studio_fx_glow),
                    description = stringResource(Res.string.mew_studio_fx_glow_desc),
                    checked = scope.stored.effects.ambientGlow,
                    default = MewStudioSettings().effects.ambientGlow,
                    onCheckedChange = { value -> scope.update { it.copy(effects = it.effects.copy(ambientGlow = value)) } },
                )
                MewSwitchKnob(
                    scope = scope,
                    optionId = "EF-02",
                    title = stringResource(Res.string.mew_studio_fx_grain),
                    description = stringResource(Res.string.mew_studio_fx_grain_desc),
                    checked = scope.stored.effects.filmGrain,
                    default = MewStudioSettings().effects.filmGrain,
                    onCheckedChange = { value -> scope.update { it.copy(effects = it.effects.copy(filmGrain = value)) } },
                )
                MewEnumKnob(
                    scope = scope,
                    optionId = "EF-07",
                    title = stringResource(Res.string.mew_studio_fx_performance),
                    description = stringResource(Res.string.mew_studio_fx_performance_desc),
                    values = MewPerformanceMode.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.motion.performance,
                    default = MewStudioSettings().motion.performance,
                    onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(performance = value)) } },
                )
                if (scope.showAdvanced) {
                    MewSwitchKnob(
                        scope = scope,
                        optionId = "EF-05",
                        title = stringResource(Res.string.mew_studio_fx_edge_fade),
                        description = stringResource(Res.string.mew_studio_fx_edge_fade_desc),
                        checked = scope.stored.effects.rowEdgeFade,
                        default = MewStudioSettings().effects.rowEdgeFade,
                        onCheckedChange = { value -> scope.update { it.copy(effects = it.effects.copy(rowEdgeFade = value)) } },
                    )
                }
                if (scope.showAdvanced) {
                    MewEnumKnob(
                        scope = scope,
                        optionId = "EF-06",
                        title = stringResource(Res.string.mew_studio_fx_accent),
                        description = stringResource(Res.string.mew_studio_fx_accent_desc),
                        values = MewAccentSource.entries.toList(),
                        label = { it.studioLabel() },
                        selected = scope.stored.effects.accentSource,
                        default = MewStudioSettings().effects.accentSource,
                        onSelect = { value -> scope.update { it.copy(effects = it.effects.copy(accentSource = value)) } },
                    )
                }
            }
        }
    }
}

internal object MewStudioComfortPage : MewStudioCategoryPage {
    override val page: SettingsPage = SettingsPage.MewStudioComfort
    override val titleRes: StringResource = Res.string.mew_studio_page_comfort
    override val descriptionRes: StringResource = Res.string.mew_studio_page_comfort_desc
    override val icon: ImageVector get() = Icons.Rounded.Accessibility
    override val group: MewStudioCategoryGroup = MewStudioCategoryGroup.Global
    override val lookKeys: List<String> = listOf("comfort")

    override val options: List<MewStudioOption> = listOf(
        MewStudioOption(
            id = "CF-01",
            titleRes = Res.string.mew_studio_cf_no_autoplay,
            descriptionRes = Res.string.mew_studio_cf_no_autoplay_desc,
            advanced = false,
            isChanged = { it.comfort.noAutoplayPreviews != MewStudioSettings().comfort.noAutoplayPreviews },
        ),
        MewStudioOption(
            id = "CF-02",
            titleRes = Res.string.mew_studio_cf_muted,
            descriptionRes = Res.string.mew_studio_cf_muted_desc,
            advanced = false,
            isChanged = { it.comfort.previewsStartMuted != MewStudioSettings().comfort.previewsStartMuted },
        ),
        MewStudioOption(
            id = "CF-03",
            titleRes = Res.string.mew_studio_cf_transparency,
            descriptionRes = Res.string.mew_studio_cf_transparency_desc,
            advanced = false,
            isChanged = { it.comfort.reduceTransparency != MewStudioSettings().comfort.reduceTransparency },
        ),
        MewStudioOption(
            id = "CF-04",
            titleRes = Res.string.mew_studio_cf_targets,
            descriptionRes = Res.string.mew_studio_cf_targets_desc,
            advanced = false,
            isChanged = { it.comfort.biggerTouchTargets != MewStudioSettings().comfort.biggerTouchTargets },
        ),
        MewStudioOption(
            id = "CF-05",
            titleRes = Res.string.mew_studio_cf_contrast,
            descriptionRes = Res.string.mew_studio_cf_contrast_desc,
            advanced = false,
            isChanged = { it.comfort.highContrastText != MewStudioSettings().comfort.highContrastText },
        ),
        MewStudioOption(
            id = "CF-06",
            titleRes = Res.string.mew_studio_cf_follow_motion,
            descriptionRes = Res.string.mew_studio_cf_follow_motion_desc,
            advanced = false,
            isChanged = { it.comfort.followDeviceMotion != MewStudioSettings().comfort.followDeviceMotion },
        ),
        MewStudioOption(
            id = "CF-07",
            titleRes = Res.string.mew_studio_cf_hold_confirm,
            descriptionRes = Res.string.mew_studio_cf_hold_confirm_desc,
            advanced = true,
            isChanged = { it.comfort.holdToConfirm != MewStudioSettings().comfort.holdToConfirm },
        ),
    )

    @Composable
    override fun summary(resolved: MewStudioResolved): String? {
        val s = resolved.stored
        val d = MewStudioSettings()
        val parts = buildList {
        if (s.comfort.noAutoplayPreviews != d.comfort.noAutoplayPreviews) add(stringResource(Res.string.mew_studio_cf_no_autoplay))
        if (s.comfort.previewsStartMuted != d.comfort.previewsStartMuted) add(stringResource(Res.string.mew_studio_cf_muted))
        if (s.comfort.reduceTransparency != d.comfort.reduceTransparency) add(stringResource(Res.string.mew_studio_cf_transparency))
        if (s.comfort.biggerTouchTargets != d.comfort.biggerTouchTargets) add(stringResource(Res.string.mew_studio_cf_targets))
        if (s.comfort.highContrastText != d.comfort.highContrastText) add(stringResource(Res.string.mew_studio_cf_contrast))
        if (s.comfort.followDeviceMotion != d.comfort.followDeviceMotion) add(stringResource(Res.string.mew_studio_cf_follow_motion))
        if (s.comfort.holdToConfirm != d.comfort.holdToConfirm) add(stringResource(Res.string.mew_studio_cf_hold_confirm))
        }
        return mewSummary(parts)
    }

    @Composable
    override fun Preview(resolved: MewStudioResolved, modifier: Modifier) {
        MewStudioSpecimen(resolved, headerText = stringResource(titleRes), modifier = modifier)
    }

    @Composable
    override fun Content(scope: MewStudioPageScope) {
        SettingsGroup(isTablet = scope.isTablet) {
            MewKnobColumn {
                MewSwitchKnob(
                    scope = scope,
                    optionId = "CF-01",
                    title = stringResource(Res.string.mew_studio_cf_no_autoplay),
                    description = stringResource(Res.string.mew_studio_cf_no_autoplay_desc),
                    checked = scope.stored.comfort.noAutoplayPreviews,
                    default = MewStudioSettings().comfort.noAutoplayPreviews,
                    onCheckedChange = { value -> scope.update { it.copy(comfort = it.comfort.copy(noAutoplayPreviews = value)) } },
                )
                MewSwitchKnob(
                    scope = scope,
                    optionId = "CF-02",
                    title = stringResource(Res.string.mew_studio_cf_muted),
                    description = stringResource(Res.string.mew_studio_cf_muted_desc),
                    checked = scope.stored.comfort.previewsStartMuted,
                    default = MewStudioSettings().comfort.previewsStartMuted,
                    onCheckedChange = { value -> scope.update { it.copy(comfort = it.comfort.copy(previewsStartMuted = value)) } },
                )
                MewSwitchKnob(
                    scope = scope,
                    optionId = "CF-03",
                    title = stringResource(Res.string.mew_studio_cf_transparency),
                    description = stringResource(Res.string.mew_studio_cf_transparency_desc),
                    checked = scope.stored.comfort.reduceTransparency,
                    default = MewStudioSettings().comfort.reduceTransparency,
                    onCheckedChange = { value -> scope.update { it.copy(comfort = it.comfort.copy(reduceTransparency = value)) } },
                )
                MewSwitchKnob(
                    scope = scope,
                    optionId = "CF-04",
                    title = stringResource(Res.string.mew_studio_cf_targets),
                    description = stringResource(Res.string.mew_studio_cf_targets_desc),
                    checked = scope.stored.comfort.biggerTouchTargets,
                    default = MewStudioSettings().comfort.biggerTouchTargets,
                    onCheckedChange = { value -> scope.update { it.copy(comfort = it.comfort.copy(biggerTouchTargets = value)) } },
                )
                MewSwitchKnob(
                    scope = scope,
                    optionId = "CF-05",
                    title = stringResource(Res.string.mew_studio_cf_contrast),
                    description = stringResource(Res.string.mew_studio_cf_contrast_desc),
                    checked = scope.stored.comfort.highContrastText,
                    default = MewStudioSettings().comfort.highContrastText,
                    onCheckedChange = { value -> scope.update { it.copy(comfort = it.comfort.copy(highContrastText = value)) } },
                )
                MewSwitchKnob(
                    scope = scope,
                    optionId = "CF-06",
                    title = stringResource(Res.string.mew_studio_cf_follow_motion),
                    description = stringResource(Res.string.mew_studio_cf_follow_motion_desc),
                    checked = scope.stored.comfort.followDeviceMotion,
                    default = MewStudioSettings().comfort.followDeviceMotion,
                    onCheckedChange = { value -> scope.update { it.copy(comfort = it.comfort.copy(followDeviceMotion = value)) } },
                )
                if (scope.showAdvanced) {
                    MewSwitchKnob(
                        scope = scope,
                        optionId = "CF-07",
                        title = stringResource(Res.string.mew_studio_cf_hold_confirm),
                        description = stringResource(Res.string.mew_studio_cf_hold_confirm_desc),
                        checked = scope.stored.comfort.holdToConfirm,
                        default = MewStudioSettings().comfort.holdToConfirm,
                        onCheckedChange = { value -> scope.update { it.copy(comfort = it.comfort.copy(holdToConfirm = value)) } },
                    )
                }
            }
        }
    }
}

internal object MewStudioMotionPage : MewStudioCategoryPage {
    override val page: SettingsPage = SettingsPage.MewStudioMotion
    override val titleRes: StringResource = Res.string.mew_studio_page_motion
    override val descriptionRes: StringResource = Res.string.mew_studio_page_motion_desc
    override val icon: ImageVector get() = Icons.Rounded.Animation
    override val group: MewStudioCategoryGroup = MewStudioCategoryGroup.Global
    override val lookKeys: List<String> = listOf("motion")

    override val options: List<MewStudioOption> = listOf(
        MewStudioOption(
            id = "MO-01",
            titleRes = Res.string.mew_studio_mo_intensity,
            descriptionRes = Res.string.mew_studio_mo_intensity_desc,
            advanced = false,
            isChanged = { it.motion.intensity != MewStudioSettings().motion.intensity },
        ),
        MewStudioOption(
            id = "MO-02",
            titleRes = Res.string.mew_studio_mo_nav_pill,
            descriptionRes = null,
            advanced = false,
            isChanged = { it.motion.navPill != MewStudioSettings().motion.navPill },
        ),
        MewStudioOption(
            id = "MO-03",
            titleRes = Res.string.mew_studio_mo_hero,
            descriptionRes = null,
            advanced = false,
            isChanged = { it.motion.hero != MewStudioSettings().motion.hero },
        ),
        MewStudioOption(
            id = "MO-04",
            titleRes = Res.string.mew_studio_mo_card_press,
            descriptionRes = null,
            advanced = false,
            isChanged = { it.motion.cardPress != MewStudioSettings().motion.cardPress },
        ),
        MewStudioOption(
            id = "MO-05",
            titleRes = Res.string.mew_studio_mo_carousel,
            descriptionRes = null,
            advanced = false,
            isChanged = { it.motion.carousel != MewStudioSettings().motion.carousel },
        ),
        MewStudioOption(
            id = "MO-06",
            titleRes = Res.string.mew_studio_mo_sheet,
            descriptionRes = null,
            advanced = false,
            isChanged = { it.motion.sheet != MewStudioSettings().motion.sheet },
        ),
        MewStudioOption(
            id = "MO-07",
            titleRes = Res.string.mew_studio_mo_details,
            descriptionRes = null,
            advanced = false,
            isChanged = { it.motion.details != MewStudioSettings().motion.details },
        ),
        MewStudioOption(
            id = "MO-08",
            titleRes = Res.string.mew_studio_mo_fab,
            descriptionRes = null,
            advanced = true,
            isChanged = { it.motion.fab != MewStudioSettings().motion.fab },
        ),
        MewStudioOption(
            id = "MO-09",
            titleRes = Res.string.mew_studio_mo_state,
            descriptionRes = null,
            advanced = true,
            isChanged = { it.motion.state != MewStudioSettings().motion.state },
        ),
        MewStudioOption(
            id = "MO-10",
            titleRes = Res.string.mew_studio_mo_skeleton,
            descriptionRes = null,
            advanced = true,
            isChanged = { it.motion.skeleton != MewStudioSettings().motion.skeleton },
        ),
        MewStudioOption(
            id = "MO-11",
            titleRes = Res.string.mew_studio_mo_haptics,
            descriptionRes = null,
            advanced = false,
            isChanged = { it.motion.haptics != MewStudioSettings().motion.haptics },
        ),
        MewStudioOption(
            id = "MO-14",
            titleRes = Res.string.mew_studio_mo_nav,
            descriptionRes = null,
            advanced = true,
            isChanged = { it.motion.navTransition != MewStudioSettings().motion.navTransition },
        ),
        MewStudioOption(
            id = "MO-12",
            titleRes = Res.string.mew_studio_mo_shared,
            descriptionRes = Res.string.mew_studio_mo_shared_desc,
            advanced = true,
            isChanged = { it.motion.sharedElements != MewStudioSettings().motion.sharedElements },
        ),
    )

    @Composable
    override fun summary(resolved: MewStudioResolved): String? {
        val s = resolved.stored
        val d = MewStudioSettings()
        val parts = buildList {
        if (s.motion.intensity != d.motion.intensity) add(stringResource(s.motion.intensity.studioLabel()))
        if (s.motion.navPill != d.motion.navPill) add(stringResource(s.motion.navPill.studioLabel()))
        if (s.motion.hero != d.motion.hero) add(stringResource(s.motion.hero.studioLabel()))
        if (s.motion.cardPress != d.motion.cardPress) add(stringResource(s.motion.cardPress.studioLabel()))
        if (s.motion.carousel != d.motion.carousel) add(stringResource(s.motion.carousel.studioLabel()))
        if (s.motion.sheet != d.motion.sheet) add(stringResource(s.motion.sheet.studioLabel()))
        if (s.motion.details != d.motion.details) add(stringResource(s.motion.details.studioLabel()))
        if (s.motion.fab != d.motion.fab) add(stringResource(s.motion.fab.studioLabel()))
        if (s.motion.state != d.motion.state) add(stringResource(s.motion.state.studioLabel()))
        if (s.motion.skeleton != d.motion.skeleton) add(stringResource(s.motion.skeleton.studioLabel()))
        if (s.motion.haptics != d.motion.haptics) add(stringResource(s.motion.haptics.studioLabel()))
        if (s.motion.navTransition != d.motion.navTransition) add(stringResource(s.motion.navTransition.studioLabel()))
        if (s.motion.sharedElements != d.motion.sharedElements) add(stringResource(Res.string.mew_studio_mo_shared))
        }
        return mewSummary(parts)
    }

    @Composable
    override fun Preview(resolved: MewStudioResolved, modifier: Modifier) {
        MewStudioSpecimen(resolved, headerText = stringResource(titleRes), modifier = modifier)
    }

    @Composable
    override fun Content(scope: MewStudioPageScope) {
        SettingsGroup(isTablet = scope.isTablet) {
            MewKnobColumn {
                MewEnumKnob(
                    scope = scope,
                    optionId = "MO-01",
                    title = stringResource(Res.string.mew_studio_mo_intensity),
                    description = stringResource(Res.string.mew_studio_mo_intensity_desc),
                    values = MewMotionIntensity.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.motion.intensity,
                    default = MewStudioSettings().motion.intensity,
                    onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(intensity = value)) } },
                )
                MewEnumKnob(
                    scope = scope,
                    optionId = "MO-02",
                    title = stringResource(Res.string.mew_studio_mo_nav_pill),
                    description = null,
                    values = MewNavPillBehavior.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.motion.navPill,
                    default = MewStudioSettings().motion.navPill,
                    onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(navPill = value)) } },
                )
                MewEnumKnob(
                    scope = scope,
                    optionId = "MO-03",
                    title = stringResource(Res.string.mew_studio_mo_hero),
                    description = null,
                    values = MewHeroTransition.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.motion.hero,
                    default = MewStudioSettings().motion.hero,
                    onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(hero = value)) } },
                )
                MewEnumKnob(
                    scope = scope,
                    optionId = "MO-04",
                    title = stringResource(Res.string.mew_studio_mo_card_press),
                    description = null,
                    values = MewCardPress.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.motion.cardPress,
                    default = MewStudioSettings().motion.cardPress,
                    onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(cardPress = value)) } },
                )
                MewEnumKnob(
                    scope = scope,
                    optionId = "MO-05",
                    title = stringResource(Res.string.mew_studio_mo_carousel),
                    description = null,
                    values = MewCarouselSnap.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.motion.carousel,
                    default = MewStudioSettings().motion.carousel,
                    onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(carousel = value)) } },
                )
                MewEnumKnob(
                    scope = scope,
                    optionId = "MO-06",
                    title = stringResource(Res.string.mew_studio_mo_sheet),
                    description = null,
                    values = MewSheetPresentation.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.motion.sheet,
                    default = MewStudioSettings().motion.sheet,
                    onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(sheet = value)) } },
                )
                MewEnumKnob(
                    scope = scope,
                    optionId = "MO-07",
                    title = stringResource(Res.string.mew_studio_mo_details),
                    description = null,
                    values = com.nuvio.app.features.details.MEW_DETAILS_ENTRANCES,
                    label = { it.studioLabel() },
                    selected = scope.stored.motion.details,
                    default = MewStudioSettings().motion.details,
                    onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(details = value)) } },
                )
                MewEnumKnob(
                    scope = scope,
                    optionId = "MO-11",
                    title = stringResource(Res.string.mew_studio_mo_haptics),
                    description = null,
                    values = MewHapticsLevel.entries.toList(),
                    label = { it.studioLabel() },
                    selected = scope.stored.motion.haptics,
                    default = MewStudioSettings().motion.haptics,
                    onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(haptics = value)) } },
                )
                if (scope.showAdvanced) {
                    MewEnumKnob(
                        scope = scope,
                        optionId = "MO-08",
                        title = stringResource(Res.string.mew_studio_mo_fab),
                        description = null,
                        values = MewFabExpand.entries.toList(),
                        label = { it.studioLabel() },
                        selected = scope.stored.motion.fab,
                        default = MewStudioSettings().motion.fab,
                        onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(fab = value)) } },
                    )
                }
                if (scope.showAdvanced) {
                    MewEnumKnob(
                        scope = scope,
                        optionId = "MO-09",
                        title = stringResource(Res.string.mew_studio_mo_state),
                        description = null,
                        values = MewStateTransition.entries.toList(),
                        label = { it.studioLabel() },
                        selected = scope.stored.motion.state,
                        default = MewStudioSettings().motion.state,
                        onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(state = value)) } },
                    )
                }
                if (scope.showAdvanced) {
                    MewEnumKnob(
                        scope = scope,
                        optionId = "MO-10",
                        title = stringResource(Res.string.mew_studio_mo_skeleton),
                        description = null,
                        values = MewSkeletonStyle.entries.toList(),
                        label = { it.studioLabel() },
                        selected = scope.stored.motion.skeleton,
                        default = MewStudioSettings().motion.skeleton,
                        onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(skeleton = value)) } },
                    )
                }
                if (scope.showAdvanced) {
                    MewEnumKnob(
                        scope = scope,
                        optionId = "MO-14",
                        title = stringResource(Res.string.mew_studio_mo_nav),
                        description = null,
                        values = MewNavTransition.entries.toList(),
                        label = { it.studioLabel() },
                        selected = scope.stored.motion.navTransition,
                        default = MewStudioSettings().motion.navTransition,
                        onSelect = { value -> scope.update { it.copy(motion = it.motion.copy(navTransition = value)) } },
                    )
                }
                if (scope.showAdvanced) {
                    MewSwitchKnob(
                        scope = scope,
                        optionId = "MO-12",
                        title = stringResource(Res.string.mew_studio_mo_shared),
                        description = stringResource(Res.string.mew_studio_mo_shared_desc),
                        checked = scope.stored.motion.sharedElements,
                        default = MewStudioSettings().motion.sharedElements,
                        onCheckedChange = { value -> scope.update { it.copy(motion = it.motion.copy(sharedElements = value)) } },
                    )
                }
            }
        }
    }
}
