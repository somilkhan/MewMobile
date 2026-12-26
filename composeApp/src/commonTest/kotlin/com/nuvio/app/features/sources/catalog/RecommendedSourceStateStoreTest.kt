package com.nuvio.app.features.sources.catalog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RecommendedSourceStateStoreTest {

    @Test
    fun `missing state means recommendation is shown`() {
        val storage = InMemoryRecommendedSourceStateStorage()
        val store = RecommendedSourceStateStore(storage)

        val state = store.getState()

        assertTrue(state.dismissedDefaultIds.isEmpty())
        assertFalse(store.isDismissed("mew-default-stremio-addon-placeholder"))
    }

    @Test
    fun `dismiss persists only dismissed default ids`() {
        val storage = InMemoryRecommendedSourceStateStorage()
        val store = RecommendedSourceStateStore(storage)

        store.dismiss("mew-default-stremio-addon-placeholder")
        store.dismiss("mew-default-nuvio-plugin-repo-placeholder")

        val reloaded = RecommendedSourceStateStore(storage).getState()
        assertEquals(
            setOf(
                "mew-default-stremio-addon-placeholder",
                "mew-default-nuvio-plugin-repo-placeholder",
            ),
            reloaded.dismissedDefaultIds,
        )
    }

    @Test
    fun `dismiss is idempotent and trims ids`() {
        val storage = InMemoryRecommendedSourceStateStorage()
        val store = RecommendedSourceStateStore(storage)

        store.dismiss("  addon-1  ")
        store.dismiss("addon-1")
        store.dismiss("")

        val state = store.getState()
        assertEquals(setOf("addon-1"), state.dismissedDefaultIds)
    }

    @Test
    fun `restore removes dismissal and keeps others`() {
        val storage = InMemoryRecommendedSourceStateStorage()
        val store = RecommendedSourceStateStore(storage)

        store.dismiss("addon-1")
        store.dismiss("addon-2")
        store.restore("addon-1")

        val reloaded = RecommendedSourceStateStore(storage).getState()
        assertEquals(setOf("addon-2"), reloaded.dismissedDefaultIds)
        assertFalse(store.isDismissed("addon-1"))
        assertTrue(store.isDismissed("addon-2"))
    }

    @Test
    fun `clear removes only local dismissal state`() {
        val storage = InMemoryRecommendedSourceStateStorage()
        val store = RecommendedSourceStateStore(storage)

        store.dismiss("addon-1")
        store.clear()

        val reloaded = RecommendedSourceStateStore(storage).getState()
        assertTrue(reloaded.dismissedDefaultIds.isEmpty())
    }

    @Test
    fun `corrupt payload falls back to shown state`() {
        val storage = InMemoryRecommendedSourceStateStorage()
        storage.save("{not-json")
        val store = RecommendedSourceStateStore(storage)

        val state = store.getState()

        assertTrue(state.dismissedDefaultIds.isEmpty())
        assertFalse(store.isDismissed("addon-1"))
    }
}
