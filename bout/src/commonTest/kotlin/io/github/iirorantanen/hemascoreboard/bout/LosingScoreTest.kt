package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val losing = Ruleset("Losing", belowZero = true, losingScoreOn = true)
private val losingHits = Ruleset("Losing hits", hits = listOf(3, 2), belowZero = true, losingScoreOn = true)

/** A bout not begun under [ruleset], saved and chosen, with the warnings, doubles and volume buttons switches on. */
private fun under(ruleset: Ruleset): BoutState =
    BoutState(Settings(warningsOn = true, doublesOn = true, volumeButtonsOn = true)).handle(RefereeAction.SaveRuleset(ruleset)).state

/** A scoreboard out of simple mode, which plays Points only, with [ruleset] saved and chosen. */
private fun scoreboard(ruleset: Ruleset, store: InMemoryBoutStore = InMemoryBoutStore()) = Scoreboard(store) {}.apply {
    handle(RefereeAction.ChangeSettings(Settings()))
    handle(RefereeAction.SaveRuleset(ruleset))
}

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private val deductBlue = RefereeAction.DeductPoint(Fencer.BLUE)

/** Red at 2 and Blue at −2, the bout timer running. */
private fun BoutState.redTwoBlueMinusTwo() =
    then(RefereeAction.ToggleTimer, RefereeAction.AwardPoint(Fencer.RED), RefereeAction.AwardPoint(Fencer.RED), deductBlue, deductBlue)

class LosingScoreTest {
    @Test
    fun `a new ruleset and the built-in ones have the losing score off at −3, and the editor steps it from −1 to −9`() {
        assertEquals(-3, Ruleset("New").losingScore)
        assertFalse(Ruleset("New").losingScoreOn)
        Ruleset.builtIn.values.forEach { assertFalse(it.losingScoreOn) }
        assertEquals("−3", losing.losingScoreText)
        assertEquals("A fencer loses at −3", losing.losingScoreDescription)
        assertEquals(-4, losing.stepped(losingScoreSteps = -1).losingScore)
        assertEquals(-2, losing.stepped(losingScoreSteps = 1).losingScore)
        assertEquals(-9, losing.copy(losingScore = -9).stepped(losingScoreSteps = -1).losingScore)
        assertEquals(-1, losing.copy(losingScore = -1).stepped(losingScoreSteps = 1).losingScore)
        assertEquals(-9..-1, LOSING_SCORES)
    }

    @Test
    fun `switching scores below 0 off, or choosing hit points, switches the losing score off and keeps its value`() {
        val kept = losingHits.copy(losingScore = -5)

        assertEquals(kept.copy(belowZero = false, losingScoreOn = false), kept.withBelowZero(false))
        assertEquals(kept.copy(losingScoreOn = false), kept.withBelowZero(false).withBelowZero(true))
        assertFalse(kept.withWay(Way.HIT_POINTS).losingScoreOn)
        assertEquals(-5, kept.withWay(Way.HIT_POINTS).losingScore)
        assertTrue(kept.withWay(Way.EACH_HIT_COUNTS).losingScoreOn)
        // Switched on without scores below 0, the ruleset is not saved.
        val without = Ruleset("Without", losingScoreOn = true)
        // Nor is one with a losing score outside −1 to −9.
        listOf(without, losing.copy(losingScore = 0), losing.copy(losingScore = -10)).forEach {
            assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(it)).state, "$it")
        }
        assertEquals(losing, under(losing).customRulesets.single())
    }

    @Test
    fun `a deduction from Blue at −2 gives the deduction signal, then the end, stops the bout timer and says the losing score was reached`() {
        val bout = under(losing).redTwoBlueMinusTwo()
        assertTrue(bout.timerRunning)

        val update = bout.handle(deductBlue)

        assertEquals(listOf(Signal.DEDUCTION, Signal.END_OF_BOUT), update.signals)
        assertTrue(Signal.END_OF_BOUT.sounded)
        assertFalse(update.state.timerRunning)
        assertEquals(-3, update.state.score(Fencer.BLUE))
        assertEquals("Blue loses a point. Red 2, Blue −3. Losing score reached", bout.announcement(deductBlue, update))
    }

    @Test
    fun `after the losing score no point, hit or double is entered, the volume buttons do nothing, and a deduction and a warning are still recorded`() {
        val ended = under(losing).redTwoBlueMinusTwo().then(deductBlue)
        val endedHits = under(losingHits).then(deductBlue, deductBlue, deductBlue)

        listOf(RefereeAction.AwardPoint(Fencer.RED), RefereeAction.AwardPoint(Fencer.BLUE), RefereeAction.RecordDouble, RefereeAction.ToggleTimer).forEach {
            assertEquals(BoutUpdate(ended, emptyList()), ended.handle(it), "$it")
        }
        assertFalse(ended.timerCanBeStarted)
        assertFalse(ended.doubleCanBeRecorded)
        assertEquals(ended, ended.then(RefereeAction.AwardPoint(ended.fencerFor(VolumeButton.UP, 0)!!)))
        assertFalse(endedHits.hitsCanBeEntered)
        assertEquals(endedHits, endedHits.then(RefereeAction.EnterHit(Fencer.RED, 3)))

        val deducted = ended.handle(RefereeAction.DeductPoint(Fencer.RED))
        assertEquals(listOf(Signal.DEDUCTION), deducted.signals)
        assertEquals(1, deducted.state.score(Fencer.RED))
        val warned = ended.handle(RefereeAction.RecordWarning(Fencer.RED))
        assertEquals(ended.log.size + 1, warned.state.log.size)
        assertEquals(emptyList(), warned.signals)
        assertFalse(deducted.state.timerCanBeStarted)
    }

    @Test
    fun `the deduction that reaches the losing score clears the hits entered, and undo does not bring them back`() {
        val bout = under(losingHits).then(deductBlue, deductBlue, RefereeAction.EnterHit(Fencer.RED, 3))
        assertEquals(mapOf(Fencer.RED to 3), bout.hits)

        val ended = bout.then(deductBlue)

        assertEquals(emptyMap(), ended.hits)
        assertEquals(emptyMap(), ended.then(RefereeAction.Undo).hits)
    }

    @Test
    fun `undoing that deduction opens the bout again with the bout timer paused, and a tap then starts it`() {
        val ended = under(losing).redTwoBlueMinusTwo().then(deductBlue)

        val undone = ended.then(RefereeAction.Undo)

        assertEquals(-2, undone.score(Fencer.BLUE))
        assertFalse(undone.timerRunning)
        assertTrue(undone.timerCanBeStarted)
        assertTrue(undone.then(RefereeAction.ToggleTimer).timerRunning)
        assertTrue(undone.pointCanBeAwarded(Fencer.RED))
    }

    @Test
    fun `reaching the losing score in a bout already ended at the point cap or the double limit gives no second end`() {
        val capped = under(losing.copy(pointCap = 1)).then(RefereeAction.AwardPoint(Fencer.RED), deductBlue, deductBlue)
        val doubled = under(losing.copy(doubleLimit = 1, doubleLimitOn = true)).then(RefereeAction.RecordDouble, deductBlue, deductBlue)

        listOf(capped, doubled).forEach {
            assertEquals(listOf(Signal.DEDUCTION), it.handle(deductBlue).signals)
        }
    }

    @Test
    fun `with the losing score off, or scores below 0 off, a deduction to −3 ends nothing`() {
        val off = under(losing.copy(losingScoreOn = false)).redTwoBlueMinusTwo()

        val update = off.handle(deductBlue)

        assertEquals(listOf(Signal.DEDUCTION), update.signals)
        assertTrue(update.state.timerRunning)
        assertEquals(-3, update.state.score(Fencer.BLUE))
        assertTrue(update.state.pointCanBeAwarded(Fencer.RED))
        assertEquals("Blue loses a point. Red 2, Blue −3", off.announcement(deductBlue, update))
        assertFalse(under(Ruleset("Stops")).pointCanBeDeducted(Fencer.BLUE))
    }

    @Test
    fun `a warning whose cost takes the score past the losing score ends the bout, and the score is not stopped at it`() {
        val costly = losing.copy(warningCostOn = true, warningCosts = listOf(2, 2, 2, 2))
        val bout = under(costly).then(RefereeAction.ToggleTimer, deductBlue, deductBlue)
        val warning = RefereeAction.RecordWarning(Fencer.BLUE)

        val update = bout.handle(warning)

        assertEquals(listOf(Signal.DEDUCTION, Signal.END_OF_BOUT), update.signals)
        assertEquals(-4, update.state.score(Fencer.BLUE))
        assertFalse(update.state.timerRunning)
        assertEquals("Blue warning, loses 2 points. Red 0, Blue −4. Losing score reached", bout.announcement(warning, update))
    }

    @Test
    fun `a pool bout ended −3 to 1 counts as won by the fencer at 1`() {
        val scoreboard = scoreboard(losing).apply {
            startPool(listOf("Anna", "Bertil", "Cecilia"), 1)
            openPoolBout(0)
            handle(RefereeAction.AwardPoint(Fencer.BLUE))
            repeat(3) { handle(RefereeAction.DeductPoint(Fencer.RED)) }
        }
        val names = scoreboard.bout.names
        assertFalse(scoreboard.bout.pointCanBeAwarded(Fencer.BLUE))

        scoreboard.recordScore()

        val pool = scoreboard.pool!!
        assertEquals(PoolRow(names.getValue(Fencer.RED), won = 0, tied = 0, lost = 1, scored = -3, received = 1), pool.table.first { it.name == names[Fencer.RED] })
        assertEquals(PoolRow(names.getValue(Fencer.BLUE), won = 1, tied = 0, lost = 0, scored = 1, received = -3), pool.table.first { it.name == names[Fencer.BLUE] })
    }

    @Test
    fun `an elimination bout ended at the losing score sends the higher score on`() {
        val scoreboard = scoreboard(losing).apply {
            startPool((1..6).map { "Fencer $it" }, pools = 2)
            tournament!!.pools.forEachIndexed { pool, it ->
                it.order.indices.forEach { place ->
                    openPoolBout(place, pool)
                    handle(RefereeAction.AwardPoint(Fencer.RED))
                    recordScore()
                }
            }
            handle(RefereeAction.NewBout)
            startElimination(4)
            openEliminationBout(1)
            repeat(3) { handle(RefereeAction.DeductPoint(Fencer.BLUE)) }
        }
        val elimination = scoreboard.tournament!!.elimination!!
        val red = elimination.entrants(1).getValue(Fencer.RED)

        scoreboard.recordScore()

        assertEquals(mapOf(1 to mapOf(Fencer.RED to 0, Fencer.BLUE to -3)), scoreboard.tournament!!.elimination!!.scores)
        // The winner of bout 1 is Blue in the final, as EliminationTest has it.
        assertEquals(red, scoreboard.tournament!!.elimination!!.entrants(3)[Fencer.BLUE])
    }

    @Test
    fun `a ruleset with the losing score on at −5 reads back from the settings, a bout and the list of custom rulesets`() {
        val five = losing.copy(losingScore = -5)
        val store = InMemoryBoutStore()
        val scoreboard = scoreboard(five, store)
        scoreboard.handle(deductBlue)
        val bout = scoreboard.bout

        assertEquals(bout.copy(timerRunning = false), BoutState.fromText(bout.toText()))
        assertEquals(listOf(five), BoutState.newBoutFromText(bout.toText())?.customRulesets)
        assertEquals(bout.settings, readSettings(bout.settings.toText()))
        assertEquals(five, Scoreboard(store) {}.bout.settings.ruleset)
    }

    @Test
    fun `the losing score is two words after scores below 0, text without them reads off at −3, and an earlier reader reads past them`() {
        val five = losing.copy(losingScore = -5)
        val words = five.toWords().split(' ')

        assertEquals(listOf("true", "-5", "true"), words.takeLast(3))
        assertEquals(five.copy(losingScore = -3, losingScoreOn = false), readRuleset(words.dropLast(2)))
        assertEquals(five, readRuleset(words + "later"))
        // Settings that stop before the two words, as v1.8 and every build before this change wrote them, read as off at −3.
        val settings = Settings(ruleset = five)
        assertEquals(settings.copy(ruleset = five.copy(losingScore = -3, losingScoreOn = false)), readSettings(settings.toText().split(' ').dropLast(2).joinToString(" ")))
    }

    @Test
    fun `a shared ruleset with the losing score on, or off at another value than −3, is marked HSR9, and any other is shared as before`() {
        val text = losing.sharedText().lines().last()

        assertEquals("HSR9 - false 180000000000 true 10 true Losing 0 3 false 10 false 10 2 false 0 1 1 1 3 false false 3 false true -3 true", text)
        assertEquals(SharedRulesetReading.Adds(losing), BoutState().readSharedRuleset(losing.sharedText()))
        val keptOff = Ruleset("Kept", losingScore = -5)
        assertTrue(keptOff.sharedText().lines().last().startsWith("HSR9 "), keptOff.sharedText())
        assertEquals(SharedRulesetReading.Adds(keptOff), BoutState().readSharedRuleset(keptOff.sharedText()))
        assertEquals(
            "HSR8 - false 180000000000 true 10 true Below 0 3 false 10 false 10 2 false 0 1 1 1 3 false false 3 false true",
            Ruleset("Below", belowZero = true).sharedText().lines().last(),
        )
        assertEquals("HSR1 - false 180000000000 true 10 true Plain", Ruleset("Plain").sharedText().lines().last())
        assertEquals(SharedRulesetReading.NeedsNewerRelease, BoutState().readSharedRuleset(text.replace("HSR9", "HSR11")))
    }
}
