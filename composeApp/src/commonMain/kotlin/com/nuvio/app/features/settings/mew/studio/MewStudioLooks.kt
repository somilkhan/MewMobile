package com.nuvio.app.features.settings

import io.ktor.util.date.GMTDate

// Saved looks, snapshots, global reset and one-shot migrations for the unified Mew Studio entry.
// Everything here is pure over MewStudioSettings / NuvioEnhancedSettingsUiState so it is unit-tested;
// the `mew…` functions at the bottom are the thin side-effecting wrappers the UI calls.

internal object MewStudioLooks {
    /** Look-related legacy fields worth carrying with a saved look (IA §7.3). */
    fun captureLegacy(legacy: NuvioEnhancedSettingsUiState): MewLegacyLook = MewLegacyLook(
        originalBanner = legacy.originalNuvioHeroBannerEnabled,
        posterArtHero = legacy.posterArtHeroEnabled,
        showcaseHero = legacy.streamingShowcaseHeroEnabled,
        heroDisplayMode = legacy.heroDisplayMode.name,
        cinematicDetailHeader = legacy.cinematicDetailHeaderEnabled,
    )

    fun savedLook(
        settings: MewStudioSettings,
        legacy: NuvioEnhancedSettingsUiState?,
        id: String,
        name: String,
        nowMillis: Long,
    ): MewStudioSavedLook = MewStudioSavedLook(
        id = id,
        name = name,
        createdAtMillis = nowMillis,
        look = MewStudioCodec.encodeLook(settings),
        legacy = legacy?.let(::captureLegacy),
    )

    /** Adds the current look as a user preset (newest first, capped, same id replaced). */
    fun saveCurrent(
        settings: MewStudioSettings,
        legacy: NuvioEnhancedSettingsUiState?,
        id: String,
        name: String,
        nowMillis: Long,
    ): MewStudioSettings {
        val look = savedLook(settings, legacy, id, name, nowMillis)
        return settings.copy(
            presets = (listOf(look) + settings.presets.filter { it.id != id }).take(MewStudioSettings.MAX_PRESETS),
        )
    }

    fun delete(settings: MewStudioSettings, id: String): MewStudioSettings =
        settings.copy(presets = settings.presets.filter { it.id != id }, snapshots = settings.snapshots.filter { it.id != id })

    /** [settings] with [saved]'s look applied (ui prefs, saved looks and snapshots kept). */
    fun apply(settings: MewStudioSettings, saved: MewStudioSavedLook): MewStudioSettings =
        MewStudioCodec.applyLook(settings, saved.look)

    /** Records a snapshot of the current look (newest first, at most MAX_SNAPSHOTS). */
    fun snapshot(
        settings: MewStudioSettings,
        legacy: NuvioEnhancedSettingsUiState?,
        id: String,
        name: String,
        nowMillis: Long,
    ): MewStudioSettings {
        if (settings.isDefaultLook && legacy?.let(::legacyIsDefault) != false) return settings
        val look = savedLook(settings, legacy, id, name, nowMillis)
        return settings.copy(
            snapshots = (listOf(look) + settings.snapshots.filter { it.id != id }).take(MewStudioSettings.MAX_SNAPSHOTS),
        )
    }

    /**
     * Global reset to the default MewMobile look: snapshot first, then every look section back to default.
     * ui prefs, user presets and snapshots survive; features, sources and upstream settings are not touched.
     */
    fun resetAll(
        settings: MewStudioSettings,
        legacy: NuvioEnhancedSettingsUiState?,
        snapshotId: String,
        snapshotName: String,
        nowMillis: Long,
    ): MewStudioSettings = snapshot(settings, legacy, snapshotId, snapshotName, nowMillis).withoutLook()

    /** Next free number for "My look N". */
    fun nextUserLookNumber(settings: MewStudioSettings): Int = settings.presets.size + 1

    /** True when the legacy hero/details look switches are at their defaults. */
    fun legacyIsDefault(legacy: NuvioEnhancedSettingsUiState): Boolean =
        !legacy.originalNuvioHeroBannerEnabled && !legacy.posterArtHeroEnabled &&
            !legacy.streamingShowcaseHeroEnabled && !legacy.cinematicDetailHeaderEnabled

    /** Look areas (blob keys) that differ from default; drives "N areas changed". */
    fun changedAreas(settings: MewStudioSettings): List<String> =
        MewStudioLookOps.changedKeys(settings, MewStudioSettings.LookKeys)

    /** Built-in preset matching the current look, if any (Default included). */
    fun appliedPreset(settings: MewStudioSettings, legacy: NuvioEnhancedSettingsUiState): MewStudioPreset? =
        MewStudioPreset.entries.firstOrNull { it.isApplied(settings, legacy) }

    /** User look whose sections equal the current look, if any. */
    fun appliedSavedLook(settings: MewStudioSettings): MewStudioSavedLook? {
        val current = MewStudioCodec.encodeLook(settings)
        return settings.presets.firstOrNull { MewStudioCodec.encodeLook(apply(settings, it)) == current }
    }
}

/**
 * One-shot migrations run when the Studio blob loads (level stored in `ui.migrationLevel`).
 *
 * Level 1 (unified entry): "Mew Enhanced" and the separate Studio group became one Mew Studio hub, and the
 * legacy live-preview switch now drives the same pinned preview. A user who had turned live preview off
 * keeps it off: the Studio preview starts collapsed. Nothing else changes storage, so no value is lost.
 */
internal object MewStudioMigrations {
    const val UNIFIED_HUB: Int = 1

    /**
     * Level 2 (design review cycle 1): removed styles are rewritten to their successor so the stored look
     * says what the screen shows: hero Feature card (`split_spotlight`) → 3D carousel, details Color field →
     * Poster split (which now owns the colour field as its no-backdrop band), nav Docked bar / Minimal
     * underline → Expanding label. Reading old ids keeps working through `canonical()` either way.
     */
    const val REVIEW_CYCLE_1: Int = 2

    /**
     * Level 3 (design review cycle 2): card Caption overlay and Glass (`caption_overlay`, `ambient`) are
     * rewritten to Art only, matching [com.nuvio.app.features.settings.canonical].
     */
    const val REVIEW_CYCLE_2: Int = 3
    const val CURRENT: Int = REVIEW_CYCLE_2

    fun migrate(settings: MewStudioSettings, legacy: NuvioEnhancedSettingsUiState): MewStudioSettings {
        var next = settings
        if (next.ui.migrationLevel < UNIFIED_HUB) {
            val size = if (!legacy.livePreviewEnabled) MewPreviewSize.Collapsed else next.ui.previewSize
            next = next.copy(ui = next.ui.copy(previewSize = size, migrationLevel = UNIFIED_HUB))
        }
        if (next.ui.migrationLevel < REVIEW_CYCLE_1) {
            next = migrateReviewCycle1(next).let { it.copy(ui = it.ui.copy(migrationLevel = REVIEW_CYCLE_1)) }
        }
        if (next.ui.migrationLevel < REVIEW_CYCLE_2) {
            next = migrateReviewCycle2(next).let { it.copy(ui = it.ui.copy(migrationLevel = REVIEW_CYCLE_2)) }
        }
        return next
    }

    fun needsMigration(settings: MewStudioSettings): Boolean = settings.ui.migrationLevel < CURRENT

    fun migrateReviewCycle1(settings: MewStudioSettings): MewStudioSettings {
        var next = settings
        if (next.hero.style == MewHeroStyle.SplitSpotlight) {
            next = next.copy(hero = next.hero.copy(style = MewHeroStyle.PeekCarousel))
        }
        if (next.details.hero == MewDetailsHeroStyle.ColorField) {
            next = next.copy(details = next.details.copy(hero = MewDetailsHeroStyle.PosterSplit))
        }
        if (next.nav.style == MewNavStyle.MinimalUnderline) {
            next = next.copy(nav = next.nav.copy(style = MewNavStyle.ExpandingLabel))
        }
        return next
    }

    fun migrateReviewCycle2(settings: MewStudioSettings): MewStudioSettings {
        val cards = settings.cards.style
        if (cards != MewCardStyle.CaptionOverlay && cards != MewCardStyle.Ambient) return settings
        return settings.copy(cards = settings.cards.copy(style = MewCardStyle.ArtOnly))
    }
}

private fun mewNowMillis(): Long = runCatching { GMTDate().timestamp }.getOrDefault(0L)

private fun mewLookId(prefix: String, nowMillis: Long): String = "$prefix-$nowMillis"

/** Runs pending migrations once per load (idempotent; called from the hub and Studio pages). */
internal fun mewRunStudioMigrations() {
    MewStudioSettingsRepository.ensureLoaded()
    if (!MewStudioMigrations.needsMigration(MewStudioSettingsRepository.uiState.value)) return
    NuvioEnhancedSettingsRepository.ensureLoaded()
    val legacy = NuvioEnhancedSettingsRepository.uiState.value
    MewStudioSettingsRepository.update { MewStudioMigrations.migrate(it, legacy) }
}

/** Live preview master switch (Interface page): also expands / collapses the Studio pinned preview. */
internal fun mewSetLivePreviewEnabled(enabled: Boolean) {
    NuvioEnhancedSettingsRepository.setLivePreviewEnabled(enabled)
    MewStudioSettingsRepository.update { settings ->
        val size = when {
            !enabled -> MewPreviewSize.Collapsed
            settings.ui.previewSize == MewPreviewSize.Collapsed -> MewPreviewSize.Compact
            else -> settings.ui.previewSize
        }
        settings.copy(ui = settings.ui.copy(previewSize = size))
    }
}

/** Saves the current look as a user preset named [name]; Undo removes it again. */
internal fun mewSaveCurrentLook(name: String, message: String) {
    MewStudioSettingsRepository.ensureLoaded()
    NuvioEnhancedSettingsRepository.ensureLoaded()
    val previous = MewStudioSettingsRepository.uiState.value
    val now = mewNowMillis()
    val legacy = NuvioEnhancedSettingsRepository.uiState.value
    MewStudioSettingsRepository.update { MewStudioLooks.saveCurrent(it, legacy, mewLookId("look", now), name, now) }
    MewStudioUndo.offer(message, previous, null)
}

/** Applies a saved look (user preset or snapshot) incl. its legacy hero fields, with Undo. */
internal fun mewApplySavedLook(saved: MewStudioSavedLook, undoMessage: String) {
    MewStudioSettingsRepository.ensureLoaded()
    val previous = MewStudioSettingsRepository.uiState.value
    val previousLegacy = NuvioEnhancedSettingsRepository.exportPayload()
    MewStudioSettingsRepository.update { MewStudioLooks.apply(it, saved) }
    saved.legacy?.let { legacy ->
        val repo = NuvioEnhancedSettingsRepository
        legacy.originalBanner?.let(repo::setOriginalNuvioHeroBannerEnabled)
        legacy.posterArtHero?.let(repo::setPosterArtHeroEnabled)
        legacy.showcaseHero?.let(repo::setStreamingShowcaseHeroEnabled)
        legacy.heroDisplayMode
            ?.let { mode -> NuvioHeroDisplayMode.entries.firstOrNull { it.name == mode } }
            ?.let(repo::setHeroDisplayMode)
        legacy.cinematicDetailHeader?.let(repo::setCinematicDetailHeaderEnabled)
    }
    MewStudioUndo.offer(undoMessage, previous, previousLegacy)
}

internal fun mewDeleteSavedLook(id: String) {
    MewStudioSettingsRepository.update { MewStudioLooks.delete(it, id) }
}

/** Applies a built-in preset with Undo. */
internal fun mewApplyStudioPresetWithUndo(preset: MewStudioPreset, undoMessage: String) {
    MewStudioSettingsRepository.ensureLoaded()
    val previous = MewStudioSettingsRepository.uiState.value
    val previousLegacy = NuvioEnhancedSettingsRepository.exportPayload()
    mewApplyStudioPreset(preset)
    MewStudioUndo.offer(undoMessage, previous, previousLegacy)
}

/** Global reset to the default MewMobile look (snapshot + Undo). */
internal fun mewResetStudioLook(snapshotNameFor: (Int) -> String, undoMessage: String) {
    MewStudioSettingsRepository.ensureLoaded()
    val previous = MewStudioSettingsRepository.uiState.value
    val previousLegacy = NuvioEnhancedSettingsRepository.exportPayload()
    val legacy = NuvioEnhancedSettingsRepository.uiState.value
    val now = mewNowMillis()
    val name = snapshotNameFor(previous.snapshots.size + 1)
    MewStudioSettingsRepository.update { MewStudioLooks.resetAll(it, legacy, mewLookId("snap", now), name, now) }
    mewApplyStudioPreset(MewStudioPreset.Classic)
    MewStudioUndo.offer(undoMessage, previous, previousLegacy)
}
