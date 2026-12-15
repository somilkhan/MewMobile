package com.nuvio.app.features.tutorial

// Mew: hosts the guided tours in the app shell and on the CloudStream settings page.
// The shell hook decides when the app tour may start and draws the overlay; the
// CloudStream hook only marks its page as shown. Both are one-line `// Mew hook` calls.

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nuvio.composeapp.generated.resources.*
import nuvio.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * App-shell host: starts the app tour when it may run and draws whichever tour is
 * active. The facts come from the shell's existing navigation state.
 */
@Composable
internal fun MewTutorialHost(
    ready: Boolean,
    onMainTabs: Boolean,
    onHome: Boolean,
    playbackActive: Boolean,
    switchingProfile: Boolean,
) {
    MewTutorials.ensureLoaded()
    val state by MewTutorials.state.collectAsStateWithLifecycle()
    LaunchedEffect(
        ready,
        onMainTabs,
        onHome,
        playbackActive,
        switchingProfile,
        state.activeTour,
        state.seenTours,
    ) {
        MewTutorials.maybeStartAppTour(
            ready = ready,
            onMainTabs = onMainTabs,
            onHome = onHome,
            playbackActive = playbackActive,
            switchingProfile = switchingProfile,
        )
    }
    val step = state.step ?: return
    MewTutorialOverlay(
        state = state,
        stepCopy = mewTutorialStepCopy(step),
        labels = MewTutorialLabels(
            skip = stringResource(Res.string.mew_tutorial_skip),
            back = stringResource(Res.string.mew_tutorial_back),
            next = stringResource(Res.string.mew_tutorial_next),
            done = stringResource(Res.string.mew_tutorial_done),
            progress = stringResource(Res.string.mew_tutorial_progress, state.stepIndex + 1, state.stepCount),
        ),
        icon = painterResource(mewTutorialStepIcon(step)),
        onNext = MewTutorials::next,
        onBack = MewTutorials::back,
        onSkip = MewTutorials::skip,
    )
}

/** CloudStream settings hook: its page is on screen, so the CS tour may start once. */
@Composable
internal fun MewTutorialCloudStreamHook() {
    LaunchedEffect(Unit) {
        MewTutorials.maybeStartCloudStreamTour()
    }
}

@Composable
private fun mewTutorialStepCopy(step: MewTutorialStep): MewTutorialStepCopy = when (step) {
    MewTutorialStep.APP_HOME -> MewTutorialStepCopy(
        title = stringResource(Res.string.mew_tutorial_app_home_title),
        body = stringResource(Res.string.mew_tutorial_app_home_body),
    )
    MewTutorialStep.APP_SEARCH -> MewTutorialStepCopy(
        title = stringResource(Res.string.mew_tutorial_app_search_title),
        body = stringResource(Res.string.mew_tutorial_app_search_body),
    )
    MewTutorialStep.APP_LIBRARY -> MewTutorialStepCopy(
        title = stringResource(Res.string.mew_tutorial_app_library_title),
        body = stringResource(Res.string.mew_tutorial_app_library_body),
    )
    MewTutorialStep.APP_PROFILE -> MewTutorialStepCopy(
        title = stringResource(Res.string.mew_tutorial_app_profile_title),
        body = stringResource(Res.string.mew_tutorial_app_profile_body),
    )
    MewTutorialStep.APP_CLOUDSTREAM -> MewTutorialStepCopy(
        title = stringResource(Res.string.mew_tutorial_app_cloudstream_title),
        body = stringResource(Res.string.mew_tutorial_app_cloudstream_body),
    )
    MewTutorialStep.CLOUDSTREAM_ADD_REPOSITORY -> MewTutorialStepCopy(
        title = stringResource(Res.string.mew_tutorial_cloudstream_add_repository_title),
        body = stringResource(Res.string.mew_tutorial_cloudstream_add_repository_body),
    )
    MewTutorialStep.CLOUDSTREAM_INSTALL_EXTENSIONS -> MewTutorialStepCopy(
        title = stringResource(Res.string.mew_tutorial_cloudstream_install_extensions_title),
        body = stringResource(Res.string.mew_tutorial_cloudstream_install_extensions_body),
    )
    MewTutorialStep.CLOUDSTREAM_PICK_PROVIDER -> MewTutorialStepCopy(
        title = stringResource(Res.string.mew_tutorial_cloudstream_pick_provider_title),
        body = stringResource(Res.string.mew_tutorial_cloudstream_pick_provider_body),
    )
    MewTutorialStep.CLOUDSTREAM_SEARCH -> MewTutorialStepCopy(
        title = stringResource(Res.string.mew_tutorial_cloudstream_search_title),
        body = stringResource(Res.string.mew_tutorial_cloudstream_search_body),
    )
    MewTutorialStep.CLOUDSTREAM_PLAY -> MewTutorialStepCopy(
        title = stringResource(Res.string.mew_tutorial_cloudstream_play_title),
        body = stringResource(Res.string.mew_tutorial_cloudstream_play_body),
    )
}

/** Existing Mew artwork only: the mascots, logo and brand mark already in the app. */
private fun mewTutorialStepIcon(step: MewTutorialStep): DrawableResource = when (step) {
    MewTutorialStep.APP_HOME -> Res.drawable.mew_mascot_cat
    MewTutorialStep.APP_SEARCH -> Res.drawable.mew_mascot_dizzy_cat
    MewTutorialStep.APP_LIBRARY -> Res.drawable.mew_mascot_dizzy_rabbit
    MewTutorialStep.APP_PROFILE -> Res.drawable.mew_logo
    MewTutorialStep.APP_CLOUDSTREAM -> Res.drawable.mew_brand_logo
    MewTutorialStep.CLOUDSTREAM_ADD_REPOSITORY -> Res.drawable.mew_brand_logo
    MewTutorialStep.CLOUDSTREAM_INSTALL_EXTENSIONS -> Res.drawable.mew_mascot_dizzy_cat
    MewTutorialStep.CLOUDSTREAM_PICK_PROVIDER -> Res.drawable.mew_mascot_cat
    MewTutorialStep.CLOUDSTREAM_SEARCH -> Res.drawable.mew_mascot_dizzy_rabbit
    MewTutorialStep.CLOUDSTREAM_PLAY -> Res.drawable.mew_logo
}
