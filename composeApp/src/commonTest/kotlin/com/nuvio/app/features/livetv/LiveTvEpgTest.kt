package com.nuvio.app.features.livetv

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LiveTvEpgTest {

    private fun millis(value: String): Long = assertNotNull(parseXmltvTime(value))

    @Test
    fun emptyInputProducesAnEmptyGuide() {
        val guide = parseXmltvGuide("", windowStartMillis = 0L, windowEndMillis = Long.MAX_VALUE)

        assertTrue(guide.programsByEpgKey.isEmpty())
        assertTrue(guide.epgKeysByName.isEmpty())
    }

    @Test
    fun multiDayGuideKeepsOnlyProgramsInsideTheWindow() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <tv>
              <channel id="news.hd"><display-name>News HD</display-name></channel>
              <programme start="20240101100000 +0000" stop="20240101110000 +0000" channel="news.hd"><title>Yesterday</title></programme>
              <programme start="20240102100000 +0000" stop="20240102110000 +0000" channel="news.hd"><title>Day two</title></programme>
              <programme start="20240103100000 +0000" stop="20240103110000 +0000" channel="news.hd"><title>Day three</title></programme>
              <programme start="20240105100000 +0000" stop="20240105110000 +0000" channel="news.hd"><title>Too far</title></programme>
            </tv>
        """.trimIndent()

        val guide = parseXmltvGuide(
            xml = xml,
            windowStartMillis = millis("20240102090000 +0000"),
            windowEndMillis = millis("20240104090000 +0000"),
        )

        val programs = guide.programsByEpgKey.getValue(liveTvEpgKey("news.hd"))
        assertEquals(listOf("Day two", "Day three"), programs.map { it.title })
    }

    @Test
    fun gzipEncodedGuideIsDecompressedBeforeParsing() {
        val gzipped = intArrayOf(
            0x1f, 0x8b, 0x08, 0x00, 0x00, 0x00, 0x00, 0x00, 0x02, 0xff, 0xb3, 0x29, 0x29, 0xb3, 0xb3, 0x49,
            0xce, 0x48, 0xcc, 0xcb, 0x4b, 0xcd, 0x51, 0xc8, 0x4c, 0xb1, 0x55, 0x4a, 0x54, 0xb2, 0xb3, 0x49,
            0xc9, 0x2c, 0x2e, 0xc8, 0x49, 0xac, 0xd4, 0xcd, 0x4b, 0xcc, 0x4d, 0xb5, 0x73, 0xb4, 0xd1, 0x47,
            0xe1, 0xdb, 0xe8, 0x43, 0x95, 0xdb, 0xd9, 0x14, 0x14, 0xe5, 0xa7, 0x17, 0x25, 0xe6, 0xe6, 0xa6,
            0x2a, 0x14, 0x97, 0x24, 0x16, 0x95, 0xd8, 0x2a, 0x19, 0x19, 0x18, 0x99, 0x18, 0x18, 0x1a, 0x18,
            0x1a, 0x1a, 0x19, 0x00, 0x81, 0x82, 0x36, 0x88, 0x54, 0x02, 0x4a, 0xe6, 0x17, 0x20, 0xc9, 0x19,
            0x23, 0xcb, 0x41, 0xcd, 0x82, 0xd8, 0x5b, 0x92, 0x59, 0x92, 0x93, 0x6a, 0x17, 0x9c, 0x91, 0x5f,
            0x6e, 0xa3, 0x0f, 0x61, 0xdb, 0xe8, 0xc3, 0xed, 0x00, 0xb2, 0x81, 0x6e, 0x05, 0x00, 0xe4, 0xaf,
            0x31, 0x5b, 0xb0, 0x00, 0x00, 0x00,
        ).map(Int::toByte).toByteArray()

        val xml = liveTvGunzip(gzipped, LIVE_TV_EPG_MAX_XML_BYTES).decodeToString()
        val guide = parseXmltvGuide(
            xml = xml,
            windowStartMillis = millis("20240101100000 +0000"),
            windowEndMillis = millis("20240101140000 +0000"),
        )

        val programs = guide.programsByEpgKey.getValue(liveTvEpgKey("a"))
        assertEquals(listOf("Show"), programs.map { it.title })
        assertEquals(setOf("a"), guide.epgKeysByName.keys)
    }

    @Test
    fun missingClosingTagDoesNotCrashAndKeepsEarlierPrograms() {
        val xml = """
            <tv>
              <programme start="20240101120000 +0000" stop="20240101130000 +0000" channel="a"><title>Complete</title></programme>
              <programme start="20240101130000 +0000" stop="20240101140000 +0000" channel="a"><title>Broken</title>
        """.trimIndent()

        val guide = parseXmltvGuide(
            xml = xml,
            windowStartMillis = millis("20240101100000 +0000"),
            windowEndMillis = millis("20240101150000 +0000"),
        )

        assertEquals(listOf("Complete"), guide.programsByEpgKey.getValue(liveTvEpgKey("a")).map { it.title })
    }

    @Test
    fun channelsMatchByEpgIdAndByDisplayName() {
        val xml = """
            <tv>
              <channel id="news.hd"><display-name>News HD</display-name></channel>
              <programme start="20240101120000 +0000" stop="20240101130000 +0000" channel="news.hd"><title>Midday</title></programme>
            </tv>
        """.trimIndent()
        val guide = parseXmltvGuide(
            xml = xml,
            windowStartMillis = millis("20240101100000 +0000"),
            windowEndMillis = millis("20240101150000 +0000"),
        )
        val channels = listOf(
            LiveTvChannel(id = "by-id", name = "Something else", streamUrl = "u1", epgId = "news.hd"),
            LiveTvChannel(id = "by-name", name = "News HD", streamUrl = "u2"),
            LiveTvChannel(id = "unmatched", name = "Sports", streamUrl = "u3"),
        )

        val matched = matchEpgToChannels(channels, listOf(guide))

        assertEquals(listOf("Midday"), matched.getValue("by-id").map { it.title })
        assertEquals(listOf("Midday"), matched.getValue("by-name").map { it.title })
        assertTrue("unmatched" !in matched)
    }

    @Test
    fun timezoneOffsetsAreApplied() {
        assertEquals(
            millis("20240101100000 +0000"),
            millis("20240101120000 +0200"),
        )
        assertEquals(
            millis("20240101220000 +0000"),
            millis("20240101200000 -0200"),
        )
    }
}
