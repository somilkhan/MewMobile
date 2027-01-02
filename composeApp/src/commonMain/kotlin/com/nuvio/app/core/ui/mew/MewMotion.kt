package com.nuvio.app.core.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable

// Mew Studio motion system (design/motion/SYSTEM.md, SNIPPETS.md §1). Every enum's first entry is
// Classic (= today's code path), and every stored id is stable.

/** M1 — order matters: Off < Reduced < Standard < Expressive; Classic (= today) is special-cased. */
@Serializable(with = MewMotionIntensitySerializer::class)
internal enum class MewMotionIntensity(override val id: String) : MewStableEnum {
    Classic("classic"),
    Off("off"),
    Reduced("reduced"),
    Standard("standard"),
    Expressive("expressive"),
    ;
}

internal object MewMotionIntensitySerializer : MewLenientEnumSerializer<MewMotionIntensity>(
    "MewMotionIntensity", { MewMotionIntensity.entries }, { MewMotionIntensity.Classic },
)

/** M13 */
@Serializable(with = MewPerformanceModeSerializer::class)
internal enum class MewPerformanceMode(override val id: String) : MewStableEnum {
    Auto("auto"),
    Full("full"),
    Lite("lite"),
    ;
}

internal object MewPerformanceModeSerializer : MewLenientEnumSerializer<MewPerformanceMode>(
    "MewPerformanceMode", { MewPerformanceMode.entries }, { MewPerformanceMode.Auto },
)

/** M2 */
@Serializable(with = MewNavPillBehaviorSerializer::class)
internal enum class MewNavPillBehavior(override val id: String) : MewStableEnum {
    Classic("classic"),
    ScrollLinkedShrink("scroll_linked_shrink"),
    HideOnScroll("hide_on_scroll"),
    MinimizeToOrb("minimize_to_orb"),
    Recede("recede"),
    Pinned("pinned"),
    ;
}

internal object MewNavPillBehaviorSerializer : MewLenientEnumSerializer<MewNavPillBehavior>(
    "MewNavPillBehavior", { MewNavPillBehavior.entries }, { MewNavPillBehavior.Classic },
)

/** M3 */
@Serializable(with = MewHeroTransitionSerializer::class)
internal enum class MewHeroTransition(override val id: String) : MewStableEnum {
    Classic("classic"),
    Dissolve("dissolve"),
    ParallaxDepth("parallax_depth"),
    WipeReveal("wipe_reveal"),
    DepthStack("depth_stack"),
    KenBurns("ken_burns"),
    ;
}

internal object MewHeroTransitionSerializer : MewLenientEnumSerializer<MewHeroTransition>(
    "MewHeroTransition", { MewHeroTransition.entries }, { MewHeroTransition.Classic },
)

/** M4 */
@Serializable(with = MewCardPressSerializer::class)
internal enum class MewCardPress(override val id: String) : MewStableEnum {
    Classic("classic"),
    Sink("sink"),
    Lift("lift"),
    Tilt("tilt"),
    GlowRing("glow_ring"),
    Dim("dim"),
    ;
}

internal object MewCardPressSerializer : MewLenientEnumSerializer<MewCardPress>(
    "MewCardPress", { MewCardPress.entries }, { MewCardPress.Classic },
)

/** M5 */
@Serializable(with = MewCarouselSnapSerializer::class)
internal enum class MewCarouselSnap(override val id: String) : MewStableEnum {
    Classic("classic"),
    SnapToStart("snap_to_start"),
    CenterPeek("center_peek"),
    Paged("paged"),
    MomentumProjected("momentum_projected"),
    ;
}

internal object MewCarouselSnapSerializer : MewLenientEnumSerializer<MewCarouselSnap>(
    "MewCarouselSnap", { MewCarouselSnap.entries }, { MewCarouselSnap.Classic },
)

/** M6 (Floating card is a layout in Sheets, not a motion variant). */
@Serializable(with = MewSheetPresentationSerializer::class)
internal enum class MewSheetPresentation(override val id: String) : MewStableEnum {
    Classic("classic"),
    SpringSheet("spring_sheet"),
    RecedeStack("recede_stack"),
    AnchoredPop("anchored_pop"),
    FadeScale("fade_scale"),
    ;
}

internal object MewSheetPresentationSerializer : MewLenientEnumSerializer<MewSheetPresentation>(
    "MewSheetPresentation", { MewSheetPresentation.entries }, { MewSheetPresentation.Classic },
)

/** M7 */
@Serializable(with = MewDetailsEntranceSerializer::class)
internal enum class MewDetailsEntrance(override val id: String) : MewStableEnum {
    Classic("classic"),
    PosterMorph("poster_morph"),
    Rise("rise"),
    Curtain("curtain"),
    ZoomFromCard("zoom_from_card"),
    Fade("fade"),
    ;
}

internal object MewDetailsEntranceSerializer : MewLenientEnumSerializer<MewDetailsEntrance>(
    "MewDetailsEntrance", { MewDetailsEntrance.entries }, { MewDetailsEntrance.Classic },
)

/** M8 */
@Serializable(with = MewFabExpandSerializer::class)
internal enum class MewFabExpand(override val id: String) : MewStableEnum {
    Classic("classic"),
    SpeedDial("speed_dial"),
    RadialArc("radial_arc"),
    MorphToPanel("morph_to_panel"),
    PillExtend("pill_extend"),
    ;
}

internal object MewFabExpandSerializer : MewLenientEnumSerializer<MewFabExpand>(
    "MewFabExpand", { MewFabExpand.entries }, { MewFabExpand.Classic },
)

/** M9 */
@Serializable(with = MewStateTransitionSerializer::class)
internal enum class MewStateTransition(override val id: String) : MewStableEnum {
    Classic("classic"),
    Crossfade("crossfade"),
    SlideFade("slide_fade"),
    BlurCrossfade("blur_crossfade"),
    ScaleFade("scale_fade"),
    Instant("instant"),
    ;
}

internal object MewStateTransitionSerializer : MewLenientEnumSerializer<MewStateTransition>(
    "MewStateTransition", { MewStateTransition.entries }, { MewStateTransition.Classic },
)

/** M10 */
@Serializable(with = MewSkeletonStyleSerializer::class)
internal enum class MewSkeletonStyle(override val id: String) : MewStableEnum {
    Classic("classic"),
    Pulse("pulse"),
    Wave("wave"),
    Glint("glint"),
    Static("static"),
    ;
}

internal object MewSkeletonStyleSerializer : MewLenientEnumSerializer<MewSkeletonStyle>(
    "MewSkeletonStyle", { MewSkeletonStyle.entries }, { MewSkeletonStyle.Classic },
)

/** M14 */
@Serializable(with = MewNavTransitionSerializer::class)
internal enum class MewNavTransition(override val id: String) : MewStableEnum {
    Classic("classic"),
    Slide("slide"),
    FadeThrough("fade_through"),
    SharedAxisZ("shared_axis_z"),
    Lift("lift"),
    ;
}

internal object MewNavTransitionSerializer : MewLenientEnumSerializer<MewNavTransition>(
    "MewNavTransition", { MewNavTransition.entries }, { MewNavTransition.Classic },
)

/** M11 */
@Serializable(with = MewHapticsLevelSerializer::class)
internal enum class MewHapticsLevel(override val id: String) : MewStableEnum {
    Classic("classic"),
    Off("off"),
    Subtle("subtle"),
    Standard("standard"),
    Rich("rich"),
    ;
}

internal object MewHapticsLevelSerializer : MewLenientEnumSerializer<MewHapticsLevel>(
    "MewHapticsLevel", { MewHapticsLevel.entries }, { MewHapticsLevel.Classic },
)

internal enum class MewSpringToken(val dampingRatio: Float, val stiffness: Float) {
    Press(1f, 1500f),
    Snappy(1f, 630f),
    Smooth(1f, 320f),
    Bouncy(0.78f, 440f),
    Sheet(0.86f, 440f),
    Gentle(1f, 160f),
}

internal enum class MewDuration(val standard: Int, val reduced: Int, val expressive: Int) {
    Micro(100, 80, 100),
    Fast(160, 120, 180),
    Standard(220, 150, 260),
    Emphasized(300, 150, 360),
    SheetExit(240, 150, 260),
    Cinematic(550, 150, 600),
}

internal object MewEasing {
    val OutStrong: Easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val InOut: Easing = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
    val Drawer: Easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
    val InOutSine: Easing = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)
    val Linear: Easing = LinearEasing
    // Deliberately no ease-in token.
}

/** All M2..M14 variant values as resolved for this frame. */
@Immutable
internal data class MewMotionVariants(
    val navPill: MewNavPillBehavior = MewNavPillBehavior.Classic,
    val hero: MewHeroTransition = MewHeroTransition.Classic,
    val cardPress: MewCardPress = MewCardPress.Classic,
    val carousel: MewCarouselSnap = MewCarouselSnap.Classic,
    val sheet: MewSheetPresentation = MewSheetPresentation.Classic,
    val details: MewDetailsEntrance = MewDetailsEntrance.Classic,
    val fab: MewFabExpand = MewFabExpand.Classic,
    val state: MewStateTransition = MewStateTransition.Classic,
    val skeleton: MewSkeletonStyle = MewSkeletonStyle.Classic,
    val nav: MewNavTransition = MewNavTransition.Classic,
    val haptics: MewHapticsLevel = MewHapticsLevel.Classic,
    val sharedElements: Boolean = true,
)

/**
 * Immutable motion scheme read by Mew surfaces via `LocalMewStudio.current.motion`.
 * Off / Reduced change how variants animate, never which layout variant is shown (motion REVIEW I7).
 *
 * [intensity] is the user's stored choice and stays [MewMotionIntensity.Classic] for default users: the
 * Classic path must never branch on [level] (DECISIONS D2). [level] is the effective level opted-in Mew
 * variants run at, already clamped by the OS (animations off -> Off, Reduce Motion -> Reduced), Lite and
 * Comfort "Follow device motion settings".
 */
@Immutable
internal data class MewMotionScheme(
    val intensity: MewMotionIntensity,
    val level: MewMotionIntensity,
    val lite: Boolean,
    val variants: MewMotionVariants,
    val systemAnimatorScale: Float,
    val sdkInt: Int,
    /** TalkBack / VoiceOver running (auto-advancing carousels and timed UI should pause). */
    val screenReader: Boolean = false,
) {
    /** The user's stored choice (alias of [intensity]). */
    val userIntensity: MewMotionIntensity get() = intensity

    /** True when the user never touched Motion intensity: render today's motion. */
    val isClassic: Boolean get() = intensity == MewMotionIntensity.Classic

    val isOff: Boolean get() = level == MewMotionIntensity.Off
    val isReduced: Boolean get() = level == MewMotionIntensity.Reduced || isOff
    val isExpressive: Boolean get() = level == MewMotionIntensity.Expressive
    val allowsAmbient: Boolean get() = !isReduced && !lite
    val allowsBlur: Boolean get() = !isReduced && !lite && sdkInt >= 31

    fun <T> spring(token: MewSpringToken): FiniteAnimationSpec<T> = when {
        isOff -> snap()
        isReduced -> spring(dampingRatio = 1f, stiffness = token.stiffness * 1.25f)
        isExpressive && token in ExpressiveDamped -> spring(
            dampingRatio = (token.dampingRatio - if (token.dampingRatio >= 1f) 0.12f else 0.06f).coerceAtLeast(0.7f),
            stiffness = token.stiffness,
        )
        else -> spring(dampingRatio = token.dampingRatio, stiffness = token.stiffness)
    }

    fun <T> tween(
        duration: MewDuration,
        easing: Easing = MewEasing.OutStrong,
        delayMillis: Int = 0,
    ): FiniteAnimationSpec<T> = when {
        isOff -> snap()
        isReduced -> androidx.compose.animation.core.tween(duration.reduced, easing = easing)
        isExpressive -> androidx.compose.animation.core.tween(duration.expressive, delayMillis, easing)
        else -> androidx.compose.animation.core.tween(duration.standard, delayMillis, easing)
    }

    fun distance(standard: Dp): Dp = when {
        isReduced -> 0.dp
        isExpressive -> standard * 1.5f
        else -> standard
    }

    /** Copy used by picker tiles / previews: motion Off, haptics no-op, no shared elements (REVIEW I2). */
    fun forStaticPreview(): MewMotionScheme = copy(
        intensity = MewMotionIntensity.Off,
        level = MewMotionIntensity.Off,
        variants = variants.copy(haptics = MewHapticsLevel.Off, sharedElements = false),
    )

    companion object {
        private val ExpressiveDamped = setOf(MewSpringToken.Smooth, MewSpringToken.Sheet, MewSpringToken.Bouncy)

        val Classic = MewMotionScheme(
            intensity = MewMotionIntensity.Classic,
            level = MewMotionIntensity.Standard,
            lite = false,
            variants = MewMotionVariants(),
            systemAnimatorScale = 1f,
            sdkInt = 0,
        )
    }
}

/**
 * Pure effective-level clamp; never returns Classic (Classic runs opted-in variants at Standard).
 * OS "remove animations" (animator scale 0 / animators disabled) always wins -> Off. Reduce Motion clamps
 * to Reduced only while [followSystem] is on. A non-zero animator scale (0.5x, 2x) changes nothing: Compose
 * already scales durations by it. Lite caps at Standard.
 */
internal fun resolveMewIntensity(
    user: MewMotionIntensity,
    signals: SystemMotionSignals,
    lite: Boolean,
    followSystem: Boolean = true,
): MewMotionIntensity {
    fun cap(a: MewMotionIntensity, max: MewMotionIntensity) = if (a.ordinal > max.ordinal) max else a
    val base = if (user == MewMotionIntensity.Classic) MewMotionIntensity.Standard else user
    var r = when {
        signals.animationsDisabled || signals.animatorScale == 0f -> MewMotionIntensity.Off
        followSystem && signals.reduceMotion -> cap(base, MewMotionIntensity.Reduced)
        else -> base
    }
    if (lite) r = cap(r, MewMotionIntensity.Standard)
    return r
}

internal fun resolveLite(mode: MewPerformanceMode, signals: SystemMotionSignals): Boolean = when (mode) {
    MewPerformanceMode.Full -> false
    MewPerformanceMode.Lite -> true
    MewPerformanceMode.Auto -> signals.lowRam || signals.powerSave
}

internal fun buildMewMotionScheme(
    userIntensity: MewMotionIntensity,
    performanceMode: MewPerformanceMode,
    variants: MewMotionVariants,
    signals: SystemMotionSignals,
    followSystem: Boolean,
): MewMotionScheme {
    val lite = resolveLite(performanceMode, signals)
    return MewMotionScheme(
        intensity = userIntensity,
        level = resolveMewIntensity(userIntensity, signals, lite, followSystem),
        lite = lite,
        variants = variants,
        systemAnimatorScale = signals.animatorScale,
        sdkInt = signals.sdkInt,
        screenReader = signals.screenReader,
    )
}
