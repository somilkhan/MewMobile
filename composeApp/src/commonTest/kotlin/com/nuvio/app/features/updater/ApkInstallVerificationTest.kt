package com.nuvio.app.features.updater

import kotlin.test.Test
import kotlin.test.assertEquals

class ApkInstallVerificationTest {
    private val signer = "aa11"
    private val installedSigners = setOf(signer)

    @Test
    fun `newer apk with the same signer is allowed`() {
        assertEquals(
            ApkInstallDecision.Allow,
            evaluateApkInstall(
                archiveVersionCode = 42L,
                archiveSignerSha256 = setOf(signer),
                installedVersionCode = 41L,
                installedSignerSha256 = installedSigners,
            ),
        )
    }

    @Test
    fun `same or older version is rejected`() {
        listOf(41L, 40L).forEach { versionCode ->
            assertEquals(
                ApkInstallDecision.RejectDowngrade,
                evaluateApkInstall(
                    archiveVersionCode = versionCode,
                    archiveSignerSha256 = setOf(signer),
                    installedVersionCode = 41L,
                    installedSignerSha256 = installedSigners,
                ),
            )
        }
    }

    @Test
    fun `different signer is rejected even for a newer version`() {
        assertEquals(
            ApkInstallDecision.RejectSignerMismatch,
            evaluateApkInstall(
                archiveVersionCode = 42L,
                archiveSignerSha256 = setOf("bb22"),
                installedVersionCode = 41L,
                installedSignerSha256 = installedSigners,
            ),
        )
    }

    @Test
    fun `extra archive signer is rejected`() {
        assertEquals(
            ApkInstallDecision.RejectSignerMismatch,
            evaluateApkInstall(
                archiveVersionCode = 42L,
                archiveSignerSha256 = setOf(signer, "bb22"),
                installedVersionCode = 41L,
                installedSignerSha256 = installedSigners,
            ),
        )
    }

    @Test
    fun `unreadable archive is rejected`() {
        assertEquals(
            ApkInstallDecision.RejectUnreadableApk,
            evaluateApkInstall(
                archiveVersionCode = null,
                archiveSignerSha256 = setOf(signer),
                installedVersionCode = 41L,
                installedSignerSha256 = installedSigners,
            ),
        )
        assertEquals(
            ApkInstallDecision.RejectUnreadableApk,
            evaluateApkInstall(
                archiveVersionCode = 42L,
                archiveSignerSha256 = emptySet(),
                installedVersionCode = 41L,
                installedSignerSha256 = installedSigners,
            ),
        )
    }

    @Test
    fun `missing installed signer is rejected`() {
        assertEquals(
            ApkInstallDecision.RejectSignerMismatch,
            evaluateApkInstall(
                archiveVersionCode = 42L,
                archiveSignerSha256 = setOf(signer),
                installedVersionCode = 41L,
                installedSignerSha256 = emptySet(),
            ),
        )
    }
}
