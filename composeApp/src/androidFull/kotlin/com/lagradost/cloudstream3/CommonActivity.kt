package com.lagradost.cloudstream3

import android.app.Activity
import android.content.res.Resources
import android.util.Log
import android.widget.Toast
import androidx.annotation.MainThread
import androidx.annotation.StringRes
import com.lagradost.cloudstream3.utils.UiText
import java.lang.ref.WeakReference
import kotlin.math.max
import kotlin.math.min

/**
 * Current-activity ABI used by extensions that need a UI-bound Android context.
 *
 * UPSTREAM: app/src/main/java/com/lagradost/cloudstream3/CommonActivity.kt. Extensions call
 * `CommonActivity.showToast(...)` and the screen-size getters directly; signatures and default
 * parameters must match so the compiled `showToast$default` bridges resolve at runtime.
 */
object CommonActivity {
    private const val TAG = "COMPACT"

    private var activityReference: WeakReference<Activity>? = null

    var activity: Activity?
        get() = activityReference?.get()
        private set(value) {
            activityReference = value?.let(::WeakReference)
        }

    fun setActivityInstance(newActivity: Activity?) {
        activity = newActivity
    }

    private val displayMetrics get() = Resources.getSystem().displayMetrics

    // screenWidth and screenHeight always refer to the screen in landscape orientation.
    val screenWidth: Int
        get() = max(displayMetrics.widthPixels, displayMetrics.heightPixels)
    val screenHeight: Int
        get() = min(displayMetrics.widthPixels, displayMetrics.heightPixels)
    val screenWidthWithOrientation: Int
        get() = displayMetrics.widthPixels
    val screenHeightWithOrientation: Int
        get() = displayMetrics.heightPixels

    private fun UiText.resolve(act: Activity): String? = when (this) {
        is UiText.DynamicString -> value
        is UiText.StringResource -> runCatching {
            if (args.isEmpty()) act.getString(resId) else act.getString(resId, *args.toTypedArray())
        }.getOrNull()
    }

    @Volatile
    private var currentToast: Toast? = null

    fun showToast(@StringRes message: Int, duration: Int? = null) {
        val act = activity ?: return
        act.runOnUiThread { showToast(act, act.getString(message), duration) }
    }

    fun showToast(message: String?, duration: Int? = null) {
        val act = activity ?: return
        act.runOnUiThread { showToast(act, message, duration) }
    }

    fun showToast(message: UiText?, duration: Int? = null) {
        val act = activity ?: return
        if (message == null) return
        act.runOnUiThread { showToast(act, message.resolve(act) ?: return@runOnUiThread, duration) }
    }

    @MainThread
    fun showToast(act: Activity?, text: UiText, duration: Int) {
        if (act == null) return
        showToast(act, text.resolve(act) ?: return, duration)
    }

    @MainThread
    fun showToast(act: Activity?, @StringRes message: Int, duration: Int? = null) {
        if (act == null) return
        showToast(act, act.getString(message), duration)
    }

    @MainThread
    fun showToast(act: Activity?, message: String?, duration: Int? = null) {
        if (act == null || message == null) {
            Log.w(TAG, "invalid showToast act = $act message = $message")
            return
        }
        runCatching { currentToast?.cancel() }
        currentToast = runCatching {
            Toast.makeText(act, message, duration ?: Toast.LENGTH_SHORT).also(Toast::show)
        }.onFailure { Log.w(TAG, "showToast failed", it) }.getOrNull()
    }
}
