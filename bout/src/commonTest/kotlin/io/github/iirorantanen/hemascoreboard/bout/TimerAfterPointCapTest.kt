package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TimerAfterPointCapTest {
    private val tap = RefereeAction.ToggleTimer

    /** A bout whose bout timer has run for 30 seconds and is running. */
    private fun running(settings: Settings) = BoutState(settings).handle(tap).state.elapse(30.seconds).state

    private fun award(bout: BoutState, vararg fencers: Fencer) = fencers.fold(bout) { b, f -> b.handle(RefereeAction.AwardPoint(f)).state }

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
    fun `under Nordic 3–2, once an exchange takes a score to the point cap, a tap leaves the bout timer paused with no signal`() {
        val bout = running(Settings(ruleset = Ruleset.NORDIC_3_2, pointCap = 3))
            .handle(RefereeAction.EnterHit(Fencer.RED, 3)).state
            .handle(RefereeAction.ConfirmExchange).state

        assertEquals(3, bout.score(Fencer.RED))
        assertCannotStart(bout)
    }

    @Test
    fun `under Nordic 3–2, a score past the point cap cannot have the bout timer started`() {
        val bout = running(Settings(ruleset = Ruleset.NORDIC_3_2, pointCap = 2))
            .handle(RefereeAction.EnterHit(Fencer.RED, 3)).state
            .handle(RefereeAction.ConfirmExchange).state

        assertEquals(3, bout.score(Fencer.RED))
        assertCannotStart(bout)
    }

    @Test
    fun `under Points only at 10–9 the bout timer cannot be started, and Blue can still be awarded a point to 10–10`() {
        val atTenNine = award(running(Settings()), *Array(9) { Fencer.BLUE }, *Array(10) { Fencer.RED })

        assertEquals(10, atTenNine.score(Fencer.RED))
        assertEquals(9, atTenNine.score(Fencer.BLUE))
        assertCannotStart(atTenNine)

        val atTenTen = award(atTenNine, Fencer.BLUE)
        assertEquals(10, atTenTen.score(Fencer.BLUE))
        assertCannotStart(atTenTen)
    }

    @Test
    fun `a deduction that takes every score below the point cap lets a tap start the bout timer`() {
        val capped = award(running(Settings(pointCap = 2)), Fencer.RED, Fencer.RED)

        val reopened = capped.handle(RefereeAction.DeductPoint(Fencer.RED)).state

        assertTrue(reopened.timerCanBeStarted)
        assertTrue(reopened.handle(tap).state.timerRunning)
    }

    @Test
    fun `an undo that takes every score below the point cap lets a tap start the bout timer`() {
        val capped = award(running(Settings(pointCap = 2)), Fencer.RED, Fencer.RED)

        val reopened = capped.handle(RefereeAction.Undo).state

        assertTrue(reopened.timerCanBeStarted)
        assertTrue(reopened.handle(tap).state.timerRunning)
    }

    @Test
    fun `with the point cap off, a tap starts the bout timer at any score`() {
        val paused = award(running(Settings(pointCap = 2, pointCapOn = false)), Fencer.RED, Fencer.RED, Fencer.RED).handle(tap).state

        assertTrue(paused.timerCanBeStarted)
        assertTrue(paused.handle(tap).state.timerRunning)
    }

    @Test
    fun `under hit points the bout timer cannot be started once a fencer has none left, until an undo gives some back`() {
        val ruleset = Ruleset("Health", hits = listOf(3, 2), hitPoints = true, pointCap = 3)
        val running = BoutState().handle(RefereeAction.SaveRuleset(ruleset)).state.handle(tap).state
        val noneLeft = running.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state.handle(RefereeAction.ConfirmExchange).state

        assertEquals(0, noneLeft.score(Fencer.BLUE))
        assertTrue(running.timerCanBeStarted)
        assertCannotStart(noneLeft)
        assertTrue(noneLeft.handle(RefereeAction.Undo).state.handle(tap).state.timerRunning)
    }

    @Test
    fun `below the point cap a tap pauses a running bout timer and starts it again`() {
        val bout = award(running(Settings()), Fencer.RED)

        val paused = bout.handle(tap).state

        assertTrue(bout.timerRunning)
        assertFalse(paused.timerRunning)
        assertTrue(paused.handle(tap).state.timerRunning)
    }

    @Test
    fun `a bout timer at 0 00 cannot be started`() {
        val atZero = running(Settings()).elapse(3.minutes).state

        assertEquals(Duration.ZERO, atZero.timeRemaining)
        assertCannotStart(atZero)
    }

    @Test
    fun `a bout read back with a score at the point cap cannot have its bout timer started`() {
        val capped = award(running(Settings(pointCap = 2)), Fencer.RED, Fencer.RED)

        val readBack = assertNotNull(BoutState.fromText(capped.toText()))

        assertCannotStart(readBack)
    }

    @Test
    fun `a correction stays offered after the point cap and does not make the bout timer startable`() {
        val capped = award(running(Settings(pointCap = 1)), Fencer.RED)

        val corrected = capped.handle(RefereeAction.CorrectTimer(add = true)).state

        assertTrue(capped.timerCanBeCorrected(add = true))
        assertCannotStart(corrected)
    }
}
