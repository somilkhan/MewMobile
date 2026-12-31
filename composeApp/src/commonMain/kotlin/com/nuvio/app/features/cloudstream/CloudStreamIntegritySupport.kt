package com.nuvio.app.features.cloudstream

// Mew: package integrity failures arrive as raw runtime exception messages
// ("... no longer matches metadata", "... size mismatch", "... SHA-256 hash
// mismatch"). Settings shows one friendly line instead of the raw text.

internal fun isCloudStreamPackageIntegrityFailure(message: String?): Boolean {
    val normalized = message?.lowercase() ?: return false
    return "no longer matches metadata" in normalized ||
        "size mismatch" in normalized ||
        "sha-256 hash mismatch" in normalized
}

/**
 * An integrity failure (package hash/size no longer matches metadata) cannot be
 * fixed by retrying: drop the plugin from the search/stream fan-out while the
 * backoff memo keeps it visible in Manage with its error. Transient load errors
 * stay retryable.
 */
internal fun isPermanentCloudStreamLoadFailure(loadError: String?): Boolean =
    isCloudStreamPackageIntegrityFailure(loadError)

/**
 * One source of truth for the package/integrity state shown on a provider: the
 * "What went wrong" text, the status badge and the "Package check" row all read it,
 * so they can no longer disagree (e.g. "integrity failed" next to "SHA-256 verified").
 */
internal enum class CloudStreamPackageCheck {
    NotInstalled,

    /** The local file no longer matches the hash recorded at install: reinstall. */
    IntegrityFailed,

    /** Installed but never verified (e.g. unparseable listing hash). */
    Unverified,

    /** Verified at install; the repository has since published a different build of the same version. */
    RepositoryBuildChanged,

    /** Verified against the listing's SHA-256 at install. */
    HashVerified,

    /** The listing has no hash; the package passed the structural checks. */
    Checked,
}

internal fun cloudStreamPackageCheck(plugin: CloudStreamPluginItem): CloudStreamPackageCheck {
    val listingHash = plugin.metadata.fileHash
    val installedHash = plugin.installedFileHash
    return when {
        !plugin.isInstalled -> CloudStreamPackageCheck.NotInstalled
        isCloudStreamPackageIntegrityFailure(plugin.errorMessage) -> CloudStreamPackageCheck.IntegrityFailed
        !plugin.verified -> CloudStreamPackageCheck.Unverified
        installedHash != null && listingHash != null &&
            !installedHash.hex.equals(listingHash.hex, ignoreCase = true) &&
            !plugin.hasUpdate -> CloudStreamPackageCheck.RepositoryBuildChanged
        listingHash != null || installedHash != null -> CloudStreamPackageCheck.HashVerified
        else -> CloudStreamPackageCheck.Checked
    }
}

/** What a Retry has to re-run for a failing provider. */
internal enum class CloudStreamRetryStep {
    /** Download + verify + load again (missing/unverified/damaged package, or a newer version). */
    Reinstall,

    /** The package is fine: drop the failure memo and load it again now. */
    Reload,
}

internal fun cloudStreamRetryStep(plugin: CloudStreamPluginItem, packageExists: Boolean): CloudStreamRetryStep = when {
    !plugin.isInstalled || !packageExists -> CloudStreamRetryStep.Reinstall
    !plugin.verified || plugin.hasUpdate -> CloudStreamRetryStep.Reinstall
    isPermanentCloudStreamLoadFailure(plugin.errorMessage) -> CloudStreamRetryStep.Reinstall
    else -> CloudStreamRetryStep.Reload
}
