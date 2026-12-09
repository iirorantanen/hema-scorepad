package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class PoolTextTest {
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    @Test
    fun `the pool gives a bout's pair, its recorded score or none, the line of the bout on the scoreboard and the record question's body`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 4)
        scoreboard.award(Fencer.BLUE, 2)
        scoreboard.recordScore()
        scoreboard.openPoolBout(1)
        scoreboard.award(Fencer.RED, 1)

        val pool = scoreboard.pool!!
        assertEquals("Anna against Bertil", pool.pairText(0))
        assertEquals("Bertil against Cecilia", pool.pairText(1))
        assertEquals("4–2", pool.recordedText(0))
        assertNull(pool.recordedText(1))
        assertEquals("On the scoreboard: 1–0", scoreboard.bout.onScoreboardText())
        assertEquals("Bertil 1 – Cecilia 0", scoreboard.bout.recordText())
    }

    @Test
    fun `a bout ended at the double limit says lost by both in its recorded score and in the record question's body`() {
        val ruleset = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.handle(RefereeAction.SaveRuleset(ruleset))
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(ruleset = ruleset, doublesOn = true, simpleModeOn = false)))
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 4)
        scoreboard.award(Fencer.BLUE, 2)
        repeat(3) { scoreboard.handle(RefereeAction.RecordDouble) }

        assertEquals("Anna 4 – Bertil 2\nLost by both: the double limit was reached.", scoreboard.bout.recordText())
        scoreboard.recordScore()
        assertEquals("4–2, lost by both", scoreboard.pool!!.recordedText(0))
    }

    @Test
    fun `the withdraw question's body says whether a fencer's recorded bouts still count`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        val pool = scoreboard.pool!!
        listOf(0, 1, 2).filter { "Anna" in pool.order[it].values }.forEach { place ->
            scoreboard.openPoolBout(place)
            scoreboard.award(Fencer.RED, 1)
            scoreboard.recordScore()
        }

        assertEquals("Their bouts not yet fenced will not be fenced.\nTheir recorded bouts still count.", scoreboard.pool!!.withdrawText("Anna"))
        assertEquals("Their bouts not yet fenced will not be fenced.\nNone of their bouts will count.", scoreboard.pool!!.withdrawText("Bertil"))
    }

    @Test
    fun `Next bout's question body gives the score on the scoreboard, the double limit note when reached, and the next bout's names`() {
        val ruleset = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.handle(RefereeAction.SaveRuleset(ruleset))
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(ruleset = ruleset, doublesOn = true, simpleModeOn = false)))
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        scoreboard.openPoolBout(0)
        assertNull(scoreboard.pool!!.nextBoutText(scoreboard.bout), "not begun, so Next bout does not show")

        scoreboard.award(Fencer.RED, 4)
        scoreboard.award(Fencer.BLUE, 2)
        assertEquals("Anna 4 – Bertil 2\nNext: Bertil – Cecilia", scoreboard.pool!!.nextBoutText(scoreboard.bout))

        repeat(3) { scoreboard.handle(RefereeAction.RecordDouble) }
        assertEquals(
            "Anna 4 – Bertil 2\nLost by both: the double limit was reached.\nNext: Bertil – Cecilia",
            scoreboard.pool!!.nextBoutText(scoreboard.bout),
        )
    }

    @Test
    fun `a bout that does not count, a withdrawn fencer's pool table row and the ranking's rows give their notes`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        scoreboard.withdraw("Bertil")
        val pool = scoreboard.pool!!
        val counted = pool.order.indices.single { "Bertil" !in pool.order[it].values }
        assertEquals("Not counted", pool.notCountedText(pool.order.indices.first { it != counted }))
        assertNull(pool.notCountedText(counted))
        assertEquals("Withdrawn", pool.table.single { it.name == "Bertil" }.noteText())
        assertNull(pool.table.single { it.name == "Anna" }.noteText())

        val tournament = Scoreboard(InMemoryBoutStore()) {}
        tournament.startPool(listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida"), 2)
        val inA = tournament.pools[0].names.first()
        val inB = tournament.pools[1].names.first()
        tournament.withdraw(inB)
        val ranking = tournament.tournament!!.ranking
        assertEquals("Pool A", ranking.single { it.row.name == inA }.noteText())
        assertEquals("Pool B, withdrawn", ranking.single { it.row.name == inB }.noteText())
    }

    @Test
    fun `a pool table row's difference is points scored minus received from the bouts that count, written +4, 0 or −4`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David", "Eva"))
        fun fence(red: String, blue: String, redScore: Int, blueScore: Int) {
            val order = scoreboard.pool!!.order
            val place = order.indices.single { order[it].values.toSet() == setOf(red, blue) }
            scoreboard.openPoolBout(place)
            val first = order[place].getValue(Fencer.RED)
            scoreboard.award(Fencer.RED, if (first == red) redScore else blueScore)
            scoreboard.award(Fencer.BLUE, if (first == red) blueScore else redScore)
            scoreboard.recordScore()
        }
        fence("Anna", "Bertil", 5, 1)
        fence("Cecilia", "Eva", 2, 2)
        fence("Anna", "David", 0, 5)
        // David's bouts stop counting, so Anna's 0–5 against him with them.
        scoreboard.withdraw("David")

        val table = scoreboard.pool!!.table.associateBy { it.name }
        assertEquals("+4", table.getValue("Anna").differenceText())
        assertEquals("0", table.getValue("Cecilia").differenceText())
        assertEquals("−4", table.getValue("Bertil").differenceText())
        assertEquals(listOf("1", "0", "0", "5", "1", "+4"), table.getValue("Anna").countTexts())
        assertEquals(listOf("1", "1", "0", "0", "5", "1", "+4"), table.getValue("Anna").countTexts(ranked = true))
        assertEquals(List(7) { "–" }, table.getValue("David").countTexts(ranked = true))
    }

    @Test
    fun `a ranking row's bouts fenced counts each bout recorded in its pool, a bout lost by both among them, whatever the pool's size`() {
        val ruleset = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.handle(RefereeAction.SaveRuleset(ruleset))
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(ruleset = ruleset, doublesOn = true, simpleModeOn = false)))
        // Pool A, of 3: Anna, David, Eva. Pool B, of 4: Bertil, Cecilia, Frida, Gustav.
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida", "Gustav"), 2)
        scoreboard.tournament!!.pools.forEachIndexed { index, pool ->
            pool.order.indices.forEach { place ->
                scoreboard.openPoolBout(place, index)
                scoreboard.award(Fencer.RED, 1)
                // Pool B's first bout, Bertil–Gustav, is lost by both.
                if (index == 1 && place == 0) repeat(3) { scoreboard.handle(RefereeAction.RecordDouble) }
                scoreboard.recordScore()
            }
        }

        val ranking = scoreboard.tournament!!.ranking.associate { it.row.name to it.row }
        assertEquals(mapOf("Anna" to 2, "David" to 2, "Eva" to 2, "Bertil" to 3, "Cecilia" to 3, "Frida" to 3, "Gustav" to 3), ranking.mapValues { it.value.fenced })
        assertEquals(setOf(0), scoreboard.tournament!!.pools[1].lostByBoth)
    }

    @Test
    fun `Record score is offered only for a pool bout on the scoreboard that has begun, and undo back to not begun withdraws it`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.award(Fencer.RED, 1)
        assertFalse(scoreboard.canRecordScore, "no pool open")

        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        assertFalse(scoreboard.canRecordScore, "no pool bout on the scoreboard")

        scoreboard.openPoolBout(0)
        assertFalse(scoreboard.canRecordScore, "not begun")

        scoreboard.award(Fencer.RED, 1)
        assertTrue(scoreboard.canRecordScore)

        scoreboard.handle(RefereeAction.Undo)
        assertFalse(scoreboard.canRecordScore, "undone to not begun")
        scoreboard.recordScore()
        assertNull(scoreboard.pool!!.recordedText(0))
    }

    @Test
    fun `a result gives each fencer's name or colour, each score with or without hit points left, and its doubles and warnings lines when kept`() {
        val scoreboard = Scoreboard(storeOutOfSimpleMode()) {}
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(doublesOn = true, warningsOn = true)))
        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Anna"))
        scoreboard.award(Fencer.RED, 3)
        repeat(2) { scoreboard.handle(RefereeAction.RecordDouble) }
        scoreboard.handle(RefereeAction.RecordWarning(Fencer.BLUE))
        scoreboard.handle(RefereeAction.NewBout)
        val health = Ruleset("Health", listOf(3, 2), hitPoints = true)
        scoreboard.handle(RefereeAction.SaveRuleset(health))
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(ruleset = health, pointCap = 3, doublesOn = false, warningsOn = false)))
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(5.seconds)
        scoreboard.handle(RefereeAction.NewBout)

        val (hitPoints, named) = scoreboard.results
        assertEquals(listOf("Anna", "Blue"), Fencer.entries.map(named::nameText))
        assertEquals(listOf("Red", "Blue"), Fencer.entries.map(hitPoints::nameText))
        assertEquals("3", named.scoreText(Fencer.RED))
        assertEquals("3 hit points left", hitPoints.scoreText(Fencer.RED))
        assertEquals("Doubles: 2", named.doublesText())
        assertNull(hitPoints.doublesText())
        assertEquals("Warnings: Red 0, Blue 1", named.warningsText())
        assertNull(hitPoints.warningsText())
    }
}
