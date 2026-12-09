package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private val health = Ruleset("Health", hits = listOf(3, 2), hitPoints = true)

/** A bout not begun under [ruleset], saved and chosen, with the doubles switch on and the bout timer running. */
private fun under(ruleset: Ruleset = health): BoutState =
    BoutState(Settings(doublesOn = true)).handle(RefereeAction.SaveRuleset(ruleset)).state.handle(RefereeAction.ToggleTimer).state

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private fun BoutState.exchange(red: Int?, blue: Int?): BoutUpdate =
    listOfNotNull(red?.let { RefereeAction.EnterHit(Fencer.RED, it) }, blue?.let { RefereeAction.EnterHit(Fencer.BLUE, it) })
        .fold(this) { bout, action -> bout.handle(action).state }
        .handle(RefereeAction.ConfirmExchange)

private val BoutState.scores get() = Fencer.entries.map { score(it) }

private class FixedClock(val now: Instant = Instant.parse("2026-12-07T18:30:00Z")) : Clock {
    override fun now() = now
}

class HitPointsTest {
    @Test
    fun `a new bout under a ruleset with hit points shows each fencer's hit points, the point cap's value`() {
        assertEquals(listOf(10, 10), under().scores)
        assertEquals(listOf(4, 4), under(health.copy(pointCap = 4)).scores)
    }

    @Test
    fun `each fencer's hit takes its value from the other fencer, with the signal of each, and undo gives them back`() {
        val update = under().exchange(3, 2)

        assertEquals(listOf(8, 7), update.state.scores)
        assertEquals(listOf(Signal.RED_POINT, Signal.BLUE_POINT), update.signals)
        assertEquals("Blue −3, Red −2", update.state.log.last().label())
        assertEquals(listOf(10, 10), update.state.handle(RefereeAction.Undo).state.scores)
    }

    @Test
    fun `equal hits take from both, and one hit alone takes from the other fencer only, with that fencer's signal`() {
        assertEquals(listOf(8, 8), under().exchange(2, 2).state.scores)

        val alone = under().exchange(3, null)

        assertEquals(listOf(10, 7), alone.state.scores)
        assertEquals(listOf(Signal.RED_POINT), alone.signals)
        assertEquals("Blue −3", alone.state.log.last().label())
        assertEquals(listOf(Signal.BLUE_POINT), under().exchange(null, 2).signals)
    }

    @Test
    fun `the point log and its shared text show the hit points lost, the hits and the hit points left`() {
        val bout = under(health.copy(timerOn = false)).exchange(3, 2).state.exchange(3, null).state

        assertEquals(
            "HEMA Scorepad — Health, hit points 10\nRed 8 – Blue 4\nDoubles: 0\n\n" +
                "Blue −3, Red −2 (Red 3, Blue 2)  ·  Red 8 – Blue 7\n" +
                "Blue −3 (Red 3, Blue no hit)  ·  Red 8 – Blue 4",
            bout.shareText(),
        )
    }

    @Test
    fun `hit points never go below 0, and a fencer reaching 0 ends the bout after the exchange's signals`() {
        val bout = under(health.copy(pointCap = 4)).exchange(3, null).state

        val update = bout.exchange(3, 2)

        assertEquals(listOf(2, 0), update.state.scores)
        assertEquals("Blue −1, Red −2", update.state.log.last().label())
        assertEquals(listOf(Signal.RED_POINT, Signal.BLUE_POINT, Signal.END_OF_BOUT), update.signals)
        assertFalse(update.state.timerRunning)
        assertEquals(BoutUpdate(update.state, emptyList()), update.state.handle(RefereeAction.EnterHit(Fencer.RED, 2)))
    }

    @Test
    fun `both fencers reaching 0 at once show 0 and 0, with one end-of-bout signal`() {
        val update = under(health.copy(pointCap = 2)).exchange(3, 2)

        assertEquals(listOf(0, 0), update.state.scores)
        assertEquals(listOf(Signal.RED_POINT, Signal.BLUE_POINT, Signal.END_OF_BOUT), update.signals)
    }

    @Test
    fun `an undo after the end opens the bout again with the bout timer paused`() {
        val ended = under(health.copy(pointCap = 3)).exchange(3, null).state

        val reopened = ended.handle(RefereeAction.Undo).state

        assertEquals(listOf(3, 3), reopened.scores)
        assertFalse(reopened.timerRunning)
        assertEquals(mapOf(Fencer.RED to 3), reopened.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state.hits)
    }

    @Test
    fun `a deduction takes one hit point, and one that takes the last ends the bout, which its undo opens again`() {
        val bout = under(health.copy(pointCap = 2))

        val first = bout.handle(RefereeAction.DeductPoint(Fencer.RED))
        assertEquals(listOf(1, 2), first.state.scores)
        assertEquals(listOf(Signal.DEDUCTION), first.signals)
        assertEquals("Red −1", first.state.log.last().label())

        val last = first.state.handle(RefereeAction.DeductPoint(Fencer.RED))
        assertEquals(listOf(0, 2), last.state.scores)
        assertEquals(listOf(Signal.DEDUCTION, Signal.END_OF_BOUT), last.signals)
        assertFalse(last.state.timerRunning)
        assertEquals(last.state, last.state.handle(RefereeAction.EnterHit(Fencer.BLUE, 2)).state)
        assertEquals(BoutUpdate(last.state, emptyList()), last.state.handle(RefereeAction.DeductPoint(Fencer.RED)))

        val reopened = last.state.handle(RefereeAction.Undo).state
        assertEquals(listOf(1, 2), reopened.scores)
        assertFalse(reopened.timerRunning)
        assertTrue(reopened.doubleCanBeRecorded)
    }

    @Test
    fun `a deduction that takes the last hit point clears the hits entered, Confirm then scores nothing, and undo does not bring them back`() {
        val entered = under(health.copy(pointCap = 10)).exchange(null, 3).state.exchange(null, 3).state.exchange(null, 3).state
            .then(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.EnterHit(Fencer.BLUE, 2))
        assertEquals(listOf(1, 10), entered.scores)

        val deducted = entered.handle(RefereeAction.DeductPoint(Fencer.RED))
        assertEquals(listOf(0, 10), deducted.state.scores)
        assertEquals(emptyMap(), deducted.state.hits)
        assertFalse(deducted.state.timerRunning)
        assertEquals(listOf(Signal.DEDUCTION, Signal.END_OF_BOUT), deducted.signals)

        val confirmed = deducted.state.handle(RefereeAction.ConfirmExchange)
        assertEquals(BoutUpdate(deducted.state, emptyList()), confirmed)
        assertEquals(1, (deducted.signals + confirmed.signals).count { it == Signal.END_OF_BOUT })

        val undone = deducted.state.handle(RefereeAction.Undo)
        assertEquals(listOf(1, 10), undone.state.scores)
        assertEquals(emptyMap(), undone.state.hits)
        assertFalse(undone.state.timerRunning)
        assertEquals(emptyList(), undone.signals)
    }

    @Test
    fun `Confirm scores nothing once a fencer has no hit points, even with hits entered`() {
        val ended = under(health.copy(pointCap = 3)).exchange(null, 3).state
        val withHits = ended.copy(hits = mapOf(Fencer.RED to 3, Fencer.BLUE to 2))

        assertEquals(BoutUpdate(withHits, emptyList()), withHits.handle(RefereeAction.ConfirmExchange))
    }

    @Test
    fun `a deduction that leaves hit points, or any deduction under another ruleset, keeps the hits entered`() {
        val hits = mapOf(Fencer.RED to 3, Fencer.BLUE to 2)
        val entered = arrayOf(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.EnterHit(Fencer.BLUE, 2))
        val minus = health.copy(label = "Minus", hitPoints = false)

        assertEquals(hits, under().then(*entered, RefereeAction.DeductPoint(Fencer.RED)).hits)
        assertEquals(hits, under(minus).exchange(3, null).state.then(*entered, RefereeAction.DeductPoint(Fencer.RED)).hits)
        assertEquals(hits, BoutState(Settings(ruleset = Ruleset.NORDIC_3_2)).exchange(3, null).state.then(*entered, RefereeAction.DeductPoint(Fencer.RED)).hits)
    }

    @Test
    fun `a double takes its hit points from both fencers with the double signal, and undo gives them back`() {
        val update = under(health.copy(doublePoints = 2)).handle(RefereeAction.RecordDouble)

        assertEquals(listOf(8, 8), update.state.scores)
        assertEquals(listOf(Signal.DOUBLE), update.signals)
        assertEquals("Double −2 each", update.state.log.last().label())
        assertEquals("Double", under().handle(RefereeAction.RecordDouble).state.log.last().label())
        assertEquals(listOf(10, 10), update.state.handle(RefereeAction.Undo).state.scores)
    }

    @Test
    fun `a double that takes the last hit points ends the bout, and no double is recorded while a fencer has none`() {
        val bout = under(health.copy(pointCap = 3, doublePoints = 2)).exchange(null, 2).state

        val update = bout.handle(RefereeAction.RecordDouble)

        assertEquals(listOf(0, 1), update.state.scores)
        assertEquals(listOf(Signal.DOUBLE, Signal.END_OF_BOUT), update.signals)
        assertFalse(update.state.timerRunning)
        assertFalse(update.state.doubleCanBeRecorded)
        assertEquals(BoutUpdate(update.state, emptyList()), update.state.handle(RefereeAction.RecordDouble))
        assertFalse(under(health.copy(pointCap = 2)).exchange(2, null).state.doubleCanBeRecorded)
    }

    @Test
    fun `the double limit ends a bout with hit points as it does any other`() {
        val update = under(health.copy(doubleLimit = 1, doubleLimitOn = true)).handle(RefereeAction.RecordDouble)

        assertEquals(listOf(Signal.DOUBLE, Signal.END_OF_BOUT), update.signals)
        assertEquals(update.state, update.state.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state)
    }

    @Test
    fun `the editor says what a double takes from No hit points to 9 hit points each`() {
        assertEquals(
            listOf("No hit points", "1 hit point each", "9 hit points each"),
            listOf(0, 1, 9).map { health.copy(doublePoints = it).doublePointsText },
        )
    }

    @Test
    fun `hit points are on with the point cap switched off, in the ruleset and in the settings`() {
        val update = under(health.copy(pointCap = 3, pointCapOn = false)).exchange(3, null)

        assertEquals(listOf(3, 0), update.state.scores)
        assertEquals(Signal.END_OF_BOUT, update.signals.last())
        assertTrue(update.state.shareText().lines().first().endsWith("hit points 3"))
    }

    @Test
    fun `the settings' point cap gives the hit points a bout starts with`() {
        val chosen = BoutState().handle(RefereeAction.SaveRuleset(health)).state

        val changed = chosen.handle(RefereeAction.ChangeSettings(chosen.nextSettings.copy(pointCap = 6))).state

        assertEquals(listOf(6, 6), changed.scores)
    }

    @Test
    fun `a ruleset with hit points is stored with a way an earlier release cannot read, and its bout reads back whole`() {
        val bout = under(health.copy(doublePoints = 1)).exchange(3, 2).state
            .then(RefereeAction.DeductPoint(Fencer.BLUE), RefereeAction.RecordDouble).exchange(3, null).state
        val counting = under(health.copy(label = "Counting", hitPoints = false)).exchange(3, 2).state

        val text = bout.toText()
        val read = BoutState.fromText(text)

        // The count of exchanges ended is not written out.
        assertEquals(bout.copy(timerRunning = false, exchange = 0), read)
        assertEquals(counting.copy(timerRunning = false, exchange = 0), BoutState.fromText(counting.toText()))
        assertEquals(listOf("Blue −3, Red −2", "Blue −1", "Double −1 each", "Blue −3"), read?.log?.map { it.label() })
        assertEquals("ruleset 3,2 hitpoints 180000000000 true 10 true Health 1 3 false 10 false 10 2 false 0 1 1 1 3 false false 3 false false -3 false", text.lines().last())
        // Release 1.8 reads the second word of a ruleset as true or false, and nothing else.
        assertNull("hitpoints".toBooleanStrictOrNull())
    }

    @Test
    fun `a ruleset with hit points is a different scoring from the same hits counted up, so choosing it clears the hits entered`() {
        val counting = BoutState().handle(RefereeAction.SaveRuleset(health.copy(label = "Counting", hitPoints = false))).state
            .handle(RefereeAction.EnterHit(Fencer.RED, 3)).state

        val chosen = counting.handle(RefereeAction.SaveRuleset(health)).state

        assertEquals(emptyMap(), chosen.hits)
    }

    @Test
    fun `a ruleset with both each fencer's hit counting and hit points, or hit points without hits, is not saved`() {
        listOf(health.copy(eachHitCounts = true), health.copy(hits = emptyList()))
            .forEach { assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(it)).state, it.toString()) }
    }

    @Test
    fun `a shared ruleset with hit points is version 2 and reads back, and one without stays version 1`() {
        val line = health.sharedText().lines().last()

        assertEquals("HSR2 3,2 hitpoints 180000000000 true 10 true Health 0 3 false", line)
        assertEquals(SharedRulesetReading.Adds(health), BoutState().readSharedRuleset(line))
        assertEquals("${FSI}Health$PDI: hits 3, 2, each hit takes hit points", BoutState().readSharedRuleset(line).line)
        assertTrue(health.copy(hitPoints = false).sharedText().lines().last().startsWith("HSR1 "))
    }

    @Test
    fun `the result of a bout with hit points keeps the hit points left with a word that marks them, and others are kept as before`() {
        val store = storeOutOfSimpleMode()
        val scoreboard = Scoreboard(store, FixedClock()) {}
        scoreboard.handle(RefereeAction.SaveRuleset(health))
        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        scoreboard.handle(RefereeAction.ConfirmExchange)
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.handle(RefereeAction.SaveRuleset(health.copy(label = "Counting", hitPoints = false)))
        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        scoreboard.handle(RefereeAction.ConfirmExchange)
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(listOf(false, true), scoreboard.results.map { it.hitPoints })
        assertEquals(mapOf(Fencer.RED to 10, Fencer.BLUE to 7), scoreboard.results.last().scores)
        // Release 1.8 reads the first seven words of a line and leaves the rest unread.
        assertEquals(
            listOf("1796668200000\t3\t0\t-\tCounting\t\t", "1796668200000\t10\t7\t-\tHealth\t\t\thitpoints"),
            store.readResults()?.lines(),
        )
    }
}
