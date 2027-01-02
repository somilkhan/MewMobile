package com.nuvio.app.features.home.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * TalkBack read the hero title twice: the backdrop image and the logo both carried it as contentDescription.
 * Guard: every hero backdrop AsyncImage (the artwork model, not the logo) is decorative, and the logo keeps the title.
 */
class MewHeroBackdropA11yTest {
    private val source: String by lazy {
        val rel = "src/commonMain/kotlin/com/nuvio/app/features/home/components/mew/MewHomeHeroSection.kt"
        (listOf(File(rel), File("composeApp/$rel")).firstOrNull { it.isFile } ?: error("hero source not found from ${File(".").absolutePath}")).readText()
    }

    private fun asyncImages(): List<String> = Regex("""AsyncImage\((.*?)\n\s*modifier""", RegexOption.DOT_MATCHES_ALL)
        .findAll(source).map { it.groupValues[1] }.toList()

    @Test
    fun heroBackdropsAreDecorative() {
        val backdrops = asyncImages().filter { "heroArtworkUrl(" in it || Regex("""model = (mewPreviewImageModel\()?artworkUrl""").containsMatchIn(it) }
        assertEquals(3, backdrops.size, "Default layer, Showcase and Poster-art backdrops")
        backdrops.forEach { assertTrue("contentDescription = null" in it, "backdrop must be decorative:\n$it") }
    }

    @Test
    fun heroLogosKeepTheTitle() {
        // The tinted logo shadow copy is decorative (null); the visible logo on each style keeps the name.
        val named = asyncImages().filter { Regex("""model = (mewPreviewImageModel\()?logoUrl""").containsMatchIn(it) }
            .filter { "contentDescription = title" in it || "contentDescription = item.name" in it }
        assertTrue(named.size >= 3, "Default, Showcase and Poster-art logos keep the title, found ${named.size}")
    }
}
