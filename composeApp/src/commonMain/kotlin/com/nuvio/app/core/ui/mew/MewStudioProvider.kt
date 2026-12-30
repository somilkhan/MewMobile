package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.features.home.HomeHeroStyle
import com.nuvio.app.features.home.HomeCatalogSettingsRepository
import com.nuvio.app.features.profiles.ProfileRepository
import com.nuvio.app.features.settings.MewStudioContext
import com.nuvio.app.features.settings.MewStudioResolved
import com.nuvio.app.features.settings.MewStudioSettingsRepository
import com.nuvio.app.features.settings.NuvioEnhancedSettingsRepository
import com.nuvio.app.features.settings.resolveMewStudio

/**
 * App-wide resolved Mew Studio state (DECISIONS D3). Default = [MewStudioResolved.Classic], so composables
 * outside the provider (tests, previews) behave exactly like today.
 */
internal val LocalMewStudio = compositionLocalOf { MewStudioResolved.Classic }

/** Shorthand for the motion scheme inside [LocalMewStudio]. */
internal val mewMotion: MewMotionScheme
    @Composable get() = LocalMewStudio.current.motion

/**
 * Used by the single `// Mew hook` in MainAppContent:
 * `LocalMewStudio provides rememberMewStudioResolved(),` inside the existing CompositionLocalProvider.
 */
@Composable
internal fun rememberMewStudioResolved(): MewStudioResolved {
    remember {
        MewStudioSettingsRepository.ensureLoaded()
        NuvioEnhancedSettingsRepository.ensureLoaded()
    }
    val profileState by ProfileRepository.state.collectAsStateWithLifecycle()
    LaunchedEffect(profileState) {
        // Follow the active profile (ProfileScopedKey); reloads only when the id actually changed.
        MewStudioSettingsRepository.onProfileChanged()
    }
    val studio by MewStudioSettingsRepository.uiState.collectAsStateWithLifecycle()
    val legacy by NuvioEnhancedSettingsRepository.uiState.collectAsStateWithLifecycle()
    val home by HomeCatalogSettingsRepository.uiState.collectAsStateWithLifecycle()
    val signals by rememberSystemMotionSignals()
    val upstreamHeroActive = home.heroStyle == HomeHeroStyle.CARD || home.heroTrailerPlaybackEnabled
    val context = remember(signals, upstreamHeroActive) {
        MewStudioContext(signals = signals, upstreamHeroActive = upstreamHeroActive)
    }
    return remember(studio, legacy, context) { resolveMewStudio(studio, legacy, context) }
}
