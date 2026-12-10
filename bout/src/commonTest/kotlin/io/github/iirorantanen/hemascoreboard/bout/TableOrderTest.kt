package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TableOrderTest {
    private val names = listOf("Anna", "Bertil", "Cecilia")

    // A win and a tie each give a table point, then the most points scored: ties count as much as wins.
    private val tiesCount = TableOrder("Ties count", win = 1, tie = 1, loss = 0, thenBy = listOf(TableKey.SCORED, TableKey.NOTHING, TableKey.NOTHING))

    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    // Fences the bout of [red] and [blue] in the open pool to their scores and records it.
    private fun Scoreboard.fence(red: String, blue: String, redScore: Int, blueScore: Int) {
        val order = pool!!.order
        val place = order.indices.single { order[it].values.toSet() == setOf(red, blue) }
        openPoolBout(place)
        val first = order[place].getValue(Fencer.RED) == red
        award(Fencer.RED, if (first) redScore else blueScore)
        award(Fencer.BLUE, if (first) blueScore else redScore)
        recordScore()
    }

    // Anna ties both her bouts, Bertil ties one and wins one, Cecilia ties one and loses one; Anna scores the most.
    private fun Scoreboard.fenceTies() {
        fence("Anna", "Bertil", 2, 2)
        fence("Bertil", "Cecilia", 1, 0)
        fence("Anna", "Cecilia", 3, 3)
    }

    @Test
    fun `a scoreboard with no table order saved offers Wins alone, chosen`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        assertEquals(listOf(TableOrder.WINS), scoreboard.tableOrders)
        assertEquals(TableOrder.WINS, scoreboard.tableOrder)
        assertEquals(TableOrder("Wins", 1, 0, 0, listOf(TableKey.DIFFERENCE, TableKey.SCORED, TableKey.NOTHING)), TableOrder.WINS)
    }

    @Test
    fun `a saved table order is listed after Wins and chosen, and Save is refused for an empty name or one a table order has`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        assertEquals("Name the table order", scoreboard.tableOrderNameProblem("  ", null))
        assertEquals("A table order of this name exists", scoreboard.tableOrderNameProblem("Wins", null))
        scoreboard.saveTableOrder(tiesCount.copy(label = ""))
        scoreboard.saveTableOrder(tiesCount.copy(label = "Wins"))
        assertEquals(listOf(TableOrder.WINS), scoreboard.tableOrders)

        scoreboard.saveTableOrder(tiesCount)
        assertEquals(listOf(TableOrder.WINS, tiesCount), scoreboard.tableOrders)
        assertEquals(tiesCount, scoreboard.tableOrder)
        assertEquals("A table order of this name exists", scoreboard.tableOrderNameProblem("Ties count", null))
        assertNull(scoreboard.tableOrderNameProblem("Ties count", editing = tiesCount))
        scoreboard.saveTableOrder(tiesCount.copy(win = 3))
        assertEquals(listOf(TableOrder.WINS, tiesCount), scoreboard.tableOrders)

        // Values the editor does not allow.
        scoreboard.saveTableOrder(TableOrder("Ten", win = 10))
        scoreboard.saveTableOrder(TableOrder("Below", loss = -1))
        scoreboard.saveTableOrder(TableOrder("Two keys", thenBy = listOf(TableKey.WINS, TableKey.SCORED)))
        assertEquals(listOf(TableOrder.WINS, tiesCount), scoreboard.tableOrders)
        // An unsaved table order is not chosen.
        scoreboard.chooseTableOrder(TableOrder("Unsaved"))
        assertEquals(tiesCount, scoreboard.tableOrder)
    }

    @Test
    fun `an edit keeps the table order's place, and Wins cannot be edited or deleted`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        val other = TableOrder("Other")
        scoreboard.saveTableOrder(tiesCount)
        scoreboard.saveTableOrder(other)
        val edited = tiesCount.copy(label = "Ties count more", tie = 2)
        scoreboard.saveTableOrder(edited, replacing = tiesCount)
        assertEquals(listOf(TableOrder.WINS, edited, other), scoreboard.tableOrders)
        assertEquals(edited, scoreboard.tableOrder)

        scoreboard.saveTableOrder(TableOrder.WINS.copy(win = 2), replacing = TableOrder.WINS)
        scoreboard.deleteTableOrder(TableOrder.WINS)
        assertEquals(listOf(TableOrder.WINS, edited, other), scoreboard.tableOrders)
        assertEquals(TableOrder.WINS, scoreboard.tableOrders.first())
        assertFalse(TableOrder.WINS in scoreboard.customTableOrders)

        // Deleting one that is not chosen leaves the chosen one.
        scoreboard.deleteTableOrder(other)
        assertEquals(listOf(TableOrder.WINS, edited), scoreboard.tableOrders)
        assertEquals(edited, scoreboard.tableOrder)
    }

    @Test
    fun `the editor and its controls take their words from the table order`() {
        val club = TableOrder("Club")
        assertEquals("Create a table order from Club", club.newDescription())
        assertEquals("Edit the table order Club", club.editDescription())
        assertEquals("Delete the table order Club", club.deleteDescription())
        assertEquals("Lower the table points of a tie by 1", TableOutcome.TIE.stepName(up = false))
        assertEquals("Raise the table points of a loss by 1", TableOutcome.LOSS.stepName(up = true))
        assertEquals("Then by 2, Fewest received", thenByDescription(1, TableKey.FEWEST_RECEIVED))
        assertEquals(listOf("0 table points", "1 table point", "9 table points"), listOf(0, 1, 9).map(::tablePointsText))
    }

    @Test
    fun `a stored table order line that does not read is left out, and a chosen name none has chooses Wins`() {
        val words = "DIFFERENCE SCORED NOTHING"
        val store = InMemoryBoutStore()
        val unread = listOf("1 0 0 $words Spaced%20", "10 0 0 $words Big", "1 0 0 DIFFERENCE SCORED Short", "-1 0 0 $words Low", "1 0 0 MOST_DOUBLES $words Later")
        store.tableOrders = (listOf("Gone", "1 0 0 $words Club") + unread).joinToString("\n")
        val scoreboard = Scoreboard(store) {}
        assertEquals(listOf(TableOrder.WINS, TableOrder("Club")), scoreboard.tableOrders)
        assertEquals(TableOrder.WINS, scoreboard.tableOrder)

        // A line a later release wrote stays, so a device that went back a release keeps it.
        scoreboard.saveTableOrder(tiesCount)
        scoreboard.deleteTableOrder(TableOrder("Club"))
        assertEquals(listOf("Ties count", "1 1 0 SCORED NOTHING NOTHING Ties%20count") + unread, store.tableOrders!!.lines())
    }

    @Test
    fun `with a store that keeps nothing the table orders last while the scoreboard does`() {
        val store = object : BoutStore {
            override fun read(): String? = null
            override fun write(text: String) {}
            override fun readResults(): String? = null
            override fun writeResults(text: String) {}
            override fun readPool(): String? = null
            override fun writePool(text: String) {}
            override fun readTableOrders(): String? = null
            override fun writeTableOrders(text: String) {}
        }
        val scoreboard = Scoreboard(store) {}
        scoreboard.saveTableOrder(tiesCount)
        assertEquals(listOf(TableOrder.WINS, tiesCount), scoreboard.tableOrders)
        assertEquals(listOf(TableOrder.WINS), Scoreboard(store) {}.tableOrders)
    }

    @Test
    fun `table points go from 0 to 9 by one, and each Then by row offers the six keys`() {
        var order = TableOrder("Club")
        repeat(12) { order = order.steppedPoints(TableOutcome.WIN, 1) }
        assertEquals(9, order.win)
        repeat(12) { order = order.steppedPoints(TableOutcome.LOSS, -1) }
        assertEquals(0, order.loss)
        assertEquals(1, order.steppedPoints(TableOutcome.TIE, 1).tie)
        assertEquals(
            listOf("Wins", "Difference", "Points scored", "Fewest received", "Fewest losses", "Nothing"),
            TableKey.entries.map { it.label },
        )
        assertEquals(listOf(TableKey.DIFFERENCE, TableKey.FEWEST_LOSSES, TableKey.NOTHING), order.withThenBy(1, TableKey.FEWEST_LOSSES).thenBy)
        assertEquals(listOf("A win gives", "A tie gives", "A loss gives"), TableOutcome.entries.map { it.rowName })
    }

    @Test
    fun `under a custom table order the pool table goes by table points, then each key, then the order entered`() {
        val wins = Scoreboard(InMemoryBoutStore()) {}
        wins.startPool(names)
        wins.fenceTies()
        assertEquals(listOf("Bertil", "Anna", "Cecilia"), wins.pool!!.table.map { it.name })

        val custom = Scoreboard(InMemoryBoutStore()) {}
        custom.saveTableOrder(tiesCount)
        custom.startPool(names)
        custom.fenceTies()
        // Anna and Bertil have 2 table points each; Anna scored 5, Bertil 3.
        assertEquals(listOf("Anna", "Bertil", "Cecilia"), custom.pool!!.table.map { it.name })
        assertEquals(listOf("2", "0", "2", "0", "5", "5", "0"), custom.pool!!.countTexts(custom.pool!!.table[0]))
    }

    @Test
    fun `fewest received and fewest losses put the lower count first, and Nothing leaves the order entered`() {
        // A pool under [order]: Anna beats Bertil 5–4, Bertil and Cecilia score [bertilCecilia], Cecilia beats Anna 5–0.
        fun pool(order: TableOrder, bertilCecilia: Pair<Int, Int> = 1 to 0) = Scoreboard(InMemoryBoutStore()) {}.apply {
            saveTableOrder(order)
            startPool(names)
            fence("Anna", "Bertil", 5, 4)
            fence("Bertil", "Cecilia", bertilCecilia.first, bertilCecilia.second)
            fence("Anna", "Cecilia", 0, 5)
        }.pool!!.table.map { it.name }

        // One win each.
        fun table(vararg keys: TableKey) = pool(TableOrder("Keys", thenBy = keys.toList()))
        // Received: Anna 9, Bertil 5, Cecilia 1.
        assertEquals(listOf("Cecilia", "Bertil", "Anna"), table(TableKey.FEWEST_RECEIVED, TableKey.NOTHING, TableKey.NOTHING))
        assertEquals(listOf("Anna", "Bertil", "Cecilia"), table(TableKey.NOTHING, TableKey.NOTHING, TableKey.NOTHING))
        assertEquals(listOf("Anna", "Bertil", "Cecilia"), table(TableKey.FEWEST_LOSSES, TableKey.WINS, TableKey.NOTHING))
        // Difference: Anna −4, Bertil 0, Cecilia +4; then points scored would put Anna first.
        assertEquals(listOf("Cecilia", "Bertil", "Anna"), table(TableKey.NOTHING, TableKey.DIFFERENCE, TableKey.SCORED))
        val losses = TableOrder("Losses", win = 0, thenBy = listOf(TableKey.FEWEST_LOSSES, TableKey.NOTHING, TableKey.NOTHING))
        // Bertil and Cecilia tie: Cecilia has no loss, Anna and Bertil one each, so they keep the order entered.
        assertEquals(listOf("Cecilia", "Anna", "Bertil"), pool(losses, bertilCecilia = 1 to 1))
    }

    @Test
    fun `a bout lost by both at the double limit gives both fencers the table points of a loss`() {
        val ruleset = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.handle(RefereeAction.SaveRuleset(ruleset))
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(ruleset = ruleset, doublesOn = true, simpleModeOn = false)))
        scoreboard.saveTableOrder(TableOrder("Loss counts", win = 3, tie = 2, loss = 1))
        scoreboard.startPool(names)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 2)
        scoreboard.award(Fencer.BLUE, 1)
        repeat(3) { scoreboard.handle(RefereeAction.RecordDouble) }
        scoreboard.recordScore()
        val pool = scoreboard.pool!!
        // Anna and Bertil lost the bout, Cecilia has not fenced.
        assertEquals(listOf("1", "1", "0"), pool.table.sortedBy { names.indexOf(it.name) }.map { pool.countTexts(it).first() })
    }

    @Test
    fun `a withdrawn fencer whose bouts do not count goes last under any table order, with a dash in TP`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.saveTableOrder(TableOrder("Losses first", win = 0, loss = 5))
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David"))
        scoreboard.fence("Anna", "Bertil", 0, 3)
        scoreboard.withdraw("Anna")
        val pool = scoreboard.pool!!
        assertEquals("Anna", pool.table.last().name)
        assertEquals(List(7) { "–" }, pool.countTexts(pool.table.last()))
        assertEquals("", pool.tablePointsSaid(pool.table.last()))
    }

    @Test
    fun `TP shows first only under a custom table order, said as table points`() {
        val wins = Scoreboard(InMemoryBoutStore()) {}
        wins.startPool(names)
        wins.fenceTies()
        val winsPool = wins.pool!!
        assertFalse(winsPool.showsTablePoints)
        assertEquals(winsPool.table.map { it.countTexts() }, winsPool.table.map { winsPool.countTexts(it) })
        assertEquals("", winsPool.tablePointsSaid(winsPool.table[0]))

        val custom = Scoreboard(InMemoryBoutStore()) {}
        custom.saveTableOrder(tiesCount)
        custom.startPool(names)
        custom.fenceTies()
        val pool = custom.pool!!
        assertTrue(pool.showsTablePoints)
        assertEquals("2 table points, ", pool.tablePointsSaid(pool.table[0]))
        assertEquals("1 table point, ", pool.tablePointsSaid(pool.table[2]))
    }

    @Test
    fun `the table order cannot change while a pool is open, and editing or deleting its own leaves the pool's`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.saveTableOrder(tiesCount)
        scoreboard.startPool(names)
        scoreboard.fenceTies()
        scoreboard.chooseTableOrder(TableOrder.WINS)
        assertEquals(tiesCount, scoreboard.tableOrder)

        scoreboard.saveTableOrder(tiesCount.copy(tie = 0), replacing = tiesCount)
        assertEquals(tiesCount, scoreboard.pool!!.tableOrder)
        // The pool's copy stands in the place of the edited one of its name, listed once.
        assertEquals(listOf(TableOrder.WINS, tiesCount), scoreboard.tableOrders)
        scoreboard.deleteTableOrder(tiesCount.copy(tie = 0))
        assertEquals(tiesCount, scoreboard.pool!!.tableOrder)
        assertEquals(listOf("Anna", "Bertil", "Cecilia"), scoreboard.pool!!.table.map { it.name })
        // Listed as the pool's, as a tab that does not hold it lists it.
        assertEquals(listOf(TableOrder.WINS, tiesCount), scoreboard.tableOrders)
        assertEquals(tiesCount, scoreboard.tableOrder)
    }

    @Test
    fun `deleting the chosen custom table order chooses Wins`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.saveTableOrder(tiesCount)
        scoreboard.deleteTableOrder(tiesCount)
        assertEquals(TableOrder.WINS, scoreboard.tableOrder)
        assertEquals(listOf(TableOrder.WINS), scoreboard.tableOrders)
    }

    @Test
    fun `the custom table orders and the chosen one come back at the next launch`() {
        val store = InMemoryBoutStore()
        val other = TableOrder("Half 50%", win = 2)
        Scoreboard(store) {}.apply {
            saveTableOrder(tiesCount)
            saveTableOrder(other)
            chooseTableOrder(tiesCount)
        }
        val relaunched = Scoreboard(store) {}
        assertEquals(listOf(TableOrder.WINS, tiesCount, other), relaunched.tableOrders)
        assertEquals(tiesCount, relaunched.tableOrder)
    }

    @Test
    fun `an open pool keeps its table order at the next launch, and a pool under Wins is stored as before`() {
        val store = InMemoryBoutStore()
        Scoreboard(store) {}.apply {
            saveTableOrder(tiesCount)
            startPool(names)
            fenceTies()
            deleteTableOrder(tiesCount)
        }
        val relaunched = Scoreboard(store) {}
        assertEquals(tiesCount, relaunched.pool!!.tableOrder)
        assertEquals(listOf("Anna", "Bertil", "Cecilia"), relaunched.pool!!.table.map { it.name })

        val wins = InMemoryBoutStore()
        Scoreboard(wins) {}.startPool(names)
        assertFalse(wins.pool!!.lines().any { it.startsWith("order ") })
    }

    @Test
    fun `a pool's text written before table orders reads under Wins`() {
        val text = "180000000000 true 10 true POINTS_ONLY false false false false STANDARD false false false false false\n-\n" +
            "name Anna\nname Bertil\nname Cecilia\nscore 0 2 2\nscore 1 1 0\nscore 2 3 3"
        val pool = assertNotNull(Scoreboard(InMemoryBoutStore(pool = text)) {}.pool)
        assertEquals(TableOrder.WINS, pool.tableOrder)
        assertEquals(listOf("Bertil", "Anna", "Cecilia"), pool.table.map { it.name })
    }

    @Test
    fun `a pool whose table order does not read is no pool`() {
        val text = "180000000000 true 10 true POINTS_ONLY false false false false STANDARD false false false false false\n-\n" +
            "name Anna\nname Bertil\nname Cecilia\norder 1 1 0 SCORED MOST_DOUBLES NOTHING Ties%20count"
        assertNull(Scoreboard(InMemoryBoutStore(pool = text)) {}.pool)
    }

    @Test
    fun `the bout's text is the same whatever the table orders`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Anna"))
        val before = store.text
        scoreboard.saveTableOrder(tiesCount)
        scoreboard.chooseTableOrder(TableOrder.WINS)
        scoreboard.chooseTableOrder(tiesCount)
        assertEquals(before, store.text)
        assertEquals(before, scoreboard.bout.toText())
    }

    @Test
    fun `a tab that does not hold the pool's table order orders the table by the pool's copy and lists it without saving it`() {
        val first = InMemoryBoutStore()
        Scoreboard(first) {}.apply {
            saveTableOrder(tiesCount)
            startPool(names)
            fenceTies()
        }
        // Another tab's storage of table orders holds none: it shares only the pool's text.
        val other = InMemoryBoutStore(pool = first.pool)
        val tab = Scoreboard(other) {}
        assertEquals(listOf("Anna", "Bertil", "Cecilia"), tab.pool!!.table.map { it.name })
        assertEquals(listOf(TableOrder.WINS, tiesCount), tab.tableOrders)
        assertEquals(tiesCount, tab.tableOrder)
        assertEquals(emptyList(), tab.customTableOrders)
        assertNull(other.tableOrders)
    }

    @Test
    fun `a tournament orders its pools under Wins whatever the chosen table order`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.saveTableOrder(tiesCount)
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida"), 2)
        assertTrue(scoreboard.pools.all { it.tableOrder == TableOrder.WINS && !it.showsTablePoints })
    }
}
