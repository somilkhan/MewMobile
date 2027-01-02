package com.nuvio.app.features.settings

import com.nuvio.app.core.ui.MewCardPress
import com.nuvio.app.core.ui.MewMotionIntensity
import com.nuvio.app.core.ui.MewPerformanceMode
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MewStudioSettingsCodecTest {
    @Test
    fun missingOrGarbagePayloadDecodesToDefaults() {
        assertEquals(MewStudioSettings(), MewStudioCodec.decode(null))
        assertEquals(MewStudioSettings(), MewStudioCodec.decode(""))
        assertEquals(MewStudioSettings(), MewStudioCodec.decode("not json"))
        assertEquals(MewStudioSettings(), MewStudioCodec.decode("[1,2]"))
        assertEquals(MewStudioSettings(), MewStudioCodec.decode("{}"))
    }

    @Test
    fun defaultsEncodeToAnEmptyObject() {
        assertEquals("{}", MewStudioCodec.encode(MewStudioSettings()))
    }

    @Test
    fun roundTripKeepsEveryChangedField() {
        val settings = MewStudioSettings(
            type = MewTypeStudio(density = MewDensity.Compact, displayFace = MewDisplayFace.SerifDisplay, tabularNumerals = true),
            effects = MewEffectsStudio(vignette = MewVignette.Strong, textScrim = MewTextScrim.ProgressiveBlur),
            comfort = MewComfortStudio(reduceTransparency = true, followDeviceMotion = false),
            motion = MewMotionPrefs(intensity = MewMotionIntensity.Expressive, cardPress = MewCardPress.Tilt, performance = MewPerformanceMode.Lite),
            ui = MewStudioUiPrefs(previewSize = MewPreviewSize.Large),
        )
        assertEquals(settings, MewStudioCodec.decode(MewStudioCodec.encode(settings)))
    }

    @Test
    fun enumsPersistStableIds() {
        val encoded = MewStudioCodec.encode(
            MewStudioSettings(motion = MewMotionPrefs(cardPress = MewCardPress.GlowRing)),
        )
        assertTrue("\"glow_ring\"" in encoded, encoded)
    }

    @Test
    fun unknownEnumFallsBackForThatFieldOnly() {
        val payload = """{"motion":{"intensity":"hyper","cardPress":"sink"},"type":{"density":"compact"}}"""
        val decoded = MewStudioCodec.decode(payload)
        assertEquals(MewMotionIntensity.Classic, decoded.motion.intensity)
        assertEquals(MewCardPress.Sink, decoded.motion.cardPress)
        assertEquals(MewDensity.Compact, decoded.type.density)
    }

    @Test
    fun garbageSectionResetsOnlyThatSection() {
        val payload = """{"type":{"density":42,"tabularNumerals":"yes"},"effects":{"vignette":"soft"},"comfort":"oops"}"""
        val decoded = MewStudioCodec.decode(payload)
        assertEquals(MewTypeStudio(), decoded.type)
        assertEquals(MewVignette.Soft, decoded.effects.vignette)
        assertEquals(MewComfortStudio(), decoded.comfort)
    }

    @Test
    fun unknownKeysAndNullsAreIgnored() {
        val payload = """{"futureSection":{"x":1},"effects":{"vignette":null,"filmGrain":true,"newKnob":3}}"""
        val decoded = MewStudioCodec.decode(payload)
        assertEquals(MewVignette.Off, decoded.effects.vignette)
        assertTrue(decoded.effects.filmGrain)
    }

    @Test
    fun savedLooksDecodeLenientlyAndAreCapped() {
        val looks = (1..20).joinToString(",") { """{"id":"p$it","name":"P$it"}""" }
        val payload = """{"presets":[$looks,{"broken":true},"x"],"snapshots":[{"id":"s","name":"S","look":{"type":{"density":"spacious"}}}]}"""
        val decoded = MewStudioCodec.decode(payload)
        assertEquals(MewStudioSettings.MAX_PRESETS, decoded.presets.size)
        assertEquals(1, decoded.snapshots.size)
        val applied = MewStudioCodec.applyLook(MewStudioSettings(), decoded.snapshots.single().look)
        assertEquals(MewDensity.Spacious, applied.type.density)
    }

    @Test
    fun applyLookKeepsUiAndResetsMissingSections() {
        val base = MewStudioSettings(
            effects = MewEffectsStudio(filmGrain = true),
            ui = MewStudioUiPrefs(showAdvanced = true),
        )
        val look = JsonObject(mapOf("type" to JsonObject(mapOf("density" to JsonPrimitive("compact")))))
        val applied = MewStudioCodec.applyLook(base, look)
        assertEquals(MewDensity.Compact, applied.type.density)
        assertFalse(applied.effects.filmGrain)
        assertTrue(applied.ui.showAdvanced)
    }

    @Test
    fun isDefaultLookIgnoresUiPrefs() {
        assertTrue(MewStudioSettings().isDefaultLook)
        assertTrue(MewStudioSettings(ui = MewStudioUiPrefs(showAdvanced = true)).isDefaultLook)
        assertFalse(MewStudioSettings(effects = MewEffectsStudio(rowEdgeFade = true)).isDefaultLook)
    }
}
