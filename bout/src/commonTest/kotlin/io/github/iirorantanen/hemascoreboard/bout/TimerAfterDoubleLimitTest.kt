package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TimerAfterDoubleLimitTest {
    private val tap = RefereeAction.ToggleTimer
    private val threeDoubles = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)

    /** A bout under [ruleset], saved and chosen, with the doubles switch on, whose bout timer has run for 30 seconds and is running. */
    private fun running(ruleset: Ruleset, settings: Settings = Settings()) = BoutState(settings.copy(doublesOn = true))
        .handle(RefereeAction.SaveRuleset(ruleset)).state
        .handle(tap).state.elapse(30.seconds).state

    private fun BoutState.then(vararg actions: RefereeAction) = actions.fold(this) { bout, action -> bout.handle(action).state }

    private fun BoutState.doubles(times: Int) = then(*Array(times) { RefereeAction.RecordDouble })

    /** A tap leaves the bout as it was and gives no signal, and time passing changes nothing. */
    private fun assertCannotStart(bout: BoutState) {
        assertFalse(bout.timerRunning)
        assertFalse(bout.timerCanBeStarted)
        val tapped = bout.handle(tap)
        assertEquals(bout, tapped.state)
        assertEquals(emptyList(), tapped.signals)
        assertEquals(bout, tapped.state.elapse(3.minutes).state)
    }

    @Test
    fun `under a double limit of 3, after the third double a tap leaves the bout timer paused with no signal`() {
        val ended = running(threeDoubles).doubles(3)

        assertTrue(ended.reachedDoubleLimit)
        assertCannotStart(ended)
    }

    @Test
    fun `with the point cap off, the bout timer cannot be started after the double limit`() {
        assertCannotStart(running(threeDoubles.copy(pointCapOn = false)).doubles(3))
    }

    @Test
    fun `under hit points the bout timer cannot be started after the double limit`() {
        val ruleset = Ruleset("Health", hits = listOf(3, 2), hitPoints = true, doubleLimit = 3, doubleLimitOn = true)

        assertCannotStart(running(ruleset).doubles(3))
    }

    @Test
    fun `a deduction made after the double limit leaves the bout timer unstartable`() {
        assertCannotStart(running(threeDoubles).doubles(3).then(RefereeAction.DeductPoint(Fencer.RED)))
    }

    @Test
    fun `undoing the double that reached the double limit lets a tap start the bout timer`() {
        val reopened = running(threeDoubles).doubles(3).then(RefereeAction.Undo)

        assertTrue(reopened.timerCanBeStarted)
        assertTrue(reopened.handle(tap).state.timerRunning)
    }

    @Test
    fun `undoing the double that reached the double limit while a score is still at the point cap leaves the bout timer unstartable`() {
        val atCap = running(Ruleset("One double", pointCap = 2, doubleLimit = 1, doubleLimitOn = true))
            .then(RefereeAction.AwardPoint(Fencer.RED), RefereeAction.AwardPoint(Fencer.RED))
        val bothReached = atCap.doubles(1)

        assertTrue(bothReached.reachedDoubleLimit)
        assertCannotStart(bothReached.then(RefereeAction.Undo))
    }

    @Test
    fun `with the double limit off, a tap starts the bout timer after any number of doubles`() {
        val paused = running(threeDoubles.copy(doubleLimitOn = false)).doubles(5).then(tap)

        assertFalse(paused.timerRunning)
        assertTrue(paused.timerCanBeStarted)
        assertTrue(paused.handle(tap).state.timerRunning)
    }

    @Test
    fun `a correction stays offered after the double limit and does not make the bout timer startable`() {
        val ended = running(threeDoubles).doubles(3)

        assertTrue(ended.timerCanBeCorrected(add = true))
        assertCannotStart(ended.then(RefereeAction.CorrectTimer(add = true)))
    }

    @Test
    fun `a count-up bout timer cannot be started after the double limit`() {
        val ended = running(threeDoubles, Settings(countUpOn = true)).doubles(3)

        assertTrue(ended.settings.countUpOn)
        assertCannotStart(ended)
    }

    @Test
    fun `a bout read back with the doubles at the double limit cannot have its bout timer started`() {
        assertCannotStart(assertNotNull(BoutState.fromText(running(threeDoubles).doubles(3).toText())))
    }
}
