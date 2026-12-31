package com.nuvio.app.features.streams

import com.nuvio.app.features.cloudstream.CloudStreamEpisode
import com.nuvio.app.features.cloudstream.CloudStreamRouteData
import com.nuvio.app.features.cloudstream.CloudStreamSearchItem
import com.nuvio.app.features.cloudstream.CloudStreamLoadItem
import com.nuvio.app.features.cloudstream.CloudStreamTvType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CloudStreamMatchTest {
    @Test
    fun yearVariantIsASecondRoundAfterThePlainTitle() {
        val request = CloudStreamSearchRequest(
            title = "Example Show",
            aliases = listOf("Example"),
            type = "series",
            year = 2024,
            season = 1,
            episode = 2,
        )

        assertEquals(
            listOf(
                listOf("Example Show", "Example Show 2024"),
                listOf("Example", "Example 2024"),
            ),
            request.searchQueryRounds(),
        )
    }

    @Test
    fun withoutAYearEachTitleHasOneRound() {
        val request = CloudStreamSearchRequest(
            title = "Example Show",
            type = "movie",
            year = null,
            season = null,
            episode = null,
        )

        assertEquals(listOf(listOf("Example Show")), request.searchQueryRounds())
    }

    @Test
    fun movieDetailsRouteIsNotPassedVerbatimToLoadLinks() {
        // Regression: Play/Resume on a movie details page used videoId == meta.id (the
        // provider page URL) and Mew called loadLinks(pageUrl). Providers such as Bollyflix
        // parse JSON link data there and threw; upstream always loadLinks(dataUrl).
        val route = CloudStreamRouteData("repo#Bollyflix", "https://provider.example/movie/")
        val metaId = "cloudstream:route-id"
        assertTrue(isCloudStreamDetailsRoute(route, videoId = metaId, parentMetaId = metaId))
        val detailsGroup = CloudStreamProviderGroup(
            addonId = "a",
            addonName = "Bollyflix",
            providerId = route.providerId,
            directData = route.data,
            directDataIsDetailsRoute = true,
        )
        assertNull(detailsGroup.rawLoadLinksDirectData(hasSearchRequest = true))
        // Without a request load()-based resolution cannot run, so the raw route is kept.
        assertEquals(route.data, detailsGroup.rawLoadLinksDirectData(hasSearchRequest = false))
    }

    @Test
    fun episodeRouteStaysDirectLoadLinksData() {
        val route = CloudStreamRouteData("repo#Provider", "{\"episode\":2}")
        assertFalse(isCloudStreamDetailsRoute(route, videoId = "cloudstream:episode", parentMetaId = "cloudstream:series"))
        assertFalse(isCloudStreamDetailsRoute(null, videoId = "x", parentMetaId = "x"))
        val episodeGroup = CloudStreamProviderGroup(
            addonId = "a",
            addonName = "Provider",
            providerId = route.providerId,
            directData = route.data,
        )
        assertEquals(route.data, episodeGroup.rawLoadLinksDirectData(hasSearchRequest = true))
    }

    @Test
    fun detailsRouteFlagSurvivesRepositoryGroupFlattening() {
        val groups = listOf(
            CloudStreamProviderGroup(
                addonId = "cloudstream-repo:repo-a",
                addonName = "Repository A",
                providerId = "provider-one",
                providers = listOf(
                    CloudStreamProviderTarget("provider-one", "One", "https://example/repo.json", "page", directDataIsDetailsRoute = true),
                    CloudStreamProviderTarget("provider-two", "Two", "https://example/repo.json"),
                ),
            ),
        )
        assertEquals(listOf(true, false), flattenCloudStreamProviderTasks(groups).map { it.directDataIsDetailsRoute })
    }

    @Test
    fun releaseStyleSeriesNameMatchesTheShowWithoutYearOrImdb() {
        // Regression (device, MoviesDrive): the series route request had no year/IMDb id and the
        // provider named both card and LoadResponse after the release, so the correct show was
        // rejected as "No verified CloudStream search result found".
        val request = CloudStreamSearchRequest(
            title = "Breaking Bad",
            type = "series",
            year = null,
            season = 2,
            episode = 2,
        )
        val release = "Download Breaking Bad (Season 1 - 5) Complete Dual Audio [Hindi Dubbed (ORG) – English] 480p | 720p | 1080p WEB-DL"
        val searchItem = CloudStreamSearchItem(
            providerId = "provider",
            data = "https://provider.example/breaking-bad-season-1-5/",
            name = release,
            type = CloudStreamTvType.Movie,
        )
        val decoy = CloudStreamSearchItem(
            providerId = "provider",
            data = "https://provider.example/the-bad-guys-breaking-in/",
            name = "The Bad Guys: Breaking In (Season 1) 2025 Dual Audio [Hindi (DD5.1) - English]",
            type = CloudStreamTvType.Movie,
        )
        assertEquals(listOf(searchItem), listOf(decoy, searchItem).bestCloudStreamMatches(request))
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = searchItem.data,
            name = release.removePrefix("Download "),
            type = CloudStreamTvType.TvSeries,
            episodes = listOf(CloudStreamEpisode(data = "s2e2", name = "Grilled", season = 2, episode = 2)),
        )
        assertTrue(loaded.matchesCloudStreamRequest(request, searchItem))
    }

    @Test
    fun releaseBaseTitleNeverShortensPlainTitles() {
        assertNull("Blade Runner 2049".cloudStreamReleaseBaseTitle())
        assertNull("English Vinglish".cloudStreamReleaseBaseTitle())
        assertNull("Agent S2".cloudStreamReleaseBaseTitle())
        assertEquals("tulsa king", "Tulsa King (Season 1 – 4) Dual Audio {Hindi-English}".cloudStreamReleaseBaseTitle())
        assertEquals("squid game", "Squid Game S02 Dual Audio".cloudStreamReleaseBaseTitle())
        assertEquals(2010, "Inception (2010) Dual Audio [Hindi-English] 480p".cloudStreamBracketedReleaseYear())
        assertNull("Blade Runner 2049".cloudStreamBracketedReleaseYear())
    }

    @Test
    fun releaseYearRejectsWrongFilmWithSameReleaseBaseTitle() {
        val request = CloudStreamSearchRequest(title = "Dune", type = "movie", year = 2021, season = null, episode = null)
        val old = CloudStreamSearchItem(
            providerId = "provider",
            data = "dune-1984",
            name = "Dune (1984) Dual Audio [Hindi-English] 480p | 720p",
            type = CloudStreamTvType.Movie,
        )
        val right = old.copy(data = "dune-2021", name = "Dune (2021) Dual Audio [Hindi-English] 480p | 720p")
        assertEquals(listOf(right), listOf(old, right).bestCloudStreamMatches(request))
        val loadedOld = CloudStreamLoadItem(providerId = "provider", data = old.data, name = old.name, type = CloudStreamTvType.Movie)
        assertFalse(loadedOld.matchesCloudStreamRequest(request, old, isUniqueTitleMatch = true))
    }

    @Test
    fun groupedCloudStreamProvidersBecomeIndependentTasksButKeepRepositoryIdentity() {
        val groups = listOf(
            CloudStreamProviderGroup(
                addonId = "cloudstream-repo:repo-a",
                addonName = "Repository A",
                providerId = "provider-one",
                providers = listOf(
                    CloudStreamProviderTarget("provider-one", "One", "https://example/repo.json", "direct-one"),
                    CloudStreamProviderTarget("provider-two", "Two", "https://example/repo.json"),
                ),
            ),
        )

        val tasks = flattenCloudStreamProviderTasks(groups)

        assertEquals(listOf("provider-one", "provider-two"), tasks.map { it.providerId })
        assertEquals(setOf("cloudstream-repo:repo-a"), tasks.map { it.addonId }.toSet())
        assertEquals(listOf("direct-one", null), tasks.map { it.directData })
        assertTrue(tasks.all { it.providers.isEmpty() })
    }

    @Test
    fun includesAsianDramaProvidersForSeriesRequests() {
        assertTrue(
            cloudStreamTypeSupportsRequest(
                supportedTypes = setOf(CloudStreamTvType.AsianDrama),
                type = "series",
            ),
        )
    }

    @Test
    fun includesAsianDramaProvidersForAnimeSeriesRequests() {
        assertTrue(
            cloudStreamTypeSupportsRequest(
                supportedTypes = setOf(CloudStreamTvType.AsianDrama),
                type = "series",
                genres = listOf("Anime"),
            ),
        )
    }

    @Test
    fun excludesMovieOnlyProvidersForSeriesRequests() {
        assertFalse(
            cloudStreamTypeSupportsRequest(
                supportedTypes = setOf(CloudStreamTvType.Movie),
                type = "series",
            ),
        )
    }

    @Test
    fun doesNotSelectPrefixOnlyMovieForShortTitle() {
        val match = listOf(
            CloudStreamSearchItem(
                providerId = "provider",
                data = "tank-girl",
                name = "Tank Girl",
                type = CloudStreamTvType.Movie,
                year = 1995,
            ),
        ).bestCloudStreamMatch(
            searchTitle = "Tank",
            type = "movie",
        )

        assertNull(match)
    }

    @Test
    fun matchesLeadingArticleDifference() {
        val match = listOf(
            CloudStreamSearchItem(
                providerId = "provider",
                data = "the-tank",
                name = "The Tank",
                type = CloudStreamTvType.Movie,
                year = 2023,
            ),
        ).bestCloudStreamMatch(
            searchTitle = "Tank",
            type = "movie",
        )

        assertEquals("the-tank", match?.data)
    }

    @Test
    fun matchesTrailingYearDifference() {
        val match = listOf(
            CloudStreamSearchItem(
                providerId = "provider",
                data = "tank-2023",
                name = "Tank 2023",
                type = CloudStreamTvType.Movie,
            ),
        ).bestCloudStreamMatch(
            searchTitle = "Tank",
            type = "movie",
        )

        assertEquals("tank-2023", match?.data)
    }

    @Test
    fun excludesExplicitWrongMovieYear() {
        val matches = listOf(
            CloudStreamSearchItem(
                providerId = "provider",
                data = "fury-1936",
                name = "Fury",
                type = CloudStreamTvType.Movie,
                year = 1936,
            ),
            CloudStreamSearchItem(
                providerId = "provider",
                data = "fury-2014",
                name = "Fury",
                type = CloudStreamTvType.Movie,
                year = 2014,
            ),
        ).bestCloudStreamMatches(
            CloudStreamSearchRequest(
                title = "Fury",
                type = "movie",
                year = 2014,
                season = null,
                episode = null,
            ),
        )

        assertEquals(listOf("fury-2014"), matches.map { it.data })
    }

    @Test
    fun matchesTmdbAliasTitleCandidate() {
        val matches = listOf(
            CloudStreamSearchItem(
                providerId = "provider",
                data = "fury-2014",
                name = "Fury",
                type = CloudStreamTvType.Movie,
                year = 2014,
            ),
        ).bestCloudStreamMatches(
            CloudStreamSearchRequest(
                title = "Hiddet",
                aliases = listOf("Fury"),
                type = "movie",
                year = 2014,
                season = null,
                episode = null,
            ),
        )

        assertEquals(listOf("fury-2014"), matches.map { it.data })
    }

    @Test
    fun rejectsYearlessExactMovieTitleUnlessItIsTheOnlyTitleMatch() {
        val request = CloudStreamSearchRequest(
            title = "Fury",
            type = "movie",
            year = 2014,
            season = null,
            episode = null,
        )
        val searchItem = CloudStreamSearchItem(
            providerId = "provider",
            data = "fury",
            name = "Fury",
            type = CloudStreamTvType.Movie,
        )
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "fury",
            name = "Fury",
            type = CloudStreamTvType.Movie,
        )

        // Regression (6a6a3472a): a yearless "Fury" may be the 1936 film. Without any year
        // evidence the exact title alone must not verify a dated movie request...
        assertFalse(loaded.matchesCloudStreamRequest(request, searchItem))
        // ...unless it is the provider's single exact-title result, which is the only case the
        // missing year is not ambiguous.
        assertTrue(loaded.matchesCloudStreamRequest(request, searchItem, isUniqueTitleMatch = true))
    }

    @Test
    fun imdbIdFromProviderIsAuthoritativeForMovieMatching() {
        val request = CloudStreamSearchRequest(
            title = "Fury",
            type = "movie",
            year = 2014,
            season = null,
            episode = null,
            externalId = "tt2713180",
        )
        val searchItem = CloudStreamSearchItem(
            providerId = "provider",
            data = "fury",
            name = "Fury",
            type = CloudStreamTvType.Movie,
        )
        val sameFilm = CloudStreamLoadItem(
            providerId = "provider",
            data = "fury",
            name = "Fury",
            type = CloudStreamTvType.Movie,
            imdbId = "tt2713180",
        )
        val remake = sameFilm.copy(imdbId = "tt0027652")

        assertTrue(sameFilm.matchesCloudStreamRequest(request, searchItem))
        assertFalse(remake.matchesCloudStreamRequest(request, searchItem, isUniqueTitleMatch = true))
    }

    @Test
    fun containedTitlesAreNotStrictMatches() {
        val results = listOf(
            CloudStreamSearchItem(
                providerId = "provider",
                data = "dune-2",
                name = "Dune: Part Two",
                type = CloudStreamTvType.Movie,
            ),
            CloudStreamSearchItem(
                providerId = "provider",
                data = "friends-benefits",
                name = "Friends with Benefits",
                type = CloudStreamTvType.Movie,
            ),
        )

        // Regression (304e4b13b): substring/token containment scored as a strict match.
        assertTrue(
            results.bestCloudStreamMatches(
                CloudStreamSearchRequest(title = "Dune", type = "movie", year = 2021, season = null, episode = null),
            ).isEmpty(),
        )
        assertTrue(
            results.bestCloudStreamMatches(
                CloudStreamSearchRequest(title = "Friends", type = "movie", year = null, season = null, episode = null),
            ).isEmpty(),
        )
    }

    @Test
    fun rejectsMovieWhenProviderYearConflictsWithRequestedYear() {
        val request = CloudStreamSearchRequest(
            title = "Fury",
            type = "movie",
            year = 2014,
            season = null,
            episode = null,
        )
        val searchItem = CloudStreamSearchItem(
            providerId = "provider",
            data = "fury-1936",
            name = "Fury",
            type = CloudStreamTvType.Movie,
            year = 1936,
        )
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "fury-1936",
            name = "Fury",
            type = CloudStreamTvType.Movie,
            year = 1936,
        )

        assertFalse(loaded.matchesCloudStreamRequest(request, searchItem))
    }

    @Test
    fun rejectsProviderRankedFullyLocalizedTitleEvenWhenMovieYearMatches() {
        val request = CloudStreamSearchRequest(
            title = "The Shawshank Redemption",
            type = "movie",
            year = 1994,
            season = null,
            episode = null,
        )
        val searchItem = CloudStreamSearchItem(
            providerId = "provider",
            data = "shawshank",
            name = "Les Evades",
            type = CloudStreamTvType.Movie,
        )
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "shawshank",
            name = "Les Evades",
            type = CloudStreamTvType.Movie,
            year = 1994,
        )

        // Hardening 8ee89f1c0 requires the provider-ranked fallback to have
        // both a verified year and >= 0.5 token similarity
        // (CLOUDSTREAM_MIN_FALLBACK_TITLE_SIMILARITY in
        // MewCloudStreamFetchSupport.kt). "Les Evades" shares no token with
        // "The Shawshank Redemption" (similarity 0.0), so a year match alone
        // must not rescue it -- otherwise any unrelated 1994 film a provider
        // returns would play for this title. A partially similar localized
        // title is still accepted; see
        // providerRankedFallbackNeedsSimilarTitleAndVerifiedMovieYear.
        assertFalse(
            loaded.matchesCloudStreamRequest(
                request = request,
                searchItem = searchItem,
                allowProviderRankedFallback = true,
            ),
        )
    }

    @Test
    fun rejectsProviderRankedUnrelatedSeriesEvenWhenEpisodeNumbersMatch() {
        val request = CloudStreamSearchRequest(
            title = "Black Clover",
            type = "series",
            year = null,
            season = 2,
            episode = 3,
        )
        val searchItem = CloudStreamSearchItem(
            providerId = "provider",
            data = "another-show",
            name = "Another Show",
            type = CloudStreamTvType.TvSeries,
        )
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "another-show",
            name = "Another Show",
            type = CloudStreamTvType.TvSeries,
            episodes = listOf(
                CloudStreamEpisode(data = "s2e3", name = "Episode 3", season = 2, episode = 3),
            ),
        )

        assertFalse(
            loaded.matchesCloudStreamRequest(
                request = request,
                searchItem = searchItem,
                allowProviderRankedFallback = true,
            ),
        )
    }

    @Test
    fun rejectsProviderRankedUnrelatedMovieWithoutVerifiableYear() {
        val request = CloudStreamSearchRequest(
            title = "Black Clover",
            type = "movie",
            year = null,
            season = null,
            episode = null,
        )
        val searchItem = CloudStreamSearchItem(
            providerId = "provider",
            data = "another-title",
            name = "Another Title",
            type = CloudStreamTvType.Movie,
        )
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "another-title",
            name = "Another Title",
            type = CloudStreamTvType.Movie,
        )

        assertFalse(
            loaded.matchesCloudStreamRequest(
                request = request,
                searchItem = searchItem,
                allowProviderRankedFallback = true,
            ),
        )
    }

    @Test
    fun rejectsProviderRankedLocalizedTitleWhenMovieYearDiffers() {
        val request = CloudStreamSearchRequest(
            title = "The Shawshank Redemption",
            type = "movie",
            year = 1994,
            season = null,
            episode = null,
        )
        val searchItem = CloudStreamSearchItem(
            providerId = "provider",
            data = "wrong",
            name = "Un autre film",
            type = CloudStreamTvType.Movie,
            year = 2001,
        )
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "wrong",
            name = "Un autre film",
            type = CloudStreamTvType.Movie,
            year = 2001,
        )

        assertFalse(
            loaded.matchesCloudStreamRequest(
                request = request,
                searchItem = searchItem,
                allowProviderRankedFallback = true,
            ),
        )
    }

    @Test
    fun doesNotSelectEpisodeOnlyFromWrongSeason() {
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "show",
            name = "Show",
            type = CloudStreamTvType.TvSeries,
            episodes = listOf(
                CloudStreamEpisode(data = "s1e1", name = "Episode 1", season = 1, episode = 1),
                CloudStreamEpisode(data = "s2e2", name = "Episode 2", season = 2, episode = 2),
            ),
        )
        val request = CloudStreamSearchRequest(
            title = "Show",
            type = "series",
            year = null,
            season = 2,
            episode = 1,
        )

        assertNull(loaded.linkDataForCloudStreamRequest(request))
    }

    @Test
    fun doesNotResolveSeriesRouteWhenRequestedEpisodeMetadataIsMissing() {
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "show",
            name = "Show",
            type = CloudStreamTvType.TvSeries,
            episodes = emptyList(),
        )
        val request = CloudStreamSearchRequest(
            title = "Show",
            type = "series",
            year = null,
            season = 2,
            episode = 3,
        )

        assertNull(loaded.linkDataForCloudStreamRequest(request))
    }

    @Test
    fun keepsSeriesRouteWhenNoEpisodeWasRequestedAndMetadataIsMissing() {
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "show",
            name = "Show",
            type = CloudStreamTvType.TvSeries,
            episodes = emptyList(),
        )
        val request = CloudStreamSearchRequest(
            title = "Show",
            type = "series",
            year = null,
            season = null,
            episode = null,
        )

        assertEquals("show", loaded.linkDataForCloudStreamRequest(request))
    }

    @Test
    fun selectsUnknownSeasonEpisodeOnlyForFirstSeasonFallback() {
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "show",
            name = "Show",
            type = CloudStreamTvType.TvSeries,
            episodes = listOf(
                CloudStreamEpisode(data = "e1", name = "Episode 1", episode = 1),
            ),
        )
        val request = CloudStreamSearchRequest(
            title = "Show",
            type = "series",
            year = null,
            season = 1,
            episode = 1,
        )

        assertEquals("e1", loaded.linkDataForCloudStreamRequest(request))
    }

    @Test
    fun titleSimilarityDropsUnrelatedLocalizedTitles() {
        assertEquals(1.0, cloudStreamTitleSimilarity("the matrix", "matrix"))
        assertTrue(cloudStreamTitleSimilarity("dune part two", "dune") < 0.5)
        assertEquals(0.0, cloudStreamTitleSimilarity("les evades", "the escaped"))
    }

    @Test
    fun providerRankedFallbackNeedsSimilarTitleAndVerifiedMovieYear() {
        val request = CloudStreamSearchRequest(
            title = "Matrix",
            type = "movie",
            year = 1999,
            season = null,
            episode = null,
        )
        val search = CloudStreamSearchItem(
            providerId = "provider",
            data = "search",
            name = "Matrix",
            type = CloudStreamTvType.Movie,
            year = 1999,
        )
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "loaded",
            name = "Matrix Reloaded",
            type = CloudStreamTvType.Movie,
            year = 1999,
        )

        assertTrue(loaded.matchesCloudStreamRequest(request, search, allowProviderRankedFallback = true))
        // A different title is not rescued by the fallback.
        assertFalse(
            loaded.copy(name = "Different Movie")
                .matchesCloudStreamRequest(request, search, allowProviderRankedFallback = true),
        )
        // No verified year -> no fallback.
        assertFalse(
            loaded.copy(year = null)
                .matchesCloudStreamRequest(request, search.copy(year = null), allowProviderRankedFallback = true),
        )
        // Never for series, even with a matching year.
        assertFalse(
            loaded.copy(type = CloudStreamTvType.TvSeries)
                .matchesCloudStreamRequest(
                    request.copy(type = "series"),
                    search.copy(type = CloudStreamTvType.TvSeries),
                    allowProviderRankedFallback = true,
                ),
        )
    }

    @Test
    fun preferredDirectTargetIsTheOpenedRouteProvider() {
        val plain = CloudStreamProviderTarget("plain", "Plain", "https://example.com/repo.json")
        val opened = CloudStreamProviderTarget(
            "opened",
            "Opened",
            "https://example.com/repo.json",
            directData = "episode-data",
        )
        val other = CloudStreamProviderTarget("other", "Other", "https://example.com/repo.json")

        assertEquals(opened, listOf(plain, opened, other).preferredCloudStreamDirectTarget())
        assertNull(emptyList<CloudStreamProviderTarget>().preferredCloudStreamDirectTarget())
        assertNull(listOf(plain, other).preferredCloudStreamDirectTarget())
    }

    @Test
    fun routeMismatchKindReportsOnlyTheKind() {
        val request = CloudStreamSearchRequest(
            title = "Show",
            type = "series",
            year = 2024,
            season = 1,
            episode = 1,
        )
        val matching = CloudStreamLoadItem(
            providerId = "provider",
            data = "loaded",
            name = "Show",
            type = CloudStreamTvType.TvSeries,
            year = 2024,
        )

        assertNull(matching.routeMismatchKind(request))
        assertEquals("year", matching.copy(year = 2020).routeMismatchKind(request))
        assertEquals(
            "title",
            matching.copy(name = "Other Show", year = null)
                .routeMismatchKind(request.copy(year = null)),
        )
        assertEquals("title+year", matching.copy(name = "Other Show", year = 2020).routeMismatchKind(request))
    }

    @Test
    fun episodeTitleMatchIsExact() {
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "series",
            name = "Show",
            type = CloudStreamTvType.TvSeries,
            episodes = listOf(
                CloudStreamEpisode("wrong", "Pilot Part 2", season = 1, episode = 5),
                CloudStreamEpisode("right", "Pilot", season = 1, episode = 5),
            ),
        )
        val request = CloudStreamSearchRequest(
            title = "Show",
            type = "series",
            year = null,
            season = 1,
            episode = 5,
            episodeTitle = "Pilot",
        )

        assertEquals("right", loaded.linkDataForCloudStreamRequest(request))
    }

    @Test
    fun episodeFallbackDoesNotLeaveTheRequestedEpisodeSet() {
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "series",
            name = "Show",
            type = CloudStreamTvType.TvSeries,
            episodes = listOf(CloudStreamEpisode("other", "Pilot", season = 1, episode = 6)),
        )
        val request = CloudStreamSearchRequest(
            title = "Show",
            type = "series",
            year = null,
            season = null,
            episode = 5,
            episodeTitle = "Pilot",
        )

        // No episode 5 exists: the title must not pull in episode 6.
        assertNull(loaded.linkDataForCloudStreamRequest(request))
    }

    @Test
    fun cacheKeyIncludesProviderRouteIdentity() {
        val base = CloudStreamSearchRequest(
            title = "Show",
            type = "movie",
            year = null,
            season = null,
            episode = null,
        )
        val providerA = base.copy(routeIdentity = "provider-a:abc123")
        val providerB = base.copy(routeIdentity = "provider-b:abc123")

        assertNotEquals(base.cacheKey, providerA.cacheKey)
        assertNotEquals(providerA.cacheKey, providerB.cacheKey)
    }

    @Test
    fun animeDubAndSubListsResolveWithinOneVariant() {
        fun ep(data: String, number: Int, status: String) = CloudStreamEpisode(
            data = data,
            name = "Episode $number · $status",
            episode = number,
            dubStatus = status,
        )
        val loaded = CloudStreamLoadItem(
            providerId = "provider",
            data = "show",
            name = "Show",
            type = CloudStreamTvType.Anime,
            // Provider map order puts the dub first and the dub has fewer episodes.
            episodes = listOf(ep("dub-1", 1, "Dubbed"), ep("dub-2", 2, "Dubbed")) +
                (1..3).map { ep("sub-$it", it, "Subbed") },
        )
        val request = CloudStreamSearchRequest(title = "Show", type = "series", year = null, season = 1, episode = 2)

        // Regression: mixed lists made S1E2 ambiguous for the unknown-season fallback.
        assertEquals("sub-2", loaded.linkDataForCloudStreamRequest(request))
        assertEquals(
            "dub-1",
            loaded.copy(episodes = loaded.episodes.filter { it.dubStatus == "Dubbed" })
                .linkDataForCloudStreamRequest(request.copy(episode = 1)),
        )
    }

    @Test
    fun releaseSeasonMarkersAreParsed() {
        assertEquals(setOf(2), "Download Breaking Bad (2009) S02 Complete English WEB Series 480p".cloudStreamReleaseSeasons())
        assertEquals((1..5).toSet(), "Breaking Bad (Season 1 \u2013 5) Dual Audio {Hindi-English}".cloudStreamReleaseSeasons())
        assertEquals(setOf(1), "Breaking Bad (Season 01) English WEB Series".cloudStreamReleaseSeasons())
        assertEquals(setOf(2), "Show S02E03 1080p".cloudStreamReleaseSeasons())
        assertEquals((1..3).toSet(), "Show S01-S03 Complete".cloudStreamReleaseSeasons())
        // Words that merely contain an "s" followed by digits are not season markers.
        assertEquals(emptySet(), "Inception (2010) BluRay x265 10Bit 5.1".cloudStreamReleaseSeasons())
        assertEquals(emptySet(), "Breaking Bad".cloudStreamReleaseSeasons())
    }

    @Test
    fun seasonSplitReleasePagesRankRequestedSeasonFirst() {
        // Regression (Bollyflix, device): six same-title season pages; sorting by name length
        // filled the 3-candidate limit with S01/S04/S03 and S2E2 was never reachable.
        fun item(slug: String, name: String) = CloudStreamSearchItem(
            providerId = "provider",
            data = "https://provider.example/$slug/",
            name = name,
            type = CloudStreamTvType.TvSeries,
        )
        val results = listOf(
            item("complete", "Download Breaking Bad (Season 1 \u2013 5) Dual Audio {Hindi-English} AMC WEB Series 480p | 720p | 1080p BluRay ESub"),
            item("s01", "Download Breaking Bad (Season 01) English WEB Series 480p | 720p | 1080p BluRay ESub"),
            item("s05", "Download Breaking Bad (2012) S05 Complete English WEB Series 480p | 720p | 1080p BluRay ESub"),
            item("s04", "Download Breaking Bad (2011) S04 Complete English WEB Series 480p | 720p BluRay ESub"),
            item("s03", "Download Breaking Bad (2010) S03 Complete English WEB Series 480p | 720p BluRay ESub"),
            item("s02", "Download Breaking Bad (2009) S02 Complete English WEB Series 480p | 720p | 1080p BluRay ESub"),
        )
        val request = CloudStreamSearchRequest(title = "Breaking Bad", type = "series", year = 2008, season = 2, episode = 2)

        val ranked = results.bestCloudStreamMatches(request).map { it.data.substringAfter("example/").trimEnd('/') }
        assertEquals(listOf("s02", "complete"), ranked.take(2))
        assertFalse("s01" in ranked.take(2))

        // Without a season request the ordering is unchanged (shortest name first).
        val noSeason = results.bestCloudStreamMatches(request.copy(season = null, episode = null))
        assertEquals("https://provider.example/s01/", noSeason.first().data)
    }

    @Test
    fun providerLanguagePriorityFollowsUserLanguages() {
        val preferred = listOf("hi-IN", "en")
        assertEquals(0, cloudStreamLanguagePriority("hi", preferred))
        assertEquals(1, cloudStreamLanguagePriority("EN", preferred))
        // Regression: Turkish providers were always ordered first regardless of the user.
        assertEquals(2, cloudStreamLanguagePriority("tr", preferred))
        assertEquals(2, cloudStreamLanguagePriority(null, preferred))
        assertEquals(0, cloudStreamLanguagePriority("tr", listOf("tr-TR")))
    }
}
