package com.nuvio.app.features.home

// Mew hero fact row (design review cycle 1, X1 + X2): one tier-(b) row `Year · Series/Movie · Genre · IMDb 8.4`
// for every Mew hero, 13sp Medium at 72% ink with "·" separators. Null facts are dropped, so the row never
// shows a dangling separator. The type label comes from the real type: the loaded details type when the
// hero-meta cache has it, otherwise the preview type, except for CloudStream list items whose provider
// type is not trustworthy (many providers tag every main-page item as a movie). An unknown type drops the
// label instead of defaulting to "Movie".

import com.nuvio.app.features.details.mew.mewCertificationOrNull
import com.nuvio.app.features.details.mew.mewCleanGenres
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import com.nuvio.app.core.ui.MewMetaFormat
import com.nuvio.app.core.ui.LocalMewStudioPreview
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.details.MetaDetailsRepository
import com.nuvio.app.features.details.MetaLookupOutcome
import com.nuvio.app.features.cloudstream.parseCloudStreamRouteId
import com.nuvio.app.features.home.components.mewHeroReleaseLabel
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

/**
 * Fact tokens in review order: year (range with an en dash), type, first genre, age rating, IMDb score,
 * language. Same facts as Default's rows (owner parity 2027-01); an ongoing run prints its start year
 * ("2026", not "2026–"), an ended one its range ("2008–2013").
 */
internal fun mewHeroFactParts(
    release: String?,
    kindLabel: String?,
    genres: List<String>,
    imdb: String?,
    age: String? = null,
    language: String? = null,
): List<String> = listOfNotNull(
    MewMetaFormat.yearRange(release)?.trimEnd('–')?.takeIf(String::isNotEmpty),
    kindLabel?.trim()?.takeIf(String::isNotEmpty),
    MewMetaFormat.genres(genres, 1).firstOrNull(),
    age?.trim()?.takeIf(String::isNotEmpty),
    MewMetaFormat.score(imdb)?.let { "IMDb $it" },
    language?.trim()?.takeIf(String::isNotEmpty)?.uppercase(),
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

/** What the fact row prints: the preview's own values first, the loaded details fill the gaps (like Default). */
internal data class MewHeroFactInput(
    val release: String?,
    val genres: List<String>,
    val imdb: String?,
    val detailsType: String?,
    val age: String? = null,
    val language: String? = null,
)

internal fun mewHeroFactInput(item: MetaPreview, details: MetaDetails?): MewHeroFactInput = MewHeroFactInput(
    release = mewHeroReleaseLabel(
        raw = item.releaseInfo?.takeIf(String::isNotBlank) ?: details?.releaseInfo?.takeIf(String::isNotBlank) ?: item.rawReleaseDate,
        status = details?.status,
        lastAirDate = details?.lastAirDate,
    ),
    // X8/X9 (cycle 2), read-time layer of the sanitizer: parsers already clean new data, this also cleans
    // cached/presented values (small/log_fs "2014 · Series · Comedy · Kitsu · IMDb 8.3").
    genres = mewCleanGenres(item.genres).ifEmpty { mewCleanGenres(details?.genres.orEmpty()) },
    imdb = item.imdbRating?.takeIf(String::isNotBlank) ?: details?.imdbRating,
    detailsType = details?.type,
    age = mewCertificationOrNull(item.ageRating) ?: mewCertificationOrNull(details?.ageRating),
    language = item.language?.takeIf(String::isNotBlank) ?: details?.language,
)

/**
 * Details for one hero item, fetched the way Default's meta rows fetch them (cached peek, then one fetch).
 * CloudStream list previews carry no genres, rating or trusted type, so without this every Mew hero fact
 * row was empty on a CloudStream Home. Studio previews never fetch.
 */
@Composable
internal fun rememberMewHeroDetails(item: MetaPreview): MetaDetails? = rememberMewDetails(item, gate = null)

/**
 * Meta line cards (review cycle 2: "fill the tokens for row items from the enrichment cache heroes use"):
 * the same cache and lightweight lookup as the hero, but only for composed (visible) cards, at most
 * [MEW_CARD_DETAILS_PARALLELISM] at a time and without the full-fetch fallback, so a row never fans out.
 */
@Composable
internal fun rememberMewCardDetails(item: MetaPreview): MetaDetails? = rememberMewDetails(item, gate = MewCardDetailsGate)

@Composable
private fun rememberMewDetails(item: MetaPreview, gate: Semaphore?): MetaDetails? {
    val preview = LocalMewStudioPreview.current
    val key = "${item.type}:${item.id}"
    val state = remember(key) { mutableStateOf(MewHeroDetailsCache[key] ?: MetaDetailsRepository.peek(item.type, item.id)) }
    LaunchedEffect(key, preview) {
        if (preview || state.value != null) return@LaunchedEffect
        val timeoutMs = if (parseCloudStreamRouteId(item.id) != null) MEW_HERO_CLOUDSTREAM_DETAILS_TIMEOUT_MS else MEW_HERO_DETAILS_TIMEOUT_MS
        val lookup: suspend () -> MetaDetails? = {
            mewHeroDetailsLookup(
                lightweight = { withTimeoutOrNull(timeoutMs) { MetaDetailsRepository.fetchLightweight(item.type, item.id) } },
                full = { if (gate == null) MetaDetailsRepository.fetch(item.type, item.id) else null },
            )
        }
        val found = MewHeroDetailsCache[key] ?: (if (gate == null) lookup() else gate.withPermit { MewHeroDetailsCache[key] ?: lookup() })
        state.value = found?.also { MewHeroDetailsCache[key] = it }
    }
    return state.value
}

private const val MEW_CARD_DETAILS_PARALLELISM = 2
private val MewCardDetailsGate = Semaphore(MEW_CARD_DETAILS_PARALLELISM)

/**
 * Same lookup as Default's hero meta (`fetchLightweight`, which serves CloudStream routes through the
 * provider's load()), then the full fetch as a fallback. `fetch` alone returns null for CloudStream ids,
 * so on a CloudStream Home the Mew fact row stayed empty while Default showed Series · 2017 · IMDb 8.7
 * (43eae108a facts chunk, all devices, 76 s).
 */
internal suspend fun mewHeroDetailsLookup(
    lightweight: suspend () -> MetaLookupOutcome?,
    full: suspend () -> MetaDetails?,
): MetaDetails? = try {
    (lightweight() as? MetaLookupOutcome.Loaded)?.meta ?: full()
} catch (error: Throwable) {
    if (error is CancellationException) throw error
    null
}

/** Hero details already looked up this session, so paging back to an item never refetches. */
private val MewHeroDetailsCache = mutableMapOf<String, MetaDetails>()
private const val MEW_HERO_DETAILS_TIMEOUT_MS = 7_000L
private const val MEW_HERO_CLOUDSTREAM_DETAILS_TIMEOUT_MS = 25_000L

/** The single Mew hero fact row. */
@Composable
internal fun MewHeroFactRow(
    item: MetaPreview,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    ink: Color = MaterialTheme.colorScheme.onBackground,
) {
    val details = rememberMewHeroDetails(item)
    val facts = remember(item, details) { mewHeroFactInput(item, details) }
    val kind = mewHeroKindOf(facts.detailsType)
        ?: LocalMewHeroKinds.current[item.stableKey()]
        ?: mewHeroKind(item.type, null, mewPreviewTypeTrusted(item.id))
    val kindLabel = when (kind) {
        MewHeroKind.Movie -> stringResource(Res.string.media_movie)
        MewHeroKind.Series -> stringResource(Res.string.media_series)
        null -> null
    }
    val line = remember(facts, kindLabel) {
        mewHeroFactLine(mewHeroFactParts(facts.release, kindLabel, facts.genres, facts.imdb, facts.age, facts.language))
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
