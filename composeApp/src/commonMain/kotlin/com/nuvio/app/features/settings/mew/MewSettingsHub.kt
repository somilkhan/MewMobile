package com.nuvio.app.features.settings

// Mew settings hub.
//
// Settings > Mew used to be one very long page with a category chip bar whose filters
// overlapped. It is now a hub: one navigation row per area, each opening its own sub-page.
// The rows reuse the existing NuvioEnhancedSettingsPage blocks, gated by MewSettingsSection,
// so no setting moved storage or changed behaviour.
//
// Direction A ("Structured list with state summaries"): the hub is a pure MewHubModel over
// the settings state, emitted as one keyed lazy item per group, and every row carries a
// short summary of what is currently on instead of static marketing copy.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.core.diagnostics.CrashDiagnostics
import com.nuvio.app.core.ui.NuvioActionLabel
import com.nuvio.app.core.ui.nuvio
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

internal const val MewTelegramUrl = "https://t.me/MewRelease"
private const val MewGithubUrl = "https://github.com/somilkhan/MewMobile"
private const val MewDonateUrl = "https://www.thankyouverymuch.co/zehen"
private const val MewUpiUrl = "upi://pay?pa=sahilrain1001@ybl&pn=Zen&cu=INR"

internal enum class MewSettingsSection(
    val page: SettingsPage,
    val descriptionRes: StringResource?,
    /** Features whose "New" highlight lives on this sub-page; drives the hub badge. */
    val features: Set<NuvioEnhancedFeature>,
    /** Mew-local icon: SettingsPage.icon stays the generic Tune for every Mew page. */
    val icon: ImageVector,
) {
    Hub(
        SettingsPage.NuvioEnhanced,
        Res.string.settings_nuvio_enhanced_description,
        emptySet(),
        Icons.Rounded.Tune,
    ),
    Home(
        SettingsPage.MewHome,
        Res.string.mew_settings_page_home_desc,
        setOf(
            NuvioEnhancedFeature.HomeExperienceControls,
            NuvioEnhancedFeature.SmartResume2,
            NuvioEnhancedFeature.SmartShelfComposer,
            NuvioEnhancedFeature.ReleaseRadarDigest,
            NuvioEnhancedFeature.ReleaseRadarFilters,
            NuvioEnhancedFeature.QuietHomeMode,
            NuvioEnhancedFeature.LibraryHealth,
        ),
        Icons.Rounded.AutoAwesome,
    ),
    Hero(
        SettingsPage.MewHero,
        Res.string.mew_settings_page_hero_desc,
        setOf(NuvioEnhancedFeature.HeroControlsV2, NuvioEnhancedFeature.HeroExperienceControls),
        Icons.Rounded.Movie,
    ),
    Details(
        SettingsPage.MewDetails,
        Res.string.mew_settings_page_details_desc,
        setOf(NuvioEnhancedFeature.CinematicDetailHeader, NuvioEnhancedFeature.NuvioRead),
        Icons.Rounded.Tv,
    ),
    Player(
        SettingsPage.MewPlayer,
        Res.string.mew_settings_page_player_desc,
        setOf(
            NuvioEnhancedFeature.SubtitleSyncMenu,
            NuvioEnhancedFeature.SubtitleSelectorStyle,
            NuvioEnhancedFeature.AudioSelectorStyle,
            NuvioEnhancedFeature.PersistentEpisodeShuffle,
            NuvioEnhancedFeature.PlayerStatusOverlay,
            NuvioEnhancedFeature.BackgroundStreamPrefetch,
        ),
        Icons.Rounded.PlayArrow,
    ),
    App(
        SettingsPage.MewApp,
        Res.string.mew_settings_page_app_desc,
        setOf(NuvioEnhancedFeature.StatusBarVisibility, NuvioEnhancedFeature.FeatureHighlights),
        Icons.Rounded.Tune,
    ),
    Downloads(
        SettingsPage.MewDownloads,
        Res.string.mew_settings_page_downloads_desc,
        emptySet(),
        Icons.Rounded.Download,
    ),
    Backup(
        SettingsPage.MewBackup,
        Res.string.mew_settings_page_backup_desc,
        setOf(NuvioEnhancedFeature.BackupImport),
        Icons.Rounded.Restore,
    ),
    Diagnostics(
        SettingsPage.MewDiagnostics,
        Res.string.mew_settings_page_diagnostics_desc,
        emptySet(),
        Icons.Rounded.ContentCopy,
    );

    val supportsLivePreview: Boolean
        get() = this == Home || this == Hero || this == Details || this == Player || this == App

    val isAvailable: Boolean
        get() = this != Diagnostics || CrashDiagnostics.reportsSupported

    companion object {
        fun forPage(page: SettingsPage): MewSettingsSection? = entries.firstOrNull { it.page == page }
    }
}

/** One localized summary line: a string resource plus its format arguments. */
internal data class MewHubSummary(
    val textRes: StringResource,
    val args: List<Any> = emptyList(),
)

/**
 * What the hub says about a section right now.
 *
 * Pure over [NuvioEnhancedSettingsUiState] so it can be asserted from host tests; it never
 * reads a repository or a platform API.
 */
internal fun MewSettingsSection.summary(settings: NuvioEnhancedSettingsUiState): MewHubSummary? =
    when (this) {
        MewSettingsSection.Hub -> null
        MewSettingsSection.Home -> when {
            !settings.enhancedHomeFeaturesEnabled -> MewHubSummary(Res.string.mew_hub_summary_home_standard)
            settings.quietHomeModeEnabled -> MewHubSummary(Res.string.mew_hub_summary_home_quiet)
            else -> togglesSummary(
                listOf(
                    settings.nuvioConciergeEnabled,
                    settings.smartResumeEnabled,
                    settings.releaseRadarHomeSignalsEnabled,
                    settings.profileStatsEnabled,
                    settings.smartShelvesEnabled,
                    settings.releaseRadarDigestEnabled,
                    settings.showContinueWatchingReadyBadge,
                    settings.libraryHealthEnabled,
                ),
            )
        }
        MewSettingsSection.Hero -> when {
            settings.originalNuvioHeroBannerEnabled -> MewHubSummary(Res.string.mew_hub_summary_hero_original)
            settings.streamingShowcaseHeroEnabled -> MewHubSummary(Res.string.mew_hub_summary_hero_showcase)
            settings.posterArtHeroEnabled -> MewHubSummary(Res.string.mew_hub_summary_hero_poster)
            else -> togglesSummary(
                listOf(
                    settings.compactHeroMetadata,
                    settings.showHeroRatings,
                    settings.ratingsAboveMetadata,
                    settings.showHeroOverview,
                    settings.showHeroDetailsButton,
                    settings.heroRefreshHapticsEnabled,
                    settings.streamingShowcaseVideoPreviewEnabled,
                ),
            )
        }
        MewSettingsSection.Details -> when {
            settings.nuvioReadEnabled -> MewHubSummary(Res.string.mew_hub_summary_details_reader)
            settings.cinematicDetailHeaderEnabled -> MewHubSummary(Res.string.mew_hub_summary_details_cinematic)
            else -> MewHubSummary(Res.string.mew_hub_summary_details_classic)
        }
        MewSettingsSection.Player -> togglesSummary(
            listOf(
                settings.playerStatusOverlayEnabled,
                settings.nextEpisodeButtonEnabled,
                settings.backgroundStreamPrefetchEnabled,
            ),
        )
        MewSettingsSection.App -> togglesSummary(
            listOf(
                settings.statusBarVisible,
                settings.featureHighlightsEnabled,
                settings.livePreviewEnabled,
            ),
        )
        MewSettingsSection.Downloads -> MewHubSummary(
            if (settings.seasonBatchDownloadEnabled) {
                Res.string.mew_hub_summary_downloads_on
            } else {
                Res.string.mew_hub_summary_downloads_off
            },
        )
        MewSettingsSection.Backup -> MewHubSummary(Res.string.mew_hub_summary_backup)
        MewSettingsSection.Diagnostics -> MewHubSummary(Res.string.mew_hub_summary_diagnostics)
    }

private fun togglesSummary(enabled: List<Boolean>): MewHubSummary =
    MewHubSummary(
        textRes = Res.string.mew_hub_summary_toggles_on,
        args = listOf(enabled.count { it }, enabled.size),
    )

/**
 * Groups of the single Mew Studio entry (owner feedback: "Mew Enhance" and the Studio list were two
 * confusing entries). Look first, then everything else Mew adds, then presets/reset, data and community.
 */
internal enum class MewHubGroupId(val titleRes: StringResource) {
    Look(Res.string.mew_hub_group_look),
    Features(Res.string.mew_hub_group_features),
    Sources(Res.string.mew_hub_group_sources),
    Presets(Res.string.mew_hub_group_presets),
    Data(Res.string.mew_hub_group_data),
    Community(Res.string.mew_hub_group_community),
}

/**
 * Pages owned elsewhere (CloudStream lives under Content discovery) but opened from the hub: Back returns to
 * the hub instead of their upstream parent. Cleared when the hub shows again or Content discovery opens.
 */
internal object MewHubReturn {
    var sourcePage: SettingsPage? by mutableStateOf(null)

    fun parentFor(page: SettingsPage): SettingsPage? =
        if (page == sourcePage) SettingsPage.NuvioEnhanced else null
}

/** Hub-only actions that are not a page. */
internal enum class MewHubAction { ResetLook }

/** Non-section rows of the hub: community and support links. */
internal enum class MewHubLink(
    val titleRes: StringResource,
    val descriptionRes: StringResource,
    val icon: ImageVector,
    val url: String,
    val feature: NuvioEnhancedFeature? = null,
) {
    Github(
        Res.string.nuvio_enhanced_footer_github,
        Res.string.mew_settings_github_desc,
        Icons.Rounded.Code,
        MewGithubUrl,
        NuvioEnhancedFeature.CommunityLinks,
    ),
    Telegram(
        Res.string.nuvio_enhanced_footer_telegram,
        Res.string.mew_settings_telegram_desc,
        Icons.AutoMirrored.Rounded.Send,
        MewTelegramUrl,
        NuvioEnhancedFeature.CommunityLinks,
    ),
    SupportTyvm(
        Res.string.mew_support_tyvm,
        Res.string.support_nuvio_description,
        Icons.Rounded.Favorite,
        MewDonateUrl,
    ),
    SupportUpi(
        Res.string.mew_support_upi,
        Res.string.settings_nuvio_enhanced_donate_description,
        Icons.Rounded.Payments,
        MewUpiUrl,
    ),
}

internal sealed interface MewHubEntry {
    val newFeatureIds: Set<String>

    val newCount: Int
        get() = newFeatureIds.size

    /** A legacy Mew section page (Home, Hero, Details, Player, App, Downloads, Backup, Diagnostics). */
    data class SectionEntry(
        val section: MewSettingsSection,
        val summary: MewHubSummary?,
        override val newFeatureIds: Set<String>,
    ) : MewHubEntry

    /** A Mew Studio category page (rows, cards, nav, typography, ... and Presets). */
    data class StudioEntry(
        val page: SettingsPage,
        override val newFeatureIds: Set<String> = emptySet(),
    ) : MewHubEntry

    /** A sources page reused from upstream/CloudStream settings (same screen, also reachable upstream). */
    data class SourceEntry(
        val page: SettingsPage,
        override val newFeatureIds: Set<String> = emptySet(),
    ) : MewHubEntry

    data class ActionEntry(
        val action: MewHubAction,
        override val newFeatureIds: Set<String> = emptySet(),
    ) : MewHubEntry

    data class LinkEntry(
        val link: MewHubLink,
        override val newFeatureIds: Set<String>,
    ) : MewHubEntry
}

internal data class MewHubGroup(
    val id: MewHubGroupId,
    val entries: List<MewHubEntry>,
) {
    /** Distinct unseen features, so two rows for one feature count once. */
    val newCount: Int
        get() = entries.flatMap { it.newFeatureIds }.distinct().size
}

/** Pure hub structure: group order, availability filtering and new-feature counts. */
internal object MewHubModel {
    /**
     * @param studioPages Studio category pages with at least one wired option, in display order.
     *   Hero / Details are legacy sections that host the Studio page too, so they are listed once.
     * @param sourcesAvailable whether the build ships plugins / CloudStream sources.
     */
    fun groups(
        settings: NuvioEnhancedSettingsUiState,
        diagnosticsAvailable: Boolean = CrashDiagnostics.reportsSupported,
        sourcesAvailable: Boolean = false,
        studioPages: List<SettingsPage> = emptyList(),
    ): List<MewHubGroup> = listOf(
        MewHubGroup(
            id = MewHubGroupId.Look,
            entries = buildList {
                add(MewSettingsSection.Hero.hubEntry(settings))
                add(MewSettingsSection.Details.hubEntry(settings))
                studioPages
                    .filter { it !in HostedBySections && it != SettingsPage.MewStudioPresets }
                    .distinct()
                    .forEach { add(MewHubEntry.StudioEntry(it)) }
            },
        ),
        MewHubGroup(
            id = MewHubGroupId.Features,
            entries = listOf(
                MewSettingsSection.Home,
                MewSettingsSection.Player,
                MewSettingsSection.App,
                MewSettingsSection.Downloads,
            ).map { it.hubEntry(settings) },
        ),
        MewHubGroup(
            id = MewHubGroupId.Sources,
            entries = if (sourcesAvailable) listOf(MewHubEntry.SourceEntry(SettingsPage.CloudStream)) else emptyList(),
        ),
        MewHubGroup(
            id = MewHubGroupId.Presets,
            entries = buildList {
                if (SettingsPage.MewStudioPresets in studioPages) add(MewHubEntry.StudioEntry(SettingsPage.MewStudioPresets))
                add(MewHubEntry.ActionEntry(MewHubAction.ResetLook))
            },
        ),
        MewHubGroup(
            id = MewHubGroupId.Data,
            entries = buildList {
                add(MewSettingsSection.Backup.hubEntry(settings))
                if (diagnosticsAvailable) add(MewSettingsSection.Diagnostics.hubEntry(settings))
            },
        ),
        MewHubGroup(
            id = MewHubGroupId.Community,
            entries = MewHubLink.entries.map { link ->
                MewHubEntry.LinkEntry(
                    link = link,
                    newFeatureIds = link.feature
                        ?.takeIf(settings::isNew)
                        ?.let { setOf(it.id) }
                        .orEmpty(),
                )
            },
        ),
    ).filter { it.entries.isNotEmpty() }

    /** Studio pages that live inside a legacy section page, so the hub lists them once. */
    val HostedBySections: Set<SettingsPage> = setOf(SettingsPage.MewHero, SettingsPage.MewDetails)

    /** Every page the hub can open (used to keep old deep links routable). */
    fun destinations(groups: List<MewHubGroup>): List<SettingsPage> = groups.flatMap { group ->
        group.entries.mapNotNull { entry ->
            when (entry) {
                is MewHubEntry.SectionEntry -> entry.section.page
                is MewHubEntry.StudioEntry -> entry.page
                is MewHubEntry.SourceEntry -> entry.page
                is MewHubEntry.ActionEntry, is MewHubEntry.LinkEntry -> null
            }
        }
    }
}

private fun MewSettingsSection.hubEntry(settings: NuvioEnhancedSettingsUiState): MewHubEntry.SectionEntry =
    MewHubEntry.SectionEntry(
        section = this,
        summary = summary(settings),
        newFeatureIds = features.filter(settings::isNew).mapTo(mutableSetOf()) { it.id },
    )

/**
 * One-shot notice for a deep link that targeted a Mew page this build cannot open.
 * Lives outside the navigation stack so the hub can show it after SettingsScreen
 * resolves the request to the hub; dismissed by the notice row itself.
 */
internal object MewHubNotice {
    var pendingPage: SettingsPage? by mutableStateOf(null)
}

/** Studio pages the hub lists (wired options only), in Studio order. */
internal fun mewHubStudioPages(): List<SettingsPage> =
    MewStudioCategories.all.filter(MewStudioAvailability::isPageAvailable).map { it.page }

/** Floating nav pill height the hub reserves under its last group. */
internal val MewHubPillHeight: Dp = 64.dp

internal fun mewHubBottomClearance(navInset: Dp): Dp = MewHubPillHeight + 16.dp + navInset

/** Hub section: Mew header (14sp SemiBold, 90% white) on the card's 16dp (tablet 20dp) inset. */
@Composable
internal fun MewHubSection(
    title: String,
    isTablet: Boolean,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    androidx.compose.foundation.layout.Column {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = if (isTablet) 20.dp else 16.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 20.sp),
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.9f),
            )
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        Spacer(Modifier.height(if (isTablet) 12.dp else 8.dp))
        content()
    }
}

/** Hub as keyed lazy items: notice, "Your look" card, then one item per group. */
internal fun LazyListScope.mewSettingsHubItems(
    isTablet: Boolean,
    onPageChange: (SettingsPage) -> Unit,
    onMarkAllSeen: () -> Unit,
) {
    val noticePage = MewHubNotice.pendingPage
    if (noticePage != null) {
        item(key = "mew_hub_notice") {
            MewHubNoticeRow(page = noticePage, isTablet = isTablet)
        }
    }
    item(key = "mew_hub_look_card") {
        MewHubLookCard(isTablet = isTablet, onPageChange = onPageChange)
    }
    MewHubGroupId.entries.forEach { groupId ->
        item(key = "mew_hub_group_${groupId.name}") {
            MewHubGroupItem(
                groupId = groupId,
                isTablet = isTablet,
                onPageChange = onPageChange,
                onMarkAllSeen = onMarkAllSeen,
            )
        }
    }
    // Review cycle 1: the last group scrolls clear of the floating pill (pill + 16dp + nav inset).
    item(key = "mew_hub_bottom_clearance") {
        Spacer(Modifier.height(mewHubBottomClearance(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())))
    }
}

@Composable
private fun MewHubGroupItem(
    groupId: MewHubGroupId,
    isTablet: Boolean,
    onPageChange: (SettingsPage) -> Unit,
    onMarkAllSeen: () -> Unit,
) {
    val settings by remember {
        NuvioEnhancedSettingsRepository.ensureLoaded()
        NuvioEnhancedSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val studioPages = remember { mewHubStudioPages() }
    val group = MewHubModel
        .groups(
            settings = settings,
            diagnosticsAvailable = CrashDiagnostics.reportsSupported,
            sourcesAvailable = AppFeaturePolicy.pluginsEnabled,
            studioPages = studioPages,
        )
        .firstOrNull { it.id == groupId }
        ?: return
    var confirmReset by remember { mutableStateOf(false) }

    // Review cycle 1: one "New" marker per row only (no "3 new" count, no changed dot); header 14sp
    // SemiBold at 90% white on the 16dp card inset; "Mark all seen" is a 14sp text button.
    MewHubSection(
        title = stringResource(group.id.titleRes),
        isTablet = isTablet,
        actions = {
            if (groupId == MewHubGroupId.Look && settings.hasNewFeatures) {
                TextButton(
                    onClick = onMarkAllSeen,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.nuvio_enhanced_mark_all_seen),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                        color = MaterialTheme.nuvio.colors.accent,
                    )
                }
            }
        },
    ) {
        SettingsGroup(isTablet = isTablet) {
            group.entries.forEachIndexed { index, entry ->
                if (index > 0) SettingsGroupDivider(isTablet = isTablet)
                MewHubEntryRow(
                    entry = entry,
                    isTablet = isTablet,
                    onPageChange = onPageChange,
                    onAction = { action ->
                        when (action) {
                            MewHubAction.ResetLook -> confirmReset = true
                        }
                    },
                )
            }
        }
    }
    if (confirmReset) {
        MewHubResetDialog(onDismiss = { confirmReset = false })
    }
}

@Composable
internal fun MewHubResetDialog(onDismiss: () -> Unit) {
    val doneMessage = stringResource(Res.string.mew_hub_reset_done)
    val studio by remember {
        MewStudioSettingsRepository.ensureLoaded()
        MewStudioSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val snapshotName = stringResource(Res.string.mew_hub_snapshot_name, studio.snapshots.size + 1)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.mew_hub_reset_confirm_title)) },
        text = { Text(stringResource(Res.string.mew_hub_reset_confirm_body)) },
        confirmButton = {
            TextButton(
                onClick = {
                    mewResetStudioLook(
                        snapshotNameFor = { snapshotName },
                        undoMessage = doneMessage,
                    )
                    onDismiss()
                },
            ) { Text(stringResource(Res.string.mew_hub_reset_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.mew_hub_cancel)) }
        },
    )
}

@Composable
private fun MewHubEntryRow(
    entry: MewHubEntry,
    isTablet: Boolean,
    onPageChange: (SettingsPage) -> Unit,
    onAction: (MewHubAction) -> Unit,
) {
    when (entry) {
        is MewHubEntry.SectionEntry -> {
            // Hero / Details host a Studio page: its summary (e.g. "Poster split") wins over the legacy
            // one, so a preset or hero pick is reflected here instead of "Classic detail header".
            val hosted = remember(entry.section.page) { MewStudioCategories.forPage(entry.section.page) }
            val resolved = com.nuvio.app.core.ui.LocalMewStudio.current
            val studio by remember {
                MewStudioSettingsRepository.ensureLoaded()
                MewStudioSettingsRepository.uiState
            }.collectAsStateWithLifecycle()
            val studioSummary = hosted?.summary(resolved)
            SettingsNavigationRow(
                title = stringResource(entry.section.page.titleRes),
                description = studioSummary ?: entry.summary?.let { summary ->
                    stringResource(summary.textRes, *summary.args.toTypedArray())
                } ?: entry.section.descriptionRes?.let { stringResource(it) },
                icon = entry.section.icon,
                isTablet = isTablet,
                highlighted = entry.newCount > 0,
                trailingContent = null,
                onClick = { onPageChange(entry.section.page) },
            )
        }
        is MewHubEntry.StudioEntry -> {
            val category = remember(entry.page) { MewStudioCategories.all.firstOrNull { it.page == entry.page } }
            val resolved = com.nuvio.app.core.ui.LocalMewStudio.current
            val studio by remember {
                MewStudioSettingsRepository.ensureLoaded()
                MewStudioSettingsRepository.uiState
            }.collectAsStateWithLifecycle()
            SettingsNavigationRow(
                title = category?.let { stringResource(it.titleRes) } ?: stringResource(entry.page.titleRes),
                description = category?.let { it.summary(resolved) ?: stringResource(it.descriptionRes) },
                icon = category?.icon ?: Icons.Rounded.Palette,
                isTablet = isTablet,
                highlighted = entry.newCount > 0,
                trailingContent = null,
                onClick = { onPageChange(entry.page) },
            )
        }
        is MewHubEntry.SourceEntry -> SettingsNavigationRow(
            title = stringResource(entry.page.titleRes),
            description = stringResource(Res.string.mew_hub_sources_cloudstream_desc),
            icon = Icons.Rounded.Extension,
            isTablet = isTablet,
            onClick = {
                MewHubReturn.sourcePage = entry.page
                onPageChange(entry.page)
            },
        )
        is MewHubEntry.ActionEntry -> when (entry.action) {
            MewHubAction.ResetLook -> SettingsNavigationRow(
                title = stringResource(Res.string.mew_hub_reset_all),
                description = stringResource(Res.string.mew_hub_reset_all_desc),
                icon = Icons.Rounded.SettingsBackupRestore,
                isTablet = isTablet,
                onClick = { onAction(entry.action) },
            )
        }
        is MewHubEntry.LinkEntry -> {
            val uriHandler = LocalUriHandler.current
            SettingsNavigationRow(
                title = stringResource(entry.link.titleRes),
                description = stringResource(entry.link.descriptionRes),
                icon = entry.link.icon,
                isTablet = isTablet,
                highlighted = entry.newCount > 0,
                onClick = {
                    entry.link.feature?.let(NuvioEnhancedSettingsRepository::markFeatureSeen)
                    runCatching { uriHandler.openUri(entry.link.url) }
                },
            )
        }
    }
}

@Composable
private fun MewHubNoticeRow(page: SettingsPage, isTablet: Boolean) {
    SettingsGroup(isTablet = isTablet) {
        SettingsNavigationRow(
            title = stringResource(
                Res.string.mew_settings_hub_notice_title,
                stringResource(page.titleRes),
            ),
            description = stringResource(Res.string.mew_settings_hub_notice_desc),
            icon = Icons.Rounded.Info,
            isTablet = isTablet,
            trailingContent = {
                NuvioActionLabel(
                    text = stringResource(Res.string.mew_settings_hub_notice_dismiss),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .wrapContentHeight(Alignment.CenterVertically),
                    onClick = { MewHubNotice.pendingPage = null },
                )
            },
            onClick = { MewHubNotice.pendingPage = null },
        )
    }
}
