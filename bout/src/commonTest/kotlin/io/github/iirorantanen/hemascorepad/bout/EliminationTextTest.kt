package io.github.iirorantanen.hemascorepad.bout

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
                    "The top $count of the ranking go on.\nBout length 3:00, point cap 10.\nPool scores can no longer be recorded.",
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
        val scoreboard = tournament(10)
        // Withdrawn once all their bouts are recorded, the top fencer stays counted and ranked in the top 8.
        val top = scoreboard.tournament!!.ranking.first().row.name
        scoreboard.confirm(Question.Withdraw(top))
        val ranking = scoreboard.tournament!!.ranking.map { it.row.name }
        assertEquals(top, ranking.first())

        scoreboard.confirm(Question.StartElimination(8))

        assertEquals(ranking.drop(1).take(8), scoreboard.tournament!!.elimination!!.seeds)
    }

    @Test
    fun `the wait line shows until every pool bout that counts is recorded`() {
        val scoreboard = tournament(8, left = setOf(1 to 2))

        assertEquals("The elimination starts once every pool bout is recorded.", scoreboard.tournament!!.waitText())
        scoreboard.openPoolBout(2, 1)
        scoreboard.award(Fencer.RED, 1)
        scoreboard.confirm(Question.RecordScore)
        assertNull(scoreboard.tournament!!.waitText())
    }

    @Test
    fun `the needs-winner line shows on equal scores, and the placings rows from 1 to the last place`() {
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
        assertEquals(
            listOf("1. Fencer 1", "2. Fencer 2", "3. Fencer 3", "4. Fencer 4", "5. Fencer 5", "6. Fencer 6"),
            scoreboard.tournament!!.placings!!.mapIndexed { index, name -> placingText(index + 1, name) },
        )
    }
}
