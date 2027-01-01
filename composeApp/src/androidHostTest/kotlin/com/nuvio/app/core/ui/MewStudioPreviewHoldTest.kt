package com.nuvio.app.core.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Regression for "Compare with Default" on the Studio Hero banner page: the preview sits under a touch
 * shield, so only the frame can see a press. Holding the frame (over the shield) must set the held state,
 * releasing must clear it, and a tap or a drag must never flash it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h800dp-mdpi")
class MewStudioPreviewHoldTest {
    @get:Rule
    val compose = createComposeRule()

    private val held = mutableStateOf(false)

    private fun setFrame() = compose.setContent {
        Box(Modifier.size(200.dp, 320.dp).testTag("frame").mewPreviewHold(held)) {
            // Same stacking as MewStudioPreviewFrame: the shield is the top-most hit target.
            Box(Modifier.matchParentSize().mewSwallowTouches())
        }
    }

    @Test
    fun holdOverTheShieldSetsHeldAndReleaseClearsIt() {
        setFrame()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("frame").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(MewPreviewHoldMs + 200)
        compose.waitForIdle()
        assertTrue(held.value, "held while the press rests on the preview")
        compose.onNodeWithTag("frame").performTouchInput { up() }
        compose.mainClock.advanceTimeBy(50)
        compose.waitForIdle()
        assertFalse(held.value, "released")
    }

    @Test
    fun tapAndDragNeverShowCompare() {
        setFrame()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("frame").performTouchInput { down(center); up() }
        compose.mainClock.advanceTimeBy(MewPreviewHoldMs + 200)
        compose.waitForIdle()
        assertFalse(held.value, "tap")
        compose.onNodeWithTag("frame").performTouchInput { down(center); moveBy(androidx.compose.ui.geometry.Offset(0f, 120f)) }
        compose.mainClock.advanceTimeBy(MewPreviewHoldMs + 200)
        compose.waitForIdle()
        assertFalse(held.value, "drag past touch slop")
        compose.onNodeWithTag("frame").performTouchInput { up() }
    }
}
