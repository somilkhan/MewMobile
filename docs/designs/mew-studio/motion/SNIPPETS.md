# Mew Motion — reference snippets (Compose Multiplatform 1.13)

Reference code for the primitives in `SYSTEM.md`. Written phase-correct: animated values are only read inside
`graphicsLayer {}`, `drawWithCache/onDraw*`, `Modifier.layout {}` or `offset {}` lambdas, so a running
animation invalidates draw (or one small layout) — never composition. Not compiled here (no JDK in sandbox);
the implementer must build through CI. Package for all `core/ui/mew/*` files: `com.nuvio.app.core.ui`
(same-package `mew/` convention, so internal helpers like `rememberSkeletonProgress()` are reachable).

---

## 1. Tokens, scheme, CompositionLocal — `core/ui/mew/MewMotion.kt`

```kotlin
package com.nuvio.app.core.ui

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal enum class MewMotionIntensity { Classic, Off, Reduced, Standard, Expressive }
internal enum class MewPerformanceMode { Auto, Full, Lite }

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
    val InOutSine: Easing = CubicBezierEasing(0.37f, 0f, 0.63f, 1f) // ambient reversals
    val Linear: Easing = LinearEasing
    // Deliberately no ease-in token.
}

/** All M2..M14 variant values; every enum's first entry is Classic (= today). */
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

internal enum class MewNavPillBehavior { Classic, ScrollLinkedShrink, HideOnScroll, MinimizeToOrb, Recede, Pinned }
internal enum class MewHeroTransition { Classic, Dissolve, ParallaxDepth, WipeReveal, DepthStack, KenBurns }
internal enum class MewCardPress { Classic, Sink, Lift, Tilt, GlowRing, Dim }
internal enum class MewCarouselSnap { Classic, SnapToStart, CenterPeek, Paged, MomentumProjected }
internal enum class MewSheetPresentation { Classic, SpringSheet, RecedeStack, FloatingCard, AnchoredPop, FadeScale }
internal enum class MewDetailsEntrance { Classic, PosterMorph, Rise, Curtain, ZoomFromCard, Fade }
internal enum class MewFabExpand { Classic, SpeedDial, RadialArc, MorphToPanel, PillExtend }
internal enum class MewStateTransition { Classic, Crossfade, SlideFade, BlurCrossfade, ScaleFade, Instant }
internal enum class MewSkeletonStyle { Classic, Pulse, Wave, Glint, Static }
internal enum class MewNavTransition { Classic, Slide, FadeThrough, SharedAxisZ, Lift }
internal enum class MewHapticsLevel { Classic, Off, Subtle, Standard, Rich }

@Immutable
internal data class MewMotionScheme(
    val intensity: MewMotionIntensity,
    val userIntensity: MewMotionIntensity,
    val lite: Boolean,
    val variants: MewMotionVariants,
    val systemAnimatorScale: Float,
    val sdkInt: Int,
) {
    /** Level a non-Classic variant runs at. Classic intensity == Standard for opted-in variants. */
    val level: MewMotionIntensity
        get() = if (intensity == MewMotionIntensity.Classic) MewMotionIntensity.Standard else intensity

    val isOff get() = level == MewMotionIntensity.Off
    val isReduced get() = level == MewMotionIntensity.Reduced || isOff
    val isExpressive get() = level == MewMotionIntensity.Expressive
    val allowsAmbient get() = !isReduced && !lite
    val allowsBlur get() = !isReduced && !lite && sdkInt >= 31

    fun <T> spring(token: MewSpringToken): FiniteAnimationSpec<T> = when {
        isOff -> snap()
        isReduced -> spring(dampingRatio = 1f, stiffness = token.stiffness * 1.25f)
        isExpressive && token in ExpressiveDamped -> spring(
            dampingRatio = (token.dampingRatio - if (token.dampingRatio >= 1f) 0.12f else 0.06f).coerceAtLeast(0.7f),
            stiffness = token.stiffness,
        )
        else -> spring(dampingRatio = token.dampingRatio, stiffness = token.stiffness)
    }

    fun <T> tween(duration: MewDuration, easing: Easing = MewEasing.OutStrong, delayMillis: Int = 0): FiniteAnimationSpec<T> =
        when {
            isOff -> snap()
            isReduced -> tween(duration.reduced, easing = easing) // no delays when reduced
            isExpressive -> tween(duration.expressive, delayMillis, easing)
            else -> tween(duration.standard, delayMillis, easing)
        }

    fun distance(standard: Dp): Dp = when {
        isReduced -> 0.dp
        isExpressive -> standard * 1.5f
        else -> standard
    }

    companion object {
        private val ExpressiveDamped = setOf(MewSpringToken.Smooth, MewSpringToken.Sheet, MewSpringToken.Bouncy)

        val Classic = MewMotionScheme(
            intensity = MewMotionIntensity.Classic,
            userIntensity = MewMotionIntensity.Classic,
            lite = false,
            variants = MewMotionVariants(),
            systemAnimatorScale = 1f,
            sdkInt = 0,
        )
    }
}

internal val LocalMewMotion = staticCompositionLocalOf { MewMotionScheme.Classic }

/** Pure + unit-testable (commonTest). */
internal fun resolveMewIntensity(
    user: MewMotionIntensity,
    signals: SystemMotionSignals,
    lite: Boolean,
): MewMotionIntensity {
    fun cap(a: MewMotionIntensity, max: MewMotionIntensity) =
        if (a == MewMotionIntensity.Classic) a else if (a.ordinal > max.ordinal) max else a
    var r = when {
        signals.animationsDisabled -> MewMotionIntensity.Off
        signals.reduceMotion || signals.animatorScale <= 0.5f -> if (user == MewMotionIntensity.Classic) MewMotionIntensity.Reduced else cap(user, MewMotionIntensity.Reduced)
        else -> user
    }
    if (lite) r = cap(r, MewMotionIntensity.Standard)
    return r
}

internal fun resolveLite(mode: MewPerformanceMode, s: SystemMotionSignals) = when (mode) {
    MewPerformanceMode.Full -> false
    MewPerformanceMode.Lite -> true
    MewPerformanceMode.Auto -> s.lowRam || s.powerSave
}

/**
 * Single `// Mew hook` in MainAppContent wraps the SharedTransitionLayout content with this.
 * Recomposes its subtree only when settings or a system signal changes (rare).
 */
@Composable
internal fun MewMotionProvider(
    userIntensity: MewMotionIntensity,
    performanceMode: MewPerformanceMode,
    variants: MewMotionVariants,
    content: @Composable () -> Unit,
) {
    val signals by rememberSystemMotionSignals()
    val scheme = remember(userIntensity, performanceMode, variants, signals) {
        val lite = resolveLite(performanceMode, signals)
        MewMotionScheme(
            intensity = resolveMewIntensity(userIntensity, signals, lite),
            userIntensity = userIntensity,
            lite = lite,
            variants = variants,
            systemAnimatorScale = signals.animatorScale,
            sdkInt = signals.sdkInt,
        )
    }
    CompositionLocalProvider(LocalMewMotion provides scheme, content = content)
}
```

Note on `ordinal` comparisons: enum order `Classic, Off, Reduced, Standard, Expressive` makes "cap" work for
Off < Reduced < Standard < Expressive; Classic is special-cased.

### Settings persistence — `studio.motion` in the `mew_studio_payload` blob (DECISIONS D1)

```kotlin
// features/settings/mew/studio/model/MewStudioMotion.kt (foundation-owned section model)
@Serializable
enum class MewIntensity { @SerialName("classic") Classic, @SerialName("off") Off,
    @SerialName("reduced") Reduced, @SerialName("standard") Standard, @SerialName("expressive") Expressive }
// …same pattern (stable lowercase @SerialName) for every M-setting enum.

@Serializable
data class MewMotionPrefs(
    val intensity: MewIntensity = MewIntensity.Classic,          // M1
    val navPill: MewNavPillScroll = MewNavPillScroll.Classic,    // M2
    val hero: MewHeroTransition = MewHeroTransition.Classic,     // M3
    // … M4–M11, M14 likewise, all defaulting to Classic
    val sharedElements: Boolean = true,                          // M12
    val performanceMode: MewPerformanceMode = MewPerformanceMode.Auto, // M13
    val followSystemMotion: Boolean = true,                      // IA §5.13 (Comfort), see REVIEW_NOTES I5
)
// Decoded with the blob's lenient Json (ignoreUnknownKeys + coerceInputValues + lenient enum serializer):
// an unknown value in one field falls back to that field's default only.
```

---

## 2. System signals — expect/actual

```kotlin
// commonMain: core/ui/mew/MewMotionPlatform.kt
package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State

@Immutable
internal data class SystemMotionSignals(
    val animatorScale: Float = 1f,
    val animationsDisabled: Boolean = false,
    val reduceMotion: Boolean = false,
    val lowRam: Boolean = false,
    val powerSave: Boolean = false,
    val sdkInt: Int = 0,
)

@Composable
internal expect fun rememberSystemMotionSignals(): State<SystemMotionSignals>
```

```kotlin
// androidMain: core/ui/mew/MewMotionPlatform.android.kt
package com.nuvio.app.core.ui

import android.animation.ValueAnimator
import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

private const val LOW_RAM_BYTES = 3L * 1024 * 1024 * 1024

private fun readSignals(context: Context): SystemMotionSignals {
    val scale = Settings.Global.getFloat(
        context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
    )
    val animatorsEnabled = if (Build.VERSION.SDK_INT >= 26) ValueAnimator.areAnimatorsEnabled() else scale > 0f
    val am = context.getSystemService(ActivityManager::class.java)
    val mem = ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }
    val pm = context.getSystemService(PowerManager::class.java)
    return SystemMotionSignals(
        animatorScale = scale,
        animationsDisabled = scale == 0f || !animatorsEnabled,
        reduceMotion = false, // Android exposes no separate flag; "Remove animations" sets scale = 0
        lowRam = am?.isLowRamDevice == true || mem.totalMem in 1 until LOW_RAM_BYTES || Build.VERSION.SDK_INT < 26,
        powerSave = pm?.isPowerSaveMode == true,
        sdkInt = Build.VERSION.SDK_INT,
    )
}

@Composable
internal actual fun rememberSystemMotionSignals(): State<SystemMotionSignals> {
    val context = LocalContext.current.applicationContext
    val state = remember(context) { mutableStateOf(readSignals(context)) }
    DisposableEffect(context) {
        val refresh = { state.value = readSignals(context) }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refresh()
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer,
        )
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) = refresh()
        }
        ContextCompat.registerReceiver(
            context, receiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose {
            context.contentResolver.unregisterContentObserver(observer)
            context.unregisterReceiver(receiver)
        }
    }
    return state
}
```

```kotlin
// iosMain: core/ui/mew/MewMotionPlatform.ios.kt
package com.nuvio.app.core.ui

import androidx.compose.runtime.*
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityReduceMotionStatusDidChangeNotification

private fun read() = SystemMotionSignals(
    reduceMotion = UIAccessibilityIsReduceMotionEnabled(),
    powerSave = NSProcessInfo.processInfo.lowPowerModeEnabled,
)

@Composable
internal actual fun rememberSystemMotionSignals(): State<SystemMotionSignals> {
    val state = remember { mutableStateOf(read()) }
    DisposableEffect(Unit) {
        val token = NSNotificationCenter.defaultCenter.addObserverForName(
            UIAccessibilityReduceMotionStatusDidChangeNotification, null, NSOperationQueue.mainQueue,
        ) { _ -> state.value = read() }
        onDispose { NSNotificationCenter.defaultCenter.removeObserver(token) }
    }
    return state
}
```

```kotlin
// desktopMain
@Composable
internal actual fun rememberSystemMotionSignals(): State<SystemMotionSignals> =
    remember { mutableStateOf(SystemMotionSignals()) }
```

---

## 3. `Modifier.mewCardPress()` (Sink / Lift / Tilt / Glow ring / Dim)

Shares the card's existing `MutableInteractionSource`, so it reacts to the same `PressInteraction` /
`FocusInteraction` stream the ripple uses. Idle cost is zero: the effect suspends on `collect`, and the
draw lambdas read Animatables that are at rest.

```kotlin
package com.nuvio.app.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun Modifier.mewCardPress(
    interactionSource: InteractionSource,
    shape: Shape,
    accent: Color,
    cornerRadius: androidx.compose.ui.unit.Dp = 12.dp,
): Modifier {
    val motion = LocalMewMotion.current
    var style = motion.variants.cardPress
    if (style == MewCardPress.Classic) return this                 // default: untouched
    if (motion.lite && style == MewCardPress.Tilt) style = MewCardPress.Sink
    val reduced = motion.isReduced

    val press = remember { Animatable(0f) }      // 0 rest → 1 pressed
    val focus = remember { Animatable(0f) }
    val tiltX = remember { Animatable(0f) }      // -1..1 of max tilt
    val tiltY = remember { Animatable(0f) }
    var size = remember { floatArrayOf(1f, 1f) } // written in layer lambda, no state

    LaunchedEffect(interactionSource, motion) {
        val down = motion.spring<Float>(MewSpringToken.Press)
        val up = motion.spring<Float>(MewSpringToken.Snappy)
        val settle = motion.spring<Float>(MewSpringToken.Smooth)
        coroutineScope {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        launch { press.animateTo(1f, down) }
                        if (style == MewCardPress.Tilt && !reduced) {
                            val p = interaction.pressPosition
                            val nx = ((p.x / size[0]) * 2f - 1f).coerceIn(-1f, 1f)
                            val ny = ((p.y / size[1]) * 2f - 1f).coerceIn(-1f, 1f)
                            launch { tiltX.animateTo(-ny, down) }   // press top edge → tilts back
                            launch { tiltY.animateTo(nx, down) }
                        }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        launch { press.animateTo(0f, up) }
                        launch { tiltX.animateTo(0f, settle) }
                        launch { tiltY.animateTo(0f, settle) }
                    }
                    is FocusInteraction.Focus -> launch { focus.animateTo(1f, up) }
                    is FocusInteraction.Unfocus -> launch { focus.animateTo(0f, up) }
                }
            }
        }
    }

    val expressive = motion.isExpressive
    val transformed = if (reduced) this else graphicsLayer {
        size[0] = this.size.width.coerceAtLeast(1f); size[1] = this.size.height.coerceAtLeast(1f)
        val p = press.value
        when (style) {
            MewCardPress.Sink -> { val s = 1f - (if (expressive) 0.045f else 0.03f) * p; scaleX = s; scaleY = s }
            MewCardPress.Lift -> {
                val s = 1f + (if (expressive) 0.05f else 0.03f) * p
                scaleX = s; scaleY = s
                translationY = -(if (expressive) 4f else 2f) * density * p
                shadowElevation = 10f * density * p
                this.shape = shape; clip = false
            }
            MewCardPress.Tilt -> {
                val max = if (expressive) 6f else 4f
                rotationX = tiltX.value * max; rotationY = tiltY.value * max
                cameraDistance = 12f * density
                val s = 1f - 0.02f * p; scaleX = s; scaleY = s
            }
            MewCardPress.GlowRing -> { val s = 1f - 0.015f * p; scaleX = s; scaleY = s }
            else -> Unit
        }
    }
    // Overlays (dim / brighten / ring / focus outline) drawn in the draw phase.
    return transformed.drawWithContent {
        drawContent()
        val p = press.value
        val f = focus.value
        val r = CornerRadius(cornerRadius.toPx())
        when {
            style == MewCardPress.Dim || (reduced && style != MewCardPress.Lift && style != MewCardPress.GlowRing) ->
                if (p > 0f) drawRoundRect(Color.Black.copy(alpha = 0.12f * p), cornerRadius = r)
            reduced && style == MewCardPress.Lift ->
                if (p > 0f) drawRoundRect(Color.White.copy(alpha = 0.06f * p), cornerRadius = r)
        }
        val ring = if (style == MewCardPress.GlowRing) maxOf(p, f) * 0.9f else f
        if (ring > 0f) {
            val w = 2.dp.toPx()
            drawRoundRect(
                color = accent.copy(alpha = ring), topLeft = Offset(w / 2, w / 2),
                size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                cornerRadius = r, style = Stroke(w),
            )
        }
    }
}
```

Hook in an upstream card (one line):
```kotlin
.then(Modifier.mewCardPress(interactionSource, shape = posterShape, accent = tokens.colors.accent)) // Mew hook
```

---

## 4. Scroll-aware chrome — `core/ui/mew/MewScrollAwareChrome.kt`

1:1 scroll-linked progress with hysteresis, then a velocity-aware spring settle (Apple projection).
`progress` is a snapshot Float read only in draw/layout lambdas.

```kotlin
package com.nuvio.app.core.ui

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.roundToInt

@Stable
internal class MewScrollAwareChromeState(
    private val collapseDistancePx: Float,
    private val hysteresisPx: Float,
    private val atTop: () -> Boolean,
    private val settleSpec: () -> AnimationSpec<Float>,
    private val snapOnly: () -> Boolean,            // Off / Reduced → threshold snap, no 1:1 morph
) {
    /** 0 = expanded, 1 = collapsed/hidden/minimized. Read ONLY in draw/layout lambdas. */
    var progress by mutableFloatStateOf(0f)
        private set
    private var slack = 0f
    private var lastDir = 0f

    fun expand() { progress = 0f; slack = 0f }

    val connection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            val dy = consumed.y
            if (dy == 0f) return Offset.Zero
            if (atTop()) { progress = 0f; slack = 0f; return Offset.Zero }
            val dir = if (dy < 0f) 1f else -1f                 // finger up / list towards end → collapse
            if (dir != lastDir) { slack = 0f; lastDir = dir }
            slack += abs(dy)
            if (slack < hysteresisPx) return Offset.Zero       // ignore micro-scrolls
            progress = if (snapOnly()) {
                if (slack >= hysteresisPx * 3) (if (dir > 0) 1f else 0f) else progress
            } else {
                (progress + dir * abs(dy) / collapseDistancePx).coerceIn(0f, 1f)
            }
            return Offset.Zero                                  // never steal scroll from the list
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            val p = progress
            if (p == 0f || p == 1f) return Velocity.Zero
            // remaining velocity (px/s), negative = towards list end = collapse
            val v = -available.y
            val projected = p + (v / 1000f) * 0.998f / (1f - 0.998f) / collapseDistancePx
            val target = when {
                abs(projected - p) > 0.05f -> if (projected > 0.5f) 1f else 0f
                else -> if (lastDir > 0f) 1f else 0f                 // direction of travel wins ties
            }
            animate(p, target, initialVelocity = v / collapseDistancePx, animationSpec = settleSpec()) { value, _ ->
                progress = value
            }   // cancelled automatically if a new drag starts (scrollable cancels the fling scope)
            return Velocity.Zero
        }
    }
}

@Composable
internal fun rememberMewScrollAwareChrome(
    atTop: () -> Boolean,
    collapseDistance: Dp = 72.dp,
    hysteresis: Dp = 8.dp,
): MewScrollAwareChromeState {
    val motion = LocalMewMotion.current
    val density = LocalDensity.current
    val latest = androidx.compose.runtime.rememberUpdatedState(motion)
    return remember(density) {
        with(density) {
            MewScrollAwareChromeState(
                collapseDistancePx = collapseDistance.toPx(),
                hysteresisPx = hysteresis.toPx(),
                atTop = atTop,
                settleSpec = { latest.value.spring(MewSpringToken.Smooth) },
                snapOnly = { latest.value.isReduced },
            )
        }
    }
}

/** Hide on scroll: draw-phase only. */
internal fun Modifier.mewHideOnScroll(state: MewScrollAwareChromeState, travelPx: () -> Float): Modifier =
    graphicsLayer {
        val p = state.progress
        translationY = p * travelPx()
        alpha = if (p < 0.7f) 1f else 1f - (p - 0.7f) / 0.3f
    }

/** Scroll-linked shrink: width via layout phase (small subtree), labels via alpha in draw phase. */
internal fun Modifier.mewPillWidth(
    state: MewScrollAwareChromeState,
    expandedInset: Dp = 28.dp,
    collapsedInset: Dp = 58.dp,
): Modifier = layout { measurable, constraints ->
    val inset = lerp(expandedInset.toPx(), collapsedInset.toPx(), state.progress).roundToInt()
    val w = (constraints.maxWidth - inset * 2).coerceAtLeast(constraints.minWidth)
    val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
    layout(constraints.maxWidth, placeable.height) {
        placeable.placeRelative((constraints.maxWidth - w) / 2, 0)
    }
}

internal fun Modifier.mewPillLabel(state: MewScrollAwareChromeState): Modifier =
    layout { measurable, constraints ->
        val f = (1f - state.progress * 2f).coerceIn(0f, 1f)            // fully gone by 50 %
        val placeable = measurable.measure(constraints)
        val h = (placeable.height * f).roundToInt()
        layout(placeable.width, h) { placeable.placeRelative(0, 0) }
    }.graphicsLayer {
        alpha = (1f - state.progress * 2f).coerceIn(0f, 1f)
        clip = true
    }

/** Recede: scale/alpha only, no layout. */
internal fun Modifier.mewRecedeOnScroll(state: MewScrollAwareChromeState): Modifier = graphicsLayer {
    val p = state.progress
    val s = 1f - 0.08f * p
    scaleX = s; scaleY = s
    alpha = 1f - 0.28f * p
    translationY = 6f * density * p
}
```

Wiring (Home list, one-line hook next to the existing connection):
```kotlin
Modifier
    .nestedScroll(navBarScrollState.nestedScrollConnection)       // upstream, unchanged
    .then(mewChrome?.let { Modifier.nestedScroll(it.connection) } ?: Modifier) // Mew hook
```
Accessibility: in the pill, `Modifier.onFocusChanged { if (it.hasFocus) state.expand() }`; at
`progress > 0.9f` for Minimize-to-orb, hidden items get `Modifier.semantics { invisibleToUser() }` and the
orb a `contentDescription`.

---

## 5. Hero layers: parallax / dissolve / depth stack / wipe, and Ken Burns

```kotlin
package com.nuvio.app.core.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** Draw-phase read of the pager position; never call from composition. */
internal fun PagerState.mewOffsetFor(page: Int): Float = (currentPage - page) + currentPageOffsetFraction

/** Artwork layer for one page. All reads happen in the layer lambda. */
internal fun Modifier.mewHeroArtworkLayer(
    pager: PagerState,
    page: Int,
    style: MewHeroTransition,
    reduced: Boolean,
    scrollOffsetPx: () -> Float,                 // from listState via derivedStateOf, read lazily
    ambient: State<Float>?,                      // Ken Burns clock, null when disabled
    ambientDirection: Float,                     // ±1 per item (hash of id)
): Modifier {
    val effective = if (reduced && style != MewHeroTransition.Dissolve) MewHeroTransition.Dissolve else style
    val base = graphicsLayer {
        val o = pager.mewOffsetFor(page)
        val vis = (1f - abs(o)).coerceIn(0f, 1f)
        val w = size.width
        var s = 1.08f
        when (effective) {
            MewHeroTransition.Dissolve, MewHeroTransition.KenBurns -> {
                alpha = vis; translationX = o * w   // cancel pager travel: layers stay put and dissolve
            }
            MewHeroTransition.ParallaxDepth -> {
                alpha = 1f; translationX = o * w * (1f - 0.06f)   // moves at 6 % of page travel
            }
            MewHeroTransition.DepthStack -> if (o > 0f) {        // outgoing (we're to the left of current)
                translationX = o * w                             // pinned in place…
                val k = o.coerceIn(0f, 1f)
                s = 1.08f * (1f - 0.08f * k); alpha = 1f - 0.6f * k
                shape = RoundedCornerShape((24 * k).dp); clip = true
            } else { alpha = 1f }
            MewHeroTransition.WipeReveal -> { alpha = 1f; translationX = o * w }
            MewHeroTransition.Classic -> Unit
        }
        // Vertical scroll parallax (non-reduced): existing constants 0.3 / max 1.3
        val sy = scrollOffsetPx()
        if (!reduced) translationY = sy * 0.3f
        // Ken Burns: scale 1.00→1.06, pan ≤ 2 % width — read the State here, not in composition.
        val a = ambient?.value
        if (a != null) { s *= 1f + 0.06f * a; translationX += ambientDirection * 0.02f * w * (a - 0.5f) }
        scaleX = s; scaleY = s
        transformOrigin = TransformOrigin.Center
    }
    return if (effective == MewHeroTransition.WipeReveal) base.drawWithContent {
        val o = pager.mewOffsetFor(page)
        if (o < 0f) {                    // incoming page from the end: reveal from the swipe edge
            val revealed = (1f + o).coerceIn(0f, 1f) * size.width
            clipRect(left = size.width - revealed) { this@drawWithContent.drawContent() }
        } else drawContent()
    } else base
}

/** Content plane (logo/title/buttons): parallax factors 0.18 / 0.30, fade over offset 0.5→0. */
internal fun Modifier.mewHeroContentLayer(pager: PagerState, page: Int, factor: Float, reduced: Boolean) =
    graphicsLayer {
        val o = pager.mewOffsetFor(page)
        alpha = (1f - abs(o) * 2f).coerceIn(0f, 1f)
        if (!reduced) translationX = -o * size.width * factor
    }

/** Ken Burns clock. Returns null when it must not run (reduced / lite / hero hidden / inactive). */
@Composable
internal fun rememberMewAmbientClock(active: Boolean): State<Float>? {
    val motion = LocalMewMotion.current
    if (!active || !motion.allowsAmbient) return null
    val half = if (motion.isExpressive) 11_000 else 14_000
    return rememberInfiniteTransition(label = "mewAmbient").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(half, easing = MewEasing.InOutSine), RepeatMode.Reverse),
        label = "mewAmbientT",
    )   // State is returned — callers pass it down; `.value` is read only in graphicsLayer.
}
```

Usage in `MewHomeHeroSection` (fixes AUDIT #1–#3):
```kotlin
val isHeroVisible by remember { derivedStateOf { scrollOffsetPx < heroHeightPx * 0.6f } }
val ambient = rememberMewAmbientClock(active = isHeroVisible && screenActive && !trailerPlaying)
// layer list keyed on currentPage only — no currentPageOffsetFraction read in composition:
val pages = remember(pagerState.currentPage, items.size) { neighbourPages(pagerState.currentPage, items.size) }
pages.forEach { page ->
    AsyncImage(…, modifier = Modifier.fillMaxSize().mewHeroArtworkLayer(
        pagerState, page, style, motion.isReduced, scrollOffsetPx = { scrollOffsetPx }, ambient, dirFor(items[page])))
}
```

---

## 6. Skeleton variants (reuse the shared clock in `core/ui/Shimmer.kt`)

```kotlin
package com.nuvio.app.core.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** Drop-in for `Modifier.skeleton()`: Classic delegates to upstream; Static never subscribes to the clock. */
@Composable
internal fun Modifier.mewSkeleton(shape: Shape = RoundedCornerShape(6.dp)): Modifier {
    val motion = LocalMewMotion.current
    var style = motion.variants.skeleton
    if (style == MewSkeletonStyle.Classic) return skeleton(shape)            // upstream, unchanged
    if (motion.isReduced) style = MewSkeletonStyle.Static
    else if (motion.lite && style != MewSkeletonStyle.Static) style = MewSkeletonStyle.Pulse
    val base = MaterialTheme.nuvio.colors.skeleton
    val highlight = MaterialTheme.nuvio.colors.shimmer
    if (style == MewSkeletonStyle.Static) return clip(shape).drawBehind { drawRect(base) }

    val progress = rememberSkeletonProgress()   // shared Animatable, stops when no consumers
    return clip(shape).drawWithCache {
        val band = size.width * 0.6f
        onDrawBehind {
            val t = progress.value                 // draw-phase read
            when (style) {
                MewSkeletonStyle.Pulse -> {
                    val k = 0.5f - 0.5f * kotlin.math.cos(2f * PI.toFloat() * t)   // 0→1→0 per loop
                    drawRect(lerp(base, highlight, 0.6f * k))
                }
                MewSkeletonStyle.Wave -> {
                    drawRect(base)
                    val x = (size.width + band) * t - band
                    drawRect(Brush.linearGradient(
                        listOf(base, highlight, base),
                        start = Offset(x, 0f), end = Offset(x + band, size.height * 0.36f),   // ~20°
                    ))
                }
                MewSkeletonStyle.Glint -> {
                    drawRect(base)
                    val cycle = (t * 2f) % 2f            // glint only on even half-cycles
                    if (cycle < 1f) {
                        val g = 24.dp.toPx(); val x = (size.width + g) * cycle - g
                        drawRect(Brush.horizontalGradient(listOf(base, highlight, base), startX = x, endX = x + g))
                    }
                }
                else -> drawRect(base)
            }
        }
    }
}
```
(`rememberSkeletonProgress` is `internal` in the same package; the provider's loop length stays 2400 ms — Pulse
reads `t` modulo for a 1600 ms feel by using `sin(2π·t·1.5)` if preferred.)

---

## 7. Carousel snap fling (M5)

```kotlin
package com.nuvio.app.core.ui

import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.math.abs
import kotlin.math.sign

/** Returns null for Classic → caller keeps its default fling. */
@Composable
internal fun mewShelfFling(state: LazyListState): FlingBehavior? {
    val motion = LocalMewMotion.current
    return when (motion.variants.carousel) {
        MewCarouselSnap.Classic -> null
        MewCarouselSnap.SnapToStart -> rememberSnapFlingBehavior(state, SnapPosition.Start)
        MewCarouselSnap.CenterPeek -> rememberSnapFlingBehavior(state, SnapPosition.Center)
        MewCarouselSnap.Paged -> {
            val base = remember(state) { SnapLayoutInfoProvider(state, SnapPosition.Start) }
            val provider = remember(base, state) {
                object : androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider by base {
                    override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float {
                        val info = state.layoutInfo
                        val page = (info.viewportEndOffset - info.viewportStartOffset).toFloat() * 0.9f
                        return sign(velocity) * minOf(abs(decayOffset), page)   // at most one page per fling
                    }
                }
            }
            remember(provider) {
                snapFlingBehavior(provider, exponentialDecay(), motion.spring(MewSpringToken.Smooth))
            }
        }
        MewCarouselSnap.MomentumProjected -> {
            val base = remember(state) { SnapLayoutInfoProvider(state, SnapPosition.Start) }
            val provider = remember(base) {
                object : androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider by base {
                    // Apple projection: v/1000 · d/(1-d), d = 0.998
                    override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float =
                        (velocity / 1000f) * 0.998f / (1f - 0.998f)
                }
            }
            remember(provider) {
                snapFlingBehavior(provider, exponentialDecay(), motion.spring(MewSpringToken.Smooth))
            }
        }
    }
}
```
Hook: `flingBehavior = mewShelfFling(rowState) ?: ScrollableDefaults.flingBehavior()` // Mew hook.

---

## 8. Haptics — `core/ui/mew/MewHaptics.kt`

```kotlin
package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.time.TimeSource

internal enum class MewHapticEvent(val type: HapticFeedbackType, val minLevel: MewHapticsLevel) {
    LongPressMenu(HapticFeedbackType.LongPress, MewHapticsLevel.Subtle),
    Commit(HapticFeedbackType.Confirm, MewHapticsLevel.Subtle),
    Failure(HapticFeedbackType.Reject, MewHapticsLevel.Subtle),
    RefreshThreshold(HapticFeedbackType.GestureThresholdActivate, MewHapticsLevel.Subtle),
    ToggleOn(HapticFeedbackType.ToggleOn, MewHapticsLevel.Standard),
    ToggleOff(HapticFeedbackType.ToggleOff, MewHapticsLevel.Standard),
    SegmentSelect(HapticFeedbackType.SegmentTick, MewHapticsLevel.Standard),
    DismissThreshold(HapticFeedbackType.GestureThresholdActivate, MewHapticsLevel.Standard),
    OrbExpand(HapticFeedbackType.ContextClick, MewHapticsLevel.Standard),
    GestureDismissed(HapticFeedbackType.GestureEnd, MewHapticsLevel.Rich),
    SnapSettle(HapticFeedbackType.SegmentFrequentTick, MewHapticsLevel.Rich),
}

@Stable
internal class MewHaptics(private val feedback: HapticFeedback, private val level: MewHapticsLevel) {
    private var lastTick = TimeSource.Monotonic.markNow()
    fun perform(event: MewHapticEvent) {
        if (level == MewHapticsLevel.Classic || level == MewHapticsLevel.Off) return
        if (level.ordinal < event.minLevel.ordinal) return
        if (event == MewHapticEvent.SnapSettle) {             // rate limit frequent ticks
            if (lastTick.elapsedNow().inWholeMilliseconds < 120) return
            lastTick = TimeSource.Monotonic.markNow()
        }
        feedback.performHapticFeedback(event.type)
    }
}

@Composable
internal fun rememberMewHaptics(): MewHaptics {
    val feedback = LocalHapticFeedback.current
    val level = LocalMewMotion.current.variants.haptics
    return remember(feedback, level) { MewHaptics(feedback, level) }
}
```
Enum order `Classic, Off, Subtle, Standard, Rich` makes the ordinal gate work. Fire `perform` in the same
callback that commits the visual change (e.g. inside `onValueChange`, or on the frame the snap settles via
`snapshotFlow { state.isScrollInProgress }.filter { !it }`).

---

## 9. Enter/exit helpers + recede (sheets, FAB, state swaps)

```kotlin
package com.nuvio.app.core.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Anchored pop / fade-scale enter. Never scale below 0.9; origin = trigger (modals: center). */
internal fun MewMotionScheme.popEnter(origin: TransformOrigin = TransformOrigin.Center): EnterTransition =
    if (isReduced) fadeIn(tween(MewDuration.Fast))
    else fadeIn(tween(MewDuration.Fast)) + scaleIn(spring(MewSpringToken.Snappy), initialScale = 0.94f, transformOrigin = origin)

internal fun MewMotionScheme.popExit(origin: TransformOrigin = TransformOrigin.Center): ExitTransition =
    if (isReduced) fadeOut(tween(MewDuration.Fast))
    else fadeOut(tween(MewDuration.Fast)) + scaleOut(tween(MewDuration.Fast), targetScale = 0.96f, transformOrigin = origin)

/** Rise for staggered details sections; index capped at 6. */
internal fun MewMotionScheme.riseEnter(index: Int, distancePx: Int): EnterTransition {
    if (isReduced) return fadeIn(tween(MewDuration.Fast))
    val delay = (index.coerceAtMost(6)) * if (isExpressive) 55 else 40
    return fadeIn(tween(MewDuration.Emphasized, delayMillis = delay)) +
        slideInVertically(tween(MewDuration.Emphasized, delayMillis = delay)) { distancePx }
}

/** Parent recede under a sheet stack; progress is the sheet's settled-or-dragged fraction (0..1). */
internal fun Modifier.mewRecede(enabled: Boolean, progress: () -> Float): Modifier =
    if (!enabled) this else graphicsLayer {
        val p = progress().coerceIn(0f, 1f)
        if (p == 0f) return@graphicsLayer
        val s = 1f - 0.06f * p
        scaleX = s; scaleY = s
        translationY = 8f * density * p
        shape = RoundedCornerShape((16f * p).dp)
        clip = true
    }
```
The scrim is drawn by the sheet host with `alpha = 0.32f * progress()` inside `drawBehind` — derived from
the same `progress` so overlay and sheet never drift (gesture-interactions "linked values").

---

## 10. Tests (commonTest, no device needed)

- `resolveMewIntensity`: scale 0 → Off for every user value except Classic→Off; scale 0.5 → ≤Reduced; lite
  caps Expressive → Standard; Classic stays Classic when signals are normal.
- `MewMotionScheme.spring(Off)` returns `SnapSpec`; Reduced damping == 1f.
- Projection: `project(1000 px/s) ≈ 499 px` (`1 · 0.998/0.002`).
- Stored settings: decoding JSON without motion keys yields all Classic; unknown string `"Wobbly"` → Classic.
- `MewHaptics` gate: Subtle drops `SegmentSelect`; Rich rate-limits `SnapSettle` within 120 ms.
