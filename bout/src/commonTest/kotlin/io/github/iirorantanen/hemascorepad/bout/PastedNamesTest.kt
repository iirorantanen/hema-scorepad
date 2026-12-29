package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PastedNamesTest {
    private fun names(text: String) = readPastedNames(text).names

    @Test
    fun `each line is one name, in the order of the list, without spaces at either end`() {
        assertEquals(listOf("Cecilia", "Anna", "Bertil"), names("Cecilia\n  Anna  \nBertil"))
        assertEquals(listOf("Anna", "Bertil"), names("Anna\r\nBertil\r\n"))
    }

    @Test
    fun `a line with no name in it is passed over`() {
        assertEquals(listOf("Anna", "Bertil"), names("\n\nAnna\n   \n\t\nBertil\n"))
        assertEquals(emptyList(), names(""))
    }

    @Test
    fun `a comma stays in the name and a tab becomes a space`() {
        assertEquals(listOf("Virtanen, Anna", "Bertil Berg"), names("Virtanen, Anna\nBertil\tBerg"))
    }

    @Test
    fun `a number at the start of a line is dropped when a full stop or a bracket follows it`() {
        assertEquals(listOf("Anna", "Bertil", "Cecilia"), names("1. Anna\n 2) Bertil\n12.\tCecilia"))
        assertEquals(listOf("Anna", "Bertil"), names("1. Anna\n2.\n3) \nBertil"))
        assertEquals(listOf("3 Anna", "Bertil 2.", "4"), names("3 Anna\nBertil 2.\n4"))
    }

    @Test
    fun `a name longer than 24 characters is cut`() {
        assertEquals(listOf("Maximiliana Wolfeschlege"), names("1. Maximiliana Wolfeschlegelstein"))
        assertEquals(listOf("Maximiliana Wolfeschlege"), names("Maximiliana Wolfeschlege"))
    }

    private val noneEntered = listOf("", " ", "")
    private fun line(text: String, entered: List<String> = noneEntered) = readPastedNames(text).lineText(entered)
    private fun list(count: Int) = (1..count).joinToString("\n") { "Fencer $it" }

    @Test
    fun `the line under the field counts the names, those cut and those entered that they replace`() {
        val long = "Maximiliana Wolfeschlegelstein"
        val entered = listOf("Anna", "", "Bertil", " ", "Cecilia", "David", "Eva")

        assertEquals("1 name", line("Anna"))
        assertEquals("12 names", line(list(12)))
        assertEquals("1 name", line("  Maximiliana Wolfeschlege  "))
        assertEquals("1 name, 1 cut to 24 characters", line(long))
        assertEquals("2 names, in place of the 1 entered", line("Anna\nBertil", listOf("Eva", "", "")))
        assertEquals("12 names, 2 cut to 24 characters, in place of the 5 entered", line("$long\n${list(10)}\n2. $long", entered))
    }

    @Test
    fun `with no name in the list the line asks for one and the names cannot be used`() {
        listOf("", " \n ", "1.\n2)").forEach { text ->
            assertEquals("Paste or type the names, one per line", line(text, listOf("Anna", "", "")))
            assertFalse(readPastedNames(text).canUse)
        }
    }

    @Test
    fun `32 names can be used and 33 cannot`() {
        assertEquals("32 names", line(list(32)))
        assertTrue(readPastedNames(list(32)).canUse)
        assertTrue(readPastedNames("Anna").canUse)
        assertEquals("At most 32 names for 4 pools", line(list(33), listOf("Anna", "", "")))
        assertFalse(readPastedNames(list(33)).canUse)
    }

    @Test
    fun `the names fill one name field each, and at least three fields show`() {
        assertEquals(listOf("Anna", "Bertil", ""), readPastedNames("Anna\nBertil").fields)
        assertEquals(listOf("Anna", "anna", "Bertil", "Cecilia"), readPastedNames("Anna\nanna\nBertil\nCecilia").fields)
        val seventeen = readPastedNames(list(17)).fields
        assertEquals(17, seventeen.size)
        assertEquals("At most 16 names for 2 pools", poolNamesProblem(seventeen, pools = 2))
    }
}
