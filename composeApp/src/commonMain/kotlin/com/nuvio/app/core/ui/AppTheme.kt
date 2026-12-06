package com.nuvio.app.core.ui

import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.theme_amber
import nuvio.composeapp.generated.resources.theme_amethyst
import nuvio.composeapp.generated.resources.theme_arctic_blue
import nuvio.composeapp.generated.resources.theme_blossom
import nuvio.composeapp.generated.resources.theme_crimson
import nuvio.composeapp.generated.resources.theme_custom
import nuvio.composeapp.generated.resources.theme_emerald
import nuvio.composeapp.generated.resources.theme_gold
import nuvio.composeapp.generated.resources.theme_graphite
import nuvio.composeapp.generated.resources.theme_jade
import nuvio.composeapp.generated.resources.theme_lagoon
import nuvio.composeapp.generated.resources.theme_messenger
import nuvio.composeapp.generated.resources.theme_mew
import nuvio.composeapp.generated.resources.theme_ocean
import nuvio.composeapp.generated.resources.theme_rose
import nuvio.composeapp.generated.resources.theme_rose_gold
import nuvio.composeapp.generated.resources.theme_sumi
import nuvio.composeapp.generated.resources.theme_sunset
import nuvio.composeapp.generated.resources.theme_violet
import nuvio.composeapp.generated.resources.theme_white
import org.jetbrains.compose.resources.StringResource

enum class AppTheme {
    GOLD,
    JADE,
    ROSE_GOLD,
    ARCTIC_BLUE,
    GRAPHITE,
    SUMI,
    MEW,
    MESSENGER,
    AMETHYST,
    BLOSSOM,
    LAGOON,
    SUNSET,
    CUSTOM,
    CRIMSON,
    OCEAN,
    VIOLET,
    EMERALD,
    AMBER,
    ROSE,
    WHITE,
}

val AppTheme.isEnhanced: Boolean
    get() = when (this) {
        AppTheme.MEW,
        AppTheme.MESSENGER,
        AppTheme.AMETHYST,
        AppTheme.BLOSSOM,
        AppTheme.LAGOON,
        AppTheme.SUNSET -> true
        else -> false
    }

val AppTheme.labelRes: StringResource
    get() = when (this) {
        AppTheme.GOLD -> Res.string.theme_gold
        AppTheme.JADE -> Res.string.theme_jade
        AppTheme.ROSE_GOLD -> Res.string.theme_rose_gold
        AppTheme.ARCTIC_BLUE -> Res.string.theme_arctic_blue
        AppTheme.GRAPHITE -> Res.string.theme_graphite
        AppTheme.SUMI -> Res.string.theme_sumi
        AppTheme.MEW -> Res.string.theme_mew
        AppTheme.MESSENGER -> Res.string.theme_messenger
        AppTheme.AMETHYST -> Res.string.theme_amethyst
        AppTheme.BLOSSOM -> Res.string.theme_blossom
        AppTheme.LAGOON -> Res.string.theme_lagoon
        AppTheme.SUNSET -> Res.string.theme_sunset
        AppTheme.CUSTOM -> Res.string.theme_custom
        AppTheme.CRIMSON -> Res.string.theme_crimson
        AppTheme.OCEAN -> Res.string.theme_ocean
        AppTheme.VIOLET -> Res.string.theme_violet
        AppTheme.EMERALD -> Res.string.theme_emerald
        AppTheme.AMBER -> Res.string.theme_amber
        AppTheme.ROSE -> Res.string.theme_rose
        AppTheme.WHITE -> Res.string.theme_white
    }
