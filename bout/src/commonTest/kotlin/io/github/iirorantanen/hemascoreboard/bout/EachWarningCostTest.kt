package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val rising = Ruleset("Rising", warningCosts = listOf(0, 1, 2, 2), warningCostOn = true)
private val health = Ruleset("Health", hits = listOf(3, 2), hitPoints = true, pointCap = 3, warningCosts = listOf(2, 2, 2, 2), warningCostOn = true)

/** A bout not begun under [ruleset], saved and chosen, with the warnings switch on and the bout timer running. */
private fun under(ruleset: Ruleset): BoutState {
    val saved = BoutState(Settings(warningsOn = true)).handle(RefereeAction.SaveRuleset(ruleset)).state
    return saved.handle(RefereeAction.ToggleTimer).state
}

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private fun BoutState.points(red: Int) = then(*Array(red) { RefereeAction.AwardPoint(Fencer.RED) }, RefereeAction.AwardPoint(Fencer.BLUE))

private val redWarning = RefereeAction.RecordWarning(Fencer.RED)

class EachWarningCostTest {
    @Test
    fun `each warning takes its own cost, and each after the 3rd the last one, in one entry with one deduction signal`() {
        val bout = under(rising).points(9)

        val updates = generateSequence(bout.handle(redWarning)) { it.state.handle(redWarning) }.take(5).toList()

        assertEquals(listOf(9, 8, 6, 4, 2), updates.map { it.state.score(Fencer.RED) })
        assertEquals(listOf("Red warning", "Red warning −1", "Red warning −2", "Red warning −2", "Red warning −2"), updates.map { it.state.log.last().label() })
        assertEquals(bout.log.size + 5, updates.last().state.log.size)
        assertEquals(listOf(emptyList(), listOf(Signal.DEDUCTION), listOf(Signal.DEDUCTION), listOf(Signal.DEDUCTION), listOf(Signal.DEDUCTION)), updates.map { it.signals })
        assertEquals("Red warning, loses a point. Red 8, Blue 1", updates[0].state.announcement(redWarning, updates[1]))
        assertEquals("Red warning, loses 2 points. Red 6, Blue 1", updates[1].state.announcement(redWarning, updates[2]))
        assertEquals("Red warning, loses 2 points. Red 4, Blue 1", updates[2].state.announcement(redWarning, updates[3]))
    }

    @Test
    fun `one undo takes back a 2-point warning with both its points and one warning`() {
        val bout = under(rising).points(5).then(redWarning, redWarning, redWarning)

        val undone = bout.handle(RefereeAction.Undo)

        assertEquals(4, undone.state.score(Fencer.RED))
        assertEquals(2, undone.state.warnings(Fencer.RED))
        assertEquals("Undone: Red warning, loses 2 points. Red 4, Blue 1", bout.announcement(RefereeAction.Undo, undone))
    }

    @Test
    fun `a warning takes what the score allows, and at 0 nothing, unannounced and with no signal`() {
        val atOne = under(rising).points(2).then(redWarning, redWarning)

        val partly = atOne.handle(redWarning)
        val nothing = partly.state.handle(redWarning)

        assertEquals(0, partly.state.score(Fencer.RED))
        assertEquals("Red warning −1", partly.state.log.last().label())
        assertEquals(listOf(Signal.DEDUCTION), partly.signals)
        assertEquals("Red warning, loses a point. Red 0, Blue 1", atOne.announcement(redWarning, partly))
        assertEquals("Red warning", nothing.state.log.last().label())
        assertEquals(emptyList(), nothing.signals)
        assertNull(partly.state.announcement(redWarning, nothing))
        assertEquals(4, nothing.state.warnings(Fencer.RED))
        // Read back, each entry keeps what it took.
        assertEquals(listOf("Red warning", "Red warning −1", "Red warning −1", "Red warning"), BoutState.fromText(nothing.state.toText())!!.log.takeLast(4).map { it.label() })
        // Text where a warning's score rises takes nothing for it, rather than a cost below 0.
        val risen = BoutState.fromText(nothing.state.toText().replace(" 0 1 warning", " 5 1 warning"))!!
        assertEquals(0, risen.log.last().points)
        assertEquals("Undone: Red warning. Red 5, Blue 1", risen.announcement(RefereeAction.Undo, risen.handle(RefereeAction.Undo)))
    }

    @Test
    fun `under hit points a warning takes its cost in hit points, and taking the last ends the bout`() {
        val bout = under(health)

        val first = bout.handle(redWarning)
        val last = first.state.handle(redWarning)

        assertEquals(1, first.state.score(Fencer.RED))
        assertEquals("Red warning −2", first.state.log.last().label())
        assertEquals("Red warning, loses 2 hit points. Red 1, Blue 3", bout.announcement(redWarning, first))
        assertEquals(listOf(Signal.DEDUCTION, Signal.END_OF_BOUT), last.signals)
        assertFalse(last.state.timerRunning)
        assertEquals("Red warning, loses a hit point. Red 0, Blue 3. No hit points left", first.state.announcement(redWarning, last))
    }

    @Test
    fun `a 2-point warning at the point cap keeps the bout ended while it stands`() {
        val capped = under(rising.copy(pointCap = 3, warningCosts = listOf(2, 2, 2, 2))).then(RefereeAction.AwardPoint(Fencer.RED), RefereeAction.AwardPoint(Fencer.RED), RefereeAction.AwardPoint(Fencer.RED), redWarning)

        assertEquals(1, capped.score(Fencer.RED))
        assertTrue(capped.reachedPointCap)
        assertTrue(BoutState.fromText(capped.toText())!!.reachedPointCap)
    }

    @Test
    fun `all costs Free with the switch on behave as the switch off`() {
        val free = under(rising.copy(warningCosts = listOf(0, 0, 0, 0))).points(3)
        val off = under(rising.copy(warningCostOn = false)).points(3)

        val warned = listOf(free, off).map { it.then(redWarning, redWarning, redWarning, redWarning) }

        warned.forEach {
            assertEquals(3, it.score(Fencer.RED))
            assertEquals(List(4) { "Red warning" }, it.log.takeLast(4).map { entry -> entry.label() })
        }
        assertNull(free.then(redWarning).announcement(redWarning, free.then(redWarning).handle(redWarning)))
    }

    @Test
    fun `the editor steps each cost from Free to 9, says each, and other values save nothing`() {
        assertEquals(listOf(0, 9, 2, 2), rising.steppedWarningCost(1, 20).steppedWarningCost(0, -5).warningCosts)
        assertEquals(listOf(0, 1, 3, 1), rising.steppedWarningCost(2, 1).steppedWarningCost(3, -1).warningCosts)
        assertEquals(listOf("Free", "1 point", "2 points", "2 points"), (0..3).map { rising.warningCostText(it) })
        assertEquals(listOf("2 hit points", "1 hit point", "Free"), listOf(2, 1, 0).map { health.copy(warningCosts = listOf(it, 0, 0, 0)).warningCostText(0) })
        assertEquals(listOf("1st warning", "2nd warning", "3rd warning", "Each after"), WARNING_COST_NAMES)
        listOf(listOf(0, 1, 10, 1), listOf(-1, 1, 1, 1), listOf(1, 1, 1))
            .map { rising.copy(warningCosts = it) }
            .forEach { assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(it)).state, it.toString()) }
        val kept = rising.copy(warningCostOn = false)
        assertEquals(kept, BoutState().handle(RefereeAction.SaveRuleset(kept)).state.customRulesets.single())
    }

    @Test
    fun `the costs read back from the settings, a bout and the list of custom rulesets`() {
        val bout = under(rising).points(5).then(redWarning, redWarning, redWarning)

        val read = BoutState.fromText(bout.toText())

        assertEquals(bout.copy(timerRunning = false), read)
        assertEquals(rising, read?.settings?.ruleset)
        assertEquals(listOf(rising), BoutState.newBoutFromText(bout.toText())?.customRulesets)
        assertEquals("Red warning −2", read?.log?.last()?.label())
    }

    @Test
    fun `the earlier release's number word is the first warning that costs, and text without the costs reads as that release's`() {
        val words = { costs: List<Int> -> Ruleset("C", warningCosts = costs, warningCostOn = true).toWords().split(' ').dropLast(WARNING_LIMIT_WORDS + WARNING_LIMIT_ACROSS_BOUTS_WORDS + BELOW_ZERO_WORDS + LOSING_SCORE_WORDS).takeLast(6).joinToString(" ") }

        assertEquals("2 true 0 1 2 2", words(listOf(0, 1, 2, 2)))
        assertEquals("1 true 3 0 0 0", words(listOf(3, 0, 0, 0)))
        assertEquals("2 true 0 0 0 0", words(listOf(0, 0, 0, 0)))
        // That release reads only the 1st to the 3rd: a ruleset that costs from the 4th is written as near as it reads.
        assertEquals("3 true 0 0 0 2", words(listOf(0, 0, 0, 2)))
        val earlier = "- false 180000000000 true 10 true C 0 3 false 10 false 10"
        assertEquals(listOf(0, 0, 1, 1), readRuleset("$earlier 3 true".split(' ')).warningCosts)
        assertEquals(listOf(1, 1, 1, 1), readRuleset("$earlier 1 false".split(' ')).warningCosts)
        assertEquals(Ruleset("C"), readRuleset(earlier.split(' ')))
        listOf("0", "4").forEach { assertFailsWith<IllegalArgumentException>(it) { readRuleset("$earlier $it true 0 1 1 1".split(' ')) } }
        // A later release's words after the costs are read past.
        assertEquals(rising.copy(label = "C"), readRuleset("$earlier 2 true 0 1 2 2 later words".split(' ')))
    }

    @Test
    fun `a shared ruleset whose costs the earlier words do not say is marked HSR5 and reads back, and every other is shared as before`() {
        val keptOff = rising.copy(warningCostOn = false)
        val asBefore = rising.copy(warningCosts = listOf(0, 0, 1, 1))

        assertEquals("HSR5 - false 180000000000 true 10 true Rising 0 3 false 10 false 10 2 true 0 1 2 2", rising.sharedText().lines().last())
        assertEquals("HSR5 - false 180000000000 true 10 true Rising 0 3 false 10 false 10 2 false 0 1 2 2", keptOff.sharedText().lines().last())
        assertEquals("HSR4 - false 180000000000 true 10 true Rising 0 3 false 10 false 10 3 true", asBefore.sharedText().lines().last())
        assertEquals("HSR1 - false 180000000000 true 10 true Rising", Ruleset("Rising").sharedText().lines().last())
        listOf(rising, keptOff, asBefore, health, rising.copy(warningCosts = listOf(0, 0, 0, 0)))
            .forEach { assertEquals(SharedRulesetReading.Adds(it), BoutState().readSharedRuleset(it.sharedText()), it.toString()) }
    }
}
