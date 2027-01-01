package com.nuvio.app.features.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Premium pass: retired hero compositions must survive restore (backup import / profile reload) with
 * every other setting intact, and render as their nearest kept style.
 */
class MewHeroRetirementRestoreTest {
    private val retired = mapOf(
        MewHeroStyle.Editorial to MewHeroStyle.Marquee,
        MewHeroStyle.LogoStage to MewHeroStyle.Marquee,
        MewHeroStyle.BannerStrip to MewHeroStyle.Marquee,
        MewHeroStyle.LogoCollapse to MewHeroStyle.Marquee,
        MewHeroStyle.Mosaic to MewHeroStyle.Filmstrip,
    )

    @Test
    fun retiredHeroIdsRestoreWithKnobsAndMapToAKeptStyle() {
        for ((old, successor) in retired) {
            val stored = MewStudioSettings(
                hero = MewHeroStudio(style = old, height = MewHeroHeight.Tall, cta = MewHeroCta.PlayOnly),
            )
            val payload = MewStudioCodec.encode(stored)
            assertTrue(payload.contains("\"${old.id}\""), "stored id must stay stable: $payload")
            val restored = MewStudioCodec.decode(payload)
            // Nothing is lost: the stored id and the other hero knobs come back unchanged.
            assertEquals(stored, restored)
            assertEquals(successor, restored.hero.style.canonical())
            assertEquals(MewHeroSelection.Mew(successor), resolveMewHeroSelection(restored.hero.style, upstreamHeroEnabled = false))
        }
    }

    @Test
    fun pickingTheSuccessorWritesAKeptId() {
        for ((old, _) in retired) {
            val write = MewHeroSelection.Mew(old).toWrite()
            assertEquals(old.canonical(), write.style)
        }
    }
}
