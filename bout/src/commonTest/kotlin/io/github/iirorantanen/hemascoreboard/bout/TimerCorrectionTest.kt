package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TimerCorrectionTest {
    private val takeOff = RefereeAction.CorrectTimer(add = false)
    private val add = RefereeAction.CorrectTimer(add = true)

    /** A bout whose bout timer ran for [ran] and is paused. */
    private fun pausedAfter(ran: Duration, start: BoutState = BoutState()) =
        start.handle(RefereeAction.ToggleTimer).state.elapse(ran).state.handle(RefereeAction.ToggleTimer).state

    @Test
    fun `with the bout timer paused, a correction takes 5 seconds off or adds 5 seconds, and the bout timer stays paused`() {
        val paused = pausedAfter(30.seconds)

        val down = paused.handle(takeOff)
        val up = paused.handle(add)

        assertEquals(2.minutes + 25.seconds, down.state.timeRemaining)
        assertEquals(2.minutes + 35.seconds, up.state.timeRemaining)
        assertFalse(down.state.timerRunning)
        assertFalse(up.state.timerRunning)
        assertEquals(emptyList(), down.signals)
        assertEquals(emptyList(), up.signals)
    }

    @Test
    fun `a correction stops at 0 00 and at the bout length, where that step is unavailable`() {
        val nearZero = pausedAfter(2.minutes + 57.seconds)
        val atZero = nearZero.handle(takeOff).state
        val nearFull = pausedAfter(2.seconds)
        val atFull = nearFull.handle(add).state

        assertEquals(Duration.ZERO, atZero.timeRemaining)
        assertEquals(3.minutes, atFull.timeRemaining)
        assertFalse(atZero.timerCanBeCorrected(add = false))
        assertTrue(atZero.timerCanBeCorrected(add = true))
        assertFalse(atFull.timerCanBeCorrected(add = true))
        assertTrue(atFull.timerCanBeCorrected(add = false))
        assertEquals(atZero, atZero.handle(takeOff).state)
        assertEquals(atFull, atFull.handle(add).state)
    }

    @Test
    fun `no correction is offered while the bout timer runs or with it switched off`() {
        val running = BoutState().handle(RefereeAction.ToggleTimer).state.elapse(30.seconds).state
        val off = BoutState(Settings(timerOn = false))

        assertFalse(running.timerCanBeCorrected(add = false))
        assertFalse(running.timerCanBeCorrected(add = true))
        assertEquals(running, running.handle(takeOff).state)
        assertFalse(off.timerCanBeCorrected(add = false))
        assertFalse(off.timerCanBeCorrected(add = true))
        assertEquals(off, off.handle(takeOff).state)
    }

    @Test
    fun `a correction leaves the score, the point log, the doubles, the names, the hits entered and the sides as they are`() {
        val bout = pausedAfter(30.seconds, BoutState(Settings(ruleset = Ruleset.NORDIC_3_2, doublesOn = true)))
            .handle(RefereeAction.EnterHit(Fencer.RED, 3)).state
            .handle(RefereeAction.ConfirmExchange).state
            .handle(RefereeAction.RecordDouble).state
            .handle(RefereeAction.NameFencer(Fencer.BLUE, "Ann")).state
            .handle(RefereeAction.SwapSides).state
            .handle(RefereeAction.EnterHit(Fencer.BLUE, 2)).state

        val corrected = bout.handle(takeOff)

        assertEquals(bout.copy(timeRemaining = bout.timeRemaining - 5.seconds), corrected.state)
        assertEquals(emptyList(), corrected.signals)
    }

    @Test
    fun `undo after a correction takes back the last entry and leaves the corrected reading`() {
        val corrected = pausedAfter(30.seconds)
            .handle(RefereeAction.AwardPoint(Fencer.RED)).state
            .handle(RefereeAction.AwardPoint(Fencer.BLUE)).state
            .handle(takeOff).state

        val undone = corrected.handle(RefereeAction.Undo).state

        assertEquals(1, undone.log.size)
        assertEquals(0, undone.score(Fencer.BLUE))
        assertEquals(2.minutes + 25.seconds, undone.timeRemaining)
    }

    @Test
    fun `a correction to ten seconds or less shows the last exchange with no signal`() {
        val corrected = pausedAfter(2.minutes + 45.seconds).handle(takeOff)

        assertEquals(10.seconds, corrected.state.timeRemaining)
        assertTrue(corrected.state.inLastExchange)
        assertEquals(emptyList(), corrected.signals)
        assertEquals(emptyList(), corrected.state.handle(RefereeAction.ToggleTimer).state.elapse(1.seconds).signals)
    }

    @Test
    fun `a correction above ten seconds clears the last exchange, and its signal is given again at ten seconds`() {
        val inLast = pausedAfter(2.minutes + 52.seconds)
        val corrected = inLast.handle(add).state

        assertTrue(inLast.inLastExchange)
        assertEquals(13.seconds, corrected.timeRemaining)
        assertFalse(corrected.inLastExchange)

        val resumed = corrected.handle(RefereeAction.ToggleTimer).state
        assertEquals(emptyList(), resumed.elapse(2.seconds).signals)
        val atTen = resumed.elapse(2.seconds).state.elapse(1.seconds)

        assertEquals(listOf(Signal.LAST_EXCHANGE), atTen.signals)
        assertTrue(atTen.state.inLastExchange)
    }

    @Test
    fun `a bout timer at 0 00 corrected up reads 0 05, paused, and a tap starts it again`() {
        val atZero = BoutState().handle(RefereeAction.ToggleTimer).state.elapse(3.minutes).state

        val corrected = atZero.handle(add).state
        val started = corrected.handle(RefereeAction.ToggleTimer).state

        assertEquals(5.seconds, corrected.timeRemaining)
        assertFalse(corrected.timerRunning)
        assertTrue(corrected.inLastExchange)
        assertTrue(started.timerRunning)
    }

    @Test
    fun `a correction is offered after the point cap is reached`() {
        var bout = pausedAfter(30.seconds, BoutState(Settings(pointCap = 1)))
        bout = bout.handle(RefereeAction.AwardPoint(Fencer.RED)).state

        assertTrue(bout.timerCanBeCorrected(add = false))
        assertEquals(2.minutes + 25.seconds, bout.handle(takeOff).state.timeRemaining)
    }

    @Test
    fun `a correction makes a bout begun, so a settings change waits for the next new bout`() {
        val corrected = BoutState().handle(takeOff).state

        val changed = corrected.handle(RefereeAction.ChangeSettings(Settings(pointCap = 5))).state

        assertTrue(corrected.begun)
        assertEquals(Settings(), changed.settings)
        assertEquals(Settings(pointCap = 5), changed.nextSettings)
        assertEquals(2.minutes + 55.seconds, changed.timeRemaining)
    }

    @Test
    fun `a correction back to the full bout length with an empty point log leaves the bout not begun, and a waiting settings change applies`() {
        val waiting = pausedAfter(3.seconds)
            .handle(RefereeAction.ChangeSettings(Settings(boutLength = 2.minutes))).state

        val back = waiting.handle(add).state

        assertFalse(back.begun)
        assertEquals(Settings(boutLength = 2.minutes), back.settings)
        assertEquals(2.minutes, back.timeRemaining)
    }

    @Test
    fun `a waiting ruleset that scores differently clears the hits entered when a correction leaves the bout not begun`() {
        val waiting = pausedAfter(3.seconds, BoutState(Settings(ruleset = Ruleset.NORDIC_3_2)))
            .handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.POINTS_ONLY))).state
            .handle(RefereeAction.EnterHit(Fencer.RED, 3)).state

        val back = waiting.handle(add).state

        assertEquals(Ruleset.POINTS_ONLY, back.settings.ruleset)
        assertEquals(emptyMap(), back.hits)
    }

    @Test
    fun `a correction back to the full bout length with an entry in the point log keeps the bout begun`() {
        val bout = pausedAfter(3.seconds).handle(RefereeAction.AwardPoint(Fencer.RED)).state
            .handle(RefereeAction.ChangeSettings(Settings(boutLength = 2.minutes))).state

        val back = bout.handle(add).state

        assertTrue(back.begun)
        assertEquals(3.minutes, back.timeRemaining)
        assertEquals(1, back.score(Fencer.RED))
    }

    @Test
    fun `a corrected reading and the last exchange come back at the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(2.minutes + 40.seconds)
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.handle(takeOff)
        scoreboard.handle(takeOff)

        val nextLaunch = Scoreboard(store) {}.bout

        assertEquals(10.seconds, nextLaunch.timeRemaining)
        assertTrue(nextLaunch.inLastExchange)
    }
}
