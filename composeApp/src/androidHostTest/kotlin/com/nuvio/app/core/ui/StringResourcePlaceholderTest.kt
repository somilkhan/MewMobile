package com.nuvio.app.core.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Compose Multiplatform resources only substitute positional placeholders (`%1$d`, `%2$s`).
 * A bare `%d`/`%s` is rendered literally — the Mew Enhanced hub showed "%d new" and the
 * studio/network browse screen showed "%d titles". Every locale must use positional placeholders.
 */
class StringResourcePlaceholderTest {
    private val bare = Regex("""(?<!%)%[ds]""")
    private val entry = Regex("""<(item|string)\b[^>]*>(.*?)</\1>""", RegexOption.DOT_MATCHES_ALL)

    @Test
    fun everyLocaleUsesPositionalPlaceholders() {
        val files = File("src/commonMain/composeResources")
            .listFiles { f -> f.isDirectory && f.name.startsWith("values") }
            .orEmpty()
            .map { File(it, "strings.xml") }
            .filter { it.exists() }
        assertTrue(files.isNotEmpty(), "no strings.xml found")
        val offenders = files.flatMap { file ->
            entry.findAll(file.readText()).mapNotNull { m ->
                val body = m.groupValues[2].replace("%%", "")
                if (bare.containsMatchIn(body)) "${file.parentFile.name}: ${m.value.trim()}" else null
            }.toList()
        }
        assertTrue(offenders.isEmpty(), "Bare placeholders (use %1\$d / %1\$s):\n" + offenders.joinToString("\n"))
    }
}
