package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.nuvio.app.features.details.MetaScreenSettingsRepository
import com.nuvio.app.features.home.HomeCatalogSettingsRepository
import com.nuvio.app.features.home.HomeHeroStyle
import com.nuvio.app.features.profiles.ProfileRepository
import com.nuvio.app.features.settings.MewStudioContext
import com.nuvio.app.features.settings.MewStudioResolved
import com.nuvio.app.features.settings.MewStudioSettingsRepository
import com.nuvio.app.features.settings.NavBarStyle
import com.nuvio.app.features.settings.NuvioEnhancedSettingsRepository
import com.nuvio.app.features.settings.ThemeSettingsRepository
import com.nuvio.app.features.settings.resolveMewStudio

private class FixedMewStudioState(override val value: MewStudioResolved) : State<MewStudioResolved>

private val LocalMewStudioState = staticCompositionLocalOf<State<MewStudioResolved>> {
    FixedMewStudioState(MewStudioResolved.Classic)
}

/**
 * App-wide resolved Mew Studio state (DECISIONS D3). Default = [MewStudioResolved.Classic], so composables
 * outside the provider (tests, previews) behave exactly like today.
 *
 * Read with `LocalMewStudio.current`. The value lives in a stable [State] holder, so a Studio / settings /
 * signal change recomposes only the composables that read `current`, not the provider's scope (M4).
 */
internal object LocalMewStudio {
    val current: MewStudioResolved
        @Composable get() = LocalMewStudioState.current.value

    /** Fixed value (picker tiles, compare previews, tests). */
    infix fun provides(value: MewStudioResolved): ProvidedValue<*> =
        LocalMewStudioState provides FixedMewStudioState(value)

    /** Live holder from [rememberMewStudioResolved]. */
    infix fun provides(state: State<MewStudioResolved>): ProvidedValue<*> = LocalMewStudioState provides state
}

/** Shorthand for the motion scheme inside [LocalMewStudio]. */
internal val mewMotion: MewMotionScheme
    @Composable get() = LocalMewStudio.current.motion

/**
 * Used by the single `// Mew hook` in MainAppContent:
 * `LocalMewStudio provides rememberMewStudioResolved(),` inside the existing CompositionLocalProvider.
 * Collects flows into States without reading them here; only the derived state is read by consumers.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun rememberMewStudioResolved(): State<MewStudioResolved> {
    remember {
        MewStudioSettingsRepository.ensureLoaded()
        NuvioEnhancedSettingsRepository.ensureLoaded()
    }
    LaunchedEffect(Unit) {
        // Follow the active profile (ProfileScopedKey); reloads only when the id actually changed.
        ProfileRepository.state.collect { MewStudioSettingsRepository.onProfileChanged() }
    }
    // N2: don't lose a debounced write if the process dies in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { MewStudioSettingsRepository.flush() }

    val studio = MewStudioSettingsRepository.uiState.collectAsState()
    val legacy = NuvioEnhancedSettingsRepository.uiState.collectAsState()
    val home = HomeCatalogSettingsRepository.uiState.collectAsState()
    val meta = MetaScreenSettingsRepository.uiState.collectAsState()
    val navBarStyle = ThemeSettingsRepository.navBarStyle.collectAsState()
    val signals = rememberSystemMotionSignals()
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    return remember(windowInfo, density) {
        derivedStateOf {
            val size = windowInfo.containerSize
            val widthDp = with(density) { size.width.toDp() }
            val heightDp = with(density) { size.height.toDp() }
            val homeState = home.value
            val signalState = signals.value
            val context = MewStudioContext(
                signals = signalState,
                isTablet = minOf(widthDp.value, heightDp.value) >= 600f,
                isLandscape = size.width > size.height,
                upstreamHeroActive = homeState.heroStyle == HomeHeroStyle.CARD || homeState.heroTrailerPlaybackEnabled,
                floatingBottomBar = navBarStyle.value != NavBarStyle.CLASSIC,
                detailTabsEnabled = meta.value.tabLayout,
                screenReaderEnabled = signalState.screenReader,
            )
            resolveMewStudio(studio.value, legacy.value, context)
        }
    }
}
