package com.nuvio.app.features.settings

import java.io.File

/** Source text of the CloudStream hub: the shared ui/ package plus the Settings adapter. */
internal object CloudStreamHubSources {
    private const val HUB_DIR = "composeApp/src/commonMain/kotlin/com/nuvio/app/features/plugins/cloudstream/ui"
    private const val PLUGINS_DIR = "composeApp/src/fullCommonMain/kotlin/com/nuvio/app/features/plugins"

    fun hubDirectory(): File = find(HUB_DIR)
    fun pluginsDirectory(): File = find(PLUGINS_DIR)

    fun file(name: String): String = hubDirectory().resolve(name).readText()

    /** Every hub file and the Settings adapter, concatenated. */
    fun all(): String = buildString {
        hubDirectory().listFiles { f -> f.extension == "kt" }!!.sortedBy { it.name }.forEach { append(it.readText()).append('\n') }
        append(pluginsDirectory().resolve("CloudStreamSettingsSection.kt").readText())
    }

    private fun find(relative: String): File {
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { it.resolve(relative) }
            .firstOrNull { it.isDirectory }
            ?.let { return it }
        error("Could not find $relative from ${File("").absolutePath}")
    }
}
