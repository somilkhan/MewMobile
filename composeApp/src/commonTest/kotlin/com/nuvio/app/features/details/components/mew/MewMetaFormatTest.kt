package com.nuvio.app.features.details.components

import com.nuvio.app.features.details.MewMetaSeparator
import kotlin.test.Test
import kotlin.test.assertEquals

class MewMetaFormatTest {
    @Test
    fun joinSkipsBlankPartsAndUsesSeparator() {
        assertEquals("2024 · 2h 10m", mewMetaJoin(listOf("2024", null, " ", "2h 10m"), MewMetaSeparator.Dot))
        assertEquals("2024 / PG-13", mewMetaJoin(listOf("2024", "PG-13"), MewMetaSeparator.Slash))
        assertEquals("a | b", mewMetaJoin(listOf("a", "b"), MewMetaSeparator.Bar))
    }

    @Test
    fun yieldsYearFromReleaseLine() {
        val facts = MewMetaFacts("Mar 3, 2021", null, null, null, null, null, emptyList(), emptyList())
        assertEquals("2021", facts.year)
        assertEquals(listOf("Mar 3, 2021", "2 Seasons"), mewMetaPrimaryParts(facts, "2 Seasons", null))
    }
}
