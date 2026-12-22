package com.michaellearns.obsidianwall.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryTest {

    private fun layer(
        x: Float = 0.5f, y: Float = 0.5f, w: Float = 100f, h: Float = 50f, rot: Float = 0f
    ) = Layer(id = "a", type = LayerType.SHAPE, x = x, y = y, w = w, h = h, rotation = rot)

    @Test
    fun moveUsesScreenFractions() {
        val l = layer(x = 0.5f, y = 0.5f)
        val moved = Geometry.move(l, 40f, -80f, 400f, 800f)
        assertEquals(0.6f, moved.x, 0.001f)
        assertEquals(0.4f, moved.y, 0.001f)
    }

    @Test
    fun moveKeepsTheCentreOnTheCanvas() {
        val l = layer()
        assertEquals(1f, Geometry.move(l, 5000f, 0f, 400f, 800f).x, 0.0001f)
        assertEquals(0f, Geometry.move(l, -5000f, 0f, 400f, 800f).x, 0.0001f)
        assertEquals(1f, Geometry.move(l, 0f, 5000f, 400f, 800f).y, 0.0001f)
        assertEquals(0f, Geometry.move(l, 0f, -5000f, 400f, 800f).y, 0.0001f)
        assertSame(l, Geometry.move(l, 10f, 10f, 0f, 0f))
    }

    @Test
    fun resizeOnAxisAddsDragInDp() {
        val l = layer(w = 100f, h = 50f)
        val r = Geometry.resize(l, 20f, 10f, 2f)
        assertEquals(110f, r.w, 0.001f)
        assertEquals(55f, r.h, 0.001f)
    }

    @Test
    fun resizeClampsToLimits() {
        val l = layer(w = 100f, h = 50f)
        val small = Geometry.resize(l, -10000f, -10000f, 2f)
        assertEquals(Geometry.MIN_DP, small.w, 0.001f)
        assertEquals(Geometry.MIN_DP, small.h, 0.001f)
        val big = Geometry.resize(l, 100000f, 100000f, 2f)
        assertEquals(Geometry.MAX_DP, big.w, 0.001f)
        assertEquals(Geometry.MAX_DP, big.h, 0.001f)
    }

    @Test
    fun resizeOnRotatedLayerProjectsTheDrag() {
        val l = layer(w = 100f, h = 50f, rot = 90f)
        // At 90 degrees the layer's width axis points down the screen and its height axis points left.
        val down = Geometry.resize(l, 0f, 20f, 2f)
        assertEquals(110f, down.w, 0.001f)
        assertEquals(50f, down.h, 0.001f)
        val right = Geometry.resize(l, 20f, 0f, 2f)
        assertEquals(100f, right.w, 0.001f)
        assertEquals(40f, right.h, 0.001f)
    }

    @Test
    fun rotationIsNormalisedToMinus180To180() {
        assertEquals(10f, Wall.normDeg(370f), 0.001f)
        assertEquals(-170f, Wall.normDeg(190f), 0.001f)
        assertEquals(170f, Wall.normDeg(-190f), 0.001f)
        assertEquals(180f, Wall.normDeg(180f), 0.001f)
        assertEquals(-180f, Wall.normDeg(-180f), 0.001f)
        assertEquals(0f, Wall.normDeg(360f), 0.001f)
        assertEquals(-45f, Wall.normDeg(-45f), 0.001f)
    }

    @Test
    fun rotateByAddsAndWraps() {
        val l = layer(rot = 170f)
        assertEquals(-170f, Geometry.rotateBy(l, 20f).rotation, 0.001f)
        assertEquals(10f, Geometry.rotateBy(l, -160f).rotation, 0.001f)
        assertEquals(-170f, Geometry.rotateBy(l, -340f).rotation, 0.001f)
        assertEquals(0f, Geometry.rotateBy(layer(rot = 10f), -10f).rotation, 0.001f)
    }

    @Test
    fun angleDeltaTakesTheShortWay() {
        assertEquals(20f, Geometry.angleDelta(170f, -170f), 0.001f)
        assertEquals(-20f, Geometry.angleDelta(-170f, 170f), 0.001f)
        assertEquals(0f, Geometry.angleDelta(45f, 45f), 0.001f)
        assertEquals(90f, Geometry.angleDelta(0f, 90f), 0.001f)
        assertEquals(-90f, Geometry.angleDelta(0f, -90f), 0.001f)
        assertEquals(-90f, Geometry.angleDelta(0f, 270f), 0.001f)
    }

    @Test
    fun angleDegMeasuresFromPointOneToPointTwo() {
        assertEquals(0f, Geometry.angleDeg(0f, 0f, 10f, 0f), 0.001f)
        assertEquals(90f, Geometry.angleDeg(0f, 0f, 0f, 10f), 0.001f)
        assertEquals(-90f, Geometry.angleDeg(0f, 0f, 0f, -10f), 0.001f)
        assertEquals(180f, Math.abs(Geometry.angleDeg(0f, 0f, -10f, 0f)), 0.001f)
    }

    @Test
    fun hitTestPicksTheFrontLayer() {
        val back = Layer(id = "back", type = LayerType.SHAPE, x = 0.5f, y = 0.5f, w = 100f, h = 100f)
        val front = Layer(id = "front", type = LayerType.TEXT, x = 0.5f, y = 0.5f, w = 40f, h = 40f)
        val layers = listOf(back, front)
        // Centre: both cover it, front wins.
        assertEquals("front", Geometry.hitTest(layers, 200f, 200f, 400f, 400f, 1f)?.id)
        // Edge of the back layer only.
        assertEquals("back", Geometry.hitTest(layers, 245f, 200f, 400f, 400f, 1f)?.id)
        // Outside all layers.
        assertNull(Geometry.hitTest(layers, 390f, 390f, 400f, 400f, 1f))
    }

    @Test
    fun hitTestHasTouchPaddingForFingers() {
        val l = Layer(id = "t", type = LayerType.SHAPE, x = 0.5f, y = 0.5f, w = 40f, h = 40f)
        val bottom = 0.5f * 400f + 20f
        // 5 px past the edge: inside the 10 px finger pad.
        assertEquals("t", Geometry.hitTest(listOf(l), 200f, bottom + 5f, 400f, 400f, 1f)?.id)
        // 15 px past the edge: outside.
        assertNull(Geometry.hitTest(listOf(l), 200f, bottom + 15f, 400f, 400f, 1f))
        // No padding when asked for none.
        assertNull(Geometry.hitTest(listOf(l), 200f, bottom + 5f, 400f, 400f, 1f, padDp = 0f))
    }

    @Test
    fun hitTestFollowsRotation() {
        // A long thin bar at 90 degrees is vertical on screen.
        val l = Layer(id = "bar", type = LayerType.SHAPE, x = 0.5f, y = 0.5f, w = 200f, h = 20f, rotation = 90f)
        assertEquals("bar", Geometry.hitTest(listOf(l), 200f, 280f, 400f, 400f, 1f)?.id)
        assertNull(Geometry.hitTest(listOf(l), 290f, 200f, 400f, 400f, 1f))
    }

    @Test
    fun handleSitsOnTheBottomRightCorner() {
        val l = layer(x = 0.5f, y = 0.5f, w = 100f, h = 50f)
        val h = Geometry.handlePos(l, 400f, 800f, 1f)
        assertEquals(250f, h[0], 0.001f)
        assertEquals(425f, h[1], 0.001f)
    }

    @Test
    fun handleFollowsRotation() {
        val l = layer(x = 0.5f, y = 0.5f, w = 100f, h = 50f, rot = 90f)
        val h = Geometry.handlePos(l, 400f, 800f, 1f)
        assertEquals(175f, h[0], 0.001f)
        assertEquals(450f, h[1], 0.001f)
    }

    @Test
    fun onHandleUsesAFingerPad() {
        val l = layer(x = 0.5f, y = 0.5f, w = 100f, h = 50f)
        assertTrue(Geometry.onHandle(l, 250f, 425f, 400f, 800f, 1f))
        assertTrue(Geometry.onHandle(l, 265f, 440f, 400f, 800f, 1f))
        assertFalse(Geometry.onHandle(l, 200f, 400f, 400f, 800f, 1f))
    }
}
