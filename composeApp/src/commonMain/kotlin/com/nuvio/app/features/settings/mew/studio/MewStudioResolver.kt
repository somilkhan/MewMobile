package com.nuvio.app.features.settings

import com.nuvio.app.features.details.MewDetailsStudioRegistry
import com.nuvio.app.features.home.MewHomeStudioRegistry

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewMotionScheme
import com.nuvio.app.core.ui.MewPerformanceMode
import com.nuvio.app.core.ui.SystemMotionSignals
import com.nuvio.app.core.ui.buildMewMotionScheme
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_studio_adjust_api31
import nuvio.composeapp.generated.resources.mew_studio_adjust_auto_lite
import nuvio.composeapp.generated.resources.mew_studio_adjust_high_contrast
import nuvio.composeapp.generated.resources.mew_studio_adjust_lite
import nuvio.composeapp.generated.resources.mew_studio_adjust_reduce_transparency
import nuvio.composeapp.generated.resources.mew_studio_adjust_reduced_motion
import org.jetbrains.compose.resources.StringResource

/**
 * Runtime facts the resolver needs (IA §6). Everything here is read-only input; defaults describe a phone
 * with today's upstream settings. Surface agents: ask foundation to add a field rather than reading
 * repositories inside rules.
 */
@Immutable
internal data class MewStudioContext(
    val signals: SystemMotionSignals = SystemMotionSignals(),
    val isTablet: Boolean = false,
    val isLandscape: Boolean = false,
    /** Upstream Home hero style Card or hero trailers on → every Mew hero variant is inert. */
    val upstreamHeroActive: Boolean = false,
    /** Upstream floating bottom bar active (Mew nav variants require it). */
    val floatingBottomBar: Boolean = true,
    /** Upstream details tabs on (details body variants fall back to Classic). */
    val detailTabsEnabled: Boolean = false,
    /** TalkBack / VoiceOver running (pickers switch to list). */
    val screenReaderEnabled: Boolean = false,
)

/** One automatic adjustment the page must explain (OPTION_MATRIX §0.1 rule 4). [optionId] = QA id, e.g. "EF-04". */
@Immutable
internal data class MewStudioAdjustment(
    val optionId: String,
    val reason: StringResource,
)

/**
 * Immutable result provided app-wide through `LocalMewStudio` (DECISIONS D3).
 * [settings] are the effective values after compatibility rules; [stored] is what the user picked.
 */
@Immutable
internal data class MewStudioResolved(
    val stored: MewStudioSettings,
    val settings: MewStudioSettings,
    val legacy: NuvioEnhancedSettingsUiState,
    val context: MewStudioContext,
    val motion: MewMotionScheme,
    val adjustments: List<MewStudioAdjustment>,
) {
    val hero: MewHeroStudio get() = settings.hero
    val cards: MewCardsStudio get() = settings.cards
    val rows: MewRowsStudio get() = settings.rows
    val home: MewHomeExtrasStudio get() = settings.home
    val nav: MewNavStudio get() = settings.nav
    val details: MewDetailsStudio get() = settings.details
    val meta: MewMetaStudio get() = settings.meta
    val sheets: MewSheetsStudio get() = settings.sheets
    val playerLook: MewPlayerLookStudio get() = settings.playerLook
    val search: MewSearchStudio get() = settings.search
    val type: MewTypeStudio get() = settings.type
    val effects: MewEffectsStudio get() = settings.effects
    val comfort: MewComfortStudio get() = settings.comfort

    /** True when nothing Studio-specific is active (fast path for hooks). */
    val isClassic: Boolean get() = settings.isDefaultLook

    fun adjustmentFor(optionId: String): MewStudioAdjustment? = adjustments.firstOrNull { it.optionId == optionId }

    /** Copy for picker tiles / static previews: motion Off, no haptics, no shared elements (motion REVIEW I2). */
    fun forStaticPreview(): MewStudioResolved = copy(motion = motion.forStaticPreview())

    companion object {
        val Classic: MewStudioResolved = resolveMewStudio(
            settings = MewStudioSettings(),
            legacy = NuvioEnhancedSettingsUiState(),
            context = MewStudioContext(),
        )
    }
}

/**
 * Mutable scratch space for one resolve pass. Rules read [settings] (already adjusted by earlier, higher
 * precedence rules) and record why they changed something via [adjust].
 */
internal class MewStudioResolveScope(
    val stored: MewStudioSettings,
    val legacy: NuvioEnhancedSettingsUiState,
    val context: MewStudioContext,
    val motion: MewMotionScheme,
) {
    var settings: MewStudioSettings = stored
    private val _adjustments = mutableListOf<MewStudioAdjustment>()
    val adjustments: List<MewStudioAdjustment> get() = _adjustments

    fun adjust(optionId: String, reason: StringResource) {
        if (_adjustments.none { it.optionId == optionId }) _adjustments += MewStudioAdjustment(optionId, reason)
    }

    inline fun edit(transform: (MewStudioSettings) -> MewStudioSettings) {
        settings = transform(settings)
    }
}

/** A compatibility rule. Rules run in list order; order encodes precedence (IA §6). */
internal fun interface MewStudioRule {
    fun apply(scope: MewStudioResolveScope)
}

/** Builds a rule with the scope as receiver. */
internal fun mewRule(block: MewStudioResolveScope.() -> Unit): MewStudioRule = MewStudioRule { it.block() }

/**
 * Pure resolver (IA §6, OPTION_MATRIX G-04). Never rewrites storage.
 * Precedence: Comfort > Upstream > Lite > Reduced motion > per-variant rules > knobs.
 */
internal fun resolveMewStudio(
    settings: MewStudioSettings,
    legacy: NuvioEnhancedSettingsUiState,
    context: MewStudioContext,
    rules: List<MewStudioRule> = MewStudioRules.all,
): MewStudioResolved {
    val motion = buildMewMotionScheme(
        userIntensity = settings.motion.intensity,
        performanceMode = settings.motion.performance,
        variants = settings.motion.variants(),
        signals = context.signals,
        followSystem = settings.comfort.followDeviceMotion,
    )
    val scope = MewStudioResolveScope(settings, legacy, context, motion)
    for (rule in rules) rule.apply(scope)
    return MewStudioResolved(
        stored = settings,
        settings = scope.settings,
        legacy = legacy,
        context = context,
        motion = motion,
        adjustments = scope.adjustments.toList(),
    )
}

/**
 * Rule registry. Foundation owns the list; surface agents add their rules as `MewStudioRule` values in their
 * own files and append them here in the matching precedence bucket.
 */
internal object MewStudioRules {
    /** Comfort first: Reduce transparency / High contrast override effect choices. */
    val comfort = mewRule {
        if (settings.comfort.reduceTransparency &&
            settings.effects.textScrim == MewTextScrim.ProgressiveBlur
        ) {
            edit { it.copy(effects = it.effects.copy(textScrim = MewTextScrim.Always)) }
            adjust("EF-04", Res.string.mew_studio_adjust_reduce_transparency)
        }
        if (settings.comfort.highContrastText && settings.effects.textScrim == MewTextScrim.Off) {
            edit { it.copy(effects = it.effects.copy(textScrim = MewTextScrim.Always)) }
            adjust("EF-04", Res.string.mew_studio_adjust_high_contrast)
        }
    }

    /** Lite (M13) caps costly effects. */
    val lite = mewRule {
        if (!motion.lite) return@mewRule
        if (settings.effects.filmGrain) {
            edit { it.copy(effects = it.effects.copy(filmGrain = false)) }
            adjust("EF-02", Res.string.mew_studio_adjust_lite)
        }
        if (settings.effects.textScrim == MewTextScrim.ProgressiveBlur) {
            edit { it.copy(effects = it.effects.copy(textScrim = MewTextScrim.Auto)) }
            adjust("EF-04", Res.string.mew_studio_adjust_lite)
        }
    }

    /** N1: explain when Performance Auto resolved to Lite (only for users who opted into motion). */
    val autoLite = mewRule {
        if (motion.lite && settings.motion.performance == MewPerformanceMode.Auto && !motion.isClassic) {
            adjust("MO-13", Res.string.mew_studio_adjust_auto_lite)
        }
    }

    /** Platform + reduced motion: progressive blur needs API 31 and intensity ≥ Standard. */
    val platform = mewRule {
        if (settings.effects.textScrim != MewTextScrim.ProgressiveBlur) return@mewRule
        when {
            context.signals.sdkInt in 1 until 31 -> {
                edit { it.copy(effects = it.effects.copy(textScrim = MewTextScrim.Auto)) }
                adjust("EF-04", Res.string.mew_studio_adjust_api31)
            }
            motion.isReduced -> {
                edit { it.copy(effects = it.effects.copy(textScrim = MewTextScrim.Auto)) }
                adjust("EF-04", Res.string.mew_studio_adjust_reduced_motion)
            }
        }
    }

    /** Ordered by precedence: Comfort > upstream > Lite > platform/RM > per-variant. */
    val all: List<MewStudioRule>
        get() = listOf(comfort) + upstream + listOf(lite, autoLite, platform) + surface

    /** Upstream-state rules, owned by the affected area's registry. */
    val upstream: List<MewStudioRule>
        get() = MewHomeStudioRegistry.upstreamRules + MewDetailsStudioRegistry.upstreamRules

    /** Per-variant rules from the area registries. */
    val surface: List<MewStudioRule>
        get() = MewHomeStudioRegistry.rules + MewDetailsStudioRegistry.rules
}
