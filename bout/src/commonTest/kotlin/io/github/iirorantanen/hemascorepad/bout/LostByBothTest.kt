package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val threeDoubles = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)

class LostByBothTest {
    private val names = listOf("Anna", "Bertil", "Cecilia")

    /** A scoreboard with a pool of [names] open under [ruleset], with the doubles switch on, and the pool's first bout, Anna–Bertil, on it. */
    private fun pool(ruleset: Ruleset = threeDoubles, store: InMemoryBoutStore = InMemoryBoutStore()) = Scoreboard(store) {}.apply {
        if (ruleset !in Ruleset.builtIn.values) handle(RefereeAction.SaveRuleset(ruleset))
        handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(ruleset = ruleset, doublesOn = true, simpleModeOn = false)))
        startPool(names)
        openPoolBout(0)
    }

    private fun Scoreboard.award(red: Int, blue: Int) {
        repeat(red) { handle(RefereeAction.AwardPoint(Fencer.RED)) }
        repeat(blue) { handle(RefereeAction.AwardPoint(Fencer.BLUE)) }
    }

    private fun Scoreboard.doubles(times: Int) = repeat(times) { handle(RefereeAction.RecordDouble) }

    private fun Scoreboard.row(name: String) = pool!!.table.first { it.name == name }

    @Test
    fun `a bout recorded at 4–2 after the third double is lost by both, its points still in + and −`() {
        val scoreboard = pool()
        scoreboard.award(4, 2)
        scoreboard.doubles(3)
        assertTrue(scoreboard.bout.reachedDoubleLimit)

        scoreboard.recordScore()

        assertEquals(PoolRow("Anna", won = 0, tied = 0, lost = 1, scored = 4, received = 2), scoreboard.row("Anna"))
        assertEquals(PoolRow("Bertil", won = 0, tied = 0, lost = 1, scored = 2, received = 4), scoreboard.row("Bertil"))
        assertEquals(setOf(0), scoreboard.pool!!.lostByBoth)
    }

    @Test
    fun `a bout recorded at 0–0 after the third double is lost by both and tied by neither`() {
        val scoreboard = pool()
        scoreboard.doubles(3)

        scoreboard.recordScore()

        assertEquals(PoolRow("Anna", won = 0, tied = 0, lost = 1, scored = 0, received = 0), scoreboard.row("Anna"))
        assertEquals(PoolRow("Bertil", won = 0, tied = 0, lost = 1, scored = 0, received = 0), scoreboard.row("Bertil"))
    }

    @Test
    fun `recorded at the double limit, undone below it, scored on and recorded again, the bout counts by its new score`() {
        val scoreboard = pool()
        scoreboard.award(1, 0)
        scoreboard.doubles(3)
        scoreboard.recordScore()

        scoreboard.handle(RefereeAction.Undo)
        assertFalse(scoreboard.bout.reachedDoubleLimit)
        scoreboard.award(1, 0)
        scoreboard.recordScore()

        assertEquals(emptySet(), scoreboard.pool!!.lostByBoth)
        assertEquals(PoolRow("Anna", won = 1, tied = 0, lost = 0, scored = 2, received = 0), scoreboard.row("Anna"))
        assertEquals(PoolRow("Bertil", won = 0, tied = 0, lost = 1, scored = 0, received = 2), scoreboard.row("Bertil"))
    }

    @Test
    fun `recorded by its score, then taken on to the double limit and recorded again, the bout is lost by both`() {
        val scoreboard = pool()
        scoreboard.award(2, 1)
        scoreboard.recordScore()
        assertEquals(1, scoreboard.row("Anna").won)

        scoreboard.doubles(3)
        scoreboard.recordScore()

        assertEquals(listOf(0, 0), names.take(2).map { scoreboard.row(it).won })
        assertEquals(listOf(1, 1), names.take(2).map { scoreboard.row(it).lost })
    }

    @Test
    fun `a double that reaches the double limit and the point cap at once is lost by both, as is a bout with a deduction after the limit`() {
        val scoreboard = pool(threeDoubles.copy(doublePoints = 2, pointCap = 7))
        scoreboard.award(0, 1)
        scoreboard.doubles(3)
        assertEquals(listOf(6, 7), Fencer.entries.map { scoreboard.bout.score(it) })
        scoreboard.handle(RefereeAction.DeductPoint(Fencer.RED))

        scoreboard.recordScore()

        assertEquals(setOf(0), scoreboard.pool!!.lostByBoth)
        assertEquals(listOf(1, 1), names.take(2).map { scoreboard.row(it).lost })
        assertEquals(listOf(0, 0), names.take(2).map { scoreboard.row(it).won })
    }

    @Test
    fun `under hit points a bout ended at the double limit is lost by both, whatever the hit points left`() {
        val scoreboard = pool(Ruleset("Health", hits = listOf(3, 2), hitPoints = true, doubleLimitOn = true))
        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        scoreboard.handle(RefereeAction.ConfirmExchange)
        scoreboard.doubles(3)

        scoreboard.recordScore()

        assertEquals(mapOf(0 to mapOf(Fencer.RED to 10, Fencer.BLUE to 7)), scoreboard.pool!!.scores)
        assertEquals(listOf(0, 0), names.take(2).map { scoreboard.row(it).won })
        assertEquals(listOf(1, 1), names.take(2).map { scoreboard.row(it).lost })
    }

    @Test
    fun `pools under Points only, Nordic 3–2 and a custom ruleset with the double limit off count by the score`() {
        listOf(Ruleset.POINTS_ONLY, Ruleset.NORDIC_3_2, threeDoubles.copy(label = "Off", doubleLimitOn = false)).forEach { ruleset ->
            val scoreboard = pool(ruleset)
            if (ruleset.hits.isEmpty()) {
                scoreboard.award(1, 0)
            } else {
                scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))
                scoreboard.handle(RefereeAction.ConfirmExchange)
            }
            scoreboard.doubles(3)

            scoreboard.recordScore()

            assertEquals(emptySet(), scoreboard.pool!!.lostByBoth, ruleset.label)
            assertEquals(1, scoreboard.row("Anna").won, ruleset.label)
            assertEquals(1, scoreboard.row("Bertil").lost, ruleset.label)
        }
    }

    @Test
    fun `a pool with a bout lost by both comes back the same at the next launch, and only that bout's score line gains a word`() {
        val store = InMemoryBoutStore()
        val scoreboard = pool(store = store)
        scoreboard.award(4, 2)
        scoreboard.doubles(3)
        scoreboard.recordScore()
        scoreboard.openPoolBout(1)
        scoreboard.award(3, 1)
        scoreboard.recordScore()
        val pool = scoreboard.pool!!

        val nextLaunch = Scoreboard(store) {}

        assertEquals(pool, nextLaunch.pool)
        assertEquals(pool.table, nextLaunch.pool!!.table)
        assertEquals(listOf("score 0 4 2 lost", "score 1 3 1"), store.pool!!.lines().filter { it.startsWith("score ") })
    }

    @Test
    fun `stored pool text with no bout lost by both reads as before, and a score line with another fifth word is no pool`() {
        val store = InMemoryBoutStore()
        val scoreboard = pool(store = store)
        scoreboard.award(2, 1)
        scoreboard.recordScore()
        val stored = store.pool!!.removeSuffix("\nrole referee")
        assertTrue(stored.endsWith("\nscore 0 2 1"))

        val read = Scoreboard(InMemoryBoutStore(store.text, store.results, stored)) {}.pool!!
        assertEquals(emptySet(), read.lostByBoth)
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 2, Fencer.BLUE to 1)), read.scores)

        assertEquals(null, Scoreboard(InMemoryBoutStore(store.text, store.results, "$stored won")) {}.pool)

        // A place on two lines reads as its last line, lost by both included.
        val twice = Scoreboard(InMemoryBoutStore(store.text, store.results, "$stored lost\nscore 0 2 1")) {}.pool!!
        assertEquals(emptySet(), twice.lostByBoth)
    }
}
