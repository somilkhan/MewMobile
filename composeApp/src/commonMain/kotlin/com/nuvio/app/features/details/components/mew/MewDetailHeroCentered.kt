package com.nuvio.app.features.details.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.nuvio.app.features.details.factor

/**
 * DH-05 Centred logo: the artwork as an inset 16:9 card (r20) under the header, then the logo (or title),
 * metadata and genres centred beneath it. Reads like a theatre marquee; no full-bleed image.
 */
@Composable
internal fun MewDetailHeroCentered(args: MewDetailHeroArgs) {
    val onBackground = MaterialTheme.colorScheme.onBackground
    val facts = rememberMewHeroFacts(args)
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .mewReportHeight(args.onHeightChanged)
            .padding(top = mewHeroChromeTop())
            .padding(horizontal = args.horizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = args.contentMaxWidth)
                .aspectRatio(16f / 9f / args.look.heroHeight.factor)
                .shadow(16.dp, shape, clip = false)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            MewHeroBackdrop(args = args, parallax = 0f)
        }
        Spacer(Modifier.height(4.dp))
        MewHeroTitle(
            meta = args.meta,
            preferLogo = args.look.heroPreferLogo,
            color = onBackground,
            textStyle = if (args.isTablet) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium,
            maxLogoHeight = 72.dp,
            logoWidthFraction = 0.66f,
            centered = true,
        )
        MewMetaLine(
            style = args.look.heroMetaStyle(),
            facts = facts.copy(genres = emptyList()),
            look = args.look,
            contentColor = onBackground,
            centered = true,
        )
        if (args.look.heroShowGenres) {
            MewGenreLine(facts.genres, MaterialTheme.colorScheme.onSurfaceVariant, centered = true)
        }
        Spacer(Modifier.height(4.dp))
    }
}
