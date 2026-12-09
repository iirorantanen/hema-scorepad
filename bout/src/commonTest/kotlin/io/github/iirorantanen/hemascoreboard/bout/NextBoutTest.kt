package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NextBoutTest {
    private val names = listOf("Anna", "Bertil", "Cecilia")
    private fun scoreboard() = Scoreboard(InMemoryBoutStore()) {}
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    // The last line of Next bout's question, "Next: Anna – Bertil", or null while Next bout does not show.
    private val Scoreboard.next get() = text(Question.NextBout)?.body?.lines()?.last()

    private fun Map<Fencer, String>.pair() = "${getValue(Fencer.RED)} – ${getValue(Fencer.BLUE)}"

    @Test
    fun `the next bout is the first in the bout order, other than the one on the scoreboard, with no recorded score`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names)
        // The order of 3: Anna–Bertil, Bertil–Cecilia, Anna–Cecilia.
        scoreboard.openPoolBout(1)
        scoreboard.award(Fencer.RED, 1)
        assertEquals("Next: Anna – Bertil", scoreboard.next)

        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.BLUE, 1)
        assertEquals("Next: Bertil – Cecilia", scoreboard.next)

        scoreboard.recordScore()
        scoreboard.openPoolBout(1)
        scoreboard.award(Fencer.BLUE, 1)
        assertEquals("Next: Anna – Cecilia", scoreboard.next)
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
        assertEquals("Next: Bertil – Cecilia", scoreboard.next)
    }

    @Test
    fun `there is no next bout with no pool, a plain bout, a pool bout not begun, or every other bout recorded`() {
        val scoreboard = scoreboard()
        scoreboard.award(Fencer.RED, 1)
        assertNull(scoreboard.nextBoutAt)

        scoreboard.startPool(names)
        assertNull(scoreboard.nextBoutAt, "a plain bout")

        scoreboard.openPoolBout(0)
        assertNull(scoreboard.nextBoutAt, "not begun")

        scoreboard.award(Fencer.RED, 1)
        scoreboard.recordScore()
        scoreboard.openPoolBout(1)
        scoreboard.award(Fencer.RED, 1)
        scoreboard.recordScore()
        scoreboard.openPoolBout(2)
        scoreboard.award(Fencer.RED, 1)
        assertNull(scoreboard.nextBoutAt, "every other bout recorded")
    }

    private val sixNames = listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Filip")
    private val nineNames = sixNames + listOf("Gustav", "Hanna", "Ivar")

    // Opens the bout at [place] of the [pool]th pool and begins it, 1–0 to Red.
    private fun Scoreboard.begin(pool: Int, place: Int) {
        openPoolBout(place, pool)
        award(Fencer.RED, 1)
    }

    // Records the bout at [place] of the [pool]th pool, 1–0 to Red.
    private fun Scoreboard.fence(pool: Int, place: Int) {
        begin(pool, place)
        confirm(Question.RecordScore)
    }

    @Test
    fun `in a tournament, Next bout on a pool's last bout records it and opens the first bout of the next pool`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(sixNames, pools = 2)
        scoreboard.begin(0, 0)
        // Within the pool, no letter.
        assertEquals("Next: ${scoreboard.pools[0].order[1].pair()}", scoreboard.next)
        assertEquals(NextBoutAt.InPool(0, 1), scoreboard.nextBoutAt)
        scoreboard.confirm(Question.RecordScore)
        scoreboard.fence(0, 1)
        scoreboard.begin(0, 2)
        val next = scoreboard.pools[1].order[0]

        assertEquals("Next: Pool B, ${next.pair()}", scoreboard.next)
        assertEquals(NextBoutAt.InPool(1, 0), scoreboard.nextBoutAt)

        val bout = scoreboard.confirm(Question.NextBout)

        assertEquals(setOf(0, 1, 2), scoreboard.pools[0].scores.keys)
        assertEquals(next, bout.names)
        assertEquals(0, bout.score(Fencer.RED))
        assertEquals(listOf(null, 0), scoreboard.pools.map { it.onScoreboard })
    }

    @Test
    fun `Next bout goes back to a bout skipped in an earlier pool, or on to the first pool from A with a bout left`() {
        val two = scoreboard()
        two.startPool(sixNames, pools = 2)
        two.fence(0, 0)
        two.fence(0, 2)
        two.fence(1, 0)
        two.fence(1, 1)
        two.begin(1, 2)
        assertEquals("Next: Pool A, ${two.pools[0].order[1].pair()}", two.next)
        assertEquals(two.pools[0].order[1], two.confirm(Question.NextBout).names)
        assertEquals(listOf(1, null), two.pools.map { it.onScoreboard })

        val three = scoreboard()
        three.startPool(nineNames, pools = 3)
        (0..2).forEach { three.fence(0, it) }
        three.fence(1, 0)
        three.fence(1, 1)
        three.begin(1, 2)
        assertEquals("Next: Pool C, ${three.pools[2].order[0].pair()}", three.next)
        assertEquals(three.pools[2].order[0], three.confirm(Question.NextBout).names)
    }

    @Test
    fun `Next bout passes over a bout of another pool that does not count, and a pool whose bouts left do not count`() {
        val scoreboard = scoreboard()
        // Pools of 3, 4 and 4.
        scoreboard.startPool((1..11).map { "Fencer $it" }, pools = 3)
        scoreboard.confirm(Question.Withdraw(scoreboard.pools[1].names.first()))
        scoreboard.pools[1].let { b -> b.order.indices.filter(b::counts).forEach { scoreboard.fence(1, it) } }
        scoreboard.confirm(Question.Withdraw(scoreboard.pools[2].order[0].getValue(Fencer.RED)))
        scoreboard.fence(0, 0)
        scoreboard.fence(0, 1)
        scoreboard.begin(0, 2)
        val c = scoreboard.pools[2]
        val place = c.order.indices.first(c::counts)

        assertEquals("Next: Pool C, ${c.order[place].pair()}", scoreboard.next)
        assertEquals(c.order[place], scoreboard.confirm(Question.NextBout).names)
        assertEquals(place, scoreboard.pools[2].onScoreboard)
    }

    @Test
    fun `Next bout passes over a pool with another scoreboard`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(nineNames, pools = 3)
        scoreboard.handOver(1)
        scoreboard.fence(0, 0)
        scoreboard.fence(0, 1)
        scoreboard.begin(0, 2)

        assertEquals("Next: Pool C, ${scoreboard.pools[2].order[0].pair()}", scoreboard.next)
        assertEquals(scoreboard.pools[2].order[0], scoreboard.confirm(Question.NextBout).names)
    }

    @Test
    fun `on the tournament's last bout with no recorded score, Next bout does not show`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(sixNames, pools = 2)
        (0..2).forEach { scoreboard.fence(0, it) }
        scoreboard.fence(1, 0)
        scoreboard.fence(1, 1)
        scoreboard.begin(1, 2)

        assertNull(scoreboard.nextBoutAt)
        assertNull(scoreboard.text(Question.NextBout))
    }
}
