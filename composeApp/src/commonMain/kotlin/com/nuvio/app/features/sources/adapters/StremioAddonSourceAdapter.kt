package com.nuvio.app.features.sources.adapters

import com.nuvio.app.features.addons.AddAddonResult
import com.nuvio.app.features.addons.AddonRepository
import com.nuvio.app.features.addons.AddonsUiState
import com.nuvio.app.features.sources.NormalizedSourceError
import com.nuvio.app.features.sources.SourceActionResult
import com.nuvio.app.features.sources.SourceEcosystem
import kotlinx.coroutines.flow.StateFlow

interface StremioAddonSourceAdapterContract {
    val ecosystem: SourceEcosystem
        get() = SourceEcosystem.STREMIO_ADDON

    val isSupported: Boolean

    fun observeUiState(): StateFlow<AddonsUiState>

    suspend fun addByUrl(url: String): SourceActionResult

    fun remove(manifestUrl: String): SourceActionResult

    fun setEnabled(manifestUrl: String, enabled: Boolean): SourceActionResult

    fun reorder(fromIndex: Int, toIndex: Int): SourceActionResult

    fun refresh(manifestUrl: String): SourceActionResult
}

class StremioAddonSourceAdapter(
    override val isSupported: Boolean = true,
    private val state: StateFlow<AddonsUiState> = AddonRepository.uiState,
    private val addAddon: suspend (String) -> AddAddonResult = { AddonRepository.addAddon(it) },
    private val removeAddon: (String) -> Unit = { AddonRepository.removeAddon(it) },
    private val setAddonEnabled: (String, Boolean) -> Unit = { url, enabled ->
        AddonRepository.setAddonEnabled(url, enabled)
    },
    private val moveAddon: (Int, Int) -> Boolean = { from, to -> AddonRepository.moveAddon(from, to) },
    private val refreshAddon: (String) -> Unit = { AddonRepository.refreshAddon(it) },
) : StremioAddonSourceAdapterContract {

    override fun observeUiState(): StateFlow<AddonsUiState> = state

    override suspend fun addByUrl(url: String): SourceActionResult {
        if (!isSupported) return unsupported()
        val normalized = url.trim()
        if (normalized.isEmpty()) return failure("invalid_url", "Addon URL is required")
        return when (val result = addAddon(normalized)) {
            is AddAddonResult.Success -> SourceActionResult.Success(
                message = "Addon added",
                ecosystem = ecosystem,
            )
            is AddAddonResult.TrackingConsentRequired -> SourceActionResult.Failure(
                NormalizedSourceError(
                    code = "tracking_consent_required",
                    message = "Tracking consent is required before installing this addon",
                    ecosystem = ecosystem,
                ),
            )
            is AddAddonResult.Error -> failure("addon_add_failed", result.message)
        }
    }

    override fun remove(manifestUrl: String): SourceActionResult {
        if (!isSupported) return unsupported()
        val normalized = manifestUrl.trim()
        if (normalized.isEmpty()) return failure("invalid_url", "Addon manifest URL is required")
        removeAddon(normalized)
        return SourceActionResult.Success("Addon removed", ecosystem)
    }

    override fun setEnabled(manifestUrl: String, enabled: Boolean): SourceActionResult {
        if (!isSupported) return unsupported()
        val normalized = manifestUrl.trim()
        if (normalized.isEmpty()) return failure("invalid_url", "Addon manifest URL is required")
        setAddonEnabled(normalized, enabled)
        return SourceActionResult.Success(
            message = if (enabled) "Addon enabled" else "Addon disabled",
            ecosystem = ecosystem,
        )
    }

    override fun reorder(fromIndex: Int, toIndex: Int): SourceActionResult {
        if (!isSupported) return unsupported()
        val moved = moveAddon(fromIndex, toIndex)
        return if (moved) {
            SourceActionResult.Success("Addon order updated", ecosystem)
        } else {
            failure("reorder_failed", "Addon order could not be changed")
        }
    }

    override fun refresh(manifestUrl: String): SourceActionResult {
        if (!isSupported) return unsupported()
        val normalized = manifestUrl.trim()
        if (normalized.isEmpty()) return failure("invalid_url", "Addon manifest URL is required")
        refreshAddon(normalized)
        return SourceActionResult.Success("Addon refresh started", ecosystem)
    }

    private fun unsupported(): SourceActionResult = failure(
        code = "unsupported",
        message = "Stremio addons are not supported on this build",
    )

    private fun failure(code: String, message: String): SourceActionResult =
        SourceActionResult.Failure(
            NormalizedSourceError(code = code, message = message, ecosystem = ecosystem),
        )
}
