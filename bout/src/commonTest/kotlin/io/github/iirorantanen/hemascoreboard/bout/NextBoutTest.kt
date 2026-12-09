package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NextBoutTest {
    private val names = listOf("Anna", "Bertil", "Cecilia")
    private fun scoreboard() = Scoreboard(InMemoryBoutStore()) {}
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    @Test
    fun `the next bout is the first in the bout order, other than the one on the scoreboard, with no recorded score`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names)
        // The order of 3: Anna–Bertil, Bertil–Cecilia, Anna–Cecilia.
        scoreboard.openPoolBout(1)
        scoreboard.award(Fencer.RED, 1)
        assertEquals(0, scoreboard.nextBoutPlace)

        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.BLUE, 1)
        assertEquals(1, scoreboard.nextBoutPlace)

        scoreboard.recordScore()
        scoreboard.openPoolBout(1)
        scoreboard.award(Fencer.BLUE, 1)
        assertEquals(2, scoreboard.nextBoutPlace)
    }

    @Test
    fun `Next bout records the score in place of any earlier one, then opens the next bout at 0–0, paused at the full length, keeping the result`() {
        val scoreboard = scoreboard()
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(timerOn = true)))
        scoreboard.startPool(names)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 1)
        scoreboard.recordScore()
        scoreboard.award(Fencer.RED, 2)
        scoreboard.award(Fencer.BLUE, 1)
        scoreboard.handle(RefereeAction.ToggleTimer)

        val bout = scoreboard.nextBout()

        assertEquals(mapOf(0 to mapOf(Fencer.RED to 3, Fencer.BLUE to 1)), scoreboard.pool!!.scores)
        assertEquals(1, scoreboard.pool!!.table.first { it.name == "Anna" }.won)
        assertEquals(mapOf(Fencer.RED to "Bertil", Fencer.BLUE to "Cecilia"), bout.names)
        assertEquals(1, scoreboard.pool!!.onScoreboard)
        assertEquals(0, bout.score(Fencer.RED))
        assertEquals(0, bout.score(Fencer.BLUE))
        assertEquals(false, bout.timerRunning)
        assertEquals(bout.settings.boutLength, bout.timeRemaining)
        assertEquals(listOf(mapOf(Fencer.RED to 3, Fencer.BLUE to 1)), scoreboard.results.map { it.scores })
    }

    @Test
    fun `with no next bout, Next bout records nothing and opens nothing`() {
        val scoreboard = scoreboard()
        scoreboard.award(Fencer.RED, 1)
        scoreboard.nextBout()
        assertEquals(1, scoreboard.bout.score(Fencer.RED))

        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.deleteAllResults()
        scoreboard.startPool(names)
        scoreboard.openPoolBout(0)

        scoreboard.nextBout()

        assertEquals(emptyMap(), scoreboard.pool!!.scores)
        assertEquals(0, scoreboard.pool!!.onScoreboard)
        assertEquals(emptyList(), scoreboard.results)
    }

    @Test
    fun `reaching the point cap neither records a score nor opens a bout`() {
        val scoreboard = scoreboard()
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(pointCap = 2, pointCapOn = true)))
        scoreboard.startPool(names)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 3)

        assertEquals(emptyMap(), scoreboard.pool!!.scores)
        assertEquals(0, scoreboard.pool!!.onScoreboard)
        assertEquals(1, scoreboard.nextBoutPlace)
    }

    @Test
    fun `there is no next bout with no pool, a plain bout, a pool bout not begun, or every other bout recorded`() {
        val scoreboard = scoreboard()
        scoreboard.award(Fencer.RED, 1)
        assertNull(scoreboard.nextBoutPlace)

        scoreboard.startPool(names)
        assertNull(scoreboard.nextBoutPlace, "a plain bout")

        scoreboard.openPoolBout(0)
        assertNull(scoreboard.nextBoutPlace, "not begun")

        scoreboard.award(Fencer.RED, 1)
        scoreboard.recordScore()
        scoreboard.openPoolBout(1)
        scoreboard.award(Fencer.RED, 1)
        scoreboard.recordScore()
        scoreboard.openPoolBout(2)
        scoreboard.award(Fencer.RED, 1)
        assertNull(scoreboard.nextBoutPlace, "every other bout recorded")
    }
}
