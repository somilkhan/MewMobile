package com.nuvio.app.features.addons

internal expect object AddonStorage {
    fun loadInstalledAddonUrls(profileId: Int): List<String>
    fun saveInstalledAddonUrls(profileId: Int, urls: List<String>)
    fun loadAddonEnabledStates(profileId: Int): Map<String, Boolean>
    fun saveAddonEnabledStates(profileId: Int, states: Map<String, Boolean>)
    fun loadKnownAddonVersions(profileId: Int): Map<String, String>
    fun saveKnownAddonVersions(profileId: Int, versions: Map<String, String>)
    fun loadPendingAddonVersionChanges(profileId: Int): Map<String, String>
    fun savePendingAddonVersionChanges(profileId: Int, changes: Map<String, String>)
    fun hasPendingRemoteSync(profileId: Int): Boolean
    fun setPendingRemoteSync(profileId: Int, pending: Boolean)
}

data class RawHttpResponse(
    val status: Int,
    val statusText: String,
    val url: String,
    val body: String,
    val headers: Map<String, String>,
    /** Raw response bytes for plugin fetch(arrayBuffer) compatibility. */
    val bodyBytes: ByteArray = body.encodeToByteArray(),
)

/** Default safety limit for generic and plugin-provided HTTP responses. */
internal const val DefaultRawHttpResponseMaxBytes = 1024 * 1024

expect suspend fun httpGetText(url: String): String

expect suspend fun httpPostJson(url: String, body: String): String

expect suspend fun httpGetTextWithHeaders(
    url: String,
    headers: Map<String, String>,
): String

expect suspend fun httpGetBytesWithHeaders(
    url: String,
    headers: Map<String, String> = emptyMap(),
    maxResponseBodyBytes: Int = Int.MAX_VALUE,
): ByteArray

expect suspend fun httpPostJsonWithHeaders(
    url: String,
    body: String,
    headers: Map<String, String>,
): String

expect suspend fun httpRequestRaw(
    method: String,
    url: String,
    headers: Map<String, String>,
    body: String,
    followRedirects: Boolean = true,
    maxResponseBodyBytes: Int = DefaultRawHttpResponseMaxBytes,
    bodyBytes: ByteArray? = null,
    // Mew hook: untrusted plugin requests refuse DNS answers in local/private ranges.
    blockPrivateNetworks: Boolean = false,
): RawHttpResponse
