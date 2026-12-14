package com.nuvio.app.core.auth

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthModelsTest {
    @Test
    fun `authenticated state exposes user identity and anonymous flag`() {
        assertFalse(AuthState.Loading.isLoggedIn)
        assertFalse(AuthState.Unauthenticated.isLoggedIn)

        val anon = AuthState.Authenticated(
            userId = "anonymous-user",
            email = null,
            isAnonymous = true,
        )
        assertTrue(anon.isLoggedIn)
        assertTrue(anon.isAnonymous)

        val user = AuthState.Authenticated(
            userId = "validated-user",
            email = "user@example.com",
            isAnonymous = false,
        )
        assertTrue(user.isLoggedIn)
        assertFalse(user.isAnonymous)
        assertEquals("validated-user", user.userId)
    }
}
