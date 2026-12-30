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

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

internal enum class MewHubGroupId(val titleRes: StringResource) {
    Experience(Res.string.mew_settings_hub_group_experience),
    AppAndData(Res.string.mew_settings_hub_group_app_data),
    HelpAndCommunity(Res.string.mew_settings_hub_group_help_community),
}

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

    data class SectionEntry(
        val section: MewSettingsSection,
        val summary: MewHubSummary?,
        override val newFeatureIds: Set<String>,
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
    fun groups(
        settings: NuvioEnhancedSettingsUiState,
        diagnosticsAvailable: Boolean = CrashDiagnostics.reportsSupported,
    ): List<MewHubGroup> = listOf(
        MewHubGroup(
            id = MewHubGroupId.Experience,
            entries = listOf(
                MewSettingsSection.Home,
                MewSettingsSection.Hero,
                MewSettingsSection.Details,
                MewSettingsSection.Player,
            ).map { it.hubEntry(settings) },
        ),
        MewHubGroup(
            id = MewHubGroupId.AppAndData,
            entries = listOf(
                MewSettingsSection.App,
                MewSettingsSection.Downloads,
                MewSettingsSection.Backup,
            ).map { it.hubEntry(settings) },
        ),
        MewHubGroup(
            id = MewHubGroupId.HelpAndCommunity,
            entries = buildList<MewHubEntry> {
                MewHubLink.entries.forEach { link ->
                    add(
                        MewHubEntry.LinkEntry(
                            link = link,
                            newFeatureIds = link.feature
                                ?.takeIf(settings::isNew)
                                ?.let { setOf(it.id) }
                                .orEmpty(),
                        ),
                    )
                }
                if (diagnosticsAvailable) add(MewSettingsSection.Diagnostics.hubEntry(settings))
            },
        ),
    )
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

/** Hub groups as keyed lazy items, so each group keeps its identity while settings change. */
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
    item(key = "mew_hub_studio") {
        MewHubStudioGroup(isTablet = isTablet, onPageChange = onPageChange)
    }
}

/** Mew Studio pages with at least one wired option (Hero and Details are already listed under Experience). */
@Composable
private fun MewHubStudioGroup(isTablet: Boolean, onPageChange: (SettingsPage) -> Unit) {
    val pages = remember {
        MewStudioCategories.all.filter {
            it.page != SettingsPage.MewHero && it.page != SettingsPage.MewDetails && MewStudioAvailability.isPageAvailable(it)
        }
    }
    if (pages.isEmpty()) return
    val resolved = com.nuvio.app.core.ui.LocalMewStudio.current
    SettingsSection(title = stringResource(Res.string.mew_studio_hub_group), isTablet = isTablet) {
        SettingsGroup(isTablet = isTablet) {
            pages.forEachIndexed { index, category ->
                if (index > 0) SettingsGroupDivider(isTablet = isTablet)
                SettingsNavigationRow(
                    title = stringResource(category.titleRes),
                    description = category.summary(resolved) ?: stringResource(category.descriptionRes),
                    icon = category.icon,
                    isTablet = isTablet,
                    onClick = { onPageChange(category.page) },
                )
            }
        }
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
    val group = MewHubModel
        .groups(settings, diagnosticsAvailable = CrashDiagnostics.reportsSupported)
        .firstOrNull { it.id == groupId }
        ?: return
    if (group.entries.isEmpty()) return

    SettingsSection(
        title = stringResource(group.id.titleRes),
        isTablet = isTablet,
        actions = {
            if (group.newCount > 0) {
                Text(
                    text = pluralStringResource(
                        Res.plurals.mew_settings_new_feature_count,
                        group.newCount,
                        group.newCount,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.nuvio.colors.accent,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (groupId == MewHubGroupId.Experience && settings.hasNewFeatures) {
                NuvioActionLabel(
                    text = stringResource(Res.string.nuvio_enhanced_mark_all_seen),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .wrapContentHeight(Alignment.CenterVertically),
                    onClick = onMarkAllSeen,
                )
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
                )
            }
        }
    }
}

@Composable
private fun MewHubEntryRow(
    entry: MewHubEntry,
    isTablet: Boolean,
    onPageChange: (SettingsPage) -> Unit,
) {
    when (entry) {
        is MewHubEntry.SectionEntry -> SettingsNavigationRow(
            title = stringResource(entry.section.page.titleRes),
            description = entry.summary?.let { summary ->
                stringResource(summary.textRes, *summary.args.toTypedArray())
            } ?: entry.section.descriptionRes?.let { stringResource(it) },
            icon = entry.section.icon,
            isTablet = isTablet,
            highlighted = entry.newCount > 0,
            onClick = { onPageChange(entry.section.page) },
        )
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
