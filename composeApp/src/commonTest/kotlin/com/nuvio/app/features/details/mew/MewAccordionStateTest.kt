package com.nuvio.app.features.details

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MewAccordionStateTest {
    @AfterTest
    fun reset() = MewAccordionState.clear()

    @Test
    fun rememberedStateIsSharedAcrossTitles() {
        val a = MewAccordionState.stateKey(MetaScreenSectionKey.TRAILERS, "tt1", remember = true)
        val b = MewAccordionState.stateKey(MetaScreenSectionKey.TRAILERS, "tt2", remember = true)
        assertEquals(a, b)
        MewAccordionState.setExpanded(a, true)
        assertTrue(MewAccordionState.isExpanded(b))
    }

    @Test
    fun perTitleStateWhenNotRemembered() {
        val a = MewAccordionState.stateKey(MetaScreenSectionKey.TRAILERS, "tt1", remember = false)
        val b = MewAccordionState.stateKey(MetaScreenSectionKey.TRAILERS, "tt2", remember = false)
        MewAccordionState.setExpanded(a, true)
        assertFalse(MewAccordionState.isExpanded(b))
    }

    @Test
    fun castOpensByDefaultOthersFold() {
        assertTrue(mewAccordionDefaultExpanded(MetaScreenSectionKey.CAST))
        assertFalse(mewAccordionDefaultExpanded(MetaScreenSectionKey.TRAILERS))
        assertFalse(MetaScreenSectionKey.ACTIONS in mewAccordionFoldable)
    }
}
