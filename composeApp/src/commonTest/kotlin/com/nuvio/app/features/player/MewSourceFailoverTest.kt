package com.nuvio.app.features.player

import com.nuvio.app.features.streams.StreamAutoPlayEvaluation
import com.nuvio.app.features.streams.StreamItem
import com.nuvio.app.features.streams.withSessionFailedSourcesLast
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MewSourceFailoverTest {
    private fun link(addon: String, url: String) =
        StreamItem(name = url, url = url, addonName = addon, addonId = addon)

    @Test
    fun httpStatusErrorsSkipTheEngineSwitch() {
        assertEquals(MewPlaybackFailureKind.HttpStatus, classifyMewPlaybackFailure("HTTP 500 [ERROR_CODE_IO_BAD_HTTP_STATUS]\n\nThe server is unavailable."))
        assertEquals(MewPlaybackFailureKind.HttpStatus, classifyMewPlaybackFailure("http: HTTP error 403 Forbidden"))
        assertEquals(MewPlaybackFailureKind.Other, classifyMewPlaybackFailure("Source error: invalid content [ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED]"))
        assertEquals(MewPlaybackFailureKind.Other, classifyMewPlaybackFailure("HTTP 206"))
        assertEquals(MewPlaybackFailureKind.Other, classifyMewPlaybackFailure(null))
    }

    @Test
    fun nextCandidatePrefersSameProviderThenOthersAndSkipsTriedAndFailed() {
        val failed = link("Bollyflix", "https://a.workers.dev/1")
        val sameDead = link("Bollyflix", "https://transfer.it/2")
        val sameGood = link("Bollyflix", "https://cdn.example/3")
        val other = link("MoviesDrive", "https://md.example/4")
        val streams = listOf(failed, other, sameDead, sameGood)
        val tried = setOfNotNull(failed.mewFailoverKey())
        val sessionFailed = setOf(sameDead.url)

        val first = mewNextFailoverCandidate(streams, "Bollyflix", failed.url!!, tried, { it.url in sessionFailed })
        assertEquals(sameGood, first)

        val afterSame = mewNextFailoverCandidate(
            streams, "Bollyflix", failed.url!!, tried + setOfNotNull(sameGood.mewFailoverKey()), { it.url in sessionFailed },
        )
        assertEquals(other, afterSame)

        // Links that failed this session are still a last resort.
        val lastResort = mewNextFailoverCandidate(
            streams, "Bollyflix", failed.url!!,
            tried + setOfNotNull(sameGood.mewFailoverKey(), other.mewFailoverKey()), { it.url in sessionFailed },
        )
        assertEquals(sameDead, lastResort)
    }

    @Test
    fun providerThatKeepsFailingIsRotatedOut() {
        // Device E2E: every Bollyflix link was a workers.dev mirror answering HTTP 500.
        val b = (1..6).map { link("Bollyflix", "https://w$it.workers.dev/f") }
        val md = link("MoviesDrive", "https://md.example/1")
        val cs = link("CineStream", "https://cs.example/1")
        val streams = b + md + cs
        val tried = b.take(2).mapNotNull { it.mewFailoverKey() }.toSet()

        // One Bollyflix failure: still the same provider first.
        assertEquals(
            b[2],
            mewNextFailoverCandidate(streams, "Bollyflix", b[1].url!!, tried, { false }, providerFailures = mapOf("Bollyflix" to 1)),
        )
        // Two failures: rotate to the providers with the fewest failures, in list order.
        assertEquals(
            md,
            mewNextFailoverCandidate(streams, "Bollyflix", b[1].url!!, tried, { false }, providerFailures = mapOf("Bollyflix" to 2)),
        )
        assertEquals(
            cs,
            mewNextFailoverCandidate(
                streams, "MoviesDrive", md.url!!, tried + setOfNotNull(md.mewFailoverKey()), { false },
                providerFailures = mapOf("Bollyflix" to 2, "MoviesDrive" to 1),
            ),
        )
    }

    @Test
    fun nothingLeftReturnsNull() {
        val only = link("Bollyflix", "https://a.workers.dev/1")
        assertNull(mewNextFailoverCandidate(listOf(only), "Bollyflix", only.url!!, emptySet(), { false }))
    }

    @Test
    fun autoPlayRanksSessionFailedLinksLast() {
        val dead = link("Bollyflix", "https://a.workers.dev/1")
        val good = link("Bollyflix", "https://cdn.example/3")
        val evaluation = StreamAutoPlayEvaluation(stream = dead, readyStreams = listOf(dead, good))
        val ranked = evaluation.withSessionFailedSourcesLast { it == dead }
        assertEquals(good, ranked.stream)
        assertEquals(listOf(good, dead), ranked.readyStreams)
        assertEquals(evaluation, evaluation.withSessionFailedSourcesLast { false })
    }
}
