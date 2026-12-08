package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The referee's own choices: Nordic 3–2 with doubles, warnings, the flash, the sound and the volume buttons on. */
private val chosen = Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, pointCap = 7, doublesOn = true, warningsOn = true, flashOn = true, soundOn = true, volumeButtonsOn = true)

/** What a bout under simple mode is fenced under, with the bout length and the point cap of [settings]. */
private fun simple(settings: Settings) = Settings(boutLength = settings.boutLength, timerOn = settings.timerOn, pointCap = settings.pointCap, pointCapOn = settings.pointCapOn)

private fun Scoreboard.change(changed: Settings.() -> Settings) = handle(RefereeAction.ChangeSettings(bout.nextSettings.changed()))

class SimpleModeTest {
    @Test
    fun `a scoreboard with no saved settings starts with simple mode on, under Points only with everything else off`() {
        val bout = Scoreboard(InMemoryBoutStore()) {}.bout

        assertTrue(bout.nextSettings.simpleModeOn)
        assertEquals(Settings(), bout.settings)
        assertEquals(bout.settings, bout.nextSettings.inEffect)
    }

    @Test
    fun `switched on before the bout has begun, simple mode fences it under Points only, and switched off brings back the referee's choices`() {
        val scoreboard = Scoreboard(InMemoryBoutStore(BoutState(chosen).toText())) {}

        val on = scoreboard.change { copy(simpleModeOn = true) }

        assertEquals(simple(chosen), on.settings)
        assertEquals(chosen.copy(simpleModeOn = true), on.nextSettings)
        assertFalse(on.doubleCanBeRecorded)
        assertEquals(on, on.handle(RefereeAction.RecordWarning(Fencer.RED)).state)
        assertFalse(on.volumeButtonsScore)

        val off = scoreboard.change { copy(simpleModeOn = false) }

        assertEquals(chosen, off.settings)
        assertEquals(chosen, off.nextSettings)
    }

    @Test
    fun `switched on during a bout, simple mode turns off the flash, the sound and the volume buttons at once, and the rest from the next new bout`() {
        val scoreboard = Scoreboard(InMemoryBoutStore(BoutState(chosen).toText())) {}
        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        scoreboard.handle(RefereeAction.ConfirmExchange)

        val on = scoreboard.change { copy(simpleModeOn = true) }

        assertEquals(chosen.copy(flashOn = false, soundOn = false, volumeButtonsOn = false), on.settings)
        assertTrue(on.doubleCanBeRecorded)
        assertEquals(1, on.handle(RefereeAction.RecordWarning(Fencer.BLUE)).state.warnings(Fencer.BLUE))

        assertEquals(simple(chosen), scoreboard.handle(RefereeAction.NewBout).settings)
    }

    @Test
    fun `switched off during a bout, simple mode brings back the flash, the sound and the volume buttons at once, and the ruleset from the next new bout`() {
        val scoreboard = Scoreboard(InMemoryBoutStore(BoutState(simple(chosen), nextSettings = chosen.copy(simpleModeOn = true)).toText())) {}
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        val off = scoreboard.change { copy(simpleModeOn = false) }

        assertEquals(simple(chosen).copy(flashOn = true, soundOn = true, volumeButtonsOn = true), off.settings)
        assertEquals(chosen, scoreboard.handle(RefereeAction.NewBout).settings)
    }

    @Test
    fun `an undo that leaves the bout not begun applies simple mode switched on during it`() {
        val scoreboard = Scoreboard(InMemoryBoutStore(BoutState(chosen).toText())) {}
        scoreboard.handle(RefereeAction.RecordWarning(Fencer.RED))
        scoreboard.change { copy(simpleModeOn = true) }

        assertEquals(simple(chosen), scoreboard.handle(RefereeAction.Undo).settings)
    }

    @Test
    fun `switching simple mode on or off leaves the bout length, the point cap and their switches as they are`() {
        val own = chosen.copy(boutLength = 95.seconds, timerOn = false, pointCap = 12, pointCapOn = false)
        val scoreboard = Scoreboard(InMemoryBoutStore(BoutState(own).toText())) {}

        val on = scoreboard.change { copy(simpleModeOn = true) }
        val off = scoreboard.change { copy(simpleModeOn = false) }

        listOf(on.settings, on.nextSettings, off.settings, off.nextSettings).forEach { settings ->
            assertEquals(listOf(95.seconds, false, 12, false), listOf(settings.boutLength, settings.timerOn, settings.pointCap, settings.pointCapOn))
        }
    }

    @Test
    fun `while a pool is open simple mode cannot be changed`() {
        val scoreboard = Scoreboard(InMemoryBoutStore(BoutState().toText())) {}
        scoreboard.startPool(listOf("Anna", "Bea", "Cat"))

        val bout = scoreboard.change { copy(simpleModeOn = true) }

        assertFalse(bout.nextSettings.simpleModeOn)
    }

    @Test
    fun `New bout under simple mode keeps the bout's result`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))

        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(mapOf(Fencer.RED to 1, Fencer.BLUE to 0), scoreboard.results.single().scores)
    }

    @Test
    fun `simple mode and the referee's choices behind it come back at the next launch`() {
        val store = InMemoryBoutStore(BoutState(chosen).toText())
        Scoreboard(store) {}.change { copy(simpleModeOn = true) }

        val back = Scoreboard(store) {}.bout

        assertEquals(simple(chosen), back.settings)
        assertEquals(chosen.copy(simpleModeOn = true), back.nextSettings)
    }

    @Test
    fun `settings saved by v1_8 come back with simple mode off and everything else as saved`() {
        val stored = "180000000000 true 10 true NORDIC_3_2 true false true true STANDARD\n" +
            "180000000000 true 10 true NORDIC_3_2 true false true true STANDARD\n" +
            "180000000000 false false"

        val bout = Scoreboard(InMemoryBoutStore(stored)) {}.bout

        val saved = Settings(ruleset = Ruleset.NORDIC_3_2, flashOn = true, doublesOn = true, soundOn = true)
        assertEquals(saved, bout.settings)
        assertEquals(saved, bout.nextSettings)
    }

    @Test
    fun `settings saved by a build before simple mode come back with it off, a custom ruleset's double rules included`() {
        val counter = Ruleset("Counter", doublePoints = 2, doubleLimit = 4, doubleLimitOn = true)
        val custom = Settings(ruleset = counter, warningsOn = true)
        // Without the simple mode switch and the pause switch after it.
        val beforeSimpleMode = { settings: Settings -> settings.toText().substringBeforeLast(' ').substringBeforeLast(' ') }

        assertEquals(custom, readSettings(beforeSimpleMode(custom)))
        assertEquals(chosen, readSettings(beforeSimpleMode(chosen)))
    }

    @Test
    fun `the switch is written after every word a build before simple mode reads, so that build reads the rest as saved`() {
        val counter = Ruleset("Counter", doublePoints = 2, doubleLimit = 4, doubleLimitOn = true)
        listOf(chosen, chosen.copy(ruleset = counter), Settings()).forEach { settings ->
            listOf(true, false).forEach { on ->
                // The pause switch and the count-up switch, written after it, left out.
                val text = settings.copy(simpleModeOn = on).textBeforeExchangeLimit().substringBeforeLast(' ').substringBeforeLast(' ')

                assertEquals("$on", text.substringAfterLast(' '))
                // A build before simple mode leaves the last word unread.
                assertEquals(settings, readSettings(text.substringBeforeLast(' ')))
                assertEquals(settings.copy(simpleModeOn = on), readSettings(text))
            }
        }
    }
}
