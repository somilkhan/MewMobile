package com.nuvio.app.features.settings

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamSettingsDuplicateOptionTest {
    private val setterPattern = Regex("""([A-Za-z0-9]+Repository)(?:::|\.)(set[A-Za-z0-9]+)""")

    @Test
    fun cloudStreamPagesDoNotShareRepositorySetters() {
        val pluginsDir = pluginsDirectory()
        // The Settings page is an adapter over the shared hub; scan both.
        val cloudStream = CloudStreamHubSources.all()
        val pluginsScreen = pluginsDir.resolve("PluginsSettingsScreen.kt").readText()

        val cloudStreamSetters = collectSetters(cloudStream)
        val pluginScreenSetters = collectSetters(pluginsScreen)
        val duplicates = cloudStreamSetters.intersect(pluginScreenSetters)

        assertTrue(
            duplicates.isEmpty(),
            "CloudStream settings rebind setters already owned by PluginsSettingsScreen: $duplicates",
        )
        assertFalse(
            cloudStream.contains("setGroupStreamsByRepository("),
            "The CloudStream hub must not own groupStreamsByRepository",
        )
        assertFalse(
            cloudStream.contains("editingRepositoryUrl"),
            "The CloudStream hub must not contain editingRepositoryUrl",
        )
    }

    private fun collectSetters(source: String): Set<String> =
        setterPattern.findAll(source)
            .map { "${it.groupValues[1]}.${it.groupValues[2]}" }
            .toSet()

    private fun pluginsDirectory(): File {
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { it.resolve("composeApp/src/fullCommonMain/kotlin/com/nuvio/app/features/plugins") }
            .firstOrNull { it.isDirectory }
            ?.let { return it }
        error("Could not find the plugins source directory from ${File("").absolutePath}")
    }
}
