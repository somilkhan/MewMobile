package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewCardPress
import com.nuvio.app.core.ui.MewCarouselSnap
import com.nuvio.app.core.ui.MewDetailsEntrance
import com.nuvio.app.core.ui.MewFabExpand
import com.nuvio.app.core.ui.MewHapticsLevel
import com.nuvio.app.core.ui.MewHeroTransition
import com.nuvio.app.core.ui.MewMotionIntensity
import com.nuvio.app.core.ui.MewMotionVariants
import com.nuvio.app.core.ui.MewNavPillBehavior
import com.nuvio.app.core.ui.MewNavTransition
import com.nuvio.app.core.ui.MewPerformanceMode
import com.nuvio.app.core.ui.MewSheetPresentation
import com.nuvio.app.core.ui.MewSkeletonStyle
import com.nuvio.app.core.ui.MewStateTransition
import kotlinx.serialization.Serializable

// Mew Studio section model. Owner: foundation (DECISIONS D7). Enums live in core/ui/mew/MewMotion.kt.

/** `studio.motion` — M1…M14 (OPTION_MATRIX §12 MO-01…14). Every default is Classic (= today). */
@Immutable
@Serializable
internal data class MewMotionPrefs(
    val intensity: MewMotionIntensity = MewMotionIntensity.Classic,
    val navPill: MewNavPillBehavior = MewNavPillBehavior.Classic,
    val hero: MewHeroTransition = MewHeroTransition.Classic,
    val cardPress: MewCardPress = MewCardPress.Classic,
    val carousel: MewCarouselSnap = MewCarouselSnap.Classic,
    val sheet: MewSheetPresentation = MewSheetPresentation.Classic,
    val details: MewDetailsEntrance = MewDetailsEntrance.Classic,
    val fab: MewFabExpand = MewFabExpand.Classic,
    val state: MewStateTransition = MewStateTransition.Classic,
    val skeleton: MewSkeletonStyle = MewSkeletonStyle.Classic,
    val haptics: MewHapticsLevel = MewHapticsLevel.Classic,
    val sharedElements: Boolean = true,
    val performance: MewPerformanceMode = MewPerformanceMode.Auto,
    val navTransition: MewNavTransition = MewNavTransition.Classic,
) {
    fun variants(): MewMotionVariants = MewMotionVariants(
        navPill = navPill,
        hero = hero,
        cardPress = cardPress,
        carousel = carousel,
        sheet = sheet,
        details = details,
        fab = fab,
        state = state,
        skeleton = skeleton,
        nav = navTransition,
        haptics = haptics,
        sharedElements = sharedElements,
    )
}
