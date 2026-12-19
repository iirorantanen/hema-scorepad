package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun Scoreboard.change(changed: Settings.() -> Settings) = handle(RefereeAction.ChangeSettings(bout.nextSettings.changed()))

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

class ClickerTest {
    private val on = BoutState(Settings(clickerOn = true))

    @Test
    fun `the left key stands for the half on the left side of the display and the right key for the half on the right side`() {
        assertEquals(Fencer.RED, on.fencerFor(ClickerKey.LEFT))
        assertEquals(Fencer.BLUE, on.fencerFor(ClickerKey.RIGHT))
    }

    @Test
    fun `after swap sides each key stands for the other fencer`() {
        val swapped = on.handle(RefereeAction.SwapSides).state

        assertEquals(Fencer.BLUE, swapped.fencerFor(ClickerKey.LEFT))
        assertEquals(Fencer.RED, swapped.fencerFor(ClickerKey.RIGHT))
    }

    @Test
    fun `a key goes by the side of the display, so in landscape it stands for the same half as a volume button on that side`() {
        // In either landscape rotation the volume button nearer the left end of the display stands for the half on the left side.
        listOf(1 to VolumeButton.UP, 3 to VolumeButton.DOWN).forEach { (rotation, leftButton) ->
            val both = BoutState(Settings(clickerOn = true, volumeButtonsOn = true))
            listOf(both, both.handle(RefereeAction.SwapSides).state).forEach { bout ->
                assertEquals(bout.fencerFor(leftButton, rotation), bout.fencerFor(ClickerKey.LEFT), "rotation $rotation")
            }
        }
    }

    @Test
    fun `the keys score with the clicker switch on under a ruleset without hits, also with the volume buttons on`() {
        assertTrue(on.clickerScores)
        assertTrue(BoutState(Settings(clickerOn = true, volumeButtonsOn = true)).clickerScores)
        assertTrue(BoutState(Settings(clickerOn = true, volumeButtonsOn = true)).volumeButtonsScore)
    }

    @Test
    fun `with the switch off, under Nordic 3-2, under a custom ruleset with hits or in simple mode a key stands for no fencer`() {
        val counter = Ruleset("Counter", hits = listOf(2, 1))
        listOf(
            Settings(),
            Settings(volumeButtonsOn = true),
            Settings(clickerOn = true, ruleset = Ruleset.NORDIC_3_2),
            Settings(clickerOn = true, ruleset = counter),
            Settings(clickerOn = true, simpleModeOn = true).inEffect,
        ).forEach { settings ->
            val bout = BoutState(settings)
            assertFalse(bout.clickerScores, "$settings")
            ClickerKey.entries.forEach { assertEquals(null, bout.fencerFor(it), "$settings") }
        }
    }

    @Test
    fun `a point and a deduction for the fencer a key stands for give the same signal and log entry as the half, and undo takes the deduction back`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = Scoreboard(InMemoryBoutStore(on.toText())) { signals += it }
        val left = scoreboard.bout.fencerFor(ClickerKey.LEFT)!!

        scoreboard.handle(RefereeAction.AwardPoint(left))
        scoreboard.handle(RefereeAction.DeductPoint(left))

        assertEquals(listOf(Signal.RED_POINT, Signal.DEDUCTION), signals)
        assertEquals(listOf("Red", "Red −1"), scoreboard.bout.log.map { it.label() })
        assertEquals(1, scoreboard.handle(RefereeAction.Undo).score(Fencer.RED))
    }

    @Test
    fun `switched on or off during a bout, the switch takes effect at once, and a new bout or another ruleset keeps it`() {
        val scoreboard = Scoreboard(InMemoryBoutStore(BoutState().toText())) {}
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        assertTrue(scoreboard.change { copy(clickerOn = true) }.clickerScores)
        assertTrue(scoreboard.handle(RefereeAction.NewBout).clickerScores)
        assertTrue(scoreboard.change { copy(ruleset = Ruleset.NORDIC_3_2) }.nextSettings.clickerOn)
        assertTrue(scoreboard.change { copy(ruleset = Ruleset.POINTS_ONLY) }.clickerScores)
        assertFalse(scoreboard.change { copy(clickerOn = false) }.clickerScores)
    }

    @Test
    fun `while a pool is open, the switch can be switched and takes effect at once`() {
        val scoreboard = Scoreboard(InMemoryBoutStore(BoutState().toText())) {}
        scoreboard.startPool(listOf("Anna", "Bea", "Cat"))
        scoreboard.openPoolBout(0)

        assertTrue(scoreboard.change { copy(clickerOn = true) }.clickerScores)
    }

    @Test
    fun `the switch is off by default and comes back at the next launch`() {
        assertFalse(Settings().clickerOn)
        val store = InMemoryBoutStore(BoutState().toText())
        Scoreboard(store) {}.change { copy(clickerOn = true) }

        val back = Scoreboard(store) {}.bout

        assertTrue(back.settings.clickerOn)
        assertTrue(back.nextSettings.clickerOn)
    }

    @Test
    fun `the switch is written after every word a build before it reads, so that build reads the rest as saved`() {
        val counter = Ruleset("Counter", doublePoints = 2, doubleLimit = 4, doubleLimitOn = true)
        listOf(Settings(simpleModeOn = true, pauseOn = true, countUpOn = true), Settings(ruleset = counter, warningsOn = true, volumeButtonsOn = true), Settings(ruleset = Ruleset.NORDIC_3_2, flashOn = true)).forEach { settings ->
            listOf(true, false).forEach { on ->
                // A custom ruleset's warning limit, written after it, left out.
                val text = settings.copy(clickerOn = on).textBeforeWarningLimit()

                assertEquals("$on", text.substringAfterLast(' '))
                // A build before the clicker switch leaves the last word unread, and so reads settings it wrote with the switch off.
                assertEquals(settings, readSettings(text.substringBeforeLast(' ')))
                assertEquals(settings.copy(clickerOn = on), readSettings(text))
            }
        }
    }
}

class ClickerTimerKeyTest {
    private val on = Settings(clickerOn = true)
    private val timerKeys = TapKey.entries - TapKey.BACKSPACE

    /** The bout after a press of [key], or null while the key keeps its usual meaning. */
    private fun BoutState.press(key: TapKey, ctrlAltOrMeta: Boolean = false) = actionFor(key, ctrlAltOrMeta)?.let { handle(it) }

    @Test
    fun `with the switch on F5, Escape, B and the full stop each start a paused bout timer and pause a running one, under every ruleset and with sides swapped`() {
        val counter = Ruleset("Counter", hits = listOf(2, 1))
        listOf(on, on.copy(ruleset = Ruleset.NORDIC_3_2), on.copy(ruleset = counter)).forEach { settings ->
            listOf(BoutState(settings), BoutState(settings).then(RefereeAction.SwapSides)).forEach { bout ->
                timerKeys.forEach { key ->
                    val started = bout.press(key)!!
                    assertTrue(started.state.timerRunning, "$key $settings")
                    assertEquals(emptyList(), started.signals, "$key $settings")
                    assertFalse(started.state.press(key)!!.state.timerRunning, "$key $settings")
                }
            }
        }
    }

    @Test
    fun `with the switch off, in simple mode or with Ctrl, Alt or Meta held a timer key keeps its usual meaning`() {
        listOf(Settings(), Settings(volumeButtonsOn = true), on.copy(simpleModeOn = true).inEffect).forEach { settings ->
            timerKeys.forEach { assertNull(BoutState(settings).press(it), "$it $settings") }
        }
        timerKeys.forEach { assertNull(BoutState(on).press(it, ctrlAltOrMeta = true), "$it") }
    }

    @Test
    fun `where a tap on the bout timer does nothing the timer keys still work, so the scoreboard takes them, and change nothing`() {
        val red = RefereeAction.AwardPoint(Fencer.RED)
        val limits = Ruleset("Limits", doubleLimit = 1, doubleLimitOn = true, warningLimit = 1, warningLimitOn = true)
        listOf(
            "point cap" to BoutState(on.copy(pointCap = 1)).then(red),
            "losing score" to BoutState(on.copy(ruleset = Ruleset("Losing", belowZero = true, losingScore = -1, losingScoreOn = true))).then(RefereeAction.DeductPoint(Fencer.RED)),
            "double limit" to BoutState(on.copy(ruleset = limits, doublesOn = true)).then(RefereeAction.RecordDouble),
            "warning limit" to BoutState(on.copy(ruleset = limits, warningsOn = true)).then(RefereeAction.RecordWarning(Fencer.RED)),
            "exchange limit" to BoutState(on.copy(ruleset = Ruleset("Exchanges", hits = listOf(3, 2), exchangeLimit = 1, exchangeLimitOn = true))).then(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange),
            "no hit points left" to BoutState(on).then(RefereeAction.SaveRuleset(Ruleset("Health", hits = listOf(3), hitPoints = true, pointCap = 3)), RefereeAction.EnterHit(Fencer.BLUE, 3), RefereeAction.ConfirmExchange),
            "0:00" to BoutState(on).then(RefereeAction.ToggleTimer).elapse(on.boutLength).state,
            "bout timer off" to BoutState(on.copy(timerOn = false)),
        ).forEach { (where, bout) ->
            assertFalse(bout.timerRunning, where)
            assertFalse(bout.timerCanBeStarted, where)
            timerKeys.forEach { assertEquals(BoutUpdate(bout, emptyList()), bout.press(it), "$it $where") }
        }
    }
}

class ClickerUndoKeyTest {
    private val on = Settings(clickerOn = true)

    /** The bout after a press of Backspace, or null while it keeps its usual meaning. */
    private fun BoutState.backspace(ctrlAltOrMeta: Boolean = false) = actionFor(TapKey.BACKSPACE, ctrlAltOrMeta)?.let { handle(it) }

    @Test
    fun `with the switch on Backspace takes back the most recent entry as Undo does, with no signal, under every ruleset and with sides swapped`() {
        val counter = Ruleset("Counter", hits = listOf(2, 1))
        listOf(on, on.copy(ruleset = Ruleset.NORDIC_3_2), on.copy(ruleset = counter)).forEach { settings ->
            val hit = settings.ruleset.hits.firstOrNull()
            val entries = Fencer.entries.flatMap { if (hit == null) listOf(RefereeAction.AwardPoint(it)) else listOf(RefereeAction.EnterHit(it, hit), RefereeAction.ConfirmExchange) }
            listOf(BoutState(settings), BoutState(settings).then(RefereeAction.SwapSides)).forEach { bout ->
                val scored = bout.then(*entries.toTypedArray())
                val undone = scored.backspace()!!

                assertEquals(2, scored.log.size, "$settings")
                assertEquals(scored.handle(RefereeAction.Undo), undone, "$settings")
                assertEquals(1, undone.state.log.size, "$settings")
                assertEquals(emptyList(), undone.signals, "$settings")
            }
        }
    }

    @Test
    fun `with hits entered and not confirmed Backspace clears them and leaves the point log as it was`() {
        val bout = BoutState(on.copy(ruleset = Ruleset.NORDIC_3_2)).then(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange, RefereeAction.EnterHit(Fencer.BLUE, 3))

        val cleared = bout.backspace()!!.state

        assertEquals(1, bout.log.size)
        assertEquals(emptyMap(), cleared.hits)
        assertEquals(bout.log, cleared.log)
    }

    @Test
    fun `Backspace leaves the bout timer as it was`() {
        val running = BoutState(on).then(RefereeAction.ToggleTimer, RefereeAction.AwardPoint(Fencer.RED))
        val paused = BoutState(on).then(RefereeAction.AwardPoint(Fencer.RED))

        assertTrue(running.backspace()!!.state.timerRunning)
        assertFalse(paused.backspace()!!.state.timerRunning)
    }

    @Test
    fun `with an empty point log and no hits entered Backspace still works, so the scoreboard takes it, and changes nothing`() {
        val bout = BoutState(on)

        assertEquals(BoutUpdate(bout, emptyList()), bout.backspace())
    }

    @Test
    fun `with the switch off, in simple mode or with Ctrl, Alt or Meta held Backspace keeps its usual meaning`() {
        listOf(Settings(), Settings(volumeButtonsOn = true), on.copy(simpleModeOn = true).inEffect).forEach { settings ->
            assertNull(BoutState(settings).then(RefereeAction.AwardPoint(Fencer.RED)).backspace(), "$settings")
        }
        assertNull(BoutState(on).then(RefereeAction.AwardPoint(Fencer.RED)).backspace(ctrlAltOrMeta = true))
    }
}
