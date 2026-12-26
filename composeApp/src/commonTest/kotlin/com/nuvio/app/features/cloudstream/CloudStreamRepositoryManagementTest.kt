package com.nuvio.app.features.cloudstream

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamRepositoryManagementTest {
    @Test
    fun forcedManualUpdateBypassesDisabledAndThrottle() {
        assertTrue(shouldRunCloudStreamAutoUpdateCheck(force = true, autoUpdatesEnabled = false, isThrottled = true))
        assertFalse(shouldRunCloudStreamAutoUpdateCheck(force = false, autoUpdatesEnabled = false, isThrottled = false))
        assertFalse(shouldRunCloudStreamAutoUpdateCheck(force = false, autoUpdatesEnabled = true, isThrottled = true))
        assertTrue(shouldRunCloudStreamAutoUpdateCheck(force = false, autoUpdatesEnabled = true, isThrottled = false))
    }

    @Test
    fun activeJobBlocksManualStart() {
        assertFalse(shouldStartCloudStreamManualUpdate(isActiveJob = true))
        assertTrue(shouldStartCloudStreamManualUpdate(isActiveJob = false))
    }

    @Test
    fun repositoryCountsFollowPredicates() {
        val repoA = "https://a.example/repo.json"
        val repoB = "https://b.example/repo.json"
        val plugins = listOf(
            plugin(repoA, "1", installed = true, enabled = true, verified = true, runnable = true),
            plugin(repoA, "2", installed = true, enabled = false, verified = true, runnable = true),
            plugin(repoA, "3", installed = true, enabled = true, verified = false, runnable = true),
            plugin(repoA, "4", installed = false, enabled = false, verified = false, runnable = true),
            plugin(repoB, "5", installed = true, enabled = true, verified = true, runnable = true),
        )

        val counts = cloudStreamRepositoryCounts(plugins, repoA)
        assertEquals(1, counts.enabled)
        assertEquals(2, counts.disabled)
        assertEquals(1, counts.notDownloaded)
    }

    @Test
    fun installedPluginIdsAreScopedToRepository() {
        val repoA = "https://a.example/repo.json"
        val repoB = "https://b.example/repo.json"
        val plugins = listOf(
            plugin(repoA, "1", installed = true, enabled = true, verified = true, runnable = true),
            plugin(repoA, "2", installed = false, enabled = false, verified = false, runnable = true),
            plugin(repoB, "3", installed = true, enabled = true, verified = true, runnable = true),
        )

        assertEquals(listOf("https://a.example/repo.json#id-1"), cloudStreamInstalledPluginIdsForRepository(plugins, repoA))
    }

    private fun plugin(
        repositoryUrl: String,
        suffix: String,
        installed: Boolean,
        enabled: Boolean,
        verified: Boolean,
        runnable: Boolean,
    ): CloudStreamPluginItem {
        return CloudStreamPluginItem(
            metadata = CloudStreamPluginMetadata(
                id = CloudStreamPluginId(repositoryUrl, "internal-$suffix"),
                repositoryManifestUrl = repositoryUrl,
                packageUrl = "https://example.com/$suffix.cs3",
                status = CloudStreamPluginStatus.Ok,
                version = 1,
                name = "Plugin $suffix",
                internalName = "internal-$suffix",
                authors = emptyList(),
                description = null,
                fileSize = null,
                projectUrl = null,
                language = "en",
                tvTypes = emptyList(),
                rawTvTypes = emptyList(),
                iconUrl = null,
                apiVersion = "1.0.0",
                fileHash = null,
                fileHashUnparseable = false,
            ),
            compatibility = CloudStreamCompatibility(
                runtimeKind = if (runnable) CloudStreamRuntimeKind.PrecompiledCrossPlatformAdapter else CloudStreamRuntimeKind.UnsupportedAndroidDex,
                platformSupport = if (runnable) CloudStreamPlatformSupport.AndroidAndIos else CloudStreamPlatformSupport.Unsupported,
                reasons = emptyList(),
            ),
            installedVersion = if (installed) 1 else null,
            installedAtEpochMs = if (installed) 1L else 0L,
            enabled = enabled,
            verified = verified,
            isInstalling = false,
            errorMessage = null,
        ).let { item ->
            // make id stable for assertion
            item.copy(metadata = item.metadata.copy(id = CloudStreamPluginId(repositoryUrl, "id-$suffix")))
        }
    }
}
