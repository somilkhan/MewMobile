package com.lagradost.cloudstream3.utils.videoskip

import com.lagradost.cloudstream3.syncproviders.AuthAPI

/**
 * Host stub for upstream `AnimeSkipAuth` (recloudstream @ 3496e5f).
 * Class name/hierarchy match upstream so `AccountManager.animeSkipApi` links;
 * Mew hosts no AnimeSkip account, so base AuthAPI fail-soft defaults apply.
 */
class AnimeSkipAuth : AuthAPI() {
    override val name = "AnimeSkip"
    override val idPrefix = "animeskip"
}
