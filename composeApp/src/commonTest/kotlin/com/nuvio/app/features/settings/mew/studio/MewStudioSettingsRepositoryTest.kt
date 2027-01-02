package com.nuvio.app.features.settings

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MewStudioSettingsRepositoryTest {
    private class FakeStorage : MewStudioStorage {
        val saved = mutableMapOf<Int, String>()
        override fun load(profileId: Int): String? = saved[profileId]
        override fun save(profileId: Int, payload: String) {
            saved[profileId] = payload
        }
    }

    private val storage = FakeStorage()
    private var previous: MewStudioStorage? = null

    @BeforeTest
    fun setUp() {
        previous = MewStudioSettingsRepository.storage
        MewStudioSettingsRepository.storage = storage
        MewStudioSettingsRepository.resetForTests()
    }

    @AfterTest
    fun tearDown() {
        MewStudioSettingsRepository.resetForTests()
        previous?.let { MewStudioSettingsRepository.storage = it }
    }

    @Test
    fun updatePersistsAfterFlushAndReloads() {
        MewStudioSettingsRepository.update { it.copy(type = it.type.copy(density = MewDensity.Spacious)) }
        assertEquals(MewDensity.Spacious, MewStudioSettingsRepository.uiState.value.type.density)
        MewStudioSettingsRepository.flush()
        assertEquals(1, storage.saved.size)
        MewStudioSettingsRepository.resetForTests()
        MewStudioSettingsRepository.ensureLoaded()
        assertEquals(MewDensity.Spacious, MewStudioSettingsRepository.uiState.value.type.density)
    }

    @Test
    fun importBlankResetsToDefaultsAndWrites() {
        MewStudioSettingsRepository.update { it.copy(effects = it.effects.copy(ambientGlow = true)) }
        MewStudioSettingsRepository.importPayload(null)
        assertEquals(MewStudioSettings(), MewStudioSettingsRepository.uiState.value)
        assertEquals("{}", storage.saved.values.single())
    }

    @Test
    fun resetLookKeepsUiPrefs() {
        MewStudioSettingsRepository.update {
            it.copy(effects = it.effects.copy(ambientGlow = true), ui = it.ui.copy(showAdvanced = true))
        }
        MewStudioSettingsRepository.resetLook()
        val state = MewStudioSettingsRepository.uiState.value
        assertTrue(state.isDefaultLook)
        assertTrue(state.ui.showAdvanced)
    }

    @Test
    fun noOpUpdateDoesNotWrite() {
        MewStudioSettingsRepository.update { it }
        MewStudioSettingsRepository.flush()
        assertTrue(storage.saved.isEmpty())
    }
}
