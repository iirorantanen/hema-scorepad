package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val twoEach = Ruleset("Two each", doublePoints = 2)
private val twoEachHits = Ruleset("Two each hits", hits = listOf(3, 2), doublePoints = 2, pointCap = 5)
private val threeDoubles = Ruleset("Three doubles", doubleLimitOn = true)
private val threeDoublesHits = Ruleset("Three doubles hits", hits = listOf(3, 2), doubleLimitOn = true)

/** A bout not begun under [ruleset], saved and chosen, with the doubles switch on and the bout timer running. */
private fun under(ruleset: Ruleset, settings: Settings = Settings()): BoutState {
    val saved = BoutState(settings.copy(doublesOn = true)).handle(RefereeAction.SaveRuleset(ruleset)).state
    return saved.handle(RefereeAction.ToggleTimer).state
}

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private fun BoutState.award(red: Int, blue: Int) =
    then(*Array(red) { RefereeAction.AwardPoint(Fencer.RED) }, *Array(blue) { RefereeAction.AwardPoint(Fencer.BLUE) })

private fun BoutState.doubles(times: Int) = then(*Array(times) { RefereeAction.RecordDouble })

class DoubleRulesTest {
    @Test
    fun `a double that gives 2 adds 2 to both scores with the double signal only, and one undo takes back points and count`() {
        val bout = under(twoEach).award(4, 3)

        val update = bout.handle(RefereeAction.RecordDouble)

        assertEquals(listOf(6, 5), Fencer.entries.map { update.state.score(it) })
        assertEquals(listOf(Signal.DOUBLE), update.signals)
        assertEquals("Double +2 each", update.state.log.last().label())
        assertEquals(1, update.state.doubles)
        val undone = update.state.handle(RefereeAction.Undo).state
        assertEquals(listOf(4, 3), Fencer.entries.map { undone.score(it) })
        assertEquals(0, undone.doubles)
    }

    @Test
    fun `a double that gives no points still reads Double`() {
        assertEquals("Double", under(Ruleset("None")).doubles(1).log.last().label())
    }

    @Test
    fun `a double that takes a score past the point cap ends the bout, and no double is recorded after`() {
        val bout = under(twoEach).award(9, 5)

        val update = bout.handle(RefereeAction.RecordDouble)

        assertEquals(listOf(11, 7), Fencer.entries.map { update.state.score(it) })
        assertEquals(listOf(Signal.DOUBLE, Signal.END_OF_BOUT), update.signals)
        assertFalse(update.state.timerRunning)
        assertFalse(update.state.doubleCanBeRecorded)
        assertEquals(BoutUpdate(update.state, emptyList()), update.state.handle(RefereeAction.RecordDouble))
        // Past the point cap, no point is awarded either.
        assertEquals(update.state, update.state.handle(RefereeAction.AwardPoint(Fencer.RED)).state)
        val undone = update.state.handle(RefereeAction.Undo).state
        assertEquals(listOf(9, 5), Fencer.entries.map { undone.score(it) })
        assertFalse(undone.timerRunning)
        assertTrue(undone.doubleCanBeRecorded)
    }

    @Test
    fun `a double that gives no points and reaches the double limit after one fencer reached the point cap still ends the bout`() {
        val bout = under(threeDoubles).award(10, 0).then(RefereeAction.ToggleTimer).doubles(2)

        val update = bout.handle(RefereeAction.RecordDouble)

        assertEquals(listOf(Signal.DOUBLE, Signal.END_OF_BOUT), update.signals)
        assertFalse(update.state.timerRunning)
        assertEquals(update.state, update.state.handle(RefereeAction.AwardPoint(Fencer.BLUE)).state)
    }

    @Test
    fun `a double that gives points is not recorded once a score has reached the point cap, while one that gives none is`() {
        val twoAtCap = under(twoEach).award(10, 5)
        val noneAtCap = under(Ruleset("None")).award(10, 5)

        assertFalse(twoAtCap.doubleCanBeRecorded)
        assertEquals(BoutUpdate(twoAtCap, emptyList()), twoAtCap.handle(RefereeAction.RecordDouble))
        assertEquals(1, noneAtCap.handle(RefereeAction.RecordDouble).state.doubles)
    }

    @Test
    fun `a double that takes both scores past the point cap at once gives one end-of-bout signal and leaves neither fencer a point`() {
        val update = under(twoEach).award(9, 9).handle(RefereeAction.RecordDouble)

        assertEquals(listOf(11, 11), Fencer.entries.map { update.state.score(it) })
        assertEquals(listOf(Signal.DOUBLE, Signal.END_OF_BOUT), update.signals)
        Fencer.entries.forEach { assertEquals(update.state, update.state.handle(RefereeAction.AwardPoint(it)).state) }
    }

    @Test
    fun `under a ruleset with hits a double that gives points clears the hits and can pass the point cap, and no hit is entered after`() {
        val bout = under(twoEachHits)
            .then(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange, RefereeAction.EnterHit(Fencer.BLUE, 2))

        val update = bout.handle(RefereeAction.RecordDouble)

        assertEquals(listOf(5, 2), Fencer.entries.map { update.state.score(it) })
        assertEquals(emptyMap(), update.state.hits)
        assertEquals(listOf(Signal.DOUBLE, Signal.END_OF_BOUT), update.signals)
        assertEquals(update.state, update.state.handle(RefereeAction.EnterHit(Fencer.BLUE, 2)).state)
    }

    @Test
    fun `the double that reaches the double limit ends the bout, and no point, hit or double is entered after`() {
        val bout = under(threeDoubles, Settings(volumeButtonsOn = true)).award(1, 0).doubles(2)
        val hits = under(threeDoublesHits).doubles(3)

        val update = bout.handle(RefereeAction.RecordDouble)

        assertEquals(listOf(Signal.DOUBLE, Signal.END_OF_BOUT), update.signals)
        assertFalse(update.state.timerRunning)
        assertFalse(update.state.doubleCanBeRecorded)
        // A volume button awards a point to the fencer it stands for, so it does nothing either.
        Fencer.entries.forEach { assertEquals(update.state, update.state.handle(RefereeAction.AwardPoint(it)).state) }
        assertEquals(update.state, update.state.handle(RefereeAction.RecordDouble).state)
        assertEquals(hits, hits.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state)
    }

    @Test
    fun `a deduction after the double limit leaves the bout ended, and undoing the last double opens it again with the bout timer paused`() {
        val ended = under(threeDoubles).award(1, 0).doubles(3)

        val deducted = ended.handle(RefereeAction.DeductPoint(Fencer.RED))

        assertEquals(listOf(Signal.DEDUCTION), deducted.signals)
        assertEquals(0, deducted.state.score(Fencer.RED))
        assertEquals(deducted.state, deducted.state.handle(RefereeAction.AwardPoint(Fencer.RED)).state)
        val reopened = deducted.state.then(RefereeAction.Undo, RefereeAction.Undo)
        assertEquals(2, reopened.doubles)
        assertFalse(reopened.timerRunning)
        assertTrue(reopened.doubleCanBeRecorded)
        assertEquals(listOf(Signal.RED_POINT), reopened.handle(RefereeAction.AwardPoint(Fencer.RED)).signals)
    }

    @Test
    fun `a double that reaches the double limit and the point cap at once gives one end-of-bout signal`() {
        val update = under(twoEach.copy(doubleLimit = 1, doubleLimitOn = true)).award(9, 5).handle(RefereeAction.RecordDouble)

        assertEquals(listOf(Signal.DOUBLE, Signal.END_OF_BOUT), update.signals)
    }

    @Test
    fun `a bout ended at the double limit shows no result in the point log or the shared text`() {
        val ended = BoutState(Settings(timerOn = false, doublesOn = true)).handle(RefereeAction.SaveRuleset(threeDoubles.copy(doubleLimit = 1, timerOn = false))).state
            .doubles(1)

        assertEquals(listOf("Double"), ended.log.map { it.label() })
        assertEquals(
            "HEMA Scorepad — Three doubles, point cap 10\nRed 0 – Blue 0\nDoubles: 1\n\nDouble  ·  Red 0 – Blue 0",
            ended.shareText(),
        )
    }

    @Test
    fun `the built-in rulesets give no points for a double and have no double limit`() {
        listOf(Ruleset.POINTS_ONLY, Ruleset.NORDIC_3_2).forEach {
            assertEquals(0, it.doublePoints)
            assertFalse(it.doubleLimitOn)
        }
        val bout = BoutState(Settings(doublesOn = true)).doubles(20)
        assertEquals(20, bout.doubles)
        assertEquals(listOf(0, 0), Fencer.entries.map { bout.score(it) })
    }

    @Test
    fun `editing the double rules of a bout's ruleset changes nothing in that bout`() {
        val bout = under(twoEach).doubles(1)

        val edited = bout.handle(RefereeAction.SaveRuleset(twoEach.copy(doublePoints = 0, doubleLimit = 1, doubleLimitOn = true), twoEach)).state

        assertEquals(twoEach, edited.settings.ruleset)
        assertEquals(listOf(4, 4), Fencer.entries.map { edited.doubles(1).score(it) })
    }

    @Test
    fun `the editor steps what a double gives from 0 to 9 and the double limit from 1 to 9, and other values save nothing`() {
        assertEquals(0, twoEach.stepped(doublePointsSteps = -3).doublePoints)
        assertEquals(9, twoEach.stepped(doublePointsSteps = 8).doublePoints)
        assertEquals(1, threeDoubles.stepped(doubleLimitSteps = -3).doubleLimit)
        assertEquals(9, threeDoubles.stepped(doubleLimitSteps = 7).doubleLimit)
        listOf(twoEach.copy(doublePoints = 10), twoEach.copy(doublePoints = -1), threeDoubles.copy(doubleLimit = 0), threeDoubles.copy(doubleLimit = 10))
            .forEach { assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(it)).state, it.toString()) }
    }

    @Test
    fun `the editor says what a double gives from No points to 9 points each, and the double limit in doubles`() {
        assertEquals(listOf("No points", "1 point each", "9 points each"), listOf(0, 1, 9).map { twoEach.copy(doublePoints = it).doublePointsText })
        assertEquals(listOf("1 double", "3 doubles"), listOf(1, 3).map { threeDoubles.copy(doubleLimit = it).doubleLimitText })
    }

    @Test
    fun `the double rules are kept with each custom ruleset and in a bout's copy, and its doubles read back with their points`() {
        val ruleset = twoEach.copy(doubleLimit = 5, doubleLimitOn = true)
        val bout = under(ruleset).then(RefereeAction.AwardPoint(Fencer.RED), RefereeAction.RecordDouble)

        val read = BoutState.fromText(bout.toText())

        assertEquals(bout.copy(timerRunning = false, exchange = 0), read)
        assertEquals("Double +2 each", read?.log?.last()?.label())
        assertEquals(listOf(ruleset), read?.customRulesets)
    }

    @Test
    fun `a custom ruleset, settings and a bout written before the double rules read back with no points for a double and no double limit`() {
        val stored = "180000000000 true 10 true CUSTOM false false true false - false 180000000000 true 10 true Counter STANDARD false\n" +
            "180000000000 true 10 true CUSTOM false false true false - false 180000000000 true 10 true Counter STANDARD false\n" +
            "170000000000 false false\n" +
            "double 175000000000 0 0\n" +
            "ruleset - false 180000000000 true 10 true Counter"

        val bout = BoutState.fromText(stored)

        val counter = Ruleset("Counter")
        assertEquals(counter, bout?.settings?.ruleset)
        assertEquals(listOf(counter), bout?.customRulesets)
        assertEquals("Double", bout?.log?.single()?.label())
        // A tail too short to be the double rules, as in damaged text, reads the same and keeps the ruleset.
        val shortTail = stored.lines().first() + " 2"
        assertEquals(counter, BoutState.fromText(stored.replaceFirst(stored.lines().first(), shortTail))?.settings?.ruleset)
    }

    @Test
    fun `a shared ruleset carries its double rules, and one without them keeps the form an earlier release reads`() {
        val ruleset = twoEach.copy(doubleLimit = 4, doubleLimitOn = true)

        assertEquals(SharedRulesetReading.Adds(ruleset), BoutState().readSharedRuleset(ruleset.sharedText()))
        assertEquals("HSR2 - false 180000000000 true 10 true Two%20each 2 4 true", ruleset.sharedText().lines().last())
        assertEquals("HSR1 - false 180000000000 true 10 true None", Ruleset("None").sharedText().lines().last())
        assertEquals(SharedRulesetReading.NotASharedRuleset, BoutState().readSharedRuleset("HSR2 - false 180000000000 true 10 true Two%20each 2 4"))
        assertEquals(SharedRulesetReading.NotASharedRuleset, BoutState().readSharedRuleset("HSR2 - false 180000000000 true 10 true Two%20each 10 4 true"))
    }
}
