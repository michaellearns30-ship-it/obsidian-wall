package com.michaellearns.obsidianwall.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetsTest {

    @Test
    fun twoBuiltinsExistWithNames() {
        assertEquals(2, Presets.builtins.size)
        assertEquals("Night Clock", Presets.builtins[0].name)
        assertEquals("Crimson Drift", Presets.builtins[1].name)
        assertTrue(Presets.builtins.all { it.builtin })
        assertEquals(listOf("Night Clock", "Crimson Drift"), Presets.builtins.map { it.name }.distinct())
    }

    @Test
    fun nightClockShowsBigClockDateAndBattery() {
        val d = Presets.nightClock().design
        assertTrue(d.ambient)
        assertTrue(d.layers.any { it.type == LayerType.TEXT && it.text == "\$time\$" && it.fontSize >= 72f })
        assertTrue(d.layers.any { it.type == LayerType.TEXT && it.text == "\$date\$" })
        assertTrue(d.layers.any { it.type == LayerType.TEXT && it.text.contains("\$batt\$") })
        assertTrue(d.layers.any { it.type == LayerType.PROGRESS && it.value == "\$batt\$" })
        // Every layer starts with a clean, valid box.
        for (l in d.layers) {
            assertEquals(l, Wall.cleanLayer(l))
            assertTrue(l.x in 0f..1f && l.y in 0f..1f)
            assertTrue(l.id.isNotBlank())
        }
        assertEquals(d.layers.size, d.layers.map { it.id }.toSet().size)
    }

    @Test
    fun crimsonDriftUsesShapesWordsAndBar() {
        val d = Presets.crimsonDrift().design
        assertTrue(d.layers.any { it.type == LayerType.SHAPE && it.shape == ShapeKind.CIRCLE })
        assertTrue(d.layers.any { it.type == LayerType.SHAPE && it.shape == ShapeKind.ROUNDED })
        assertTrue(d.layers.any { it.type == LayerType.TEXT && it.text.contains("\$wifi\$") })
        assertTrue(d.layers.any { it.type == LayerType.TEXT && it.text == "\$time\$" })
        assertTrue(d.layers.any { it.type == LayerType.PROGRESS })
        for (l in d.layers) assertEquals(l, Wall.cleanLayer(l))
    }

    @Test
    fun builtinsRenderRealWords() {
        val sample = Formula.sample()
        val clock = Presets.nightClock().design.layers.first { it.text == "\$time\$" }
        assertEquals("20:34", Formula.render(clock.text, sample))
        val drift = Presets.crimsonDrift().design.layers.first { it.text.contains("WIFI") }
        assertEquals("WIFI ON", Formula.render(drift.text, sample))
    }

    @Test
    fun cleanNameTrimsCollapsesAndCuts() {
        assertEquals("My Night", Presets.cleanName("  My   Night  "))
        assertNull(Presets.cleanName(null))
        assertNull(Presets.cleanName(""))
        assertNull(Presets.cleanName("   "))
        val long = "a".repeat(80)
        assertEquals(Presets.MAX_NAME, Presets.cleanName(long)!!.length)
    }

    @Test
    fun saveAddsAndReplacesSameName() {
        val d = Design(layers = listOf(Layer(id = "a", type = LayerType.TEXT, text = "one")))
        var user = Presets.save(emptyList(), "  My   Night ", d)
        assertEquals(1, user.size)
        assertEquals("My Night", user[0].name)
        assertEquals("My Night", user[0].design.name)
        assertFalse(user[0].builtin)

        val d2 = Design(layers = listOf(Layer(id = "b", type = LayerType.TEXT, text = "two")))
        user = Presets.save(user, "my night", d2)
        assertEquals(1, user.size)
        assertEquals("my night", user[0].name)
        assertEquals("b", user[0].design.layers[0].id)

        // Blank names are ignored.
        assertEquals(user, Presets.save(user, "  ", d))
        assertEquals(user, Presets.save(user, null, d))
    }

    @Test
    fun savedDesignsAreCleaned() {
        val messy = Design(layers = listOf(Layer(id = "a", type = LayerType.SHAPE, x = 9f, y = -3f, w = 2f, opacity = 4f)))
        val user = Presets.save(emptyList(), "Messy", messy)
        val l = user[0].design.layers[0]
        assertEquals(1f, l.x, 0.001f)
        assertEquals(0f, l.y, 0.001f)
        assertEquals(MIN_SIZE_DP, l.w, 0.001f)
        assertEquals(1f, l.opacity, 0.001f)
    }

    @Test
    fun saveStopsAtTheLimit() {
        var user = emptyList<Preset>()
        val d = Design()
        for (i in 0 until Presets.MAX_USER_PRESETS) user = Presets.save(user, "Preset $i", d)
        assertEquals(Presets.MAX_USER_PRESETS, user.size)
        // A new name over the limit is refused.
        val same = Presets.save(user, "One more", d)
        assertEquals(Presets.MAX_USER_PRESETS, same.size)
        assertEquals(user, same)
        // Replacing an existing name still works at the limit.
        val replaced = Presets.save(user, "Preset 3", Design(layers = listOf(Layer(id = "z", type = LayerType.IMAGE))))
        assertEquals(Presets.MAX_USER_PRESETS, replaced.size)
        assertEquals("z", replaced.first { it.name == "Preset 3" }.design.layers[0].id)
    }

    @Test
    fun deleteRemovesOnlyThatPreset() {
        val d = Design()
        val user = Presets.save(Presets.save(emptyList(), "One", d), "Two", d)
        val after = Presets.delete(user, "one")
        assertEquals(listOf("Two"), after.map { it.name })
        // Built-in names are not in the user list, so deleting them changes nothing.
        assertEquals(after, Presets.delete(after, "Night Clock"))
        assertEquals(after, Presets.delete(after, "  "))
        assertEquals(after, Presets.delete(after, null))
    }

    @Test
    fun importGetsAUniqueName() {
        val d = Design(layers = listOf(Layer(id = "i", type = LayerType.TEXT, text = "imported")))
        var user = Presets.import(emptyList(), Preset("Fresh", d))
        assertEquals("Fresh", user[0].name)
        assertEquals("Fresh", user[0].design.name)
        user = Presets.import(user, Preset("Fresh", d))
        assertEquals("Fresh (2)", user[1].name)
        assertEquals("Fresh (2)", user[1].design.name)
        user = Presets.import(user, Preset("fresh", d))
        assertEquals("fresh (3)", user[2].name)
        // A built-in name also gets a suffix.
        val builtinClash = Presets.import(user, Preset("Night Clock", d))
        assertEquals("Night Clock (2)", builtinClash.last().name)
    }

    @Test
    fun uniqueNameKeepsLongNamesWithinTheLimit() {
        val long = "x".repeat(Presets.MAX_NAME)
        val user = listOf(Preset(long, Design()))
        val next = Presets.uniqueName(user, long)
        assertEquals(Presets.MAX_NAME, next.length)
        assertTrue(next.endsWith(" (2)"))
        assertTrue(next.startsWith("x"))
    }

    @Test
    fun importStopsAtTheLimit() {
        var user = emptyList<Preset>()
        val d = Design()
        for (i in 0 until Presets.MAX_USER_PRESETS) user = Presets.save(user, "P$i", d)
        val same = Presets.import(user, Preset("Extra", d))
        assertEquals(Presets.MAX_USER_PRESETS, same.size)
    }

    @Test
    fun allListsBuiltinsFirst() {
        val user = Presets.save(emptyList(), "Mine", Design())
        val all = Presets.all(user)
        assertEquals(listOf("Night Clock", "Crimson Drift", "Mine"), all.map { it.name })
        assertEquals(2, Presets.all(emptyList()).size)
    }

    // ---- layer list edits ----

    private fun threeLayers() = Design(layers = listOf(
        Layer(id = "a", type = LayerType.SHAPE),
        Layer(id = "b", type = LayerType.SHAPE),
        Layer(id = "c", type = LayerType.SHAPE)
    ))

    @Test
    fun addPutsTheLayerOnTop() {
        val d = Wall.add(threeLayers(), Layer(id = "d", type = LayerType.TEXT))
        assertEquals(listOf("a", "b", "c", "d"), d.layers.map { it.id })
    }

    @Test
    fun addStopsAtTheLayerLimit() {
        var d = Design()
        for (i in 0 until MAX_LAYERS) d = Wall.add(d, Layer(id = "l$i", type = LayerType.SHAPE))
        assertEquals(MAX_LAYERS, d.layers.size)
        val same = Wall.add(d, Layer(id = "extra", type = LayerType.SHAPE))
        assertEquals(MAX_LAYERS, same.layers.size)
        assertEquals(d, same)
    }

    @Test
    fun bringForwardAndSendBackMoveOneStep() {
        val d = threeLayers()
        assertEquals(listOf("b", "a", "c"), Wall.bringForward(d, "a").layers.map { it.id })
        assertEquals(listOf("a", "c", "b"), Wall.bringForward(d, "b").layers.map { it.id })
        // Already on top: stays put.
        assertEquals(d, Wall.bringForward(d, "c"))
        // Already at the back: stays put.
        assertEquals(d, Wall.sendBack(d, "a"))
        assertEquals(listOf("b", "a", "c"), Wall.sendBack(d, "b").layers.map { it.id })
        assertEquals(listOf("a", "c", "b"), Wall.sendBack(d, "c").layers.map { it.id })
        // Unknown id changes nothing.
        assertEquals(d, Wall.bringForward(d, "zzz"))
        assertEquals(d, Wall.sendBack(d, "zzz"))
    }

    @Test
    fun replaceRemoveAndFind() {
        val d = threeLayers()
        val r = Wall.replace(d, Layer(id = "b", type = LayerType.TEXT, text = "new", w = 1f))
        assertEquals("new", r.layers[1].text)
        assertEquals(MIN_SIZE_DP, r.layers[1].w, 0.001f)
        assertEquals(listOf("a", "c"), Wall.remove(d, "b").layers.map { it.id })
        assertEquals(3, Wall.remove(d, "nope").layers.size)
        assertNotNull(Wall.find(d, "b"))
        assertNull(Wall.find(d, "nope"))
        assertNull(Wall.find(d, null))
    }

    @Test
    fun newLayersAreValidAndUseful() {
        val t = Wall.newText()
        assertEquals(LayerType.TEXT, t.type)
        assertTrue(t.text.contains("\$time\$"))
        assertTrue(t.bold)
        val s = Wall.newShape()
        assertEquals(LayerType.SHAPE, s.type)
        assertEquals(ShapeKind.ROUNDED, s.shape)
        val i = Wall.newImage()
        assertEquals(LayerType.IMAGE, i.type)
        assertEquals("", i.imageUri)
        val b = Wall.newBar()
        assertEquals(LayerType.PROGRESS, b.type)
        assertEquals("\$batt\$", b.value)
        for (l in listOf(t, s, i, b)) {
            assertEquals(l, Wall.cleanLayer(l))
            assertTrue(l.id.isNotBlank())
        }
        assertTrue(t.id != s.id && s.id != i.id && i.id != b.id)
    }

    @Test
    fun nextSpotStaysOnScreenAndShiftsWithLayerCount() {
        var d = Design()
        for (n in 0 until 12) {
            val (x, y) = Wall.nextSpot(d, 0.32f)
            assertTrue("x $x", x in 0f..1f)
            assertTrue("y $y", y in 0f..1f)
            d = Wall.add(d, Wall.newText(y).copy(x = x))
        }
        val (x0, y0) = Wall.nextSpot(Design(), 0.5f)
        val (x1, y1) = Wall.nextSpot(Wall.add(Design(), Wall.newText()), 0.5f)
        assertTrue(x0 != x1 || y0 != y1)
    }
}
