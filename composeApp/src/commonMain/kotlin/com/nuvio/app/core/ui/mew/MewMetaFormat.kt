package com.nuvio.app.core.ui

// Mew Studio shared metadata formatter (foundation-owned; used by the Home hero/cards and the Details
// meta line). Pure Kotlin so it is host-testable: nothing here touches resources. The runtime label
// is the only localized piece and is resolved in composition by [mewRuntimeLabel].

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import com.nuvio.app.features.details.MetaExternalRating
import com.nuvio.app.features.details.parseRuntimeMinutes
import com.nuvio.app.features.settings.MewMetaSeparator
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.details_runtime_hours_minutes
import nuvio.composeapp.generated.resources.details_runtime_hours_only
import nuvio.composeapp.generated.resources.details_runtime_minutes_only
import org.jetbrains.compose.resources.stringResource

/** Runtime as stored by addons: [minutes] when parseable, otherwise the raw text is shown as-is. */
@Immutable
internal data class MewRuntime(val raw: String, val minutes: Int?) {
    companion object {
        fun of(raw: String?): MewRuntime? {
            val text = raw?.trim()?.takeIf(String::isNotEmpty) ?: return null
            val minutes = parseRuntimeMinutes(text)
            if (minutes != null && minutes <= 0) return null
            return MewRuntime(text, minutes)
        }
    }
}

/** One fact model for every metadata layout (MT-01..06), on Home and on Details. */
@Immutable
internal data class MewMetaFacts(
    val release: String?,
    val runtime: MewRuntime?,
    val seasons: Int?,
    val episodes: Int?,
    val age: String?,
    /** Display-ready score ("7.8"); null when ratings are hidden or missing. */
    val imdb: String?,
    val genres: List<String>,
    val ratings: List<MetaExternalRating>,
) {
    val isEmpty: Boolean
        get() = release == null && runtime == null && seasons == null && episodes == null &&
            age == null && imdb == null && genres.isEmpty() && ratings.isEmpty()

    /** Year only (first 4-digit run of the release line), used by Minimal. */
    val year: String? get() = MewMetaFormat.year(release)

    val hasScore: Boolean get() = imdb != null || ratings.isNotEmpty()
}

/** A single token of a one-line metadata row (Home hero / cards). */
@Immutable
internal data class MewMetaToken(val kind: Kind, val label: String, val runtime: MewRuntime? = null) {
    enum class Kind { Rating, Year, Runtime, Age, Genre, Seasons }
}

internal object MewMetaFormat {
    private val yearRegex = Regex("\\d{4}")

    fun oneDecimal(value: Double): String {
        val tenths = kotlin.math.round(value * 10.0).toLong()
        return "${tenths / 10}.${kotlin.math.abs(tenths % 10)}"
    }

    fun year(release: String?): String? {
        val text = release?.trim()?.takeIf(String::isNotEmpty) ?: return null
        return yearRegex.find(text)?.value ?: text
    }

    private val yearRangeRegex = Regex("(\\d{4})\\s*[-–—]\\s*(?:(\\d{4})|[\\s\\-–—]*$)")

    /**
     * Year or year range with an en dash and no spaces (design review X3): "2008–2013", an open-ended run
     * as "2019–", a single year or a date as "2019". Never leaves a dangling separator ("2015 - -" → "2015–").
     */
    fun yearRange(release: String?): String? {
        val text = release?.trim()?.takeIf(String::isNotEmpty) ?: return null
        val range = yearRangeRegex.find(text)
        if (range != null) {
            val start = range.groupValues[1]
            val end = range.groupValues[2].takeIf(String::isNotEmpty)
            return when {
                end == null -> "$start–"
                end == start -> start
                else -> "$start–$end"
            }
        }
        return yearRegex.find(text)?.value
    }

    /** A details release line with its range normalised by [yearRange]; text without a year stays as is. */
    fun normalizeYearRange(release: String): String = yearRange(release) ?: release

    /** Positive IMDb-style score as "7.8", or null. */
    fun score(raw: String?): String? = raw?.trim()?.toDoubleOrNull()?.takeIf { it > 0.0 }?.let(::oneDecimal)

    fun genres(raw: List<String>, max: Int): List<String> =
        raw.asSequence().map(String::trim).filter(String::isNotEmpty).distinct().take(max.coerceAtLeast(0)).toList()

    /** Joins non-blank parts with the chosen separator (MK-03). */
    fun join(parts: List<String?>, separator: MewMetaSeparator): String =
        parts.mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }.joinToString(separator.glyph)

    /** Tokens in the Home order: rating, year, runtime, age, genres. */
    fun tokens(facts: MewMetaFacts): List<MewMetaToken> = buildList {
        facts.imdb?.let { add(MewMetaToken(MewMetaToken.Kind.Rating, it)) }
        facts.year?.let { add(MewMetaToken(MewMetaToken.Kind.Year, it)) }
        facts.seasons?.let { add(MewMetaToken(MewMetaToken.Kind.Seasons, it.toString())) }
        facts.runtime?.let { add(MewMetaToken(MewMetaToken.Kind.Runtime, it.raw, it)) }
        facts.age?.let { add(MewMetaToken(MewMetaToken.Kind.Age, it)) }
        facts.genres.forEach { add(MewMetaToken(MewMetaToken.Kind.Genre, it)) }
    }
}

internal val MewMetaSeparator.glyph: String
    get() = when (this) {
        MewMetaSeparator.Dot -> " · "
        MewMetaSeparator.Slash -> " / "
        MewMetaSeparator.Bar -> " | "
    }

/** Localized runtime ("2h 5m"); unparseable runtimes are shown as the addon sent them. */
@Composable
internal fun mewRuntimeLabel(runtime: MewRuntime?): String? {
    runtime ?: return null
    val total = runtime.minutes ?: return runtime.raw
    val hours = total / 60
    val minutes = total % 60
    return when {
        hours > 0 && minutes > 0 -> stringResource(Res.string.details_runtime_hours_minutes, hours, minutes)
        hours > 0 -> stringResource(Res.string.details_runtime_hours_only, hours)
        else -> stringResource(Res.string.details_runtime_minutes_only, minutes)
    }
}

/** Display text of a token (runtime is the only one that needs resources). */
@Composable
internal fun MewMetaToken.displayLabel(): String =
    if (kind == MewMetaToken.Kind.Runtime) mewRuntimeLabel(runtime) ?: label else label
