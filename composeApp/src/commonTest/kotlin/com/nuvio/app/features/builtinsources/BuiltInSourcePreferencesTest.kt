package com.nuvio.app.features.builtinsources

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BuiltInSourcePreferencesTest {
    private class FakeSource(override val id: String, override val enabledByDefault: Boolean = true) : BuiltInSource {
        override val name = id
        override val description = ""
        override val mediaTypes = setOf("movie")
        override val timeoutMs = 1_000L
        override val testRequest = BuiltInSourceRequest(title = "x", type = "movie", year = 2000)
        override suspend fun resolve(request: BuiltInSourceRequest) = emptyList<BuiltInStream>()
    }

    private val a = FakeSource("a")
    private val b = FakeSource("b")
    private val c = FakeSource("c", enabledByDefault = false)

    @Test
    fun newSourcesAreAppendedWithoutReorderingSavedOnes() {
        val prefs = BuiltInSourcePreferences(order = listOf("b", "a"))
        assertEquals(listOf("b", "a", "c"), prefs.ordered(listOf(a, b, c)).map { it.id })
    }

    @Test
    fun removedSourceIdsAreIgnoredWhenOrdering() {
        val prefs = BuiltInSourcePreferences(order = listOf("gone", "b"))
        assertEquals(listOf("b", "a"), prefs.ordered(listOf(a, b)).map { it.id })
    }

    @Test
    fun togglesFallBackToSourceDefault() {
        val prefs = BuiltInSourcePreferences(toggles = mapOf("a" to false))
        assertFalse(prefs.isSourceEnabled(a))
        assertTrue(prefs.isSourceEnabled(b))
        assertFalse(prefs.isSourceEnabled(c))
        assertTrue(prefs.withSourceEnabled("c", true).isSourceEnabled(c))
    }

    @Test
    fun moveSwapsNeighboursAndIgnoresOutOfRange() {
        val sources = listOf(a, b, c)
        val moved = BuiltInSourcePreferences().moved(sources, "c", -1)
        assertEquals(listOf("a", "c", "b"), moved.ordered(sources).map { it.id })
        assertEquals(moved, moved.moved(sources, "a", -1))
        assertEquals(moved, moved.moved(sources, "missing", 1))
    }

    @Test
    fun moveKeepsIdsOfSourcesNoLongerShipped() {
        val prefs = BuiltInSourcePreferences(order = listOf("old", "a", "b"))
        val moved = prefs.moved(listOf(a, b), "b", -1)
        assertEquals(listOf("b", "a", "old"), moved.order)
    }

    @Test
    fun encodeDecodeRoundTrips() {
        val prefs = BuiltInSourcePreferences(enabled = false, order = listOf("b", "a"), toggles = mapOf("a" to false, "c" to true))
        assertEquals(prefs, BuiltInSourcePreferences.decode(prefs.encode()))
    }

    @Test
    fun brokenPayloadFallsBackToDefaults() {
        assertEquals(BuiltInSourcePreferences(), BuiltInSourcePreferences.decode("{not json"))
        assertEquals(BuiltInSourcePreferences(), BuiltInSourcePreferences.decode(null))
        assertEquals(BuiltInSourcePreferences(), BuiltInSourcePreferences.decode("[1,2]"))
    }
}
