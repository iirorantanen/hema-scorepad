package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private val fromSecond = Ruleset("Costly", warningCostOn = true)
private val health = Ruleset("Health", hits = listOf(3, 2), hitPoints = true, pointCap = 2, warningCostOn = true)

/** A bout not begun under [ruleset], saved and chosen, with the warnings and doubles switches on and the bout timer running. */
private fun under(ruleset: Ruleset, settings: Settings = Settings()): BoutState {
    val saved = BoutState(settings.copy(warningsOn = true, doublesOn = true)).handle(RefereeAction.SaveRuleset(ruleset)).state
    return saved.handle(RefereeAction.ToggleTimer).state
}

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private val redPoint = RefereeAction.AwardPoint(Fencer.RED)
private val redWarning = RefereeAction.RecordWarning(Fencer.RED)

class WarningCostTest {
    @Test
    fun `from the 2nd warning, the first changes no score and the second takes a point in one entry, with the deduction signal`() {
        val bout = under(fromSecond).then(redPoint, redPoint, RefereeAction.AwardPoint(Fencer.BLUE))

        val first = bout.handle(redWarning)
        val second = first.state.handle(redWarning)

        assertEquals(emptyList(), first.signals)
        assertEquals(2, first.state.score(Fencer.RED))
        assertEquals("Red warning", first.state.log.last().label())
        assertEquals(listOf(Signal.DEDUCTION), second.signals)
        assertEquals(1, second.state.score(Fencer.RED))
        assertEquals(1, second.state.score(Fencer.BLUE))
        assertEquals(first.state.log.size + 1, second.state.log.size)
        assertEquals("Red warning −1", second.state.log.last().label())
        assertEquals(2, second.state.warnings(Fencer.RED))
        assertEquals("Red warning, loses a point. Red 1, Blue 1", first.state.announcement(redWarning, second))
        assertNull(bout.announcement(redWarning, first))
    }

    @Test
    fun `the cost counts each fencer's own warnings, and from the 1st or 3rd as set`() {
        val bout = under(fromSecond.copy(warningCostFrom = 3)).then(redPoint, redPoint, redPoint, RefereeAction.AwardPoint(Fencer.BLUE))
            .then(RefereeAction.RecordWarning(Fencer.BLUE), redWarning, redWarning, redWarning)
        val fromFirst = under(fromSecond.copy(warningCostFrom = 1)).then(redPoint, redWarning)

        assertEquals(2, bout.score(Fencer.RED))
        assertEquals(1, bout.score(Fencer.BLUE))
        assertEquals(0, fromFirst.score(Fencer.RED))
    }

    @Test
    fun `one undo takes back the warning and its point, and a later warning keeps the cost it had`() {
        val bout = under(fromSecond).then(redPoint, redPoint, redPoint, redWarning, redWarning)

        val undone = bout.handle(RefereeAction.Undo)

        assertEquals(3, undone.state.score(Fencer.RED))
        assertEquals(1, undone.state.warnings(Fencer.RED))
        assertEquals("Undone: Red warning, loses a point. Red 3, Blue 0", bout.announcement(RefereeAction.Undo, undone))
        assertEquals(listOf("Red warning", "Red warning −1", "Red warning −1"), bout.then(redWarning).log.takeLast(3).map { it.label() })
    }

    @Test
    fun `under hit points it takes a hit point, and the last one ends the bout with the end-of-bout signal`() {
        val bout = under(health).then(redWarning)

        val first = bout.handle(redWarning)
        val last = first.state.handle(redWarning)

        assertEquals(1, first.state.score(Fencer.RED))
        assertEquals("Red warning −1", first.state.log.last().label())
        assertEquals("Red warning, loses a hit point. Red 1, Blue 2", bout.announcement(redWarning, first))
        assertEquals(listOf(Signal.DEDUCTION, Signal.END_OF_BOUT), last.signals)
        assertTrue(Signal.END_OF_BOUT.sounded)
        assertFalse(last.state.timerRunning)
        assertEquals("Red warning, loses a hit point. Red 0, Blue 2. No hit points left", first.state.announcement(redWarning, last))
    }

    @Test
    fun `at a score of 0 the warning is recorded and counts, takes nothing, reads as a warning and gives no signal`() {
        val update = under(fromSecond).then(redWarning).handle(redWarning)

        assertEquals(emptyList(), update.signals)
        assertEquals(0, update.state.score(Fencer.RED))
        assertEquals(2, update.state.warnings(Fencer.RED))
        assertEquals("Red warning", update.state.log.last().label())
        assertNull(under(fromSecond).then(redWarning).announcement(redWarning, update))
    }

    @Test
    fun `after the point cap or the double limit has ended the bout, a warning that costs a point takes it and the bout stays ended`() {
        val atCap = under(fromSecond.copy(pointCap = 2)).then(redPoint, redPoint, redWarning)
        val atLimit = under(fromSecond.copy(doubleLimit = 1, doubleLimitOn = true, doublePoints = 1)).then(RefereeAction.RecordDouble, redWarning)

        val capped = atCap.handle(redWarning)
        val limited = atLimit.handle(redWarning)

        assertEquals(listOf(Signal.DEDUCTION), capped.signals)
        assertEquals(1, capped.state.score(Fencer.RED))
        // The warned fencer was the one at the cap, and the bout stays ended, as it reads back.
        assertTrue(capped.state.reachedPointCap)
        assertFalse(capped.state.timerCanBeStarted)
        assertTrue(BoutState.fromText(capped.state.toText())!!.reachedPointCap)
        val blueWarning = RefereeAction.RecordWarning(Fencer.BLUE)
        val blueCapped = under(fromSecond.copy(pointCap = 2)).then(RefereeAction.AwardPoint(Fencer.BLUE), RefereeAction.AwardPoint(Fencer.BLUE), blueWarning, blueWarning)
        assertEquals(1, blueCapped.score(Fencer.BLUE))
        assertTrue(blueCapped.reachedPointCap)
        assertEquals(listOf(Signal.DEDUCTION), limited.signals)
        assertEquals(0, limited.state.score(Fencer.RED))
        assertTrue(limited.state.reachedDoubleLimit)
        assertFalse(limited.state.timerCanBeStarted)
    }

    @Test
    fun `with the cost off a warning behaves as before, and with the warnings switch off none is recorded`() {
        val free = under(fromSecond.copy(warningCostOn = false)).then(redPoint, redWarning, redWarning)
        val switchedOff = BoutState().handle(RefereeAction.SaveRuleset(fromSecond)).state.then(redPoint)

        assertEquals(1, free.score(Fencer.RED))
        assertEquals(listOf("Red warning", "Red warning"), free.log.takeLast(2).map { it.label() })
        assertEquals(fromSecond, switchedOff.settings.ruleset)
        assertFalse(switchedOff.settings.warningsOn)
        assertEquals(switchedOff, switchedOff.then(redWarning, redWarning))
    }

    @Test
    fun `with the pause switch on, a warning that costs a point pauses the bout timer`() {
        val bout = under(fromSecond, Settings(pauseOn = true)).then(redPoint, redWarning, RefereeAction.ToggleTimer)

        assertTrue(bout.timerRunning)
        assertFalse(bout.handle(redWarning).state.timerRunning)
    }

    @Test
    fun `the built-in rulesets have no cost, and a copy of one starts with it off at the 2nd`() {
        Ruleset.builtIn.values.forEach { assertFalse(it.warningCostOn) }
        val copied = Ruleset.NORDIC_3_2.copy(label = "Copy")
        assertFalse(copied.warningCostOn)
        assertEquals(2, copied.warningCostFrom)
    }

    @Test
    fun `the editor steps the warning from the 1st to the 3rd, says it, keeps it while off, and other values save nothing`() {
        assertEquals(1, fromSecond.stepped(warningCostSteps = -5).warningCostFrom)
        assertEquals(3, fromSecond.stepped(warningCostSteps = 5).warningCostFrom)
        assertEquals(listOf("From the 1st warning", "From the 2nd warning", "From the 3rd warning"), (1..3).map { fromSecond.copy(warningCostFrom = it).warningCostText })
        listOf(fromSecond.copy(warningCostFrom = 0), fromSecond.copy(warningCostFrom = 4))
            .forEach { assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(it)).state, it.toString()) }
        val kept = fromSecond.copy(warningCostOn = false, warningCostFrom = 3)
        assertEquals(kept, BoutState().handle(RefereeAction.SaveRuleset(kept)).state.customRulesets.single())
    }

    @Test
    fun `a ruleset with the cost reads back from the settings, a bout brought back and the list of custom rulesets`() {
        val ruleset = fromSecond.copy(warningCostFrom = 1)
        val bout = under(ruleset, Settings(pauseOn = true)).then(redPoint, redPoint, redWarning, RefereeAction.AwardPoint(Fencer.BLUE))

        val read = BoutState.fromText(bout.toText())

        assertEquals(bout.copy(timerRunning = false), read)
        assertEquals(ruleset, read?.settings?.ruleset)
        assertEquals(listOf(ruleset), read?.customRulesets)
        assertEquals(listOf(ruleset), BoutState.newBoutFromText(bout.toText())?.customRulesets)
        assertEquals("Red warning −1", read?.log?.get(2)?.label())
    }

    @Test
    fun `text written before the cost reads back with it off at the 2nd, and a reader before it reads past its words`() {
        val counter = Ruleset("Counter", hits = listOf(3, 2))
        val stored = "180000000000 true 10 true CUSTOM false false true false 3,2 false 180000000000 true 10 true Counter STANDARD true 0 3 false false true false 10 false 10\n" +
            "180000000000 true 10 true CUSTOM false false true false 3,2 false 180000000000 true 10 true Counter STANDARD true 0 3 false false true false 10 false 10\n" +
            "180000000000 false false\n" +
            "ruleset 3,2 false 180000000000 true 10 true Counter 0 3 false 10 false 10"

        val bout = BoutState.fromText(stored)

        assertEquals(counter, bout?.settings?.ruleset)
        assertEquals(listOf(counter), bout?.customRulesets)
        // The two words follow every word a release before them writes.
        assertEquals("3,2 false 180000000000 true 10 true Counter 0 3 false 10 false 10 3 true", counter.copy(warningCostOn = true, warningCostFrom = 3).toWords())
        assertTrue(Settings(ruleset = counter.copy(warningCostOn = true)).toText().endsWith("false false false 10 false 10 2 true"))
    }

    @Test
    fun `a shared ruleset with the cost on, or off at another warning, is marked HSR4 and reads back, and one off at the 2nd is shared as before`() {
        val off = fromSecond.copy(warningCostOn = false, warningCostFrom = 3)
        val plain = fromSecond.copy(warningCostOn = false)

        assertEquals("HSR4 - false 180000000000 true 10 true Costly 0 3 false 10 false 10 2 true", fromSecond.sharedText().lines().last())
        assertEquals("HSR4 - false 180000000000 true 10 true Costly 0 3 false 10 false 10 3 false", off.sharedText().lines().last())
        assertEquals("HSR1 - false 180000000000 true 10 true Costly", plain.sharedText().lines().last())
        listOf(fromSecond, off, plain, Ruleset("Every rule", hits = listOf(3, 2), hitPoints = true, doubleLimitOn = true, exchangeLimitOn = true, lastExchange = 20.seconds, warningCostOn = true))
            .forEach { assertEquals(SharedRulesetReading.Adds(it), BoutState().readSharedRuleset(it.sharedText()), it.toString()) }
        assertEquals(SharedRulesetReading.NotASharedRuleset, BoutState().readSharedRuleset("HSR4 - false 180000000000 true 10 true Costly 0 3 false 10 false 10 4 true"))
    }

    @Test
    fun `a kept result keeps the score after the cost and counts the warning that cost it`() {
        val bout = under(fromSecond).then(redPoint, redPoint, redWarning, redWarning)

        val result = bout.result(Instant.fromEpochMilliseconds(0))

        assertEquals(mapOf(Fencer.RED to 1, Fencer.BLUE to 0), result.scores)
        assertEquals(mapOf(Fencer.RED to 2, Fencer.BLUE to 0), result.warnings)
    }
}
