package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals

class ResultsShareTextTest {
    // The results a scoreboard reads from the store, one stored line each, newest first.
    private fun shared(vararg lines: String): String {
        val scoreboard = Scoreboard(InMemoryBoutStore(results = lines.joinToString("\n"))) {}
        // The UI hands in each date and time in the device's own format; here the minute is the millisecond kept.
        return scoreboard.results.shareText { "17/12/2026 19:4${it.kept.toEpochMilliseconds()}" }
    }

    @Test
    fun `a named result with its place gives the date, ruleset and place, then the score with each name and colour`() {
        assertEquals(
            "Results, HEMA Scorepad\n\n17/12/2026 19:42 · Nordic 3–2 · Semifinals\nAnna (Red) 5 – Ben (Blue) 3",
            shared("2\t5\t3\t-\tNordic 3–2\tAnna\tBen\tfenced:semifinals"),
        )
    }

    @Test
    fun `an unnamed fencer is their colour, and a result kept with no place names none`() {
        assertEquals("Results, HEMA Scorepad\n\n17/12/2026 19:41 · Points only\nAnna (Red) 5 – Blue 3", shared("1\t5\t3\t-\tPoints only\tAnna\t"))
        assertEquals("Results, HEMA Scorepad\n\n17/12/2026 19:41 · Points only\nRed 5 – Blue 3", shared("1\t5\t3\t-\tPoints only\t\t"))
    }

    @Test
    fun `a result with hit points says hit points left after each number`() {
        assertEquals(
            "Results, HEMA Scorepad\n\n17/12/2026 19:41 · Health\nRed 3 hit points left – Blue 0 hit points left",
            shared("1\t3\t0\t-\tHealth\t\t\thitpoints"),
        )
    }

    @Test
    fun `doubles and warnings follow on lines of their own only where the result kept them, and no winner is named`() {
        assertEquals(
            "Results, HEMA Scorepad\n\n17/12/2026 19:41 · Points only · Pool B\nRed 4 – Blue 1\nDoubles: 2\nWarnings: Red 0, Blue 1",
            shared("1\t4\t1\t2\tPoints only\t\t\twarnings:0,1\tfenced:pool-B"),
        )
        assertEquals("Results, HEMA Scorepad\n\n17/12/2026 19:41 · Points only\nRed 4 – Blue 1\nWarnings: Red 0, Blue 0", shared("1\t4\t1\t-\tPoints only\t\t\twarnings:0,0"))
    }

    @Test
    fun `a score below 0 has the point log's minus sign`() {
        assertEquals("Results, HEMA Scorepad\n\n17/12/2026 19:41 · Below\nRed −1 – Blue 0", shared("1\t-1\t0\t-\tBelow\t\t"))
    }

    @Test
    fun `several results are blocks newest first, a blank line between them`() {
        assertEquals(
            "Results, HEMA Scorepad\n\n" +
                "17/12/2026 19:43 · Points only\nAnna (Red) 1 – Ben (Blue) 0\n\n" +
                "17/12/2026 19:42 · Points only\nRed 2 – Blue 2\nDoubles: 1\n\n" +
                "17/12/2026 19:41 · Points only\nRed 0 – Cid (Blue) 3",
            shared("3\t1\t0\t-\tPoints only\tAnna\tBen", "2\t2\t2\t1\tPoints only\t\t", "1\t0\t3\t-\tPoints only\t\tCid"),
        )
    }
}
