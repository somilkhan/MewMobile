package com.nuvio.app.features.details.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.nuvio.app.features.home.MewHeroKind
import com.nuvio.app.features.home.mewHeroFactLine
import com.nuvio.app.features.home.mewHeroKindOf
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.media_movie
import nuvio.composeapp.generated.resources.media_series
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.sp
import com.nuvio.app.features.details.factor

/**
 * DH-09 Magazine: an editorial cover. The textless backdrop (poster only as a fallback) is cropped to a tall
 * cover. Review cycle 1: the masthead moved off the busy top of the art to a bottom-left title block ending at
 * ~72% of the cover height over a 0→65% black scrim; serif 34sp/38sp, max 2 lines, −1% tracking; a 24×2dp
 * accent rule; one fact row `2026 · MOVIE · IMDb 6.5` (12sp Medium caps, +4% tracking). The rating uses the
 * shared details formatter ([mewMetaFacts] → [MewMetaFormat.oneDecimal]) like every other hero, so the cover
 * and the rest of the page can never disagree.
 */
@Composable
internal fun MewDetailHeroMagazine(args: MewDetailHeroArgs) {
    val facts = rememberMewHeroFacts(args)
    val accent = MaterialTheme.colorScheme.primary
    val kindLabel = when (mewHeroKindOf(args.meta.type)) {
        MewHeroKind.Movie -> stringResource(Res.string.media_movie)
        MewHeroKind.Series -> stringResource(Res.string.media_series)
        null -> null
    }
    val factLine = remember(facts.release, kindLabel, facts.imdb) {
        mewHeroFactLine(mewMagazineFactParts(facts.release, kindLabel, facts.imdb))
    }
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .mewReportHeight(args.onHeightChanged),
    ) {
        val pageWidth = maxWidth
        val coverHeight = (maxWidth * 1.32f * args.look.heroHeight.factor).coerceAtMost(args.viewportHeight * 0.86f)
        Box(Modifier.fillMaxWidth().height(coverHeight)) {
            MewHeroBackdrop(args = args, parallax = 0.35f, imageUrl = args.meta.background ?: args.meta.poster)
            // Light top ink for the status bar / back button only; the art's top stays clean.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.34f),
                        0.18f to Color.Transparent,
                        1f to Color.Transparent,
                    ),
                ),
            )
            // Title scrim: 0→65% black from 45% of the cover down, then the page colour takes over.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        MewMagazineScrimStart to Color.Transparent,
                        0.74f to Color.Black.copy(alpha = 0.65f),
                        0.88f to args.backgroundColor.copy(alpha = 0.9f),
                        1f to args.backgroundColor,
                    ),
                ),
            )
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    // ≥600dp (review cycle 2): the title block is anchored 24dp above Play (the actions follow
                    // the cover), instead of floating at 72% with ~700px of bare art and a gap above Play.
                    .padding(bottom = mewMagazineTitleBottomPadding(pageWidth, coverHeight))
                    .padding(horizontal = args.horizontalPadding),
            ) {
                val masthead = remember(args.meta.name) { MewDisplayTitle.clean(args.meta.name) }
                Text(
                    text = masthead,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.01f).em,
                        fontSize = 34.sp,
                        lineHeight = 38.sp,
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(Modifier.padding(top = 10.dp).width(24.dp).height(2.dp).background(accent))
                if (factLine.isNotEmpty()) {
                    Text(
                        text = factLine.uppercase(),
                        modifier = Modifier.padding(top = 10.dp),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.04f.em,
                        ),
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Fraction of the cover height where the Magazine title block ends (review: 64–72%). */
internal const val MewMagazineTitleBottom = 0.72f
internal const val MewMagazineScrimStart = 0.45f

/** Width from which the Magazine cover and the Mew actions use the tablet composition. */
internal val MewDetailsWideBreakpoint = 600.dp

/** Gap between the Magazine title block and Play on wide layouts. */
internal val MewMagazineTitleToPlay = 24.dp

/** Bottom padding of the Magazine title block: phone 28% of the cover; ≥600dp 24dp above Play. */
internal fun mewMagazineTitleBottomPadding(width: Dp, coverHeight: Dp): Dp =
    if (width >= MewDetailsWideBreakpoint) MewMagazineTitleToPlay else coverHeight * (1f - MewMagazineTitleBottom)

/** `2026 · MOVIE · IMDb 6.5`: release (already normalised), type label, shared-formatter rating. */
internal fun mewMagazineFactParts(release: String?, kindLabel: String?, imdb: String?): List<String> = listOfNotNull(
    release?.trim()?.takeIf(String::isNotEmpty),
    kindLabel?.trim()?.takeIf(String::isNotEmpty),
    imdb?.trim()?.takeIf(String::isNotEmpty)?.let { "IMDb $it" },
)
