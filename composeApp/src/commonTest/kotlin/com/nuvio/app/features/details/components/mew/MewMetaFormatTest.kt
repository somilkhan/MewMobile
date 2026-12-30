package com.nuvio.app.features.details.components

import com.nuvio.app.core.ui.MewMetaFacts
import com.nuvio.app.core.ui.MewMetaFormat
import com.nuvio.app.core.ui.MewRuntime
import com.nuvio.app.features.settings.MewMetaSeparator
import kotlin.test.Test
import kotlin.test.assertEquals

class MewMetaFormatTest {
    @Test
    fun joinSkipsBlankPartsAndUsesSeparator() {
        assertEquals("2024 · 2h 10m", MewMetaFormat.join(listOf("2024", null, " ", "2h 10m"), MewMetaSeparator.Dot))
        assertEquals("2024 / PG-13", MewMetaFormat.join(listOf("2024", "PG-13"), MewMetaSeparator.Slash))
        assertEquals("a | b", MewMetaFormat.join(listOf("a", "b"), MewMetaSeparator.Bar))
    }

    @Test
    fun yieldsYearFromReleaseLine() {
        val facts = MewMetaFacts("Mar 3, 2021", null, null, null, null, null, emptyList(), emptyList())
        assertEquals("2021", facts.year)
        assertEquals(listOf("Mar 3, 2021", "2 Seasons"), mewMetaPrimaryParts(facts, "2 Seasons", null))
        val withRuntime = facts.copy(runtime = MewRuntime("2h 5m", null))
        assertEquals(listOf("Mar 3, 2021", "2h 5m"), mewMetaPrimaryParts(withRuntime, null, null))
    }

    @Test
    fun sharedFormatterScoresAndGenres() {
        assertEquals("7.8", MewMetaFormat.score("7.84"))
        assertEquals(null, MewMetaFormat.score("0"))
        assertEquals(listOf("Drama"), MewMetaFormat.genres(listOf(" Drama ", "Drama", ""), 2))
        assertEquals("125", MewRuntime.of(" 125 ")?.raw)
        assertEquals(null, MewRuntime.of("  "))
    }
}
