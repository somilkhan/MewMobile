package com.nuvio.app.features.home

// Mew display content: turns raw catalogue names (CloudStream release names such as
// "Ramabanam (2023) DS4K UNCUT WEB-DL [Hindi (DD…") into the show name a person would say.
// Display-only: nothing here mutates MetaPreview/MetaDetails, ids or persisted data.
// Pure Kotlin (no Compose) so it stays host-testable (MewDisplayTitleTest).

/**
 * Cleans a raw title for display. Rules, in order:
 * 1. Site prefixes ("www.site.com - ") and leading bracket tags ("[TGx] ") are dropped.
 * 2. Dotted/underscored scene names ("The.Boys.S01.1080p") become spaced.
 * 3. The title is cut at the first release marker: `[`, `{`, a year/season group in parentheses
 *    ("(2023)", "(2019–2024)", "(Season 1-5)"), or a release tag (resolution, source, codec, audio,
 *    season code). Weak words that can be real titles ("Uncut Gems", "Hindi Medium") only count as
 *    tags when a strong tag follows them or they're shouted in caps.
 * 4. After a cut, a trailing bare year ("Movie 2023 1080p" → "Movie") and dangling separators go.
 * Never returns blank: when cleaning would empty the title, the trimmed original is returned.
 */
internal object MewDisplayTitle {

    fun clean(raw: String?): String {
        val original = raw?.trim().orEmpty()
        if (original.isEmpty()) return original
        var s = original
        s = SITE_PREFIX.replace(s, "")
        s = LEADING_BRACKETS.replace(s, "")
        if (!s.contains(' ') && (s.count { it == '.' } >= 2 || s.contains('_'))) {
            s = s.replace('.', ' ').replace('_', ' ')
        } else {
            s = s.replace('_', ' ')
        }
        s = WHITESPACE.replace(s, " ").trim()

        val cut = firstCut(s)
        var cleaned = if (cut != null && cut > 0) s.substring(0, cut) else s
        if (cut != null && cut > 0) {
            cleaned = TRAILING_YEAR.replace(cleaned.trimEnd(), "")
        }
        cleaned = TRAILING_SEPARATORS.replace(cleaned, "").trim()
        cleaned = WHITESPACE.replace(cleaned, " ")
        return if (cleaned.length < 2) original else cleaned
    }

    private fun firstCut(s: String): Int? {
        val candidates = mutableListOf<Int>()
        s.indexOfAny(charArrayOf('[', '{')).takeIf { it > 0 }?.let(candidates::add)
        YEAR_OR_SEASON_GROUP.find(s)?.range?.first?.takeIf { it > 0 }?.let(candidates::add)
        tagCut(s)?.let(candidates::add)
        return candidates.minOrNull()
    }

    /** Index of the first release tag word, honouring the strong/weak split. */
    private fun tagCut(s: String): Int? {
        val words = WORD.findAll(s).toList()
        val strongAt = words.indexOfFirst { it.value.isStrongTag() }.takeIf { it >= 0 }
        for ((i, w) in words.withIndex()) {
            if (i == 0) continue // never cut the first word: "Hindi Medium", "1080 Degrees"
            val v = w.value
            val isTag = v.isStrongTag() ||
                (v.isWeakTag() && ((strongAt != null && strongAt > i) || v.isShouted())) ||
                (v.equals("season", ignoreCase = true) && words.getOrNull(i + 1)?.value?.firstOrNull()?.isDigit() == true && (strongAt != null || s.length > 40))
            if (isTag) return w.range.first
        }
        return null
    }

    private fun String.isShouted(): Boolean = length > 2 && all { !it.isLetter() || it.isUpperCase() }

    private fun String.isStrongTag(): Boolean {
        val v = lowercase().trim('.', '-', ',')
        return v in STRONG_TAGS || RESOLUTION.matches(v) || SEASON_CODE.matches(v) || AUDIO_CHANNELS.matches(v)
    }

    private fun String.isWeakTag(): Boolean = lowercase().trim('.', '-', ',') in WEAK_TAGS

    private val SITE_PREFIX = Regex("""^\s*(www\.)?[\w-]+\.(com|net|org|in|to|me|cc|co|io|tv|xyz|pro|site)\s*[-–|:]+\s*""", RegexOption.IGNORE_CASE)
    private val LEADING_BRACKETS = Regex("""^\s*(\[[^\]]*\]\s*|\{[^\}]*\}\s*)+""")  // literal ] and } escaped: Android ICU rejects bare }
    private val WHITESPACE = Regex("""\s+""")
    // "(2023)", "(2019 - 2024)", "(2023 Hindi…" (truncated), "(Season 1-5)", "(S01)", "(Complete Series)"
    private val YEAR_OR_SEASON_GROUP = Regex("""\(\s*((19|20)\d{2}\b|season\b|seasons\b|s\d{1,2}\b|complete\b|series\b|tv series\b)""", RegexOption.IGNORE_CASE)
    private val TRAILING_YEAR = Regex("""\s+\(?(19|20)\d{2}\)?$""")
    private val TRAILING_SEPARATORS = Regex("""[\s\-–—|:,.(]+$""")
    private val WORD = Regex("""[^\s]+""")
    private val RESOLUTION = Regex("""(\d{3,4}p|[248]k|ds4k|uhd|fhd|hd)""")
    private val SEASON_CODE = Regex("""s\d{1,2}(e\d{1,3})?(-e?\d{1,3})?|e\d{1,3}|s\d{1,2}-s?\d{1,2}""")
    private val AUDIO_CHANNELS = Regex("""(dd|ddp|dd\+|aac|eac3|ac3|dts|atmos)\d\.\d(ch)?|\d\.\dch""")

    private val STRONG_TAGS = setOf(
        "web-dl", "webdl", "web-rip", "webrip", "web-dlrip", "bluray", "blu-ray", "brrip", "bdrip", "hdrip", "dvdrip",
        "dvdscr", "hdtv", "hdcam", "camrip", "predvd", "hdts", "tvrip", "remux",
        "x264", "x265", "h264", "h265", "h.264", "h.265", "hevc", "avc", "10bit", "8bit", "hdr", "hdr10", "hdr10+", "dv", "sdr",
        "aac", "ac3", "eac3", "ddp", "dd+", "atmos", "truehd", "dts", "dts-hd", "flac", "opus",
        "esub", "esubs", "msub", "msubs", "hc-esub",
        "amzn", "nf", "dsnp", "hmax", "atvp", "zee5", "sonyliv", "hotstar",
        "dual-audio", "multi-audio",
        "mb", "gb", "mkv", "mp4", "avi",
    )

    /** Real-title words that only count as tags in release-name context. */
    private val WEAK_TAGS = setOf(
        "uncut", "uncensored", "extended", "remastered", "proper", "repack", "unrated", "complete", "dual", "multi", "audio",
        "hindi", "tamil", "telugu", "malayalam", "kannada", "bengali", "marathi", "punjabi", "english", "korean", "japanese",
        "chinese", "urdu", "gujarati", "dubbed", "web", "dd", "hq", "hdr", "ds4k",
    )
}

/** Display name for a catalogue item: cleaned release name, never blank. Display-only. */
internal val MetaPreview.mewDisplayName: String get() = MewDisplayTitle.clean(name)
