package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals

class HeadToHeadTest {
    private val names = listOf("Anna", "Bertil", "Cecilia")

    // No table points for anything, so every fencer is level when the order reaches the keys.
    private fun order(vararg keys: TableKey) = TableOrder("Club", win = 0, thenBy = keys.toList() + List(THEN_BY_KEYS - keys.size) { TableKey.NOTHING })

    // The warning limit and the double limit, each at 3.
    private val limits = Ruleset("Limits", warningLimitOn = true, doubleLimit = 3, doubleLimitOn = true)

    // A scoreboard with a pool of [entered] open under [keys], fenced under [limits] with warnings and doubles on.
    private fun pool(vararg keys: TableKey, entered: List<String> = names) = Scoreboard(InMemoryBoutStore()) {}.apply {
        handle(RefereeAction.SaveRuleset(limits))
        handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(warningsOn = true, doublesOn = true, simpleModeOn = false)))
        saveTableOrder(order(*keys))
        startPool(entered)
    }

    private val Scoreboard.table get() = pool!!.table.map { it.name }

    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    // Fences the pool bout of [red] and [blue] in the open pool or tournament to their scores, with [redWarnings] given to
    // [red] and [doubles] doubles, and records it.
    private fun Scoreboard.fence(red: String, blue: String, redScore: Int, blueScore: Int, redWarnings: Int = 0, doubles: Int = 0) {
        val pool = pools.indexOfFirst { red in it.names }
        val order = pools[pool].order
        val place = order.indices.single { order[it].values.toSet() == setOf(red, blue) }
        openPoolBout(place, pool)
        val side = if (order[place].getValue(Fencer.RED) == red) Fencer.RED else Fencer.BLUE
        award(side, redScore)
        award(Fencer.entries.first { it != side }, blueScore)
        repeat(redWarnings) { handle(RefereeAction.RecordWarning(side)) }
        repeat(doubles) { handle(RefereeAction.RecordDouble) }
        recordScore()
    }

    @Test
    fun `a screen reader names Head to head as any key`() {
        assertEquals("Then by 1, Head to head", thenByDescription(0, TableKey.HEAD_TO_HEAD))
    }

    @Test
    fun `the winner of the bout between two level fencers goes first, even where the names were entered the other way`() {
        assertEquals(listOf("Bertil", "Anna", "Cecilia"), pool(TableKey.HEAD_TO_HEAD).apply { fence("Anna", "Bertil", 1, 3) }.table)
    }

    @Test
    fun `a tie, a bout lost by both and a bout with no recorded score leave the fencers to the next key, then to the order entered`() {
        val keys = arrayOf(TableKey.HEAD_TO_HEAD, TableKey.SCORED)
        // Bertil and Cecilia tie 5–5, so Bertil scores the most unless Anna's bout gives her a win.
        val lostByBoth = pool(*keys).apply {
            fence("Anna", "Bertil", 3, 1, doubles = 3)
            fence("Bertil", "Cecilia", 5, 5)
        }
        assertEquals(listOf("Bertil", "Cecilia", "Anna"), lostByBoth.table)
        val tie = pool(*keys).apply {
            fence("Anna", "Bertil", 2, 2)
            fence("Bertil", "Cecilia", 1, 1)
        }
        assertEquals(listOf("Bertil", "Anna", "Cecilia"), tie.table)
        assertEquals(listOf("Bertil", "Cecilia", "Anna"), pool(*keys).apply { fence("Bertil", "Cecilia", 5, 5) }.table)
        assertEquals(names, pool(TableKey.HEAD_TO_HEAD).apply { fence("Anna", "Bertil", 2, 2) }.table)
        // Anna and Bertil withdrawn with bouts not recorded: Bertil's win over Anna does not count, and both go last in the order entered.
        val withdrawn = pool(TableKey.HEAD_TO_HEAD, entered = names + "David").apply {
            fence("Anna", "Bertil", 1, 3)
            withdraw("Anna")
            withdraw("Bertil")
        }
        assertEquals(listOf("Cecilia", "David", "Anna", "Bertil"), withdrawn.table)
    }

    @Test
    fun `a bout lost by one fencer at the warning limit puts the other first, whatever the score, and undone below it counts by its score`() {
        val scoreboard = pool(TableKey.HEAD_TO_HEAD).apply { fence("Anna", "Bertil", 3, 1, redWarnings = 3) }
        assertEquals(listOf("Bertil", "Anna", "Cecilia"), scoreboard.table)

        scoreboard.handle(RefereeAction.Undo)
        scoreboard.recordScore()
        assertEquals(names, scoreboard.table)
    }

    @Test
    fun `of three level fencers the one who beat both goes first, and a cycle leaves all three to the next key`() {
        val one = pool(TableKey.HEAD_TO_HEAD).apply {
            fence("Anna", "Bertil", 2, 2)
            fence("Bertil", "Cecilia", 1, 3)
            fence("Anna", "Cecilia", 1, 3)
        }
        assertEquals(listOf("Cecilia", "Anna", "Bertil"), one.table)
        // Anna beat Bertil, Bertil beat Cecilia, Cecilia beat Anna; Cecilia scored 7, Bertil 6 and Anna 3.
        val cycle = pool(TableKey.HEAD_TO_HEAD, TableKey.SCORED).apply {
            fence("Anna", "Bertil", 2, 1)
            fence("Bertil", "Cecilia", 5, 1)
            fence("Anna", "Cecilia", 1, 6)
        }
        assertEquals(listOf("Cecilia", "Bertil", "Anna"), cycle.table)
    }

    @Test
    fun `Head to head after another key compares only the fencers still level after it`() {
        // Anna and Cecilia scored 4, Bertil 2. Anna beat Bertil and Cecilia beat Anna: among all three they would be level.
        val scoreboard = pool(TableKey.SCORED, TableKey.HEAD_TO_HEAD).apply {
            fence("Anna", "Bertil", 3, 2)
            fence("Anna", "Cecilia", 1, 4)
        }
        assertEquals(listOf("Cecilia", "Anna", "Bertil"), scoreboard.table)
    }

    @Test
    fun `the ranking keeps a pool table's head to head order, and a level fencer of another pool counts 0`() {
        val order = TableOrder("Club", thenBy = listOf(TableKey.HEAD_TO_HEAD, TableKey.NOTHING, TableKey.NOTHING))
        // Pool A: Anna, David, Eva. Pool B: Bertil, Cecilia, Frida, Gustav.
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}.apply {
            saveTableOrder(order)
            startPool(listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida", "Gustav"), pools = 2)
        }
        // Anna, David and Bertil each win one bout of two; David beat Anna, and Bertil fenced neither.
        scoreboard.fence("Anna", "David", 1, 3)
        scoreboard.fence("Anna", "Eva", 3, 1)
        scoreboard.fence("David", "Eva", 2, 2)
        scoreboard.fence("Bertil", "Gustav", 3, 1)
        scoreboard.fence("Bertil", "Cecilia", 1, 3)
        assertEquals(listOf("David", "Anna", "Eva"), scoreboard.pools[0].table.map { it.name })
        assertEquals(
            listOf("Cecilia", "David", "Anna", "Bertil", "Eva", "Frida", "Gustav"),
            scoreboard.tournament!!.ranking.map { it.row.name },
        )
    }

    @Test
    fun `a table order with Head to head is kept on the device, and a pool under it reads back and is handed over with it`() {
        val order = order(TableKey.HEAD_TO_HEAD)
        val store = InMemoryBoutStore()
        Scoreboard(store) {}.apply {
            saveTableOrder(order)
            startPool(names)
            fence("Anna", "Bertil", 1, 3)
        }
        val relaunched = Scoreboard(store) {}
        assertEquals(listOf(TableOrder.WINS, order), relaunched.tableOrders)
        assertEquals(order, relaunched.pool!!.tableOrder)
        assertEquals(listOf("Bertil", "Anna", "Cecilia"), relaunched.pool!!.table.map { it.name })

        val homeStore = InMemoryBoutStore()
        val home = Scoreboard(homeStore) {}.apply {
            saveTableOrder(order)
            startPool(listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida"), pools = 2)
        }
        assertEquals(order, Scoreboard(homeStore) {}.tournament!!.tableOrder)
        val other = Scoreboard(InMemoryBoutStore()) {}
        other.addSharedPool(home.handOver(0)!!)
        assertEquals(order, other.pool!!.tableOrder)
    }
}
