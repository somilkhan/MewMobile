package com.nuvio.app.features.profiles

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfilePayloadTest {
    @Test
    fun `edited profile payload preserves background and primary plugin choice`() {
        val payload = NuvioProfile(
            profileIndex = 2,
            name = "Secondary",
            profileBackgroundUrl = "https://example.com/background.jpg",
            usesPrimaryAddons = false,
            usesPrimaryPlugins = true,
        ).toProfilePushPayload().copy(name = "Edited")

        assertEquals("Edited", payload.name)
        assertEquals("https://example.com/background.jpg", payload.profileBackgroundUrl)
        assertTrue(payload.usesPrimaryPlugins)
    }

    @Test
    fun `upstream payload keeps plugin choice without sending enhanced background`() {
        val payload = ProfilePushPayload(
            profileIndex = 2,
            name = "Secondary",
            avatarColorHex = "#123456",
            usesPrimaryPlugins = true,
            profileBackgroundUrl = "https://example.com/background.jpg",
        ).toUpstreamProfilePushPayload()

        val encoded = Json.encodeToString(payload)

        assertTrue(encoded.contains("\"uses_primary_plugins\":true"))
        assertFalse(encoded.contains("background_url"))
    }

    @Test
    fun `background merge preserves local values and honors explicit clear`() {
        val remote = listOf(NuvioProfile(profileIndex = 2))
        val localBackgrounds = mapOf(2 to "https://example.com/background.jpg")

        val preserved = mergeProfileBackgrounds(remote, localBackgrounds)
        val cleared = mergeProfileBackgrounds(
            remoteProfiles = remote,
            localBackgrounds = localBackgrounds,
            backgroundOverrides = mapOf(2 to null),
        )

        assertEquals("https://example.com/background.jpg", preserved.single().profileBackgroundUrl)
        assertNull(cleared.single().profileBackgroundUrl)
    }

    @Test
    fun `background merge keeps valid local value over stale or invalid remote value`() {
        val localBackground = "https://example.com/current-background.jpg"
        val localBackgrounds = mapOf(2 to localBackground)

        val staleRemote = mergeProfileBackgrounds(
            remoteProfiles = listOf(
                NuvioProfile(profileIndex = 2, profileBackgroundUrl = "https://example.com/old-background.jpg"),
            ),
            localBackgrounds = localBackgrounds,
        )
        val invalidRemote = mergeProfileBackgrounds(
            remoteProfiles = listOf(NuvioProfile(profileIndex = 2, profileBackgroundUrl = "invalid background")),
            localBackgrounds = localBackgrounds,
        )

        assertEquals(localBackground, staleRemote.single().profileBackgroundUrl)
        assertEquals(localBackground, invalidRemote.single().profileBackgroundUrl)
    }

    @Test
    fun `predefined background round trips locally without becoming an image URL`() {
        val stored = ProfileBackgroundPreset.ARCTIC_BLUE.storedValue
        val profile = NuvioProfile(profileIndex = 2, profileBackgroundUrl = stored)

        assertEquals(stored, normalizedProfileBackgroundUrl(stored))
        assertEquals(ProfileBackgroundPreset.ARCTIC_BLUE, profileBackgroundPreset(profile))
        assertNull(profileBackgroundImageUrl(profile))
        assertFalse(Json.encodeToString(profile.toProfilePushPayload().toUpstreamProfilePushPayload()).contains("background_url"))
    }
}
