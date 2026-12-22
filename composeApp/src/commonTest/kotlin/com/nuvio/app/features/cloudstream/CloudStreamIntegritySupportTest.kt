package com.nuvio.app.features.cloudstream

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamIntegritySupportTest {
    @Test
    fun `matches metadata, size and hash integrity failures`() {
        assertTrue(
            isCloudStreamPackageIntegrityFailure(
                "Installed CloudStream package SHA-256 no longer matches metadata",
            ),
        )
        assertTrue(
            isCloudStreamPackageIntegrityFailure(
                "Installed CloudStream package metadata size mismatch id=repo#Provider expected=10 actual=9",
            ),
        )
        assertTrue(
            isCloudStreamPackageIntegrityFailure(
                ".cs3 package size mismatch: expected 10 bytes but downloaded 9",
            ),
        )
        assertTrue(
            isCloudStreamPackageIntegrityFailure(".cs3 SHA-256 hash mismatch"),
        )
    }

    @Test
    fun `ignores unrelated failures and blank messages`() {
        assertFalse(isCloudStreamPackageIntegrityFailure(null))
        assertFalse(isCloudStreamPackageIntegrityFailure(""))
        assertFalse(
            isCloudStreamPackageIntegrityFailure(
                "Accept the third-party plugin security warning before installation",
            ),
        )
        assertFalse(isCloudStreamPackageIntegrityFailure("CloudStream plugin was not found"))
        assertFalse(isCloudStreamPackageIntegrityFailure("Timed out"))
    }

    @Test
    fun `only integrity failures are permanent`() {
        assertTrue(
            isPermanentCloudStreamLoadFailure(
                "Installed CloudStream package SHA-256 no longer matches metadata",
            ),
        )
        assertTrue(
            isPermanentCloudStreamLoadFailure("Installed CloudStream package metadata size mismatch"),
        )
        // Transient load errors stay retryable.
        assertFalse(isPermanentCloudStreamLoadFailure("java.lang.ClassNotFoundException: com.x.Provider"))
        assertFalse(isPermanentCloudStreamLoadFailure("Timed out"))
        assertFalse(isPermanentCloudStreamLoadFailure(null))
    }
}
