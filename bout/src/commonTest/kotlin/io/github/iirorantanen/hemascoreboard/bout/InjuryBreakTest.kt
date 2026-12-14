package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** A scoreboard that keeps every announcement it makes and every signal it gives, on a store a next launch can read. */
private class Watched {
    val store = InMemoryBoutStore()
    val said = mutableListOf<String>()
    val signals = mutableListOf<Signal>()
    val scoreboard = Scoreboard(store, announce = { said += it }) { signals += it }
}

class InjuryBreakTest {
    @Test
    fun `an injury break counts down from 5 minutes, apart from the paused bout timer`() {
        val watched = Watched()
        val scoreboard = watched.scoreboard
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(10.seconds)
        scoreboard.handle(RefereeAction.ToggleTimer)

        scoreboard.startInjuryBreak()
        val started = scoreboard.injuryBreak
        val bout = scoreboard.elapse(1.minutes)

        assertEquals(5.minutes, started)
        assertEquals(4.minutes, scoreboard.injuryBreak)
        assertFalse(bout.timerRunning)
        assertEquals(2.minutes + 50.seconds, bout.timeRemaining)
        assertEquals(emptyList(), watched.signals)
    }

    @Test
    fun `starting an injury break again while one runs leaves its countdown as it is`() {
        val running = Watched().scoreboard.apply { handle(RefereeAction.ToggleTimer) }
        val scoreboard = Watched().scoreboard
        scoreboard.startInjuryBreak()
        scoreboard.elapse(1.minutes)

        running.startInjuryBreak()
        scoreboard.startInjuryBreak()

        assertNull(running.injuryBreak)
        assertEquals(4.minutes, scoreboard.injuryBreak)
    }

    @Test
    fun `an injury break can be started with the bout timer paused, at 0_00 or switched off, and not while it runs`() {
        val running = Watched().scoreboard.apply { handle(RefereeAction.ToggleTimer) }
        val atZero = Watched().scoreboard.apply {
            handle(RefereeAction.ToggleTimer)
            elapse(3.minutes)
        }
        val off = Watched().scoreboard.apply { handle(RefereeAction.ChangeSettings(Settings(timerOn = false))) }

        running.startInjuryBreak()
        atZero.startInjuryBreak()
        off.startInjuryBreak()

        assertFalse(running.bout.injuryBreakCanBeStarted)
        assertNull(running.injuryBreak)
        assertEquals(5.minutes, atZero.injuryBreak)
        assertEquals(5.minutes, off.injuryBreak)
    }

    @Test
    fun `ending an injury break early gives no signal and no announcement, and the bout timer stays paused`() {
        val watched = Watched()
        val scoreboard = watched.scoreboard
        scoreboard.startInjuryBreak()
        scoreboard.elapse(1.minutes)

        scoreboard.endInjuryBreak()
        val after = scoreboard.elapse(5.minutes)

        assertNull(scoreboard.injuryBreak)
        assertFalse(after.timerRunning)
        assertEquals(3.minutes, after.timeRemaining)
        assertEquals(emptyList(), watched.signals)
        assertEquals(emptyList(), watched.said)
    }

    @Test
    fun `an injury break that runs out gives its signal once and says it is over`() {
        val watched = Watched()
        val scoreboard = watched.scoreboard
        scoreboard.startInjuryBreak()

        scoreboard.elapse(4.minutes + 59.seconds)
        val before = watched.signals.toList()
        scoreboard.elapse(2.seconds)
        scoreboard.elapse(1.minutes)

        assertEquals(emptyList(), before)
        assertNull(scoreboard.injuryBreak)
        assertEquals(listOf(Signal.END_OF_INJURY_BREAK), watched.signals)
        assertEquals(listOf(INJURY_BREAK_OVER), watched.said)
    }

    @Test
    fun `the end of an injury break is two long pulses, each as long as the last exchange's, flashed and sounded`() {
        val signal = Signal.END_OF_INJURY_BREAK

        assertEquals(3, signal.rhythm.size)
        assertEquals(Signal.LAST_EXCHANGE.rhythm.single(), signal.rhythm[0])
        assertEquals(signal.rhythm[0], signal.rhythm[2])
        assertEquals(2, signal.flashedPulses)
        assertTrue(signal.sounded)
    }

    @Test
    fun `the time out of the foreground counts, and a break that ran out while away gives its signal on return`() {
        val watched = Watched()
        val scoreboard = watched.scoreboard
        scoreboard.startInjuryBreak()
        scoreboard.elapse(1.minutes)

        scoreboard.leaveForeground()
        val stillOn = scoreboard.injuryBreak
        scoreboard.elapse(10.minutes)

        assertEquals(4.minutes, stillOn)
        assertNull(scoreboard.injuryBreak)
        assertEquals(listOf(Signal.END_OF_INJURY_BREAK), watched.signals)
    }

    @Test
    fun `an injury break leaves the bout and its stored text as they were, and a next launch has no break`() {
        val watched = Watched()
        val scoreboard = watched.scoreboard
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(30.seconds)
        scoreboard.handle(RefereeAction.ToggleTimer)
        val before = scoreboard.bout
        val stored = watched.store.text

        scoreboard.startInjuryBreak()
        scoreboard.elapse(5.minutes)

        assertEquals(before, scoreboard.bout)
        assertEquals(stored, watched.store.text)
        assertEquals(before.shareText(), scoreboard.bout.shareText())
        scoreboard.startInjuryBreak()
        assertNull(Scoreboard(watched.store) {}.injuryBreak)
    }

    @Test
    fun `a bout not begun stays not begun after an injury break, and undo after one takes back the entry it took back before`() {
        val fresh = Watched().scoreboard
        val scored = Watched().scoreboard.apply {
            handle(RefereeAction.AwardPoint(Fencer.RED))
            handle(RefereeAction.AwardPoint(Fencer.BLUE))
        }

        listOf(fresh, scored).forEach {
            it.startInjuryBreak()
            it.endInjuryBreak()
        }
        val undone = scored.handle(RefereeAction.Undo)

        assertFalse(fresh.bout.begun)
        assertEquals(1, undone.score(Fencer.RED))
        assertEquals(0, undone.score(Fencer.BLUE))
    }
}
