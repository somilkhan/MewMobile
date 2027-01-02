package com.nuvio.app.features.details.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.app.features.details.LocalMewDetailsRender
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.details.mewIsSeriesLike
import com.nuvio.app.features.details.MetaExternalRating
import com.nuvio.app.features.details.MewDetailsLook
import com.nuvio.app.features.settings.MewMetaSeparator
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.details.formatMetaReleaseLineForDetails
import com.nuvio.app.features.details.formatRuntimeForDisplay
import com.nuvio.app.features.details.mainSeriesStats
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.details_total_episodes
import nuvio.composeapp.generated.resources.details_total_seasons
import nuvio.composeapp.generated.resources.mew_details_imdb_score
import org.jetbrains.compose.resources.stringResource
import com.nuvio.app.features.settings.MewOverviewLength
import com.nuvio.app.features.details.lines
import com.nuvio.app.core.ui.MewMetaFacts
import com.nuvio.app.core.ui.MewMetaFormat
import com.nuvio.app.core.ui.MewRuntime

/*
 * Mew MT-01…06 — metadata layouts. One fact model ([MewMetaFacts]) feeds every layout so the facts, their
 * order and the ratings rules stay identical to `DetailMetaInfo` (ratings visibility always comes from the
 * upstream overall-ratings / MDBList settings and is never overridden here).
 */

internal fun mewMetaFacts(
    meta: MetaDetails,
    showOverallRatings: Boolean,
    isMdbListActive: Boolean,
    maxGenres: Int,
): MewMetaFacts {
    val isSeriesLike = meta.mewIsSeriesLike()
    return MewMetaFacts(
        // Review X3: ranges use an en dash without spaces ("2008–2013"), never "2008 - 2013".
        release = formatMetaReleaseLineForDetails(meta)?.let(MewMetaFormat::normalizeYearRange),
        runtime = formatRuntimeForDisplay(meta.runtime)?.let { MewRuntime(it, null) },
        seasons = if (isSeriesLike) {
            meta.videos.mapNotNull { it.season?.takeIf { s -> s > 0 } }.distinct().size.takeIf { it > 0 }
        } else {
            null
        },
        episodes = if (isSeriesLike) meta.mainSeriesStats()?.episodeCount?.takeIf { it > 0 } else null,
        age = meta.ageRating?.trim()?.takeIf { it.isNotBlank() },
        imdb = meta.imdbRating
            ?.takeIf { showOverallRatings && !isMdbListActive }
            ?.toDoubleOrNull()
            ?.takeIf { it > 0.0 }
            ?.let(MewMetaFormat::oneDecimal),
        genres = MewMetaFormat.genres(meta.genres, maxGenres),
        ratings = if (isMdbListActive) meta.externalRatings else emptyList(),
    )
}

/** Ordered text parts of a dot/two-tier line. Order mirrors `DetailMetaInfo`: release, count, runtime, age. */
internal fun mewMetaPrimaryParts(facts: MewMetaFacts, seasonsLabel: String?, episodesLabel: String?): List<String> =
    listOfNotNull(facts.release, seasonsLabel, episodesLabel, facts.runtime?.raw)

/**
 * Hook target inside `DetailMetaInfo`. Returns true when Mew rendered (or deliberately suppressed) the meta
 * row, so the upstream row is skipped. Classic → false and nothing is composed.
 */
@Composable
internal fun mewDetailMetaRowOverride(
    meta: MetaDetails,
    showOverallRatings: Boolean,
    isMdbListActive: Boolean,
): Boolean {
    val render = LocalMewDetailsRender.current
    if (render.heroOwnsMeta) return true
    if (render.meta == MewMetaLayout.Classic) return false
    val look = render.look
    val facts = remember(meta, showOverallRatings, isMdbListActive, look.metaMaxGenres) {
        mewMetaFacts(meta, showOverallRatings, isMdbListActive, look.metaMaxGenres)
    }
    MewMetaLine(
        style = render.meta,
        facts = facts,
        look = look,
        includeGenres = false,
    )
    return true
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MewMetaLine(
    style: MewMetaLayout,
    facts: MewMetaFacts,
    look: MewDetailsLook,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    includeGenres: Boolean = true,
    centered: Boolean = false,
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
) {
    if (facts.isEmpty) return
    val seasonsLabel = facts.seasons?.let { stringResource(Res.string.details_total_seasons, it) }
    val episodesLabel = facts.episodes?.let { stringResource(Res.string.details_total_episodes, it) }
    val imdbLabel = facts.imdb?.let { stringResource(Res.string.mew_details_imdb_score, it) }
    val baseStyle = MaterialTheme.typography.bodyMedium.let {
        if (look.metaTabularNumbers) it.copy(fontFeatureSettings = "tnum") else it
    }.let { if (fontSize != androidx.compose.ui.unit.TextUnit.Unspecified) it.copy(fontSize = fontSize) else it }
    val muted = contentColor.copy(alpha = 0.74f)
    val horizontal = if (centered) Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(8.dp)
    val genres = if (includeGenres) facts.genres else emptyList()
    val textAlign = if (centered) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start

    when (style) {
        MewMetaLayout.Classic, MewMetaLayout.DotLine -> {
            // Each fact is kept whole (no-break spaces), so a wrap never splits "IMDb 9.0" or "2008–2013".
            val line = MewMetaFormat.join(
                (mewMetaPrimaryParts(facts, seasonsLabel, episodesLabel) +
                    listOfNotNull(facts.age, imdbLabel) + genres).map { it.replace(' ', '\u00A0') },
                look.metaSeparator,
            )
            Text(
                text = line,
                modifier = modifier,
                textAlign = textAlign,
                style = baseStyle.copy(fontWeight = FontWeight.Medium),
                color = muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        MewMetaLayout.ChipRow -> FlowRow(
            modifier = modifier,
            horizontalArrangement = horizontal,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            (mewMetaPrimaryParts(facts, seasonsLabel, episodesLabel) + listOfNotNull(facts.age) + genres)
                .forEach { MewMetaChip(it, contentColor, baseStyle) }
            imdbLabel?.let { MewMetaChip(it, ImdbYellow, baseStyle) }
        }
        MewMetaLayout.TwoTier -> Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = MewMetaFormat.join(mewMetaPrimaryParts(facts, seasonsLabel, episodesLabel), look.metaSeparator),
                style = MaterialTheme.typography.titleMedium.merge(baseStyle.copy(fontSize = 16.sp)),
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val second = MewMetaFormat.join(listOfNotNull(imdbLabel) + genres, look.metaSeparator)
            if (second.isNotEmpty() || facts.age != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    facts.age?.let { MewAgeBadge(it, look.metaOutlinedAge, muted) }
                    if (second.isNotEmpty()) {
                        Text(second, style = baseStyle, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        MewMetaLayout.IconRail -> FlowRow(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(14.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            facts.release?.let { MewIconFact(Icons.Rounded.CalendarMonth, it, contentColor, baseStyle) }
            (seasonsLabel ?: episodesLabel)?.let { MewIconFact(Icons.Rounded.Layers, it, contentColor, baseStyle) }
            facts.runtime?.raw?.let { MewIconFact(Icons.Rounded.Schedule, it, contentColor, baseStyle) }
            imdbLabel?.let { MewIconFact(Icons.Rounded.Star, it, contentColor, baseStyle, ImdbYellow) }
            facts.age?.let { MewAgeBadge(it, look.metaOutlinedAge, muted) }
        }
        MewMetaLayout.ScoreFirst -> Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (facts.imdb != null) {
                Column(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = facts.imdb,
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Black,
                        color = ImdbYellow,
                    )
                    ImdbRatingSourceLabel(storeTextStyle = MaterialTheme.typography.labelSmall)
                }
            } else if (facts.ratings.isNotEmpty()) {
                RatingsRow(ratings = facts.ratings, maxItems = 1)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = MewMetaFormat.join(mewMetaPrimaryParts(facts, seasonsLabel, episodesLabel), look.metaSeparator),
                    style = baseStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val tail = MewMetaFormat.join(listOfNotNull(facts.age) + genres, look.metaSeparator)
                if (tail.isNotEmpty()) {
                    Text(tail, style = baseStyle, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        MewMetaLayout.Minimal -> {
            val line = MewMetaFormat.join(listOf(facts.year, facts.runtime?.raw ?: seasonsLabel), look.metaSeparator)
            if (line.isNotEmpty()) {
                Text(
                    text = line,
                    modifier = modifier,
                    textAlign = textAlign,
                    style = baseStyle.copy(letterSpacing = 0.4.sp),
                    color = muted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MewMetaChip(text: String, color: Color, style: TextStyle) {
    Text(
        text = text,
        modifier = Modifier
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(50))
            .border(BorderStroke(1.dp, color.copy(alpha = 0.22f)), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        style = style.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
        color = color,
        maxLines = 1,
    )
}

@Composable
internal fun MewAgeBadge(text: String, outlined: Boolean, color: Color) {
    if (outlined) {
        DetailHeroMetaBadge(text = text, contentColor = color)
    } else {
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
    }
}

@Composable
private fun MewIconFact(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    color: Color,
    style: TextStyle,
    iconTint: Color = color.copy(alpha = 0.7f),
) {
    // Icon is decorative: one merged node reads only the text (MT-04 a11y rule).
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = text },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
        Text(text = text, style = style.copy(fontWeight = FontWeight.Medium), color = color, maxLines = 1)
    }
}

/** Genre line for heroes (DK-04): `Drama · Thriller` (review X3: "·" everywhere, same style as the fact row). */
@Composable
internal fun MewGenreLine(
    genres: List<String>,
    color: Color,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    if (genres.isEmpty()) return
    Text(
        text = genres.joinToString(" · "),
        modifier = if (centered) modifier.fillMaxWidth() else modifier,
        style = MaterialTheme.typography.labelLarge,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (centered) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start,
    )
}

/** DK-03 / TY-06 overview clamp; Classic (3 lines) returns the caller's own value untouched. */
@Composable
internal fun mewOverviewLines(classic: Int): Int {
    val length = LocalMewDetailsRender.current.look.overviewLength
    return if (length == com.nuvio.app.features.settings.MewOverviewLength.Three) classic else length.lines
}
