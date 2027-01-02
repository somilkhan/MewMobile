package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import com.nuvio.app.AppScreenTab
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow

/** Tab switches requested by Mew surfaces (FB-03 Search shortcut). Collected by one `// Mew hook` in MainAppContent. */
internal object MewTabRequests {
    private val requests = MutableSharedFlow<AppScreenTab>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    fun request(tab: AppScreenTab) {
        requests.tryEmit(tab)
    }

    @Composable
    fun Effect(enabled: Boolean, onTab: (AppScreenTab) -> Unit) {
        val latest = rememberUpdatedState(onTab)
        LaunchedEffect(enabled) {
            if (!enabled) return@LaunchedEffect
            requests.collect { latest.value(it) }
        }
    }
}
