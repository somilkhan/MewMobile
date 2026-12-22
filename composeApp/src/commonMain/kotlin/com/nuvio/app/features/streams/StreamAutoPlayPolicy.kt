package com.nuvio.app.features.streams

import com.nuvio.app.features.player.PlayerSettingsUiState

object StreamAutoPlayPolicy {
    fun isEffectivelyEnabled(
        settings: PlayerSettingsUiState,
        cloudStreamRoute: Boolean = false,
        cloudStreamAutoPlayEnabled: Boolean = true,
    ): Boolean {
        // A CloudStream route is an explicit title pick: auto-play it unless the
        // user turned the CS-specific setting off.
        if (cloudStreamRoute && cloudStreamAutoPlayEnabled) return true
        if (settings.streamReuseLastLinkEnabled) return true
        if (SmartStreamSettingsRepository.state.value.autoPlay) return true
        if (settings.streamAutoPlayReuseBingeGroup && settings.streamAutoPlayPreferBingeGroup) return true

        return when (settings.streamAutoPlayMode) {
            StreamAutoPlayMode.MANUAL -> false
            StreamAutoPlayMode.FIRST_STREAM -> true
            StreamAutoPlayMode.REGEX_MATCH -> isRegexSelectionConfigured(settings.streamAutoPlayRegex)
        }
    }

    /**
     * Mode used by the selector. A CS route with the Mew setting on behaves like
     * FIRST_STREAM when the global mode is MANUAL; every other combination keeps
     * the user's mode untouched.
     */
    fun effectiveMode(
        settings: PlayerSettingsUiState,
        cloudStreamRoute: Boolean = false,
        cloudStreamAutoPlayEnabled: Boolean = true,
    ): StreamAutoPlayMode =
        if (
            cloudStreamRoute &&
            cloudStreamAutoPlayEnabled &&
            settings.streamAutoPlayMode == StreamAutoPlayMode.MANUAL
        ) {
            StreamAutoPlayMode.FIRST_STREAM
        } else {
            settings.streamAutoPlayMode
        }

    fun isRegexSelectionConfigured(regexPattern: String): Boolean {
        val pattern = regexPattern.trim()
        if (pattern.isEmpty() || !pattern.any { it.isLetterOrDigit() }) return false
        return runCatching { Regex(pattern, RegexOption.IGNORE_CASE) }.isSuccess
    }
}
