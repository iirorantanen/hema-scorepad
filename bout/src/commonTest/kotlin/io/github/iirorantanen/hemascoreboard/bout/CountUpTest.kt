package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val tap = RefereeAction.ToggleTimer

/** The count-up switch on, with doubles and warnings on so each entry can be made. */
private val countingUp = Settings(countUpOn = true, doublesOn = true, warningsOn = true)

/** A scoreboard whose bout, under [settings], has its bout timer started, each signal given kept in [signals]. */
private fun started(settings: Settings = countingUp, signals: MutableList<Signal> = mutableListOf()): Scoreboard {
    val scoreboard = Scoreboard(InMemoryBoutStore(BoutState(settings).toText())) { signals += it }
    scoreboard.handle(tap)
    return scoreboard
}

/** As [started], with "Last exchange" shown: the reading is 2:55 of a 3:00 bout. */
private fun inLastExchange(settings: Settings = countingUp, signals: MutableList<Signal> = mutableListOf()) =
    started(settings, signals).also { it.elapse(2.minutes + 55.seconds) }

private fun Scoreboard.change(changed: Settings.() -> Settings) = handle(RefereeAction.ChangeSettings(bout.nextSettings.changed()))

private val BoutState.reading get() = reading(timeRemaining)

class CountUpTest {
    @Test
    fun `with count up on, the reading starts at 0_00, rounds down, and runs on past the bout length without stopping`() {
        val scoreboard = started()
        assertEquals("0:00", scoreboard.bout.reading)
        assertEquals("0:00", scoreboard.elapse(999.milliseconds).reading)
        assertEquals("1:00", scoreboard.elapse(59.seconds + 1.milliseconds).reading)

        val past = scoreboard.elapse(2.minutes + 7.seconds)

        assertEquals("3:07", past.reading)
        assertTrue(past.timerRunning)
    }

    @Test
    fun `with count up off, the reading is the time remaining, rounded up`() {
        val bout = started(Settings()).elapse(500.milliseconds)

        assertEquals("3:00", bout.reading)
        assertEquals(bout.timeRemaining.reading(), bout.reading)
    }

    @Test
    fun `with count up on, the last-exchange signal is given once at 2_50, and nothing at the bout length`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = started(signals = signals)

        assertFalse(scoreboard.elapse(2.minutes + 49.seconds).inLastExchange)
        scoreboard.elapse(1.seconds)
        assertTrue(scoreboard.bout.inLastExchange)
        scoreboard.handle(tap)
        scoreboard.handle(tap)
        scoreboard.elapse(5.seconds)
        val past = scoreboard.elapse(10.seconds)

        assertEquals(listOf(Signal.LAST_EXCHANGE), signals)
        assertTrue(past.inLastExchange)
        assertEquals("3:05", past.reading)
    }

    @Test
    fun `with count up on and Last exchange shown, a point awarded pauses the running bout timer with only the point's signal`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = inLastExchange(signals = signals)
        signals.clear()

        val bout = scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        assertFalse(bout.timerRunning)
        assertEquals(listOf(Signal.RED_POINT), signals)
    }

    @Test
    fun `under Nordic 3–2 with count up on and Last exchange shown, Confirm pauses the bout timer, also for no points, and so does a double`() {
        val nordic = countingUp.copy(ruleset = Ruleset.NORDIC_3_2)
        val scoring = inLastExchange(nordic)
        scoring.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        assertFalse(scoring.handle(RefereeAction.ConfirmExchange).timerRunning)

        val even = inLastExchange(nordic)
        even.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        even.handle(RefereeAction.EnterHit(Fencer.BLUE, 3))
        val confirmed = even.handle(RefereeAction.ConfirmExchange)
        assertEquals(0, confirmed.log.single().points)
        assertFalse(confirmed.timerRunning)

        assertFalse(inLastExchange(nordic).handle(RefereeAction.RecordDouble).timerRunning)
    }

    @Test
    fun `with count up on and Last exchange shown, a point from the volume buttons pauses the bout timer`() {
        val scoreboard = inLastExchange(countingUp.copy(volumeButtonsOn = true))
        val fencer = scoreboard.bout.fencerFor(VolumeButton.UP, rotation = 0)!!

        assertFalse(scoreboard.handle(RefereeAction.AwardPoint(fencer)).timerRunning)
    }

    @Test
    fun `with count up on and Last exchange shown, a deduction, a warning and a hit entered leave the bout timer running`() {
        val scoreboard = inLastExchange()
        scoreboard.handle(tap)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(tap)
        assertTrue(scoreboard.handle(RefereeAction.DeductPoint(Fencer.RED)).timerRunning)
        assertTrue(scoreboard.handle(RefereeAction.RecordWarning(Fencer.BLUE)).timerRunning)

        assertTrue(inLastExchange(countingUp.copy(ruleset = Ruleset.NORDIC_3_2)).handle(RefereeAction.EnterHit(Fencer.RED, 3)).timerRunning)
    }

    @Test
    fun `with count up on and Last exchange shown, an action the scoreboard ignores leaves the bout timer running`() {
        val scoreboard = inLastExchange(countingUp.copy(ruleset = Ruleset.NORDIC_3_2))
        val before = scoreboard.bout

        assertEquals(before, scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)))
        assertEquals(before, scoreboard.handle(RefereeAction.ConfirmExchange))
    }

    @Test
    fun `with count up on, a point awarded before Last exchange shows leaves the bout timer running`() {
        val scoreboard = started()
        scoreboard.elapse(1.minutes)

        assertTrue(scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)).timerRunning)
    }

    @Test
    fun `after that pause a tap starts the bout timer again, also past the bout length, and the next point pauses it again`() {
        val scoreboard = inLastExchange()
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        assertTrue(scoreboard.handle(tap).timerRunning)
        scoreboard.elapse(10.seconds)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        assertEquals("3:05", scoreboard.bout.reading)

        assertTrue(scoreboard.handle(tap).timerRunning)
        assertFalse(scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)).timerRunning)
    }

    @Test
    fun `undo after that pause leaves the bout timer paused`() {
        val scoreboard = inLastExchange()
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        val undone = scoreboard.handle(RefereeAction.Undo)

        assertEquals(emptyList(), undone.log)
        assertFalse(undone.timerRunning)
    }

    @Test
    fun `a countdown is not paused by any entry after Last exchange shows`() {
        // 0:05 left of a 3:00 countdown.
        val scoreboard = inLastExchange(Settings(doublesOn = true))
        assertTrue(scoreboard.bout.inLastExchange)

        assertTrue(scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)).timerRunning)
        assertTrue(scoreboard.handle(RefereeAction.RecordDouble).timerRunning)
    }

    @Test
    fun `the point cap and the double limit stop a count-up bout timer with the end-of-bout signal`() {
        val signals = mutableListOf<Signal>()
        val capped = started(countingUp.copy(pointCap = 1), signals).handle(RefereeAction.AwardPoint(Fencer.RED))
        assertFalse(capped.timerRunning)
        assertEquals(listOf(Signal.RED_POINT, Signal.END_OF_BOUT), signals)

        signals.clear()
        val limited = Ruleset("Limited", doubleLimit = 1, doubleLimitOn = true)
        val doubled = started(countingUp.copy(ruleset = limited), signals).handle(RefereeAction.RecordDouble)
        assertFalse(doubled.timerRunning)
        assertEquals(listOf(Signal.DOUBLE, Signal.END_OF_BOUT), signals)
    }

    @Test
    fun `a point log entry in a count-up bout shows the elapsed reading, in the point log and the shared text`() {
        val scoreboard = started()
        scoreboard.elapse(1.minutes + 4.seconds + 500.milliseconds)
        val bout = scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        assertEquals("1:04  Red", bout.entryText(bout.log.single()))
        assertTrue(bout.shareText().endsWith("\n1:04  Red  ·  Red 1 – Blue 0"), bout.shareText())
    }

    @Test
    fun `the shared text of a count-up bout says counted up after the bout length, with the point cap, without it and under hit points`() {
        val first = { settings: Settings -> started(settings).bout.shareText().lines().first() }

        assertEquals("HEMA Scorepad — Points only, 3:00 counted up, point cap 10", first(countingUp))
        assertEquals("HEMA Scorepad — Points only, 3:00 counted up", first(countingUp.copy(pointCapOn = false)))
        assertEquals("HEMA Scorepad — Health, 3:00 counted up, hit points 10", first(countingUp.copy(ruleset = Ruleset("Health", hits = listOf(3, 2), hitPoints = true))))
        assertEquals("HEMA Scorepad — Points only, 3:00, point cap 10", first(Settings()))
    }

    @Test
    fun `a count-up bout shares its entries' elapsed readings unmarked, also past the bout length, and the point log reads as before`() {
        val scoreboard = started()
        scoreboard.elapse(3.minutes + 7.seconds)
        val bout = scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        assertEquals("3:07  Red", bout.entryText(bout.log.single()))
        assertEquals("HEMA Scorepad — Points only, 3:00 counted up, point cap 10\nRed 1 – Blue 0\nDoubles: 0\nWarnings: Red 0, Blue 0\n\n3:07  Red  ·  Red 1 – Blue 0", bout.shareText())
    }

    @Test
    fun `with the bout timer off a count-up bout shares the same text as a countdown bout`() {
        val shared = { countUp: Boolean ->
            started(countingUp.copy(timerOn = false, countUpOn = countUp)).handle(RefereeAction.AwardPoint(Fencer.RED)).shareText()
        }

        assertEquals(shared(false), shared(true))
        assertFalse("counted up" in shared(true))
    }

    @Test
    fun `the shared text follows the count-up switch the bout started with, and simple mode has no mark`() {
        val begun = started()
        begun.elapse(1.seconds)
        assertTrue(begun.change { copy(countUpOn = false) }.shareText().startsWith("HEMA Scorepad — Points only, 3:00 counted up"))

        val simple = Scoreboard(InMemoryBoutStore(BoutState().toText())) {}.change { Settings(countUpOn = true, simpleModeOn = true) }
        assertEquals("HEMA Scorepad — Points only, 3:00, point cap 10", simple.shareText().lines().first())
    }

    @Test
    fun `switched on during a begun bout it applies from the next new bout, and before the bout has begun at once`() {
        val begun = started(Settings())
        begun.elapse(1.seconds)
        assertFalse(begun.change { copy(countUpOn = true) }.settings.countUpOn)
        assertTrue(begun.handle(RefereeAction.NewBout).settings.countUpOn)

        val fresh = Scoreboard(InMemoryBoutStore(BoutState().toText())) {}
        val bout = fresh.change { copy(countUpOn = true) }
        assertTrue(bout.settings.countUpOn)
        assertEquals("0:00", bout.reading)
    }

    @Test
    fun `while a pool is open the switch can be changed`() {
        val scoreboard = Scoreboard(InMemoryBoutStore(BoutState().toText())) {}
        scoreboard.startPool(listOf("Anna", "Bea", "Cat"))
        scoreboard.openPoolBout(0)

        assertTrue(scoreboard.change { copy(countUpOn = true) }.settings.countUpOn)
    }

    @Test
    fun `simple mode, which hides the switch, has it off in effect and keeps the referee's choice behind it`() {
        val settings = Settings(countUpOn = true, simpleModeOn = true)

        assertFalse(settings.inEffect.countUpOn)
        assertTrue(BoutState(nextSettings = settings).nextSettings.countUpOn)
    }

    @Test
    fun `with the steps, a count-up reading moves between 0_00 and the bout length, and one past it can be stepped down`() {
        val scoreboard = started()
        scoreboard.handle(tap)
        assertFalse(scoreboard.bout.timerCanBeCorrected(add = false))
        assertEquals("0:05", scoreboard.handle(RefereeAction.CorrectTimer(add = true)).reading)

        scoreboard.handle(tap)
        scoreboard.elapse(2.minutes + 50.seconds)
        scoreboard.handle(tap)
        assertEquals("2:55", scoreboard.bout.reading)
        assertTrue(scoreboard.bout.inLastExchange)
        assertEquals("3:00", scoreboard.handle(RefereeAction.CorrectTimer(add = true)).reading)
        assertFalse(scoreboard.bout.timerCanBeCorrected(add = true))
        scoreboard.handle(RefereeAction.CorrectTimer(add = false))
        val corrected = scoreboard.handle(RefereeAction.CorrectTimer(add = false))
        assertEquals("2:50", corrected.reading)
        assertTrue(corrected.inLastExchange)
        assertFalse(scoreboard.handle(RefereeAction.CorrectTimer(add = false)).inLastExchange)
        repeat(3) { scoreboard.handle(RefereeAction.CorrectTimer(add = true)) }
        assertEquals("3:00", scoreboard.bout.reading)

        scoreboard.handle(tap)
        scoreboard.elapse(20.seconds)
        scoreboard.handle(tap)
        assertEquals("3:20", scoreboard.bout.reading)
        assertFalse(scoreboard.bout.timerCanBeCorrected(add = true))
        assertEquals("3:15", scoreboard.handle(RefereeAction.CorrectTimer(add = false)).reading)
    }

    @Test
    fun `the switch is off by default and comes back at the next launch`() {
        assertFalse(Settings().countUpOn)
        val store = InMemoryBoutStore(BoutState().toText())
        Scoreboard(store) {}.change { copy(countUpOn = true) }

        assertTrue(Scoreboard(store) {}.bout.nextSettings.countUpOn)
    }

    @Test
    fun `the switch is written after every word a build before it reads, so that build reads the rest as saved`() {
        val counter = Ruleset("Counter", doublePoints = 2, doubleLimit = 4, doubleLimitOn = true)
        listOf(Settings(simpleModeOn = true, pauseOn = true), Settings(ruleset = counter, warningsOn = true), Settings(ruleset = Ruleset.NORDIC_3_2, flashOn = true)).forEach { settings ->
            listOf(true, false).forEach { on ->
                val text = settings.copy(countUpOn = on).textBeforeExchangeLimit()

                assertEquals("$on", text.substringAfterLast(' '))
                assertEquals(settings, readSettings(text.substringBeforeLast(' ')))
                assertEquals(settings.copy(countUpOn = on), readSettings(text))
            }
        }
    }

    @Test
    fun `a count-up bout past the bout length comes back paused, with its reading and Last exchange`() {
        val scoreboard = started()
        scoreboard.elapse(3.minutes + 7.seconds)

        val back = BoutState.fromText(scoreboard.bout.toText())!!

        assertFalse(back.timerRunning)
        assertEquals("3:07", back.reading)
        assertTrue(back.inLastExchange)
        assertTrue(back.timerCanBeStarted)
    }

    @Test
    fun `a judge's device shows a count-up reading past the bout length as the scoreboard does`() {
        val scoreboard = started()
        scoreboard.elapse(3.minutes + 7.seconds + 500.milliseconds)

        assertEquals("3:07", judgedBout(scoreboard.bout.judgeText())!!.reading)
    }
}
