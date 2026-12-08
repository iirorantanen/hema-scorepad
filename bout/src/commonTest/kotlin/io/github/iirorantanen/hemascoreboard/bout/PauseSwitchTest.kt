package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val tap = RefereeAction.ToggleTimer

/** The pause switch on, with doubles and warnings on so each entry can be made. */
private val pausing = Settings(pauseOn = true, doublesOn = true, warningsOn = true)

/** A scoreboard whose bout, under [settings], has its bout timer running after 30 seconds, each signal given kept in [signals]. */
private fun running(settings: Settings, signals: MutableList<Signal> = mutableListOf()): Scoreboard {
    val scoreboard = Scoreboard(InMemoryBoutStore(BoutState(settings).toText())) { signals += it }
    scoreboard.handle(tap)
    scoreboard.elapse(30.seconds)
    return scoreboard
}

private fun Scoreboard.change(changed: Settings.() -> Settings) = handle(RefereeAction.ChangeSettings(bout.nextSettings.changed()))

class PauseSwitchTest {
    @Test
    fun `with the pause switch on, a point awarded pauses the running bout timer, with the point's signal and no other`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = running(pausing, signals)

        val bout = scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        assertFalse(bout.timerRunning)
        assertEquals(listOf(Signal.RED_POINT), signals)
        assertEquals(2.5.minutes, bout.timeRemaining)
        assertEquals(2.5.minutes, bout.log.single().timeRemaining)
    }

    @Test
    fun `with the pause switch on, a deduction, a double and a warning each pause the running bout timer`() {
        val entries = listOf(RefereeAction.DeductPoint(Fencer.RED), RefereeAction.RecordDouble, RefereeAction.RecordWarning(Fencer.BLUE))
        entries.forEach { entry ->
            val scoreboard = running(pausing)
            scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
            scoreboard.handle(tap)

            val bout = scoreboard.handle(entry)

            assertEquals(2, bout.log.size, "$entry")
            assertFalse(bout.timerRunning, "$entry")
        }
    }

    @Test
    fun `under Nordic 3–2 with the pause switch on, a hit entered, changed or cleared pauses the running bout timer, and Confirm pauses it again`() {
        val scoreboard = running(pausing.copy(ruleset = Ruleset.NORDIC_3_2))
        listOf(3, 2, 2).forEach { hit ->
            assertTrue(scoreboard.bout.timerRunning)
            assertFalse(scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, hit)).timerRunning)
            scoreboard.handle(tap)
        }
        assertEquals(emptyMap(), scoreboard.bout.hits)

        // An exchange that gives no points pauses it too.
        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        scoreboard.handle(RefereeAction.EnterHit(Fencer.BLUE, 3))
        scoreboard.handle(tap)
        val confirmed = scoreboard.handle(RefereeAction.ConfirmExchange)

        assertEquals(0, confirmed.log.single().points)
        assertFalse(confirmed.timerRunning)
    }

    @Test
    fun `with the pause switch on, a point and a deduction from the volume buttons pause the running bout timer`() {
        val scoreboard = running(pausing.copy(volumeButtonsOn = true))
        val fencer = scoreboard.bout.fencerFor(VolumeButton.UP, rotation = 0)!!

        assertFalse(scoreboard.handle(RefereeAction.AwardPoint(fencer)).timerRunning)
        scoreboard.handle(tap)
        assertFalse(scoreboard.handle(RefereeAction.DeductPoint(fencer)).timerRunning)
    }

    @Test
    fun `with the pause switch on, an action the scoreboard ignores leaves the running bout timer running`() {
        listOf(
            Settings(pauseOn = true) to RefereeAction.DeductPoint(Fencer.RED),
            Settings(pauseOn = true) to RefereeAction.RecordDouble,
            Settings(pauseOn = true) to RefereeAction.RecordWarning(Fencer.RED),
            pausing.copy(ruleset = Ruleset.NORDIC_3_2) to RefereeAction.AwardPoint(Fencer.RED),
            pausing.copy(ruleset = Ruleset.NORDIC_3_2) to RefereeAction.ConfirmExchange,
        ).forEach { (settings, action) ->
            val scoreboard = running(settings)
            val before = scoreboard.bout

            assertEquals(before, scoreboard.handle(action), "$action")
        }
    }

    @Test
    fun `with the pause switch on, a tap for a fencer at the point cap leaves the bout as it is`() {
        val scoreboard = running(pausing.copy(pointCap = 1))
        val capped = scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        assertEquals(capped, scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)))
    }

    @Test
    fun `with the pause switch on, an entry on a paused bout timer, at 0_00 or switched off leaves it as it was, with no extra signal`() {
        val paused = Scoreboard(InMemoryBoutStore(BoutState(pausing).toText())) {}
        val atZero = running(pausing).also { it.elapse(3.minutes) }
        val off = running(pausing.copy(timerOn = false))
        listOf(paused, atZero, off).forEach { scoreboard ->
            val before = scoreboard.bout
            val signals = mutableListOf<Signal>()
            val watched = Scoreboard(InMemoryBoutStore(before.toText())) { signals += it }

            val bout = watched.handle(RefereeAction.AwardPoint(Fencer.BLUE))

            assertFalse(bout.timerRunning)
            assertEquals(before.timeRemaining, bout.timeRemaining)
            assertEquals(listOf(Signal.BLUE_POINT), signals)
        }
        assertEquals(Duration.ZERO, atZero.bout.timeRemaining)
    }

    @Test
    fun `with the pause switch on, a tap resumes the paused bout timer, and undo leaves it paused or running as it is`() {
        val scoreboard = running(pausing)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))

        assertFalse(scoreboard.handle(RefereeAction.Undo).timerRunning)
        assertTrue(scoreboard.handle(tap).timerRunning)
        val undone = scoreboard.handle(RefereeAction.Undo)
        assertTrue(undone.timerRunning)
        assertEquals(emptyList(), undone.log)
    }

    @Test
    fun `under Nordic 3–2 with the pause switch on, undo that clears the hits entered leaves the bout timer as it is`() {
        val scoreboard = running(pausing.copy(ruleset = Ruleset.NORDIC_3_2))
        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        assertFalse(scoreboard.handle(RefereeAction.Undo).timerRunning)

        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        scoreboard.handle(tap)
        val undone = scoreboard.handle(RefereeAction.Undo)
        assertTrue(undone.timerRunning)
        assertEquals(emptyMap(), undone.hits)
    }

    @Test
    fun `with the pause switch off, every entry leaves the running bout timer running, except at the point cap`() {
        val scoreboard = running(pausing.copy(pauseOn = false, pointCap = 3))
        listOf(RefereeAction.AwardPoint(Fencer.RED), RefereeAction.DeductPoint(Fencer.RED), RefereeAction.RecordDouble, RefereeAction.RecordWarning(Fencer.BLUE), RefereeAction.AwardPoint(Fencer.BLUE), RefereeAction.AwardPoint(Fencer.BLUE))
            .forEach { assertTrue(scoreboard.handle(it).timerRunning, "$it") }
        assertFalse(scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE)).timerRunning)

        val nordic = running(Settings(ruleset = Ruleset.NORDIC_3_2))
        nordic.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        assertTrue(nordic.handle(RefereeAction.ConfirmExchange).timerRunning)
    }

    @Test
    fun `switched on or off during a bout, the pause switch takes effect at the next entry`() {
        val scoreboard = running(Settings())
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        scoreboard.change { copy(pauseOn = true) }
        assertTrue(scoreboard.bout.timerRunning)
        assertFalse(scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)).timerRunning)

        scoreboard.handle(tap)
        scoreboard.change { copy(pauseOn = false) }
        assertTrue(scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)).timerRunning)
    }

    @Test
    fun `while a pool is open, the pause switch can be switched and takes effect at the next entry`() {
        val scoreboard = Scoreboard(InMemoryBoutStore(BoutState().toText())) {}
        scoreboard.startPool(listOf("Anna", "Bea", "Cat"))
        scoreboard.openPoolBout(0)
        scoreboard.handle(tap)

        assertTrue(scoreboard.change { copy(pauseOn = true) }.nextSettings.pauseOn)
        assertFalse(scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)).timerRunning)
    }

    @Test
    fun `simple mode, which hides the Device group, has the pause switch off in effect and keeps the referee's choice behind it`() {
        val scoreboard = running(Settings(pauseOn = true))

        val bout = scoreboard.change { copy(simpleModeOn = true) }

        assertFalse(bout.settings.pauseOn)
        assertTrue(bout.nextSettings.pauseOn)
        assertTrue(scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)).timerRunning)
    }

    @Test
    fun `the pause switch is off by default and comes back at the next launch`() {
        assertFalse(Settings().pauseOn)
        val store = InMemoryBoutStore(BoutState().toText())
        Scoreboard(store) {}.change { copy(pauseOn = true) }

        val back = Scoreboard(store) {}.bout

        assertTrue(back.settings.pauseOn)
        assertTrue(back.nextSettings.pauseOn)
    }

    @Test
    fun `the switch is written after every word a build before it reads, so that build reads the rest as saved`() {
        val counter = Ruleset("Counter", doublePoints = 2, doubleLimit = 4, doubleLimitOn = true)
        listOf(Settings(simpleModeOn = true), Settings(ruleset = counter, warningsOn = true), Settings(ruleset = Ruleset.NORDIC_3_2, flashOn = true)).forEach { settings ->
            listOf(true, false).forEach { on ->
                // The count-up switch, written after it, left out.
                val text = settings.copy(pauseOn = on).textBeforeExchangeLimit().substringBeforeLast(' ')

                assertEquals("$on", text.substringAfterLast(' '))
                // A build before the pause switch leaves the last word unread, and so reads settings it wrote with the switch off.
                assertEquals(settings, readSettings(text.substringBeforeLast(' ')))
                assertEquals(settings.copy(pauseOn = on), readSettings(text))
            }
        }
    }
}
