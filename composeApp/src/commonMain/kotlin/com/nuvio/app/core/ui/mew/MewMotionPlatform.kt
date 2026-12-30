package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State

/** OS motion / performance signals feeding the Mew motion clamp (SYSTEM.md §1, OPTION_MATRIX G-06). */
@Immutable
internal data class SystemMotionSignals(
    val animatorScale: Float = 1f,
    val animationsDisabled: Boolean = false,
    val reduceMotion: Boolean = false,
    val lowRam: Boolean = false,
    val powerSave: Boolean = false,
    /** Android API level; 0 on other platforms. */
    val sdkInt: Int = 0,
    /** TalkBack (touch exploration) / VoiceOver running. */
    val screenReader: Boolean = false,
)

/** Observed live (animator scale, power-save / low power, Reduce Motion, TalkBack / VoiceOver). */
@Composable
internal expect fun rememberSystemMotionSignals(): State<SystemMotionSignals>
