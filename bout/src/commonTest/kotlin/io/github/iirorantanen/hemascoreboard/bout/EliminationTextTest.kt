package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EliminationTextTest {
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    /** A scoreboard with a tournament of [count] fencers in two pools, [before] the pool bouts, every pool bout that counts won 1–0 on Red except those [left] by pool and place. */
    private fun tournament(count: Int, left: Set<Pair<Int, Int>> = emptySet(), before: Scoreboard.() -> Unit = {}) = Scoreboard(InMemoryBoutStore()) {}.apply {
        startPool((1..count).map { "Fencer $it" }, pools = 2)
        before()
        tournament!!.pools.forEachIndexed { pool, it ->
            it.order.indices.filter { place -> it.counts(place) && pool to place !in left }.forEach { place ->
                openPoolBout(place, pool)
                award(Fencer.RED, 1)
                confirm(Question.RecordScore)
            }
        }
        handle(RefereeAction.NewBout)
    }

    private fun Scoreboard.fence(place: Int, red: Int, blue: Int) {
        openEliminationBout(place)
        award(Fencer.RED, red)
        award(Fencer.BLUE, blue)
        confirm(Question.RecordScore)
    }

    @Test
    fun `the start question names the count going on, for each count offered`() {
        val scoreboard = tournament(16)

        listOf(4, 8, 16).forEach { count ->
            assertEquals(
                QuestionText(
                    "Start the elimination?",
                    "The top $count of the ranking go on.\nPool scores can no longer be recorded.",
                    "Do not start the elimination",
                    "Start",
                    "Start the elimination",
                ),
                scoreboard.text(Question.StartElimination(count)),
            )
        }
    }

    @Test
    fun `the start question no longer applies with a pool bout not recorded, a pool with another scoreboard, once the elimination started, for a count not offered, or with no tournament`() {
        val unrecorded = tournament(8, left = setOf(1 to 2))
        val handedOver = tournament(8).apply { handOver(1) }
        val started = tournament(8).apply { confirm(Question.StartElimination(4)) }
        val seven = tournament(7)
        val pool = Scoreboard(InMemoryBoutStore()) {}.apply { startPool(listOf("Anna", "Bertil", "Cecilia")) }

        listOf(unrecorded to 4, handedOver to 4, started to 8, seven to 8, pool to 4).forEach { (scoreboard, count) ->
            val before = scoreboard.tournament
            assertNull(scoreboard.text(Question.StartElimination(count)))
            scoreboard.confirm(Question.StartElimination(count))
            assertEquals(before, scoreboard.tournament)
        }
    }

    @Test
    fun `confirming the start question seeds the top of the ranking, leaving out withdrawn fencers`() {
        val scoreboard = tournament(10) { confirm(Question.Withdraw("Fencer 1")) }
        val ranking = scoreboard.tournament!!.ranking.filterNot { it.row.withdrawn }.map { it.row.name }

        scoreboard.confirm(Question.StartElimination(8))

        assertEquals(ranking.take(8), scoreboard.tournament!!.elimination!!.seeds)
        assertEquals(false, "Fencer 1" in scoreboard.tournament!!.elimination!!.seeds)
    }

    @Test
    fun `the wait line shows until every pool bout that counts is recorded, under the label's choice of Fencers going on`() {
        val scoreboard = tournament(8, left = setOf(1 to 2))

        assertEquals("The elimination starts once every pool bout is recorded.", scoreboard.tournament!!.waitText())
        scoreboard.openPoolBout(2, 1)
        scoreboard.award(Fencer.RED, 1)
        scoreboard.confirm(Question.RecordScore)
        assertNull(scoreboard.tournament!!.waitText())
        assertEquals("Fencers going on", GOING_ON_LABEL)
    }

    @Test
    fun `the needs-winner line shows on equal scores, and the placings under their heading from 1 to the last place`() {
        val scoreboard = tournament(6)
        scoreboard.confirm(Question.StartElimination(4))
        scoreboard.openEliminationBout(0)
        scoreboard.award(Fencer.RED, 1)
        scoreboard.award(Fencer.BLUE, 1)

        assertEquals("An elimination bout needs a winner", scoreboard.needsWinnerText())
        scoreboard.award(Fencer.RED, 1)
        assertNull(scoreboard.needsWinnerText())

        scoreboard.confirm(Question.RecordScore)
        (1..3).forEach { scoreboard.fence(it, 1, 0) }
        val placings = scoreboard.tournament!!.placings!!
        assertEquals("Placings", PLACINGS_HEADING)
        assertEquals((1..6).map { "$it. ${placings[it - 1]}" }, placings.mapIndexed { index, name -> placingText(index + 1, name) })
    }
}
