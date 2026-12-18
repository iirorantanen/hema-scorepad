package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** A scoreboard that keeps every announcement it makes and every signal it gives, on a store a next launch can read. */
private class Watched {
    val store = InMemoryBoutStore()
    val said = mutableListOf<String>()
    val signals = mutableListOf<Signal>()
    val scoreboard = Scoreboard(store, announce = { said += it }) { signals += it }
}

class TimerTest {
    @Test
    fun `the timer counts up from 0_00, apart from the paused bout timer`() {
        val watched = Watched()
        val scoreboard = watched.scoreboard
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(10.seconds)
        scoreboard.handle(RefereeAction.ToggleTimer)

        scoreboard.startTimer()
        val started = scoreboard.timer
        val bout = scoreboard.elapse(1.minutes)

        assertEquals(Duration.ZERO, started)
        assertEquals(1.minutes, scoreboard.timer)
        assertFalse(bout.timerRunning)
        assertEquals(2.minutes + 50.seconds, bout.timeRemaining)
    }

    @Test
    fun `the timer reads whole seconds passed, rounded down, past 59_59 to 60_00`() {
        val scoreboard = Watched().scoreboard
        scoreboard.startTimer()
        val steps = listOf(Duration.ZERO, 999.milliseconds, 1.milliseconds, 59.minutes + 58.seconds + 999.milliseconds, 1.milliseconds, 15.minutes + 5.seconds)

        val readings = steps.map {
            scoreboard.elapse(it)
            scoreboard.timer?.passedReading()
        }

        assertEquals(listOf("0:00", "0:00", "0:01", "59:59", "60:00", "75:05"), readings)
    }

    @Test
    fun `starting the timer again while it runs leaves its reading as it is`() {
        val scoreboard = Watched().scoreboard
        scoreboard.startTimer()
        scoreboard.elapse(1.minutes)

        scoreboard.startTimer()

        assertEquals(1.minutes, scoreboard.timer)
    }

    @Test
    fun `the timer can be started with the bout timer paused, at 0_00, stopped at the end of the bout or switched off, and not while it runs`() {
        val paused = Watched().scoreboard
        val running = Watched().scoreboard.apply { handle(RefereeAction.ToggleTimer) }
        val atZero = Watched().scoreboard.apply {
            handle(RefereeAction.ToggleTimer)
            elapse(3.minutes)
        }
        val ended = Watched().scoreboard.apply {
            handle(RefereeAction.ToggleTimer)
            repeat(bout.settings.pointCap) { handle(RefereeAction.AwardPoint(Fencer.RED)) }
        }
        val off = Watched().scoreboard.apply { handle(RefereeAction.ChangeSettings(Settings(timerOn = false))) }

        listOf(paused, running, atZero, ended, off).forEach { it.startTimer() }

        assertFalse(ended.bout.timerCanBeStarted)
        assertFalse(running.bout.startTimerAvailable)
        assertNull(running.timer)
        listOf(paused, atZero, ended, off).forEach {
            assertTrue(it.bout.startTimerAvailable)
            assertEquals(Duration.ZERO, it.timer)
        }
    }

    @Test
    fun `stopping the timer gives no signal and no announcement, keeps nothing of its reading, and the next one starts at 0_00`() {
        val watched = Watched()
        val scoreboard = watched.scoreboard
        scoreboard.startTimer()
        scoreboard.elapse(1.minutes)

        scoreboard.stopTimer()
        val after = scoreboard.elapse(5.minutes)
        val stopped = scoreboard.timer
        scoreboard.startTimer()

        assertNull(stopped)
        assertEquals(Duration.ZERO, scoreboard.timer)
        assertFalse(after.timerRunning)
        assertEquals(3.minutes, after.timeRemaining)
        assertEquals(emptyList(), watched.signals)
        assertEquals(emptyList(), watched.said)
    }

    @Test
    fun `the timer never gives a signal or an announcement, however long it runs`() {
        val watched = Watched()
        val scoreboard = watched.scoreboard
        scoreboard.startTimer()

        repeat(120) { scoreboard.elapse(1.minutes) }

        assertEquals(120.minutes, scoreboard.timer)
        assertEquals(emptyList(), watched.signals)
        assertEquals(emptyList(), watched.said)
    }

    @Test
    fun `the time out of the foreground counts`() {
        val scoreboard = Watched().scoreboard
        scoreboard.startTimer()
        scoreboard.elapse(1.minutes)

        scoreboard.leaveForeground()
        scoreboard.elapse(10.minutes)

        assertEquals(11.minutes, scoreboard.timer)
    }

    @Test
    fun `the timer leaves the bout and its stored text as they were, and a next launch has no timer`() {
        val watched = Watched()
        val scoreboard = watched.scoreboard
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(30.seconds)
        scoreboard.handle(RefereeAction.ToggleTimer)
        val before = scoreboard.bout
        val stored = watched.store.text

        scoreboard.startTimer()
        scoreboard.elapse(5.minutes)

        assertEquals(before, scoreboard.bout)
        assertEquals(stored, watched.store.text)
        assertEquals(before.shareText(), scoreboard.bout.shareText())
        assertNull(Scoreboard(watched.store) {}.timer)
    }

    @Test
    fun `a bout not begun stays not begun after the timer, and undo after it takes back the entry it took back before`() {
        val fresh = Watched().scoreboard
        val scored = Watched().scoreboard.apply {
            handle(RefereeAction.AwardPoint(Fencer.RED))
            handle(RefereeAction.AwardPoint(Fencer.BLUE))
        }

        listOf(fresh, scored).forEach {
            it.startTimer()
            it.elapse(1.minutes)
            it.stopTimer()
        }
        val undone = scored.handle(RefereeAction.Undo)

        assertFalse(fresh.bout.begun)
        assertEquals(1, undone.score(Fencer.RED))
        assertEquals(0, undone.score(Fencer.BLUE))
    }
}
