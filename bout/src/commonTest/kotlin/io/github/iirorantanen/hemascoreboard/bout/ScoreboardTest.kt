package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The bout store of a device that forgets nothing between launches: a second Scoreboard on it is the next launch. */
internal class InMemoryBoutStore(var text: String? = null, var results: String? = null, var pool: String? = null) : BoutStore {
    override fun read(): String? = text
    override fun write(text: String) {
        this.text = text
    }
    override fun readResults(): String? = results
    override fun writeResults(text: String) {
        results = text
    }
    override fun readPool(): String? = pool
    override fun writePool(text: String) {
        pool = text
    }
    var tableOrders: String? = null
    override fun readTableOrders(): String? = tableOrders
    override fun writeTableOrders(text: String) {
        tableOrders = text
    }
}

/** The store of a scoreboard whose settings were saved with simple mode off, so every setting the referee changes applies. */
internal fun storeOutOfSimpleMode() = InMemoryBoutStore(BoutState().toText())

private val defaultSettings = Settings(boutLength = 3.minutes, timerOn = true, pointCap = 10, pointCapOn = true)

class ScoreboardTest {
    @Test
    fun `a settings change is in effect at the next launch`() {
        val store = InMemoryBoutStore()
        Scoreboard(store) {}.handle(RefereeAction.ChangeSettings(Settings(boutLength = 2.minutes, pointCap = 5)))

        val nextLaunch = Scoreboard(store) {}

        assertEquals(Settings(boutLength = 2.minutes, pointCap = 5), nextLaunch.bout.settings)
        assertEquals(2.minutes, nextLaunch.bout.timeRemaining)
    }

    @Test
    fun `a settings change during a bout applies from the next new bout, also when that bout starts after the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        val during = scoreboard.handle(RefereeAction.ChangeSettings(Settings(pointCap = 5)))
        val nextLaunch = Scoreboard(store) {}
        val broughtBack = nextLaunch.bout
        val nextBout = nextLaunch.handle(RefereeAction.NewBout)

        assertEquals(defaultSettings, during.settings)
        assertEquals(defaultSettings, broughtBack.settings)
        assertEquals(1, broughtBack.score(Fencer.RED))
        assertEquals(Settings(pointCap = 5), nextBout.settings)
        assertEquals(0, nextBout.score(Fencer.RED))
    }

    @Test
    fun `the flash switched on during a bout is still on at the next launch, and from the next new bout`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(flashOn = true)))

        val nextLaunch = Scoreboard(store) {}

        assertEquals(Settings(flashOn = true), nextLaunch.bout.settings)
        assertEquals(1, nextLaunch.bout.score(Fencer.RED))
        assertEquals(Settings(flashOn = true), nextLaunch.handle(RefereeAction.NewBout).settings)
    }

    @Test
    fun `the sound switched on during a bout is still on at the next launch, and from the next new bout`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(pointCap = 5, soundOn = true)))

        val nextLaunch = Scoreboard(store) {}

        assertEquals(Settings(soundOn = true), nextLaunch.bout.settings)
        assertEquals(Settings(pointCap = 5, soundOn = true), nextLaunch.bout.nextSettings)
        assertEquals(Settings(pointCap = 5, soundOn = true), nextLaunch.handle(RefereeAction.NewBout).settings)
    }

    @Test
    fun `the volume buttons switched on during a bout are still on at the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(pointCap = 5, flashOn = true, volumeButtonsOn = true)))

        val nextLaunch = Scoreboard(store) {}

        assertEquals(Settings(flashOn = true, volumeButtonsOn = true), nextLaunch.bout.settings)
        assertEquals(Settings(pointCap = 5, flashOn = true, volumeButtonsOn = true), nextLaunch.bout.nextSettings)
    }

    @Test
    fun `nothing stored starts with the default settings`() {
        assertEquals(defaultSettings, Scoreboard(InMemoryBoutStore()) {}.bout.settings)
    }

    @Test
    fun `unreadable stored text starts with the default settings`() {
        assertEquals(defaultSettings, Scoreboard(InMemoryBoutStore("not settings")) {}.bout.settings)
    }

    @Test
    fun `a stored bout with a bout length or point cap below its lowest value is not brought back, so points can be awarded`() {
        val tooShort = Scoreboard(InMemoryBoutStore(BoutState(Settings(boutLength = 5.seconds)).toText())) {}
        val noPoints = Scoreboard(InMemoryBoutStore(BoutState(Settings(pointCap = 0)).toText())) {}

        assertEquals(defaultSettings, tooShort.bout.settings)
        assertEquals(3.minutes, tooShort.bout.timeRemaining)
        assertEquals(defaultSettings, noPoints.bout.settings)
        assertEquals(1, noPoints.handle(RefereeAction.AwardPoint(Fencer.RED)).score(Fencer.RED))
    }

    @Test
    fun `undo after a settings change while the bout has not begun keeps the change, now and at the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(boutLength = 2.minutes)))

        val bout = scoreboard.handle(RefereeAction.Undo)

        assertEquals(2.minutes, bout.timeRemaining)
        assertEquals(Settings(boutLength = 2.minutes), Scoreboard(store) {}.bout.settings)
    }

    @Test
    fun `leaving the foreground pauses the bout timer, so the time away is not counted`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(10.seconds)

        val away = scoreboard.leaveForeground()
        val back = scoreboard.elapse(5.minutes)

        assertFalse(away.timerRunning)
        assertEquals(2.minutes + 50.seconds, back.timeRemaining)
    }

    @Test
    fun `leaving the foreground with the bout timer paused leaves it paused at its reading`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(10.seconds)
        scoreboard.handle(RefereeAction.ToggleTimer)

        val away = scoreboard.leaveForeground()

        assertFalse(away.timerRunning)
        assertEquals(2.minutes + 50.seconds, away.timeRemaining)
    }

    @Test
    fun `undo after leaving the foreground takes back the point and leaves the bout timer paused at its reading`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(10.seconds)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.leaveForeground()

        val undone = scoreboard.handle(RefereeAction.Undo)

        assertEquals(0, undone.score(Fencer.RED))
        assertFalse(undone.timerRunning)
        assertEquals(2.minutes + 50.seconds, undone.timeRemaining)
    }

    @Test
    fun `a bout left running comes back at the next launch paused, with its score, point log, bout timer reading, last-exchange state and side arrangement`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(boutLength = 1.minutes)))
        scoreboard.handle(RefereeAction.SwapSides)
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(20.seconds)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.elapse(32.seconds)
        scoreboard.leaveForeground()

        val back = Scoreboard(store) {}.bout

        assertEquals(1, back.score(Fencer.RED))
        assertEquals(0, back.score(Fencer.BLUE))
        assertEquals(listOf(LoggedPoint(Fencer.RED, 40.seconds, 1, 0)), back.log)
        assertEquals(8.seconds, back.timeRemaining)
        assertTrue(back.inLastExchange)
        assertTrue(back.sidesSwapped)
        assertFalse(back.timerRunning)
    }

    @Test
    fun `a bout whose bout timer ran out comes back at the next launch at zero`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(4.minutes)

        val back = Scoreboard(store) {}.bout

        assertEquals(Duration.ZERO, back.timeRemaining)
        assertTrue(back.inLastExchange)
    }

    @Test
    fun `a scoreboard killed while the bout timer runs brings the bout back paused, with its score and a bout timer reading less than a second behind`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(50.seconds)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        repeat(54) { scoreboard.elapse(100.milliseconds) }
        assertEquals(2.minutes + 4.6.seconds, scoreboard.bout.timeRemaining)

        val back = Scoreboard(store) {}.bout

        assertEquals(1, back.score(Fencer.BLUE))
        assertEquals(listOf(LoggedPoint(Fencer.BLUE, 2.minutes + 10.seconds, 0, 1)), back.log)
        assertTrue(back.timeRemaining >= 2.minutes + 4.6.seconds)
        assertTrue(back.timeRemaining < 2.minutes + 5.6.seconds)
        assertFalse(back.timerRunning)
    }

    @Test
    fun `a bout brought back gives no signal, and does not repeat the last-exchange or end-of-bout signal`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(boutLength = 1.minutes, pointCap = 2)))
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(51.seconds)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        val signals = mutableListOf<Signal>()
        val nextLaunch = Scoreboard(store) { signals += it }
        assertEquals(emptyList(), signals)

        nextLaunch.handle(RefereeAction.ToggleTimer)
        val later = nextLaunch.elapse(1.seconds)
        nextLaunch.handle(RefereeAction.AwardPoint(Fencer.RED))

        assertEquals(8.seconds, later.timeRemaining)
        assertEquals(listOf(Signal.RED_POINT, Signal.END_OF_BOUT), signals)

        signals.clear()
        val launchAfterEnd = Scoreboard(store) { signals += it }
        launchAfterEnd.handle(RefereeAction.AwardPoint(Fencer.RED))
        launchAfterEnd.handle(RefereeAction.AwardPoint(Fencer.BLUE))

        assertEquals(listOf(Signal.BLUE_POINT), signals)
    }

    @Test
    fun `undo at the next launch takes back the last point of the bout brought back`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))

        val nextLaunch = Scoreboard(store) {}
        val undone = nextLaunch.handle(RefereeAction.Undo)

        assertEquals(listOf(LoggedPoint(Fencer.RED, 3.minutes, 1, 0)), undone.log)
        assertEquals(0, Scoreboard(store) {}.bout.score(Fencer.BLUE))
    }

    @Test
    fun `a deduction is brought back at the next launch, and undo there restores the score`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.DeductPoint(Fencer.RED))

        val nextLaunch = Scoreboard(store) {}
        val broughtBack = nextLaunch.bout
        val undone = nextLaunch.handle(RefereeAction.Undo)

        assertEquals(LoggedPoint(Fencer.RED, 3.minutes, 0, 0, deduction = true), broughtBack.log.last())
        assertEquals(1, undone.score(Fencer.RED))
    }

    @Test
    fun `a bout stored by v0_5 is brought back`() {
        // Written by v0.5 to v1.1, before deductions.
        val stored = "180000000000 true 10 true\n120000000000 true 5 true\n170000000000 false true\n" +
            "RED 175000000000 1 0\nBLUE 172000000000 1 1"

        val bout = Scoreboard(InMemoryBoutStore(stored)) {}.bout

        assertEquals(
            BoutState(
                settings = defaultSettings,
                nextSettings = Settings(boutLength = 2.minutes, pointCap = 5),
                log = listOf(LoggedPoint(Fencer.RED, 2.minutes + 55.seconds, 1, 0), LoggedPoint(Fencer.BLUE, 2.minutes + 52.seconds, 1, 1)),
                timeRemaining = 2.minutes + 50.seconds,
                sidesSwapped = true,
            ),
            bout,
        )
    }

    @Test
    fun `a bout stored by v1_2 is brought back`() {
        // Written by v1.2, before rulesets: its bout is Points only, so a tap on a half awards a point.
        val stored = "180000000000 true 10 true\n120000000000 true 5 false\n9000000000 true false\nRED 180000000000 1 0\n" +
            "RED 175000000000 0 0 deduction"

        val scoreboard = Scoreboard(InMemoryBoutStore(stored)) {}

        assertEquals(
            BoutState(
                settings = defaultSettings,
                nextSettings = Settings(boutLength = 2.minutes, pointCap = 5, pointCapOn = false),
                log = listOf(
                    LoggedPoint(Fencer.RED, 3.minutes, 1, 0),
                    LoggedPoint(Fencer.RED, 2.minutes + 55.seconds, 0, 0, deduction = true),
                ),
                timeRemaining = 9.seconds,
                inLastExchange = true,
            ),
            scoreboard.bout,
        )
        assertEquals(1, scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)).score(Fencer.RED))
    }

    @Test
    fun `a bout stored by v1_3 is brought back`() {
        // Written by v1.3, with rulesets and exchanges, and with no flash switch: the flash is off.
        val stored = "180000000000 true 10 true NORDIC_3_2\n120000000000 false 5 true POINTS_ONLY\n8000000000 true true\n" +
            "exchange 175000000000 1 0 3 2\nexchange 170000000000 1 3 - 3\nexchange 165000000000 1 3 2 2\n" +
            "BLUE 160000000000 1 2 deduction"

        val bout = Scoreboard(InMemoryBoutStore(stored)) {}.bout

        assertEquals(
            BoutState(
                settings = Settings(ruleset = Ruleset.NORDIC_3_2),
                nextSettings = Settings(boutLength = 2.minutes, timerOn = false, pointCap = 5),
                log = listOf(
                    LoggedPoint(Fencer.RED, 2.minutes + 55.seconds, 1, 0, hits = mapOf(Fencer.RED to 3, Fencer.BLUE to 2)),
                    LoggedPoint(Fencer.BLUE, 2.minutes + 50.seconds, 1, 3, points = 3, hits = mapOf(Fencer.BLUE to 3)),
                    LoggedPoint(null, 2.minutes + 45.seconds, 1, 3, points = 0, hits = mapOf(Fencer.RED to 2, Fencer.BLUE to 2)),
                    LoggedPoint(Fencer.BLUE, 2.minutes + 40.seconds, 1, 2, deduction = true),
                ),
                timeRemaining = 8.seconds,
                inLastExchange = true,
                sidesSwapped = true,
            ),
            bout,
        )
    }

    @Test
    fun `a bout stored by v1_5 is brought back`() {
        // Written by v1.5, with the flash switch and with no volume buttons switch or doubles switch: both are off.
        val stored = "180000000000 true 10 true POINTS_ONLY true\n120000000000 true 5 false NORDIC_3_2 true\n" +
            "170000000000 false false\nRED 175000000000 1 0"

        val bout = Scoreboard(InMemoryBoutStore(stored)) {}.bout

        assertEquals(
            BoutState(
                settings = Settings(flashOn = true),
                nextSettings = Settings(boutLength = 2.minutes, pointCap = 5, pointCapOn = false, ruleset = Ruleset.NORDIC_3_2, flashOn = true),
                log = listOf(LoggedPoint(Fencer.RED, 2.minutes + 55.seconds, 1, 0)),
                timeRemaining = 2.minutes + 50.seconds,
            ),
            bout,
        )
        assertFalse(bout.settings.volumeButtonsOn)
        assertFalse(bout.settings.doublesOn)
    }

    @Test
    fun `a bout stored by v1_6 is brought back, with no names and the sound off`() {
        // Written by v1.6 and v1.7, with the volume buttons switch, the doubles switch and doubles, and with no names
        // and no sound switch.
        val stored = "180000000000 true 10 true POINTS_ONLY false true true\n180000000000 true 10 true POINTS_ONLY false true true\n" +
            "170000000000 false true\nRED 175000000000 1 0\ndouble 172000000000 1 0"

        val bout = Scoreboard(InMemoryBoutStore(stored)) {}.bout

        assertEquals(
            BoutState(
                settings = Settings(volumeButtonsOn = true, doublesOn = true),
                log = listOf(
                    LoggedPoint(Fencer.RED, 2.minutes + 55.seconds, 1, 0),
                    LoggedPoint(null, 2.minutes + 52.seconds, 1, 0, points = 0, double = true),
                ),
                timeRemaining = 2.minutes + 50.seconds,
                sidesSwapped = true,
            ),
            bout,
        )
        assertEquals(emptyMap(), bout.names)
        assertFalse(bout.settings.soundOn)
        assertFalse(bout.nextSettings.soundOn)
    }

    @Test
    fun `the names, spaces inside included, come back at the next launch with the score and the point log`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Anna  Maria von Name"))
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        scoreboard.handle(RefereeAction.NameFencer(Fencer.BLUE, "Bo"))

        val back = Scoreboard(store) {}.bout

        assertEquals(mapOf(Fencer.RED to "Anna  Maria von Name", Fencer.BLUE to "Bo"), back.names)
        assertEquals(listOf(LoggedPoint(Fencer.BLUE, 3.minutes, 0, 1)), back.log)
    }

    @Test
    fun `a name entered in a new bout comes back at the next launch, and the bout is still not begun`() {
        val store = InMemoryBoutStore()
        Scoreboard(store) {}.handle(RefereeAction.NameFencer(Fencer.RED, "Anna"))

        val back = Scoreboard(store) {}.bout

        assertEquals(mapOf(Fencer.RED to "Anna"), back.names)
        assertFalse(back.begun)
    }

    @Test
    fun `a stored bout whose point log cannot be read gives a bout with its settings, the settings for the next new bout and the side arrangement`() {
        val stored = "180000000000 true 10 true NORDIC_3_2\n120000000000 false 5 true POINTS_ONLY\n8000000000 true true\n" +
            "GREEN 175000000000 1 0"

        val bout = Scoreboard(InMemoryBoutStore(stored)) {}.bout

        assertEquals(
            BoutState(
                settings = Settings(ruleset = Ruleset.NORDIC_3_2),
                nextSettings = Settings(boutLength = 2.minutes, timerOn = false, pointCap = 5),
                sidesSwapped = true,
            ),
            bout,
        )
    }

    @Test
    fun `a stored bout whose settings for the next new bout cannot be read either gives a bout with its settings alone`() {
        val stored = "120000000000 true 5 true NORDIC_3_2\n120000000000 maybe 5 true POINTS_ONLY\n8000000000 true"

        val bout = Scoreboard(InMemoryBoutStore(stored)) {}.bout

        assertEquals(BoutState(Settings(boutLength = 2.minutes, pointCap = 5, ruleset = Ruleset.NORDIC_3_2)), bout)
    }

    @Test
    fun `a settings line with words a newer release added after the ones this release knows, or a theme it added, still reads its settings`() {
        val stored = "120000000000 true 5 true NORDIC_3_2 true true true true LIGHT true false false false false later words\n" +
            "180000000000 false 10 true CUSTOM false false false false - false 180000000000 false 15 true Counter LATER_THEME false 0 3 false true true true later\n" +
            "120000000000 false false"

        val bout = Scoreboard(InMemoryBoutStore(stored)) {}.bout

        assertEquals(
            Settings(boutLength = 2.minutes, pointCap = 5, ruleset = Ruleset.NORDIC_3_2, flashOn = true, volumeButtonsOn = true, doublesOn = true, soundOn = true, theme = Theme.LIGHT, warningsOn = true),
            bout.settings,
        )
        assertEquals(Settings(timerOn = false, ruleset = Ruleset("Counter", timerOn = false, pointCap = 15), simpleModeOn = true, pauseOn = true, countUpOn = true), bout.nextSettings)
    }

    @Test
    fun `stored text whose settings cannot be read starts from the defaults, though the rest reads`() {
        val stored = "180000000000 maybe 10 true POINTS_ONLY\n120000000000 true 5 true POINTS_ONLY\n170000000000 false true\n" +
            "RED 175000000000 1 0"

        assertEquals(BoutState(), Scoreboard(InMemoryBoutStore(stored)) {}.bout)
    }

    @Test
    fun `hits entered and not confirmed are gone after the next launch, and the confirmed exchanges stay`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2)))
        scoreboard.handle(RefereeAction.EnterHit(Fencer.BLUE, 3))
        scoreboard.handle(RefereeAction.ConfirmExchange)
        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 2))

        val nextLaunch = Scoreboard(store) {}

        assertEquals(emptyMap(), nextLaunch.bout.hits)
        assertEquals(3, nextLaunch.bout.score(Fencer.BLUE))
        assertEquals(Ruleset.NORDIC_3_2, nextLaunch.bout.settings.ruleset)
    }

    @Test
    fun `a confirmed exchange gives its point signal once, whatever the points`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = Scoreboard(InMemoryBoutStore()) { signals += it }
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2)))
        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        scoreboard.handle(RefereeAction.ConfirmExchange)

        assertEquals(listOf(Signal.RED_POINT), signals)
    }

    @Test
    fun `a new bout started after the bout timer ran is still new at the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(30.seconds)
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(3.minutes, Scoreboard(store) {}.bout.timeRemaining)
    }

    @Test
    fun `the scoreboard keeps the bout as the referee acts`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}

        val bout = scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))

        assertEquals(1, bout.score(Fencer.BLUE))
        assertEquals(1, scoreboard.bout.score(Fencer.BLUE))
    }

    @Test
    fun `a point that reaches the point cap gives its point signal, then the end-of-bout signal`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = Scoreboard(InMemoryBoutStore()) { signals += it }
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(pointCap = 1)))

        val bout = scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        assertEquals(listOf(Signal.RED_POINT, Signal.END_OF_BOUT), signals)
        assertEquals(1, bout.score(Fencer.RED))
    }

    @Test
    fun `elapsed time into the last ten seconds gives the last-exchange signal once, across a pause and resume`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = Scoreboard(InMemoryBoutStore()) { signals += it }
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(boutLength = 1.minutes)))

        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(51.seconds)
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.handle(RefereeAction.ToggleTimer)
        val bout = scoreboard.elapse(1.seconds)

        assertEquals(listOf(Signal.LAST_EXCHANGE), signals)
        assertEquals(8.seconds, bout.timeRemaining)
        assertTrue(bout.timerRunning)
    }

    @Test
    fun `a bout timer reading is rounded up to whole seconds, so it shows zero only once the bout timer has stopped`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        val full = scoreboard.bout.timeRemaining.reading()
        scoreboard.handle(RefereeAction.ToggleTimer)

        scoreboard.elapse(1.minutes + 54.seconds + 500.milliseconds)
        val logged = scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)).log.single().timeRemaining.reading()
        val almostOut = scoreboard.elapse(1.minutes + 5.seconds + 499.milliseconds)
        val out = scoreboard.elapse(1.milliseconds)

        assertEquals("3:00", full)
        assertEquals("1:06", logged)
        assertEquals("0:01", almostOut.timeRemaining.reading())
        assertTrue(almostOut.timerRunning)
        assertEquals("0:00", out.timeRemaining.reading())
        assertFalse(out.timerRunning)
    }
}
