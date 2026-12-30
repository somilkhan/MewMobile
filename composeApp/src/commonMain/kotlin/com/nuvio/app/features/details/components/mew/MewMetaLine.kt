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
import com.nuvio.app.features.details.MewMetaSeparator
import com.nuvio.app.features.details.MewMetaStyle
import com.nuvio.app.features.details.formatMetaReleaseLineForDetails
import com.nuvio.app.features.details.formatRuntimeForDisplay
import com.nuvio.app.features.details.mainSeriesStats
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.details_total_episodes
import nuvio.composeapp.generated.resources.details_total_seasons
import nuvio.composeapp.generated.resources.mew_details_imdb_score
import org.jetbrains.compose.resources.stringResource

/*
 * Mew MT-01…06 — metadata layouts. One fact model ([MewMetaFacts]) feeds every layout so the facts, their
 * order and the ratings rules stay identical to `DetailMetaInfo` (ratings visibility always comes from the
 * upstream overall-ratings / MDBList settings and is never overridden here).
 */

data class MewMetaFacts(
    val release: String?,
    val runtime: String?,
    val seasons: Int?,
    val episodes: Int?,
    val age: String?,
    val imdb: String?,
    val genres: List<String>,
    val ratings: List<MetaExternalRating>,
) {
    val isEmpty: Boolean
        get() = release == null && runtime == null && seasons == null && episodes == null &&
            age == null && imdb == null && genres.isEmpty() && ratings.isEmpty()

    /** Year only (first 4-digit run of the release line), used by Minimal. */
    val year: String?
        get() = release?.let { Regex("\\d{4}").find(it)?.value ?: it }

    val hasScore: Boolean get() = imdb != null || ratings.isNotEmpty()
}

fun mewMetaFacts(
    meta: MetaDetails,
    showOverallRatings: Boolean,
    isMdbListActive: Boolean,
    maxGenres: Int,
): MewMetaFacts {
    val isSeriesLike = meta.mewIsSeriesLike()
    return MewMetaFacts(
        release = formatMetaReleaseLineForDetails(meta),
        runtime = formatRuntimeForDisplay(meta.runtime),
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
            ?.let(::formatOneDecimal),
        genres = meta.genres.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(maxGenres.coerceAtLeast(0)),
        ratings = if (isMdbListActive) meta.externalRatings else emptyList(),
    )
}

/** Joins non-blank parts with the chosen separator (MK-03). */
fun mewMetaJoin(parts: List<String?>, separator: MewMetaSeparator): String =
    parts.mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }.joinToString(separator.glyph)

/** Ordered text parts of a dot/two-tier line. Order mirrors `DetailMetaInfo`: release, count, runtime, age. */
fun mewMetaPrimaryParts(facts: MewMetaFacts, seasonsLabel: String?, episodesLabel: String?): List<String> =
    listOfNotNull(facts.release, seasonsLabel, episodesLabel, facts.runtime)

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
    if (render.meta == MewMetaStyle.Classic) return false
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
fun MewMetaLine(
    style: MewMetaStyle,
    facts: MewMetaFacts,
    look: MewDetailsLook,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    includeGenres: Boolean = true,
    centered: Boolean = false,
) {
    if (facts.isEmpty) return
    val seasonsLabel = facts.seasons?.let { stringResource(Res.string.details_total_seasons, it) }
    val episodesLabel = facts.episodes?.let { stringResource(Res.string.details_total_episodes, it) }
    val imdbLabel = facts.imdb?.let { stringResource(Res.string.mew_details_imdb_score, it) }
    val baseStyle = MaterialTheme.typography.bodyMedium.let {
        if (look.metaTabularNumbers) it.copy(fontFeatureSettings = "tnum") else it
    }
    val muted = contentColor.copy(alpha = 0.74f)
    val horizontal = if (centered) Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(8.dp)
    val genres = if (includeGenres) facts.genres else emptyList()
    val textAlign = if (centered) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start

    when (style) {
        MewMetaStyle.Classic, MewMetaStyle.DotLine -> {
            val line = mewMetaJoin(
                mewMetaPrimaryParts(facts, seasonsLabel, episodesLabel) +
                    listOfNotNull(facts.age, imdbLabel) + genres,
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
        MewMetaStyle.Chips -> FlowRow(
            modifier = modifier,
            horizontalArrangement = horizontal,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            (mewMetaPrimaryParts(facts, seasonsLabel, episodesLabel) + listOfNotNull(facts.age) + genres)
                .forEach { MewMetaChip(it, contentColor, baseStyle) }
            imdbLabel?.let { MewMetaChip(it, ImdbYellow, baseStyle) }
        }
        MewMetaStyle.TwoTier -> Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = mewMetaJoin(mewMetaPrimaryParts(facts, seasonsLabel, episodesLabel), look.metaSeparator),
                style = MaterialTheme.typography.titleMedium.merge(baseStyle.copy(fontSize = 16.sp)),
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val second = mewMetaJoin(listOfNotNull(imdbLabel) + genres, look.metaSeparator)
            if (second.isNotEmpty() || facts.age != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    facts.age?.let { MewAgeBadge(it, look.metaOutlinedAge, muted) }
                    if (second.isNotEmpty()) {
                        Text(second, style = baseStyle, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        MewMetaStyle.IconRail -> FlowRow(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(14.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            facts.release?.let { MewIconFact(Icons.Rounded.CalendarMonth, it, contentColor, baseStyle) }
            (seasonsLabel ?: episodesLabel)?.let { MewIconFact(Icons.Rounded.Layers, it, contentColor, baseStyle) }
            facts.runtime?.let { MewIconFact(Icons.Rounded.Schedule, it, contentColor, baseStyle) }
            imdbLabel?.let { MewIconFact(Icons.Rounded.Star, it, contentColor, baseStyle, ImdbYellow) }
            facts.age?.let { MewAgeBadge(it, look.metaOutlinedAge, muted) }
        }
        MewMetaStyle.ScoreFirst -> Row(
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
                    text = mewMetaJoin(mewMetaPrimaryParts(facts, seasonsLabel, episodesLabel), look.metaSeparator),
                    style = baseStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val tail = mewMetaJoin(listOfNotNull(facts.age) + genres, look.metaSeparator)
                if (tail.isNotEmpty()) {
                    Text(tail, style = baseStyle, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        MewMetaStyle.Minimal -> {
            val line = mewMetaJoin(listOf(facts.year, facts.runtime ?: seasonsLabel), look.metaSeparator)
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

/** Genre line for heroes (DK-04): `Drama | Thriller`. */
@Composable
internal fun MewGenreLine(
    genres: List<String>,
    color: Color,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    if (genres.isEmpty()) return
    Text(
        text = genres.joinToString("  |  "),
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
    return if (length == com.nuvio.app.features.details.MewOverviewLength.Three) classic else length.lines
}
