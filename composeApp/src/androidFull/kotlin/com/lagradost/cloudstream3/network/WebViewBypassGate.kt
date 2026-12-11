package com.lagradost.cloudstream3.network

import com.nuvio.app.core.logging.InAppLogger
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.Semaphore
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import okhttp3.Response

/**
 * Shared bound + serialization for CloudStream bypass interceptors (CloudflareKiller,
 * DdosGuardKiller).
 *
 * Both interceptors historically ran their bypass inside an unbounded `runBlocking` on an
 * OkHttp dispatcher thread: a wedged WebView (or a hung cookie fetch) could hold that thread
 * forever. [runBounded] therefore runs the bypass on a pooled worker thread and waits at
 * most [BYPASS_TIMEOUT_MS] for it; on timeout the attempt is abandoned (worker interrupted,
 * future cancelled) and the caller falls back to proceeding with the original request
 * (no clearance), so normal HTTP error handling continues instead of hanging the dispatcher.
 *
 * A single-permit semaphore serializes bypasses: at most one WebView bypass runs at a time.
 * Callers that cannot acquire the permit within [BYPASS_TIMEOUT_MS] skip the bypass and
 * proceed without clearance. Note the worst case wait is therefore 2x the timeout
 * (slot wait + execution), after which the interceptor always proceeds.
 *
 * Abandon semantics: the permit is released in `finally` on every acquired path — including
 * timeout-abandon — so the next attempt can run immediately. An abandoned ("zombie") task
 * may still be unwinding on its pooled thread, so the pool has a spare thread ([MAX_THREADS])
 * for that next attempt instead of queueing behind the zombie. The response a zombie
 * eventually produces is closed rather than leaked: [CompletableFuture.whenComplete] (and
 * the worker wrapper, for the cancel race) closes it when [AtomicBoolean] `abandoned` is set.
 */
internal object WebViewBypassGate {
    /** Hard timeout for one bypass attempt, and for waiting for the bypass slot. */
    const val BYPASS_TIMEOUT_MS = 30_000L

    private const val MAX_THREADS = 2
    private const val KEEP_ALIVE_SECONDS = 30L

    private val bypassSemaphore = Semaphore(1, true)
    private val bypassThreadCounter = AtomicInteger(0)
    private val bypassExecutor = ThreadPoolExecutor(
        0,
        MAX_THREADS,
        KEEP_ALIVE_SECONDS,
        TimeUnit.SECONDS,
        SynchronousQueue(),
        ThreadFactory { runnable ->
            Thread(runnable, "cloudstream-bypass-worker-${bypassThreadCounter.incrementAndGet()}").apply {
                isDaemon = true
            }
        },
    )

    /**
     * Runs [block] (a blocking bypass lambda) serialized and bounded by [BYPASS_TIMEOUT_MS].
     * Returns null when the slot was not acquired in time, the bypass timed out, was
     * interrupted, or threw; callers should then proceed with the original request.
     *
     * When [T] is a [Response], a response produced after abandonment (timeout/interrupt)
     * is closed, never handed out and never leaked.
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
            val abandoned = AtomicBoolean(false)
            val workerThread = AtomicReference<Thread?>(null)
            val future = CompletableFuture<T>()
            try {
                bypassExecutor.execute {
                    workerThread.set(Thread.currentThread())
                    // Pooled threads are reused after abandoned attempts interrupted them;
                    // drain any stale interrupt flag so it cannot poison this task.
                    Thread.interrupted()
                    try {
                        val result = block()
                        if (abandoned.get()) {
                            // Abandoned while running (timeout/interrupt): nobody will
                            // consume this result. Close a late Response; complete() lets
                            // whenComplete settle (it also closes, OkHttp close is idempotent).
                            (result as? Response)?.close()
                            future.complete(result)
                        } else if (!future.complete(result)) {
                            // Lost the race with cancel(true) on abandon: future already
                            // settled, so whenComplete will not see this response. Close it.
                            (result as? Response)?.close()
                        }
                    } catch (error: Throwable) {
                        future.completeExceptionally(error)
                    }
                }
            } catch (error: RejectedExecutionException) {
                InAppLogger.warn(
                    "CloudStream/Bypass",
                    "$name bypass rejected: both bypass threads busy with abandoned attempts; " +
                        "proceeding without clearance",
                )
                return null
            }
            // Late completions after abandonment close their Response instead of leaking
            // it. On the exception path resp is null (block threw), so nothing to close.
            future.whenComplete { resp, _ ->
                if (abandoned.get()) (resp as? Response)?.close()
            }
            return try {
                future.get(BYPASS_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            } catch (error: TimeoutException) {
                abandoned.set(true)
                // Race: the task completed just as the timeout fired, before `abandoned`
                // was set, so whenComplete already ran with abandoned=false. Close here.
                // If completion lands after this check, the wrapper/whenComplete close it.
                if (future.isDone && !future.isCompletedExceptionally && !future.isCancelled) {
                    (future.getNow(null) as? Response)?.close()
                }
                workerThread.get()?.interrupt()
                future.cancel(true)
                InAppLogger.warn(
                    "CloudStream/Bypass",
                    "$name bypass timed out after ${BYPASS_TIMEOUT_MS}ms; proceeding without clearance",
                )
                null
            } catch (error: InterruptedException) {
                abandoned.set(true)
                if (future.isDone && !future.isCompletedExceptionally && !future.isCancelled) {
                    (future.getNow(null) as? Response)?.close()
                }
                workerThread.get()?.interrupt()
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
            // Released on every acquired path, including timeout-abandon: the next attempt
            // proceeds on the pool's spare thread while any zombie unwinds (its late
            // Response is closed per above).
            bypassSemaphore.release()
        }
    }
}
