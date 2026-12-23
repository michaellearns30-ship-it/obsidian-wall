package com.michaellearns.obsidianwall.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemParityTest {

    @Test
    fun iconLayerIsBuiltAndStaysClean() {
        val icon = Wall.newIcon(0.3f, 0.4f)
        assertEquals(LayerType.ICON, icon.type)
        assertTrue(icon.id.isNotBlank())
        assertTrue(ICON_GLYPHS.contains(icon.text))
        assertEquals(icon, Wall.cleanLayer(icon))
        assertTrue(icon.title().startsWith("ICON"))
        val design = Wall.add(Design(), icon)
        assertEquals(1, design.layers.size)
    }

    @Test
    fun iconGlyphsAreDistinctAndNotEmpty() {
        assertTrue(ICON_GLYPHS.size >= 24)
        assertEquals(ICON_GLYPHS.size, ICON_GLYPHS.toSet().size)
        assertTrue(ICON_GLYPHS.all { it.isNotBlank() })
    }

    @Test
    fun newShapesParseAndRoundTrip() {
        assertEquals(ShapeKind.TRIANGLE, ShapeKind.parse("triangle"))
        assertEquals(ShapeKind.LINE, ShapeKind.parse("Line"))
        assertEquals(ShapeKind.RECT, ShapeKind.parse("nonsense"))
        val layer = Layer(id = "t", type = LayerType.SHAPE, shape = ShapeKind.TRIANGLE)
        val back = PresetCodec.layerFromJson(PresetCodec.layerToJson(layer))!!
        assertEquals(ShapeKind.TRIANGLE, back.shape)
        assertEquals(layer, back)
    }

    @Test
    fun ringProgressUsesCircleShapeAndRoundTrips() {
        val ring = Layer(
            id = "r", type = LayerType.PROGRESS, shape = ShapeKind.CIRCLE,
            value = "\$batt\$", w = 120f, h = 120f, color = 0xFFC13B3CL, trackColor = 0xFF2A2A32L
        )
        assertTrue(ring.title().startsWith("RING"))
        val back = PresetCodec.layerFromJson(PresetCodec.layerToJson(ring))!!
        assertEquals(ShapeKind.CIRCLE, back.shape)
        assertEquals(LayerType.PROGRESS, back.type)
        assertEquals(ring, back)
        val bar = Layer(id = "b", type = LayerType.PROGRESS, shape = ShapeKind.RECT)
        assertTrue(bar.title().startsWith("BAR"))
    }

    @Test
    fun wholeDesignWithNewItemsSurvivesPresetFile() {
        val design = Design(
            name = "Parity",
            layers = listOf(
                Layer(id = "i", type = LayerType.ICON, text = "\u266A", fontSize = 64f),
                Layer(
                    id = "r", type = LayerType.PROGRESS, shape = ShapeKind.CIRCLE,
                    value = "\$mi(percent)\$", action = TapAction(TapKind.MUSIC, "TOGGLE")
                ),
                Layer(id = "l", type = LayerType.SHAPE, shape = ShapeKind.LINE, h = 6f)
            )
        )
        val p = Preset("Parity", design)
        val back = PresetCodec.parse(PresetCodec.toJsonText(p))
        assertNotNull(back)
        assertEquals(design.copy(name = "Parity"), back!!.design)
        assertEquals(TapKind.MUSIC, back.design.layers[1].action.kind)
        assertEquals("TOGGLE", back.design.layers[1].action.value)
    }

    @Test
    fun musicTapActionRules() {
        assertEquals("TOGGLE", TapRules.validMusicCommand("toggle"))
        assertEquals("NEXT", TapRules.validMusicCommand(" NEXT "))
        assertEquals("PREVIOUS", TapRules.validMusicCommand("previous"))
        assertEquals("STOP", TapRules.validMusicCommand("stop"))
        assertNull(TapRules.validMusicCommand(""))
        assertNull(TapRules.validMusicCommand(null))
        assertNull(TapRules.validMusicCommand("REWIND"))
        val a = TapAction(TapKind.MUSIC, "NEXT")
        assertTrue(a.isSet)
        assertFalse(TapAction(TapKind.MUSIC, "").isSet)
        assertFalse(TapAction(TapKind.NONE, "x").isSet)
        assertEquals(TapKind.MUSIC, TapKind.parse("music"))
    }

    @Test
    fun oldPresetWithoutNewFieldsStillLoads() {
        val json = """
            {"app":"obsidian-wall","kind":"preset","version":1,"name":"Old",
             "design":{"name":"Old","layers":[
               {"id":"a","type":"TEXT","text":"${'$'}time${'$'}"},
               {"id":"b","type":"SHAPE","shape":"ROUNDED"}
             ]}}
        """.trimIndent()
        val p = PresetCodec.parse(json)
        assertNotNull(p)
        assertEquals(2, p!!.design.layers.size)
        assertEquals(ShapeKind.ROUNDED, p.design.layers[1].shape)
        assertEquals(TapKind.NONE, p.design.layers[1].action.kind)
        assertEquals(LayerType.SHAPE, p.design.layers[1].type)
    }
}
