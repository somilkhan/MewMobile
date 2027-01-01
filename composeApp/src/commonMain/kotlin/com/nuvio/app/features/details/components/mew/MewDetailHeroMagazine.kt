package com.nuvio.app.features.details.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.nuvio.app.features.home.MewDisplayTitle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.app.features.details.factor

/**
 * DH-09 Magazine: an editorial cover. The textless backdrop (poster only as a fallback, since posters carry
 * their own title art and would double the masthead) is cropped to a tall cover, a serif
 * masthead (the title, always text) sits over its top, and an accent "kicker" line (year · genres)
 * plus the metadata run along the bottom like cover lines. No backdrop band, no logo.
 */
@Composable
internal fun MewDetailHeroMagazine(args: MewDetailHeroArgs) {
    val facts = rememberMewHeroFacts(args)
    val accent = MaterialTheme.colorScheme.primary
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .mewReportHeight(args.onHeightChanged),
    ) {
        val coverHeight = (maxWidth * 1.32f * args.look.heroHeight.factor).coerceAtMost(args.viewportHeight * 0.86f)
        Box(Modifier.fillMaxWidth().height(coverHeight)) {
            MewHeroBackdrop(args = args, parallax = 0.35f, imageUrl = args.meta.background ?: args.meta.poster)
            // Top and bottom inks so the masthead and cover lines always read.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.72f),
                        0.28f to Color.Transparent,
                        0.48f to Color.Transparent,
                        // Long soft fade: the cover is fully page colour before the cover lines end,
                        // so the action block below never sits on a visible band edge.
                        0.72f to args.backgroundColor.copy(alpha = 0.62f),
                        0.9f to args.backgroundColor,
                        1f to args.backgroundColor,
                    ),
                ),
            )
            Column(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(top = mewHeroChromeTop())
                    .padding(horizontal = args.horizontalPadding),
            ) {
                val masthead = remember(args.meta.name) { MewDisplayTitle.clean(args.meta.name).uppercase() }
                // Long titles step down a size instead of ellipsising the masthead.
                val long = masthead.length > 16
                Text(
                    text = masthead,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1).sp,
                        fontSize = if (long) 34.sp else 45.sp,
                        lineHeight = if (long) 38.sp else 48.sp,
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(Modifier.padding(top = 6.dp).width(56.dp).height(3.dp).background(accent))
            }
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = args.horizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val kicker = listOfNotNull(facts.release) + facts.genres.take(2)
                if (kicker.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.width(3.dp).height(14.dp).background(accent))
                        Text(
                            kicker.joinToString("  ·  ").uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp),
                            color = mewReadableOn(args.backgroundColor),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                MewMetaLine(
                    style = args.look.heroMetaStyle(),
                    facts = facts.copy(genres = emptyList(), release = null),
                    look = args.look,
                    contentColor = mewReadableOn(args.backgroundColor),
                )
            }
        }
    }
}
