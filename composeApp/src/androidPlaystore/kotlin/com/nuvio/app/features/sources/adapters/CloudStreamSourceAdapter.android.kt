package com.nuvio.app.features.sources.adapters

import com.nuvio.app.features.cloudstream.CloudStreamUiState
import com.nuvio.app.features.sources.NormalizedSourceError
import com.nuvio.app.features.sources.SourceActionResult
import com.nuvio.app.features.sources.SourceEcosystem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

actual class CloudStreamSourceAdapter actual constructor() : CloudStreamSourceAdapterContract {
    private val disabledState = MutableStateFlow(CloudStreamUiState())

    actual override val isSupported: Boolean = false

    actual override fun observeUiState(): StateFlow<CloudStreamUiState> = disabledState

    actual override suspend fun addRepositoryByUrl(url: String): SourceActionResult = unsupported()

    actual override fun removeRepository(manifestUrl: String): SourceActionResult = unsupported()

    actual override fun refreshRepository(manifestUrl: String): SourceActionResult = unsupported()

    actual override fun setPluginEnabled(pluginId: String, enabled: Boolean): SourceActionResult = unsupported()

    actual override fun removePlugin(pluginId: String): SourceActionResult = unsupported()

    actual override fun reorder(fromIndex: Int, toIndex: Int): SourceActionResult = unsupported()

    private fun unsupported(): SourceActionResult = SourceActionResult.Failure(
        NormalizedSourceError(
            code = "unsupported",
            message = "CloudStream is available only in full builds",
            ecosystem = SourceEcosystem.CLOUDSTREAM,
        ),
    )
}
