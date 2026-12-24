package com.nuvio.app.features.sources

import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.core.logging.InAppLogger
import com.nuvio.app.features.addons.AddAddonResult
import com.nuvio.app.features.addons.AddonRepository
import com.nuvio.app.features.addons.httpGetText
import com.nuvio.app.features.cloudstream.AddCloudStreamRepositoryResult
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.plugins.AddPluginRepositoryResult
import com.nuvio.app.features.plugins.PluginRepository

/** What happened to a pasted link, in a shape the hub can show in plain words. */
internal sealed interface SourceLinkAddResult {
    data class Added(val kind: SourceLinkKind, val name: String) : SourceLinkAddResult
    data object AlreadyAdded : SourceLinkAddResult
    /** Add-ons that track watch history need the consent dialog on the Add-ons page. */
    data object NeedsAddonsPage : SourceLinkAddResult
    /** Plugins and CloudStream are not part of this build (store builds). */
    data class NotInThisBuild(val kind: SourceLinkKind) : SourceLinkAddResult
    data object NotRecognised : SourceLinkAddResult
    data class Failed(val kind: SourceLinkKind, val message: String) : SourceLinkAddResult
}

internal object SourceLinkAdder {
    private const val LOG_TAG = "Sources/Hub"

    suspend fun add(raw: String): SourceLinkAddResult {
        InAppLogger.info(LOG_TAG, "Add link url=${InAppLogger.redactUrl(raw.trim())}")
        val resolved = resolveSourceLink(raw) { url -> httpGetText(url) }
            ?: return SourceLinkAddResult.NotRecognised
        InAppLogger.info(LOG_TAG, "Link is kind=${resolved.kind}")
        if (resolved.kind != SourceLinkKind.Addon && !AppFeaturePolicy.pluginsEnabled) {
            return SourceLinkAddResult.NotInThisBuild(resolved.kind)
        }
        return when (resolved.kind) {
            SourceLinkKind.Addon -> when (val result = AddonRepository.addAddon(resolved.url)) {
                is AddAddonResult.Success -> SourceLinkAddResult.Added(resolved.kind, result.manifest.name)
                is AddAddonResult.TrackingConsentRequired -> SourceLinkAddResult.NeedsAddonsPage
                is AddAddonResult.Error -> SourceLinkAddResult.Failed(resolved.kind, result.message)
            }
            SourceLinkKind.PluginRepository -> {
                PluginRepository.initialize()
                when (val result = PluginRepository.addRepository(resolved.url)) {
                    is AddPluginRepositoryResult.Success -> SourceLinkAddResult.Added(resolved.kind, result.repository.name)
                    is AddPluginRepositoryResult.Error -> SourceLinkAddResult.Failed(resolved.kind, result.message)
                }
            }
            SourceLinkKind.CloudStreamRepository -> {
                CloudStreamRepository.initialize()
                when (val result = CloudStreamRepository.addRepository(resolved.url)) {
                    is AddCloudStreamRepositoryResult.Success -> SourceLinkAddResult.Added(resolved.kind, result.repository.name)
                    AddCloudStreamRepositoryResult.AlreadyAdded -> SourceLinkAddResult.AlreadyAdded
                    is AddCloudStreamRepositoryResult.Error -> SourceLinkAddResult.Failed(resolved.kind, result.message)
                }
            }
        }
    }
}
