package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OnDeckTest {
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    private fun Map<Fencer, String>.pair() = "${getValue(Fencer.RED)} – ${getValue(Fencer.BLUE)}"

    // Records the bout at [place] of the [pool]th pool, [red]–[blue].
    private fun Scoreboard.fence(place: Int, pool: Int = 0, red: Int = 1, blue: Int = 0) {
        openPoolBout(place, pool)
        award(Fencer.RED, red)
        award(Fencer.BLUE, blue)
        recordScore()
    }

    @Test
    fun `from the opening of a pool bout, the line names the bout Next bout would open, whatever the score`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        // The order of 3: Anna–Bertil, Bertil–Cecilia, Anna–Cecilia.
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        scoreboard.openPoolBout(1)

        assertNull(scoreboard.nextBoutAt)
        assertEquals("On deck: Anna – Bertil", scoreboard.onDeckText())

        scoreboard.award(Fencer.RED, 3)
        assertEquals(scoreboard.nextBoutAt, scoreboard.onDeck)
        scoreboard.award(Fencer.BLUE, 5)
        assertEquals("On deck: Anna – Bertil", scoreboard.onDeckText())
    }

    @Test
    fun `the line changes as a score is recorded or deleted, and shows nothing on the pool's last bout left`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        scoreboard.fence(0)
        scoreboard.openPoolBout(2)
        assertEquals("On deck: Bertil – Cecilia", scoreboard.onDeckText())

        scoreboard.fence(1)
        scoreboard.openPoolBout(2)
        assertNull(scoreboard.onDeckText())

        scoreboard.deleteRecordedScore(0)
        assertEquals("On deck: Anna – Bertil", scoreboard.onDeckText())

        // Recorded again, the bout on the scoreboard leaves the bout on deck as it was.
        scoreboard.openPoolBout(1)
        assertEquals("On deck: Anna – Bertil", scoreboard.onDeckText())
        scoreboard.award(Fencer.BLUE, 2)
        scoreboard.recordScore()
        assertEquals("On deck: Anna – Bertil", scoreboard.onDeckText())
    }

    @Test
    fun `the line passes over the bouts of a withdrawn fencer, and names them again once the fencer returns`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        // The order of 4: Anna–David, Bertil–Cecilia, Anna–Cecilia, …
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David"))
        scoreboard.openPoolBout(1)
        assertEquals("On deck: Anna – David", scoreboard.onDeckText())

        scoreboard.confirm(Question.Withdraw("David"))
        assertEquals("On deck: Anna – Cecilia", scoreboard.onDeckText())

        scoreboard.confirm(Question.Return("David"))
        assertEquals("On deck: Anna – David", scoreboard.onDeckText())
    }

    @Test
    fun `in a tournament, on a pool's last bout the line names the first other pool's bout, passing over a pool with another scoreboard`() {
        val two = Scoreboard(InMemoryBoutStore()) {}
        two.startPool((1..6).map { "Fencer $it" }, pools = 2)
        two.openPoolBout(0, 0)
        assertEquals("On deck: ${two.pools[0].order[1].pair()}", two.onDeckText())
        two.fence(0)
        two.fence(1)
        two.openPoolBout(2, 0)
        assertEquals("On deck: Pool B, ${two.pools[1].order[0].pair()}", two.onDeckText())

        val three = Scoreboard(InMemoryBoutStore()) {}
        three.startPool((1..9).map { "Fencer $it" }, pools = 3)
        val handedOver = three.handOver(1)!!
        three.fence(0)
        three.fence(1)
        three.openPoolBout(2, 0)
        assertEquals("On deck: Pool C, ${three.pools[2].order[0].pair()}", three.onDeckText())

        // Pool B handed back with no bout recorded: its first bout is on deck again.
        val other = Scoreboard(InMemoryBoutStore()) {}.apply {
            handle(RefereeAction.ChangeSettings(Settings()))
            addSharedPool(handedOver)
        }
        three.addSharedPool(other.handBack()!!)
        assertEquals("On deck: Pool B, ${three.pools[1].order[0].pair()}", three.onDeckText())
    }

    @Test
    fun `no line on the tournament's last bout left, on a plain bout, or after New bout`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        assertNull(scoreboard.onDeckText())
        scoreboard.startPool((1..6).map { "Fencer $it" }, pools = 2)
        (0..2).forEach { scoreboard.fence(it, 0) }
        scoreboard.fence(0, 1)
        scoreboard.fence(1, 1)
        scoreboard.openPoolBout(2, 1)
        assertNull(scoreboard.onDeckText())

        scoreboard.openPoolBout(0, 0)
        assertEquals("On deck: Pool B, ${scoreboard.pools[1].order[2].pair()}", scoreboard.onDeckText())
        scoreboard.handle(RefereeAction.NewBout)
        assertNull(scoreboard.onDeckText())
    }

    // A tournament of 10 in two pools with an elimination of 8 started: quarterfinals at places 0 to 3, semifinals at 4
    // and 5, the bronze match at 6 and the final at 7.
    private fun elimination(double: Boolean = false, going: Int = 8) = Scoreboard(InMemoryBoutStore()) {}.apply {
        startPool((1..10).map { "Fencer $it" }, pools = 2)
        tournament!!.pools.forEachIndexed { pool, it -> it.order.indices.forEach { place -> fence(place, pool) } }
        handle(RefereeAction.NewBout)
        startElimination(going, double)
    }

    private val Scoreboard.elimination get() = tournament!!.elimination!!

    private fun Scoreboard.fenceElimination(place: Int, red: Int = 1, blue: Int = 0) {
        openEliminationBout(place)
        award(Fencer.RED, red)
        award(Fencer.BLUE, blue)
        recordScore()
    }

    @Test
    fun `on a quarterfinal the line names the next quarterfinal from the opening, and on the last one the first semifinal`() {
        val scoreboard = elimination()
        scoreboard.openEliminationBout(0)
        assertEquals("On deck: Quarterfinals, ${scoreboard.elimination.bout(1)!!.pair()}", scoreboard.onDeckText())
        scoreboard.award(Fencer.BLUE, 2)
        assertEquals("On deck: Quarterfinals, ${scoreboard.elimination.bout(1)!!.pair()}", scoreboard.onDeckText())

        (0..2).forEach { scoreboard.fenceElimination(it) }
        scoreboard.openEliminationBout(3)
        assertEquals("On deck: Semifinals, ${scoreboard.elimination.bout(4)!!.pair()}", scoreboard.onDeckText())
    }

    @Test
    fun `the names come from the recorded scores, never the live score, and change once a bout is recorded again`() {
        val scoreboard = elimination()
        (0..3).forEach { scoreboard.fenceElimination(it) }
        val before = scoreboard.elimination.bout(4)!!
        scoreboard.openEliminationBout(0)
        scoreboard.award(Fencer.BLUE, 3)
        assertEquals("On deck: Semifinals, ${before.pair()}", scoreboard.onDeckText())

        scoreboard.recordScore()

        val after = scoreboard.elimination.bout(4)!!
        assertEquals("On deck: Semifinals, ${after.pair()}", scoreboard.onDeckText())
        assertEquals(scoreboard.elimination.loser(0), before.values.single { it !in after.values })
    }

    @Test
    fun `on the last semifinal the line names the bronze match alone, and its fencers once that semifinal is recorded`() {
        val scoreboard = elimination()
        (0..4).forEach { scoreboard.fenceElimination(it) }
        scoreboard.openEliminationBout(5)
        assertEquals("On deck: Bronze match", scoreboard.onDeckText())
        scoreboard.award(Fencer.RED, 1)
        assertEquals("On deck: Bronze match", scoreboard.onDeckText())

        scoreboard.recordScore()

        assertEquals("On deck: Bronze match, ${scoreboard.elimination.bout(6)!!.pair()}", scoreboard.onDeckText())
    }

    @Test
    fun `on the bronze match the line names the final, on the final the bronze match, and nothing on the last bout left`() {
        val scoreboard = elimination()
        (0..5).forEach { scoreboard.fenceElimination(it) }
        scoreboard.openEliminationBout(6)
        assertEquals("On deck: Final, ${scoreboard.elimination.bout(7)!!.pair()}", scoreboard.onDeckText())

        scoreboard.handle(RefereeAction.NewBout)
        assertNull(scoreboard.onDeckText())

        scoreboard.openEliminationBout(7)
        assertEquals("On deck: Bronze match, ${scoreboard.elimination.bout(6)!!.pair()}", scoreboard.onDeckText())
        scoreboard.fenceElimination(7)
        scoreboard.openEliminationBout(6)
        assertNull(scoreboard.onDeckText())
    }

    @Test
    fun `on a double elimination's final, the second bout is on deck only once the fencer from the second chance has won the first`() {
        val scoreboard = elimination(double = true, going = 4)
        val final = scoreboard.elimination.rounds.single { it.heading == "Final" }.places.single()
        (0 until final).forEach { scoreboard.fenceElimination(it) }
        scoreboard.openEliminationBout(final)
        scoreboard.award(Fencer.BLUE, 2)
        assertNull(scoreboard.onDeckText())

        scoreboard.recordScore()

        assertEquals("On deck: Final, second bout, ${scoreboard.elimination.bout(final + 1)!!.pair()}", scoreboard.onDeckText())
    }
}
