package com.nuvio.app.features.updater

internal sealed interface ApkInstallDecision {
    data object Allow : ApkInstallDecision
    data object RejectUnreadableApk : ApkInstallDecision
    data object RejectSignerMismatch : ApkInstallDecision
    data object RejectDowngrade : ApkInstallDecision
}

/**
 * Decides whether a downloaded APK may be handed to the package installer.
 * Signers are SHA-256 certificate digests; the archive must be signed by the
 * same set as the running app and must not be a downgrade.
 */
internal fun evaluateApkInstall(
    archiveVersionCode: Long?,
    archiveSignerSha256: Set<String>,
    installedVersionCode: Long,
    installedSignerSha256: Set<String>,
): ApkInstallDecision {
    if (archiveVersionCode == null || archiveSignerSha256.isEmpty()) {
        return ApkInstallDecision.RejectUnreadableApk
    }
    if (installedSignerSha256.isEmpty() || archiveSignerSha256 != installedSignerSha256) {
        return ApkInstallDecision.RejectSignerMismatch
    }
    if (archiveVersionCode <= installedVersionCode) {
        return ApkInstallDecision.RejectDowngrade
    }
    return ApkInstallDecision.Allow
}
