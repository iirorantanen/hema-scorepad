package io.github.iirorantanen.hemascoreboard.desktop

import kotlin.test.Test
import kotlin.test.assertEquals

class FullScreenKeyTest {
    @Test
    fun `each press switches once`() {
        val key = FullScreenKey()
        val first = key.press(1000)
        key.release(1100)
        assertEquals(listOf(true, true), listOf(first, key.press(2000)))
    }

    @Test
    fun `a press after another window got the release switches`() {
        val key = FullScreenKey()
        key.press(1000)
        key.clear()
        assertEquals(true, key.press(3000))
    }

    @Test
    fun `a held key that repeats its press switches once`() {
        val key = FullScreenKey()
        val switches = (0..20).map { key.press(1000L + it * 30) }
        assertEquals(listOf(true) + List(20) { false }, switches)
    }

    @Test
    fun `a held key that repeats as a release and a press at the same moment switches once`() {
        val key = FullScreenKey()
        val switches = mutableListOf(key.press(1000))
        (1..20).forEach {
            key.release(1500L + it * 30)
            switches += key.press(1500L + it * 30)
        }
        assertEquals(listOf(true) + List(20) { false }, switches)
    }
}
