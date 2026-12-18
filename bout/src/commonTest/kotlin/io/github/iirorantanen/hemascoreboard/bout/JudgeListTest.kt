package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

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

    private fun asked(list: JudgeList<String>, vararg devices: String): JudgeList<String> =
        devices.fold(list) { judges, device -> checkNotNull(judges.ask(device.lowercase(), device)) }

    private fun JudgeList<String>.codeOf(device: String): Int = waiting.single { it.device == device }.code

    @Test
    fun `a judge asking to join holds no number until accepted, and waits in the order they asked`() {
        val judges = asked(JudgeList(), "A", "B")

        assertEquals(emptyMap(), judges.places)
        assertEquals(listOf("A", "B"), judges.waiting.map { it.device })
        assertTrue(judges.waiting.all { it.code in 10..99 })
    }

    @Test
    fun `Accept gives the lowest free number`() {
        val list = JudgeList(joined("A", "B", "C") - 2)
        val judges = asked(list, "E")

        val accepted = judges.accept(judges.codeOf("E"))

        assertEquals(JudgePlace("e", "E"), accepted.places[2])
        assertEquals(emptyList(), accepted.waiting)
        assertEquals(setOf(1, 2, 3), accepted.places.connected)
    }

    @Test
    fun `Refuse leaves the list as it was`() {
        val list = JudgeList(joined("A"))
        val judges = asked(list, "E")

        assertEquals(list, judges.refuse(judges.codeOf("E")))
    }

    @Test
    fun `Refuse lets only that judge go, and the others wait on`() {
        val list = JudgeList(joined("A"))
        val judges = asked(list, "E", "F")

        val refused = judges.refuse(judges.codeOf("E"))

        assertEquals(list.places, refused.places)
        assertEquals(judges.waiting.drop(1), refused.waiting)
    }

    @Test
    fun `Accept of a code no judge waits under changes nothing`() {
        val judges = asked(JudgeList(joined("A")), "E")
        val other = (10..99).first { it != judges.codeOf("E") }

        assertEquals(judges, judges.accept(other))
        assertEquals(judges.accept(judges.codeOf("E")), judges.accept(judges.codeOf("E")).accept(judges.codeOf("E")))
    }

    @Test
    fun `Accept with every number held changes nothing`() {
        val judges = JudgeList(joined("A", "B", "C", "D"), listOf(WaitingJudge("e", "E", 37)))

        assertEquals(judges, judges.accept(37))
    }

    @Test
    fun `a device asking again while it waits keeps its one request and its code`() {
        val judges = asked(JudgeList(), "E")

        assertEquals(judges, judges.ask("e", "E"))
    }

    @Test
    fun `a waiting judge asking again from a new link keeps their one request and its code, on the new link`() {
        val judges = asked(JudgeList(), "E", "F")

        val again = checkNotNull(judges.ask("e", "E2"))

        assertEquals(listOf(WaitingJudge("e", "E2", judges.codeOf("E")), judges.waiting[1]), again.waiting)
    }

    @Test
    fun `a waiting judge whose link drops is no longer listed`() {
        val list = JudgeList(joined("A"))

        assertEquals(list, asked(list, "E").drop("E"))
    }

    @Test
    fun `two waiting judges never share a code`() {
        // 90 codes from 10 to 99 for 90 judges, so the last takes the one code left.
        val judges = asked(JudgeList(), *Array(90) { "D$it" })

        assertEquals((10..99).toSet(), judges.waiting.map { it.code }.toSet())
        assertNull(judges.ask("x", "X"))
    }

    @Test
    fun `with four places held, gone ones included, every waiting judge is let go`() {
        val judges = asked(JudgeList(joined("A", "B", "C").drop("B")), "E", "F")

        val full = judges.accept(judges.codeOf("E"))

        assertEquals(listOf(1, 2, 3, 4), full.places.keys.toList())
        assertEquals(emptyList(), full.waiting)
        assertNull(full.ask("g", "G"))
    }

    @Test
    fun `a judge joining with the identifier of a held place gets that number back with no acceptance`() {
        val judges = asked(JudgeList(joined("A", "B", "C", "D").drop("B")), "B")

        assertEquals(JudgePlace("b", "B"), judges.places[2])
        assertEquals(emptyList(), judges.waiting)
    }

    @Test
    fun `a removed judge joining again waits for acceptance`() {
        val judges = asked(JudgeList(joined("A", "B")).remove(1), "A")

        assertEquals(listOf(2), judges.places.keys.toList())
        assertEquals(listOf("A"), judges.waiting.map { it.device })
    }

    @Test
    fun `the code a waiting device is told reads back, and is no bout`() {
        assertEquals(37, waitingCode(waitingText(37)))
        assertNull(judgedBout(waitingText(37)))
        assertNull(waitingCode(BoutState(Settings()).judgeText()))
        assertNull(waitingCode("${JUDGE_LINK_VERSION + 1} wait 37"))
        assertNull(waitingCode("$JUDGE_LINK_VERSION full 37"))
        assertNull(waitingCode("$JUDGE_LINK_VERSION wait x"))
        assertNull(waitingCode(JUDGES_FULL_TEXT))
    }

    @Test
    fun `the text that has a device read the bout is version 5's, and neither a code nor a bout`() {
        assertEquals(5, JUDGE_LINK_VERSION)
        assertEquals("5 read", READ_TEXT)
        assertNull(waitingCode(READ_TEXT))
        assertNull(judgedBout(READ_TEXT))
    }
}
