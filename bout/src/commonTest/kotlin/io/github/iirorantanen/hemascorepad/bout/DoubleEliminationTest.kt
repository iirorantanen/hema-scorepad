package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DoubleEliminationTest {
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    /** A scoreboard with a tournament of [count] fencers, at least 6, in two pools, every pool bout won 1–0 on Red, and a double elimination of [going] started. */
    private fun double(going: Int, count: Int = maxOf(going, 6), store: BoutStore = InMemoryBoutStore()) = Scoreboard(store) {}.apply {
        startPool((1..count).map { "Fencer $it" }, pools = 2)
        tournament!!.pools.forEachIndexed { pool, it ->
            it.order.indices.forEach { place ->
                openPoolBout(place, pool)
                award(Fencer.RED, 1)
                recordScore()
            }
        }
        handle(RefereeAction.NewBout)
        startElimination(going, double = true)
    }

    private val Scoreboard.elimination get() = tournament!!.elimination!!

    /** Seed [n], from 1. */
    private fun Scoreboard.seed(n: Int) = elimination.seeds[n - 1]

    /** The places of the round under [heading]. */
    private fun Scoreboard.places(heading: String) = elimination.rounds.single { it.heading == heading }.places.toList()

    private fun Scoreboard.fence(place: Int, red: Int = 1, blue: Int = 0) {
        openEliminationBout(place)
        award(Fencer.RED, red)
        award(Fencer.BLUE, blue)
        recordScore()
    }

    /** Fences each bout of the round under [heading], won on Red, by the higher seed. */
    private fun Scoreboard.fenceRound(heading: String) = places(heading).forEach { fence(it) }

    private fun Scoreboard.seeds(place: Int) = elimination.entrants(place).let { listOf(it[Fencer.RED], it[Fencer.BLUE]) }.map { elimination.seeds.indexOf(it) + 1 }

    private fun Scoreboard.seedsOf(heading: String) = places(heading).map { seeds(it) }

    @Test
    fun `a double elimination has 2n − 2 bouts under its headings, and no bronze match`() {
        mapOf(
            4 to listOf("Semifinals", "Unbeaten final", "Second chance 1", "Second chance final", "Final"),
            8 to listOf("Quarterfinals", "Semifinals", "Unbeaten final", "Second chance 1", "Second chance 2", "Second chance 3", "Second chance final", "Final"),
            16 to listOf(
                "Last 16", "Quarterfinals", "Semifinals", "Unbeaten final",
                "Second chance 1", "Second chance 2", "Second chance 3", "Second chance 4", "Second chance 5", "Second chance final", "Final",
            ),
        ).forEach { (count, headings) ->
            val elimination = double(count).elimination
            assertEquals(headings, elimination.rounds.map { it.heading }, "$count fencers")
            assertEquals(2 * count - 2, elimination.rounds.sumOf { it.places.count() }, "$count fencers")
            assertEquals((0 until 2 * count - 2).toList(), elimination.rounds.flatMap { it.places }.sorted(), "$count fencers")
        }
    }

    @Test
    fun `the first round pairs the seeds as the single elimination does, and its losers fence on in Second chance 1`() {
        val scoreboard = double(8)
        assertEquals(listOf(listOf(1, 8), listOf(4, 5), listOf(3, 6), listOf(2, 7)), scoreboard.seedsOf("Quarterfinals"))

        scoreboard.fenceRound("Quarterfinals")

        assertEquals(listOf(listOf(1, 4), listOf(2, 3)), scoreboard.seedsOf("Semifinals"))
        assertEquals(listOf(listOf(5, 8), listOf(6, 7)), scoreboard.seedsOf("Second chance 1"))
        assertTrue(scoreboard.places("Second chance 1").all(scoreboard.elimination::opens))
    }

    @Test
    fun `of 8, the semifinals' losers meet the second chance's winners crossed`() {
        val scoreboard = double(8)
        listOf("Quarterfinals", "Second chance 1", "Semifinals").forEach { scoreboard.fenceRound(it) }

        // 4 lost to 1 in the semifinal 1–4 and meets 6, from the other half; 3 meets 5.
        assertEquals(listOf(listOf(4, 6), listOf(3, 5)), scoreboard.seedsOf("Second chance 2"))
        scoreboard.fenceRound("Second chance 2")
        assertEquals(listOf(listOf(3, 4)), scoreboard.seedsOf("Second chance 3"))
    }

    @Test
    fun `of 16, each group dropping down from the unbeaten side meets the second chance's winners crossed`() {
        val scoreboard = double(16)
        listOf("Last 16", "Second chance 1").forEach { scoreboard.fenceRound(it) }
        assertEquals(listOf(listOf(9, 16), listOf(12, 13), listOf(11, 14), listOf(10, 15)), scoreboard.seedsOf("Second chance 1"))
        scoreboard.fenceRound("Quarterfinals")

        assertEquals(listOf(listOf(8, 10), listOf(5, 11), listOf(6, 12), listOf(7, 9)), scoreboard.seedsOf("Second chance 2"))
        listOf("Second chance 2", "Second chance 3", "Semifinals").forEach { scoreboard.fenceRound(it) }
        assertEquals(listOf(listOf(4, 6), listOf(3, 5)), scoreboard.seedsOf("Second chance 4"))
        listOf("Second chance 4", "Second chance 5").forEach { scoreboard.fenceRound(it) }
        assertEquals(listOf(listOf(3, 4)), scoreboard.seedsOf("Second chance 5"))
    }

    @Test
    fun `the unbeaten final's loser meets the last second-chance winner in the second-chance final, and its winner the final's`() {
        val scoreboard = double(8)
        listOf("Quarterfinals", "Second chance 1", "Semifinals", "Second chance 2", "Second chance 3").forEach { scoreboard.fenceRound(it) }
        // Not yet known, the unbeaten final's loser is on Red; 3 won Second chance 3.
        assertEquals(listOf(0, 3), scoreboard.seeds(scoreboard.places("Second chance final").single()))

        scoreboard.fenceRound("Unbeaten final")

        assertEquals(listOf(listOf(2, 3)), scoreboard.seedsOf("Second chance final"))
        scoreboard.fenceRound("Second chance final")
        assertEquals(listOf(listOf(1, 2)), scoreboard.seedsOf("Final"))
    }

    @Test
    fun `a fencer goes out only at their second lost bout`() {
        val scoreboard = double(8)
        listOf("Quarterfinals", "Second chance 1", "Semifinals", "Second chance 2", "Second chance 3", "Unbeaten final", "Second chance final").forEach { scoreboard.fenceRound(it) }
        val elimination = scoreboard.elimination

        val lost = elimination.seeds.associateWith { name -> elimination.rounds.flatMap { it.places }.count { elimination.loser(it) == name } }
        assertEquals(listOf(0, 1) + List(6) { 2 }, elimination.seeds.map(lost::getValue))
    }

    @Test
    fun `when the fencer from the second chance wins the final, a second bout between the same two follows, and none when the unbeaten one does`() {
        val scoreboard = double(4)
        listOf("Semifinals", "Second chance 1", "Unbeaten final", "Second chance final").forEach { scoreboard.fenceRound(it) }
        val final = scoreboard.places("Final").single()
        // Won by the unbeaten fencer, the final is the last bout: Record score shows in Next bout's place.
        scoreboard.openEliminationBout(final)
        scoreboard.award(Fencer.RED, 1)
        assertNull(scoreboard.nextBoutAt)
        assertTrue(scoreboard.recordScoreInControlBar)
        // Led by the fencer from the second chance, Next bout opens the second bout; undone, Record score shows again.
        scoreboard.award(Fencer.BLUE, 2)
        assertEquals(NextBoutAt.InElimination(final + 1), scoreboard.nextBoutAt)
        assertFalse(scoreboard.recordScoreInControlBar)
        repeat(2) { scoreboard.handle(RefereeAction.Undo) }
        assertNull(scoreboard.nextBoutAt)
        assertTrue(scoreboard.recordScoreInControlBar)

        scoreboard.fence(final, red = 0, blue = 1)

        assertEquals("Final, second bout", scoreboard.elimination.rounds.last().heading)
        val second = scoreboard.places("Final, second bout").single()
        assertEquals(listOf(1, 2), scoreboard.seeds(second))
        assertTrue(scoreboard.elimination.opens(second))
        assertNull(scoreboard.tournament!!.placings)

        scoreboard.fence(final, red = 1, blue = 0)

        assertEquals("Final", scoreboard.elimination.rounds.last().heading)
        assertFalse(scoreboard.elimination.opens(second))
        assertEquals((1..4).map { scoreboard.seed(it) }, scoreboard.tournament!!.placings!!.take(4).map { it.name })
    }

    @Test
    fun `the first final bout no longer opens once the second has a score, which decides the placings`() {
        val scoreboard = double(4)
        listOf("Semifinals", "Second chance 1", "Unbeaten final", "Second chance final").forEach { scoreboard.fenceRound(it) }
        val final = scoreboard.places("Final").single()
        scoreboard.fence(final, red = 0, blue = 1)
        val second = scoreboard.places("Final, second bout").single()

        scoreboard.fence(second, red = 0, blue = 2)

        assertFalse(scoreboard.elimination.opens(final))
        assertEquals(listOf(2, 1, 3, 4).map { scoreboard.seed(it) }, scoreboard.tournament!!.placings!!.take(4).map { it.name })
    }

    @Test
    fun `a second final bout on the scoreboard when another tab gives the first to the unbeaten fencer stays as a plain bout`() {
        val store = InMemoryBoutStore()
        val one = double(4, store = store)
        listOf("Semifinals", "Second chance 1", "Unbeaten final", "Second chance final").forEach { one.fenceRound(it) }
        val final = one.places("Final").single()
        one.fence(final, red = 0, blue = 1)
        one.openEliminationBout(one.places("Final, second bout").single())
        one.award(Fencer.RED, 1)

        Scoreboard(store) {}.fence(final, red = 1, blue = 0)

        assertNull(one.elimination.onScoreboard)
        assertFalse(one.canRecordScore)
        assertEquals("Final", one.elimination.rounds.last().heading)
    }

    @Test
    fun `a bout records again only while neither the bout its winner goes on to nor the one its loser goes on to has a score`() {
        val scoreboard = double(8)
        scoreboard.fenceRound("Quarterfinals")
        assertTrue(scoreboard.elimination.opens(0))

        // The quarterfinal 1–8's loser goes on to the first bout of Second chance 1.
        scoreboard.fence(scoreboard.places("Second chance 1")[0])

        assertFalse(scoreboard.elimination.opens(0))
        assertFalse(scoreboard.elimination.opens(1))
        assertTrue(scoreboard.elimination.opens(2))
        scoreboard.fence(scoreboard.places("Semifinals")[1])
        assertFalse(scoreboard.elimination.opens(2))
    }

    @Test
    fun `every bout puts the higher seed on Red and needs a winner to record`() {
        val scoreboard = double(8)
        // The lower seed wins every first-round bout.
        (0..3).forEach { scoreboard.fence(it, red = 0, blue = 1) }
        val secondChance = scoreboard.places("Second chance 1")[0]
        assertEquals(listOf(1, 4), scoreboard.seeds(secondChance))

        scoreboard.openEliminationBout(secondChance)
        scoreboard.award(Fencer.RED, 1)
        scoreboard.award(Fencer.BLUE, 1)

        assertTrue(scoreboard.needsWinner)
        assertFalse(scoreboard.canRecordScore)
    }

    @Test
    fun `once the final is decided the placings follow the round each fencer went out in, then the rest by the ranking`() {
        val scoreboard = double(8, count = 10)
        val ranking = scoreboard.tournament!!.ranking.map { it.row.name }
        listOf("Quarterfinals", "Second chance 1", "Semifinals", "Second chance 2", "Second chance 3", "Unbeaten final", "Second chance final").forEach { scoreboard.fenceRound(it) }
        assertNull(scoreboard.tournament!!.placings)

        scoreboard.fenceRound("Final")

        assertEquals((1..8).map { scoreboard.seed(it) } + ranking.drop(8), scoreboard.tournament!!.placings!!.map { it.name })
    }

    @Test
    fun `a stored double elimination with its second final bout comes back the same, and a stored one with no format is single`() {
        val store = InMemoryBoutStore()
        val scoreboard = double(4, store = store)
        listOf("Semifinals", "Second chance 1", "Unbeaten final", "Second chance final").forEach { scoreboard.fenceRound(it) }
        scoreboard.fence(scoreboard.places("Final").single(), red = 0, blue = 1)
        scoreboard.openEliminationBout(scoreboard.places("Final, second bout").single())
        scoreboard.award(Fencer.RED, 1)
        val elimination = scoreboard.elimination

        val nextLaunch = Scoreboard(store) {}

        assertEquals(elimination, nextLaunch.elimination)
        assertEquals(scoreboard.places("Final, second bout").single(), nextLaunch.elimination.onScoreboard)
        assertTrue(store.pool!!.contains("\nelimination\n6\nformat double\nseed "))
        val started = InMemoryBoutStore()
        double(4, store = started)
        val single = Scoreboard(InMemoryBoutStore(started.text, started.results, started.pool!!.replace("\nformat double", ""))) {}
        assertEquals(listOf("Semifinals", "Bronze match", "Final"), single.elimination.rounds.map { it.heading })
    }

    @Test
    fun `Format offers Single and Double, and Start elimination's question names the double elimination, and the single one's does not`() {
        assertEquals(listOf("Single", "Double"), FORMAT_CHOICES.map(::formatText))
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}.apply {
            startPool((1..6).map { "Fencer $it" }, pools = 2)
            tournament!!.pools.forEachIndexed { pool, it ->
                it.order.indices.forEach { place ->
                    openPoolBout(place, pool)
                    award(Fencer.RED, 1)
                    recordScore()
                }
            }
        }

        assertEquals(
            "The top 4 of the ranking go on.\nDouble elimination: a fencer goes out at their second lost bout.\nBout length 3:00, point cap 10.\nPool scores can no longer be recorded.",
            scoreboard.text(Question.StartElimination(4, double = true))?.body,
        )
        assertEquals("The top 4 of the ranking go on.\nBout length 3:00, point cap 10.\nPool scores can no longer be recorded.", scoreboard.text(Question.StartElimination(4))?.body)
        scoreboard.confirm(Question.StartElimination(4, double = true))
        assertEquals("Unbeaten final", scoreboard.elimination.rounds[1].heading)
    }

    @Test
    fun `a bout not yet decided is named by its round`() {
        val scoreboard = double(4)
        scoreboard.fence(0)

        assertEquals("Second chance 1, not yet decided", scoreboard.elimination.pairText(scoreboard.places("Second chance 1").single()))
        assertEquals("Second chance final, not yet decided", scoreboard.elimination.pairText(scoreboard.places("Second chance final").single()))
    }

    @Test
    fun `Next bout goes round by round, each unbeaten round then the second chance it feeds, then the finals, and each kept result names its round`() {
        val scoreboard = double(4)
        val pools = scoreboard.results.size
        scoreboard.openEliminationBout(0)
        val headings = mutableListOf<String>()
        repeat(5) {
            headings += scoreboard.elimination.rounds.single { scoreboard.elimination.onScoreboard!! in it.places }.heading
            scoreboard.award(Fencer.RED, 1)
            scoreboard.confirm(Question.NextBout)
        }
        // On the final, Blue, from the second chance, wins: Next bout opens the second final bout.
        assertEquals(scoreboard.places("Final").single(), scoreboard.elimination.onScoreboard)
        scoreboard.award(Fencer.BLUE, 1)
        assertEquals("Next: Final, second bout, ${scoreboard.seed(1)} – ${scoreboard.seed(2)}", scoreboard.text(Question.NextBout)?.body?.lines()?.last())
        scoreboard.confirm(Question.NextBout)
        scoreboard.award(Fencer.RED, 1)
        assertNull(scoreboard.nextBoutAt)
        scoreboard.recordScore()
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(listOf("Semifinals", "Semifinals", "Second chance 1", "Unbeaten final", "Second chance final"), headings)
        assertEquals(
            listOf("Final, second bout", "Final", "Second chance final", "Unbeaten final", "Second chance 1", "Semifinals", "Semifinals"),
            scoreboard.results.dropLast(pools).map { it.fenced },
        )
    }
}
