package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val threeDoubles = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)

class EliminationTest {
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    private fun Scoreboard.fencePool(pool: Int, place: Int) {
        openPoolBout(place, pool)
        award(Fencer.RED, 1)
        recordScore()
    }

    /** A scoreboard with a tournament of [count] fencers in two pools, every pool bout won 1–0 on Red, except those [left] by pool and place. */
    private fun tournament(
        count: Int,
        left: Set<Pair<Int, Int>> = emptySet(),
        store: BoutStore = InMemoryBoutStore(),
        before: Scoreboard.() -> Unit = {},
    ) = Scoreboard(store) {}.apply {
        before()
        startPool((1..count).map { "Fencer $it" }, pools = 2)
        tournament!!.pools.forEachIndexed { pool, it -> it.order.indices.filter { place -> pool to place !in left }.forEach { place -> fencePool(pool, place) } }
        handle(RefereeAction.NewBout)
    }

    private val Scoreboard.elimination get() = tournament!!.elimination!!

    /** Seed [n], from 1. */
    private fun Scoreboard.seed(n: Int) = elimination.seeds[n - 1]

    private fun Scoreboard.fence(place: Int, red: Int, blue: Int) {
        openEliminationBout(place)
        award(Fencer.RED, red)
        award(Fencer.BLUE, blue)
        recordScore()
    }

    private fun Scoreboard.pair(place: Int) = elimination.entrants(place).let { it[Fencer.RED] to it[Fencer.BLUE] }

    private fun Scoreboard.seeds(place: Int) = pair(place).toList().map { elimination.seeds.indexOf(it) + 1 }

    @Test
    fun `with a pool bout not recorded the elimination cannot start`() {
        val scoreboard = tournament(8, left = setOf(1 to 2))

        assertFalse(scoreboard.tournament!!.poolsRecorded)
        scoreboard.startElimination(4)
        assertNull(scoreboard.tournament!!.elimination)

        scoreboard.fencePool(1, 2)
        assertTrue(scoreboard.tournament!!.poolsRecorded)
    }

    @Test
    fun `Fencers going on offers 4 for 6 or 7 fencers, 4 and 8 for 8 to 15, and 4, 8 and 16 for 16`() {
        mapOf(6 to listOf(4), 7 to listOf(4), 8 to listOf(4, 8), 15 to listOf(4, 8), 16 to listOf(4, 8, 16)).forEach { (count, choices) ->
            assertEquals(choices, tournament(count).tournament!!.goingOnChoices, "$count fencers")
        }
        val seven = tournament(7)
        seven.startElimination(8)
        assertNull(seven.tournament!!.elimination)
    }

    @Test
    fun `the top of the ranking go on as seeds in its order, and the pools no longer open or record`() {
        val scoreboard = tournament(10)
        val ranking = scoreboard.tournament!!.ranking.map { it.row.name }
        scoreboard.openPoolBout(0, 0)
        scoreboard.award(Fencer.BLUE, 3)

        scoreboard.startElimination(8)

        assertEquals(ranking.take(8), scoreboard.elimination.seeds)
        assertFalse(scoreboard.canRecordScore)
        val scores = scoreboard.tournament!!.pools.map { it.scores }
        scoreboard.recordScore()
        scoreboard.openPoolBout(1, 0)
        scoreboard.withdraw(ranking[9])
        assertEquals(scores, scoreboard.tournament!!.pools.map { it.scores })
        assertEquals(emptySet(), scoreboard.tournament!!.pools.flatMap { it.withdrawn }.toSet())
        assertEquals(3, scoreboard.bout.score(Fencer.BLUE))
    }

    @Test
    fun `the first round pairs the seeds 1–4 and 2–3 for 4, and the winners meet in the final`() {
        val scoreboard = tournament(6)
        scoreboard.startElimination(4)

        assertEquals(listOf("Semifinals", "Bronze match", "Final"), scoreboard.elimination.rounds.map { it.heading })
        assertEquals(listOf(listOf(1, 4), listOf(2, 3)), listOf(0, 1).map { scoreboard.seeds(it) })
        scoreboard.fence(0, 0, 1)
        scoreboard.fence(1, 1, 0)
        assertEquals(scoreboard.seed(2) to scoreboard.seed(4), scoreboard.pair(3))
        assertEquals(scoreboard.seed(1) to scoreboard.seed(3), scoreboard.pair(2))
    }

    @Test
    fun `the first round pairs 1–8, 4–5, 3–6, 2–7 for 8, and the winners of neighbouring bouts meet next`() {
        val scoreboard = tournament(8)
        scoreboard.startElimination(8)

        assertEquals(listOf("Quarterfinals", "Semifinals", "Bronze match", "Final"), scoreboard.elimination.rounds.map { it.heading })
        assertEquals(listOf(listOf(1, 8), listOf(4, 5), listOf(3, 6), listOf(2, 7)), (0..3).map { scoreboard.seeds(it) })
        (0..3).forEach { scoreboard.fence(it, 1, 0) }
        assertEquals(listOf(listOf(1, 4), listOf(2, 3)), listOf(4, 5).map { scoreboard.seeds(it) })
    }

    @Test
    fun `the first round of 16 pairs the seeds in the usual order, and its winners meet as the seeds of 8 do`() {
        val scoreboard = tournament(16)
        scoreboard.startElimination(16)

        assertEquals(listOf("Last 16", "Quarterfinals", "Semifinals", "Bronze match", "Final"), scoreboard.elimination.rounds.map { it.heading })
        assertEquals(
            listOf(listOf(1, 16), listOf(8, 9), listOf(5, 12), listOf(4, 13), listOf(3, 14), listOf(6, 11), listOf(7, 10), listOf(2, 15)),
            (0..7).map { scoreboard.seeds(it) },
        )
        (0..7).forEach { scoreboard.fence(it, 1, 0) }
        assertEquals(listOf(listOf(1, 8), listOf(4, 5), listOf(3, 6), listOf(2, 7)), (8..11).map { scoreboard.seeds(it) })
    }

    @Test
    fun `the higher seed is on Red in a later round where the lower seed's bout came first`() {
        val scoreboard = tournament(8)
        scoreboard.startElimination(8)
        // 8 beats 1 in the first bout, 4 beats 5 in the second: 4 is the higher seed and on Red.
        scoreboard.fence(0, 0, 2)
        assertEquals(scoreboard.seed(8) to null, scoreboard.pair(4))
        scoreboard.fence(1, 3, 1)

        assertEquals(scoreboard.seed(4) to scoreboard.seed(8), scoreboard.pair(4))
    }

    @Test
    fun `the higher seed is on Red in the bronze match and the final`() {
        val scoreboard = tournament(6)
        scoreboard.startElimination(4)
        // 4 beats 1, 3 beats 2.
        scoreboard.fence(0, 0, 1)
        scoreboard.fence(1, 0, 1)

        assertEquals(scoreboard.seed(1) to scoreboard.seed(2), scoreboard.pair(2))
        assertEquals(scoreboard.seed(3) to scoreboard.seed(4), scoreboard.pair(3))
    }

    @Test
    fun `a bout with a fencer not yet known does not open`() {
        val scoreboard = tournament(6)
        scoreboard.startElimination(4)
        scoreboard.fence(0, 1, 0)

        assertFalse(scoreboard.elimination.opens(3))
        val names = scoreboard.bout.names
        scoreboard.openEliminationBout(3)
        assertEquals(0, scoreboard.elimination.onScoreboard)
        assertEquals(names, scoreboard.bout.names)
    }

    @Test
    fun `an elimination bout opens with its names and Record score stores its score`() {
        val scoreboard = tournament(6)
        scoreboard.startElimination(4)
        scoreboard.openEliminationBout(1)
        assertEquals(mapOf(Fencer.RED to scoreboard.seed(2), Fencer.BLUE to scoreboard.seed(3)), scoreboard.bout.names)
        assertFalse(scoreboard.canRecordScore)

        scoreboard.award(Fencer.RED, 2)
        scoreboard.award(Fencer.BLUE, 5)
        assertTrue(scoreboard.canRecordScore)
        scoreboard.recordScore()

        assertEquals(mapOf(1 to mapOf(Fencer.RED to 2, Fencer.BLUE to 5)), scoreboard.elimination.scores)
        assertEquals(null to scoreboard.seed(3), scoreboard.pair(3))
    }

    @Test
    fun `on equal scores Record score is unavailable and the bout needs a winner, until a point and after undo again`() {
        val scoreboard = tournament(6)
        scoreboard.startElimination(4)
        scoreboard.openEliminationBout(0)
        scoreboard.award(Fencer.RED, 2)
        scoreboard.award(Fencer.BLUE, 2)

        assertFalse(scoreboard.canRecordScore)
        assertTrue(scoreboard.needsWinner)
        scoreboard.recordScore()
        assertEquals(emptyMap(), scoreboard.elimination.scores)

        scoreboard.award(Fencer.BLUE, 1)
        assertTrue(scoreboard.canRecordScore)
        assertFalse(scoreboard.needsWinner)

        scoreboard.handle(RefereeAction.Undo)
        assertTrue(scoreboard.needsWinner)
    }

    @Test
    fun `a bout ended at the double limit cannot be recorded, and opened again it starts as a new bout`() {
        val scoreboard = tournament(6) {
            handle(RefereeAction.SaveRuleset(threeDoubles))
            handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(ruleset = threeDoubles, doublesOn = true, simpleModeOn = false)))
        }
        scoreboard.startElimination(4)
        scoreboard.openEliminationBout(0)
        scoreboard.award(Fencer.RED, 3)
        repeat(3) { scoreboard.handle(RefereeAction.RecordDouble) }
        assertTrue(scoreboard.bout.reachedDoubleLimit)

        assertFalse(scoreboard.canRecordScore)
        assertTrue(scoreboard.needsWinner)

        scoreboard.openEliminationBout(0)
        assertEquals(0, scoreboard.bout.doubles)
        assertEquals(0, scoreboard.bout.score(Fencer.RED))
        assertFalse(scoreboard.needsWinner)
    }

    @Test
    fun `a semifinal recorded again before the final changes who goes on, and once the final is recorded it no longer opens`() {
        val scoreboard = tournament(6)
        scoreboard.startElimination(4)
        scoreboard.fence(0, 1, 0)
        scoreboard.fence(1, 1, 0)
        assertEquals(scoreboard.seed(1) to scoreboard.seed(2), scoreboard.pair(3))

        assertTrue(scoreboard.elimination.opens(0))
        scoreboard.fence(0, 0, 1)
        assertEquals(scoreboard.seed(2) to scoreboard.seed(4), scoreboard.pair(3))

        scoreboard.fence(3, 1, 0)
        assertFalse(scoreboard.elimination.opens(0))
        assertFalse(scoreboard.elimination.opens(1))
        scoreboard.openEliminationBout(0)
        assertEquals(3, scoreboard.elimination.onScoreboard)
        assertTrue(scoreboard.elimination.opens(3))
    }

    @Test
    fun `a semifinal no longer opens once the bronze match is recorded`() {
        val scoreboard = tournament(6)
        scoreboard.startElimination(4)
        scoreboard.fence(0, 1, 0)
        scoreboard.fence(1, 1, 0)
        assertTrue(scoreboard.elimination.opens(1))

        scoreboard.fence(2, 1, 0)

        assertFalse(scoreboard.elimination.opens(0))
        assertFalse(scoreboard.elimination.opens(1))
    }

    @Test
    fun `a quarterfinal recorded again before its semifinal changes who goes on, and not after`() {
        val scoreboard = tournament(8)
        scoreboard.startElimination(8)
        (0..3).forEach { scoreboard.fence(it, 1, 0) }
        scoreboard.fence(0, 0, 1)
        assertEquals(scoreboard.seed(4) to scoreboard.seed(8), scoreboard.pair(4))

        scoreboard.fence(4, 1, 0)

        assertFalse(scoreboard.elimination.opens(0))
        assertFalse(scoreboard.elimination.opens(1))
        assertTrue(scoreboard.elimination.opens(2))
    }

    @Test
    fun `once the final and the bronze match are recorded the placings are their winners and losers, then the rest by the ranking`() {
        val scoreboard = tournament(8)
        val ranking = scoreboard.tournament!!.ranking.map { it.row.name }
        scoreboard.startElimination(4)
        // 4 beats 1, 2 beats 3; in the final 2 beats 4, in the bronze match 3 beats 1.
        scoreboard.fence(0, 0, 1)
        scoreboard.fence(1, 1, 0)
        scoreboard.fence(3, 1, 0)
        assertNull(scoreboard.tournament!!.placings)
        scoreboard.fence(2, 0, 1)

        val top = listOf(2, 4, 3, 1).map { scoreboard.seed(it) }
        assertEquals(top + ranking.drop(4), scoreboard.tournament!!.placings!!.map { it.name })
        assertEquals(ranking.take(4).toSet(), top.toSet())
    }

    @Test
    fun `after places 1 to 4 the placings put the fencers out in a later round first, each round in seed order`() {
        val scoreboard = tournament(16)
        scoreboard.startElimination(16)
        // 16 beats 1 in the Last 16; every other bout is won on Red, by the higher seed.
        scoreboard.fence(0, 0, 1)
        (1..15).forEach { scoreboard.fence(it, 1, 0) }

        val quarterfinals = listOf(5, 6, 7, 16)
        val last16 = listOf(1, 9, 10, 11, 12, 13, 14, 15)
        assertEquals((listOf(2, 4, 3, 8) + quarterfinals + last16).map { scoreboard.seed(it) }, scoreboard.tournament!!.placings!!.map { it.name })
    }

    @Test
    fun `a withdrawn fencer ranked above a seed is placed after every fencer of the elimination`() {
        val scoreboard = tournament(10)
        val ranking = scoreboard.tournament!!.ranking.map { it.row.name }
        scoreboard.withdraw(ranking[0])
        scoreboard.startElimination(8)
        // Every bout won on Red, by the higher seed, so the fencers of the elimination are placed in seed order.
        (0..7).forEach { scoreboard.fence(it, 1, 0) }

        assertEquals(scoreboard.elimination.seeds + ranking[0] + ranking[9], scoreboard.tournament!!.placings!!.map { it.name })
    }

    @Test
    fun `a withdrawn fencer is not seeded nor counted for Fencers going on, and their bouts not counted need no score`() {
        // In a pool of four, a fencer withdrawn before their bouts leaves three of the pool's six bouts not counted.
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}.apply {
            startPool((1..8).map { "Fencer $it" }, pools = 2)
            withdraw("Fencer 1")
            tournament!!.pools.forEachIndexed { pool, it -> it.order.indices.filter(it::counts).forEach { place -> fencePool(pool, place) } }
        }

        assertTrue(scoreboard.tournament!!.poolsRecorded)
        assertEquals(listOf(4), scoreboard.tournament!!.goingOnChoices)
        scoreboard.startElimination(4)
        assertFalse("Fencer 1" in scoreboard.elimination.seeds)
        assertEquals(4, scoreboard.elimination.seeds.size)
    }

    @Test
    fun `New bout with an elimination bout on the scoreboard leaves the elimination as it was, and End tournament clears it`() {
        val scoreboard = tournament(6)
        scoreboard.startElimination(4)
        scoreboard.fence(0, 1, 0)
        scoreboard.openEliminationBout(1)
        scoreboard.award(Fencer.RED, 1)

        scoreboard.handle(RefereeAction.NewBout)

        assertNull(scoreboard.elimination.onScoreboard)
        assertEquals(setOf(0), scoreboard.elimination.scores.keys)
        assertFalse(scoreboard.canRecordScore)
        scoreboard.endPool()
        assertNull(scoreboard.tournament)
    }

    @Test
    fun `no elimination starts without a tournament, nor twice, and none opens before it starts`() {
        val pool = Scoreboard(InMemoryBoutStore()) {}.apply { startPool(listOf("Anna", "Bertil", "Cecilia")) }
        pool.startElimination(4)
        assertNull(pool.tournament)

        val scoreboard = tournament(8)
        val names = scoreboard.bout.names
        scoreboard.openEliminationBout(0)
        assertEquals(names, scoreboard.bout.names)
        scoreboard.startElimination(4)
        scoreboard.fence(0, 1, 0)

        scoreboard.startElimination(8)

        assertEquals(4, scoreboard.elimination.seeds.size)
        assertEquals(setOf(0), scoreboard.elimination.scores.keys)
    }

    @Test
    fun `a withdrawn fencer cannot be returned once the elimination has started`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}.apply {
            startPool((1..8).map { "Fencer $it" }, pools = 2)
            withdraw("Fencer 1")
            tournament!!.pools.forEachIndexed { pool, it -> it.order.indices.filter(it::counts).forEach { place -> fencePool(pool, place) } }
            startElimination(4)
        }

        scoreboard.returnToPool("Fencer 1")

        assertEquals(setOf("Fencer 1"), scoreboard.tournament!!.pools.flatMap { it.withdrawn }.toSet())
    }

    @Test
    fun `there are no placings before the elimination starts, nor before the final is recorded`() {
        val scoreboard = tournament(6)
        assertNull(scoreboard.tournament!!.placings)

        scoreboard.startElimination(4)
        scoreboard.fence(0, 1, 0)
        scoreboard.fence(1, 1, 0)
        scoreboard.fence(2, 1, 0)

        assertNull(scoreboard.tournament!!.placings)
    }

    @Test
    fun `each name shows with its seed, a fencer not yet known as a dash, and a bout not yet decided by its round`() {
        val scoreboard = tournament(6)
        scoreboard.startElimination(4)
        scoreboard.fence(0, 5, 3)
        val elimination = scoreboard.elimination

        assertEquals("${scoreboard.seed(1)} (1)", elimination.seededText(scoreboard.seed(1), 0))
        assertEquals("–", elimination.seededText(null, 3))
        assertEquals("${scoreboard.seed(1)} against ${scoreboard.seed(4)}", elimination.pairText(0))
        assertEquals("Final, not yet decided", elimination.pairText(3))
        assertEquals("Bronze match, not yet decided", elimination.pairText(2))
        assertEquals("5–3", elimination.recordedText(0))
        assertNull(elimination.recordedText(1))
    }

    @Test
    fun `a fencer's name cannot be changed while an elimination bout is on the scoreboard`() {
        val scoreboard = tournament(6)
        scoreboard.startElimination(4)
        scoreboard.openEliminationBout(0)
        val names = scoreboard.bout.names

        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Someone"))

        assertEquals(names, scoreboard.bout.names)
    }

    @Test
    fun `an elimination with recorded bouts comes back unchanged at the next launch, and with the final and the bronze match the same placings`() {
        val store = InMemoryBoutStore()
        val scoreboard = tournament(8, store = store)
        scoreboard.startElimination(4)
        scoreboard.fence(0, 3, 1)
        scoreboard.fence(1, 0, 2)
        scoreboard.handle(RefereeAction.NewBout)
        val elimination = scoreboard.elimination

        val nextLaunch = Scoreboard(store) {}

        assertEquals(elimination, nextLaunch.elimination)
        nextLaunch.fence(2, 1, 0)
        nextLaunch.fence(3, 0, 1)
        val placings = nextLaunch.tournament!!.placings!!
        assertEquals(8, placings.size)
        assertEquals(placings, Scoreboard(store) {}.tournament!!.placings)
    }

    @Test
    fun `an elimination bout on the scoreboard is still that bout at the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = tournament(6, store = store)
        scoreboard.startElimination(4)
        scoreboard.openEliminationBout(1)
        scoreboard.award(Fencer.BLUE, 2)
        val names = scoreboard.bout.names

        val nextLaunch = Scoreboard(store) {}
        nextLaunch.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
        nextLaunch.recordScore()

        assertEquals(names, nextLaunch.bout.names)
        assertEquals(1, nextLaunch.elimination.onScoreboard)
        assertEquals(mapOf(1 to mapOf(Fencer.RED to 0, Fencer.BLUE to 2)), nextLaunch.elimination.scores)
    }

    @Test
    fun `a stored elimination that cannot be read makes no tournament`() {
        val store = InMemoryBoutStore()
        val scoreboard = tournament(6, store = store)
        scoreboard.startElimination(4)
        scoreboard.fence(0, 3, 1)
        val (first, second) = scoreboard.elimination.seeds
        val stored = store.pool!!.removeSuffix("\nrole referee")
        assertTrue(stored.endsWith("\nelimination\n0\nseed $first\nseed $second\nseed ${scoreboard.seed(3)}\nseed ${scoreboard.seed(4)}\nscore 0 3 1"))

        listOf(
            stored.replace("\nseed $second", ""),
            stored.replace("seed $second", "seed $first"),
            stored.replace("seed $second", "seed Nobody"),
            stored.replace("\nscore 0 3 1", "\nscore 0 3 1 lost"),
            stored.replace("\nscore 0 3 1", "\nscores 0 3 1"),
            stored.replace("\nscore 0 3 1", "\nscore 9 3 1"),
            stored.replace("\nscore 0 3 1", "\nscore -1 3 1"),
            stored.replace("\nelimination\n0\n", "\nelimination\n9\n"),
            stored.replace("\nscore 0 3 1", "\nscore 0 3 3"),
            "$stored\nscore 3 1 0",
        ).forEach { unreadable ->
            assertNull(Scoreboard(InMemoryBoutStore(store.text, store.results, unreadable)) {}.tournament, unreadable)
        }
    }

    @Test
    fun `an elimination bout whose pair another tab changed by recording the bout before it again is a plain bout`() {
        val store = InMemoryBoutStore()
        val one = tournament(6, store = store)
        one.startElimination(4)
        one.fence(0, 1, 0)
        one.fence(1, 1, 0)
        one.openEliminationBout(3)
        one.award(Fencer.RED, 1)

        Scoreboard(store) {}.fence(0, 0, 1)

        assertNull(one.elimination.onScoreboard)
        assertFalse(one.canRecordScore)
        assertFalse(one.namesFixed)
    }

    @Test
    fun `an elimination bout whose next round another tab recorded is a plain bout and records nothing`() {
        val store = InMemoryBoutStore()
        val one = tournament(6, store = store)
        one.startElimination(4)
        one.fence(0, 1, 0)
        val other = Scoreboard(store) {}
        other.fence(1, 1, 0)
        other.fence(3, 1, 0)

        one.award(Fencer.BLUE, 2)
        one.recordScore()

        assertNull(one.elimination.onScoreboard)
        assertFalse(one.canRecordScore)
        assertEquals(mapOf(Fencer.RED to 1, Fencer.BLUE to 0), one.elimination.scores[0])
    }

    @Test
    fun `New bout in one tab leaves another tab's elimination bout marked for its next launch`() {
        val store = InMemoryBoutStore()
        val one = tournament(6, store = store)
        one.startElimination(4)
        one.openEliminationBout(1)
        val names = one.bout.names

        // Another tab, on a plain bout of its own, shares only the stored tournament.
        val other = Scoreboard(object : BoutStore by store {
            override fun read(): String? = null
            override fun write(text: String) {}
        }) {}
        other.award(Fencer.RED, 1)
        other.handle(RefereeAction.NewBout)

        val nextLaunch = Scoreboard(store) {}
        assertEquals(names, nextLaunch.bout.names)
        assertEquals(1, nextLaunch.elimination.onScoreboard)
    }

    @Test
    fun `two tabs share the elimination, each records its own bout, and Start elimination shows the one another tab started`() {
        val store = InMemoryBoutStore()
        val one = tournament(8, store = store)
        val other = Scoreboard(store) {}
        one.startElimination(4)
        other.startElimination(8)
        assertEquals(4, other.elimination.seeds.size)

        one.openEliminationBout(0)
        other.openEliminationBout(1)
        one.award(Fencer.RED, 1)
        other.award(Fencer.BLUE, 2)
        one.recordScore()
        other.recordScore()

        val scores = mapOf(0 to mapOf(Fencer.RED to 1, Fencer.BLUE to 0), 1 to mapOf(Fencer.RED to 0, Fencer.BLUE to 2))
        assertEquals(scores, one.elimination.scores)
        assertEquals(scores, other.elimination.scores)
    }
}
