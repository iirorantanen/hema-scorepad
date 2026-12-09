package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class HandBackTest {
    // In 3 pools: A Fencer 1, 6, 7, 12; B Fencer 2, 5, 8, 11; C Fencer 3, 4, 9, 10.
    // Pool B's order: 0 F2–F11, 1 F5–F8, 2 F2–F8, 3 F5–F11, 4 F8–F11, 5 F2–F5.
    private val names = (1..12).map { "Fencer $it" }

    private fun scoreboard(store: BoutStore = InMemoryBoutStore()) = Scoreboard(store) {}

    private fun Scoreboard.fence(place: Int, red: Int, blue: Int, pool: Int = 0) {
        openPoolBout(place, pool)
        repeat(red) { handle(RefereeAction.AwardPoint(Fencer.RED)) }
        repeat(blue) { handle(RefereeAction.AwardPoint(Fencer.BLUE)) }
        handle(RefereeAction.RecordDouble)
        recordScore()
    }

    /** A tournament of three pools under Points only, 2 minutes and doubles on, with a bout of Pool B recorded at 3–1. */
    private fun tournament(store: BoutStore = InMemoryBoutStore()) = scoreboard(store).apply {
        handle(RefereeAction.ChangeSettings(Settings(boutLength = 2.minutes, doublesOn = true)))
        startPool(names, pools = 3)
        fence(place = 0, red = 3, blue = 1, pool = 1)
    }

    /** A scoreboard out of simple mode running the pool [text] shares. */
    private fun running(text: String) = scoreboard().apply {
        handle(RefereeAction.ChangeSettings(Settings()))
        addSharedPool(text)
    }

    /** A scoreboard running Pool B, handed over from [first]. */
    private fun other(first: Scoreboard) = running(first.handOver(1)!!)

    private fun Scoreboard.b() = tournament!!.pools[1]

    @Test
    fun `Hand back on a shared pool shares Pool B with its recorded scores, and the pool stays open there`() {
        val first = tournament()
        val other = other(first)
        other.fence(place = 1, red = 2, blue = 0)
        val before = other.pool

        val text = other.handBack()!!

        val lines = text.lines()
        assertEquals("Pool B of a tournament, for HEMA Scorepad", lines[0])
        assertTrue(lines[1].startsWith("HSP1 B "), lines[1])
        assertEquals(2, lines.size)
        assertEquals(before, other.pool)
        assertEquals(text, other.handBack())
        assertEquals(setOf(0, 1), (readSharedPool(text) as SharedPoolReading.Adds).pool.scores.keys)
    }

    @Test
    fun `a pool started on the scoreboard, a tournament and no pool have no Hand back`() {
        assertNull(scoreboard().apply { startPool(names.take(3)) }.handBack())
        assertNull(tournament().handBack())
        assertNull(scoreboard().handBack())
    }

    @Test
    fun `Pool B handed back reads with its counts, and Add replaces its scores and withdrawals and ends the hand-over`() {
        val first = tournament()
        val other = other(first)
        other.fence(place = 1, red = 2, blue = 0)
        other.fence(place = 2, red = 0, blue = 1)
        other.withdraw("Fencer 11")
        val text = other.handBack()!!

        val reading = first.sharedPoolReading(text)

        assertIs<SharedPoolReading.HandedBack>(reading)
        assertEquals("Pool B: 4 fencers, 3 of 6 bouts recorded", reading.line)
        assertTrue(reading.canAdd)
        first.addSharedPool(text)
        val b = first.b()
        assertEquals(other.pool!!.scores, b.scores)
        assertEquals(setOf("Fencer 11"), b.withdrawn)
        assertFalse(b.handedOver)
        assertNull(first.tournament!!.handedOverText)
        assertEquals(other.pool!!.table, b.table)
        assertEquals(1, first.tournament!!.ranking.first { it.row.name == "Fencer 5" }.row.won)
        // Its bouts open here again.
        first.openPoolBout(5, pool = 1)
        assertEquals(b.order[5], first.bout.names)
        assertEquals(5, first.b().onScoreboard)
    }

    @Test
    fun `a bout lost by both on the other scoreboard comes back lost by both`() {
        val threeDoubles = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)
        val first = scoreboard()
        first.handle(RefereeAction.SaveRuleset(threeDoubles))
        first.handle(RefereeAction.ChangeSettings(first.bout.nextSettings.copy(ruleset = threeDoubles, doublesOn = true, simpleModeOn = false)))
        first.startPool(names, pools = 3)
        val other = other(first)
        other.openPoolBout(0)
        repeat(3) { other.handle(RefereeAction.RecordDouble) }
        other.recordScore()

        first.addSharedPool(other.handBack()!!)

        assertEquals(setOf(0), first.b().lostByBoth)
        assertEquals(0, first.b().table.sumOf { it.won })
        assertEquals(2, first.b().table.sumOf { it.lost })
    }

    @Test
    fun `a bout on the other scoreboard and not recorded comes back with no score`() {
        val first = tournament()
        val other = other(first)
        other.openPoolBout(1)
        other.handle(RefereeAction.AwardPoint(Fencer.RED))

        first.addSharedPool(other.handBack()!!)

        assertEquals(setOf(0), first.b().scores.keys)
        assertNull(first.b().onScoreboard)
    }

    @Test
    fun `handing back again replaces Pool B's scores again, and so does a return after Take back or the pool's own text`() {
        val first = tournament()
        val handedOver = first.handOver(1)!!
        val other = running(handedOver)
        other.fence(place = 1, red = 2, blue = 0)
        first.addSharedPool(other.handBack()!!)
        other.fence(place = 2, red = 1, blue = 0)
        other.withdraw("Fencer 11")

        first.addSharedPool(other.handBack()!!)

        assertEquals(setOf(0, 1, 2), first.b().scores.keys)
        assertEquals(setOf("Fencer 11"), first.b().withdrawn)

        // Pool B's own outgoing text replaces them with the scores it went with.
        assertIs<SharedPoolReading.HandedBack>(first.sharedPoolReading(handedOver))
        first.addSharedPool(handedOver)
        assertEquals(setOf(0), first.b().scores.keys)
        assertEquals(emptySet(), first.b().withdrawn)

        first.handOver(1)
        first.takeBack(1)
        first.addSharedPool(other.handBack()!!)
        assertEquals(setOf(0, 1, 2), first.b().scores.keys)
        assertFalse(first.b().handedOver)
    }

    @Test
    fun `a bout of Pool B on this scoreboard stays the pool bout after a return, unless the return withdraws one of its fencers`() {
        val first = tournament()
        val other = other(first)
        other.fence(place = 1, red = 2, blue = 0)
        first.takeBack(1)
        first.openPoolBout(1, pool = 1)

        first.addSharedPool(other.handBack()!!)

        assertEquals(1, first.b().onScoreboard)
        assertEquals(first.b().order[1], first.bout.names)
        first.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        first.recordScore()
        assertEquals(mapOf(Fencer.RED to 0, Fencer.BLUE to 1), first.b().scores[1])

        // Fencer 8 fences Fencer 2 at place 2.
        first.openPoolBout(2, pool = 1)
        val bout = first.bout
        other.withdraw("Fencer 8")
        first.addSharedPool(other.handBack()!!)

        assertNull(first.b().onScoreboard)
        assertEquals(bout, first.bout)
        assertFalse(first.canRecordScore)
    }

    @Test
    fun `text of another tournament, or of no pool of this one, is refused and changes nothing`() {
        val first = tournament()
        val second = tournament()
        val b = first.b()
        val mark = first.tournament!!.mark!!
        first.handOver(1)
        val before = first.tournament

        listOf(
            second.handOver(1)!!,
            // This tournament's mark, a letter no pool of it has.
            b.sharedText('D', mark),
            // Pool B's letter with names Pool B does not have.
            first.tournament!!.pools[0].sharedText('B', mark),
            b.copy(names = b.names.reversed()).sharedText('B', mark),
        ).forEach { text ->
            assertEquals(SharedPoolReading.FromAnotherTournament, first.sharedPoolReading(text), text)
            first.addSharedPool(text)
        }
        assertEquals("This pool is from another tournament", SharedPoolReading.FromAnotherTournament.line)
        assertFalse(SharedPoolReading.FromAnotherTournament.canAdd)

        val line = b.sharedText('B', mark).lines()[1]
        assertEquals(SharedPoolReading.NotASharedPool, first.sharedPoolReading("Pool B"))
        assertEquals(SharedPoolReading.NeedsNewerRelease, first.sharedPoolReading(line.replaceFirst("HSP1", "HSP2")))
        first.addSharedPool("Pool B")
        first.addSharedPool(line.replaceFirst("HSP1", "HSP2"))

        assertEquals(before, first.tournament)
    }

    @Test
    fun `with no tournament open, the text reads as a pool to add`() {
        val text = tournament().handOver(1)!!

        assertEquals(readSharedPool(text), scoreboard().sharedPoolReading(text))
        assertTrue(readSharedPool(text).canAdd)
    }

    @Test
    fun `Start elimination becomes available once the last handed-over pool has come back`() {
        val first = tournament()
        first.tournament!!.pools.forEachIndexed { pool, it -> it.order.indices.forEach { place -> first.fence(place, red = 1, blue = 0, pool = pool) } }
        val otherB = other(first)
        val otherC = running(first.handOver(2)!!)

        first.addSharedPool(otherB.handBack()!!)
        first.startElimination(8)
        assertNull(first.tournament!!.elimination)
        assertEquals("Pool C is with another scoreboard", first.tournament!!.handedOverText)

        first.addSharedPool(otherC.handBack()!!)
        first.startElimination(8)
        assertNotNull(first.tournament!!.elimination)
    }

    @Test
    fun `once the elimination has started, a return changes nothing`() {
        val first = tournament()
        val text = first.handOver(1)!!
        first.takeBack(1)
        first.tournament!!.pools.forEachIndexed { pool, it -> it.order.indices.forEach { place -> first.fence(place, red = 1, blue = 0, pool = pool) } }
        first.startElimination(8)
        val before = first.tournament

        first.addSharedPool(text)

        assertEquals(before, first.tournament)
    }

    @Test
    fun `the returned scores and the ended hand-over come back at the next launch and in another tab`() {
        val store = InMemoryBoutStore()
        val first = tournament(store)
        val other = other(first)
        other.fence(place = 1, red = 2, blue = 0)

        first.addSharedPool(other.handBack()!!)

        val again = scoreboard(store)
        assertEquals(first.tournament, again.tournament)
        assertEquals(setOf(0, 1), again.b().scores.keys)
        assertFalse(again.b().handedOver)
    }
}
