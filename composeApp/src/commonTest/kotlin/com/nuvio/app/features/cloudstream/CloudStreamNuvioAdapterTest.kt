package com.nuvio.app.features.cloudstream

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CloudStreamNuvioAdapterTest {
    @Test
    fun convertsSearchAndDetailsWithoutLosingOpaqueProviderData() {
        val providerId = "https://example.com/repo.json#SeriesProvider"
        val search = CloudStreamSearchItem(
            providerId = providerId,
            data = "provider:data:42",
            name = "Example Series",
            type = CloudStreamTvType.TvSeries,
            posterUrl = "https://cdn.example/poster.jpg",
            year = 2026,
        )
        val preview = search.toMetaPreview()
        assertEquals(CloudStreamRouteData(providerId, "provider:data:42"), parseCloudStreamRouteId(preview.id))
        assertEquals("series", preview.type)

        val details = CloudStreamLoadItem(
            providerId = providerId,
            data = search.data,
            name = search.name,
            type = search.type,
            ratingPercent = 87,
            tags = listOf("Drama"),
            episodes = listOf(
                CloudStreamEpisode("episode:2", "Second", season = 1, episode = 2),
                CloudStreamEpisode("episode:1", "First", season = 1, episode = 1),
            ),
        ).toMetaDetails()

        assertEquals("8.7", details.imdbRating)
        assertEquals(listOf(1, 2), details.videos.mapNotNull { it.episode })
        assertEquals(
            CloudStreamRouteData(providerId, "episode:1"),
            parseCloudStreamRouteId(details.videos.first().id),
        )
    }

    @Test
    fun convertsExtractorLinkHeadersAndSubtitlesForPlayer() {
        val stream = CloudStreamPlaybackSource(
            name = "Provider CDN",
            url = "https://video.example/master.m3u8|Origin=https://provider.example",
            quality = 1080,
            referer = "https://provider.example/watch/42",
            headers = mapOf(
                "User-Agent" to "Nuvio Test",
                "Cookie" to "session=opaque",
            ),
            subtitles = listOf(
                CloudStreamSubtitle(
                    url = "https://sub.example/tr.vtt",
                    language = "tr",
                    name = "Türkçe",
                    headers = mapOf("Authorization" to "opaque"),
                ),
            ),
            isHls = true,
        ).toStreamItem(
            providerId = "https://example.com/repo.json#Provider",
            providerName = "Provider",
        )

        assertEquals("hls", stream.streamType)
        assertEquals("https://video.example/master.m3u8", stream.url)
        assertEquals("Provider CDN · 1080p", stream.name)
        assertEquals("https://provider.example", stream.behaviorHints.proxyHeaders?.request?.get("Origin"))
        assertEquals("https://provider.example/watch/42", stream.behaviorHints.proxyHeaders?.request?.get("Referer"))
        assertEquals("session=opaque", stream.behaviorHints.proxyHeaders?.request?.get("Cookie"))
        assertTrue(stream.behaviorHints.notWebReady)
        assertEquals("tr", stream.externalSubtitles.single().language)
        assertEquals("opaque", stream.externalSubtitles.single().headers?.get("Authorization"))
    }

    private val hexHash = "0123456789abcdef0123456789abcdef01234567"
    // RFC4648 base32 encoding of hexHash's 20 bytes.
    private val base32Hash = "AERUKZ4JVPG66AJDIVTYTK6N54ASGRLH"

    @Test
    fun parsesHexMagnetHashAndFileIndex() {
        val parsed = parseCloudStreamMagnet("magnet:?xt=urn:btih:${hexHash.uppercase()}&ix=3&dn=Name")
        assertEquals(hexHash, parsed?.infoHash)
        assertEquals(3, parsed?.fileIdx)
    }

    @Test
    fun parsesBase32MagnetHashToCanonicalHex() {
        val parsed = parseCloudStreamMagnet("magnet:?xt=urn:btih:$base32Hash")
        assertEquals(hexHash, parsed?.infoHash)
        assertNull(parsed?.fileIdx)
    }

    @Test
    fun magnetParserRejectsInvalidAndNonMagnetUrls() {
        assertNull(parseCloudStreamMagnet("https://video.example/movie.mkv"))
        assertNull(parseCloudStreamMagnet("magnet:?xt=urn:btih:not-a-hash"))
        assertNull(parseCloudStreamMagnet("magnet:?dn=NoHash"))
        assertNull(parseCloudStreamMagnet("torrent://$hexHash/1"))
        assertNull(parseCloudStreamMagnet(""))
    }

    @Test
    fun magnetParserDropsInvalidFileIndexButKeepsHash() {
        val parsed = parseCloudStreamMagnet("magnet:?xt=urn:btih:$hexHash&ix=abc")
        assertEquals(hexHash, parsed?.infoHash)
        assertNull(parsed?.fileIdx)
    }

    @Test
    fun torrentMagnetBecomesDebridCandidateWithParsedInfoHash() {
        val stream = CloudStreamPlaybackSource(
            name = "Provider Torrent",
            url = "magnet:?xt=urn:btih:${hexHash.uppercase()}&ix=2",
            isHls = false,
        ).toStreamItem(
            providerId = "https://example.com/repo.json#Provider",
            providerName = "Provider",
        )

        assertEquals(hexHash, stream.infoHash)
        assertEquals(2, stream.fileIdx)
        assertEquals("magnet:?xt=urn:btih:${hexHash.uppercase()}&ix=2", stream.url)
        assertTrue(stream.addonId.startsWith("cloudstream:"))
        assertTrue(stream.isCloudStreamDebridCandidate)
        assertTrue(stream.isAddonDebridCandidate)
    }

    @Test
    fun unparseableMagnetStaysNonCandidate() {
        val stream = CloudStreamPlaybackSource(
            name = "Provider Bad Magnet",
            url = "magnet:?xt=urn:btih:xyz",
            isHls = false,
        ).toStreamItem(
            providerId = "https://example.com/repo.json#Provider",
            providerName = "Provider",
        )

        assertNull(stream.infoHash)
        assertNull(stream.fileIdx)
        assertFalse(stream.isCloudStreamDebridCandidate)
        assertFalse(stream.isAddonDebridCandidate)
    }

    @Test
    fun infersCloudStreamTypeFromUrlWhenProviderDoesNotFlagIt() {
        val stream = CloudStreamPlaybackSource(
            name = "Provider HLS",
            url = "https://video.example/play?format=m3u8&token=opaque",
            isHls = false,
        ).toStreamItem(
            providerId = "https://example.com/repo.json#Provider",
            providerName = "Provider",
        )

        assertEquals("hls", stream.streamType)
    }

    @Test
    fun doesNotDisplayCloudStreamUnknownQualityAs400p() {
        val stream = CloudStreamPlaybackSource(
            name = "Provider HLS",
            url = "https://video.example/master.m3u8",
            quality = 400,
            isHls = true,
        ).toStreamItem(
            providerId = "https://example.com/repo.json#Provider",
            providerName = "Provider",
        )

        assertEquals("Provider HLS", stream.name)
    }

    @Test
    fun installActionsAndCompatibilityAreExplicit() {
        val kick = metadata(
            repository = "https://raw.githubusercontent.com/Kraptor123/cs-kraptor/master/repo.json",
            internalName = "KickTR",
            version = 2,
        )
        val installed = CloudStreamInstalledPlugin(
            metadata = kick,
            installedVersion = 1,
            enabled = true,
            verified = true,
            compatibility = CloudStreamCompatibilityResolver.resolve(kick),
            installedAtEpochMs = 1L,
        )

        assertEquals(CloudStreamInstallAction.Install, kick.installAction(null))
        assertEquals(CloudStreamInstallAction.Update, kick.installAction(installed))
        assertTrue(CloudStreamCompatibilityResolver.resolve(kick).isRunnable)

        val unsupported = metadata("https://example.com/repo.json", "DexOnly", 1)
        assertFalse(CloudStreamCompatibilityResolver.resolve(unsupported).isRunnable)
        assertEquals(
            CloudStreamRuntimeKind.UnsupportedAndroidDex,
            CloudStreamCompatibilityResolver.resolve(unsupported).runtimeKind,
        )
    }

    private fun metadata(repository: String, internalName: String, version: Int) = CloudStreamPluginMetadata(
        id = CloudStreamPluginId(repository, internalName),
        repositoryManifestUrl = repository,
        packageUrl = "https://example.com/$internalName.cs3",
        status = CloudStreamPluginStatus.Ok,
        version = version,
        name = internalName,
        internalName = internalName,
        authors = emptyList(),
        description = null,
        fileSize = null,
        projectUrl = null,
        language = null,
        tvTypes = emptyList(),
        rawTvTypes = emptyList(),
        iconUrl = null,
        apiVersion = 1,
        fileHash = null,
    )

    @Test
    fun detailsCarryProviderCastRuntimeLogoAndRating() {
        val details = CloudStreamLoadItem(
            providerId = "https://example.com/repo.json#MovieProvider",
            data = "movie:7",
            name = "Example Movie",
            type = CloudStreamTvType.Movie,
            logoUrl = "https://cdn.example/logo.png",
            durationMinutes = 142,
            contentRating = "PG-13",
            cast = listOf(
                CloudStreamCastMember("Jane Doe", character = "Lead", photoUrl = "https://cdn.example/jane.jpg"),
                CloudStreamCastMember("John Roe"),
            ),
        ).toMetaDetails()

        assertEquals("https://cdn.example/logo.png", details.logo)
        assertEquals("142 min", details.runtime)
        assertEquals("PG-13", details.ageRating)
        assertEquals(listOf("Jane Doe", "John Roe"), details.cast.map { it.name })
        assertEquals("Lead", details.cast.first().role)
        assertEquals("https://cdn.example/jane.jpg", details.cast.first().photo)
        assertEquals(null, details.cast.last().photo)
    }

    @Test
    fun movieDetailsIdIsRequestedRouteWhileVideoKeepsPlaybackData() {
        val providerId = "https://example.com/repo.json#MovieProvider"
        val search = CloudStreamSearchItem(
            providerId = providerId,
            data = "https://provider.example/movie/42",
            name = "Example Movie",
            type = CloudStreamTvType.Movie,
        )
        val preview = search.toMetaPreview()
        // For a movie the load item's data is the provider dataUrl (playback route),
        // which differs from the search data the user tapped.
        val details = CloudStreamLoadItem(
            providerId = providerId,
            data = "https://cdn.example/play/42?id=playback-token",
            name = search.name,
            type = search.type,
        ).toMetaDetails(requestedRouteId = preview.id)

        assertEquals(preview.id, details.id)
        assertEquals(
            CloudStreamRouteData(providerId, "https://cdn.example/play/42?id=playback-token"),
            parseCloudStreamRouteId(details.videos.single().id),
        )
    }

    @Test
    fun routeIdRoundTripsEmptyProviderData() {
        val providerId = "https://example.com/repo.json#Provider"

        assertEquals(
            CloudStreamRouteData(providerId, ""),
            parseCloudStreamRouteId(cloudStreamRouteId(providerId, "")),
        )
        // A route without a provider is still rejected.
        assertNull(parseCloudStreamRouteId(cloudStreamRouteId("", "data")))
    }

    @Test
    fun fileNameHintKeepsTheProviderContainer() {
        assertEquals(
            "movie.mkv",
            downloadFileNameHintFromUrl("https://cdn.example/movie.mkv?token=1"),
        )
        assertEquals(
            "episode.mp4",
            downloadFileNameHintFromUrl("https://cdn.example/episode.mp4"),
        )
        // Extensionless links keep the default container.
        assertNull(downloadFileNameHintFromUrl("https://cdn.example/play/42"))
        assertNull(downloadFileNameHintFromUrl("https://cdn.example/"))
    }

    @Test
    fun liveDetailsUseProviderTitleInsteadOfHardcodedLabel() {
        val details = CloudStreamLoadItem(
            providerId = "https://example.com/repo.json#LiveProvider",
            data = "live:1",
            name = "News Channel",
            type = CloudStreamTvType.Live,
        ).toMetaDetails()

        assertEquals("News Channel", details.videos.single().title)
    }
}
