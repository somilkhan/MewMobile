package com.nuvio.app.features.player

import com.nuvio.app.features.streams.StreamSubtitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerStartupSubtitlesTest {
    @Test
    fun localUriDetectionMatchesFileAndContentSchemes() {
        assertTrue("file:///storage/emulated/0/Movie.en.srt".isLocalSubtitleUri())
        assertTrue("content://downloads/captions.vtt".isLocalSubtitleUri())
        assertTrue("android.resource://com.nuvio.app/raw/sample".isLocalSubtitleUri())
        assertTrue("/storage/emulated/0/Movie.en.srt".isLocalSubtitleUri())
        assertFalse("https://opensubtitles.example/download/12345".isLocalSubtitleUri())
        assertFalse("http://example.com/sub.srt".isLocalSubtitleUri())
    }

    @Test
    fun remoteStreamSidecarsJoinTheAddonPoolWithoutReplacingFetchedAddons() {
        val fetched = listOf(
            AddonSubtitle(
                id = "addon-en",
                url = "https://addon.example/en.srt",
                language = "en",
                display = "English",
                addonName = "OpenSubtitles",
            ),
        )
        val merged = mergeStreamAndAddonSubtitles(
            addonSubtitles = fetched,
            streamSubtitles = listOf(
                StreamSubtitle(
                    url = "https://stream.example/en.srt",
                    language = "en",
                    name = "Stream English",
                ),
                StreamSubtitle(
                    url = "file:///storage/Movie.en.srt",
                    language = "en",
                    name = "Downloaded",
                ),
            ),
        )

        assertEquals(
            listOf("https://stream.example/en.srt", "https://addon.example/en.srt"),
            merged.map { it.url },
        )
    }

    /**
     * Regression: a CloudStream provider emitted 52 subtitles with lang "English" and the
     * picker showed every row as "English / English".
     */
    @Test
    fun cloudStreamSubtitlesGetDistinctLabelsAndProviderSource() {
        val subtitles = listOf(
            StreamSubtitle(url = "https://subs.example/c/1/Inception.2010.1080p.BluRay.srt", language = "en", name = "English", sourceName = "CineStream"),
            StreamSubtitle(url = "https://subs.example/c/1/Inception.2010.1080p.BluRay.srt", language = "en", name = "English", sourceName = "CineStream"),
            StreamSubtitle(url = "https://subs.example/c/2/Inception%202010%20WEB.vtt", language = "en", name = "English", sourceName = "CineStream"),
            StreamSubtitle(url = "https://sub.wyzie.example/c/abc/id/111?format=srt", language = "en", name = "English", sourceName = "CineStream"),
            StreamSubtitle(url = "https://sub.wyzie.example/c/abc/id/222?format=srt", language = "en", name = "English", sourceName = "CineStream"),
            StreamSubtitle(url = "https://other.example/x/999", language = "en", name = "English (SDH)", sourceName = "CineStream"),
        )

        val merged = mergeStreamAndAddonSubtitles(addonSubtitles = emptyList(), streamSubtitles = subtitles)

        // Identical URLs collapse.
        assertEquals(5, merged.size)
        // The source chip names the provider, not the language.
        assertTrue(merged.all { it.addonName == "CineStream" })
        val labels = merged.map { it.label }
        assertEquals(labels.size, labels.toSet().size, "labels must be distinguishable: $labels")
        assertEquals("Inception.2010.1080p.BluRay.srt", labels[0])
        assertEquals("Inception 2010 WEB.vtt", labels[1])
        assertEquals("SRT · sub.wyzie.example · #1", labels[2])
        assertEquals("SRT · sub.wyzie.example · #2", labels[3])
        assertEquals("English (SDH) · other.example", labels[4])
    }

    @Test
    fun subtitleWithoutSourceKeepsItsNameAsSource() {
        val merged = mergeStreamAndAddonSubtitles(
            addonSubtitles = emptyList(),
            streamSubtitles = listOf(StreamSubtitle(url = "https://a.example/en.srt", language = "en", name = "Stream English")),
        )
        assertEquals("Stream English", merged.single().addonName)
        assertEquals("Stream English · en.srt", merged.single().label)
    }
}
