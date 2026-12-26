package com.nuvio.app.features.sources.catalog

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import nuvio.composeapp.generated.resources.Res

data class SourcesCatalogRemotePayload(
    val body: String,
    val etag: String? = null,
    val fetchedAtMillis: Long = 0L,
)

interface SourcesCatalogRemoteFetcher {
    suspend fun fetch(url: String, ifNoneMatch: String? = null): Result<SourcesCatalogRemotePayload?>
}

interface SourcesCatalogCache {
    fun load(): String?
    fun save(payload: String)
}

class InMemorySourcesCatalogCache : SourcesCatalogCache {
    private var payload: String? = null
    override fun load(): String? = payload
    override fun save(payload: String) {
        this.payload = payload
    }
}

class SourcesCatalogRepository(
    private val bundledLoader: suspend () -> String = {
        Res.readBytes(SourcesCatalogConfig.BUNDLED_RESOURCE_PATH).decodeToString()
    },
    private val remoteFetcher: SourcesCatalogRemoteFetcher? = null,
    private val cache: SourcesCatalogCache = InMemorySourcesCatalogCache(),
    private val nowMillis: () -> Long = { 0L },
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    suspend fun loadBundledCatalog(): Result<SourcesCatalogSnapshot> {
        return runCatching {
            val body = bundledLoader()
            val validation = parseAndValidate(body)
            val catalog = validation.catalog
                ?: error(validation.errors.firstOrNull() ?: "Bundled sources catalog is invalid")
            SourcesCatalogSnapshot(
                catalog = catalog.copy(entries = validation.acceptedEntries),
                source = SourcesCatalogSource.BUNDLED,
                fetchedAtMillis = null,
                isStale = false,
                warnings = validation.droppedEntries.map { it.reason } + validation.errors,
            )
        }
    }

    /**
     * Explicit refresh only. Never call from startup/init.
     * Returns null when remote catalog is disabled or URL is blank.
     */
    suspend fun refreshRemoteCatalog(force: Boolean = false): Result<SourcesCatalogSnapshot?> {
        return runCatching {
            if (!SourcesCatalogConfig.REMOTE_CATALOG_ENABLED) return@runCatching null
            val url = SourcesCatalogConfig.REMOTE_CATALOG_URL.trim()
            if (url.isEmpty()) return@runCatching null
            if (!isTrustedHttpsUrl(url)) return@runCatching null

            val fetcher = remoteFetcher ?: return@runCatching null
            val cachedEnvelope = readCache()
            val now = nowMillis()
            if (
                !force &&
                cachedEnvelope != null &&
                now > 0L &&
                cachedEnvelope.fetchedAtMillis > 0L &&
                now - cachedEnvelope.fetchedAtMillis < SourcesCatalogConfig.CACHE_TTL_MILLIS
            ) {
                val cachedValidation = parseAndValidate(cachedEnvelope.body)
                val cachedCatalog = cachedValidation.catalog
                if (cachedCatalog != null) {
                    return@runCatching SourcesCatalogSnapshot(
                        catalog = cachedCatalog.copy(entries = cachedValidation.acceptedEntries),
                        source = SourcesCatalogSource.CACHE,
                        fetchedAtMillis = cachedEnvelope.fetchedAtMillis,
                        isStale = false,
                        etag = cachedEnvelope.etag,
                        warnings = cachedValidation.droppedEntries.map { it.reason },
                    )
                }
            }

            val response = fetcher.fetch(url = url, ifNoneMatch = cachedEnvelope?.etag).getOrThrow()
            if (response == null) {
                val existing = cachedEnvelope ?: return@runCatching null
                val validation = parseAndValidate(existing.body)
                val catalog = validation.catalog ?: return@runCatching null
                return@runCatching SourcesCatalogSnapshot(
                    catalog = catalog.copy(entries = validation.acceptedEntries),
                    source = SourcesCatalogSource.CACHE,
                    fetchedAtMillis = existing.fetchedAtMillis,
                    isStale = false,
                    etag = existing.etag,
                    warnings = validation.droppedEntries.map { it.reason },
                )
            }

            val validation = parseAndValidate(response.body)
            val catalog = validation.catalog ?: error(
                validation.errors.firstOrNull() ?: "Remote sources catalog is invalid",
            )
            val envelope = SourcesCatalogCacheEnvelope(
                url = url,
                fetchedAtMillis = response.fetchedAtMillis.takeIf { it > 0L } ?: now,
                etag = response.etag,
                body = response.body,
            )
            runCatching { cache.save(json.encodeToString(envelope)) }
            SourcesCatalogSnapshot(
                catalog = catalog.copy(entries = validation.acceptedEntries),
                source = SourcesCatalogSource.REMOTE,
                fetchedAtMillis = envelope.fetchedAtMillis,
                isStale = false,
                etag = response.etag,
                warnings = validation.droppedEntries.map { it.reason },
            )
        }
    }

    /**
     * Loads catalog for display without any network call.
     * Prefers last-good cached remote payload when present, otherwise bundled.
     */
    suspend fun loadCatalogForDisplay(): Result<SourcesCatalogSnapshot> {
        val cached = readCache()
        if (cached != null) {
            val cachedValidation = parseAndValidate(cached.body)
            val cachedCatalog = cachedValidation.catalog
            if (cachedCatalog != null) {
                return Result.success(
                    SourcesCatalogSnapshot(
                        catalog = cachedCatalog.copy(entries = cachedValidation.acceptedEntries),
                        source = SourcesCatalogSource.CACHE,
                        fetchedAtMillis = cached.fetchedAtMillis,
                        isStale = false,
                        etag = cached.etag,
                        warnings = cachedValidation.droppedEntries.map { it.reason },
                    ),
                )
            }
        }

        return loadBundledCatalog()
    }

    fun parseAndValidate(body: String): SourcesCatalogValidationResult {
        val parsed = runCatching { json.decodeFromString<SourcesCatalog>(body) }
            .getOrElse { error ->
                return SourcesCatalogValidationResult(
                    catalog = null,
                    errors = listOf("Invalid catalog JSON: ${error::class.simpleName ?: "parse_error"}"),
                )
            }

        if (parsed.schemaVersion != SourcesCatalogConfig.SUPPORTED_SCHEMA_VERSION) {
            return SourcesCatalogValidationResult(
                catalog = null,
                errors = listOf("Unsupported catalog schemaVersion: ${parsed.schemaVersion}"),
            )
        }

        val accepted = mutableListOf<SourceCatalogEntry>()
        val dropped = mutableListOf<DroppedCatalogEntry>()
        val seenIds = mutableSetOf<String>()

        for (entry in parsed.entries) {
            val id = entry.id.trim()
            val kind = entry.kind.trim()
            val name = entry.name.trim()
            val manifestUrl = entry.manifestUrl?.trim()?.takeIf { it.isNotEmpty() }
            val homepageUrl = entry.homepageUrl?.trim()?.takeIf { it.isNotEmpty() }

            val reason = when {
                id.isEmpty() -> "missing_id"
                !seenIds.add(id) -> "duplicate_id"
                kind.isEmpty() -> "missing_kind"
                kind !in SourceCatalogKinds.KNOWN -> "unknown_kind"
                name.isEmpty() -> "missing_name"
                manifestUrl == null -> "missing_manifest_url"
                !isTrustedHttpsUrl(manifestUrl) -> "invalid_manifest_url"
                homepageUrl != null && !isTrustedHttpsUrl(homepageUrl) -> "invalid_homepage_url"
                entry.provenance.source.trim().isEmpty() -> "missing_provenance_source"
                entry.provenance.maintainer.trim().isEmpty() -> "missing_provenance_maintainer"
                else -> null
            }

            if (reason != null) {
                dropped += DroppedCatalogEntry(id = id.ifEmpty { null }, kind = kind.ifEmpty { null }, reason = reason)
                continue
            }

            accepted += entry.copy(
                id = id,
                kind = kind,
                name = name,
                description = entry.description.trim(),
                manifestUrl = manifestUrl,
                homepageUrl = homepageUrl,
                provenance = entry.provenance.copy(
                    source = entry.provenance.source.trim(),
                    maintainer = entry.provenance.maintainer.trim(),
                    note = entry.provenance.note?.trim()?.takeIf { it.isNotEmpty() },
                    credit = entry.provenance.credit?.trim()?.takeIf { it.isNotEmpty() },
                ),
                targets = entry.targets.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct(),
                badges = entry.badges.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                minAppVersion = entry.minAppVersion?.trim()?.takeIf { it.isNotEmpty() },
            )
        }

        return SourcesCatalogValidationResult(
            catalog = parsed.copy(
                catalogId = parsed.catalogId.trim(),
                generatedAt = parsed.generatedAt?.trim()?.takeIf { it.isNotEmpty() },
            ),
            acceptedEntries = accepted,
            droppedEntries = dropped,
        )
    }

    private fun readCache(): SourcesCatalogCacheEnvelope? {
        val raw = cache.load()?.trim().orEmpty()
        if (raw.isEmpty()) return null
        return runCatching { json.decodeFromString<SourcesCatalogCacheEnvelope>(raw) }
            .getOrNull()
            ?.takeIf { it.body.isNotBlank() && it.url == SourcesCatalogConfig.REMOTE_CATALOG_URL.trim() }
    }

    private fun isTrustedHttpsUrl(url: String): Boolean {
        val normalized = url.trim()
        if (!normalized.startsWith("https://", ignoreCase = true)) return false
        if (normalized.any(Char::isWhitespace) || normalized.any(Char::isISOControl)) return false
        val host = normalized.removePrefix("https://").substringBefore('/').substringBefore('?').substringBefore('#')
        return host.isNotBlank()
    }
}

enum class SourcesCatalogSource {
    BUNDLED,
    REMOTE,
    CACHE,
}

data class SourcesCatalogSnapshot(
    val catalog: SourcesCatalog,
    val source: SourcesCatalogSource,
    val fetchedAtMillis: Long?,
    val isStale: Boolean,
    val etag: String? = null,
    val warnings: List<String> = emptyList(),
)

@Serializable
internal data class SourcesCatalogCacheEnvelope(
    val url: String,
    val fetchedAtMillis: Long,
    val etag: String? = null,
    val body: String,
)
