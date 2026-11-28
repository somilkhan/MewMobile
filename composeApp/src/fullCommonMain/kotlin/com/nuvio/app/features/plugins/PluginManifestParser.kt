package com.nuvio.app.features.plugins

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.plugins_manifest_name_missing
import nuvio.composeapp.generated.resources.plugins_manifest_no_providers
import nuvio.composeapp.generated.resources.plugins_manifest_version_missing
import org.jetbrains.compose.resources.getString

internal object PluginManifestParser {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    fun parse(payload: String): PluginManifest {
        val root = json.parseToJsonElement(payload).jsonObject
        // Some Nuvio provider repositories publish the scraper entry schema under "providers".
        val normalizedRoot = if (root["scrapers"] == null && root["providers"] != null) {
            JsonObject(root + ("scrapers" to root.getValue("providers")))
        } else {
            root
        }
        val manifest = json.decodeFromJsonElement<PluginManifest>(normalizedRoot)
        require(manifest.name.isNotBlank()) {
            runBlocking { getString(Res.string.plugins_manifest_name_missing) }
        }
        require(manifest.version.isNotBlank()) {
            runBlocking { getString(Res.string.plugins_manifest_version_missing) }
        }
        require(manifest.scrapers.isNotEmpty()) {
            runBlocking { getString(Res.string.plugins_manifest_no_providers) }
        }
        return manifest
    }
}
