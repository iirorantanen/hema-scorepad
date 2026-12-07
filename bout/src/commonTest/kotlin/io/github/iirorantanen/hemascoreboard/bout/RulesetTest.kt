package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val nordic = BoutState(Settings(ruleset = Ruleset.NORDIC_3_2))

/** Enters each hit, as taps on the zones, then confirms the exchange. */
private fun BoutState.exchange(vararg hits: Pair<Fencer, Int>): BoutUpdate =
    hits.fold(this) { bout, (fencer, hit) -> bout.handle(RefereeAction.EnterHit(fencer, hit)).state }
        .handle(RefereeAction.ConfirmExchange)

private val bothHits = mapOf(Fencer.RED to 3, Fencer.BLUE to 2)

/** Enters a hit for each fencer, not confirmed. */
private fun BoutState.hitBoth(): BoutState =
    bothHits.entries.fold(this) { bout, (fencer, hit) -> bout.handle(RefereeAction.EnterHit(fencer, hit)).state }

class RulesetTest {
    @Test
    fun `Blue 3 and Red 2 confirmed gives Blue one point, one Blue point signal and one entry with both hits`() {
        val update = nordic.exchange(Fencer.BLUE to 3, Fencer.RED to 2)

        assertEquals(0, update.state.score(Fencer.RED))
        assertEquals(1, update.state.score(Fencer.BLUE))
        assertEquals(listOf(Signal.BLUE_POINT), update.signals)
        assertEquals(
            listOf(LoggedPoint(Fencer.BLUE, 3.minutes, 0, 1, points = 1, hits = mapOf(Fencer.BLUE to 3, Fencer.RED to 2))),
            update.state.log,
        )
    }

    @Test
    fun `Blue 2 and Red 3 confirmed gives Red one point`() {
        val update = nordic.exchange(Fencer.BLUE to 2, Fencer.RED to 3)

        assertEquals(1, update.state.score(Fencer.RED))
        assertEquals(0, update.state.score(Fencer.BLUE))
        assertEquals(listOf(Signal.RED_POINT), update.signals)
    }

    @Test
    fun `Blue 3 alone confirmed gives Blue three points and one Blue point signal`() {
        val update = nordic.exchange(Fencer.BLUE to 3)

        assertEquals(3, update.state.score(Fencer.BLUE))
        assertEquals(listOf(Signal.BLUE_POINT), update.signals)
        assertEquals(LoggedPoint(Fencer.BLUE, 3.minutes, 0, 3, points = 3, hits = mapOf(Fencer.BLUE to 3)), update.state.log.single())
    }

    @Test
    fun `equal hits confirmed change no score and give no signal, but the exchange gets an entry`() {
        val update = nordic.exchange(Fencer.BLUE to 3, Fencer.RED to 3)

        assertEquals(0, update.state.score(Fencer.RED))
        assertEquals(0, update.state.score(Fencer.BLUE))
        assertEquals(emptyList(), update.signals)
        assertEquals(LoggedPoint(null, 3.minutes, 0, 0, points = 0, hits = mapOf(Fencer.BLUE to 3, Fencer.RED to 3)), update.state.log.single())
    }

    @Test
    fun `a tap on the other zone changes the fencer's hit and a tap on the lit zone clears it`() {
        val three = nordic.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state
        val changed = three.handle(RefereeAction.EnterHit(Fencer.RED, 2))
        val cleared = changed.state.handle(RefereeAction.EnterHit(Fencer.RED, 2)).state

        assertEquals(mapOf(Fencer.RED to 3), three.hits)
        assertEquals(mapOf(Fencer.RED to 2), changed.state.hits)
        assertEquals(emptyList(), changed.signals)
        assertEquals(emptyMap(), cleared.hits)
        assertEquals(emptyList(), cleared.log)
    }

    @Test
    fun `entered hits reach neither the score nor the point log before the exchange is confirmed`() {
        val entered = nordic.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state

        assertEquals(0, entered.score(Fencer.RED))
        assertEquals(emptyList(), entered.log)
    }

    @Test
    fun `confirming with no hit entered changes nothing`() {
        val update = nordic.exchange(Fencer.RED to 3).state.handle(RefereeAction.ConfirmExchange)

        assertEquals(3, update.state.score(Fencer.RED))
        assertEquals(1, update.state.log.size)
        assertEquals(emptyList(), update.signals)
    }

    @Test
    fun `under Points only a hit enters nothing and a tap on a half awards a point`() {
        val bout = BoutState().handle(RefereeAction.EnterHit(Fencer.RED, 3)).state

        assertEquals(emptyMap(), bout.hits)
        assertEquals(emptyList(), bout.handle(RefereeAction.ConfirmExchange).state.log)
        assertEquals(1, bout.handle(RefereeAction.AwardPoint(Fencer.RED)).state.score(Fencer.RED))
    }

    @Test
    fun `under Nordic 3-2 a hit of a value the ruleset lacks enters nothing, and a tap on a half awards nothing`() {
        assertEquals(emptyMap(), nordic.handle(RefereeAction.EnterHit(Fencer.RED, 1)).state.hits)
        assertEquals(nordic, nordic.handle(RefereeAction.AwardPoint(Fencer.RED)).state)
    }

    /** Red 8, Blue 6 under Nordic 3-2 with the point cap at 10, the bout timer running. */
    private val red8Blue6 = listOf(Fencer.RED to 3, Fencer.BLUE to 3, Fencer.RED to 3, Fencer.BLUE to 3, Fencer.RED to 2)
        .fold(nordic.handle(RefereeAction.ToggleTimer).state) { bout, hit -> bout.exchange(hit).state }

    @Test
    fun `the exchange that reaches the point cap can pass it, gives the end-of-bout signal once and stops the bout timer`() {
        val update = red8Blue6.exchange(Fencer.RED to 3)

        assertEquals(11, update.state.score(Fencer.RED))
        assertEquals(listOf(Signal.RED_POINT, Signal.END_OF_BOUT), update.signals)
        assertFalse(update.state.timerRunning)
    }

    @Test
    fun `past the point cap a tap on any zone enters nothing and no exchange can be confirmed`() {
        val ended = red8Blue6.exchange(Fencer.RED to 3).state

        val update = ended.exchange(Fencer.BLUE to 3, Fencer.RED to 2)

        assertEquals(ended, update.state)
        assertEquals(emptyList(), update.signals)
    }

    @Test
    fun `undo of the exchange past the point cap restores the score and opens the bout again`() {
        val undone = red8Blue6.exchange(Fencer.RED to 3).state.handle(RefereeAction.Undo).state

        assertEquals(8, undone.score(Fencer.RED))
        assertEquals(mapOf(Fencer.BLUE to 2), undone.handle(RefereeAction.EnterHit(Fencer.BLUE, 2)).state.hits)
    }

    @Test
    fun `a deduction that takes the score back below the point cap opens the bout again`() {
        val atCap = red8Blue6.exchange(Fencer.RED to 2).state
        val deducted = atCap.handle(RefereeAction.DeductPoint(Fencer.RED)).state

        assertEquals(emptyMap(), atCap.handle(RefereeAction.EnterHit(Fencer.BLUE, 2)).state.hits)
        assertEquals(9, deducted.score(Fencer.RED))
        assertEquals(listOf(Signal.RED_POINT, Signal.END_OF_BOUT), deducted.exchange(Fencer.RED to 2).signals)
    }

    @Test
    fun `with hits entered, undo clears them and leaves the point log unchanged`() {
        val entered = red8Blue6.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state

        val undone = entered.handle(RefereeAction.Undo).state

        assertEquals(emptyMap(), undone.hits)
        assertEquals(red8Blue6.log, undone.log)
    }

    @Test
    fun `undo after a confirmed exchange restores the score before it`() {
        val undone = red8Blue6.exchange(Fencer.BLUE to 3, Fencer.RED to 2).state.handle(RefereeAction.Undo).state

        assertEquals(red8Blue6.log, undone.log)
        assertEquals(6, undone.score(Fencer.BLUE))
    }

    @Test
    fun `the bout timer keeps running while an exchange is entered`() {
        val entered = red8Blue6.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state.elapse(5.seconds).state

        assertTrue(entered.timerRunning)
        assertEquals(red8Blue6.timeRemaining - 5.seconds, entered.timeRemaining)
    }

    @Test
    fun `a new bout clears the hits being entered`() {
        val entered = nordic.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state

        assertEquals(emptyMap(), entered.handle(RefereeAction.NewBout).state.hits)
    }

    @Test
    fun `before the bout has begun, each switch turned on or off keeps the hits entered and the bout not begun`() {
        val switches = listOf<(Settings, Boolean) -> Settings>(
            { s, on -> s.copy(flashOn = on) },
            { s, on -> s.copy(soundOn = on) },
            { s, on -> s.copy(volumeButtonsOn = on) },
            { s, on -> s.copy(doublesOn = on) },
        )
        for (switch in switches) {
            for (on in listOf(true, false)) {
                val entered = BoutState(switch(nordic.settings, !on)).hitBoth()
                val changed = entered.handle(RefereeAction.ChangeSettings(switch(entered.settings, on))).state

                assertEquals(switch(entered.settings, on), changed.settings)
                assertEquals(bothHits, changed.hits)
                assertFalse(changed.begun)
            }
        }
    }

    @Test
    fun `before the bout has begun, a changed bout length or point cap applies and keeps the hits entered`() {
        val changes = listOf(
            nordic.settings.copy(boutLength = 2.minutes),
            nordic.settings.copy(pointCap = 5),
            nordic.settings.copy(timerOn = false),
            nordic.settings.copy(pointCapOn = false),
        )
        for (chosen in changes) {
            val changed = nordic.hitBoth().handle(RefereeAction.ChangeSettings(chosen)).state

            assertEquals(chosen, changed.settings)
            assertEquals(chosen.boutLength, changed.timeRemaining)
            assertEquals(bothHits, changed.hits)
            assertFalse(changed.begun)
        }
    }

    @Test
    fun `choosing Nordic 3-2 again while it is in effect keeps the hits entered`() {
        val changed = nordic.hitBoth().handle(RefereeAction.ChangeSettings(nordic.settings)).state

        assertEquals(bothHits, changed.hits)
    }

    @Test
    fun `choosing Points only before the bout has begun clears the hits entered and applies its defaults`() {
        val changed = BoutState(Settings(boutLength = 2.minutes, pointCap = 5, ruleset = Ruleset.NORDIC_3_2)).hitBoth()
            .handle(RefereeAction.ChangeSettings(Settings(boutLength = 2.minutes, pointCap = 5, ruleset = Ruleset.POINTS_ONLY))).state

        assertEquals(emptyMap(), changed.hits)
        assertEquals(Settings(ruleset = Ruleset.POINTS_ONLY), changed.settings)
    }

    @Test
    fun `hits kept across a settings change confirm with the score the new settings give`() {
        val update = nordic.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state
            .handle(RefereeAction.ChangeSettings(nordic.settings.copy(boutLength = 2.minutes))).state
            .handle(RefereeAction.ConfirmExchange)

        assertEquals(listOf(LoggedPoint(Fencer.RED, 2.minutes, 3, 0, points = 3, hits = mapOf(Fencer.RED to 3))), update.state.log)
        assertEquals(listOf(Signal.RED_POINT), update.signals)
    }

    @Test
    fun `undo of an exchange confirmed from hits kept across a settings change leaves the bout not begun, with the new settings`() {
        val undone = nordic.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state
            .handle(RefereeAction.ChangeSettings(nordic.settings.copy(boutLength = 2.minutes))).state
            .handle(RefereeAction.ConfirmExchange).state
            .handle(RefereeAction.Undo).state

        assertFalse(undone.begun)
        assertEquals(emptyMap(), undone.hits)
        assertEquals(0, undone.score(Fencer.RED))
        assertEquals(2.minutes, undone.settings.boutLength)
    }

    @Test
    fun `hits kept across a lowered point cap that the exchange reaches end the bout when confirmed`() {
        val update = nordic.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state
            .handle(RefereeAction.ChangeSettings(nordic.settings.copy(pointCap = 3))).state
            .handle(RefereeAction.ConfirmExchange)

        assertEquals(3, update.state.score(Fencer.RED))
        assertEquals(listOf(Signal.RED_POINT, Signal.END_OF_BOUT), update.signals)
    }

    @Test
    fun `choosing Nordic 3-2 sets the bout length and the point cap to its defaults, both on`() {
        val chosen = BoutState(Settings(boutLength = 2.minutes, pointCapOn = false))
            .handle(RefereeAction.ChangeSettings(Settings(boutLength = 2.minutes, pointCapOn = false, ruleset = Ruleset.NORDIC_3_2))).state

        assertEquals(Settings(3.minutes, timerOn = true, pointCap = 10, pointCapOn = true, ruleset = Ruleset.NORDIC_3_2), chosen.settings)
        assertEquals(3.minutes, chosen.timeRemaining)
    }

    @Test
    fun `a bout length and point cap changed under the same ruleset stay as chosen`() {
        val changed = nordic.handle(RefereeAction.ChangeSettings(Settings(boutLength = 2.minutes, ruleset = Ruleset.NORDIC_3_2))).state

        assertEquals(2.minutes, changed.settings.boutLength)
    }

    @Test
    fun `a ruleset chosen in a bout that has begun applies from the next new bout`() {
        val begun = BoutState().handle(RefereeAction.AwardPoint(Fencer.RED)).state
            .handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2))).state

        assertEquals(Ruleset.POINTS_ONLY, begun.settings.ruleset)
        assertEquals(2, begun.handle(RefereeAction.AwardPoint(Fencer.RED)).state.score(Fencer.RED))
        assertEquals(Ruleset.NORDIC_3_2, begun.handle(RefereeAction.NewBout).state.settings.ruleset)
    }

    @Test
    fun `under Points only one fencer at the point cap leaves the other to be awarded points up to it`() {
        val red10 = (1..10).fold(BoutState()) { bout, _ -> bout.handle(RefereeAction.AwardPoint(Fencer.RED)).state }

        val blue10 = (1..11).fold(red10) { bout, _ -> bout.handle(RefereeAction.AwardPoint(Fencer.BLUE)).state }

        assertEquals(10, blue10.score(Fencer.BLUE))
    }

    @Test
    fun `a bout with exchanges written out and read back has the same point log and ruleset, without the hits being entered`() {
        val bout = nordic.exchange(Fencer.RED to 3, Fencer.BLUE to 2).state
            .exchange(Fencer.BLUE to 2, Fencer.RED to 2).state
            .exchange(Fencer.BLUE to 3).state
            .handle(RefereeAction.EnterHit(Fencer.RED, 3)).state

        val readBack = assertNotNull(BoutState.fromText(bout.toText()))

        assertEquals(bout.log, readBack.log)
        assertEquals(bout.settings, readBack.settings)
        assertEquals(emptyMap(), readBack.hits)
    }

    @Test
    fun `an exchange with a hit the bout's ruleset lacks reads back as nothing`() {
        val text = nordic.exchange(Fencer.RED to 3).state.toText()

        assertNotNull(BoutState.fromText(text))
        assertNull(BoutState.fromText(text.replace(" NORDIC_3_2", " POINTS_ONLY")))
        assertNull(BoutState.fromText(text.replace(" 3 -", " 4 -")))
        assertNull(BoutState.fromText(text.replace(" 3 -", " - -")))
        assertNull(BoutState.fromText(text.replace(" 3 -", " 3 - -")))
    }

    @Test
    fun `under Nordic 3-2 with the point cap off, scores are not limited`() {
        val bout = (1..5).fold(BoutState(Settings(pointCapOn = false, ruleset = Ruleset.NORDIC_3_2))) { bout, _ ->
            bout.exchange(Fencer.RED to 3).state
        }

        assertEquals(15, bout.score(Fencer.RED))
        assertEquals(listOf(Signal.RED_POINT), bout.exchange(Fencer.RED to 3).signals)
    }
}
