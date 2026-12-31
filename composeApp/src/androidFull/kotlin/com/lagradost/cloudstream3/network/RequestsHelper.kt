package com.lagradost.cloudstream3.network

import android.content.Context
import com.lagradost.cloudstream3.USER_AGENT
import com.lagradost.nicehttp.Requests
import com.lagradost.nicehttp.ignoreAllSSLErrors
import com.nuvio.app.core.network.ConfiguredDnsOverHttps
import okhttp3.Cache
import okhttp3.Headers
import okhttp3.Headers.Companion.toHeaders
import okhttp3.OkHttpClient
import org.conscrypt.Conscrypt
import java.io.File
import java.io.IOException
import java.security.Security

private val defaultHeaders = mapOf("user-agent" to USER_AGENT)

/**
 * Initializes the NiceHttp global client expected by CloudStream extensions.
 *
 * CloudStream performs this from its Application/Activity lifecycle. Mew hosts
 * the CloudStream runtime inside its own process, so the same initialization
 * must be performed explicitly here.
 */
fun Requests.initClient(context: Context) {
    this.baseClient = buildDefaultClient(context)
}

/** UPSTREAM: MainActivity initializes `insecureApp` with `ignoreSSL = true`. Only use it there. */
fun Requests.initClient(context: Context, ignoreSSL: Boolean = false) {
    this.baseClient = buildDefaultClient(context, ignoreSSL)
}

fun buildDefaultClient(context: Context): OkHttpClient = buildDefaultClient(context, false)

// OkHttp forbids two Cache instances on the same directory (journal corruption), but the
// secure and insecure clients share one cache like upstream. Keep a single process-wide instance.
@Volatile
private var sharedCache: Cache? = null

private fun sharedHttpCache(context: Context): Cache =
    sharedCache ?: synchronized(Requests::class.java) {
        sharedCache ?: Cache(
            directory = File(context.applicationContext.cacheDir, "cloudstream_http_cache"),
            maxSize = 50L * 1024L * 1024L,
        ).also { sharedCache = it }
    }

/** Only use ignoreSSL if you know what you are doing. */
fun buildDefaultClient(context: Context, ignoreSSL: Boolean = false): OkHttpClient {
    // Match CloudStream's Android networking setup. Conscrypt is important for
    // modern TLS interoperability on Android and is installed before OkHttp
    // creates connections.
    runCatching { Security.insertProviderAt(Conscrypt.newProvider(), 1) }

    return OkHttpClient.Builder()
        // UPSTREAM (master 65044cdd): NiceHttp uses enqueue(); a non-IO exception thrown by an
        // extension interceptor (e.g. CloudflareKiller) would otherwise crash the OkHttp
        // dispatcher thread and the whole process instead of failing that one request.
        .addInterceptor { chain ->
            try {
                chain.proceed(chain.request())
            } catch (error: IOException) {
                throw error
            } catch (error: Throwable) {
                throw IOException(error)
            }
        }
        .dns(ConfiguredDnsOverHttps)
        .followRedirects(true)
        .followSslRedirects(true)
        .apply { if (ignoreSSL) ignoreAllSSLErrors() }
        .cache(sharedHttpCache(context))
        .build()
}

fun getHeaders(headers: Map<String, String>, cookie: Map<String, String>): Headers {
    val cookieHeader = if (cookie.isEmpty()) {
        emptyMap()
    } else {
        mapOf("Cookie" to cookie.entries.joinToString(" ") { "${it.key}=${it.value};" })
    }
    return (defaultHeaders + headers + cookieHeader).toHeaders()
}
