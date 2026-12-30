package com.nuvio.app.features.details

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import com.nuvio.app.features.settings.MewDetailsHeroStyle

class MewDetailGalleryTest {
    private val ctx = MewDetailsContext(false, false, false, false, true, true, 0, true)

    @Test
    fun galleryImagesAreBackdropThenDistinctStills() {
        val meta = MetaDetails(
            id = "tt2", type = "series", name = "S", background = "bg",
            videos = listOf(
                MetaVideo(id = "1", title = "e1", thumbnail = "a", season = 1, episode = 1),
                MetaVideo(id = "2", title = "e2", thumbnail = "a", season = 1, episode = 2),
                MetaVideo(id = "3", title = "e3", thumbnail = "bg", season = 1, episode = 3),
                MetaVideo(id = "4", title = "e4", thumbnail = "b", season = 1, episode = 4),
            ),
        )
        assertEquals(listOf("bg", "a", "b"), meta.mewGalleryImages())
        assertEquals(listOf("bg", "a"), meta.mewGalleryImages(limit = 2))
    }

    @Test
    fun fewerThanTwoImagesFallsBackToClassic() {
        val r = resolveMewDetailsRender(MewDetailsLook(hero = MewDetailsHeroStyle.Gallery), ctx.copy(galleryImageCount = 1))
        assertNull(r.hero)
        val ok = resolveMewDetailsRender(MewDetailsLook(hero = MewDetailsHeroStyle.Gallery), ctx.copy(galleryImageCount = 2))
        assertEquals(MewDetailsHeroStyle.Gallery, ok.hero)
    }
}
