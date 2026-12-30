package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSProcessInfoPowerStateDidChangeNotification
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityIsVoiceOverRunning
import platform.UIKit.UIAccessibilityReduceMotionStatusDidChangeNotification
import platform.UIKit.UIAccessibilityVoiceOverStatusDidChangeNotification

private fun readMewSystemMotionSignals(): SystemMotionSignals = SystemMotionSignals(
    reduceMotion = UIAccessibilityIsReduceMotionEnabled(),
    powerSave = NSProcessInfo.processInfo.lowPowerModeEnabled,
    screenReader = UIAccessibilityIsVoiceOverRunning(),
)

@Composable
internal actual fun rememberSystemMotionSignals(): State<SystemMotionSignals> {
    val state = remember { mutableStateOf(readMewSystemMotionSignals()) }
    DisposableEffect(Unit) {
        val center = NSNotificationCenter.defaultCenter
        val observers = listOf(
            UIAccessibilityReduceMotionStatusDidChangeNotification,
            UIAccessibilityVoiceOverStatusDidChangeNotification,
            NSProcessInfoPowerStateDidChangeNotification,
        ).map { name ->
            center.addObserverForName(name, `object` = null, queue = NSOperationQueue.mainQueue) { _ ->
                state.value = readMewSystemMotionSignals()
            }
        }
        onDispose { observers.forEach { center.removeObserver(it) } }
    }
    return state
}
