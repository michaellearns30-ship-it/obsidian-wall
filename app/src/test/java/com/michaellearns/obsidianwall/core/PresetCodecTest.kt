package com.michaellearns.obsidianwall.core

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetCodecTest {

    private fun fullDesign(): Design = Design(
        name = "Test Design",
        ambient = false,
        ambientColor = 0xFF4A6FA5L,
        layers = listOf(
            Layer(
                id = "t1", type = LayerType.TEXT, x = 0.25f, y = 0.4f, w = 260f, h = 70f,
                rotation = -35.5f, opacity = 0.7f, color = 0xFF9E2A2BL,
                text = "BAT \$batt\$", fontSize = 44f, bold = true,
                action = TapAction(TapKind.URL, "https://example.com")
            ),
            Layer(
                id = "s1", type = LayerType.SHAPE, shape = ShapeKind.CIRCLE,
                x = 0.8f, y = 0.2f, w = 150f, h = 150f, color = 0xFFD4A24CL, opacity = 0.3f,
                action = TapAction(TapKind.APP, "com.brave.browser")
            ),
            Layer(id = "i1", type = LayerType.IMAGE, imageUri = "content://media/picker/1", color = 0xFFFFFFFFL),
            Layer(
                id = "p1", type = LayerType.PROGRESS, value = "\$batt\$", w = 200f, h = 10f,
                color = 0xFFC13B3CL, trackColor = 0xFF26262EL
            )
        )
    )

    @Test
    fun presetRoundTripKeepsEveryField() {
        val p = Preset("My Night", fullDesign(), builtin = false)
        val text = PresetCodec.toJsonText(p)
        val back = PresetCodec.parse(text)
        assertNotNull(back)
        back!!
        assertEquals("My Night", back.name)
        assertFalse(back.builtin)
        assertEquals(p.design.copy(name = "My Night"), back.design)
        assertEquals(4, back.design.layers.size)
        assertEquals(fullDesign().layers[0].copy(), back.design.layers[0])
        assertEquals(TapKind.URL, back.design.layers[0].action.kind)
        assertEquals("https://example.com", back.design.layers[0].action.value)
        assertEquals(TapKind.APP, back.design.layers[1].action.kind)
        assertEquals("com.brave.browser", back.design.layers[1].action.value)
        assertEquals("content://media/picker/1", back.design.layers[2].imageUri)
        assertEquals(0xFF26262EL, back.design.layers[3].trackColor)
        assertEquals(0xFF4A6FA5L, back.design.ambientColor)
        assertFalse(back.design.ambient)
    }

    @Test
    fun presetFileHasMarkerFields() {
        val o = PresetCodec.toJson(Preset("Night Clock", Presets.nightClock().design))
        assertEquals("obsidian-wall", o.getString("app"))
        assertEquals("preset", o.getString("kind"))
        assertEquals(1, o.getInt("version"))
        assertEquals("Night Clock", o.getString("name"))
        assertTrue(o.has("design"))
        assertTrue(o.getJSONObject("design").has("layers"))
    }

    @Test
    fun colorsAboveIntMaxSurvive() {
        val p = Preset("Colors", Design(layers = listOf(Layer(id = "a", type = LayerType.SHAPE, color = 0xFFFFF6E6L, trackColor = 0xFFC13B3CL))))
        val back = PresetCodec.parse(PresetCodec.toJsonText(p))!!
        assertEquals(0xFFFFF6E6L, back.design.layers[0].color)
        assertEquals(0xFFC13B3CL, back.design.layers[0].trackColor)
    }

    @Test
    fun foreignBrokenAndEmptyFilesAreRejected() {
        assertNull(PresetCodec.parse(null))
        assertNull(PresetCodec.parse(""))
        assertNull(PresetCodec.parse("   "))
        assertNull(PresetCodec.parse("not json"))
        assertNull(PresetCodec.parse("[]"))
        assertNull(PresetCodec.parse("{}"))
        val good = PresetCodec.toJson(Preset("X", Design(layers = emptyList())))
        // Wrong app marker.
        assertNull(PresetCodec.parse(good.put("app", "other-app").toString()))
        // Missing app marker.
        assertNull(PresetCodec.parse(good.remove("app").toString()))
        // Wrong kind.
        assertNull(PresetCodec.parse(good.put("app", "obsidian-wall").put("kind", "backup").toString()))
        // Bad versions.
        assertNull(PresetCodec.parse(good.put("kind", "preset").put("version", 0).toString()))
        assertNull(PresetCodec.parse(good.put("version", 2).toString()))
        assertNull(PresetCodec.parse(good.put("version", "one").toString()))
        // Missing or blank names.
        assertNull(PresetCodec.parse(good.put("version", 1).put("name", "  ").toString()))
        assertNull(PresetCodec.parse(good.remove("name").toString()))
        // Missing design or layers.
        assertNull(PresetCodec.parse(good.put("name", "X").remove("design").toString()))
        assertNull(PresetCodec.parse(good.put("design", JSONObject().put("name", "X")).toString()))
        assertNull(PresetCodec.parse(good.put("design", JSONObject().put("layers", "no")).toString()))
    }

    @Test
    fun emptyLayerListIsStillAValidPreset() {
        val text = PresetCodec.toJsonText(Preset("Empty", Design(layers = emptyList())))
        val back = PresetCodec.parse(text)
        assertNotNull(back)
        assertTrue(back!!.design.layers.isEmpty())
    }

    @Test
    fun badLayersAreSkippedAndGoodOnesLoad() {
        val o = PresetCodec.toJson(Preset("Mix", Design(layers = listOf(Layer(id = "ok", type = LayerType.TEXT, text = "hi")))))
        val layers = o.getJSONObject("design").getJSONArray("layers")
        layers.put(JSONObject().put("id", "bad1").put("type", "VIDEO"))
        layers.put(JSONObject().put("id", "bad2"))
        layers.put("not an object")
        layers.put(JSONObject().put("id", "ok2").put("type", "shape").put("shape", "circle").put("color", 0))
        val back = PresetCodec.parse(o.toString())
        assertNotNull(back)
        assertEquals(2, back!!.design.layers.size)
        assertEquals("ok", back.design.layers[0].id)
        assertEquals("ok2", back.design.layers[1].id)
        assertEquals(ShapeKind.CIRCLE, back.design.layers[1].shape)
    }

    @Test
    fun missingIdsAndDuplicateIdsGetFreshOnes() {
        val d = JSONObject()
        d.put("name", "No ids")
        val arr = JSONArray()
        arr.put(JSONObject().put("type", "TEXT").put("text", "a"))
        arr.put(JSONObject().put("id", "dup").put("type", "TEXT").put("text", "b"))
        arr.put(JSONObject().put("id", "dup").put("type", "TEXT").put("text", "c"))
        d.put("layers", arr)
        val design = PresetCodec.designFromJson(d)!!
        assertEquals(3, design.layers.size)
        assertTrue(design.layers[0].id.isNotBlank())
        assertEquals("dup", design.layers[1].id)
        assertNotEquals("dup", design.layers[2].id)
        assertTrue(design.layers[2].id.isNotBlank())
        assertEquals(3, design.layers.map { it.id }.toSet().size)
    }

    @Test
    fun badValuesAreClampedIntoRange() {
        val d = JSONObject()
        d.put("layers", JSONArray().put(
            JSONObject()
                .put("id", "x").put("type", "TEXT")
                .put("x", 5.0).put("y", -2.0).put("w", 1.0).put("h", 99999.0)
                .put("rotation", 540.0).put("opacity", 3.0).put("fontSize", 999.0)
                .put("action", JSONObject().put("kind", "TELEPORT").put("value", "x"))
        ))
        val l = PresetCodec.designFromJson(d)!!.layers[0]
        assertEquals(1f, l.x, 0.001f)
        assertEquals(0f, l.y, 0.001f)
        assertEquals(MIN_SIZE_DP, l.w, 0.001f)
        assertEquals(MAX_SIZE_DP, l.h, 0.001f)
        assertEquals(180f, l.rotation, 0.001f)
        assertEquals(1f, l.opacity, 0.001f)
        assertEquals(MAX_FONT_SP, l.fontSize, 0.001f)
        assertEquals(TapKind.NONE, l.action.kind)
    }

    @Test
    fun missingOptionalFieldsUseDefaults() {
        val d = JSONObject()
        d.put("layers", JSONArray().put(JSONObject().put("type", "IMAGE")))
        val design = PresetCodec.designFromJson(d)!!
        val l = design.layers[0]
        assertEquals(0.5f, l.x, 0.001f)
        assertEquals(0.5f, l.y, 0.001f)
        assertEquals(Wall.DEFAULT_W, l.w, 0.001f)
        assertEquals(Wall.DEFAULT_H, l.h, 0.001f)
        assertEquals(1f, l.opacity, 0.001f)
        assertEquals(COLOR_CREAM, l.color)
        assertEquals(ShapeKind.RECT, l.shape)
        assertEquals(TapKind.NONE, l.action.kind)
        assertEquals("Untitled", design.name)
        assertTrue(design.ambient)
        assertEquals(COLOR_CRIMSON, design.ambientColor)
        assertNull(PresetCodec.layerFromJson(JSONObject()))
        assertNull(PresetCodec.designFromJson(null))
    }

    @Test
    fun tooManyLayersAreCutToTheLimit() {
        val d = JSONObject()
        val arr = JSONArray()
        for (i in 0 until MAX_LAYERS + 10) arr.put(JSONObject().put("id", "l$i").put("type", "SHAPE"))
        d.put("layers", arr)
        val design = PresetCodec.designFromJson(d)!!
        assertEquals(MAX_LAYERS, design.layers.size)
    }

    @Test
    fun actionRoundTripForNone() {
        val l = Layer(id = "a", type = LayerType.TEXT, action = TapAction.NONE)
        val back = PresetCodec.layerFromJson(PresetCodec.layerToJson(l))!!
        assertEquals(TapKind.NONE, back.action.kind)
        assertEquals("", back.action.value)
        assertFalse(back.action.isSet)
    }
}
