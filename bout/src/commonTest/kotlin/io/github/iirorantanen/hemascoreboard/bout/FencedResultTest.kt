package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class FencedResultTest {
    private fun Scoreboard.award(fencer: Fencer, points: Int = 1) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    private val names = listOf("Anna", "Bea", "Cid", "Dan")

    @Test
    fun `a result kept from a single pool's bout names the pool, also kept by Next bout or by opening another pool bout`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(names)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED)
        scoreboard.confirm(Question.NextBout)
        scoreboard.award(Fencer.BLUE)
        scoreboard.openPoolBout(3)
        scoreboard.award(Fencer.RED)
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(listOf("Pool", "Pool", "Pool"), scoreboard.results.map { it.fenced })
    }

    @Test
    fun `a result kept from a tournament's pool bout names that pool`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(names + listOf("Eva", "Fay"), pools = 2)
        scoreboard.openPoolBout(0, pool = 1)
        scoreboard.award(Fencer.RED)
        scoreboard.openPoolBout(0, pool = 0)
        scoreboard.award(Fencer.RED)
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(listOf("Pool A", "Pool B"), scoreboard.results.map { it.fenced })
    }

    @Test
    fun `a result kept from a bout of a shared pool added on another scoreboard names that pool, as its title does`() {
        val starting = Scoreboard(InMemoryBoutStore()) {}
        starting.startPool(names + listOf("Eva", "Fay"), pools = 2)
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.addSharedPool(starting.handOver(1)!!)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED)
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(listOf("Pool B"), scoreboard.results.map { it.fenced })
    }

    @Test
    fun `a pool bout whose fencers were renamed on this scoreboard still names the pool`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(names)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED)
        scoreboard.rename(names, listOf("Ada", "Bo", "Cy", "Di"))
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(listOf("Pool"), scoreboard.results.map { it.fenced })
    }

    @Test
    fun `a result kept from an elimination bout names its round, the bronze match and the final among them`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool((1..10).map { "Fencer $it" }, pools = 2)
        scoreboard.tournament!!.pools.forEachIndexed { pool, it ->
            it.order.indices.forEach { place ->
                scoreboard.openPoolBout(place, pool)
                scoreboard.award(Fencer.RED)
                scoreboard.recordScore()
            }
        }
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.startElimination(8)
        val pools = scoreboard.results.size

        // A tied quarterfinal opened again leaves two results of the same round.
        scoreboard.openEliminationBout(0)
        scoreboard.award(Fencer.RED)
        scoreboard.award(Fencer.BLUE)
        // Opening over the begun bout keeps its result, and Next bout keeps the result of each bout it moves past.
        scoreboard.openEliminationBout(0)
        scoreboard.award(Fencer.RED)
        repeat(7) {
            scoreboard.confirm(Question.NextBout)
            scoreboard.award(Fencer.RED)
        }
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(
            listOf("Final", "Bronze match", "Semifinals", "Semifinals", "Quarterfinals", "Quarterfinals", "Quarterfinals", "Quarterfinals", "Quarterfinals"),
            scoreboard.results.dropLast(pools).map { it.fenced },
        )
    }

    @Test
    fun `a result kept from a plain bout, or one New bout, a withdrawal, End pool or End tournament made plain, names nothing`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.award(Fencer.RED)
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.startPool(names)
        // New bout made it plain: this one is begun after it.
        scoreboard.openPoolBout(0)
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.award(Fencer.RED)
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED)
        scoreboard.withdraw(scoreboard.bout.names.getValue(Fencer.RED))
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.openPoolBout(1)
        scoreboard.award(Fencer.RED)
        scoreboard.endPool()
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.startPool(names + listOf("Eva", "Fay"), pools = 2)
        scoreboard.openPoolBout(0, pool = 1)
        scoreboard.award(Fencer.RED)
        scoreboard.endPool()
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(List(5) { null }, scoreboard.results.map { it.fenced })
        // Each stored as today: seven words.
        assertEquals(List(5) { 7 }, store.results!!.lines().map { it.split('\t').size })
    }

    @Test
    fun `a bout another tab took from the pool or the elimination names nothing`() {
        val store = InMemoryBoutStore()
        val tab = Scoreboard(store) {}
        val otherTab = Scoreboard(store) {}
        tab.startPool(names)
        tab.openPoolBout(0)
        tab.award(Fencer.RED)
        otherTab.rename(names, listOf("Ada", "Bo", "Cy", "Di"))
        tab.handle(RefereeAction.NewBout)
        tab.endPool()

        tab.startPool((1..10).map { "Fencer $it" }, pools = 2)
        tab.tournament!!.pools.forEachIndexed { pool, it ->
            it.order.indices.forEach { place ->
                tab.openPoolBout(place, pool)
                tab.award(Fencer.RED)
                tab.recordScore()
            }
        }
        tab.handle(RefereeAction.NewBout)
        tab.startElimination(8)
        tab.openEliminationBout(0)
        tab.award(Fencer.RED)
        // The other tab records the first semifinal, which the quarterfinal on this tab's scoreboard feeds.
        listOf(0, 1, 4).forEach { place ->
            otherTab.openEliminationBout(place)
            otherTab.award(Fencer.RED)
            otherTab.recordScore()
        }
        val before = tab.results.size
        tab.handle(RefereeAction.NewBout)

        assertEquals(before + 1, tab.results.size)
        assertEquals(null, tab.results.first().fenced)
        assertEquals(null, tab.results.last().fenced)
    }

    @Test
    fun `every round heading Elimination shows is stored as a code and reads back`() {
        val headings = Elimination((1..16).map { "Fencer $it" }, Ruleset.POINTS_ONLY, emptyMap()).rounds.map { it.heading }
        val kept = headings.map { Result(emptyMap(), mapOf(Fencer.RED to 1, Fencer.BLUE to 0), null, "Points only", Instant.fromEpochMilliseconds(1), fenced = it) }

        assertEquals(listOf("Last 16", "Quarterfinals", "Semifinals", "Bronze match", "Final"), headings)
        assertEquals(kept, resultsFromText(kept.toText()))
    }

    @Test
    fun `where a bout was fenced is stored as one fenced word at the end of the line, after hitpoints and warnings`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.startPool(names + listOf("Eva", "Fay"), pools = 2)
        scoreboard.openPoolBout(0, pool = 1)
        scoreboard.award(Fencer.RED)
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.endPool()
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(simpleModeOn = false, ruleset = Ruleset("Health", listOf(3, 2), hitPoints = true), warningsOn = true)))
        scoreboard.startPool(names)
        scoreboard.openPoolBout(0)
        scoreboard.handle(RefereeAction.RecordWarning(Fencer.BLUE))
        scoreboard.handle(RefereeAction.NewBout)

        val lines = store.results!!.lines()
        assertEquals(listOf("hitpoints", "warnings:0,1", "fenced:pool"), lines[0].split('\t').drop(7))
        assertEquals(listOf("fenced:pool-B"), lines[1].split('\t').drop(7))
        assertEquals(scoreboard.results, Scoreboard(InMemoryBoutStore(results = store.results)) {}.results)
    }

    @Test
    fun `each fenced code reads as the words Results shows, and one it cannot read names nothing while the result is still read`() {
        val codes = listOf("pool", "pool-A", "pool-D", "last-16", "quarterfinals", "semifinals", "bronze-match", "final", "Semifinals", "pool-E", "")
        val results = Scoreboard(InMemoryBoutStore(results = codes.joinToString("\n") { "1\t2\t1\t-\tPoints only\tAnna\tBea\tfenced:$it" })) {}.results

        assertEquals(
            listOf("Pool", "Pool A", "Pool D", "Last 16", "Quarterfinals", "Semifinals", "Bronze match", "Final", null, null, null),
            results.map { it.fenced },
        )
    }

    @Test
    fun `a result list saved by v1_8, and lines with hitpoints and warnings and no fenced word, read back naming nothing`() {
        // The first line as v1.8 wrote it; v1.8 wrote neither hitpoints nor warnings, which the later lines hold.
        val text = "1796631577596\t2\t1\t3\tPoints only\tAnna\tBea\n1796631577596\t10\t7\t-\tHealth\t\t\thitpoints\twarnings:1,0\n1796631577596\t1\t0\t-\tPoints only\t\t\twarnings:0,0"
        val results = Scoreboard(InMemoryBoutStore(results = text)) {}.results

        assertEquals(listOf(null, null, null), results.map { it.fenced })
        assertEquals(listOf(2, 10, 1), results.map { it.scores[Fencer.RED] })
        assertEquals(listOf(false, true, false), results.map { it.hitPoints })
    }
}
