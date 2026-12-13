package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals

class HeadToHeadTest {
    private val names = listOf("Anna", "Bertil", "Cecilia")

    // No table points for anything, so every fencer is level when the order reaches the keys.
    private fun order(vararg keys: TableKey) = TableOrder("Club", win = 0, thenBy = keys.toList() + List(THEN_BY_KEYS - keys.size) { TableKey.NOTHING })

    // The table of a stored pool of Anna, Bertil and Cecilia, whose bouts are Anna–Bertil, Bertil–Cecilia and Anna–Cecilia,
    // with [lines] such as "score 0 3 1", ordered by [keys].
    private fun table(vararg lines: String, keys: List<TableKey> = listOf(TableKey.HEAD_TO_HEAD), entered: List<String> = names): List<String> {
        val text = "180000000000 true 10 true POINTS_ONLY false false false false STANDARD false false false false false\n-\n" +
            (entered.map { "name $it" } + lines + "order ${order(*keys.toTypedArray()).toWords()}").joinToString("\n")
        return Scoreboard(InMemoryBoutStore(pool = text)) {}.pool!!.table.map { it.name }
    }

    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    // Fences the pool bout of [red] and [blue] in the open pool or tournament to their scores and records it.
    private fun Scoreboard.fence(red: String, blue: String, redScore: Int, blueScore: Int) {
        val pool = pools.indexOfFirst { red in it.names }
        val order = pools[pool].order
        val place = order.indices.single { order[it].values.toSet() == setOf(red, blue) }
        openPoolBout(place, pool)
        val first = order[place].getValue(Fencer.RED) == red
        award(Fencer.RED, if (first) redScore else blueScore)
        award(Fencer.BLUE, if (first) blueScore else redScore)
        recordScore()
    }

    @Test
    fun `a screen reader names Head to head as any key`() {
        assertEquals("Then by 1, Head to head", thenByDescription(0, TableKey.HEAD_TO_HEAD))
    }

    @Test
    fun `the winner of the bout between two level fencers goes first, even where the names were entered the other way`() {
        assertEquals(listOf("Bertil", "Anna", "Cecilia"), table("score 0 1 3"))
    }

    @Test
    fun `a tie, a bout lost by both and a bout with no recorded score leave the fencers to the next key, then to the order entered`() {
        val keys = listOf(TableKey.HEAD_TO_HEAD, TableKey.SCORED)
        // Bertil and Cecilia tie 5–5, so Bertil scores the most unless Anna's bout gives her a win.
        assertEquals(listOf("Bertil", "Cecilia", "Anna"), table("score 0 3 1 lost", "score 1 5 5", keys = keys))
        assertEquals(listOf("Bertil", "Anna", "Cecilia"), table("score 0 2 2", "score 1 1 1", keys = keys))
        assertEquals(listOf("Bertil", "Cecilia", "Anna"), table("score 1 5 5", keys = keys))
        assertEquals(names, table("score 0 2 2"))
        // Anna and Bertil withdrawn with bouts not recorded: Bertil's win over Anna does not count, and both go last in the order entered.
        val four = names + "David"
        assertEquals(listOf("Cecilia", "David", "Anna", "Bertil"), table("score 5 1 3", "withdrawn Anna", "withdrawn Bertil", entered = four))
    }

    @Test
    fun `a bout lost by one fencer at the warning limit puts the other first, whatever the score`() {
        assertEquals(listOf("Bertil", "Anna", "Cecilia"), table("score 0 3 1 red"))
    }

    @Test
    fun `of three level fencers the one who beat both goes first, and a cycle leaves all three to the next key`() {
        assertEquals(listOf("Cecilia", "Anna", "Bertil"), table("score 0 2 2", "score 1 1 3", "score 2 1 3"))
        // Anna beat Bertil, Bertil beat Cecilia, Cecilia beat Anna; Cecilia scored 7, Bertil 6 and Anna 3.
        val cycle = arrayOf("score 0 2 1", "score 1 5 1", "score 2 1 6")
        assertEquals(listOf("Cecilia", "Bertil", "Anna"), table(*cycle, keys = listOf(TableKey.HEAD_TO_HEAD, TableKey.SCORED)))
    }

    @Test
    fun `Head to head after another key compares only the fencers still level after it`() {
        // Anna and Cecilia scored 4, Bertil 2. Anna beat Bertil and Cecilia beat Anna: among all three they would be level.
        assertEquals(listOf("Cecilia", "Anna", "Bertil"), table("score 0 3 2", "score 2 1 4", keys = listOf(TableKey.SCORED, TableKey.HEAD_TO_HEAD)))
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
