package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val pointsOnly = BoutState(Settings(doublesOn = true))
private val nordic = BoutState(Settings(ruleset = Ruleset.NORDIC_3_2, doublesOn = true))

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private fun BoutState.award(fencer: Fencer, times: Int) = then(*Array(times) { RefereeAction.AwardPoint(fencer) })

class DoubleTest {
    @Test
    fun `under Points only a double leaves both scores, raises the count, gives the double signal and stands in the point log`() {
        val bout = pointsOnly.then(RefereeAction.ToggleTimer).elapse(5.seconds).state.award(Fencer.RED, 1)

        val update = bout.handle(RefereeAction.RecordDouble)

        assertEquals(1, update.state.score(Fencer.RED))
        assertEquals(0, update.state.score(Fencer.BLUE))
        assertEquals(1, update.state.doubles)
        assertEquals(listOf(Signal.DOUBLE), update.signals)
        assertEquals(LoggedPoint(null, 2.minutes + 55.seconds, 1, 0, points = 0, double = true), update.state.log.last())
        assertEquals(true, update.state.timerRunning)
    }

    @Test
    fun `with the doubles switch off a double records nothing and gives no signal`() {
        val update = BoutState().handle(RefereeAction.RecordDouble)

        assertEquals(BoutUpdate(BoutState(), emptyList()), update)
    }

    @Test
    fun `under Nordic 3-2 with no hits entered a double is recorded the same`() {
        val update = nordic.handle(RefereeAction.RecordDouble)

        assertEquals(listOf(LoggedPoint(null, 3.minutes, 0, 0, points = 0, double = true)), update.state.log)
        assertEquals(listOf(Signal.DOUBLE), update.signals)
        assertEquals(1, update.state.doubles)
    }

    @Test
    fun `under Nordic 3-2 a double clears the hits entered, which give no points`() {
        val bout = nordic.then(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.EnterHit(Fencer.BLUE, 2))

        val update = bout.handle(RefereeAction.RecordDouble)

        assertEquals(emptyMap(), update.state.hits)
        assertEquals(listOf(LoggedPoint(null, 3.minutes, 0, 0, points = 0, double = true)), update.state.log)
        assertEquals(listOf(Signal.DOUBLE), update.signals)
    }

    @Test
    fun `undo after a double that cleared the hits entered takes back the double and does not bring the hits back`() {
        val bout = nordic.then(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.RecordDouble)

        val undone = bout.handle(RefereeAction.Undo)

        assertEquals(emptyList(), undone.state.log)
        assertEquals(emptyMap(), undone.state.hits)
        assertEquals(emptyList(), undone.signals)
    }

    @Test
    fun `undo takes back a double without a signal, and undoing the only one leaves the bout not begun`() {
        val two = pointsOnly.then(RefereeAction.RecordDouble, RefereeAction.RecordDouble)

        val once = two.handle(RefereeAction.Undo)
        val twice = once.state.handle(RefereeAction.Undo)

        assertEquals(1, once.state.doubles)
        assertEquals(emptyList(), once.signals)
        assertEquals(0, twice.state.doubles)
        assertEquals(emptyList(), twice.state.log)
        assertFalse(twice.state.begun)
    }

    @Test
    fun `a double alone has begun the bout, so a settings change waits for the next new bout`() {
        val bout = pointsOnly.then(RefereeAction.RecordDouble, RefereeAction.ChangeSettings(Settings(pointCap = 5)))

        assertEquals(Settings(doublesOn = true), bout.settings)
        assertEquals(Settings(pointCap = 5), bout.nextSettings)
    }

    @Test
    fun `under Points only no double is recorded with both fencers at the point cap, and one is after an undo`() {
        val capped = BoutState(Settings(pointCap = 2, doublesOn = true)).award(Fencer.RED, 2)
        val oneAtCap = capped.handle(RefereeAction.RecordDouble)
        val both = capped.award(Fencer.BLUE, 2)

        val blocked = both.handle(RefereeAction.RecordDouble)
        val reopened = both.then(RefereeAction.Undo).handle(RefereeAction.RecordDouble)

        assertEquals(1, oneAtCap.state.doubles)
        assertEquals(BoutUpdate(both, emptyList()), blocked)
        assertEquals(1, reopened.state.doubles)
        assertEquals(listOf(Signal.DOUBLE), reopened.signals)
    }

    @Test
    fun `under Nordic 3-2 no double is recorded with a score at or past the point cap, and one is after a deduction below it`() {
        val past = BoutState(Settings(ruleset = Ruleset.NORDIC_3_2, pointCap = 2, doublesOn = true))
            .then(RefereeAction.EnterHit(Fencer.BLUE, 3), RefereeAction.ConfirmExchange)

        val blocked = past.handle(RefereeAction.RecordDouble)
        val reopened = past.then(RefereeAction.DeductPoint(Fencer.BLUE), RefereeAction.DeductPoint(Fencer.BLUE))
            .handle(RefereeAction.RecordDouble)

        assertEquals(BoutUpdate(past, emptyList()), blocked)
        assertEquals(1, reopened.state.doubles)
        assertEquals(1, past.then(RefereeAction.Undo).handle(RefereeAction.RecordDouble).state.doubles)
    }

    @Test
    fun `with the point cap off doubles have no limit`() {
        val bout = BoutState(Settings(pointCap = 1, pointCapOn = false, doublesOn = true)).award(Fencer.RED, 3).award(Fencer.BLUE, 3)

        assertEquals(1, bout.handle(RefereeAction.RecordDouble).state.doubles)
    }

    @Test
    fun `new bout sets the count of doubles to 0`() {
        val bout = pointsOnly.then(RefereeAction.RecordDouble, RefereeAction.NewBout)

        assertEquals(0, bout.doubles)
        assertEquals(Settings(doublesOn = true), bout.settings)
    }

    @Test
    fun `the doubles switch changed during a bout applies from the next new bout`() {
        val during = BoutState().award(Fencer.RED, 1)
            .then(RefereeAction.ChangeSettings(Settings(doublesOn = true)))

        assertEquals(Settings(), during.settings)
        assertEquals(BoutUpdate(during, emptyList()), during.handle(RefereeAction.RecordDouble))
        assertEquals(Settings(doublesOn = true), during.then(RefereeAction.NewBout).settings)
    }

    @Test
    fun `a ruleset choice keeps the doubles switch`() {
        val chosen = BoutState().then(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, pointCap = 4, doublesOn = true)))

        assertEquals(Settings(ruleset = Ruleset.NORDIC_3_2, doublesOn = true), chosen.settings)
    }

    @Test
    fun `a bout with doubles written out and read back has the same point log, count and doubles switch`() {
        val bout = nordic.then(
            RefereeAction.EnterHit(Fencer.RED, 3),
            RefereeAction.ConfirmExchange,
            RefereeAction.RecordDouble,
            RefereeAction.RecordDouble,
        )

        val readBack = assertNotNull(BoutState.fromText(bout.toText()))

        assertEquals(bout.log, readBack.log)
        assertEquals(2, readBack.doubles)
        assertEquals(Settings(ruleset = Ruleset.NORDIC_3_2, doublesOn = true), readBack.settings)
    }

    @Test
    fun `a double entry with words after the score reads back as nothing`() {
        val text = pointsOnly.then(RefereeAction.RecordDouble).toText()

        assertNull(BoutState.fromText("$text RED"))
    }
}
