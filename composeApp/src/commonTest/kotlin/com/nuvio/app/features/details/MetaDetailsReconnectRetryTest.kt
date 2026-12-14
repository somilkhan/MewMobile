package com.nuvio.app.features.details

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Reconnect auto-retry must retry network failures only: a provider failure is
 * terminal until the user taps Retry (or reopens the item).
 */
class MetaDetailsReconnectRetryTest {
    private val type = "movie"
    private val id = "tt0133093"

    private fun state(
        isLoading: Boolean = false,
        meta: MetaDetails? = null,
        errorMessage: String? = null,
        isSpecificErrorMessage: Boolean = false,
        isProviderErrorMessage: Boolean = false,
    ) = MetaDetailsUiState(
        requestKey = "$type:$id",
        isLoading = isLoading,
        meta = meta,
        errorMessage = errorMessage,
        isSpecificErrorMessage = isSpecificErrorMessage,
        isProviderErrorMessage = isProviderErrorMessage,
    )

    @Test
    fun `network failure is retried on reconnect`() {
        assertTrue(state(errorMessage = "check connection").shouldRetryOnReconnect(type, id))
    }

    @Test
    fun `cloudstream failure with blank message is not retried on reconnect`() {
        // specificMessage null -> isSpecificErrorMessage false, but it is still a provider failure.
        assertFalse(
            state(
                errorMessage = "CloudStream detail could not be loaded",
                isSpecificErrorMessage = false,
                isProviderErrorMessage = true,
            ).shouldRetryOnReconnect(type, id),
        )
    }

    @Test
    fun `cloudstream failure with specific message is not retried on reconnect`() {
        assertFalse(
            state(
                errorMessage = "Provider error",
                isSpecificErrorMessage = true,
                isProviderErrorMessage = true,
            ).shouldRetryOnReconnect(type, id),
        )
    }

    @Test
    fun `native provider failure is not retried on reconnect`() {
        assertFalse(
            state(
                errorMessage = "Failed to load details from all addons",
                isProviderErrorMessage = true,
            ).shouldRetryOnReconnect(type, id),
        )
    }

    @Test
    fun `in flight load is not restarted`() {
        assertFalse(state(isLoading = true).shouldRetryOnReconnect(type, id))
    }

    @Test
    fun `loaded meta for the request is not reloaded`() {
        val meta = MetaDetails(id = id, type = type, name = "The Matrix")
        assertFalse(state(meta = meta).shouldRetryOnReconnect(type, id))
    }
}
