package io.github.iirorantanen.hemascoreboard.desktop

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ToneTest {
    /** How strongly the samples hold the pitch [hz], from 0 for none to 1 for a full-scale sine. */
    private fun strength(samples: ByteArray, hz: Int): Double {
        val values = (0 until samples.size / 2).map { ((samples[2 * it + 1].toInt() shl 8) or (samples[2 * it].toInt() and 0xff)).toDouble() / Short.MAX_VALUE }
        val re = values.withIndex().sumOf { (i, v) -> v * cos(2 * PI * hz * i / RATE) }
        val im = values.withIndex().sumOf { (i, v) -> v * sin(2 * PI * hz * i / RATE) }
        return 2 * hypot(re, im) / values.size
    }

    @Test
    fun `the tone lasts as long as asked and holds the two pitches of the other versions`() {
        val samples = toneSamples(200)
        assertEquals(RATE / 5 * 2, samples.size)
        assertTrue(abs(strength(samples, 941) - 0.25) < 0.01)
        assertTrue(abs(strength(samples, 1336) - 0.25) < 0.01)
        assertTrue(strength(samples, 1100) < 0.01)
    }
}
