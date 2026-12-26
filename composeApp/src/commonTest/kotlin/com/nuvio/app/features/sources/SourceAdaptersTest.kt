package com.nuvio.app.features.sources

import com.nuvio.app.features.addons.AddAddonResult
import com.nuvio.app.features.addons.AddonsUiState
import com.nuvio.app.features.plugins.AddPluginRepositoryResult
import com.nuvio.app.features.plugins.PluginRepositoryItem
import com.nuvio.app.features.plugins.PluginsUiState
import com.nuvio.app.features.sources.adapters.NuvioPluginSourceAdapter
import com.nuvio.app.features.sources.adapters.StremioAddonSourceAdapter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SourceAdaptersTest {

    @Test
    fun `stremio adapter delegates add remove enable reorder refresh`() = runTest {
        val addCalls = mutableListOf<String>()
        val removeCalls = mutableListOf<String>()
        val enableCalls = mutableListOf<Pair<String, Boolean>>()
        val reorderCalls = mutableListOf<Pair<Int, Int>>()
        val refreshCalls = mutableListOf<String>()
        val adapter = StremioAddonSourceAdapter(
            isSupported = true,
            state = MutableStateFlow(AddonsUiState()),
            addAddon = { url ->
                addCalls += url
                AddAddonResult.Error("boom")
            },
            removeAddon = { removeCalls += it },
            setAddonEnabled = { url, enabled -> enableCalls += url to enabled },
            moveAddon = { from, to ->
                reorderCalls += from to to
                true
            },
            refreshAddon = { refreshCalls += it },
        )

        val addResult = adapter.addByUrl(" https://addon.example/manifest.json ")
        adapter.remove("https://addon.example/manifest.json")
        adapter.setEnabled("https://addon.example/manifest.json", false)
        adapter.reorder(2, 0)
        adapter.refresh("https://addon.example/manifest.json")

        val failure = assertIs<SourceActionResult.Failure>(addResult)
        assertEquals("addon_add_failed", failure.error.code)
        assertEquals("boom", failure.error.message)
        assertEquals(SourceEcosystem.STREMIO_ADDON, failure.error.ecosystem)
        assertEquals(listOf("https://addon.example/manifest.json"), addCalls)
        assertEquals(listOf("https://addon.example/manifest.json"), removeCalls)
        assertEquals(listOf("https://addon.example/manifest.json" to false), enableCalls)
        assertEquals(listOf(2 to 0), reorderCalls)
        assertEquals(listOf("https://addon.example/manifest.json"), refreshCalls)
    }

    @Test
    fun `stremio adapter gates unsupported actions`() = runTest {
        val adapter = StremioAddonSourceAdapter(
            isSupported = false,
            state = MutableStateFlow(AddonsUiState()),
            addAddon = { error("should not be called") },
            removeAddon = { error("should not be called") },
            setAddonEnabled = { _, _ -> error("should not be called") },
            moveAddon = { _, _ -> error("should not be called") },
            refreshAddon = { error("should not be called") },
        )

        val result = adapter.addByUrl("https://addon.example/manifest.json")

        val failure = assertIs<SourceActionResult.Failure>(result)
        assertEquals("unsupported", failure.error.code)
        assertEquals(SourceEcosystem.STREMIO_ADDON, failure.error.ecosystem)
    }

    @Test
    fun `nuvio adapter delegates and normalizes errors`() = runTest {
        val addCalls = mutableListOf<String>()
        val removeCalls = mutableListOf<String>()
        val refreshCalls = mutableListOf<String>()
        val toggleCalls = mutableListOf<Pair<String, Boolean>>()
        val adapter = NuvioPluginSourceAdapter(
            isSupported = true,
            state = MutableStateFlow(PluginsUiState()),
            addRepositoryAction = { url ->
                addCalls += url
                AddPluginRepositoryResult.Success(
                    PluginRepositoryItem(manifestUrl = url, name = "Repo"),
                )
            },
            removeRepositoryAction = { removeCalls += it },
            refreshRepositoryAction = { refreshCalls += it },
            toggleScraperAction = { id, enabled -> toggleCalls += id to enabled },
        )

        val addResult = adapter.addRepositoryByUrl(" https://plugin.example/manifest.json ")
        adapter.removeRepository("https://plugin.example/manifest.json")
        adapter.refreshRepository("https://plugin.example/manifest.json")
        adapter.setScraperEnabled("scraper-1", true)
        val reorder = adapter.reorder(0, 1)

        assertIs<SourceActionResult.Success>(addResult)
        assertEquals(listOf("https://plugin.example/manifest.json"), addCalls)
        assertEquals(listOf("https://plugin.example/manifest.json"), removeCalls)
        assertEquals(listOf("https://plugin.example/manifest.json"), refreshCalls)
        assertEquals(listOf("scraper-1" to true), toggleCalls)
        val reorderFailure = assertIs<SourceActionResult.Failure>(reorder)
        assertEquals("unsupported_action", reorderFailure.error.code)
    }

    @Test
    fun `nuvio adapter gates unsupported actions`() = runTest {
        val adapter = NuvioPluginSourceAdapter(
            isSupported = false,
            state = MutableStateFlow(PluginsUiState()),
            addRepositoryAction = { error("should not be called") },
            removeRepositoryAction = { error("should not be called") },
            refreshRepositoryAction = { error("should not be called") },
            toggleScraperAction = { _, _ -> error("should not be called") },
        )

        val result = adapter.refreshRepository("https://plugin.example/manifest.json")

        val failure = assertIs<SourceActionResult.Failure>(result)
        assertEquals("unsupported", failure.error.code)
        assertEquals(SourceEcosystem.NUVIO_PLUGIN, failure.error.ecosystem)
    }
}
