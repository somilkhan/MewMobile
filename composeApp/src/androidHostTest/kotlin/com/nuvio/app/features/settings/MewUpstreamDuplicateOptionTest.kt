package com.nuvio.app.features.settings

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Guards the "no duplicate options" rule: a Mew settings row must not rebind a repository
 * setter that an upstream settings row already exposes (two independent toggles for one
 * stored value).
 *
 * The check reads the Kotlin sources instead of runtime state because the duplication is a
 * source-level mistake; it is intentionally a plain JVM test.
 */
class MewUpstreamDuplicateOptionTest {
    private val setterPattern = Regex("""([A-Za-z0-9]+Repository)(?:::|\.)(set[A-Za-z0-9]+)""")

    /**
     * Shared setters that are deliberately also exposed on a Mew page, with the reason.
     * Keep this empty unless the two rows really are different scopes.
     */
    private val allowedSharedSetters = emptyMap<String, String>()

    @Test
    fun mewPagesDoNotRebindUpstreamSetters() {
        val settingsDir = settingsDirectory()
        val mewFile = settingsDir.resolve("NuvioEnhancedSettingsPage.kt")
        val mewSetters = collectSetters(mewFile.readText())
        assertTrue(mewSetters.isNotEmpty(), "No repository setters found in $mewFile")

        val upstreamSetters = mutableMapOf<String, String>()
        settingsDir
            .walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.name != "NuvioEnhancedSettingsPage.kt" }
            .filter { !it.path.contains("/mew/") }
            // The backup transfer applies stored values; it is not a settings row.
            .filter { it.name != "SettingsConfigTransfer.kt" }
            .forEach { file ->
                file.readLines().forEachIndexed { index, line ->
                    setterPattern.findAll(line).forEach { match ->
                        val setter = "${match.groupValues[1]}.${match.groupValues[2]}"
                        if (setter !in upstreamSetters) {
                            upstreamSetters[setter] = "${file.name}:${index + 1}"
                        }
                    }
                }
            }

        val duplicates = mewSetters
            .filter { it !in allowedSharedSetters }
            .mapNotNull { setter ->
                upstreamSetters[setter]?.let { location -> "$setter (also in $location)" }
            }

        assertTrue(
            duplicates.isEmpty(),
            "Mew settings rebind setters already owned by an upstream row: $duplicates",
        )
    }

    private fun collectSetters(source: String): Set<String> =
        setterPattern.findAll(source)
            .map { "${it.groupValues[1]}.${it.groupValues[2]}" }
            .toSet()

    private fun settingsDirectory(): File {
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { it.resolve("composeApp/src/commonMain/kotlin/com/nuvio/app/features/settings") }
            .firstOrNull { it.isDirectory }
            ?.let { return it }
        error("Could not find the settings source directory from ${File("").absolutePath}")
    }
}
