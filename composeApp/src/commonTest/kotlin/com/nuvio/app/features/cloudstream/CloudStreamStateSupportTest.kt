package com.nuvio.app.features.cloudstream

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CloudStreamStateSupportTest {
    // ---- enabled state after install ---------------------------------------

    @Test
    fun firstInstallActivatesPluginLikeUpstream() {
        // Regression: tapping Install left the plugin disabled, so it showed
        // "Installed" but never ran in search or stream fan-out.
        assertTrue(cloudStreamEnabledAfterInstall(wasInstalled = false, currentEnabled = false))
    }

    @Test
    fun updateOrReinstallKeepsUserChoice() {
        assertFalse(cloudStreamEnabledAfterInstall(wasInstalled = true, currentEnabled = false))
        assertTrue(cloudStreamEnabledAfterInstall(wasInstalled = true, currentEnabled = true))
    }

    // ---- TTL + LRU cache ----------------------------------------------------

    @Test
    fun cacheExpiresEntriesAfterTtl() {
        var now = 1_000L
        val cache = CloudStreamTtlLruCache<String, String>(maxEntries = 4, ttlMs = 100L, now = { now })
        cache.put("a", "A")
        now = 1_099L
        assertEquals("A", cache.get("a"))
        now = 1_100L
        assertNull(cache.get("a"))
        assertEquals(0, cache.size)
    }

    @Test
    fun cacheEvictsLeastRecentlyUsedEntry() {
        val cache = CloudStreamTtlLruCache<String, Int>(maxEntries = 2, ttlMs = 1_000L, now = { 0L })
        cache.put("a", 1)
        cache.put("b", 2)
        assertEquals(1, cache.get("a")) // "a" becomes most recent
        cache.put("c", 3)
        assertNull(cache.get("b"))
        assertEquals(1, cache.get("a"))
        assertEquals(3, cache.get("c"))
    }

    @Test
    fun cachePutAllStoresOneValueUnderEveryKeyAndClearEmpties() {
        val cache = CloudStreamTtlLruCache<String, String>(maxEntries = 8, ttlMs = 1_000L, now = { 0L })
        cache.putAll(listOf("request", "canonical"), "links")
        assertEquals("links", cache.get("request"))
        assertEquals("links", cache.get("canonical"))
        cache.clear()
        assertEquals(0, cache.size)
        assertNull(cache.get("request"))
    }

    // ---- State writer -------------------------------------------------------

    private class ManualScheduler {
        val queued = mutableListOf<() -> Unit>()
        fun schedule(task: () -> Unit) {
            queued += task
        }
        fun runAll() {
            while (queued.isNotEmpty()) queued.removeAt(0).invoke()
        }
    }

    @Test
    fun writerConflatesPerProfileWithoutLosingOtherProfiles() {
        val scheduler = ManualScheduler()
        val written = mutableListOf<Pair<Int, String>>()
        val writer = CloudStreamStateWriter<String>(scheduler::schedule, { id, value -> written += id to value })

        writer.submit(1, "p1-a")
        writer.submit(1, "p1-b")
        writer.submit(2, "p2-a")
        assertTrue(writer.hasPending(1))
        scheduler.runAll()

        assertEquals(listOf(1 to "p1-b", 2 to "p2-a"), written)
        assertFalse(writer.hasPending(1))
        assertFalse(writer.hasPending(2))
    }

    @Test
    fun writerSchedulesOneDrainAndPicksUpLaterSubmits() {
        val scheduler = ManualScheduler()
        val written = mutableListOf<String>()
        val writer = CloudStreamStateWriter<String>(scheduler::schedule, { _, value -> written += value })

        writer.submit(1, "a")
        writer.submit(1, "b")
        assertEquals(1, scheduler.queued.size)
        scheduler.runAll()
        writer.submit(1, "c")
        scheduler.runAll()

        assertEquals(listOf("b", "c"), written)
    }

    @Test
    fun flushWritesSynchronouslyAndScheduledDrainDoesNotRewriteOlderSnapshot() {
        val scheduler = ManualScheduler()
        val written = mutableListOf<String>()
        val writer = CloudStreamStateWriter<String>(scheduler::schedule, { _, value -> written += value })

        writer.submit(1, "new")
        writer.flush()
        assertEquals(listOf("new"), written)
        scheduler.runAll() // the drain scheduled by submit finds nothing left
        assertEquals(listOf("new"), written)
    }

    @Test
    fun discardPendingAndRunDropsQueuedWritesSoAWipeIsNotUndone() {
        val scheduler = ManualScheduler()
        val storage = mutableMapOf<Int, String>()
        val writer = CloudStreamStateWriter<String>(scheduler::schedule, { id, value -> storage[id] = value })

        writer.submit(1, "before-sign-out")
        writer.discardPendingAndRun { storage.clear() }
        scheduler.runAll()
        assertTrue(storage.isEmpty())

        writer.submit(1, "after-sign-out")
        scheduler.runAll()
        assertEquals("after-sign-out", storage[1])
    }

    @Test
    fun writerFallsBackToInlineWriteWhenSchedulerRejects() {
        val written = mutableListOf<String>()
        val writer = CloudStreamStateWriter<String>(
            schedule = { throw IllegalStateException("rejected") },
            write = { _, value -> written += value },
        )
        writer.submit(1, "a")
        assertEquals(listOf("a"), written)
    }

    @Test
    fun writeFailureIsReportedAndDoesNotBlockLaterWrites() {
        val scheduler = ManualScheduler()
        val failures = mutableListOf<Throwable>()
        var fail = true
        val written = mutableListOf<String>()
        val writer = CloudStreamStateWriter<String>(
            schedule = scheduler::schedule,
            write = { _, value -> if (fail) error("disk full") else written += value },
            onWriteFailure = { failures += it },
        )
        writer.submit(1, "a")
        scheduler.runAll()
        fail = false
        writer.submit(1, "b")
        scheduler.runAll()
        assertEquals(1, failures.size)
        assertEquals(listOf("b"), written)
    }

    // ---- Repository refresh merge ------------------------------------------

    private val repo = "https://a.example/repo.json"
    private val otherRepo = "https://b.example/repo.json"

    @Test
    fun refreshKeepsInstalledPluginsThatTheRepositoryStoppedListing() {
        val current = listOf(
            plugin(repo, "kept", installed = true, enabled = true),
            plugin(repo, "gone", installed = false, enabled = false),
            plugin(repo, "listed", installed = true, enabled = true),
            plugin(otherRepo, "other", installed = true, enabled = true),
        )
        val merged = mergeCloudStreamRepositoryRefresh(
            current = current,
            repositoryUrl = repo,
            refreshed = listOf(metadata(repo, "listed", version = 2)),
            resolveCompatibility = { runnableCompatibility },
        )
        val byId = merged.associateBy { it.metadata.internalName }

        assertEquals(setOf("kept", "listed", "other"), byId.keys)
        assertTrue(byId.getValue("kept").delisted)
        assertTrue(byId.getValue("kept").isRunnable, "a delisted install keeps working like upstream")
        assertFalse(byId.getValue("kept").hasUpdate)
        assertFalse(byId.getValue("listed").delisted)
        assertEquals(2, byId.getValue("listed").metadata.version)
        assertTrue(byId.getValue("listed").hasUpdate)
    }

    @Test
    fun refreshRelistingClearsDelistedFlag() {
        val current = listOf(plugin(repo, "x", installed = true, enabled = true).copy(delisted = true))
        val merged = mergeCloudStreamRepositoryRefresh(current, repo, listOf(metadata(repo, "x")), { runnableCompatibility })
        assertFalse(merged.single().delisted)
    }

    @Test
    fun refreshKeepsEnableIntentWhenPluginGoesDownAndRestoresItWhenBackUp() {
        val current = listOf(plugin(repo, "x", installed = true, enabled = true))
        val down = mergeCloudStreamRepositoryRefresh(
            current, repo, listOf(metadata(repo, "x", status = CloudStreamPluginStatus.Down)), { runnableCompatibility },
        ).single()
        assertTrue(down.enabled, "user intent survives a Down status")
        assertFalse(down.isRunnable)
        assertEquals(listOf("x"), cloudStreamPluginsThatStoppedRunning(current, listOf(down)).map { it.metadata.internalName })

        val up = mergeCloudStreamRepositoryRefresh(listOf(down), repo, listOf(metadata(repo, "x")), { runnableCompatibility }).single()
        assertTrue(up.isRunnable)
        assertTrue(cloudStreamPluginsThatStoppedRunning(listOf(down), listOf(up)).isEmpty())
    }

    @Test
    fun stoppedRunningIncludesRemovedPluginsOnly() {
        val a = plugin(repo, "a", installed = true, enabled = true)
        val b = plugin(repo, "b", installed = true, enabled = true)
        val disabledBefore = plugin(repo, "c", installed = true, enabled = false)
        val stopped = cloudStreamPluginsThatStoppedRunning(listOf(a, b, disabledBefore), listOf(a))
        assertEquals(listOf("b"), stopped.map { it.metadata.internalName })
    }

    // ---- Version / runnable semantics ---------------------------------------

    @Test
    fun alwaysUpdateVersionTriggersAutomaticUpdateButNotUpdateBadge() {
        val item = plugin(repo, "x", installed = true, enabled = true, version = CLOUDSTREAM_PLUGIN_VERSION_ALWAYS_UPDATE)
            .copy(installedVersion = CLOUDSTREAM_PLUGIN_VERSION_ALWAYS_UPDATE)
        assertTrue(item.needsAutomaticUpdate)
        assertFalse(item.hasUpdate)
        assertFalse(item.copy(delisted = true).needsAutomaticUpdate)
    }

    @Test
    fun automaticUpdateFollowsNewerVersionOnly() {
        val current = plugin(repo, "x", installed = true, enabled = true, version = 3).copy(installedVersion = 3)
        assertFalse(current.needsAutomaticUpdate)
        assertTrue(current.copy(metadata = current.metadata.copy(version = 4)).needsAutomaticUpdate)
        assertFalse(current.copy(installedVersion = null).needsAutomaticUpdate)
    }

    @Test
    fun downPluginIsNotRunnableButKeepsEnabledIntent() {
        val item = plugin(repo, "x", installed = true, enabled = true, status = CloudStreamPluginStatus.Down)
        assertTrue(item.enabled)
        assertFalse(item.isRunnable)
        assertTrue(item.copy(metadata = item.metadata.copy(status = CloudStreamPluginStatus.Ok)).isRunnable)
    }

    @Test
    fun parserKeepsAlwaysUpdateVersionAndCoercesOtherNegatives() {
        val plugins = CloudStreamRepositoryParser.parsePluginList(
            repositoryManifestUrl = "https://example.com/repo.json",
            pluginListUrl = "https://example.com/plugins.json",
            payload = """
                [
                  {"url":"A.cs3","internalName":"A","name":"A","version":-1,"status":1},
                  {"url":"B.cs3","internalName":"B","name":"B","version":-5,"status":1}
                ]
            """.trimIndent(),
        ).associateBy { it.internalName }
        assertEquals(CLOUDSTREAM_PLUGIN_VERSION_ALWAYS_UPDATE, plugins.getValue("A").version)
        assertEquals(0, plugins.getValue("B").version)
    }

    // ---- helpers ------------------------------------------------------------

    private val runnableCompatibility = CloudStreamCompatibility(
        runtimeKind = CloudStreamRuntimeKind.PrecompiledCrossPlatformAdapter,
        platformSupport = CloudStreamPlatformSupport.AndroidAndIos,
        reason = "test",
    )

    private fun metadata(
        repositoryUrl: String,
        name: String,
        version: Int = 1,
        status: CloudStreamPluginStatus = CloudStreamPluginStatus.Ok,
    ) = CloudStreamPluginMetadata(
        id = CloudStreamPluginId(repositoryUrl, name),
        repositoryManifestUrl = repositoryUrl,
        packageUrl = "https://example.com/$name.cs3",
        status = status,
        version = version,
        name = name,
        internalName = name,
        authors = emptyList(),
        description = null,
        fileSize = null,
        projectUrl = null,
        language = "en",
        tvTypes = emptyList(),
        rawTvTypes = emptyList(),
        iconUrl = null,
        apiVersion = 1,
        fileHash = null,
        fileHashUnparseable = false,
    )

    private fun plugin(
        repositoryUrl: String,
        name: String,
        installed: Boolean,
        enabled: Boolean,
        version: Int = 1,
        status: CloudStreamPluginStatus = CloudStreamPluginStatus.Ok,
    ) = CloudStreamPluginItem(
        metadata = metadata(repositoryUrl, name, version, status),
        compatibility = runnableCompatibility,
        installedVersion = if (installed) 1 else null,
        installedAtEpochMs = if (installed) 1L else 0L,
        enabled = enabled,
        verified = installed,
    )
}
