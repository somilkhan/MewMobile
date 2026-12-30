package com.nuvio.app.features.details

import kotlin.test.Test
import kotlin.test.assertEquals
import com.nuvio.app.features.settings.MewDetailsBodyStyle

class MewEpisodesFirstTest {
    private fun item(key: MetaScreenSectionKey, order: Int) = MetaScreenSectionItem(key, key.name, "", true, order)
    private val items = listOf(
        item(MetaScreenSectionKey.ACTIONS, 0),
        item(MetaScreenSectionKey.OVERVIEW, 1),
        item(MetaScreenSectionKey.CAST, 2),
        item(MetaScreenSectionKey.EPISODES, 3),
    )

    @Test
    fun episodesMoveRightAfterActions() {
        val keys = mewOrderDetailSections(items, MewDetailsBodyStyle.EpisodesFirst).map { it.key }
        assertEquals(
            listOf(MetaScreenSectionKey.ACTIONS, MetaScreenSectionKey.EPISODES, MetaScreenSectionKey.OVERVIEW, MetaScreenSectionKey.CAST),
            keys,
        )
    }

    @Test
    fun episodesFirstWhenActionsOff() {
        val keys = mewOrderDetailSections(items.drop(1), MewDetailsBodyStyle.EpisodesFirst).map { it.key }
        assertEquals(MetaScreenSectionKey.EPISODES, keys.first())
    }

    @Test
    fun otherBodiesKeepOrderAndMoviesFallBack() {
        assertEquals(items, mewOrderDetailSections(items, MewDetailsBodyStyle.GroupedCards))
        val ctx = MewDetailsContext(false, false, false, false, isSeries = false, hasBackdrop = true, galleryImageCount = 0, ratingsAvailable = true)
        assertEquals(
            MewDetailsBodyStyle.Classic,
            resolveMewDetailsRender(MewDetailsLook(body = MewDetailsBodyStyle.EpisodesFirst), ctx).body,
        )
    }
}
