package com.lagradost.cloudstream3.network

import androidx.annotation.AnyThread
import com.lagradost.cloudstream3.app
import com.lagradost.nicehttp.Requests
import com.lagradost.nicehttp.cookies
import kotlinx.coroutines.runBlocking
import java.util.Collections
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/** Binary-compatible DDoS-Guard interceptor expected by standard CloudStream plugins. */
@AnyThread
class DdosGuardKiller(private val alwaysBypass: Boolean) : Interceptor {
    val savedCookiesMap: MutableMap<String, Map<String, String>> =
        Collections.synchronizedMap(mutableMapOf())

    @Volatile
    private var ddosBypassPath: String? = null

    // Requests() builds a fresh bare OkHttpClient per instance (NiceHttp default
    // constructor), so reuse one lazy instance instead of constructing per bypass.
    // Active bypasses are serialized by WebViewBypassGate; an abandoned attempt may
    // briefly overlap the next one on the gate's spare thread, and the shared client
    // (OkHttp) is thread-safe for that overlap.
    private val sharedRequests by lazy { Requests() }

    override fun intercept(chain: Interceptor.Chain): Response = runBlocking {
        val request = chain.request()
        if (alwaysBypass) return@runBlocking bypassWithTimeout(request) ?: chain.proceed(request)
        val response = chain.proceed(request)
        if (response.code == 403) {
            response.close()
            bypassWithTimeout(request) ?: chain.proceed(request)
        } else {
            response
        }
    }

    /**
     * Bounded + serialized bypass: on timeout/no slot/failure the gate returns null and
     * the caller proceeds with the original request instead of hanging the dispatcher.
     */
    private fun bypassWithTimeout(request: Request): Response? =
        WebViewBypassGate.runBounded("DdosGuardKiller") {
            runBlocking { bypassDdosGuard(request) }
        }

    private suspend fun bypassDdosGuard(request: Request): Response {
        ddosBypassPath = ddosBypassPath ?: Regex("'(.*?)'").find(
            app.get("https://check.ddos-guard.net/check.js").text,
        )?.groupValues?.getOrNull(1)

        val cookies = savedCookiesMap[request.url.host]
            ?: sharedRequests.get(
                request.url.scheme + "://" + request.url.host + ddosBypassPath.orEmpty(),
            ).cookies.also { savedCookiesMap[request.url.host] = it }
        val headers = getHeaders(request.headers.toMap(), cookies + request.cookies)
        return app.baseClient.newCall(request.newBuilder().headers(headers).build()).execute()
    }
}
