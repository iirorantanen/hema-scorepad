package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecordScoreInControlBarTest {
    private val names = listOf("Anna", "Bertil", "Cecilia")
    private fun scoreboard() = Scoreboard(InMemoryBoutStore()) {}
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    // Opens the bout at [place] of the [pool]th pool and begins it, 1–0 to Red.
    private fun Scoreboard.begin(place: Int, pool: Int = 0) {
        openPoolBout(place, pool)
        award(Fencer.RED, 1)
    }

    // Records the bout at [place] of the [pool]th pool, 1–0 to Red.
    private fun Scoreboard.fence(place: Int, pool: Int = 0) {
        begin(place, pool)
        confirm(Question.RecordScore)
    }

    @Test
    fun `on the pool's last bout with no recorded score, once begun, Record score shows in Next bout's place`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names)
        scoreboard.fence(0)
        scoreboard.fence(1)
        scoreboard.openPoolBout(2)
        assertFalse(scoreboard.recordScoreInControlBar, "not begun")

        scoreboard.award(Fencer.RED, 1)

        assertTrue(scoreboard.recordScoreInControlBar)
        assertNull(scoreboard.nextBoutAt)
    }

    @Test
    fun `Record score does not show with no pool, a plain bout, or while another bout that counts is unrecorded`() {
        val scoreboard = scoreboard()
        scoreboard.award(Fencer.RED, 1)
        assertFalse(scoreboard.recordScoreInControlBar, "no pool")

        scoreboard.startPool(names)
        assertFalse(scoreboard.recordScoreInControlBar, "a plain bout")

        scoreboard.fence(0)
        scoreboard.begin(1)
        assertFalse(scoreboard.recordScoreInControlBar, "another bout unrecorded")
        assertEquals(NextBoutAt.InPool(0, 2), scoreboard.nextBoutAt)
    }

    @Test
    fun `an unrecorded bout that does not count does not keep Record score from showing`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names + "David")
        scoreboard.confirm(Question.Withdraw("David"))
        val pool = scoreboard.pool!!
        val counting = pool.order.indices.filter(pool::counts)
        counting.dropLast(1).forEach { scoreboard.fence(it) }
        scoreboard.begin(counting.last())

        assertTrue(scoreboard.recordScoreInControlBar)
    }

    @Test
    fun `once recorded, Record score still shows on that bout, and recording again replaces the score, leaving the bout on the scoreboard`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names)
        scoreboard.fence(0)
        scoreboard.fence(1)
        scoreboard.fence(2)
        assertTrue(scoreboard.recordScoreInControlBar)

        scoreboard.award(Fencer.BLUE, 2)
        scoreboard.confirm(Question.RecordScore)

        assertEquals(mapOf(Fencer.RED to 1, Fencer.BLUE to 2), scoreboard.pool!!.scores[2])
        assertEquals(2, scoreboard.pool!!.onScoreboard)
        assertEquals(2, scoreboard.bout.score(Fencer.BLUE))
        assertTrue(scoreboard.recordScoreInControlBar)
    }

    @Test
    fun `on the last bout, reaching the point cap records nothing`() {
        val scoreboard = scoreboard()
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(pointCap = 2, pointCapOn = true)))
        scoreboard.startPool(names)
        scoreboard.fence(0)
        scoreboard.fence(1)
        scoreboard.begin(2)
        scoreboard.award(Fencer.RED, 2)

        assertEquals(setOf(0, 1), scoreboard.pool!!.scores.keys)
        assertTrue(scoreboard.recordScoreInControlBar)
    }

    @Test
    fun `in a tournament, Record score shows only on the last bout with no recorded score of all its pools`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names + listOf("David", "Eva", "Filip"), pools = 2)
        (0..2).forEach { scoreboard.fence(it) }
        assertFalse(scoreboard.recordScoreInControlBar, "Pool B is left")

        scoreboard.fence(0, pool = 1)
        scoreboard.fence(1, pool = 1)
        scoreboard.begin(2, pool = 1)

        assertTrue(scoreboard.recordScoreInControlBar)
    }
}
