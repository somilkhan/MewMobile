package com.nuvio.app.features.tutorial

import android.app.Application
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nuvio.app.core.ui.NuvioTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h800dp")
class MewTutorialOverlayTest {
    @get:Rule
    val compose = createComposeRule()

    private val labels = MewTutorialLabels(
        skip = "Skip",
        back = "Back",
        next = "Next",
        done = "Done",
        progress = "Step 1 of 5",
    )

    private fun show(
        state: MewTutorialState,
        onNext: () -> Unit = {},
        onBack: () -> Unit = {},
        onSkip: () -> Unit = {},
    ) {
        compose.setContent {
            NuvioTheme {
                MewTutorialOverlay(
                    state = state,
                    stepCopy = MewTutorialStepCopy(
                        title = "Your home",
                        body = "Continue watching lives here.",
                    ),
                    labels = labels,
                    icon = null,
                    onNext = onNext,
                    onBack = onBack,
                    onSkip = onSkip,
                )
            }
        }
    }

    @Test
    fun firstStepShowsNextAndSkipButNoBack() {
        show(MewTutorialEngine.start(MewTutorialState(), MewTutorialTour.APP))

        compose.onNodeWithText("Your home").assertIsDisplayed()
        compose.onNodeWithText("Continue watching lives here.").assertIsDisplayed()
        compose.onNodeWithText("Next").assertIsDisplayed()
        compose.onNodeWithText("Skip").assertIsDisplayed()
        compose.onNodeWithText("Back").assertDoesNotExist()
    }

    @Test
    fun progressIsAnnounced() {
        show(MewTutorialEngine.start(MewTutorialState(), MewTutorialTour.APP))

        compose.onNodeWithContentDescription("Step 1 of 5").assertIsDisplayed()
    }

    @Test
    fun actionsCallTheirCallbacks() {
        var next = 0
        var back = 0
        var skip = 0
        show(
            state = MewTutorialState(activeTour = MewTutorialTour.APP, stepIndex = 2),
            onNext = { next++ },
            onBack = { back++ },
            onSkip = { skip++ },
        )

        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Skip").performClick()

        compose.runOnIdle {
            assertEquals(1, next)
            assertEquals(1, back)
            assertEquals(1, skip)
        }
    }

    @Test
    fun lastStepShowsDone() {
        val lastIndex = MewTutorialStep.stepsOf(MewTutorialTour.APP).size - 1
        show(MewTutorialState(activeTour = MewTutorialTour.APP, stepIndex = lastIndex))

        compose.onNodeWithText("Done").assertIsDisplayed()
        compose.onNodeWithText("Next").assertDoesNotExist()
    }

    @Test
    fun inactiveStateDrawsNothing() {
        show(MewTutorialState())

        compose.onNodeWithText("Your home").assertDoesNotExist()
    }
}
