package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DoublesInTableOrderTest {
    private val names = listOf("Anna", "Bertil", "Cecilia")

    // No table points for anything, so the keys alone order the table.
    private val fewestDoubles = TableOrder("Doubles", win = 0, thenBy = listOf(TableKey.FEWEST_DOUBLES, TableKey.NOTHING, TableKey.NOTHING))

    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    // A scoreboard whose next bouts are fenced under [ruleset] with the doubles switch as [doublesOn] and simple mode as
    // [simpleModeOn], with [order] chosen.
    private fun scoreboard(
        order: TableOrder = fewestDoubles,
        doublesOn: Boolean = true,
        simpleModeOn: Boolean = false,
        ruleset: Ruleset = Ruleset.POINTS_ONLY,
        store: InMemoryBoutStore = InMemoryBoutStore(),
    ) = Scoreboard(store) {}.apply {
        if (ruleset != Ruleset.POINTS_ONLY) handle(RefereeAction.SaveRuleset(ruleset))
        handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(ruleset = ruleset, doublesOn = doublesOn, simpleModeOn = simpleModeOn)))
        if (order != TableOrder.WINS) saveTableOrder(order)
    }

    // Fences the bout of [red] and [blue] in the open pool to their scores, with [doubles] doubles, and records it.
    private fun Scoreboard.fence(red: String, blue: String, doubles: Int, redScore: Int = 1, blueScore: Int = 0) {
        val order = pool!!.order
        val place = order.indices.single { order[it].values.toSet() == setOf(red, blue) }
        openPoolBout(place)
        val first = order[place].getValue(Fencer.RED) == red
        award(Fencer.RED, if (first) redScore else blueScore)
        award(Fencer.BLUE, if (first) blueScore else redScore)
        repeat(doubles) { handle(RefereeAction.RecordDouble) }
        recordScore()
    }

    private fun Pool.row(name: String) = table.single { it.name == name }

    // The D of [name]'s row, the last of its counts.
    private fun Pool.d(name: String) = countTexts(row(name)).last()

    @Test
    fun `a bout's doubles count for both its fencers, summed over their bouts, and the fewest go first`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names)
        scoreboard.fence("Anna", "Bertil", doubles = 2)
        scoreboard.fence("Bertil", "Cecilia", doubles = 1)
        scoreboard.fence("Anna", "Cecilia", doubles = 0)
        val pool = scoreboard.pool!!
        // Anna 2, Bertil 3, Cecilia 1; one win each, so without the key the order entered stands.
        assertEquals(listOf("Cecilia", "Anna", "Bertil"), pool.table.map { it.name })
        assertEquals(listOf("1", "2", "3"), pool.table.map { pool.countTexts(it).last() })
        assertEquals(listOf(1, 2, 3), pool.table.map { it.doubles })

        val nothing = scoreboard(TableOrder("Nothing", win = 0, thenBy = List(3) { TableKey.NOTHING }))
        nothing.startPool(names)
        nothing.fence("Anna", "Bertil", doubles = 2)
        nothing.fence("Bertil", "Cecilia", doubles = 1)
        nothing.fence("Anna", "Cecilia", doubles = 0)
        assertEquals(names, nothing.pool!!.table.map { it.name })
    }

    @Test
    fun `the D column shows after the difference under Fewest doubles with the doubles switch on, said as doubles`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names)
        scoreboard.fence("Anna", "Bertil", doubles = 2, redScore = 3, blueScore = 1)
        val pool = scoreboard.pool!!
        assertTrue(pool.countsDoubles)
        // TP, W, T, L, +, −, ±, D.
        assertEquals(listOf("0", "1", "0", "0", "3", "1", "+2", "2"), pool.countTexts(pool.row("Anna")))
        assertEquals(", doubles 2", pool.doublesSaid(pool.row("Anna")))
        assertEquals(", doubles 0", pool.doublesSaid(pool.row("Cecilia")))
    }

    @Test
    fun `under a table order without Fewest doubles the table shows no D column and the pool stores no doubles`() {
        val store = InMemoryBoutStore()
        val scoreboard = scoreboard(TableOrder("Club"), store = store)
        scoreboard.startPool(names)
        scoreboard.fence("Anna", "Bertil", doubles = 2)
        val pool = scoreboard.pool!!
        assertFalse(pool.countsDoubles)
        assertEquals(7, pool.countTexts(pool.row("Anna")).size)
        assertEquals("", pool.doublesSaid(pool.row("Anna")))
        assertEquals("score 0 1 0", store.pool!!.lines().single { it.startsWith("score ") })

        val wins = scoreboard(TableOrder.WINS)
        wins.startPool(names)
        wins.fence("Anna", "Bertil", doubles = 2)
        assertFalse(wins.pool!!.countsDoubles)
        assertEquals(wins.pool!!.table.map { it.countTexts() }, wins.pool!!.table.map { wins.pool!!.countTexts(it) })
    }

    @Test
    fun `a pool started with the doubles switch off or in simple mode counts no doubles and shows no D column`() {
        listOf(scoreboard(doublesOn = false), scoreboard(simpleModeOn = true)).forEach { scoreboard ->
            scoreboard.startPool(names)
            assertNotNull(scoreboard.pool)
            scoreboard.fence("Anna", "Bertil", doubles = 2)
            scoreboard.fence("Bertil", "Cecilia", doubles = 1, redScore = 0, blueScore = 1)
            scoreboard.fence("Anna", "Cecilia", doubles = 0, redScore = 0, blueScore = 1)
            val pool = scoreboard.pool!!
            assertFalse(pool.countsDoubles)
            assertEquals(listOf(0, 0, 0), pool.table.map { it.doubles })
            // Cecilia won twice, Anna once; no table points, so the key orders no row above another.
            assertEquals(names, pool.table.map { it.name })
            assertEquals(7, pool.countTexts(pool.table[0]).size)
            assertFalse(scoreboard.pool!!.toText().contains("doubles:"))
        }
    }

    @Test
    fun `a bout lost by both at the double limit counts its doubles and still counts as lost by both`() {
        val ruleset = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)
        val scoreboard = scoreboard(ruleset = ruleset)
        scoreboard.startPool(names)
        scoreboard.fence("Anna", "Bertil", doubles = 3, redScore = 2, blueScore = 1)
        val pool = scoreboard.pool!!
        assertEquals(setOf(0), pool.lostByBoth)
        assertEquals(listOf(1, 1), listOf("Anna", "Bertil").map { pool.row(it).lost })
        assertEquals(listOf("3", "3", "0"), names.map { pool.d(it) })
    }

    @Test
    fun `a bout recorded again counts the doubles recorded last, and a deleted recorded score counts none`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names)
        scoreboard.fence("Anna", "Bertil", doubles = 2)
        scoreboard.fence("Anna", "Bertil", doubles = 1)
        assertEquals(listOf("1", "1"), listOf("Anna", "Bertil").map { scoreboard.pool!!.d(it) })
        scoreboard.handle(RefereeAction.Undo)
        scoreboard.recordScore()
        assertEquals(listOf("0", "0"), listOf("Anna", "Bertil").map { scoreboard.pool!!.d(it) })

        scoreboard.deleteRecordedScore(0)
        assertEquals(listOf("0", "0"), listOf("Anna", "Bertil").map { scoreboard.pool!!.d(it) })
        assertEquals(emptyMap(), scoreboard.pool!!.doubles)
    }

    @Test
    fun `a bout that does not count after a withdrawal adds no doubles, and the withdrawn fencer has a dash in D and goes last`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David"))
        scoreboard.fence("Anna", "Bertil", doubles = 2)
        scoreboard.fence("Bertil", "Cecilia", doubles = 1)
        scoreboard.withdraw("Anna")
        val pool = scoreboard.pool!!
        assertEquals("Anna", pool.table.last().name)
        assertEquals(List(8) { "–" }, pool.countTexts(pool.table.last()))
        assertEquals("", pool.doublesSaid(pool.table.last()))
        assertEquals("1", pool.d("Bertil"))
    }

    @Test
    fun `a pool handed over and back brings the doubles fenced on the other scoreboard`() {
        val home = scoreboard()
        home.startPool(listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida"), pools = 2)
        // Pool A is Anna, David and Eva; its first bout is Anna against David.
        val other = scoreboard()
        other.addSharedPool(home.handOver(0)!!)
        other.fence("Anna", "David", doubles = 2)
        home.addSharedPool(other.handBack()!!)
        val pool = home.tournament!!.pools[0]
        assertEquals(mapOf(0 to 2), pool.doubles)
        assertEquals(listOf("2", "2", "0"), listOf("Anna", "David", "Eva").map { pool.d(it) })
    }

    @Test
    fun `Record score's question is unchanged by the doubles`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 2)
        scoreboard.handle(RefereeAction.RecordDouble)
        assertEquals("Anna 2 – Bertil 0", scoreboard.text(Question.RecordScore)!!.body)
    }

    @Test
    fun `a recorded bout's score line ends with its doubles after any other word, and the doubles come back at the next launch`() {
        val ruleset = Ruleset("Across", doubleLimit = 3, doubleLimitOn = true, warningLimitAcrossBouts = 5, warningLimitAcrossBoutsOn = true)
        val store = InMemoryBoutStore()
        val scoreboard = scoreboard(ruleset = ruleset, store = store)
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(warningsOn = true)))
        scoreboard.startPool(names)
        scoreboard.openPoolBout(0)
        scoreboard.handle(RefereeAction.RecordWarning(Fencer.BLUE))
        scoreboard.handle(RefereeAction.RecordDouble)
        scoreboard.award(Fencer.RED, 1)
        scoreboard.recordScore()
        scoreboard.fence("Bertil", "Cecilia", doubles = 3)
        val lines = store.pool!!.lines().filter { it.startsWith("score ") }
        assertEquals(listOf("score 0 1 0 warnings:0,1 doubles:1", "score 1 1 0 lost warnings:0,0 doubles:3"), lines)

        val relaunched = Scoreboard(store) {}.pool!!
        assertEquals(listOf("1", "4", "3"), names.map { relaunched.d(it) })
        assertEquals(scoreboard.pool!!.table, relaunched.table)

        // A count below 0, or not a number, is no pool.
        listOf("doubles:-1", "doubles:x").forEach { word ->
            assertNull(Scoreboard(InMemoryBoutStore(pool = store.pool!!.replace("doubles:1", word))) {}.pool, word)
        }
    }

    @Test
    fun `a pool's text written before Fewest doubles reads with no doubles`() {
        // A pool under a custom table order with a bout lost by both, as the build before this change wrote it.
        val text = "180000000000 true 10 true POINTS_ONLY false false false false STANDARD false false false false false\n-\n" +
            "name Anna\nname Bertil\nname Cecilia\nscore 0 2 2 lost\nscore 1 1 0\norder 1 1 0 FEWEST_LOSSES NOTHING NOTHING Club"
        val pool = assertNotNull(Scoreboard(InMemoryBoutStore(pool = text)) {}.pool)
        assertEquals(emptyMap(), pool.doubles)
        assertEquals(listOf("Bertil", "Anna", "Cecilia"), pool.table.map { it.name })
    }
}
