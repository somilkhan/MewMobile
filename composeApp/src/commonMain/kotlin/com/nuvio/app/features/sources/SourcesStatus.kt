package com.nuvio.app.features.sources

import com.nuvio.app.features.addons.ManagedAddon
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamRepositoryItem
import com.nuvio.app.features.plugins.PluginRepositoryItem
import com.nuvio.app.features.plugins.PluginScraper
import com.nuvio.app.features.plugins.isPluginRepositoryRefreshDue
import com.nuvio.app.features.sources.catalog.SourceCatalogEntry
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Honest, derived status for a source row.
 *
 * Every value is mapped only from signals the existing addon/plugin/CloudStream
 * managers already expose (enabled flags, stored error messages, refresh-in-
 * progress flags, last-updated timestamps, manifest presence). Nothing here
 * probes the network, claims playability, or invents uptime/health data.
 */
enum class SourceStatus {
    ENABLED,
    DISABLED,
    NEEDS_REFRESH,
    COULDNT_CHECK,
    ERROR,
    CHECKING,
    INSTALLED,
    AVAILABLE,
}

val SourceStatus.needsAttention: Boolean
    get() = this == SourceStatus.ERROR ||
        this == SourceStatus.NEEDS_REFRESH ||
        this == SourceStatus.COULDNT_CHECK

data class SourceStatusInfo(
    val status: SourceStatus,
    val reason: String? = null,
    val lastCheckedEpochMs: Long? = null,
)

/** Local hub filter. Applied instantly over already-loaded state; no network. */
enum class SourceListFilter {
    ALL,
    INSTALLED,
    AVAILABLE,
    NEEDS_ATTENTION,
}

/** Whether an installed item with [status] shows under [filter]. */
fun matchesInstalledFilter(status: SourceStatus, filter: SourceListFilter): Boolean = when (filter) {
    SourceListFilter.ALL, SourceListFilter.INSTALLED -> true
    SourceListFilter.AVAILABLE -> false
    SourceListFilter.NEEDS_ATTENTION -> status.needsAttention
}

/** Whether a catalog entry with [status] shows under [filter]. */
fun matchesCatalogFilter(status: SourceStatus, filter: SourceListFilter): Boolean = when (filter) {
    SourceListFilter.ALL -> true
    SourceListFilter.INSTALLED -> status == SourceStatus.INSTALLED
    SourceListFilter.AVAILABLE -> status == SourceStatus.AVAILABLE
    SourceListFilter.NEEDS_ATTENTION -> status == SourceStatus.ERROR
}

/**
 * Addon precedence: refreshing first, then the user's own disabled choice
 * (the known error is still surfaced as the reason), then a known stored
 * error, then "enabled but no manifest was ever fetched" = couldn't check.
 * ManagedAddon carries no timestamp, so last-checked stays unknown here.
 */
fun addonStatusInfo(addon: ManagedAddon): SourceStatusInfo {
    val error = addon.errorMessage?.takeIf { it.isNotBlank() }
    return when {
        addon.isRefreshing -> SourceStatusInfo(SourceStatus.CHECKING, reason = error)
        !addon.enabled -> SourceStatusInfo(SourceStatus.DISABLED, reason = error)
        error != null -> SourceStatusInfo(SourceStatus.ERROR, reason = error)
        addon.manifest == null -> SourceStatusInfo(SourceStatus.COULDNT_CHECK)
        else -> SourceStatusInfo(SourceStatus.ENABLED)
    }
}

/**
 * Plugin repo precedence: refreshing, then a known stored error, then all
 * known scrapers disabled, then never refreshed, then refresh-due per the
 * existing [isPluginRepositoryRefreshDue] interval. [nowEpochMs] <= 0 means
 * "no clock reading", in which case the due check is skipped.
 */
fun pluginRepoStatusInfo(
    repo: PluginRepositoryItem,
    scrapers: List<PluginScraper>,
    nowEpochMs: Long,
): SourceStatusInfo {
    val error = repo.errorMessage?.takeIf { it.isNotBlank() }
    val lastChecked = repo.lastUpdated.takeIf { it > 0L }
    return when {
        repo.isRefreshing -> SourceStatusInfo(SourceStatus.CHECKING, reason = error, lastCheckedEpochMs = lastChecked)
        error != null -> SourceStatusInfo(SourceStatus.ERROR, reason = error, lastCheckedEpochMs = lastChecked)
        scrapers.isNotEmpty() && scrapers.none { it.enabled } ->
            SourceStatusInfo(SourceStatus.DISABLED, lastCheckedEpochMs = lastChecked)
        lastChecked == null -> SourceStatusInfo(SourceStatus.COULDNT_CHECK)
        nowEpochMs > 0L && isPluginRepositoryRefreshDue(repo.lastUpdated, nowEpochMs) ->
            SourceStatusInfo(SourceStatus.NEEDS_REFRESH, lastCheckedEpochMs = lastChecked)
        else -> SourceStatusInfo(SourceStatus.ENABLED, lastCheckedEpochMs = lastChecked)
    }
}

/** A scraper turned off by its repo manifest needs a repo refresh, not a silent "enabled". */
fun scraperStatusInfo(scraper: PluginScraper): SourceStatusInfo = when {
    !scraper.enabled -> SourceStatusInfo(SourceStatus.DISABLED)
    !scraper.manifestEnabled -> SourceStatusInfo(
        status = SourceStatus.NEEDS_REFRESH,
        reason = "Turned off in the repo list. Refresh the repo above.",
    )
    else -> SourceStatusInfo(SourceStatus.ENABLED)
}

/** CloudStream repos have no enabled flag in the existing model; presence is the signal. */
fun cloudRepoStatusInfo(repo: CloudStreamRepositoryItem): SourceStatusInfo {
    val error = repo.errorMessage?.takeIf { it.isNotBlank() }
    return when {
        repo.isRefreshing -> SourceStatusInfo(SourceStatus.CHECKING, reason = error)
        error != null -> SourceStatusInfo(SourceStatus.ERROR, reason = error)
        else -> SourceStatusInfo(SourceStatus.INSTALLED)
    }
}

/**
 * CloudStream plugin precedence: a known stored error, not-yet-installed,
 * the user's disabled choice, a runtime-incompatible package (reason comes
 * from the existing compatibility resolver), then unverified. Only a
 * runnable, verified, enabled plugin claims ENABLED.
 */
fun cloudPluginStatusInfo(plugin: CloudStreamPluginItem): SourceStatusInfo {
    val error = plugin.errorMessage?.takeIf { it.isNotBlank() }
    val lastChecked = plugin.installedAtEpochMs.takeIf { it > 0L }
    return when {
        plugin.isInstalling -> SourceStatusInfo(SourceStatus.CHECKING, reason = error, lastCheckedEpochMs = lastChecked)
        error != null -> SourceStatusInfo(SourceStatus.ERROR, reason = error, lastCheckedEpochMs = lastChecked)
        !plugin.isInstalled -> SourceStatusInfo(SourceStatus.AVAILABLE, lastCheckedEpochMs = lastChecked)
        !plugin.enabled -> SourceStatusInfo(SourceStatus.DISABLED, lastCheckedEpochMs = lastChecked)
        !plugin.compatibility.isRunnable -> SourceStatusInfo(
            status = SourceStatus.ERROR,
            reason = plugin.compatibility.reason.takeIf { it.isNotBlank() },
            lastCheckedEpochMs = lastChecked,
        )
        !plugin.verified -> SourceStatusInfo(SourceStatus.COULDNT_CHECK, lastCheckedEpochMs = lastChecked)
        else -> SourceStatusInfo(SourceStatus.ENABLED, lastCheckedEpochMs = lastChecked)
    }
}

/** Catalog entries are metadata until the user installs them. A missing link can never install. */
fun catalogStatusInfo(entry: SourceCatalogEntry, installed: Boolean): SourceStatusInfo = when {
    entry.manifestUrl.isNullOrBlank() -> SourceStatusInfo(
        status = SourceStatus.ERROR,
        reason = "No install link for this entry.",
    )
    installed -> SourceStatusInfo(SourceStatus.INSTALLED)
    else -> SourceStatusInfo(SourceStatus.AVAILABLE)
}

/** Host part of a URL for provenance display, e.g. "example.com". Empty when unparsable. */
fun sourceUrlHost(url: String?): String {
    val trimmed = url?.trim().orEmpty()
    if (trimmed.isEmpty()) return ""
    val withoutScheme = trimmed.substringAfter("://", trimmed)
    return withoutScheme.substringBefore("/").substringBefore("?").substringBefore(":")
}

/**
 * Provenance label shown before install: maintainer when known, else the
 * catalog source, else the link host. Never invents a maintainer.
 */
fun catalogProvenanceLabel(entry: SourceCatalogEntry): String =
    entry.provenance.maintainer.trim().takeIf { it.isNotBlank() }
        ?: entry.provenance.source.trim().takeIf { it.isNotBlank() }
        ?: sourceUrlHost(entry.manifestUrl)

/** `yyyy-MM-dd HH:mm` in [timeZone]; pure apart from the injected zone. */
fun formatSourceCheckedAt(
    epochMs: Long,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): String {
    val dateTime = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(timeZone)
    fun pad(value: Int): String = value.toString().padStart(2, '0')
    return "${dateTime.year}-${pad(dateTime.monthNumber)}-${pad(dateTime.dayOfMonth)} " +
        "${pad(dateTime.hour)}:${pad(dateTime.minute)}"
}
