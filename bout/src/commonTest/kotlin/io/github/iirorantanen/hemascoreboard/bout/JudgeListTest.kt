package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The referee's judge list, with the link stood in for: each judge's device by a name in capitals, and the identifier
 * that device sends on joining by the same name in small letters.
 */
class JudgeListTest {
    private fun joined(vararg devices: String): Map<Int, JudgePlace<String>> =
        devices.fold(emptyMap()) { judges, device -> checkNotNull(judges.join(device.lowercase(), device)) }

    @Test
    fun `joining judges take Judge 1, 2, 3 and 4 in turn`() {
        assertEquals(mapOf(1 to "A", 2 to "B", 3 to "C", 4 to "D"), joined("A", "B", "C", "D").mapValues { it.value.device })
        assertEquals(setOf(1, 2, 3, 4), joined("A", "B", "C", "D").connected)
    }

    @Test
    fun `a judge whose link drops is gone and keeps their number`() {
        val judges = joined("A", "B", "C").drop("B")

        assertEquals(JudgePlace<String>("b", null), judges[2])
        assertEquals(listOf(1, 2, 3), judges.keys.toList())
        assertEquals(setOf(1, 3), judges.connected)
    }

    @Test
    fun `a gone judge's number is not taken by a new judge`() {
        assertEquals(4, joined("A", "B", "C").drop("A").join("e", "E")!!.entries.single { it.value.device == "E" }.key)
    }

    @Test
    fun `with three judges connected and one gone, a fifth judge is refused as full`() {
        val judges = joined("A", "B", "C", "D").drop("C")

        assertNull(judges.join("e", "E"))
        assertEquals(MAX_JUDGES, judges.size)
    }

    @Test
    fun `a judge joining with the identifier of a gone judge gets that number back`() {
        val judges = joined("A", "B", "C", "D").drop("B").join("b", "B2")

        assertEquals(JudgePlace("b", "B2"), judges?.get(2))
        assertEquals(setOf(1, 2, 3, 4), judges?.connected)
    }

    @Test
    fun `Remove frees the number, and the next new judge takes it as the lowest free number`() {
        val removed = joined("A", "B", "C").drop("A") - 1

        assertEquals(listOf(2, 3), removed.keys.toList())
        assertEquals(JudgePlace("e", "E"), removed.join("e", "E")?.get(1))
    }

    @Test
    fun `Remove frees a connected judge's number too`() {
        assertEquals(JudgePlace("e", "E"), (joined("A", "B", "C") - 2).join("e", "E")?.get(2))
    }

    @Test
    fun `a removed judge joining again joins as a new judge`() {
        val judges = (joined("A", "B", "C") - 1).join("e", "E")!!.join("a", "A")

        assertEquals(JudgePlace("a", "A"), judges?.get(4))
    }

    @Test
    fun `switching Judges off clears gone judges too, so a gone judge joins again as a new judge`() {
        // Judge 1, "a", was gone when Judges went off; switching it on again starts an empty list, as JudgeLink does.
        val judges = emptyMap<Int, JudgePlace<String>>().join("c", "C")!!.join("a", "A")

        assertEquals(JudgePlace("a", "A"), judges?.get(2))
    }

    @Test
    fun `the list shows in number order`() {
        val judges = (joined("A", "B", "C") - 1 - 2).join("e", "E")!!.join("f", "F")!!

        assertEquals(listOf(1, 2, 3), judges.keys.toList())
        assertEquals(listOf("E", "F", "C"), judges.values.map { it.device })
    }

    @Test
    fun `a judge already joined keeps their number`() {
        assertEquals(joined("A", "B"), joined("A", "B").join("a", "A"))
        assertEquals(joined("A", "B", "C", "D"), joined("A", "B", "C", "D").join("d", "D"))
    }

    @Test
    fun `a device that is no judge drops nothing`() {
        assertEquals(joined("A", "B"), joined("A", "B").drop("E"))
    }
}
