package com.dskmusic.navtap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryTest {
    private val width = 1220
    private val height = 153

    /** Square, disc and triangle, in the order given. */
    private fun bar(triangleFirst: Boolean): IntArray {
        val pixels = IntArray(width * height)
        val square = if (triangleFirst) 862 else 348
        val triangle = if (triangleFirst) 348 else 862
        pixels.fill(0xD0D0D0)
        for (y in 50..94) for (x in 0 until width) {
            val inSquare = x in square - 23..square + 22
            val inHome = x in 583..628
            val half = kotlin.math.abs(y - 72)
            val inTriangle = if (triangleFirst) x in triangle - 23 + half * 2..triangle + 22
            else x in triangle - 23 + half * 2..triangle + 22
            pixels[y * width + x] = if (inSquare || inHome || inTriangle) 0xECECEC else 0xD0D0D0
        }
        return pixels
    }

    @Test
    fun findsButtonsOnEitherSide() {
        val left = Layout.detect(bar(false), width, height)!!
        assertEquals(348f, left.recents * width, 1.5f)
        assertEquals(862f, left.back * width, 1.5f)
        assertEquals(72.5f, left.y * height, 1.5f)
        val right = Layout.detect(bar(true), width, height)!!
        assertEquals(862f, right.recents * width, 1.5f)
    }

    @Test
    fun zonesDoNotOverlap() {
        val spans = listOf(Zone.LEFT, Zone.RECENTS, Zone.HOME, Zone.BACK, Zone.RIGHT)
            .map { Layout.DEFAULT.span(it, width) }
        spans.zipWithNext { a, b -> assertTrue(a.first + a.second <= b.first + 1) }
        assertTrue(spans.all { it.second in 1..width / 3 })
    }
}
