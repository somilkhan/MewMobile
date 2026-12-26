package com.nuvio.app.features.sources.adapters

import com.nuvio.app.features.plugins.AddPluginRepositoryResult
import com.nuvio.app.features.plugins.PluginRepository
import com.nuvio.app.features.plugins.PluginsUiState
import com.nuvio.app.features.sources.NormalizedSourceError
import com.nuvio.app.features.sources.SourceActionResult
import com.nuvio.app.features.sources.SourceEcosystem
import kotlinx.coroutines.flow.StateFlow

interface NuvioPluginSourceAdapterContract {
    val ecosystem: SourceEcosystem
        get() = SourceEcosystem.NUVIO_PLUGIN

    val isSupported: Boolean

    fun observeUiState(): StateFlow<PluginsUiState>

    suspend fun addRepositoryByUrl(url: String): SourceActionResult

    fun removeRepository(manifestUrl: String): SourceActionResult

    fun refreshRepository(manifestUrl: String): SourceActionResult

    fun setScraperEnabled(scraperId: String, enabled: Boolean): SourceActionResult

    fun reorder(fromIndex: Int, toIndex: Int): SourceActionResult
}

class NuvioPluginSourceAdapter(
    override val isSupported: Boolean = true,
    private val state: StateFlow<PluginsUiState> = PluginRepository.uiState,
    private val addRepositoryAction: suspend (String) -> AddPluginRepositoryResult = { PluginRepository.addRepository(it) },
    private val removeRepositoryAction: (String) -> Unit = { PluginRepository.removeRepository(it) },
    private val refreshRepositoryAction: (String) -> Unit = { PluginRepository.refreshRepository(it) },
    private val toggleScraperAction: (String, Boolean) -> Unit = { id, enabled ->
        PluginRepository.toggleScraper(id, enabled)
    },
) : NuvioPluginSourceAdapterContract {

    override fun observeUiState(): StateFlow<PluginsUiState> = state

    override suspend fun addRepositoryByUrl(url: String): SourceActionResult {
        if (!isSupported) return unsupported()
        val normalized = url.trim()
        if (normalized.isEmpty()) return failure("invalid_url", "Plugin repository URL is required")
        return when (val result = addRepositoryAction(normalized)) {
            is AddPluginRepositoryResult.Success -> SourceActionResult.Success(
                message = "Plugin repository added",
                ecosystem = ecosystem,
            )
            is AddPluginRepositoryResult.Error -> failure("plugin_repo_add_failed", result.message)
        }
    }

    override fun removeRepository(manifestUrl: String): SourceActionResult {
        if (!isSupported) return unsupported()
        val normalized = manifestUrl.trim()
        if (normalized.isEmpty()) return failure("invalid_url", "Plugin repository URL is required")
        removeRepositoryAction(normalized)
        return SourceActionResult.Success("Plugin repository removed", ecosystem)
    }

    override fun refreshRepository(manifestUrl: String): SourceActionResult {
        if (!isSupported) return unsupported()
        val normalized = manifestUrl.trim()
        if (normalized.isEmpty()) return failure("invalid_url", "Plugin repository URL is required")
        refreshRepositoryAction(normalized)
        return SourceActionResult.Success("Plugin repository refresh started", ecosystem)
    }

    override fun setScraperEnabled(scraperId: String, enabled: Boolean): SourceActionResult {
        if (!isSupported) return unsupported()
        val normalized = scraperId.trim()
        if (normalized.isEmpty()) return failure("invalid_id", "Scraper id is required")
        toggleScraperAction(normalized, enabled)
        return SourceActionResult.Success(
            message = if (enabled) "Scraper enabled" else "Scraper disabled",
            ecosystem = ecosystem,
        )
    }

    override fun reorder(fromIndex: Int, toIndex: Int): SourceActionResult {
        if (!isSupported) return unsupported()
        return failure("unsupported_action", "Plugin repository reordering is not supported")
    }

    private fun unsupported(): SourceActionResult = failure(
        code = "unsupported",
        message = "Nuvio plugins are not supported on this build",
    )

    private fun failure(code: String, message: String): SourceActionResult =
        SourceActionResult.Failure(
            NormalizedSourceError(code = code, message = message, ecosystem = ecosystem),
        )
}
