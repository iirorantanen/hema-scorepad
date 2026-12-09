package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QuestionTest {
    private val names = listOf("Anna", "Bertil", "Cecilia")
    private val sixNames = listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Filip")
    private val threeDoubles = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)

    private fun scoreboard(store: InMemoryBoutStore = InMemoryBoutStore()) = Scoreboard(store) {}

    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    // A pool whose bouts are fenced under a ruleset with a double limit of 3.
    private fun doubleLimitPool() = scoreboard().apply {
        handle(RefereeAction.SaveRuleset(threeDoubles))
        handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(ruleset = threeDoubles, doublesOn = true, simpleModeOn = false)))
        startPool(names)
    }

    // Records the bout at [place], 1–0 to Red.
    private fun Scoreboard.fence(place: Int) {
        openPoolBout(place)
        award(Fencer.RED, 1)
        confirm(Question.RecordScore)
    }

    @Test
    fun `End asks to end the pool, or the tournament`() {
        val pool = scoreboard()
        pool.startPool(names)
        assertEquals(
            QuestionText(
                "End the pool?",
                "This clears the bout order, the scores and the pool table. The bout on the scoreboard stays.",
                "Keep the pool",
                "End pool",
                "End the pool",
            ),
            pool.text(Question.End),
        )

        val tournament = scoreboard()
        tournament.startPool(sixNames, pools = 2)
        assertEquals(
            QuestionText(
                "End the tournament?",
                "This clears the pools, their scores and pool tables, the ranking and the elimination. The bout on the scoreboard stays.",
                "Keep the tournament",
                "End tournament",
                "End the tournament",
            ),
            tournament.text(Question.End),
        )
    }

    @Test
    fun `Record score and Next bout give the score on the scoreboard, with the double limit line once it is reached`() {
        val scoreboard = doubleLimitPool()
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 4)
        scoreboard.award(Fencer.BLUE, 2)

        assertEquals(
            QuestionText("Record the score?", "Anna 4 – Bertil 2", "Leave the score unrecorded", "Record", "Record the score"),
            scoreboard.text(Question.RecordScore),
        )
        assertEquals(
            QuestionText(
                "Record the score and open the next bout?",
                "Anna 4 – Bertil 2\nNext: Bertil – Cecilia",
                "Leave the score unrecorded",
                "Next bout",
                "Record the score and open the next bout",
            ),
            scoreboard.text(Question.NextBout),
        )

        repeat(3) { scoreboard.handle(RefereeAction.RecordDouble) }

        assertEquals("Anna 4 – Bertil 2\nLost by both: the double limit was reached.", scoreboard.text(Question.RecordScore)?.body)
        assertEquals("Anna 4 – Bertil 2\nLost by both: the double limit was reached.\nNext: Bertil – Cecilia", scoreboard.text(Question.NextBout)?.body)
    }

    @Test
    fun `Withdraw says whether the fencer's recorded bouts still count, and Return has no body`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David"))
        val pool = scoreboard.pool!!
        pool.order.indices.filter { "Anna" in pool.order[it].values }.forEach { scoreboard.fence(it) }

        assertEquals(
            QuestionText(
                "Withdraw Anna?",
                "Their bouts not yet fenced will not be fenced.\nTheir recorded bouts still count.",
                "Keep Anna in the pool",
                "Withdraw",
                "Withdraw Anna",
            ),
            scoreboard.text(Question.Withdraw("Anna")),
        )
        assertEquals("Their bouts not yet fenced will not be fenced.\nNone of their bouts will count.", scoreboard.text(Question.Withdraw("Bertil"))?.body)

        scoreboard.confirm(Question.Withdraw("Bertil"))

        assertEquals(
            QuestionText("Return Bertil to the pool?", null, "Keep Bertil withdrawn", "Return", "Return Bertil to the pool"),
            scoreboard.text(Question.Return("Bertil")),
        )
    }

    @Test
    fun `confirming Record score records the score in the pool table`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 3)
        scoreboard.award(Fencer.BLUE, 1)

        scoreboard.confirm(Question.RecordScore)

        assertEquals("3–1", scoreboard.pool!!.recordedText(0))
        assertEquals(PoolRow("Anna", won = 1, tied = 0, lost = 0, scored = 3, received = 1), scoreboard.pool!!.table.first())
    }

    @Test
    fun `confirming Next bout records the score and opens the next bout`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 2)

        val bout = scoreboard.confirm(Question.NextBout)

        assertEquals("2–0", scoreboard.pool!!.recordedText(0))
        assertEquals(mapOf(Fencer.RED to "Bertil", Fencer.BLUE to "Cecilia"), bout.names)
        assertEquals(1, scoreboard.pool!!.onScoreboard)
    }

    @Test
    fun `confirming End clears the pool, or the tournament, and leaves the bout on the scoreboard`() {
        listOf(scoreboard().apply { startPool(names) }, scoreboard().apply { startPool(sixNames, pools = 2) }).forEach { scoreboard ->
            scoreboard.openPoolBout(0)
            scoreboard.award(Fencer.RED, 1)
            val bout = scoreboard.bout

            scoreboard.confirm(Question.End)

            assertEquals(emptyList(), scoreboard.pools)
            assertNull(scoreboard.tournament)
            assertEquals(bout.names, scoreboard.bout.names)
            assertEquals(1, scoreboard.bout.score(Fencer.RED))
        }
    }

    @Test
    fun `confirming Withdraw withdraws the fencer, and confirming Return returns them`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David"))

        scoreboard.confirm(Question.Withdraw("Bertil"))
        assertEquals(setOf("Bertil"), scoreboard.pool!!.withdrawn)
        assertEquals(true, scoreboard.pool!!.table.single { it.name == "Bertil" }.withdrawn)

        scoreboard.confirm(Question.Return("Bertil"))
        assertEquals(emptySet(), scoreboard.pool!!.withdrawn)
    }

    @Test
    fun `confirming the withdrawal asked after Record answers it`() {
        val disqualifying = Ruleset("Out", warningLimitOn = true, warningLimitDisqualifies = true)
        val scoreboard = scoreboard()
        scoreboard.handle(RefereeAction.SaveRuleset(disqualifying))
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(warningsOn = true, simpleModeOn = false)))
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David"))
        scoreboard.openPoolBout(0)
        repeat(3) { scoreboard.handle(RefereeAction.RecordWarning(Fencer.RED)) }
        scoreboard.confirm(Question.RecordScore)
        val asked = scoreboard.withdrawalAsked!!

        scoreboard.confirm(Question.Withdraw(asked))

        assertEquals(setOf(asked), scoreboard.pool!!.withdrawn)
        assertNull(scoreboard.withdrawalAsked)
    }

    @Test
    fun `a question that no longer applies gives no words, and confirming it changes nothing`() {
        val store = InMemoryBoutStore()
        val scoreboard = scoreboard(store)
        fun assertNoLongerApplies(question: Question, case: String) {
            assertNull(scoreboard.text(question), case)
            val before = Triple(store.text, store.pool, store.results)
            scoreboard.confirm(question)
            assertEquals(before, Triple(store.text, store.pool, store.results), case)
        }
        scoreboard.award(Fencer.RED, 1)
        assertNoLongerApplies(Question.End, "no pool open")
        assertNoLongerApplies(Question.RecordScore, "a plain bout")
        assertNoLongerApplies(Question.NextBout, "a plain bout")
        assertNoLongerApplies(Question.Withdraw("Anna"), "in no open pool")
        assertNoLongerApplies(Question.Return("Anna"), "in no open pool")

        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David"))
        scoreboard.openPoolBout(0)
        assertNoLongerApplies(Question.RecordScore, "not begun")
        assertNoLongerApplies(Question.NextBout, "not begun")
        assertNoLongerApplies(Question.Return("Anna"), "not withdrawn")

        scoreboard.confirm(Question.Withdraw("Cecilia"))
        assertNoLongerApplies(Question.Withdraw("Cecilia"), "already withdrawn")
        scoreboard.confirm(Question.Withdraw("David"))
        assertNoLongerApplies(Question.Withdraw("Anna"), "two left in")

        // Anna against Bertil, the one bout that still counts.
        val pool = scoreboard.pool!!
        scoreboard.openPoolBout(pool.order.indices.single(pool::counts))
        scoreboard.award(Fencer.RED, 1)
        assertNoLongerApplies(Question.NextBout, "no bout left for Next bout to open")
    }

    @Test
    fun `in a tournament Next bout opens the next bout of the pool on the scoreboard`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(sixNames, pools = 2)
        scoreboard.openPoolBout(0, pool = 1)
        scoreboard.award(Fencer.RED, 1)
        val next = scoreboard.pools[1].order[1]

        assertEquals("${scoreboard.bout.names[Fencer.RED]} 1 – ${scoreboard.bout.names[Fencer.BLUE]} 0\nNext: ${next[Fencer.RED]} – ${next[Fencer.BLUE]}", scoreboard.text(Question.NextBout)?.body)
    }

    @Test
    fun `once the elimination has started, Record score and Next bout ask for its bout, and no fencer is withdrawn or returned`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(sixNames, pools = 2)
        scoreboard.confirm(Question.Withdraw(scoreboard.pools[0].names.last()))
        scoreboard.pools.forEachIndexed { pool, it ->
            it.order.indices.filter(it::counts).forEach { place ->
                scoreboard.openPoolBout(place, pool)
                scoreboard.award(Fencer.RED, 1)
                scoreboard.confirm(Question.RecordScore)
            }
        }
        scoreboard.startElimination(scoreboard.tournament!!.goingOnChoices.first())
        scoreboard.openEliminationBout(0)
        scoreboard.award(Fencer.RED, 1)

        assertEquals("Record the score?", scoreboard.text(Question.RecordScore)?.title)
        assertEquals("Next: Semifinals, ${scoreboard.tournament!!.elimination!!.pairText(1).replace(" against ", " – ")}", scoreboard.text(Question.NextBout)?.body?.lines()?.last())
        assertNull(scoreboard.text(Question.Withdraw(scoreboard.pools[0].names.first())))
        assertNull(scoreboard.text(Question.Return(scoreboard.pools[0].names.last())))
    }

    @Test
    fun `a fencer of a pool with another scoreboard is neither withdrawn nor returned`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(sixNames, pools = 2)
        val name = scoreboard.pools[0].names.first()
        scoreboard.handOver(0)

        assertNull(scoreboard.text(Question.Withdraw(name)))
        scoreboard.confirm(Question.Withdraw(name))
        assertEquals(emptySet(), scoreboard.pools[0].withdrawn)
    }

    @Test
    fun `the withdraw list offers each fencer still in, and a return for each one withdrawn, in the order entered`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David"))
        assertEquals(
            listOf(
                WithdrawEntry("Anna", "Withdraw Anna", Question.Withdraw("Anna")),
                WithdrawEntry("Bertil", "Withdraw Bertil", Question.Withdraw("Bertil")),
                WithdrawEntry("Cecilia", "Withdraw Cecilia", Question.Withdraw("Cecilia")),
                WithdrawEntry("David", "Withdraw David", Question.Withdraw("David")),
            ),
            withdrawList(scoreboard.pool!!),
        )

        scoreboard.confirm(Question.Withdraw("Bertil"))
        assertEquals(
            listOf(
                WithdrawEntry("Anna", "Withdraw Anna", Question.Withdraw("Anna")),
                WithdrawEntry("Return Bertil", "Return Bertil to the pool", Question.Return("Bertil")),
                WithdrawEntry("Cecilia", "Withdraw Cecilia", Question.Withdraw("Cecilia")),
                WithdrawEntry("David", "Withdraw David", Question.Withdraw("David")),
            ),
            withdrawList(scoreboard.pool!!),
        )

        scoreboard.confirm(Question.Withdraw("David"))
        assertEquals(
            listOf(
                WithdrawEntry("Return Bertil", "Return Bertil to the pool", Question.Return("Bertil")),
                WithdrawEntry("Return David", "Return David to the pool", Question.Return("David")),
            ),
            withdrawList(scoreboard.pool!!),
        )
    }
}
