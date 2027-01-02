package com.nuvio.app.features.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class MewStudioLooksTest {
    private val legacyOff = NuvioEnhancedSettingsUiState()
    private val custom = MewStudioSettings(
        effects = MewEffectsStudio(ambientGlow = true),
        ui = MewStudioUiPrefs(pickerAsList = true),
    )

    @Test
    fun saveApplyDeleteRoundTrip() {
        val saved = MewStudioLooks.saveCurrent(custom, legacyOff, id = "a", name = "My look 1", nowMillis = 1L)
        assertEquals(1, saved.presets.size)
        assertEquals("My look 1", saved.presets.single().name)
        assertEquals(MewStudioLooks.captureLegacy(legacyOff), saved.presets.single().legacy)

        val reset = MewStudioPreset.Classic.applyTo(saved)
        assertTrue(reset.isDefaultLook)
        assertEquals(1, reset.presets.size, "presets survive a look reset")

        val restored = MewStudioLooks.apply(reset, reset.presets.single())
        assertEquals(custom.effects, restored.effects)
        assertEquals(reset.ui, restored.ui, "applying a look keeps ui prefs")
        assertEquals("a", MewStudioLooks.appliedSavedLook(restored)?.id)

        assertTrue(MewStudioLooks.delete(restored, "a").presets.isEmpty())
    }

    @Test
    fun saveReplacesSameIdAndCaps() {
        var s = custom
        repeat(MewStudioSettings.MAX_PRESETS + 3) { i ->
            s = MewStudioLooks.saveCurrent(s, null, id = "id$i", name = "n$i", nowMillis = i.toLong())
        }
        assertEquals(MewStudioSettings.MAX_PRESETS, s.presets.size)
        assertEquals("id${MewStudioSettings.MAX_PRESETS + 2}", s.presets.first().id, "newest first")
        val replaced = MewStudioLooks.saveCurrent(s, null, id = s.presets.first().id, name = "renamed", nowMillis = 99L)
        assertEquals(s.presets.size, replaced.presets.size)
        assertEquals("renamed", replaced.presets.first().name)
    }

    @Test
    fun globalResetSnapshotsThenRestoresDefaultLook() {
        val reset = MewStudioLooks.resetAll(custom, legacyOff, snapshotId = "s1", snapshotName = "Before reset 1", nowMillis = 5L)
        assertTrue(reset.isDefaultLook)
        assertEquals(custom.ui, reset.ui, "ui prefs survive reset")
        assertEquals("Before reset 1", reset.snapshots.single().name)
        assertEquals(custom.effects, MewStudioLooks.apply(reset, reset.snapshots.single()).effects)
    }

    @Test
    fun resetOfDefaultLookTakesNoSnapshotAndSnapshotsAreCapped() {
        val clean = MewStudioSettings()
        assertSame(clean, MewStudioLooks.snapshot(clean, legacyOff, "x", "x", 1L))
        var s = custom
        repeat(MewStudioSettings.MAX_SNAPSHOTS + 2) { i ->
            s = MewStudioLooks.snapshot(s, legacyOff, "s$i", "s$i", i.toLong())
        }
        assertEquals(MewStudioSettings.MAX_SNAPSHOTS, s.snapshots.size)
    }

    @Test
    fun appliedPresetRecognisesDefault() {
        assertEquals(MewStudioPreset.Classic, MewStudioLooks.appliedPreset(MewStudioSettings(), legacyOff))
        assertNull(MewStudioLooks.appliedPreset(custom, legacyOff))
        val premiere = MewStudioPreset.Premiere.applyTo(MewStudioSettings())
        assertEquals(MewStudioPreset.Premiere, MewStudioLooks.appliedPreset(premiere, legacyOff))
    }

    @Test
    fun unifiedHubMigrationKeepsLivePreviewOffAndRunsOnce() {
        val off = legacyOff.copy(livePreviewEnabled = false)
        val migrated = MewStudioMigrations.migrate(MewStudioSettings(), off)
        assertEquals(MewPreviewSize.Collapsed, migrated.ui.previewSize)
        assertEquals(MewStudioMigrations.CURRENT, migrated.ui.migrationLevel)
        assertTrue(!MewStudioMigrations.needsMigration(migrated))

        // Second run is a no-op even if the user expanded the preview afterwards.
        val expanded = migrated.copy(ui = migrated.ui.copy(previewSize = MewPreviewSize.Large))
        assertEquals(expanded, MewStudioMigrations.migrate(expanded, off))

        // Live preview on: size untouched, look untouched, level persisted through the codec.
        val kept = MewStudioMigrations.migrate(custom, legacyOff)
        assertEquals(custom.ui.previewSize, kept.ui.previewSize)
        assertEquals(custom.effects, kept.effects)
        assertEquals(kept, MewStudioCodec.decode(MewStudioCodec.encode(kept)))
    }
}
