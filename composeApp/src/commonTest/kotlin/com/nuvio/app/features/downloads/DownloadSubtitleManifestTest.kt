package com.nuvio.app.features.downloads

import kotlin.test.Test
import kotlin.test.assertEquals

class DownloadSubtitleManifestTest {
    @Test
    fun `a retried source replaces its track instead of duplicating it`() {
        val english = DownloadedSubtitle("https://subs.example/en.vtt", "0.vtt", "en")
        val turkish = DownloadedSubtitle("https://subs.example/tr.vtt", "1.vtt", "tr")
        val retriedEnglish = DownloadedSubtitle("https://subs.example/en.vtt", "2.vtt", "en", "English 2")

        val merged = mergeDownloadedSubtitle(listOf(english, turkish), retriedEnglish)

        assertEquals(listOf(turkish, retriedEnglish), merged)
    }

    @Test
    fun `a new source is appended`() {
        val english = DownloadedSubtitle("https://subs.example/en.vtt", "0.vtt", "en")
        val turkish = DownloadedSubtitle("https://subs.example/tr.vtt", "1.vtt", "tr")

        assertEquals(
            listOf(english, turkish),
            mergeDownloadedSubtitle(listOf(english), turkish),
        )
    }
}
