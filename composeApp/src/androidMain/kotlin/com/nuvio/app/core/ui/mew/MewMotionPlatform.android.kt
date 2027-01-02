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
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private const val MEW_LOW_RAM_BYTES = 3L * 1024 * 1024 * 1024

internal fun readMewSystemMotionSignals(context: Context): SystemMotionSignals {
    val scale = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    val animatorsEnabled = if (Build.VERSION.SDK_INT >= 26) ValueAnimator.areAnimatorsEnabled() else scale > 0f
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memory = ActivityManager.MemoryInfo()
    runCatching { activityManager?.getMemoryInfo(memory) }
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    return SystemMotionSignals(
        animatorScale = scale,
        animationsDisabled = scale == 0f || !animatorsEnabled,
        reduceMotion = false, // Android has no separate flag; "Remove animations" sets the scale to 0.
        lowRam = activityManager?.isLowRamDevice == true ||
            memory.totalMem in 1 until MEW_LOW_RAM_BYTES ||
            Build.VERSION.SDK_INT < 26,
        powerSave = powerManager?.isPowerSaveMode == true,
        sdkInt = Build.VERSION.SDK_INT,
        screenReader = (context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager)
            ?.let { it.isEnabled && it.isTouchExplorationEnabled } == true,
    )
}

@Composable
internal actual fun rememberSystemMotionSignals(): State<SystemMotionSignals> {
    val context = LocalContext.current.applicationContext
    val state = remember(context) { mutableStateOf(readMewSystemMotionSignals(context)) }
    DisposableEffect(context) {
        val refresh = { state.value = readMewSystemMotionSignals(context) }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refresh()
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer,
            )
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                refresh()
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        val registered = runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
        }.isSuccess
        val accessibility = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val touchListener = AccessibilityManager.TouchExplorationStateChangeListener { refresh() }
        runCatching { accessibility?.addTouchExplorationStateChangeListener(touchListener) }
        onDispose {
            runCatching { accessibility?.removeTouchExplorationStateChangeListener(touchListener) }
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
            if (registered) runCatching { context.unregisterReceiver(receiver) }
        }
    }
    return state
}
