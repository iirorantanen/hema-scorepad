package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A judge known by the name under My name on their phone, with the link stood in for as in [JudgeListTest]: each judge's
 * device by a name in capitals, and the identifier that device sends on joining by the same name in small letters.
 */
class JudgeNameTest {
    /** The list with [device] asking to join with the text its device writes, and accepted. */
    private fun JudgeList<String>.joined(device: String, myName: String = ""): JudgeList<String> {
        val (id, name) = readJoin(joinText(device.lowercase(), myName))
        val asked = checkNotNull(ask(id, device, name))
        return asked.waiting.firstOrNull { it.device == device }?.let { asked.accept(it.code) } ?: asked
    }

    @Test
    fun `a judge's device sends My name with its identifier, and a phone with no name sends none`() {
        assertEquals("a" to "Anna", readJoin(joinText("a", "Anna")))
        assertEquals("a" to null, readJoin(joinText("a", "")))
    }

    @Test
    fun `a name a device sends is kept as My name keeps it`() {
        assertEquals("a" to "Annabella Marian", readJoin("a\n  Annabella Mariana Smith"))
        assertEquals("a" to null, readJoin("a\n   "))
    }

    @Test
    fun `a name a device sends shows no character that hides it or turns the line around`() {
        assertEquals("a" to "73 :nioj ot", readJoin("a\n‮73 :nioj ot"))
        assertEquals("a" to null, readJoin("a\n​​"))
    }

    @Test
    fun `a named judge shows in the settings as name and number, and on the line under the bout timer by name alone`() {
        val (number, place) = JudgeList<String>().joined("A", "Anna").places.entries.single()

        assertEquals("Anna (Judge 1)", place.listedAs(number))
        assertEquals("Anna", place.shownAs(number))
    }

    @Test
    fun `a judge with no name shows as Judge and their number, beside a named one`() {
        val judges = JudgeList<String>().joined("A").joined("B", "Ben").places

        assertEquals(listOf("Judge 1", "Ben (Judge 2)"), judges.map { (number, place) -> place.listedAs(number) })
        assertEquals(listOf("Judge 1", "Ben"), judges.map { (number, place) -> place.shownAs(number) })
    }

    @Test
    fun `a gone named judge keeps their name`() {
        val place = JudgeList<String>().joined("A", "Anna").drop("A").places.getValue(1)

        assertEquals("Anna (Judge 1)", place.listedAs(1))
    }

    @Test
    fun `a judge asking to join shows their name with the code, and with no name the code alone`() {
        val named = checkNotNull(JudgeList<String>().ask("a", "A", "Anna")).waiting.single()
        val unnamed = checkNotNull(JudgeList<String>().ask("b", "B", null)).waiting.single()

        assertEquals("Asking to join: Anna (${named.code})", named.asking)
        assertEquals("Asking to join: ${unnamed.code}", unnamed.asking)
    }

    @Test
    fun `two judges of the same name both join, told apart by number`() {
        val judges = JudgeList<String>().joined("A", "Anna").joined("B", "Anna")

        assertEquals(listOf("Anna (Judge 1)", "Anna (Judge 2)"), judges.places.map { (number, place) -> place.listedAs(number) })
    }

    @Test
    fun `a judge who leaves, changes My name and joins again into their place shows the new name`() {
        val judges = JudgeList<String>().joined("A", "Anna").drop("A").joined("A", "Ben")

        assertEquals("Ben (Judge 1)", judges.places.getValue(1).listedAs(1))
    }

    @Test
    fun `a waiting judge asking again shows the name sent last`() {
        val judges = checkNotNull(checkNotNull(JudgeList<String>().ask("a", "A", "Anna")).ask("a", "A2", "Ben"))

        assertEquals("Ben", judges.waiting.single().name)
    }
}
