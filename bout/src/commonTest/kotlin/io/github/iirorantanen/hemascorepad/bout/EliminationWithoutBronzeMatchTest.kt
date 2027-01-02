package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** A single elimination started with the bronze match switched off (ADR 0058). */
class EliminationWithoutBronzeMatchTest {
    private fun Scoreboard.award(fencer: Fencer) = handle(RefereeAction.AwardPoint(fencer))

    /** A scoreboard with a tournament of [count] fencers in two pools, every pool bout won 1–0 on Red. */
    private fun tournament(count: Int = 8, store: BoutStore = InMemoryBoutStore()) = Scoreboard(store) {}.apply {
        startPool((1..count).map { "Fencer $it" }, pools = 2)
        tournament!!.pools.forEachIndexed { pool, it ->
            it.order.indices.forEach { place ->
                openPoolBout(place, pool)
                award(Fencer.RED)
                confirm(Question.RecordScore)
            }
        }
        handle(RefereeAction.NewBout)
    }

    private fun Scoreboard.startWithoutBronzeMatch(going: Int) = apply { confirm(Question.StartElimination(going, bronzeMatch = false)) }

    private val Scoreboard.elimination get() = tournament!!.elimination!!

    /** Seed [n], from 1. */
    private fun Scoreboard.seed(n: Int) = elimination.seeds[n - 1]

    private fun Scoreboard.fence(place: Int, winner: Fencer = Fencer.RED) {
        openEliminationBout(place)
        award(winner)
        confirm(Question.RecordScore)
    }

    @Test
    fun `the rounds end with the semifinals and the final`() {
        mapOf(
            4 to listOf("Semifinals", "Final"),
            8 to listOf("Quarterfinals", "Semifinals", "Final"),
            16 to listOf("Last 16", "Quarterfinals", "Semifinals", "Final"),
        ).forEach { (going, headings) ->
            val elimination = tournament(going.coerceAtLeast(6)).startWithoutBronzeMatch(going).elimination
            assertEquals(headings, elimination.rounds.map { it.heading }, "$going fencers")
            assertEquals((0..going - 2).toList(), elimination.rounds.flatMap { it.places }, "$going fencers")
        }
    }

    @Test
    fun `Start elimination's question says so after the line on the ranking, and only for a single elimination without the bronze match`() {
        val scoreboard = tournament()
        fun body(double: Boolean, bronzeMatch: Boolean) = scoreboard.text(Question.StartElimination(8, double, bronzeMatch))?.body

        assertEquals(
            "The top 8 of the ranking go on.\nNo bronze match: the losers of the semifinals are both third.\nBout length 3:00, point cap 10.\nPool scores can no longer be recorded.",
            body(double = false, bronzeMatch = false),
        )
        assertEquals("The top 8 of the ranking go on.\nBout length 3:00, point cap 10.\nPool scores can no longer be recorded.", body(double = false, bronzeMatch = true))
        assertEquals(
            "The top 8 of the ranking go on.\nDouble elimination: a fencer goes out at their second lost bout.\nBout length 3:00, point cap 10.\nPool scores can no longer be recorded.",
            body(double = true, bronzeMatch = false),
        )
    }

    @Test
    fun `Next bout and the On deck line go from the last semifinal to the final, and the final gets Record score`() {
        val scoreboard = tournament().startWithoutBronzeMatch(4)
        scoreboard.fence(0)
        scoreboard.openEliminationBout(1)
        assertEquals("On deck: Final", scoreboard.onDeckText())

        scoreboard.award(Fencer.RED)
        assertEquals("Next: Final, ${scoreboard.seed(1)} – ${scoreboard.seed(2)}", scoreboard.text(Question.NextBout)?.body?.lines()?.last())
        // Undone, the bout has not begun, and Next bout waits.
        scoreboard.handle(RefereeAction.Undo)
        assertNull(scoreboard.text(Question.NextBout))
        scoreboard.award(Fencer.RED)
        scoreboard.confirm(Question.NextBout)

        assertEquals("Final", scoreboard.elimination.rounds.single { scoreboard.elimination.onScoreboard!! in it.places }.heading)
        assertEquals(listOf(scoreboard.seed(1), scoreboard.seed(2)), scoreboard.bout.names.values.toList())
        assertNull(scoreboard.onDeckText())
        scoreboard.award(Fencer.RED)
        assertNull(scoreboard.nextBoutAt)
        assertTrue(scoreboard.recordScoreInControlBar)
    }

    @Test
    fun `a semifinal opens and records again until the final has a recorded score`() {
        val scoreboard = tournament().startWithoutBronzeMatch(4)
        scoreboard.fence(0)
        scoreboard.fence(1)
        scoreboard.fence(0, winner = Fencer.BLUE)
        assertEquals(mapOf(Fencer.RED to scoreboard.seed(2), Fencer.BLUE to scoreboard.seed(4)), scoreboard.elimination.bout(2))
        assertTrue(scoreboard.elimination.opens(0))

        scoreboard.fence(2)

        assertFalse(scoreboard.elimination.opens(0))
        assertFalse(scoreboard.elimination.opens(1))
    }

    @Test
    fun `once the final is recorded both losers of the semifinals are third, in seed order, and the next fencer is fifth`() {
        val scoreboard = tournament().startWithoutBronzeMatch(4)
        val ranking = scoreboard.tournament!!.ranking.map { it.row.name }
        // 4 beats 1, 2 beats 3; in the final 2 beats 4.
        scoreboard.fence(0, winner = Fencer.BLUE)
        scoreboard.fence(1)
        assertNull(scoreboard.tournament!!.placings)
        scoreboard.fence(2)

        val placings = scoreboard.tournament!!.placings!!
        assertEquals(
            listOf("1. ${ranking[1]}", "2. ${ranking[3]}", "3. ${ranking[0]}", "3. ${ranking[2]}", "5. ${ranking[4]}", "6. ${ranking[5]}", "7. ${ranking[6]}", "8. ${ranking[7]}"),
            placings.map { it.text },
        )
        assertEquals(listOf("Place 3, ${ranking[0]}", "Place 3, ${ranking[2]}", "Place 5, ${ranking[4]}"), placings.subList(2, 5).map { it.said })
    }

    @Test
    fun `the thirds are in seed order also where the lower seed lost the first semifinal, and earlier rounds keep a number each`() {
        val scoreboard = tournament().startWithoutBronzeMatch(8)
        // 5 beats 4, and every other bout of the quarterfinals goes to the higher seed; 1 beats 5, 2 beats 3.
        listOf(Fencer.RED, Fencer.BLUE, Fencer.RED, Fencer.RED, Fencer.RED, Fencer.RED, Fencer.RED).forEachIndexed { place, winner -> scoreboard.fence(place, winner) }

        assertEquals(
            listOf(1 to 1, 2 to 2, 3 to 3, 3 to 5, 5 to 4, 6 to 6, 7 to 7, 8 to 8).map { (place, seed) -> Placing(place, scoreboard.seed(seed)) },
            scoreboard.tournament!!.placings,
        )
    }

    @Test
    fun `the Tournament report gives the placings with both thirds, and has no bronze match`() {
        val scoreboard = tournament().startWithoutBronzeMatch(4)
        (0..2).forEach { scoreboard.fence(it) }
        val (first, second, third, fourth) = scoreboard.elimination.seeds

        val report = scoreboard.tournament!!.reportText("2027-01-02")

        assertTrue("\nPlacings\n1. $first\n2. $second\n3. $third\n3. $fourth\n5. " in report, report)
        assertTrue(report.endsWith("\nSemifinals\n$first – $fourth 1–0\n$second – $third 1–0\n\nFinal\n$first – $second 1–0\n"), report)
        assertFalse("Bronze match" in report)
    }

    @Test
    fun `the tournament view has nothing under the final, and every other bout stands where it does with a bronze match`() {
        ELIMINATION_SIZES.forEach { going ->
            fun started(bronzeMatch: Boolean) =
                tournament(going.coerceAtLeast(8)).apply { confirm(Question.StartElimination(going, bronzeMatch = bronzeMatch)) }.elimination
            fun Elimination.standing() = picture.filter { it.heading != "Bronze match" }.map { round -> Triple(round.heading, round.column, round.bouts.map { it.row }) }

            assertEquals(started(bronzeMatch = true).standing(), started(bronzeMatch = false).standing(), "$going fencers")
            // The placings stand below the picture, and so where they otherwise do.
            assertEquals(mapOf(4 to 3.5, 8 to 4.5, 16 to 8.5)[going], started(bronzeMatch = true).pictureHeight, "$going fencers")
            assertEquals(started(bronzeMatch = true).pictureHeight, started(bronzeMatch = false).pictureHeight, "$going fencers")
        }
        val picture = tournament().startWithoutBronzeMatch(4).elimination.picture
        assertEquals(listOf("Semifinals", "Final"), picture.map { it.heading })
    }

    /** The stored text from its line "elimination" on, up to the first seed. */
    private fun InMemoryBoutStore.eliminationHead() = pool!!.substringAfter("\nelimination\n").substringBefore("\nseed ")

    @Test
    fun `it is stored with a line of its own, and comes back at the next launch with its scores, its placings and its bout on the scoreboard`() {
        listOf(false to "2\nformat single no-bronze", true to "2\nformat single no-bronze\nsettings 240000000000 true 7 true").forEach { (ownValues, head) ->
            val store = InMemoryBoutStore()
            val scoreboard = tournament(store = store)
            if (ownValues) scoreboard.chooseEliminationSettings(scoreboard.eliminationSettings!!.copy(boutLength = 4.minutes, pointCap = 7))
            scoreboard.startWithoutBronzeMatch(4)
            scoreboard.fence(0)
            scoreboard.fence(1)
            scoreboard.openEliminationBout(2)
            scoreboard.award(Fencer.RED)
            assertEquals(head, store.eliminationHead())

            val nextLaunch = Scoreboard(store) {}
            assertEquals(scoreboard.elimination, nextLaunch.elimination)
            assertEquals(2, nextLaunch.elimination.onScoreboard)
            nextLaunch.confirm(Question.RecordScore)

            assertTrue("\nscore 2 1 0" in store.pool!!)
            assertEquals(listOf(1, 2, 3, 3, 5, 6, 7, 8), nextLaunch.tournament!!.placings!!.map { it.place })
            assertEquals(nextLaunch.tournament, Scoreboard(store) {}.tournament)
        }
    }

    @Test
    fun `with a bronze match, and in a double elimination whatever the switch, the stored text has no such line`() {
        fun head(question: Question) = InMemoryBoutStore().also { tournament(store = it).confirm(question) }.eliminationHead()

        assertEquals("-", head(Question.StartElimination(4)))
        assertEquals("-\nformat double", head(Question.StartElimination(4, double = true, bronzeMatch = true)))
        assertEquals("-\nformat double", head(Question.StartElimination(4, double = true, bronzeMatch = false)))
    }

    @Test
    fun `a stored format that cannot be read, or a score past the final, makes no tournament`() {
        val store = InMemoryBoutStore()
        tournament(store = store).startWithoutBronzeMatch(4).apply { (0..2).forEach { fence(it) } }
        val line = "format single no-bronze"
        val stored = store.pool!!
        assertTrue("\n$line\n" in stored && "\nscore 2 1 0" in stored)

        listOf(
            stored.replace(line, "format single"),
            stored.replace(line, "$line\n$line"),
            stored.replace(line, "$line\nformat double"),
            stored.replace("\nscore 2 1 0", "\nscore 3 1 0"),
        ).forEach { assertNull(Scoreboard(InMemoryBoutStore(store.text, store.results, it)) {}.tournament, it) }
    }

    @Test
    fun `what spectators' devices are sent reads back as a tournament without a bronze match`() {
        val scoreboard = tournament()
        scoreboard.chooseEliminationSettings(scoreboard.eliminationSettings!!.copy(pointCap = 7))
        scoreboard.startWithoutBronzeMatch(4)
        (0..2).forEach { scoreboard.fence(it) }

        val sent = SentTournament(scoreboard.tournament, null).let { sent -> LINK_TOURNAMENT_PARTS.map { sent.read(it, begun = false).decodeToString() } }.joinToString("")
        val shown = tournamentFromText(sent.substringAfter('\n'))!!

        assertEquals(listOf("Semifinals", "Final"), shown.elimination!!.rounds.map { it.heading })
        assertEquals(scoreboard.tournament!!.placings, shown.placings)
    }
}
