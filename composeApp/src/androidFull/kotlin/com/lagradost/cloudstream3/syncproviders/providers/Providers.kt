package com.lagradost.cloudstream3.syncproviders.providers

import com.lagradost.cloudstream3.syncproviders.SubtitleAPI
import com.lagradost.cloudstream3.syncproviders.SyncAPI
import com.lagradost.cloudstream3.syncproviders.SyncIdName

/**
 * Host stubs for upstream built-in sync/subtitle services
 * (recloudstream @ 3496e5f, `syncproviders/providers/`).
 *
 * Class names, hierarchy and idPrefix values match upstream so extension
 * bytecode referencing `AccountManager.simklApi` etc. links unchanged.
 * Mew hosts no CloudStream accounts, so every service behaves as "not
 * configured": base SyncAPI/SubtitleAPI defaults apply (null results /
 * NotImplementedError), which is exactly upstream's no-login behavior.
 */

class MALApi : SyncAPI() {
    override val name = "MyAnimeList"
    override val idPrefix = "mal"
    override val syncIdName: SyncIdName = SyncIdName.MyAnimeList
}

class KitsuApi : SyncAPI() {
    override val name = "Kitsu"
    override val idPrefix = "kitsu"
    override val syncIdName: SyncIdName = SyncIdName.Kitsu
}

class AniListApi : SyncAPI() {
    override val name = "AniList"
    override val idPrefix = "anilist"
    override val syncIdName: SyncIdName = SyncIdName.Anilist
}

class SimklApi : SyncAPI() {
    override val name = "Simkl"
    override val idPrefix = "simkl"
    override val syncIdName: SyncIdName = SyncIdName.Simkl
}

class LocalList : SyncAPI() {
    override val name = "Local"
    override val idPrefix = "local"
    override val syncIdName: SyncIdName = SyncIdName.LocalList
}

class OpenSubtitlesApi : SubtitleAPI() {
    override val name = "OpenSubtitles"
    override val idPrefix = "opensubtitles"
}

class Addic7ed : SubtitleAPI() {
    override val name = "Addic7ed"
    override val idPrefix = "addic7ed"
}

class SubDlApi : SubtitleAPI() {
    override val name = "SubDL"
    override val idPrefix = "subdl"
}

class SubSourceApi : SubtitleAPI() {
    override val name = "SubSource"
    override val idPrefix = "subsource"
}
