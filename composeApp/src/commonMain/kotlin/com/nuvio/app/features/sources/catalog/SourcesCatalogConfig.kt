package com.nuvio.app.features.sources.catalog

object SourcesCatalogConfig {
    const val BUNDLED_RESOURCE_PATH: String = "files/sources/mew_sources_catalog.v1.json"

    /**
     * Q2 (hosting): remote catalog URL not selected yet.
     * Wired but disabled by default; empty URL means no remote refresh.
     */
    const val REMOTE_CATALOG_URL: String = ""
    const val REMOTE_CATALOG_ENABLED: Boolean = false

    const val CACHE_TTL_MILLIS: Long = 24L * 60L * 60L * 1000L
    const val MAX_RESPONSE_BODY_BYTES: Int = 2 * 1024 * 1024

    const val SUPPORTED_SCHEMA_VERSION: Int = 1
}
