package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
internal actual fun rememberSystemMotionSignals(): State<SystemMotionSignals> = remember {
    mutableStateOf(SystemMotionSignals(reduceMotion = UIAccessibilityIsReduceMotionEnabled()))
}
