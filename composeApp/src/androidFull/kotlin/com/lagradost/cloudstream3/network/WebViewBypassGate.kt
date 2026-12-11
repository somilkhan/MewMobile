package com.lagradost.cloudstream3.network

import com.nuvio.app.core.logging.InAppLogger
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Shared bound + serialization for CloudStream bypass interceptors (CloudflareKiller,
 * DdosGuardKiller).
 *
 * Both interceptors historically ran their bypass inside an unbounded `runBlocking` on an
 * OkHttp dispatcher thread: a wedged WebView (or a hung cookie fetch) could hold that thread
 * forever. [runBounded] therefore runs the bypass on a single worker thread and waits at
 * most [BYPASS_TIMEOUT_MS] for it; on timeout the future is cancelled/interrupted and the
 * caller falls back to proceeding with the original request (no clearance), so normal HTTP
 * error handling continues instead of hanging the dispatcher.
 *
 * A single-permit semaphore also serializes bypasses: at most one WebView bypass runs at a
 * time. Callers that cannot acquire the permit within [BYPASS_TIMEOUT_MS] skip the bypass
 * and proceed without clearance. Note the worst case wait is therefore 2x the timeout
 * (slot wait + execution), after which the interceptor always proceeds.
 */
internal object WebViewBypassGate {
    /** Hard timeout for one bypass attempt, and for waiting for the bypass slot. */
    const val BYPASS_TIMEOUT_MS = 30_000L

    private val bypassSemaphore = Semaphore(1, true)
    private val bypassExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "cloudstream-bypass").apply { isDaemon = true }
    }

    /**
     * Runs [block] (a blocking bypass lambda) serialized and bounded by [BYPASS_TIMEOUT_MS].
     * Returns null when the slot was not acquired in time, the bypass timed out, was
     * interrupted, or threw; callers should then proceed with the original request.
     */
    fun <T> runBounded(name: String, block: () -> T): T? {
        val acquired = try {
            bypassSemaphore.tryAcquire(BYPASS_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        } catch (error: InterruptedException) {
            Thread.currentThread().interrupt()
            InAppLogger.warn(
                "CloudStream/Bypass",
                "$name bypass skipped: interrupted while waiting for the bypass slot",
            )
            return null
        }
        if (!acquired) {
            InAppLogger.warn(
                "CloudStream/Bypass",
                "$name bypass skipped: no bypass slot within ${BYPASS_TIMEOUT_MS}ms; proceeding without clearance",
            )
            return null
        }
        try {
            val future = bypassExecutor.submit(Callable { block() })
            return try {
                future.get(BYPASS_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            } catch (error: TimeoutException) {
                future.cancel(true)
                InAppLogger.warn(
                    "CloudStream/Bypass",
                    "$name bypass timed out after ${BYPASS_TIMEOUT_MS}ms; proceeding without clearance",
                )
                null
            } catch (error: InterruptedException) {
                future.cancel(true)
                Thread.currentThread().interrupt()
                InAppLogger.warn(
                    "CloudStream/Bypass",
                    "$name bypass interrupted; proceeding without clearance",
                )
                null
            } catch (error: ExecutionException) {
                InAppLogger.warn(
                    "CloudStream/Bypass",
                    "$name bypass failed (${error.cause?.message ?: error.message}); proceeding without clearance",
                )
                null
            }
        } finally {
            bypassSemaphore.release()
        }
    }
}
