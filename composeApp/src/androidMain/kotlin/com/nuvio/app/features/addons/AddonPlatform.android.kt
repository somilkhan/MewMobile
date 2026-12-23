package com.nuvio.app.features.addons

import com.nuvio.app.core.network.API_RESPONSE_MAX_BYTES

import android.content.Context
import android.content.SharedPreferences
import com.nuvio.app.core.build.AppVersionConfig
import com.nuvio.app.core.diagnostics.SentryNetworkBreadcrumbInterceptor
import com.nuvio.app.core.network.DnsOverHttpsSettingsRepository
import com.nuvio.app.core.network.ConfiguredDnsOverHttps
import com.nuvio.app.core.network.IPv4FirstDns
import com.nuvio.app.core.network.NetworkErrorInterceptor
import com.nuvio.app.core.network.SharedOkHttpClient
import com.nuvio.app.core.network.toOkHttpDns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlinx.coroutines.withContext
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.network_empty_response_body
import nuvio.composeapp.generated.resources.network_request_failed_http
import org.jetbrains.compose.resources.getString
import okhttp3.Cache
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dispatcher
import okhttp3.Dns
import com.nuvio.app.features.plugins.PluginNetworkPolicy
import java.net.Inet6Address
import java.net.InetAddress
import java.net.UnknownHostException
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.Proxy
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import kotlin.text.Charsets
import java.util.concurrent.TimeUnit

actual object AddonStorage {
    private const val preferencesName = "nuvio_addons"
    private const val addonUrlsKey = "installed_manifest_urls"
    private const val addonEnabledStatesKey = "installed_manifest_enabled_states"
    private const val addonKnownVersionsKey = "installed_manifest_known_versions"
    private const val addonPendingVersionsKey = "installed_manifest_pending_version_changes"
    private const val addonPendingRemoteSyncKey = "pending_remote_sync"

    private var preferences: SharedPreferences? = null

    fun initialize(context: Context) {
        preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
    }

    actual fun loadInstalledAddonUrls(profileId: Int): List<String> =
        preferences
            ?.getString("${addonUrlsKey}_$profileId", null)
            .orEmpty()
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

    actual fun saveInstalledAddonUrls(profileId: Int, urls: List<String>) {
        preferences
            ?.edit()
            ?.putString("${addonUrlsKey}_$profileId", urls.joinToString(separator = "\n"))
            ?.apply()
    }

    actual fun loadAddonEnabledStates(profileId: Int): Map<String, Boolean> =
        preferences
            ?.getString("${addonEnabledStatesKey}_$profileId", null)
            .orEmpty()
            .lineSequence()
            .mapNotNull(::parseEnabledStateLine)
            .toMap()

    actual fun saveAddonEnabledStates(profileId: Int, states: Map<String, Boolean>) {
        val payload = states.entries.joinToString(separator = "\n") { (url, enabled) ->
            "$url\t$enabled"
        }
        preferences?.edit()?.putString("${addonEnabledStatesKey}_$profileId", payload)?.apply()
    }

    actual fun loadKnownAddonVersions(profileId: Int): Map<String, String> =
        preferences?.getString("${addonKnownVersionsKey}_$profileId", null).orEmpty()
            .lineSequence().mapNotNull { line ->
                val url = line.substringBefore("\t").trim()
                val version = line.substringAfter("\t", "").trim()
                if (url.isNotEmpty() && version.isNotEmpty()) url to version else null
            }.toMap()

    actual fun saveKnownAddonVersions(profileId: Int, versions: Map<String, String>) {
        val payload = versions.entries.joinToString(separator = "\n") { (url, version) -> "$url\t$version" }
        preferences?.edit()?.putString("${addonKnownVersionsKey}_$profileId", payload)?.apply()
    }

    actual fun loadPendingAddonVersionChanges(profileId: Int): Map<String, String> =
        preferences?.getString("${addonPendingVersionsKey}_$profileId", null).orEmpty()
            .lineSequence().mapNotNull { line ->
                val url = line.substringBefore("\t").trim()
                val version = line.substringAfter("\t", "").trim()
                if (url.isNotEmpty() && version.isNotEmpty()) url to version else null
            }.toMap()

    actual fun savePendingAddonVersionChanges(profileId: Int, changes: Map<String, String>) {
        val payload = changes.entries.joinToString(separator = "\n") { (url, version) -> "$url\t$version" }
        preferences?.edit()?.putString("${addonPendingVersionsKey}_$profileId", payload)?.apply()
    }
    
    actual fun hasPendingRemoteSync(profileId: Int): Boolean =
        preferences?.getBoolean("${addonPendingRemoteSyncKey}_$profileId", false) ?: false

    actual fun setPendingRemoteSync(profileId: Int, pending: Boolean) {
        preferences?.edit()?.putBoolean("${addonPendingRemoteSyncKey}_$profileId", pending)?.apply()
    }
}

private fun parseEnabledStateLine(line: String): Pair<String, Boolean>? {
    val url = line.substringBefore("\t").trim().takeIf { it.isNotEmpty() } ?: return null
    val rawEnabled = line.substringAfter("\t", "true").trim().lowercase()
    val enabled = when (rawEnabled) {
        "false" -> false
        else -> true
    }
    return url to enabled
}

internal object AddonHttpClientProvider {
    private const val cacheSizeBytes = 50L * 1024L * 1024L
    @Volatile
    private var client = buildAddonHttpClient()

    fun initialize(context: Context) {
        if (client.cache != null) return
        synchronized(this) {
            if (client.cache != null) return
            client = buildAddonHttpClient(
                cache = Cache(
                    directory = File(context.cacheDir, "addon_http"),
                    maxSize = cacheSizeBytes,
                ),
            )
        }
    }

    fun get(): OkHttpClient = client
}

/** Mew: kept as the call-site entry point; DNS follows the selected DoH provider via [ConfiguredDnsOverHttps]. */
internal fun addonHttpClient(): OkHttpClient = AddonHttpClientProvider.get()

private val addonDispatcher = Dispatcher().apply {
    maxRequests = 128
    maxRequestsPerHost = 8
}

private fun buildAddonHttpClient(cache: Cache? = null): OkHttpClient =
    SharedOkHttpClient.base.newBuilder()
        .dispatcher(addonDispatcher)
        .dns(IPv4FirstDns(ConfiguredDnsOverHttps))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor { chain ->
            val request = chain.request()
            if (request.header("User-Agent") == null) {
                chain.proceed(
                    request.newBuilder()
                        .header(
                            "User-Agent",
                            "Nuvio/${AppVersionConfig.VERSION_NAME.ifBlank { "dev" }}",
                        )
                        .build(),
                )
            } else {
                chain.proceed(request)
            }
        }
        .addInterceptor(NetworkErrorInterceptor())
        .addInterceptor(SentryNetworkBreadcrumbInterceptor())
        .proxy(Proxy.NO_PROXY)
        .apply {
            if (cache != null) {
                cache(cache)
            }
        }
        .build()

private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

private data class LimitedReadResult(
    val bytes: ByteArray,
    val truncated: Boolean,
)

private fun requestAllowsBody(method: String): Boolean =
    when (method.uppercase()) {
        "POST", "PUT", "PATCH", "DELETE" -> true
        else -> false
    }

private fun Map<String, String>.withoutAcceptEncoding(): Map<String, String> =
    entries
        .filterNot { (key, _) -> key.equals("Accept-Encoding", ignoreCase = true) }
        .associate { (key, value) -> key to value }

private fun Map<String, String>.getHeaderIgnoreCase(name: String): String? =
    entries.firstOrNull { (key, _) -> key.equals(name, ignoreCase = true) }?.value

private fun readAtMostBytes(
    stream: InputStream,
    maxBytes: Int,
    onProgress: () -> Unit = {},
): LimitedReadResult {
    val out = ByteArrayOutputStream(minOf(maxBytes, 16 * 1024))
    val buffer = ByteArray(8 * 1024)
    var remaining = maxBytes
    var truncated = false

    while (remaining > 0) {
        onProgress()
        val read = stream.read(buffer, 0, minOf(buffer.size, remaining))
        if (read <= 0) break
        out.write(buffer, 0, read)
        remaining -= read
    }

    if (remaining == 0) {
        truncated = stream.read() != -1
    }

    return LimitedReadResult(out.toByteArray(), truncated)
}

private fun readResponseBodyLimited(body: ResponseBody?, maxBytes: Int): String {
    if (body == null) return ""
    val charset = body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
    val readResult = body.byteStream().use { stream ->
        readAtMostBytes(stream, maxBytes.coerceAtLeast(0))
    }

    val decoded = try {
        String(readResult.bytes, charset)
    } catch (_: Exception) {
        String(readResult.bytes, Charsets.UTF_8)
    }

    return if (readResult.truncated) "$decoded\n...[truncated]" else decoded
}

private fun readResponseBody(body: ResponseBody?): String =
    readResponseBodyLimited(body, API_RESPONSE_MAX_BYTES)

private suspend fun <T> executeCancellableRequest(
    call: Call,
    transform: (Response) -> T,
): T = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation {
        call.cancel()
    }
    call.enqueue(
        object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!continuation.isActive) return
                val failure = if (call.isCanceled()) {
                    CancellationException("Cancelled HTTP request", e)
                } else {
                    e
                }
                continuation.resumeWith(Result.failure(failure))
            }

            override fun onResponse(call: Call, response: Response) {
                if (!continuation.isActive) {
                    response.close()
                    return
                }
                val result = runCatching {
                    response.use { current -> transform(current) }
                }
                if (!continuation.isActive) return
                val failure = result.exceptionOrNull()
                if (failure != null && call.isCanceled() && failure !is CancellationException) {
                    continuation.resumeWith(Result.failure(CancellationException("Cancelled HTTP request", failure)))
                } else {
                    continuation.resumeWith(result)
                }
            }
        },
    )
}

private suspend fun executeTextRequest(
    method: String,
    url: String,
    headers: Map<String, String> = emptyMap(),
    body: String = "",
): String {
    val normalizedMethod = method.uppercase()
    val sanitizedHeaders = headers.withoutAcceptEncoding()
    val builder = Request.Builder().url(url)
    sanitizedHeaders.forEach { (key, value) ->
        builder.header(key, value)
    }

    val request = if (requestAllowsBody(normalizedMethod)) {
        val contentType = sanitizedHeaders.getHeaderIgnoreCase("Content-Type")
            ?: if (normalizedMethod == "POST") "application/x-www-form-urlencoded" else "application/json"
        // Preserve exact media type and avoid implicit charset rewriting used in signed APIs like MovieBox.
        val requestBody = body.toByteArray(Charsets.UTF_8).toRequestBody(contentType.toMediaType())
        builder.method(normalizedMethod, requestBody)
    } else {
        builder.method(normalizedMethod, null)
    }.build()

    return executeCancellableRequest(addonHttpClient().newCall(request)) { response ->
        val payload = readResponseBodyLimited(response.body, API_RESPONSE_MAX_BYTES)
        if (!response.isSuccessful) {
            error(runBlocking { getString(Res.string.network_request_failed_http, response.code) })
        }
        if (payload.isBlank()) {
            throw IllegalStateException(runBlocking { getString(Res.string.network_empty_response_body) })
        }
        payload
    }
}

actual suspend fun httpGetText(url: String): String =
    executeTextRequest(
        method = "GET",
        url = url,
        headers = mapOf("Accept" to "application/json"),
    )

actual suspend fun httpPostJson(url: String, body: String): String =
    executeTextRequest(
        method = "POST",
        url = url,
        headers = mapOf(
            "Accept" to "application/json",
            "Content-Type" to "application/json",
        ),
        body = body,
    )

actual suspend fun httpGetTextWithHeaders(
    url: String,
    headers: Map<String, String>,
): String =
    executeTextRequest(
        method = "GET",
        url = url,
        headers = mapOf("Accept" to "application/json") + headers,
    )

actual suspend fun httpGetBytesWithHeaders(
    url: String,
    headers: Map<String, String>,
    maxResponseBodyBytes: Int,
): ByteArray {
    val requestJob = currentCoroutineContext()[Job]
    val builder = Request.Builder().url(url)
    headers.withoutAcceptEncoding().forEach { (key, value) ->
        builder.header(key, value)
    }
    return executeCancellableRequest(addonHttpClient().newCall(builder.get().build())) { response ->
        if (!response.isSuccessful) {
            error(runBlocking { getString(Res.string.network_request_failed_http, response.code) })
        }
        val responseBody = response.body
        val contentLength = responseBody.contentLength()
        require(contentLength < 0L || contentLength <= maxResponseBodyBytes.toLong()) {
            "HTTP response exceeds the safe size limit."
        }
        val readResult = responseBody.byteStream().use { stream ->
            readAtMostBytes(
                stream = stream,
                maxBytes = maxResponseBodyBytes.coerceAtLeast(0),
                onProgress = { requestJob?.ensureActive() },
            )
        }
        require(!readResult.truncated) { "HTTP response exceeds the safe size limit." }
        readResult.bytes
    }
}

actual suspend fun httpPostJsonWithHeaders(
    url: String,
    body: String,
    headers: Map<String, String>,
): String =
    executeTextRequest(
        method = "POST",
        url = url,
        headers = mapOf(
            "Accept" to "application/json",
            "Content-Type" to "application/json",
        ) + headers,
        body = body,
    )

actual suspend fun httpRequestRaw(
    method: String,
    url: String,
    headers: Map<String, String>,
    body: String,
    followRedirects: Boolean,
    maxResponseBodyBytes: Int,
    bodyBytes: ByteArray?,
    blockPrivateNetworks: Boolean,
): RawHttpResponse {
    val normalizedMethod = method.uppercase()
    val sanitizedHeaders = headers.withoutAcceptEncoding()
    val builder = Request.Builder().url(url)
    sanitizedHeaders.forEach { (key, value) ->
        builder.header(key, value)
    }

    val request = if (requestAllowsBody(normalizedMethod)) {
        val contentType = sanitizedHeaders.getHeaderIgnoreCase("Content-Type")
            ?: if (normalizedMethod == "POST") "application/x-www-form-urlencoded" else "application/json"
        val requestBody = (bodyBytes ?: body.toByteArray(Charsets.UTF_8)).toRequestBody(contentType.toMediaType())
        builder.method(normalizedMethod, requestBody)
    } else {
        builder.method(normalizedMethod, null)
    }.build()

    val client = if (followRedirects) {
        addonHttpClient()
    } else {
        addonHttpClient().newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }.let { base ->
        // Mew hook: plugin requests drop DNS answers in local/private ranges (DNS rebinding).
        if (blockPrivateNetworks) base.newBuilder().dns(PublicOnlyDns(base.dns)).build() else base
    }

    return executeCancellableRequest(client.newCall(request)) { response ->
        val responseBody = response.body
        val readResult = responseBody?.byteStream()?.use { stream ->
            readAtMostBytes(stream, maxResponseBodyBytes.coerceAtLeast(0))
        } ?: LimitedReadResult(ByteArray(0), truncated = false)
        val charset = responseBody?.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
        val decoded = runCatching { String(readResult.bytes, charset) }
            .getOrElse { String(readResult.bytes, Charsets.UTF_8) }
        RawHttpResponse(
            status = response.code,
            statusText = response.message,
            url = response.request.url.toString(),
            body = if (readResult.truncated) "$decoded\n...[truncated]" else decoded,
            bodyBytes = readResult.bytes,
            headers = response.headers.toMultimap().mapValues { (_, values) ->
                values.joinToString(",")
            }.mapKeys { (name, _) ->
                name.lowercase()
            },
        )
    }
}

/**
 * Mew: resolves through [delegate] and drops answers that [PluginNetworkPolicy] treats as
 * local or private, so a public hostname cannot be pointed at the user's network.
 */
internal class PublicOnlyDns(private val delegate: Dns) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        val answers = delegate.lookup(hostname)
        val allowed = answers.filter { address -> isPublicAddress(address) }
        if (allowed.isEmpty()) {
            throw UnknownHostException("Blocked by Mew plugin network policy: $hostname resolves to a local network address")
        }
        return allowed
    }

    companion object {
        fun isPublicAddress(address: InetAddress): Boolean {
            val literal = address.hostAddress ?: return false
            val url = if (address is Inet6Address) "http://[$literal]/" else "http://$literal/"
            return PluginNetworkPolicy.isAllowed(url)
        }
    }
}
