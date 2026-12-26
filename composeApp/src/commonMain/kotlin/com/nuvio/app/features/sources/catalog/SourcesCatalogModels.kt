package com.nuvio.app.features.sources.catalog

import kotlinx.serialization.Serializable

object SourceCatalogKinds {
    const val STREMIO_ADDON = "stremio_addon"
    const val NUVIO_PLUGIN_REPO = "nuvio_plugin_repo"
    const val CLOUDSTREAM_REPO = "cloudstream_repo"

    val KNOWN: Set<String> = setOf(
        STREMIO_ADDON,
        NUVIO_PLUGIN_REPO,
        CLOUDSTREAM_REPO,
    )
}

@Serializable
data class SourcesCatalog(
    val schemaVersion: Int = 1,
    val catalogId: String = "",
    val generatedAt: String? = null,
    val entries: List<SourceCatalogEntry> = emptyList(),
)

@Serializable
data class SourceCatalogEntry(
    val id: String,
    val kind: String,
    val name: String,
    val description: String = "",
    val manifestUrl: String? = null,
    val homepageUrl: String? = null,
    val provenance: SourceCatalogProvenance = SourceCatalogProvenance(),
    val targets: List<String> = emptyList(),
    val badges: List<String> = emptyList(),
    val defaultSeed: Boolean = false,
    val minAppVersion: String? = null,
)

@Serializable
data class SourceCatalogProvenance(
    val source: String = "",
    val maintainer: String = "",
    val note: String? = null,
    val credit: String? = null,
)

data class SourcesCatalogValidationResult(
    val catalog: SourcesCatalog?,
    val acceptedEntries: List<SourceCatalogEntry> = emptyList(),
    val droppedEntries: List<DroppedCatalogEntry> = emptyList(),
    val errors: List<String> = emptyList(),
) {
    val isValid: Boolean get() = catalog != null && errors.isEmpty()
}

data class DroppedCatalogEntry(
    val id: String?,
    val kind: String?,
    val reason: String,
)

data class RecommendedSourceState(
    val dismissedDefaultIds: Set<String> = emptySet(),
)
