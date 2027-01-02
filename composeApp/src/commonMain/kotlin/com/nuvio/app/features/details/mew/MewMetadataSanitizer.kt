package com.nuvio.app.features.details.mew

// Mew hook (design review cycle 2, X8 + X9): metadata sources sometimes put a rating-source name where a
// certification or a genre belongs. CineStream's load() sets contentRating to "IMDB" or "Kitsu", so the
// Default hero badge, the Mew fact rows and the details "Certification" row all printed "IMDB"
// (75e79eaa4 phone/default_p3, tablet/hero_marquee, tablet/mig_details; small/a0_filmstrip_0s "Kitsu").
// Called from the metadata mappers (Stremio meta parser, catalog parser, CloudStream adapter), so every
// surface reads the cleaned value.

/** Rating-source, metadata-source and add-on names that are never a certification or a genre. */
private val mewMetadataSourceNames = setOf(
    "imdb", "tmdb", "themoviedb", "mdblist", "trakt", "tvdb", "thetvdb", "kitsu", "anilist", "myanimelist",
    "mal", "simkl", "letterboxd", "metacritic", "rottentomatoes", "rotten tomatoes", "tomatoes", "cinemeta",
    "cloudstream", "anidb", "tvmaze", "omdb", "justwatch", "fanart", "fanarttv",
)

private fun String.mewSourceKey(): String = lowercase().filter { it.isLetterOrDigit() || it == ' ' }.trim()

/** True when [value] is the name of a rating or metadata source (IMDB, TMDB, MDBList, Kitsu, ...). */
internal fun mewIsMetadataSourceName(value: String): Boolean {
    val key = value.mewSourceKey()
    return key.isNotEmpty() && (key in mewMetadataSourceNames || key.replace(" ", "") in mewMetadataSourceNames)
}

/**
 * Certification shapes accepted as an age rating: MPAA (G, PG, PG-13, R, NC-17, NR), US TV (TV-Y ... TV-MA),
 * BBFC/CBFC (U, UA, A, 12A, 15, 18), ACB (M, MA15+, R18+), ESRB-like letters, bare ages (7, 16, 18+) and
 * board-prefixed ages (FSK 12, PEGI 16, K-12, R16). Everything else (source names, words) is dropped.
 */
private val mewCertificationPattern = Regex(
    """^(G|PG|PG-?1[235]|R|NC-?17|NR|UR|X|M|MA|MA ?15\+|R ?18\+|U|UA|U/A|A|E|E10\+|T|AO|AL|ATP|L|""" +
        """TV-?(Y|Y7|Y7-?FV|G|PG|14|MA)|UNRATED|NOT RATED|APPROVED|PASSED|""" +
        """\d{1,2}[A+]?|[A-Z]{1,4}[- ]?\d{1,2}[A+]?)$""",
    RegexOption.IGNORE_CASE,
)

/** The certification to show for a raw age-rating value, or null when it is not a certification. */
internal fun mewCertificationOrNull(raw: String?): String? {
    val value = raw?.trim()?.removePrefix("Rated ")?.removePrefix("rated ")?.trim()
        ?.takeIf(String::isNotEmpty) ?: return null
    if (mewIsMetadataSourceName(value)) return null
    return value.takeIf { mewCertificationPattern.matches(it) }
}

/**
 * Genres without source or add-on names ("Kitsu", "TMDB", the provider's own name); order and first
 * occurrence kept. [extraSourceNames] carries names only the caller knows (the CloudStream provider).
 */
internal fun mewCleanGenres(genres: List<String>, extraSourceNames: Collection<String> = emptyList()): List<String> {
    val extraKeys = extraSourceNames.map { it.mewSourceKey() }.filter(String::isNotEmpty).toSet()
    return genres
        .map(String::trim)
        .filter(String::isNotEmpty)
        .filterNot { genre -> mewIsMetadataSourceName(genre) || genre.mewSourceKey() in extraKeys }
        .distinctBy { it.lowercase() }
}
