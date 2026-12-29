package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pool B of a tournament of two, with a joined scoreboard whose pool comes back over the link at each change. */
class ReturnedPoolTest {
    // In 2 pools: A Fencer 1, 4, 5; B Fencer 2, 3, 6. A pool of three has the bouts 1-2, 2-3 and 1-3, by place in it.
    private val names = (1..6).map { "Fencer $it" }

    private val store = InMemoryBoutStore()
    private val signals = mutableListOf<Signal>()
    private val host = Scoreboard(store) { signals += it }.apply { startPool(names, pools = 2) }

    private fun Scoreboard.fence(place: Int, red: Int, blue: Int, pool: Int = 0) {
        openPoolBout(place, pool)
        repeat(red) { handle(RefereeAction.AwardPoint(Fencer.RED)) }
        repeat(blue) { handle(RefereeAction.AwardPoint(Fencer.BLUE)) }
        recordScore()
    }

    private fun joined() = Scoreboard(InMemoryBoutStore()) {}.apply { addSharedPool(host.handOver(1)!!) }

    private fun Scoreboard.b() = tournament!!.pools[1]

    /** What [other] holds reaches the host over the link. */
    private fun returnedFrom(other: Scoreboard) = host.takeReturned(1, other.handBack()!!)

    private fun Scoreboard.correct(from: String, to: String, pool: Int = 0) =
        pools[pool].names.let { names -> rename(names, names.map { if (it == from) to else it }) }

    private fun namesStay() = host.tournament!!.namesStayText(1)?.filterNot { it in "\u2068\u2069" }

    @Test
    fun `each change of the pool shows here while it stays handed over, and no bout or signal of this scoreboard changes`() {
        host.fence(0, red = 1, blue = 0)
        val other = joined()
        host.openPoolBout(1)
        host.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        val bout = host.bout
        signals.clear()

        other.fence(0, red = 2, blue = 1)
        returnedFrom(other)
        assertEquals(other.pool!!.table, host.b().table)
        assertEquals(1, host.tournament!!.ranking.first { it.row.name == "Fencer 2" }.row.won)
        other.fence(0, red = 0, blue = 1)
        returnedFrom(other)
        assertEquals(mapOf(Fencer.RED to 0, Fencer.BLUE to 1), host.b().scores[0])
        other.deleteRecordedScore(0)
        returnedFrom(other)
        assertEquals(emptySet(), host.b().scores.keys)
        other.withdraw("Fencer 6")
        returnedFrom(other)
        assertEquals(setOf("Fencer 6"), host.b().withdrawn)
        other.returnToPool("Fencer 6")
        other.correct("Fencer 3", "Anna")
        returnedFrom(other)
        assertEquals(emptySet(), host.b().withdrawn)
        assertEquals(listOf("Fencer 2", "Anna", "Fencer 6"), host.b().names)

        assertTrue(host.b().handedOver)
        assertEquals(bout, host.bout)
        assertEquals(1, host.tournament!!.pools[0].onScoreboard)
        assertEquals(bout, host.openPoolBout(0, pool = 1))
        assertEquals(emptyList(), signals)
        assertEquals(1, host.results.size)
        // Stored as any pool handed over: it reads the same after a launch.
        assertEquals(host.pools, Scoreboard(store) {}.pools)
    }

    @Test
    fun `a bout not recorded does not come back`() {
        val other = joined()
        other.openPoolBout(0)
        other.handle(RefereeAction.AwardPoint(Fencer.RED))

        returnedFrom(other)

        assertEquals(emptySet(), host.b().scores.keys)
        assertNull(host.b().onScoreboard)
    }

    @Test
    fun `the elimination starts with every bout back over the link, waits again for a deleted score, and ends the hand-over`() {
        (0..2).forEach { host.fence(it, red = 1, blue = 0) }
        val other = joined()
        (0..2).forEach { other.fence(it, red = 2, blue = 0) }
        assertEquals("Pool B is with another scoreboard", host.tournament!!.handedOverText)
        returnedFrom(other)

        assertNull(host.tournament!!.handedOverText)
        assertNotNull(host.text(Question.StartElimination(4)))
        assertTrue(host.b().handedOver)

        other.deleteRecordedScore(1)
        returnedFrom(other)
        assertNull(host.text(Question.StartElimination(4)))
        assertEquals("The elimination starts once every pool bout is recorded.", host.tournament!!.waitText())

        other.fence(1, red = 0, blue = 3)
        returnedFrom(other)
        host.confirm(Question.StartElimination(4))
        assertNotNull(host.tournament!!.elimination)
        assertFalse(host.b().handedOver)

        // A correction that comes after it does not count.
        val started = host.tournament
        other.fence(1, red = 5, blue = 0)
        returnedFrom(other)
        assertEquals(started, host.tournament)
    }

    @Test
    fun `a pool handed over as text with every bout recorded holds the elimination up, also after it once came back over the link`() {
        (0..1).forEach { pool -> (0..2).forEach { host.fence(it, red = 1, blue = 0, pool = pool) } }
        val other = joined()
        assertNull(host.text(Question.StartElimination(4)))

        returnedFrom(other)
        assertNotNull(host.text(Question.StartElimination(4)))

        host.takeBack(1)
        host.handOver(1)
        assertNull(host.text(Question.StartElimination(4)))
        assertEquals("Pool B is with another scoreboard", host.tournament!!.handedOverText)
    }

    @Test
    fun `after a launch the elimination waits until the pool comes back over the link again`() {
        (0..1).forEach { pool -> (0..2).forEach { host.fence(it, red = 1, blue = 0, pool = pool) } }
        val other = joined()
        returnedFrom(other)

        val launched = Scoreboard(store) {}
        assertNull(launched.text(Question.StartElimination(4)))

        launched.takeReturned(1, other.handBack()!!)
        assertNotNull(launched.text(Question.StartElimination(4)))
    }

    @Test
    fun `nothing is taken once the pool is no longer handed over, or of another pool or tournament`() {
        val other = joined()
        other.fence(0, red = 2, blue = 0)
        returnedFrom(other)
        other.fence(1, red = 2, blue = 0)

        val before = host.tournament
        host.takeReturned(0, other.handBack()!!)
        host.takeReturned(2, other.handBack()!!)
        host.takeReturned(1, before!!.sharedPoolText(0))
        host.takeReturned(1, "5 scores")
        host.takeReturned(1, Scoreboard(InMemoryBoutStore()) {}.apply { startPool(names, pools = 2) }.handOver(1)!!)
        assertEquals(before, host.tournament)

        host.takeBack(1)
        returnedFrom(other)
        assertEquals(setOf(0), host.b().scores.keys)
        // Its other bouts open here.
        host.fence(1, red = 0, blue = 1, pool = 1)
        assertEquals(setOf(0, 1), host.b().scores.keys)

        host.endPool()
        returnedFrom(other)
        assertNull(host.tournament)
    }

    @Test
    fun `a corrected name alike to one in another pool leaves the pool its names, with the line, until the names differ`() {
        val other = joined()
        other.fence(0, red = 2, blue = 0)
        other.correct("Fencer 3", "Fencer 4")
        returnedFrom(other)

        assertEquals(setOf(0), host.b().scores.keys)
        assertEquals(listOf("Fencer 2", "Fencer 3", "Fencer 6"), host.b().names)
        assertEquals("The names stay as they are: Fencer 4 is also in Pool A", namesStay())
        assertNull(host.tournament!!.namesStayText(0))

        // Corrected in the other pool: the name that came back is taken, with nothing sent again.
        host.correct("Fencer 4", "Bea")
        assertEquals(listOf("Fencer 2", "Fencer 4", "Fencer 6"), host.b().names)
        assertNull(namesStay())
        assertEquals(host.tournament!!.pools, Scoreboard(store) {}.tournament!!.pools)

        // Corrected on the joined scoreboard.
        other.correct("Fencer 4", "Bea")
        returnedFrom(other)
        assertEquals("The names stay as they are: Bea is also in Pool A", namesStay())
        other.correct("Bea", "Cleo")
        returnedFrom(other)
        assertEquals(listOf("Fencer 2", "Cleo", "Fencer 6"), host.b().names)
        assertNull(namesStay())
    }

    @Test
    fun `a pool that came back over the link comes back as text too, which ends its hand-over`() {
        val other = joined()
        other.fence(0, red = 2, blue = 0)
        returnedFrom(other)
        other.fence(1, red = 1, blue = 0)

        host.addSharedPool(other.handBack()!!)

        assertFalse(host.b().handedOver)
        assertEquals(setOf(0, 1), host.b().scores.keys)
        other.fence(2, red = 1, blue = 0)
        returnedFrom(other)
        assertEquals(setOf(0, 1), host.b().scores.keys)
    }

    @Test
    fun `End pool says that some scores have not reached the tournament while a recorded one has not`() {
        val clears = "This clears the bout order, the scores and the pool table. The bout on the scoreboard stays."
        val other = joined()
        assertEquals(clears, other.text(Question.End, scoresNotSent = true)?.body)

        other.fence(0, red = 2, blue = 0)

        assertEquals("$clears\nSome scores have not reached the tournament.", other.text(Question.End, scoresNotSent = true)?.body)
        assertEquals(clears, other.text(Question.End)?.body)
    }
}
