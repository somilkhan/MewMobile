package com.nuvio.app.features.downloads

import kotlin.test.Test
import kotlin.test.assertEquals

class DownloadsTaskHandleTest {
    @Test
    fun `pause keeps the old cancel behaviour when a platform has no pause`() {
        var cancels = 0
        val handle = object : DownloadsTaskHandle {
            override fun cancel() {
                cancels++
            }
        }

        handle.pause()

        assertEquals(1, cancels)
    }
}
