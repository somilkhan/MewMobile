package com.nuvio.app.features.home

// Mew Studio v2: preview-friendly entry points for picker thumbnails (settings agent contract).
// Each fills the given BoxScope (the caller supplies the fixed virtual viewport), is deterministic
// (no auto-advance, no video, motion Off so infinite/entrance animations don't run) and reuses the
// real variant composables and image pipeline.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.NuvioPosterShape
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.settings.MewCardStyle
import com.nuvio.app.features.settings.MewHeroStyle
import com.nuvio.app.features.settings.MewNavSearchSide
import com.nuvio.app.features.settings.MewNavStyle
import com.nuvio.app.features.settings.MewStudioSettings
import com.nuvio.app.features.settings.canonical

/** Same look as [LocalMewStudio] with [transform] applied and motion frozen for thumbnails. */
@Composable
internal fun MewStaticLook(transform: (MewStudioSettings) -> MewStudioSettings = { it }, content: @Composable () -> Unit) {
    val current = LocalMewStudio.current
    val frozen = current.copy(settings = transform(current.settings), motion = current.motion.forStaticPreview())
    CompositionLocalProvider(LocalMewStudio provides frozen) { content() }
}

/**
 * Home hero thumbnail. [style] Classic = the "Off" tile; legacy tiles show their artwork; Mew styles
 * render the real variant at a 640dp virtual viewport.
 */
@Composable
internal fun BoxScope.MewHomeHeroPreview(style: MewHeroStyle, items: List<MetaPreview>, modifier: Modifier = Modifier) {
    MewStaticLook({ it.copy(hero = it.hero.copy(style = style)) }) {
        val knobs = LocalMewStudio.current.mewHeroKnobs()
        Box(modifier.matchParentSize()) { MewStudioHeroTile(style, knobs, items) }
    }
}

/** One poster card in the given card style, centred on the page colour. */
@Composable
internal fun BoxScope.MewCardPreview(style: MewCardStyle, item: MetaPreview, modifier: Modifier = Modifier) {
    MewStaticLook({ it.copy(cards = it.cards.copy(style = style)) }) {
        Box(
            modifier.matchParentSize().background(MaterialTheme.nuvio.colors.background).padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            val wide = style.canonical().isWideCard
            MewHomeStudioPosterCard(
                style = if (style == MewCardStyle.Classic) MewCardStyle.MetaLine else style,
                item = item,
                imageUrl = if (wide) item.mewLandscapeUrl() else item.mewPosterUrl(),
                fallbackImageUrl = item.poster,
                shape = if (wide) NuvioPosterShape.Landscape else NuvioPosterShape.Poster,
            )
        }
    }
}

/** Nav thumbnail: the real variant body over the page colour, bottom-aligned. Classic draws nothing. */
@Composable
internal fun BoxScope.MewNavPreview(style: MewNavStyle, modifier: Modifier = Modifier, searchSide: MewNavSearchSide = MewNavSearchSide.End) {
    MewStaticLook {
        Box(modifier.matchParentSize().background(MaterialTheme.nuvio.colors.background), contentAlignment = Alignment.BottomCenter) {
            MewHomeStudioNavPreview(style, searchSide, Modifier.fillMaxWidth().padding(bottom = 16.dp))
        }
    }
}
