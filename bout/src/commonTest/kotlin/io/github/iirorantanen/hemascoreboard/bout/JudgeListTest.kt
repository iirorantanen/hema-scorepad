package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The referee's judge list, with each judge's device stood in for by a name. */
class JudgeListTest {
    private fun joined(vararg devices: String): Map<Int, String> =
        devices.fold(emptyMap()) { judges, device -> checkNotNull(judges.join(device)) }

    @Test
    fun `joining judges take Judge 1, 2, 3 and 4 in turn`() {
        assertEquals(mapOf(1 to "a", 2 to "b", 3 to "c", 4 to "d"), joined("a", "b", "c", "d"))
    }

    @Test
    fun `after Judge 2 drops, the next judge takes Judge 2`() {
        val judges = joined("a", "b", "c").leave("b")

        assertEquals(mapOf(1 to "a", 3 to "c"), judges)
        assertEquals(mapOf(1 to "a", 2 to "e", 3 to "c"), judges.join("e"))
    }

    @Test
    fun `the list shows in number order`() {
        val judges = joined("a", "b", "c").leave("a").leave("b").join("e")!!.join("f")!!

        assertEquals(listOf(1, 2, 3), judges.keys.toList())
        assertEquals(listOf("e", "f", "c"), judges.values.toList())
    }

    @Test
    fun `a fifth judge is refused as full`() {
        val judges = joined("a", "b", "c", "d")

        assertNull(judges.join("e"))
        assertEquals(MAX_JUDGES, judges.size)
    }

    @Test
    fun `a judge already joined keeps their number`() {
        assertEquals(joined("a", "b"), joined("a", "b").join("a"))
        assertEquals(joined("a", "b", "c", "d"), joined("a", "b", "c", "d").join("d"))
    }
}
