package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RenameTest {
    // The order of 4: Anna–David, Bertil–Cecilia, Anna–Cecilia, Bertil–David, Cecilia–David, Anna–Bertil.
    private val names = listOf("Anna", "Bertil", "Cecilia", "David")

    private fun pool(store: InMemoryBoutStore = InMemoryBoutStore(), signals: MutableList<Signal> = mutableListOf()) =
        Scoreboard(store) { signals += it }.apply { startPool(names) }

    private fun Scoreboard.fence(place: Int, red: Int, blue: Int) {
        openPoolBout(place)
        repeat(red) { handle(RefereeAction.AwardPoint(Fencer.RED)) }
        repeat(blue) { handle(RefereeAction.AwardPoint(Fencer.BLUE)) }
        recordScore()
    }

    // Edit names saved on the [pool]th pool as it is stored now.
    private fun Scoreboard.renameTo(names: List<String>, pool: Int = 0) = rename(pools[pool].names, names)

    private fun Scoreboard.names(place: Int) = pool!!.order[place].let { it.getValue(Fencer.RED) to it.getValue(Fencer.BLUE) }

    @Test
    fun `a renamed fencer keeps their place in the bout order, the recorded scores and their counts in the pool table`() {
        val scoreboard = pool()
        scoreboard.fence(0, 1, 5)
        scoreboard.fence(2, 3, 3)
        scoreboard.handle(RefereeAction.NewBout)
        val before = scoreboard.pool!!

        scoreboard.renameTo(listOf("Ana", "Bertil", "Cecilia", "David"))

        val after = scoreboard.pool!!
        assertEquals(listOf("Ana", "Bertil", "Cecilia", "David"), after.names)
        assertEquals("Ana" to "David", scoreboard.names(0))
        assertEquals("Ana" to "Cecilia", scoreboard.names(2))
        assertEquals(before.scores, after.scores)
        assertEquals(before.table.map { if (it.name == "Anna") it.copy(name = "Ana") else it }, after.table)
    }

    @Test
    fun `rows tied in the pool table keep their order after a rename`() {
        val scoreboard = pool()

        scoreboard.renameTo(listOf("Zoe", "Bertil", "Cecilia", "Aaron"))

        assertEquals(listOf("Zoe", "Bertil", "Cecilia", "Aaron"), scoreboard.pool!!.table.map { it.name })
    }

    @Test
    fun `names that are empty or alike, in any case, are refused with the lines of Start pool`() {
        val scoreboard = pool()
        val pools = scoreboard.pools

        assertEquals("Fill in every name", renameProblem(pools, 0, listOf("Anna", " ", "Cecilia", "David")))
        assertEquals("Two names are alike", renameProblem(pools, 0, listOf("Anna", "anna", "Cecilia", "David")))
        scoreboard.renameTo(listOf("Anna", "", "Cecilia", "David"))
        scoreboard.renameTo(listOf("Anna", "ANNA", "Cecilia", "David"))
        scoreboard.renameTo(listOf("Anna", "Bertil"))

        assertEquals(names, scoreboard.pool!!.names)
    }

    @Test
    fun `a change of case in a fencer's own name is saved, and a name is kept as a fencer's name is`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}.apply { startPool(listOf("anna", "Bertil", "Cecilia")) }

        assertNull(renameProblem(scoreboard.pools, 0, listOf("Anna", "Bertil", "Cecilia")))
        scoreboard.renameTo(listOf(" Anna ", "Bertil", "Cecilia" + "x".repeat(30)))

        assertEquals(listOf("Anna", "Bertil", ("Cecilia" + "x".repeat(30)).take(LONGEST_NAME)), scoreboard.pool!!.names)
    }

    @Test
    fun `a begun pool bout of the renamed fencer takes the new name at once, keeps its score and stays the pool bout`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = pool(signals = signals)
        scoreboard.openPoolBout(3)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        val before = scoreboard.bout
        signals.clear()

        scoreboard.renameTo(listOf("Anna", "Bertil", "Cecilia", "Dawid"))

        assertEquals(mapOf(Fencer.RED to "Bertil", Fencer.BLUE to "Dawid"), scoreboard.bout.names)
        assertEquals(before.copy(names = scoreboard.bout.names), scoreboard.bout)
        assertEquals(emptyList(), signals)
        assertEquals(3, scoreboard.pool!!.onScoreboard)
        scoreboard.recordScore()
        assertEquals(mapOf(Fencer.RED to 1, Fencer.BLUE to 1), scoreboard.pool!!.scores[3])
    }

    @Test
    fun `a pool bout of other fencers, and a plain bout, keep their names`() {
        val scoreboard = pool()
        scoreboard.openPoolBout(1)

        scoreboard.renameTo(listOf("Ana", "Bertil", "Cecilia", "David"))

        assertEquals(mapOf(Fencer.RED to "Bertil", Fencer.BLUE to "Cecilia"), scoreboard.bout.names)
        assertEquals(1, scoreboard.pool!!.onScoreboard)

        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Ana"))
        scoreboard.renameTo(listOf("Anna", "Bertil", "Cecilia", "David"))
        assertEquals(mapOf(Fencer.RED to "Ana"), scoreboard.bout.names)
    }

    @Test
    fun `results kept before a rename keep the old name, and New bout keeps the next with the new one`() {
        val scoreboard = pool()
        scoreboard.openPoolBout(0)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.openPoolBout(2)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        scoreboard.renameTo(listOf("Ana", "Bertil", "Cecilia", "David"))
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(listOf("Ana", "Anna"), scoreboard.results.map { it.names.getValue(Fencer.RED) })
    }

    @Test
    fun `a renamed pool is stored in today's form and comes back with its pool bout at launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = pool(store)
        scoreboard.fence(0, 2, 1)
        scoreboard.openPoolBout(3)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.withdraw("Cecilia")

        scoreboard.renameTo(listOf("Anna", "Bertil", "Cecilia", "Dawid"))

        assertEquals(listOf("name Anna", "name Bertil", "name Cecilia", "name Dawid"), store.pool!!.lines().filter { it.startsWith("name ") })
        assertEquals(scoreboard.pool, poolFromText(store.pool))
        val launched = Scoreboard(store) {}
        assertEquals(3, launched.pool!!.onScoreboard)
        assertEquals(setOf("Cecilia"), launched.pool!!.withdrawn)
        assertEquals(mapOf(Fencer.RED to "Bertil", Fencer.BLUE to "Dawid"), launched.bout.names)
    }

    @Test
    fun `a withdrawn fencer can be renamed and stays withdrawn`() {
        val scoreboard = pool()
        scoreboard.withdraw("David")

        scoreboard.renameTo(listOf("Anna", "Bertil", "Cecilia", "Dawid"))

        assertEquals(setOf("Dawid"), scoreboard.pool!!.withdrawn)
    }

    @Test
    fun `a rename in one tab keeps the score another tab recorded, and another tab's pool bout of the renamed fencer stays a plain bout`() {
        val store = InMemoryBoutStore()
        val first = pool(store)
        val second = Scoreboard(store) {}
        second.openPoolBout(0)
        second.handle(RefereeAction.AwardPoint(Fencer.RED))
        second.recordScore()

        first.renameTo(listOf("Ana", "Bertil", "Cecilia", "David"))

        assertEquals(mapOf(Fencer.RED to 1, Fencer.BLUE to 0), first.pool!!.scores[0])
        assertNull(second.pool!!.onScoreboard)
        assertEquals(mapOf(Fencer.RED to "Anna", Fencer.BLUE to "David"), second.bout.names)

        first.renameTo(names)

        assertNull(second.pool!!.onScoreboard)
    }

    @Test
    fun `a rename saved on names another tab changed or a pool another tab ended stores nothing`() {
        val store = InMemoryBoutStore()
        val first = pool(store)
        val second = Scoreboard(store) {}
        second.renameTo(listOf("Anna", "Berit", "Cecilia", "David"))

        first.rename(names, listOf("Ana", "Bertil", "Cecilia", "David"))

        assertEquals(listOf("Anna", "Berit", "Cecilia", "David"), first.pool!!.names)

        second.endPool()
        second.startPool(listOf("Xavier", "Yrjö", "Zoe", "Åsa"))
        first.rename(listOf("Anna", "Berit", "Cecilia", "David"), listOf("Ana", "Berit", "Cecilia", "David"))

        assertEquals(listOf("Xavier", "Yrjö", "Zoe", "Åsa"), first.pool!!.names)

        second.endPool()
        first.rename(listOf("Xavier", "Yrjö", "Zoe", "Åsa"), listOf("Xavi", "Yrjö", "Zoe", "Åsa"))

        assertNull(first.pool)
        assertEquals("", store.pool)
    }

    @Test
    fun `in a tournament a pool's fencer is renamed in that pool and the ranking, checked against every name`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        // Dealt as Pool A: Anna, David, Eva; Pool B: Bertil, Cecilia, Frida.
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida"), pools = 2)
        val pools = scoreboard.pools

        assertEquals("Two names are alike", renameProblem(pools, 1, listOf("anna", "Cecilia", "Frida")))
        scoreboard.renameTo(listOf("anna", "Cecilia", "Frida"), pool = 1)
        assertEquals(listOf("Bertil", "Cecilia", "Frida"), scoreboard.pools[1].names)

        scoreboard.renameTo(listOf("Berit", "Cecilia", "Frida"), pool = 1)

        assertEquals(listOf("Berit", "Cecilia", "Frida"), scoreboard.pools[1].names)
        assertEquals(listOf("Anna", "David", "Eva"), scoreboard.pools[0].names)
        assertEquals(listOf("Anna", "Berit", "Cecilia", "David", "Eva", "Frida"), scoreboard.tournament!!.ranking.map { it.row.name })
        assertEquals(scoreboard.tournament, Scoreboard(store) {}.tournament)
    }

    @Test
    fun `once the elimination has started no fencer is renamed`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida"), pools = 2)
        for (pool in 0..1) {
            for (place in 0..2) {
                scoreboard.openPoolBout(place, pool)
                scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
                scoreboard.recordScore()
            }
        }
        scoreboard.startElimination(4)
        assertEquals(4, scoreboard.tournament!!.elimination!!.seeds.size)

        scoreboard.renameTo(listOf("Ana", "David", "Eva"))

        assertEquals(listOf("Anna", "David", "Eva"), scoreboard.pools[0].names)
    }
}
