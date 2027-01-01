package com.nuvio.app.features.home

// Mew hero fact row (design review cycle 1, X1 + X2): one tier-(b) row `Year · Series/Movie · Genre · IMDb 8.4`
// for every Mew hero, 13sp Medium at 72% ink with "·" separators. Null facts are dropped, so the row never
// shows a dangling separator. The type label comes from the real type: the loaded details type when the
// hero-meta cache has it, otherwise the preview type, except for CloudStream list items whose provider
// type is not trustworthy (many providers tag every main-page item as a movie). An unknown type drops the
// label instead of defaulting to "Movie".

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.MewMetaFormat
import com.nuvio.app.features.cloudstream.parseCloudStreamRouteId
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.media_movie
import nuvio.composeapp.generated.resources.media_series
import org.jetbrains.compose.resources.stringResource

internal enum class MewHeroKind { Movie, Series }

/** Movie / Series for a raw type string; anything else (live, other, blank) is unknown. */
internal fun mewHeroKindOf(type: String?): MewHeroKind? = when (type?.trim()?.lowercase()) {
    "movie", "film" -> MewHeroKind.Movie
    "series", "tv", "show", "tvseries", "anime" -> MewHeroKind.Series
    else -> null
}

/**
 * The type a Mew hero may print. Details (when loaded) win; the preview type is used only when its source
 * is trusted. Never defaults to Movie.
 */
internal fun mewHeroKind(previewType: String?, detailsType: String?, previewTypeTrusted: Boolean): MewHeroKind? =
    mewHeroKindOf(detailsType) ?: if (previewTypeTrusted) mewHeroKindOf(previewType) else null

/** CloudStream list items carry the provider's list type, which is often a blanket "movie". */
internal fun mewPreviewTypeTrusted(id: String): Boolean = parseCloudStreamRouteId(id) == null

/** Fact tokens in review order: year (range with an en dash), type, first genre, IMDb score. */
internal fun mewHeroFactParts(
    release: String?,
    kindLabel: String?,
    genres: List<String>,
    imdb: String?,
): List<String> = listOfNotNull(
    MewMetaFormat.yearRange(release),
    kindLabel?.trim()?.takeIf(String::isNotEmpty),
    MewMetaFormat.genres(genres, 1).firstOrNull(),
    MewMetaFormat.score(imdb)?.let { "IMDb $it" },
)

internal fun mewHeroFactLine(parts: List<String>): String = parts.joinToString(" · ")

/** Kind per hero item (stable key), resolved once per hero from the shared hero-meta cache. */
internal val LocalMewHeroKinds = compositionLocalOf<Map<String, MewHeroKind?>> { emptyMap() }

@Composable
internal fun rememberMewHeroKinds(items: List<MetaPreview>): Map<String, MewHeroKind?> {
    val metas by HomeHeroMetaRepository.metas.collectAsStateWithLifecycle()
    return remember(items, metas) {
        items.associate { item ->
            val key = item.stableKey()
            key to mewHeroKind(item.type, metas[key]?.details?.type, mewPreviewTypeTrusted(item.id))
        }
    }
}

/** The single Mew hero fact row. */
@Composable
internal fun MewHeroFactRow(
    item: MetaPreview,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    ink: Color = MaterialTheme.colorScheme.onBackground,
) {
    val kind = LocalMewHeroKinds.current[item.stableKey()]
        ?: mewHeroKind(item.type, null, mewPreviewTypeTrusted(item.id))
    val kindLabel = when (kind) {
        MewHeroKind.Movie -> stringResource(Res.string.media_movie)
        MewHeroKind.Series -> stringResource(Res.string.media_series)
        null -> null
    }
    val release = item.releaseInfo ?: item.rawReleaseDate
    val line = remember(release, kindLabel, item.genres, item.imdbRating) {
        mewHeroFactLine(mewHeroFactParts(release, kindLabel, item.genres, item.imdbRating))
    }
    if (line.isEmpty()) return
    Text(
        text = line,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
        color = ink.copy(alpha = 0.72f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = modifier,
    )
}
