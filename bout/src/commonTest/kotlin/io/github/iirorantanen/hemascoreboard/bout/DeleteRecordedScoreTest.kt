package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeleteRecordedScoreTest {
    // The order of 4: Anna–David, Bertil–Cecilia, Anna–Cecilia, Bertil–David, Cecilia–David, Anna–Bertil.
    private val names = listOf("Anna", "Bertil", "Cecilia", "David")

    private fun pool(store: InMemoryBoutStore = InMemoryBoutStore()) = Scoreboard(store) {}.apply { startPool(names) }

    private fun Scoreboard.fence(place: Int, red: Int, blue: Int) {
        openPoolBout(place)
        repeat(red) { handle(RefereeAction.AwardPoint(Fencer.RED)) }
        repeat(blue) { handle(RefereeAction.AwardPoint(Fencer.BLUE)) }
        recordScore()
    }

    @Test
    fun `deleting a recorded score leaves the bout not fenced, and the table as if it had never been recorded`() {
        val scoreboard = pool()
        val never = pool()
        scoreboard.fence(0, 1, 5)
        scoreboard.fence(1, 3, 2)
        never.fence(1, 3, 2)

        scoreboard.deleteRecordedScore(0)

        assertNull(scoreboard.pool!!.recordedText(0))
        assertEquals(never.pool!!.scores, scoreboard.pool!!.scores)
        assertEquals(never.pool!!.table, scoreboard.pool!!.table)
    }

    @Test
    fun `a bout whose score was deleted opens and is recorded again`() {
        val scoreboard = pool()
        scoreboard.fence(0, 1, 5)
        scoreboard.deleteRecordedScore(0)

        scoreboard.fence(0, 2, 0)

        assertEquals("2–0", scoreboard.pool!!.recordedText(0))
    }

    @Test
    fun `deleting where no score is recorded, with no pool open, or once the elimination has started does nothing`() {
        val scoreboard = pool()
        scoreboard.fence(0, 1, 5)
        val stored = scoreboard.pool

        scoreboard.deleteRecordedScore(2)
        scoreboard.deleteRecordedScore(99)
        scoreboard.deleteRecordedScore(0, pool = 1)
        assertEquals(stored, scoreboard.pool)

        scoreboard.endPool()
        scoreboard.deleteRecordedScore(0)
        assertNull(scoreboard.pool)

        val tournament = Scoreboard(InMemoryBoutStore()) {}
        tournament.startPool(names + listOf("Eva", "Frans"), pools = 2)
        tournament.pools.forEachIndexed { index, pool ->
            pool.order.indices.forEach { place ->
                tournament.openPoolBout(place, index)
                tournament.handle(RefereeAction.AwardPoint(Fencer.RED))
                tournament.recordScore()
            }
        }
        tournament.startElimination(tournament.tournament!!.goingOnChoices.first())
        tournament.deleteRecordedScore(0)
        assertTrue(0 in tournament.pools.first().scores)
    }

    @Test
    fun `in a tournament before the elimination, the score is deleted in the pool named`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(names + listOf("Eva", "Frans"), pools = 2)
        scoreboard.fence(0, 1, 0)
        scoreboard.openPoolBout(0, pool = 1)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        scoreboard.recordScore()

        scoreboard.deleteRecordedScore(0, pool = 1)

        assertEquals(setOf(0), scoreboard.pools[0].scores.keys)
        assertEquals(emptySet(), scoreboard.pools[1].scores.keys)
    }

    @Test
    fun `deleting the score of the pool bout on the scoreboard leaves it the pool bout, with its score, and Record score`() {
        val scoreboard = pool()
        scoreboard.fence(0, 1, 5)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        val bout = scoreboard.bout

        scoreboard.deleteRecordedScore(0)

        assertEquals(bout, scoreboard.bout)
        assertEquals(0, scoreboard.pool!!.onScoreboard)
        assertTrue(scoreboard.namesFixed)
        assertTrue(scoreboard.canRecordScore)
        scoreboard.recordScore()
        assertEquals("2–5", scoreboard.pool!!.recordedText(0))
    }

    @Test
    fun `deleting another bout's score leaves the bout on the scoreboard, the results, the other scores and the settings as they were`() {
        val scoreboard = pool()
        scoreboard.fence(0, 1, 5)
        scoreboard.fence(1, 3, 2)
        scoreboard.fence(2, 0, 1)
        val bout = scoreboard.bout
        val results = scoreboard.results

        scoreboard.deleteRecordedScore(1)

        assertEquals(bout, scoreboard.bout)
        assertEquals(2, scoreboard.pool!!.onScoreboard)
        assertEquals(results, scoreboard.results)
        assertEquals(setOf(0, 2), scoreboard.pool!!.scores.keys)
        assertEquals("1–5", scoreboard.pool!!.recordedText(0))
        assertEquals("0–1", scoreboard.pool!!.recordedText(2))
    }

    @Test
    fun `a deleted score of a bout lost by both is no longer lost by both`() {
        val scoreboard = pool()
        scoreboard.fence(1, 3, 2)
        val never = scoreboard.pool!!
        val lost = never.copy(scores = never.scores + (0 to mapOf(Fencer.RED to 1, Fencer.BLUE to 1)), lostByBoth = setOf(0))
        val store = InMemoryBoutStore(pool = lost.toText())

        // A scoreboard with none of the pool's bouts on it, as the pool's own was not.
        Scoreboard(store) {}.deleteRecordedScore(0)

        assertEquals(never.copy(onScoreboard = null).toText(), store.pool)
    }

    @Test
    fun `a pool with a deleted score is stored as the pool in which that bout was never recorded, and stays so at the next launch`() {
        val deleted = InMemoryBoutStore()
        val never = InMemoryBoutStore()
        pool(deleted).apply {
            fence(0, 1, 5)
            fence(1, 3, 2)
            deleteRecordedScore(0)
        }
        pool(never).fence(1, 3, 2)

        assertEquals(never.pool, deleted.pool)
        assertNull(Scoreboard(deleted) {}.pool!!.recordedText(0))
    }

    @Test
    fun `a score another tab recorded stays when this tab deletes a different one`() {
        val store = InMemoryBoutStore()
        val one = pool(store)
        val other = Scoreboard(store) {}
        one.fence(0, 1, 5)
        other.fence(1, 3, 2)

        one.deleteRecordedScore(0)

        assertEquals(setOf(1), other.pool!!.scores.keys)
        assertEquals(setOf(1), one.pool!!.scores.keys)
    }

    @Test
    fun `a bout not counted cannot have its score deleted`() {
        val scoreboard = pool()
        scoreboard.fence(0, 1, 5)
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.withdraw("David")
        assertFalse(scoreboard.pool!!.counts(0))

        scoreboard.deleteRecordedScore(0)

        assertEquals("1–5", scoreboard.pool!!.recordedText(0))
    }

    @Test
    fun `the question names both fencers with the recorded score, and warns when a withdrawn fencer's bouts would stop counting`() {
        val scoreboard = pool()
        scoreboard.fence(0, 1, 5)
        scoreboard.fence(3, 2, 2)
        scoreboard.fence(4, 0, 3)
        scoreboard.fence(1, 4, 4)
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals("Anna 1 – David 5", scoreboard.pool!!.deleteText(0))
        scoreboard.withdraw("David")
        assertEquals("Anna 1 – David 5\nNone of David's bouts will count.", scoreboard.pool!!.deleteText(0))
        assertEquals("Bertil 4 – Cecilia 4", scoreboard.pool!!.deleteText(1))

        scoreboard.deleteRecordedScore(0)

        assertEquals(listOf(false, true, true, false, false, true), scoreboard.pool!!.order.indices.map(scoreboard.pool!!::counts))
        assertFalse(scoreboard.pool!!.table.first { it.name == "David" }.counted)
    }

    @Test
    fun `the question for a bout lost by both says so`() {
        val pool = pool().pool!!.let { it.copy(scores = mapOf(0 to mapOf(Fencer.RED to 2, Fencer.BLUE to 2)), lostByBoth = setOf(0)) }

        assertEquals("Anna 2 – David 2$DOUBLE_LIMIT_NOTE", pool.deleteText(0))
    }
}
