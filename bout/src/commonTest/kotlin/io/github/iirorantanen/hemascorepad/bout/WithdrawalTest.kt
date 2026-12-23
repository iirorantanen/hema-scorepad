package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WithdrawalTest {
    // The order of 4: Anna–David, Bertil–Cecilia, Anna–Cecilia, Bertil–David, Cecilia–David, Anna–Bertil.
    private val names = listOf("Anna", "Bertil", "Cecilia", "David")

    private fun pool(store: InMemoryBoutStore = InMemoryBoutStore(), size: Int = 4) = Scoreboard(store) {}.apply { startPool(names.take(size)) }

    private fun Scoreboard.fence(place: Int, red: Int, blue: Int) {
        openPoolBout(place)
        repeat(red) { handle(RefereeAction.AwardPoint(Fencer.RED)) }
        repeat(blue) { handle(RefereeAction.AwardPoint(Fencer.BLUE)) }
        recordScore()
    }

    private fun Scoreboard.row(name: String) = pool!!.table.first { it.name == name }

    @Test
    fun `in a pool of four with no score recorded, any fencer can be withdrawn, and none of their bouts would count`() {
        val scoreboard = pool()

        assertTrue(scoreboard.pool!!.canWithdraw)
        assertEquals(listOf(false, false, false, false), names.map { scoreboard.pool!!.allRecorded(it) })
        assertEquals(emptySet(), scoreboard.pool!!.withdrawn)
    }

    @Test
    fun `a withdrawn fencer with a recorded win and two bouts not fenced counts for no one, and their bouts do not open`() {
        val scoreboard = pool()
        scoreboard.fence(0, 1, 5)
        assertEquals(PoolRow("Anna", won = 0, tied = 0, lost = 1, scored = 1, received = 5), scoreboard.row("Anna"))
        scoreboard.handle(RefereeAction.NewBout)

        scoreboard.withdraw("David")

        val pool = scoreboard.pool!!
        assertEquals(setOf("David"), pool.withdrawn)
        assertEquals(listOf(false, true, true, false, false, true), pool.order.indices.map(pool::counts))
        assertEquals(PoolRow("Anna", won = 0, tied = 0, lost = 0, scored = 0, received = 0), scoreboard.row("Anna"))
        assertEquals(PoolRow("David", 0, 0, 0, 0, 0, withdrawn = true, counted = false), scoreboard.row("David"))
        listOf(0, 3, 4).forEach { place ->
            scoreboard.openPoolBout(place)
            assertEquals(emptyMap(), scoreboard.bout.names)
            assertNull(scoreboard.pool!!.onScoreboard)
        }
    }

    @Test
    fun `Next bout passes over the bouts that do not count`() {
        val scoreboard = pool()
        scoreboard.withdraw("Bertil")
        scoreboard.openPoolBout(0)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        assertEquals(NextBoutAt.InPool(0, 2), scoreboard.nextBoutAt)
        scoreboard.nextBout()
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        assertEquals(NextBoutAt.InPool(0, 4), scoreboard.nextBoutAt)
    }

    @Test
    fun `a withdrawn fencer whose bouts all have recorded scores leaves the table as it was, marked withdrawn, and their bouts still open`() {
        val scoreboard = pool()
        scoreboard.fence(0, 1, 5)
        scoreboard.fence(1, 2, 2)
        scoreboard.fence(3, 4, 3)
        scoreboard.fence(4, 0, 5)
        scoreboard.handle(RefereeAction.NewBout)
        assertTrue(scoreboard.pool!!.allRecorded("David"))
        val before = scoreboard.pool!!.table

        scoreboard.withdraw("David")

        assertEquals(before.map { if (it.name == "David") it.copy(withdrawn = true) else it }, scoreboard.pool!!.table)
        scoreboard.openPoolBout(3)
        assertEquals(mapOf(Fencer.RED to "Bertil", Fencer.BLUE to "David"), scoreboard.bout.names)
        assertEquals(3, scoreboard.pool!!.onScoreboard)
    }

    @Test
    fun `withdrawn fencers whose bouts do not count follow every other row, in the order entered`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(names + "Eva")
        // The order of 5 starts Anna–Bertil, Cecilia–David.
        scoreboard.fence(0, 5, 0)
        scoreboard.fence(1, 0, 3)
        scoreboard.handle(RefereeAction.NewBout)

        scoreboard.withdraw("David")
        scoreboard.withdraw("Anna")

        assertEquals(listOf("Bertil", "Cecilia", "Eva", "Anna", "David"), scoreboard.pool!!.table.map { it.name })
        assertEquals(listOf(true, true, true, false, false), scoreboard.pool!!.table.map { it.counted })
    }

    @Test
    fun `a fencer returned to the pool counts and opens as before the withdrawal`() {
        val scoreboard = pool()
        scoreboard.fence(0, 1, 5)
        scoreboard.handle(RefereeAction.NewBout)
        val before = scoreboard.pool!!

        scoreboard.withdraw("David")
        scoreboard.returnToPool("David")

        assertEquals(before, scoreboard.pool)
        assertEquals(before.table, scoreboard.pool!!.table)
        scoreboard.openPoolBout(3)
        assertEquals(3, scoreboard.pool!!.onScoreboard)
    }

    @Test
    fun `a fencer can be withdrawn only while more than two are still in`() {
        val scoreboard = pool(size = 3)
        scoreboard.withdraw("Anna")
        assertFalse(scoreboard.pool!!.canWithdraw)

        scoreboard.withdraw("Bertil")
        scoreboard.withdraw("Zed")

        assertEquals(setOf("Anna"), scoreboard.pool!!.withdrawn)
    }

    @Test
    fun `with no pool open, or for a fencer already withdrawn or still in, withdraw and return do nothing`() {
        val none = Scoreboard(InMemoryBoutStore()) {}
        none.withdraw("Anna")
        none.returnToPool("Anna")
        assertNull(none.pool)

        val scoreboard = pool()
        scoreboard.returnToPool("Anna")
        assertEquals(emptySet(), scoreboard.pool!!.withdrawn)
        scoreboard.withdraw("Anna")
        scoreboard.withdraw("Anna")
        assertEquals(setOf("Anna"), scoreboard.pool!!.withdrawn)
    }

    @Test
    fun `withdrawing a fencer of another bout leaves the pool bout on the scoreboard`() {
        val scoreboard = pool()
        scoreboard.openPoolBout(1)

        scoreboard.withdraw("Anna")

        assertEquals(1, scoreboard.pool!!.onScoreboard)
    }

    @Test
    fun `withdrawing a fencer whose pool bout is on the scoreboard leaves it a plain bout with its names and score, and a return does not make it a pool bout again`() {
        val scoreboard = pool()
        scoreboard.openPoolBout(1)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))

        scoreboard.withdraw("Cecilia")

        assertNull(scoreboard.pool!!.onScoreboard)
        assertEquals(mapOf(Fencer.RED to "Bertil", Fencer.BLUE to "Cecilia"), scoreboard.bout.names)
        assertEquals(1, scoreboard.bout.score(Fencer.BLUE))
        scoreboard.returnToPool("Cecilia")
        assertNull(scoreboard.pool!!.onScoreboard)
        scoreboard.recordScore()
        assertEquals(emptyMap(), scoreboard.pool!!.scores)

        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
        assertEquals("Zed", scoreboard.bout.names[Fencer.RED])
        scoreboard.handle(RefereeAction.NewBout)
        assertEquals(listOf(mapOf(Fencer.RED to "Zed", Fencer.BLUE to "Cecilia")), scoreboard.results.map { it.names })
    }

    @Test
    fun `a withdrawal comes back at the next launch, is a line at the end of the stored pool, and End pool clears it`() {
        val store = InMemoryBoutStore()
        val scoreboard = pool(store)
        scoreboard.fence(0, 1, 5)
        scoreboard.withdraw("David")
        scoreboard.withdraw("Bertil")

        val nextLaunch = Scoreboard(store) {}

        assertEquals(scoreboard.pool, nextLaunch.pool)
        assertEquals(setOf("Bertil", "David"), nextLaunch.pool!!.withdrawn)
        assertTrue(store.pool!!.endsWith("\nscore 0 1 5\nwithdrawn Bertil\nwithdrawn David\nrole referee"))
        nextLaunch.endPool()
        nextLaunch.startPool(names)
        assertEquals(emptySet(), Scoreboard(store) {}.pool!!.withdrawn)
    }

    @Test
    fun `stored pool text with no fencer withdrawn is as before and still reads, and a withdrawal of a name not in the pool, or of all but one, is no pool`() {
        val store = InMemoryBoutStore()
        val scoreboard = pool(store)
        scoreboard.fence(0, 1, 5)
        scoreboard.handle(RefereeAction.NewBout)
        val settings = store.pool!!.lines().first()
        val before = "$settings\n-\nname Anna\nname Bertil\nname Cecilia\nname David\nscore 0 1 5"
        assertEquals("$before\nrole referee", store.pool)

        scoreboard.withdraw("David")
        scoreboard.returnToPool("David")
        assertEquals("$before\nrole referee", store.pool)

        val read = Scoreboard(InMemoryBoutStore(store.text, store.results, before)) {}.pool!!
        assertEquals(emptySet(), read.withdrawn)
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 1, Fencer.BLUE to 5)), read.scores)
        listOf("$before\nwithdrawn Zed", "$before\nwithdrawn Anna\nwithdrawn Bertil\nwithdrawn Cecilia").forEach { unreadable ->
            assertNull(Scoreboard(InMemoryBoutStore(store.text, store.results, unreadable)) {}.pool, unreadable)
        }
    }

    @Test
    fun `a score one tab recorded is still recorded after another tab withdraws a fencer`() {
        val store = InMemoryBoutStore()
        val one = pool(store)
        val other = Scoreboard(store) {}
        other.pool
        one.fence(1, 3, 2)

        other.withdraw("Anna")

        assertEquals(mapOf(1 to mapOf(Fencer.RED to 3, Fencer.BLUE to 2)), one.pool!!.scores)
        assertEquals(setOf("Anna"), one.pool!!.withdrawn)
    }

    @Test
    fun `another tab's bout that a withdrawal leaves not counted is no longer its pool bout, also after a return`() {
        val store = InMemoryBoutStore()
        val one = pool(store)
        val other = Scoreboard(store) {}
        other.openPoolBout(0)
        other.handle(RefereeAction.AwardPoint(Fencer.RED))

        one.withdraw("David")
        other.recordScore()

        assertNull(other.pool!!.onScoreboard)
        assertEquals(emptyMap(), other.pool!!.scores)

        one.returnToPool("David")
        other.recordScore()
        other.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))

        assertNull(other.pool!!.onScoreboard)
        assertEquals(emptyMap(), other.pool!!.scores)
        assertEquals("Zed", other.bout.names[Fencer.RED])
    }
}
