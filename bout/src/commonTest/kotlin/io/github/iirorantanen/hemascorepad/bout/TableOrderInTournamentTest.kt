package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TableOrderInTournamentTest {
    // Pool A, of 3: Anna, David, Eva. Pool B, of 4: Bertil, Cecilia, Frida, Gustav.
    private val names = listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida", "Gustav")

    // A win and a tie each give a table point, then the most points scored.
    private val tiesCount = TableOrder("Ties count", win = 1, tie = 1, loss = 0, thenBy = listOf(TableKey.SCORED, TableKey.NOTHING, TableKey.NOTHING))

    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    // Fences the pool bout of [red] and [blue] in the open tournament to their scores and records it.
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

    // A tournament of the seven names in two pools under [order], chosen before Start tournament.
    private fun tournament(order: TableOrder?, store: BoutStore = InMemoryBoutStore()) = Scoreboard(store) {}.apply {
        order?.let(::saveTableOrder)
        startPool(names, pools = 2)
    }

    // Anna and David tie 3–3 in Pool A. In Pool B Bertil wins two bouts and loses one to Cecilia, who fenced one.
    private fun Scoreboard.fenceAcrossSizes() {
        fence("Anna", "David", 3, 3)
        fence("Bertil", "Gustav", 5, 1)
        fence("Bertil", "Frida", 5, 1)
        fence("Bertil", "Cecilia", 0, 5)
    }

    private val Scoreboard.ranked get() = tournament!!.ranking.map { it.row.name }

    @Test
    fun `Start tournament gives every pool the chosen table order, and editing or deleting it leaves the tournament's`() {
        val scoreboard = tournament(tiesCount)
        assertTrue(scoreboard.pools.all { it.tableOrder == tiesCount })
        assertEquals(tiesCount, scoreboard.tableOrder)
        scoreboard.chooseTableOrder(TableOrder.WINS)
        assertEquals(tiesCount, scoreboard.tableOrder)

        scoreboard.saveTableOrder(tiesCount.copy(tie = 0), replacing = tiesCount)
        assertTrue(scoreboard.pools.all { it.tableOrder == tiesCount })
        scoreboard.deleteTableOrder(tiesCount.copy(tie = 0))
        assertTrue(scoreboard.pools.all { it.tableOrder == tiesCount })
        assertEquals(listOf(TableOrder.WINS, tiesCount), scoreboard.tableOrders)
        assertEquals(tiesCount, scoreboard.tournament!!.tableOrder)
    }

    @Test
    fun `each pool table of a tournament orders its rows and shows TP as a single pool's does`() {
        val scoreboard = tournament(tiesCount)
        scoreboard.fenceAcrossSizes()
        val pool = scoreboard.pools[1]
        val single = Scoreboard(InMemoryBoutStore()) {}.apply {
            saveTableOrder(tiesCount)
            startPool(pool.names)
            pool.scores.forEach { (place, score) ->
                val bout = pool.order[place]
                val order = pools[0].order
                val at = order.indices.single { order[it] == bout }
                openPoolBout(at)
                award(Fencer.RED, score.getValue(Fencer.RED))
                award(Fencer.BLUE, score.getValue(Fencer.BLUE))
                recordScore()
            }
        }.pool!!
        assertTrue(pool.showsTablePoints)
        assertEquals(single.table, pool.table)
        assertEquals(single.table.map { single.countTexts(it) }, pool.table.map { pool.countTexts(it) })
        assertEquals(single.table.map { single.tablePointsSaid(it) }, pool.table.map { pool.tablePointsSaid(it) })
    }

    @Test
    fun `under a custom table order the ranking goes by table points per bout fenced, then each key per bout, then the order entered`() {
        val custom = tournament(tiesCount)
        custom.fenceAcrossSizes()
        // Per bout: Anna, David and Cecilia 1 table point, Bertil 2 of 3; then points scored per bout, Cecilia 5, Anna and
        // David 3; Frida and Gustav scored 1 in their bout, Eva none.
        assertEquals(listOf("Cecilia", "Anna", "David", "Bertil", "Frida", "Gustav", "Eva"), custom.ranked)

        // By totals Bertil, with 2 table points, would go first; under Wins the ranking is as before table orders.
        val wins = tournament(null)
        wins.fenceAcrossSizes()
        assertEquals(listOf("Cecilia", "Bertil", "Anna", "David", "Eva", "Frida", "Gustav"), wins.ranked)
        assertEquals(TableOrder.WINS, wins.tournament!!.tableOrder)
    }

    @Test
    fun `fewest received and fewest losses order the ranking per bout fenced, fewest first, a fencer with no bout counting 0`() {
        fun ranked(key: TableKey) = tournament(TableOrder("Fewest", win = 0, thenBy = listOf(key, TableKey.NOTHING, TableKey.NOTHING))).apply { fenceAcrossSizes() }.ranked
        // Received per bout: Cecilia and Eva 0, Bertil 7 of 3, Anna and David 3, Frida and Gustav 5. By totals Bertil would
        // go after Anna and David.
        assertEquals(listOf("Cecilia", "Eva", "Bertil", "Anna", "David", "Frida", "Gustav"), ranked(TableKey.FEWEST_RECEIVED))
        // Losses per bout: none for Anna, Cecilia, David and Eva, Bertil 1 of 3, Frida and Gustav 1 of 1.
        assertEquals(listOf("Anna", "Cecilia", "David", "Eva", "Bertil", "Frida", "Gustav"), ranked(TableKey.FEWEST_LOSSES))
    }

    @Test
    fun `under a custom table order the ranking shows TP after B, said as table points, and a withdrawn fencer whose bouts do not count goes last with a dash`() {
        val scoreboard = tournament(tiesCount)
        scoreboard.fenceAcrossSizes()
        scoreboard.withdraw("Anna")
        val tournament = scoreboard.tournament!!
        assertTrue(tournament.showsTablePoints)
        val bertil = tournament.ranking.single { it.row.name == "Bertil" }.row
        assertEquals(listOf("3", "2", "2", "0", "1", "10", "7", "+3"), tournament.countTexts(bertil))
        assertEquals("2 table points, ", tournament.tablePointsSaid(bertil))

        val anna = tournament.ranking.last().row
        assertEquals("Anna", anna.name)
        assertEquals(List(8) { "–" }, tournament.countTexts(anna))
        assertEquals("", tournament.tablePointsSaid(anna))
    }

    @Test
    fun `under Wins the ranking shows no TP and its counts are as before`() {
        val scoreboard = tournament(null)
        scoreboard.fenceAcrossSizes()
        val tournament = scoreboard.tournament!!
        assertFalse(tournament.showsTablePoints)
        assertEquals(tournament.ranking.map { it.row.countTexts(ranked = true) }, tournament.ranking.map { tournament.countTexts(it.row) })
        assertEquals("", tournament.tablePointsSaid(tournament.ranking[0].row))
    }

    @Test
    fun `the elimination's seeds and the placings after the podium follow the ranking under the table order`() {
        val six = names.take(6)
        fun scoreboard(order: TableOrder?) = Scoreboard(InMemoryBoutStore()) {}.apply {
            order?.let(::saveTableOrder)
            startPool(six, pools = 2)
            // Pool A: Anna, David, Eva. Pool B: Bertil, Cecilia, Frida.
            fence("Anna", "David", 2, 2)
            fence("David", "Eva", 1, 0)
            fence("Anna", "Eva", 0, 3)
            fence("Bertil", "Cecilia", 5, 4)
            fence("Cecilia", "Frida", 1, 1)
            fence("Bertil", "Frida", 0, 1)
            handle(RefereeAction.NewBout)
        }
        assertEquals(listOf("Eva", "David", "Frida", "Bertil", "Cecilia", "Anna"), scoreboard(null).ranked)

        val custom = scoreboard(tiesCount)
        // David and Frida have 1 table point per bout, the rest a half; then points scored per bout.
        val ranking = listOf("David", "Frida", "Bertil", "Cecilia", "Eva", "Anna")
        assertEquals(ranking, custom.ranked)
        custom.startElimination(4)
        val elimination = custom.tournament!!.elimination!!
        assertEquals(ranking.take(4), elimination.seeds)
        (0..3).forEach { place ->
            custom.openEliminationBout(place)
            custom.award(Fencer.RED, 1)
            custom.recordScore()
        }
        assertEquals(ranking.drop(4), custom.tournament!!.placings!!.drop(4).map { it.name })
    }

    @Test
    fun `a tournament keeps its table order at the next launch, and one under Wins is stored as before`() {
        val store = InMemoryBoutStore()
        tournament(tiesCount, store).apply {
            fenceAcrossSizes()
            deleteTableOrder(tiesCount)
        }
        val relaunched = Scoreboard(store) {}
        assertTrue(relaunched.pools.all { it.tableOrder == tiesCount })
        assertEquals(listOf("Cecilia", "Anna", "David", "Bertil", "Frida", "Gustav", "Eva"), relaunched.ranked)

        val wins = InMemoryBoutStore()
        tournament(null, wins)
        assertFalse(wins.pool!!.lines().any { it.startsWith("order ") })
    }

    @Test
    fun `a tournament's text written before table orders reads under Wins`() {
        val settings = "180000000000 true 10 true POINTS_ONLY false false false false STANDARD false false false false false"
        val text = "tournament ABCDEF\n" + names.take(6).joinToString("\n") { "name $it" } +
            "\npool\n$settings\n-\nname Anna\nname David\nname Eva\nscore 0 2 2" +
            "\npool\n$settings\n-\nname Bertil\nname Cecilia\nname Frida"
        val tournament = assertNotNull(Scoreboard(InMemoryBoutStore(pool = text)) {}.tournament)
        assertEquals(TableOrder.WINS, tournament.tableOrder)
        assertFalse(tournament.showsTablePoints)
    }

    @Test
    fun `a stored tournament whose pools differ in table order, or whose table order does not read, is no tournament`() {
        val store = InMemoryBoutStore()
        tournament(tiesCount, store)
        val stored = store.pool!!
        assertNotNull(Scoreboard(InMemoryBoutStore(pool = stored)) {}.tournament)
        listOf(
            stored.replaceFirst(Regex("\norder [^\n]*"), ""),
            stored.replaceFirst("order 1 1 0", "order 2 1 0"),
            stored.replace("SCORED NOTHING NOTHING", "SCORED MOST_DOUBLES NOTHING"),
        ).forEach { assertNull(Scoreboard(InMemoryBoutStore(pool = it)) {}.tournament, it) }
    }

    @Test
    fun `a tab that does not hold the tournament's table order orders by the pools' copy and lists it without saving it`() {
        val first = InMemoryBoutStore()
        tournament(tiesCount, first).fenceAcrossSizes()
        val other = InMemoryBoutStore(pool = first.pool)
        val tab = Scoreboard(other) {}
        assertEquals(listOf("Cecilia", "Anna", "David", "Bertil", "Frida", "Gustav", "Eva"), tab.ranked)
        assertEquals(listOf(TableOrder.WINS, tiesCount), tab.tableOrders)
        assertEquals(tiesCount, tab.tableOrder)
        assertEquals(emptyList(), tab.customTableOrders)
        assertNull(other.tableOrders)
    }

    @Test
    fun `a pool handed over carries the tournament's table order to the other scoreboard`() {
        val text = tournament(tiesCount).handOver(1)!!
        val other = Scoreboard(InMemoryBoutStore()) {}
        other.addSharedPool(text)
        assertEquals(tiesCount, other.pool!!.tableOrder)
    }
}
