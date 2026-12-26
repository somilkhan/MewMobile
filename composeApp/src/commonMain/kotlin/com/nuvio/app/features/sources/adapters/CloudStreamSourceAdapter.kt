package com.nuvio.app.features.sources.adapters

import com.nuvio.app.features.cloudstream.CloudStreamUiState
import com.nuvio.app.features.sources.NormalizedSourceError
import com.nuvio.app.features.sources.SourceActionResult
import com.nuvio.app.features.sources.SourceEcosystem
import kotlinx.coroutines.flow.StateFlow

interface CloudStreamSourceAdapterContract {
    val ecosystem: SourceEcosystem
        get() = SourceEcosystem.CLOUDSTREAM

    val isSupported: Boolean

    fun observeUiState(): StateFlow<CloudStreamUiState>

    suspend fun addRepositoryByUrl(url: String): SourceActionResult

    fun removeRepository(manifestUrl: String): SourceActionResult

    fun refreshRepository(manifestUrl: String): SourceActionResult

    fun setPluginEnabled(pluginId: String, enabled: Boolean): SourceActionResult

    fun removePlugin(pluginId: String): SourceActionResult

    fun reorder(fromIndex: Int, toIndex: Int): SourceActionResult
}

expect class CloudStreamSourceAdapter() : CloudStreamSourceAdapterContract {
    override val isSupported: Boolean
    override fun observeUiState(): StateFlow<CloudStreamUiState>
    override suspend fun addRepositoryByUrl(url: String): SourceActionResult
    override fun removeRepository(manifestUrl: String): SourceActionResult
    override fun refreshRepository(manifestUrl: String): SourceActionResult
    override fun setPluginEnabled(pluginId: String, enabled: Boolean): SourceActionResult
    override fun removePlugin(pluginId: String): SourceActionResult
    override fun reorder(fromIndex: Int, toIndex: Int): SourceActionResult
}
