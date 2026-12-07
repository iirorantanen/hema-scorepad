package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

class PoolTest {
    private val names = listOf("Anna", "Bertil", "Cecilia", "David", "Eva")
    private fun scoreboard() = Scoreboard(InMemoryBoutStore()) {}
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    /** The places in the bout order where a fencer fences two bouts in a row. */
    private fun backToBack(order: List<Map<Fencer, String>>) = order.zipWithNext().count { (a, b) -> a.values.any { it in b.values } }

    @Test
    fun `for each size the bout order holds each pair once, with no fencer twice in a row from 5 fencers and two such places for 4`() {
        (FEWEST_IN_POOL..MOST_IN_POOL).forEach { size ->
            val scoreboard = scoreboard()
            val entered = (1..size).map { "Fencer $it" }
            scoreboard.startPool(entered)
            val order = assertNotNull(scoreboard.pool).order

            val pairs = order.map { it.values.toSet() }
            assertEquals(size * (size - 1) / 2, pairs.toSet().size, "pairs of $size")
            assertEquals(pairs.size, pairs.toSet().size, "a pair twice among $size")
            assertEquals(entered.toSet(), pairs.flatten().toSet())
            when (size) {
                3 -> assertEquals(2, backToBack(order))
                4 -> assertEquals(2, backToBack(order))
                else -> assertEquals(0, backToBack(order), "fencers in a row among $size")
            }
        }
    }

    @Test
    fun `a pool of 4 starts with the order referees know, the first named on Red`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(4))

        assertEquals(
            listOf("Anna" to "David", "Bertil" to "Cecilia", "Anna" to "Cecilia", "Bertil" to "David", "Cecilia" to "David", "Anna" to "Bertil"),
            scoreboard.pool!!.order.map { it.getValue(Fencer.RED) to it.getValue(Fencer.BLUE) },
        )
    }

    @Test
    fun `a pool cannot start with fewer than 3 or more than 8 names, an empty name, or two names alike`() {
        assertEquals("Enter at least 3 names", poolNamesProblem(names.take(2)))
        assertEquals("At most 8 names", poolNamesProblem((1..9).map { "Fencer $it" }))
        assertEquals("Fill in every name", poolNamesProblem(listOf("Anna", "  ", "Cecilia")))
        assertEquals("Two names are alike", poolNamesProblem(listOf("Anna", "Bertil", " anna ")))
        assertNull(poolNamesProblem(names.take(3)))

        val scoreboard = scoreboard()
        scoreboard.startPool(listOf("Anna", "Bertil", "Anna"))
        assertNull(scoreboard.pool)
    }

    @Test
    fun `a name in a pool is kept as a fencer's name is`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(listOf("  Anna  ", "B".repeat(30), "Cecilia"))

        assertEquals(listOf("Anna", "B".repeat(LONGEST_NAME), "Cecilia"), scoreboard.pool!!.names)
    }

    @Test
    fun `opening a bout puts its names on Red and Blue and keeps the replaced bout's result`() {
        val scoreboard = scoreboard()
        scoreboard.award(Fencer.RED, 2)
        scoreboard.startPool(names.take(3))

        val bout = scoreboard.openPoolBout(1)

        val opened = scoreboard.pool!!.order[1]
        assertEquals(opened, bout.names)
        assertEquals(0, bout.score(Fencer.RED))
        assertEquals(listOf(mapOf(Fencer.RED to 2, Fencer.BLUE to 0)), scoreboard.results.map { it.scores })
        assertEquals(1, scoreboard.pool!!.onScoreboard)
    }

    @Test
    fun `a score is recorded once the pool bout has begun, and recording the pair again replaces it`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)
        scoreboard.recordScore()
        assertEquals(emptyMap(), scoreboard.pool!!.scores)

        scoreboard.award(Fencer.RED, 3)
        scoreboard.award(Fencer.BLUE, 1)
        scoreboard.recordScore()
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 3, Fencer.BLUE to 1)), scoreboard.pool!!.scores)

        scoreboard.openPoolBout(2)
        scoreboard.award(Fencer.BLUE, 1)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.BLUE, 4)
        scoreboard.recordScore()
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 0, Fencer.BLUE to 4)), scoreboard.pool!!.scores)
    }

    @Test
    fun `with no pool open, or no pool bout on the scoreboard, opening and recording do nothing`() {
        val scoreboard = scoreboard()
        scoreboard.award(Fencer.RED, 1)
        scoreboard.openPoolBout(0)
        scoreboard.recordScore()
        assertEquals(1, scoreboard.bout.score(Fencer.RED))
        assertNull(scoreboard.pool)

        scoreboard.startPool(names.take(3))
        scoreboard.recordScore()
        assertEquals(emptyMap(), scoreboard.pool!!.scores)

        scoreboard.openPoolBout(3)
        assertEquals(1, scoreboard.bout.score(Fencer.RED))
        assertEquals(emptyList(), scoreboard.results)
    }

    @Test
    fun `nothing is recorded once undo leaves the pool bout not begun`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 1)
        scoreboard.handle(RefereeAction.Undo)

        scoreboard.recordScore()

        assertEquals(emptyMap(), scoreboard.pool!!.scores)
    }

    @Test
    fun `the pool table counts recorded bouts only, ordered by wins, then points scored minus received, then points scored, then entry order`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(4))
        // The order of 4: Anna–David, Bertil–Cecilia, Anna–Cecilia, Bertil–David, Cecilia–David, Anna–Bertil.
        fun fence(place: Int, red: Int, blue: Int, record: Boolean = true) {
            scoreboard.openPoolBout(place)
            scoreboard.award(Fencer.RED, red)
            scoreboard.award(Fencer.BLUE, blue)
            scoreboard.handle(RefereeAction.RecordDouble)
            if (record) scoreboard.recordScore()
        }
        fence(0, 5, 2)
        fence(1, 3, 3)
        fence(2, 1, 4)
        fence(3, 2, 2)
        fence(4, 9, 0, record = false)

        assertEquals(
            listOf(
                PoolRow("Cecilia", won = 1, tied = 1, lost = 0, scored = 7, received = 4),
                PoolRow("Anna", won = 1, tied = 0, lost = 1, scored = 6, received = 6),
                PoolRow("Bertil", won = 0, tied = 2, lost = 0, scored = 5, received = 5),
                PoolRow("David", won = 0, tied = 1, lost = 1, scored = 4, received = 7),
            ),
            scoreboard.pool!!.table,
        )
    }

    @Test
    fun `while a pool is open the ruleset, the bout length, the point cap and doubles keep the values of its start, and the device settings change`() {
        val scoreboard = scoreboard()
        val kept = Ruleset("Kept")
        scoreboard.handle(RefereeAction.SaveRuleset(kept))
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2)))
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, doublesOn = true)))
        scoreboard.startPool(names.take(3))

        scoreboard.handle(RefereeAction.ChangeSettings(Settings(flashOn = true, soundOn = true)))
        scoreboard.handle(RefereeAction.SaveRuleset(Ruleset("Mine")))
        scoreboard.handle(RefereeAction.DeleteRuleset(kept))
        scoreboard.handle(RefereeAction.AddSharedRuleset(Ruleset("Shared").sharedText()))
        val bout = scoreboard.openPoolBout(0)

        assertEquals(Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, doublesOn = true, flashOn = true, soundOn = true), bout.settings)
        assertEquals(listOf("Kept", "Shared"), bout.customRulesets.map { it.label })
    }

    @Test
    fun `the names of a pool bout cannot be changed while it is on the scoreboard, and can after New bout`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)

        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
        assertEquals("Anna", scoreboard.bout.names[Fencer.RED])

        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
        assertEquals("Zed", scoreboard.bout.names[Fencer.RED])
    }

    @Test
    fun `New bout during a pool bout starts a plain bout and leaves the pool as it was`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 2)
        scoreboard.recordScore()
        scoreboard.award(Fencer.RED, 1)

        val bout = scoreboard.handle(RefereeAction.NewBout)

        assertEquals(emptyMap(), bout.names)
        assertNull(scoreboard.pool!!.onScoreboard)
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 2, Fencer.BLUE to 0)), scoreboard.pool!!.scores)
        assertEquals(listOf(mapOf(Fencer.RED to 3, Fencer.BLUE to 0)), scoreboard.results.map { it.scores })
    }

    @Test
    fun `ending the pool clears it, unlocks the settings and leaves the bout on the scoreboard`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.BLUE, 1)

        scoreboard.endPool()
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(pointCap = 5)))
        scoreboard.handle(RefereeAction.NameFencer(Fencer.BLUE, "Zed"))

        assertNull(scoreboard.pool)
        assertEquals(1, scoreboard.bout.score(Fencer.BLUE))
        assertEquals(5, scoreboard.bout.nextSettings.pointCap)
        assertEquals("Zed", scoreboard.bout.names[Fencer.BLUE])
    }

    @Test
    fun `one pool at a time`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(3))
        scoreboard.startPool(names.take(4))

        assertEquals(names.take(3), scoreboard.pool!!.names)
    }
}
