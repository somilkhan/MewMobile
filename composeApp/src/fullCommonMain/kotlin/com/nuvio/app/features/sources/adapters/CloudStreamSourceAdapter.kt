package com.nuvio.app.features.sources.adapters

import com.nuvio.app.features.cloudstream.AddCloudStreamRepositoryResult
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.cloudstream.CloudStreamUiState
import com.nuvio.app.features.sources.NormalizedSourceError
import com.nuvio.app.features.sources.SourceActionResult
import com.nuvio.app.features.sources.SourceEcosystem
import kotlinx.coroutines.flow.StateFlow

actual class CloudStreamSourceAdapter actual constructor() : CloudStreamSourceAdapterContract {
    actual override val isSupported: Boolean = true

    actual override fun observeUiState(): StateFlow<CloudStreamUiState> = CloudStreamRepository.uiState

    actual override suspend fun addRepositoryByUrl(url: String): SourceActionResult {
        val normalized = url.trim()
        if (normalized.isEmpty()) return failure("invalid_url", "CloudStream repository URL is required")
        return when (val result = CloudStreamRepository.addRepository(normalized)) {
            is AddCloudStreamRepositoryResult.Success -> SourceActionResult.Success(
                message = "CloudStream repository added",
                ecosystem = SourceEcosystem.CLOUDSTREAM,
            )
            AddCloudStreamRepositoryResult.AlreadyAdded -> SourceActionResult.Failure(
                NormalizedSourceError(
                    code = "already_added",
                    message = "CloudStream repository is already added",
                    ecosystem = SourceEcosystem.CLOUDSTREAM,
                ),
            )
            is AddCloudStreamRepositoryResult.Error -> failure("cloudstream_repo_add_failed", result.message)
        }
    }

    actual override fun removeRepository(manifestUrl: String): SourceActionResult {
        val normalized = manifestUrl.trim()
        if (normalized.isEmpty()) return failure("invalid_url", "CloudStream repository URL is required")
        CloudStreamRepository.removeRepository(normalized)
        return SourceActionResult.Success("CloudStream repository removed", SourceEcosystem.CLOUDSTREAM)
    }

    actual override fun refreshRepository(manifestUrl: String): SourceActionResult {
        val normalized = manifestUrl.trim()
        if (normalized.isEmpty()) return failure("invalid_url", "CloudStream repository URL is required")
        CloudStreamRepository.refreshRepository(normalized)
        return SourceActionResult.Success("CloudStream repository refresh started", SourceEcosystem.CLOUDSTREAM)
    }

    actual override fun setPluginEnabled(pluginId: String, enabled: Boolean): SourceActionResult {
        val normalized = pluginId.trim()
        if (normalized.isEmpty()) return failure("invalid_id", "CloudStream plugin id is required")
        CloudStreamRepository.setPluginEnabled(normalized, enabled)
        return SourceActionResult.Success(
            message = if (enabled) "CloudStream plugin enabled" else "CloudStream plugin disabled",
            ecosystem = SourceEcosystem.CLOUDSTREAM,
        )
    }

    actual override fun removePlugin(pluginId: String): SourceActionResult {
        val normalized = pluginId.trim()
        if (normalized.isEmpty()) return failure("invalid_id", "CloudStream plugin id is required")
        CloudStreamRepository.removePlugin(normalized)
        return SourceActionResult.Success("CloudStream plugin removed", SourceEcosystem.CLOUDSTREAM)
    }

    actual override fun reorder(fromIndex: Int, toIndex: Int): SourceActionResult {
        return failure("unsupported_action", "CloudStream reordering is not supported")
    }

    private fun failure(code: String, message: String): SourceActionResult =
        SourceActionResult.Failure(
            NormalizedSourceError(
                code = code,
                message = message,
                ecosystem = SourceEcosystem.CLOUDSTREAM,
            ),
        )
}
