package com.l0gic0l.chances.tools

import org.junit.Assert.assertEquals
import org.junit.Test

class WheelTest {
    @Test
    fun slicesAreAsBigAsTheirWeights() {
        assertEquals(listOf(0f, 72f, 288f, 360f), bounds(listOf(1, 3, 1)))
        // Every tenth of a degree once: what stands under the pointer is as likely as it is big.
        val hits = (0 until 3600).groupingBy { segmentAt(it / 10f + 0.05f, bounds(listOf(1, 3, 1))) }.eachCount()
        assertEquals(mapOf(0 to 720, 1 to 2160, 2 to 720), hits.toSortedMap())
    }

    @Test
    fun everyTurnEndsOnASlice() {
        for (n in 2..24) {
            val edges = bounds(List(n) { it % 5 + 1 })
            for (r in listOf(0f, -0f, 360f, -360f, 1e-7f, -1e-7f, 359.99997f, 123456.7f)) assert(segmentAt(r, edges) in 0 until n)
        }
    }
}
