package com.nuvio.app.features.settings

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.json.JsonObject
import org.jetbrains.compose.resources.StringResource

/**
 * Contract for one Mew Studio category page (OPTION_MATRIX G-10). Surface agents implement this as an
 * `internal object` in their own `features/<area>/mew/studio/ (one file per page)` and add one line to
 * [MewStudioSurfacePages.pages]. Foundation renders the page chrome (pinned preview, hold-to-compare, split,
 * reset + Undo, advanced toggle, search highlight) around [Content].
 */
internal interface MewStudioCategoryPage {
    /** Settings route of this page (a `SettingsPage.Mew*` entry). */
    val page: SettingsPage
    val titleRes: StringResource
    /** One outcome sentence for hub tiles and search. */
    val descriptionRes: StringResource
    val icon: ImageVector
    val group: MewStudioCategoryGroup get() = MewStudioCategoryGroup.Look

    /** Blob keys this page owns (see [MewStudioSettings.LookKeys]); drives Changed dots and "Reset this page". */
    val lookKeys: List<String>

    /** Registry entries for search, hub counts and backup labels. Ids are OPTION_MATRIX QA ids. */
    val options: List<MewStudioOption>

    /** Whether the page shows the pinned live preview. */
    val hasPreview: Boolean get() = true

    /**
     * Width / height of this page's preview frame (e.g. 9f / 16f for a full phone screen, 360f / 420f for a
     * row strip). The pinned preview, compare frames and hub thumbnails keep this ratio. Null = fill the stage.
     */
    val previewAspect: Float?
        get() = when (page) {
            // Full-screen surfaces render a portrait phone: a matching frame avoids pillarbox bars.
            SettingsPage.MewHero, SettingsPage.MewDetails -> 9f / 16f
            else -> null
        }

    /** Tile geometry for value thumbnails of this page's knobs ([MewEnumKnob] with a `preview`). */
    val knobTileShape: com.nuvio.app.core.ui.MewPickerTileShape get() = com.nuvio.app.core.ui.MewPickerTileShape.PortraitMini

    /** Outcome summary, e.g. "Poster art · Tall". Return null when everything is Classic. */
    @Composable
    fun summary(resolved: MewStudioResolved): String?

    /**
     * Live preview of this category. [resolved] may be the compare (Classic) variant. Render real loaded
     * content or skeleton silhouettes only (no mock data); never autoplay video or sound.
     */
    @Composable
    fun Preview(resolved: MewStudioResolved, modifier: Modifier)

    /** Style picker + knobs. Read/write through [scope]. */
    @Composable
    fun Content(scope: MewStudioPageScope)

    /**
     * Legacy-field reset for "Reset this page" (IA §7.3): return the legacy write-back to run, or null.
     * Example: Home hero resets `originalNuvioHeroBannerEnabled` etc. through the legacy repository.
     */
    fun resetLegacy(): (() -> Unit)? = null

    /** Extra lazy content after [Content] (e.g. an existing `nuvioEnhancedSettingsContent` section). */
    fun LazyListScope.extraContent(isTablet: Boolean, onPageChange: (SettingsPage) -> Unit) = Unit
}

internal enum class MewStudioCategoryGroup { Look, Global }

/**
 * Registry entry (IA §3 "Search"). [isChanged] is evaluated against the stored settings; the default checks
 * nothing, so pages should provide it for every knob that has a Classic value.
 */
@Immutable
internal data class MewStudioOption(
    val id: String,
    val titleRes: StringResource,
    val descriptionRes: StringResource? = null,
    /** Extra search words ("banner, carousel"), localized, comma separated. */
    val keywordsRes: StringResource? = null,
    val advanced: Boolean = false,
    val isChanged: (MewStudioSettings) -> Boolean = { false },
)

/** State handed to [MewStudioCategoryPage.Content]. */
@Stable
internal class MewStudioPageScope(
    val category: MewStudioCategoryPage,
    val isTablet: Boolean,
    val resolved: MewStudioResolved,
    val showAdvanced: Boolean,
    val pickerAsList: Boolean,
    /** Option id the user landed on from search (scroll + highlight), or null. */
    val highlightedOptionId: String?,
    val onPageChange: (SettingsPage) -> Unit,
) {
    val stored: MewStudioSettings get() = resolved.stored
    val legacy: NuvioEnhancedSettingsUiState get() = resolved.legacy

    fun update(transform: (MewStudioSettings) -> MewStudioSettings) = MewStudioSettingsRepository.update(transform)

    fun adjustmentFor(optionId: String): MewStudioAdjustment? = resolved.adjustmentFor(optionId)

    fun isHighlighted(optionId: String): Boolean = highlightedOptionId == optionId
}

/** Pure helpers for page-level Changed / Reset (work for any section, including surface-owned ones). */
internal object MewStudioLookOps {
    /** Keys among [keys] whose section differs from its default. */
    fun changedKeys(settings: MewStudioSettings, keys: List<String>): List<String> {
        val look = MewStudioCodec.encodeLook(settings)
        return keys.filter { key -> (look[key] as? JsonObject)?.isNotEmpty() == true }
    }

    fun isChanged(settings: MewStudioSettings, keys: List<String>): Boolean = changedKeys(settings, keys).isNotEmpty()

    /** [settings] with the sections in [keys] reset to default; everything else kept. */
    fun reset(settings: MewStudioSettings, keys: List<String>): MewStudioSettings {
        if (keys.isEmpty()) return settings
        val full = MewStudioCodec.encodeToObject(settings)
        return MewStudioCodec.decodeObject(JsonObject(full.filterKeys { it !in keys }))
    }

    fun changedCount(settings: MewStudioSettings): Int = changedKeys(settings, MewStudioSettings.LookKeys).size
}

/**
 * B1 gating: an option is shown (page row, search, hub counts) only once its consumer exists.
 * Foundation lists the ids it consumes itself; areas list theirs in their registries.
 */
internal object MewStudioAvailability {
    /** Ids consumed by foundation code (Theme hook, settings pages). */
    val foundationConsumed: Set<String> = setOf(
        "CF-06", // resolver: comfort.followDeviceMotion feeds the effective motion level
        "G-11", // MewStudioPresets
    )

    fun isAvailable(optionId: String): Boolean =
        optionId in foundationConsumed ||
            optionId in com.nuvio.app.features.home.MewHomeStudioRegistry.consumedOptions ||
            optionId in com.nuvio.app.features.details.MewDetailsStudioRegistry.consumedOptions

    fun visibleOptions(page: MewStudioCategoryPage): List<MewStudioOption> = page.options.filter { isAvailable(it.id) }

    fun isPageAvailable(page: MewStudioCategoryPage): Boolean = page.options.any { isAvailable(it.id) }
}
