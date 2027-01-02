package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class TournamentViewTest {
    private fun Scoreboard.award(fencer: Fencer, points: Int = 1) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    private fun Map<Fencer, String>.pair() = "${getValue(Fencer.RED)} – ${getValue(Fencer.BLUE)}"

    private fun Scoreboard.fence(place: Int, pool: Int) {
        openPoolBout(place, pool)
        award(Fencer.RED)
        recordScore()
    }

    /** A tournament of [count] fencers in two pools with no bout fenced. */
    private fun tournament(count: Int = 8) = Scoreboard(InMemoryBoutStore()) {}.apply { startPool((1..count).map { "Fencer $it" }, pools = 2) }

    /** A tournament with every pool bout recorded, its elimination of [going] started and a plain bout on the scoreboard. */
    private fun elimination(going: Int, double: Boolean = false) = tournament(maxOf(going, 8)).apply {
        pools.forEachIndexed { pool, it -> it.order.indices.forEach { place -> fence(place, pool) } }
        handle(RefereeAction.NewBout)
        startElimination(going, double)
    }

    private val Scoreboard.elimination get() = tournament!!.elimination!!

    private fun Scoreboard.fenceElimination(place: Int, winner: Fencer = Fencer.RED) {
        openEliminationBout(place)
        award(winner)
        recordScore()
    }

    @Test
    fun `the count of bouts recorded follows each score recorded and deleted, and leaves out the bouts that do not count after a withdrawal`() {
        val scoreboard = tournament()
        assertEquals("0 of 6 bouts recorded", scoreboard.pools[0].recordedCountText())

        // The order of 4: 1–4, 2–3, 1–3, 2–4, 3–4, 1–2.
        scoreboard.fence(0, 0)
        scoreboard.fence(1, 0)
        assertEquals("2 of 6 bouts recorded", scoreboard.pools[0].recordedCountText())
        assertEquals("0 of 6 bouts recorded", scoreboard.pools[1].recordedCountText())

        // The fourth fencer's three bouts no longer count, the recorded one among them.
        scoreboard.confirm(Question.Withdraw(scoreboard.pools[0].names[3]))
        assertEquals("1 of 3 bouts recorded", scoreboard.pools[0].recordedCountText())

        scoreboard.confirm(Question.Return(scoreboard.pools[0].names[3]))
        scoreboard.deleteRecordedScore(0, 0)
        assertEquals("1 of 6 bouts recorded", scoreboard.pools[0].recordedCountText())
    }

    @Test
    fun `the winner of each bout of a single elimination goes on to the next round, up to the final, and that of the bronze match nowhere`() {
        mapOf(
            4 to listOf(3, 3, null, null),
            8 to listOf(4, 4, 5, 5, 7, 7, null, null),
            16 to listOf(8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13, 15, 15, null, null),
        ).forEach { (size, next) ->
            val elimination = elimination(size).elimination
            assertEquals(next, elimination.rounds.flatMap { it.places }.map(elimination::winnerGoesTo), "$size fencers")
        }
    }

    @Test
    fun `the winner of each bout of a double elimination goes on in the unbeaten rounds or the second chance, and both finals' winners to the final`() {
        mapOf(
            // Places 0 and 1 the semifinals, 2 Second chance 1, 3 the unbeaten final, 4 the second-chance final, 5 the final.
            4 to listOf(3, 3, 4, 5, 5, null),
            // 0 to 3 the quarterfinals, 4 and 5 Second chance 1, 6 and 7 the semifinals, 8 and 9 Second chance 2, crossed.
            8 to listOf(6, 6, 7, 7, 9, 8, 11, 11, 10, 10, 12, 13, 13, null),
            16 to listOf(
                12, 12, 13, 13, 14, 14, 15, 15, 19, 18, 17, 16, 22, 22, 23, 23, 20, 20, 21, 21, 25, 24, 27, 27, 26, 26, 28, 29, 29, null,
            ),
        ).forEach { (size, next) ->
            val elimination = elimination(size, double = true).elimination
            assertEquals(next, next.indices.map(elimination::winnerGoesTo), "$size fencers")
        }
    }

    @Test
    fun `the final's winner goes on to its second bout only while that is needed`() {
        val scoreboard = elimination(4, double = true)
        (0..4).forEach { scoreboard.fenceElimination(it) }

        scoreboard.fenceElimination(5, winner = Fencer.BLUE)
        assertEquals(6, scoreboard.elimination.winnerGoesTo(5))
        assertEquals("Final, second bout", scoreboard.elimination.picture.last().heading)

        scoreboard.fenceElimination(5, winner = Fencer.RED)
        assertNull(scoreboard.elimination.winnerGoesTo(5))
        assertEquals("Final", scoreboard.elimination.picture.last().heading)
    }

    @Test
    fun `a single elimination stands in a column per round, each bout midway between the two its fencers won, the bronze match under the final`() {
        val picture = elimination(8).elimination.picture

        assertEquals(listOf("Quarterfinals", "Semifinals", "Bronze match", "Final"), picture.map { it.heading })
        assertEquals(listOf(0, 1, 2, 2), picture.map { it.column })
        assertEquals(listOf(listOf(1.0, 2.0, 3.0, 4.0), listOf(1.5, 3.5), listOf(4.0), listOf(2.5)), picture.map { round -> round.bouts.map { it.row } })
    }

    @Test
    fun `a double elimination stands with the second chance below the unbeaten rounds and the final after both`() {
        val picture = elimination(8, double = true).elimination.picture
        val rounds = picture.associateBy { it.heading }

        assertEquals(listOf("Quarterfinals", "Semifinals", "Unbeaten final"), picture.filter { it.bouts.all { bout -> bout.row <= 4.0 } }.map { it.heading })
        assertEquals(listOf(0, 1, 2, 3), listOf("Second chance 1", "Second chance 2", "Second chance 3", "Second chance final").map { rounds.getValue(it).column })
        assertEquals(4, rounds.getValue("Final").column)
        // Down to the second bout of the second chance, below the four of the first round and a heading.
        assertEquals(7.0, elimination(8, double = true).elimination.pictureHeight)
        // Each winner of Second chance 1 goes straight on: the crossed bouts stand level.
        assertEquals(rounds.getValue("Second chance 2").bouts.map { it.row }, rounds.getValue("Second chance 1").bouts.map { it.row })
    }

    @Test
    fun `no two bouts of a column stand closer than a bout, nor closer than a bout and its heading under another round`() {
        for (size in ELIMINATION_SIZES) {
            for (double in FORMAT_CHOICES) {
                val picture = elimination(size, double).elimination.picture
                picture.groupBy { it.column }.values.forEach { column ->
                    val tops = column.flatMap { round -> round.bouts.map { it.row }.sorted().mapIndexed { index, row -> row to row - if (index == 0) 1.0 else 0.5 } }.sortedBy { it.first }
                    assertTrue(tops.first().second >= 0.0, "$size, double $double")
                    assertTrue(tops.zipWithNext().all { (above, below) -> below.second >= above.first + 0.5 }, "$size, double $double: $tops")
                }
            }
        }
    }

    @Test
    fun `the top line names the bout on the scoreboard with its pool, and its score once it has begun`() {
        val scoreboard = tournament()
        assertNull(scoreboard.onScoreboardText())

        scoreboard.openPoolBout(0, 1)
        val pair = scoreboard.pools[1].order[0].pair()
        assertEquals("On the scoreboard: Pool B, $pair", scoreboard.onScoreboardText())

        scoreboard.award(Fencer.RED, 3)
        scoreboard.award(Fencer.BLUE, 2)
        assertEquals("On the scoreboard: Pool B, $pair, 3–2", scoreboard.onScoreboardText())

        repeat(5) { scoreboard.handle(RefereeAction.Undo) }
        assertEquals("On the scoreboard: Pool B, $pair", scoreboard.onScoreboardText())

        scoreboard.handle(RefereeAction.NewBout)
        assertNull(scoreboard.onScoreboardText())
    }

    @Test
    fun `the top line names an elimination bout with its round, and there is none on a single pool's bout`() {
        val scoreboard = elimination(4)
        assertNull(scoreboard.onScoreboardText())
        scoreboard.openEliminationBout(0)
        assertEquals("On the scoreboard: Semifinals, ${scoreboard.elimination.bout(0)!!.pair()}", scoreboard.onScoreboardText())

        val pool = Scoreboard(InMemoryBoutStore()) {}.apply { startPool(listOf("Anna", "Bertil", "Cecilia")) }
        pool.openPoolBout(0)
        assertNull(pool.onScoreboardText())
    }

    private val Scoreboard.showsView get() = bout.showsTournamentView(tournament)

    @Test
    fun `the spectator window shows the tournament until the bout begins, and again once Undo or the next bout leaves one not begun`() {
        val scoreboard = tournament()
        assertTrue(scoreboard.showsView)
        scoreboard.openPoolBout(0, 0)
        assertTrue(scoreboard.showsView)

        scoreboard.award(Fencer.RED)
        assertFalse(scoreboard.showsView)
        scoreboard.handle(RefereeAction.Undo)
        assertTrue(scoreboard.showsView)

        scoreboard.award(Fencer.RED)
        scoreboard.recordScore()
        assertFalse(scoreboard.showsView)
        scoreboard.award(Fencer.RED)
        scoreboard.nextBout()
        assertTrue(scoreboard.showsView)

        scoreboard.confirm(Question.End)
        assertFalse(scoreboard.showsView)
    }

    @Test
    fun `the spectator window shows the bout from the start of the bout timer until a correction or New bout takes it back`() {
        val scoreboard = tournament()
        // A tournament keeps the settings of its start, simple mode's 3:00 among them.
        scoreboard.openPoolBout(0, 0)
        scoreboard.handle(RefereeAction.ToggleTimer)
        assertFalse(scoreboard.showsView)
        scoreboard.elapse(3.seconds)
        scoreboard.handle(RefereeAction.ToggleTimer)
        assertFalse(scoreboard.showsView)

        scoreboard.handle(RefereeAction.CorrectTimer(add = true))
        assertTrue(scoreboard.showsView)

        scoreboard.award(Fencer.BLUE)
        scoreboard.handle(RefereeAction.NewBout)
        assertTrue(scoreboard.showsView)
    }

    @Test
    fun `with a single pool or none open, the spectator window shows the bout, begun or not`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        assertFalse(scoreboard.showsView)
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        assertFalse(scoreboard.showsView)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED)
        assertFalse(scoreboard.showsView)
    }
}
