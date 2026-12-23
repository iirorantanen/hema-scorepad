package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals

class PoolReportTest {
    private val names = listOf("Anna", "Bertil", "Cecilia")

    private val date = "2026-12-22"

    private val head = "Pool, HEMA Scorepad\nExported $date\n\nPool table\n"

    private val threeAWin = TableOrder("Three a win", win = 3, tie = 1, loss = 0, thenBy = listOf(TableKey.DIFFERENCE, TableKey.NOTHING, TableKey.NOTHING))

    // A scoreboard with a pool of [names] open under [order], doubles and warnings on, and a warning limit across bouts where [across].
    private fun pool(order: TableOrder? = null, across: Boolean = false) = Scoreboard(InMemoryBoutStore()) {}.apply {
        val ruleset = Ruleset("Club", warningLimitAcrossBoutsOn = across)
        handle(RefereeAction.SaveRuleset(ruleset))
        handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(ruleset = ruleset, doublesOn = true, warningsOn = true, simpleModeOn = false)))
        order?.let(::saveTableOrder)
        startPool(names)
    }

    // Opens the bout of [first] and [second] and fences it to their scores, with [doubles] doubles and a warning for each of [warned].
    private fun Scoreboard.fence(first: String, second: String, firstScore: Int, secondScore: Int, doubles: Int = 0, warned: List<String> = emptyList()) {
        val order = pool!!.order
        val place = order.indices.single { order[it].values.toSet() == setOf(first, second) }
        openPoolBout(place)
        fun side(name: String) = Fencer.entries.single { order[place][it] == name }
        repeat(firstScore) { handle(RefereeAction.AwardPoint(side(first))) }
        repeat(secondScore) { handle(RefereeAction.AwardPoint(side(second))) }
        repeat(doubles) { handle(RefereeAction.RecordDouble) }
        warned.forEach { handle(RefereeAction.RecordWarning(side(it))) }
    }

    // Records all three bouts, one double in Anna's bout with Bertil and one in Bertil's with Cecilia, Anna warned in each of hers.
    private fun Scoreboard.fenceAll() = apply {
        fence("Anna", "Bertil", 5, 2, doubles = 1, warned = listOf("Anna"))
        recordScore()
        fence("Bertil", "Cecilia", 4, 1, doubles = 1)
        recordScore()
        fence("Anna", "Cecilia", 4, 2, warned = listOf("Anna"))
        recordScore()
    }

    private val Scoreboard.report get() = pool!!.reportText(date)

    @Test
    fun `the report of a pool just started has every count 0, in the order entered`() {
        val zero = "W 0, T 0, L 0, + 0, − 0, ± 0"
        assertEquals(head + "Table order: Wins\n1. Anna: $zero\n2. Bertil: $zero\n3. Cecilia: $zero\n", pool().report)
    }

    @Test
    fun `the report of recorded bouts under Wins gives the pool table, and exporting changes nothing`() {
        val scoreboard = pool().fenceAll()
        val before = Triple(scoreboard.pool, scoreboard.bout, scoreboard.results)
        assertEquals(
            head + "Table order: Wins\n" +
                "1. Anna: W 2, T 0, L 0, + 9, − 4, ± +5\n" +
                "2. Bertil: W 1, T 0, L 1, + 6, − 6, ± 0\n" +
                "3. Cecilia: W 0, T 0, L 2, + 3, − 8, ± −5\n",
            scoreboard.report,
        )
        assertEquals(before, Triple(scoreboard.pool, scoreboard.bout, scoreboard.results))
    }

    @Test
    fun `under a custom table order the report names it and gives TP first`() {
        assertEquals(
            head + "Table order: Three a win\n" +
                "1. Anna: TP 6, W 2, T 0, L 0, + 9, − 4, ± +5\n" +
                "2. Bertil: TP 3, W 1, T 0, L 1, + 6, − 6, ± 0\n" +
                "3. Cecilia: TP 0, W 0, T 0, L 2, + 3, − 8, ± −5\n",
            pool(threeAWin).fenceAll().report,
        )
    }

    @Test
    fun `in a pool that counts doubles the report gives D last`() {
        assertEquals(
            head + "Table order: Three a win\n" +
                "1. Anna: TP 6, W 2, T 0, L 0, + 9, − 4, ± +5, D 1\n" +
                "2. Bertil: TP 3, W 1, T 0, L 1, + 6, − 6, ± 0, D 2\n" +
                "3. Cecilia: TP 0, W 0, T 0, L 2, + 3, − 8, ± −5, D 1\n",
            pool(threeAWin.copy(thenBy = listOf(TableKey.FEWEST_DOUBLES, TableKey.NOTHING, TableKey.NOTHING))).fenceAll().report,
        )
    }

    @Test
    fun `a withdrawn fencer whose bouts count reads withdrawn, with their counts`() {
        val report = pool().fenceAll().apply { withdraw("Bertil") }.report
        assertEquals("2. Bertil, withdrawn: W 1, T 0, L 1, + 6, − 6, ± 0", report.lines()[6])
    }

    @Test
    fun `a withdrawn fencer whose bouts do not count goes last and reads withdrawn, bouts not counted`() {
        val report = pool(threeAWin).apply {
            fence("Anna", "Bertil", 5, 2)
            recordScore()
            withdraw("Anna")
        }.report
        assertEquals("3. Anna, withdrawn: bouts not counted", report.lines()[7])
    }

    @Test
    fun `a count of warnings across bouts follows the name, after withdrawn`() {
        val scoreboard = pool(across = true).fenceAll()
        assertEquals("1. Anna, 2 warnings: W 2, T 0, L 0, + 9, − 4, ± +5", scoreboard.report.lines()[5])
        assertEquals("2. Bertil: W 1, T 0, L 1, + 6, − 6, ± 0", scoreboard.report.lines()[6])
        scoreboard.withdraw("Anna")
        assertEquals("1. Anna, withdrawn, 2 warnings: W 2, T 0, L 0, + 9, − 4, ± +5", scoreboard.report.lines()[5])
    }

    @Test
    fun `the warnings of the pool bout on the scoreboard are in the count, its score is not, and undo takes one out`() {
        val scoreboard = pool(across = true)
        scoreboard.fence("Anna", "Bertil", 3, 0, warned = listOf("Anna", "Anna"))
        assertEquals("1. Anna, 2 warnings: W 0, T 0, L 0, + 0, − 0, ± 0", scoreboard.report.lines()[5])
        scoreboard.handle(RefereeAction.Undo)
        assertEquals("1. Anna, 1 warning: W 0, T 0, L 0, + 0, − 0, ± 0", scoreboard.report.lines()[5])
    }

    @Test
    fun `the report of an added shared pool has its letter in the first line`() {
        val first = Scoreboard(InMemoryBoutStore()) {}.apply { startPool(names + listOf("David", "Eva", "Frida"), 2) }
        val other = Scoreboard(InMemoryBoutStore()) {}.apply {
            handle(RefereeAction.ChangeSettings(Settings()))
            addSharedPool(first.handOver(1)!!)
        }
        val zero = "W 0, T 0, L 0, + 0, − 0, ± 0"
        assertEquals(
            "Pool B, HEMA Scorepad\nExported $date\n\nPool table\nTable order: Wins\n1. Bertil: $zero\n2. Cecilia: $zero\n3. Frida: $zero\n",
            other.report,
        )
    }

    @Test
    fun `the suggested file name is the pool's own, and a screen reader tells the two reports apart`() {
        assertEquals("hema-scorepad-pool-2026-12-22.txt", reportFileName(date, tournament = false))
        assertEquals("Export the pool report", exportReportName(tournament = false))
        assertEquals("Export the tournament report", exportReportName(tournament = true))
    }
}
