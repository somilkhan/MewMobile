package com.nuvio.app.features.details

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MetaDetailsMetaFormTest {
    @Test
    fun `same type is accepted`() {
        assertTrue(isCompatibleMetaForm("movie", "movie"))
        assertTrue(isCompatibleMetaForm("series", "series"))
        assertTrue(isCompatibleMetaForm("Movie", "movie"))
    }

    @Test
    fun `movie and episodic forms are interchangeable`() {
        assertTrue(isCompatibleMetaForm("movie", "series"))
        assertTrue(isCompatibleMetaForm("series", "movie"))
        assertTrue(isCompatibleMetaForm("series", "anime"))
    }

    @Test
    fun `truly different content forms stay rejected`() {
        assertFalse(isCompatibleMetaForm("movie", "live"))
        assertFalse(isCompatibleMetaForm("live", "movie"))
        assertFalse(isCompatibleMetaForm("series", "channel"))
    }
}
