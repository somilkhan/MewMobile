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
