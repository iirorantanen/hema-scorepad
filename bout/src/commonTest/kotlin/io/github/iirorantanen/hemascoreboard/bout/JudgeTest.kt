package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val nordic = BoutState(Settings(ruleset = Ruleset.NORDIC_3_2, doublesOn = true, warningsOn = true))

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

/** The bout a judge's device shows of the referee's [bout]. */
private fun judged(bout: BoutState) = checkNotNull(judgedBout(bout.judgeText()))

class JudgeTest {
    @Test
    fun `a judge sees the referee's score, doubles, warnings, bout timer and side arrangement`() {
        val referee = nordic
            .then(RefereeAction.ToggleTimer).elapse(171.seconds + 300.milliseconds).state
            .then(
                RefereeAction.EnterHit(Fencer.RED, 3),
                RefereeAction.ConfirmExchange,
                RefereeAction.DeductPoint(Fencer.RED),
                RefereeAction.AwardPoint(Fencer.BLUE),
                RefereeAction.RecordDouble,
                RefereeAction.RecordWarning(Fencer.BLUE),
                RefereeAction.SwapSides,
            )

        val judge = judged(referee)

        assertEquals(2, judge.score(Fencer.RED))
        assertEquals(0, judge.score(Fencer.BLUE))
        assertEquals(1, judge.doubles)
        assertEquals(0, judge.warnings(Fencer.RED))
        assertEquals(1, judge.warnings(Fencer.BLUE))
        assertEquals("0:09", judge.timeRemaining.reading())
        assertTrue(judge.timerRunning)
        assertTrue(judge.inLastExchange)
        assertTrue(judge.sidesSwapped)
        assertEquals(referee.settings.copy(), judge.settings)
    }

    @Test
    fun `a judge sees no fencers' names and no hits entered and not confirmed`() {
        val referee = nordic.then(
            RefereeAction.NameFencer(Fencer.RED, "Anna"),
            RefereeAction.NameFencer(Fencer.BLUE, "Bea"),
            RefereeAction.EnterHit(Fencer.BLUE, 2),
        )

        val judge = judged(referee)

        assertEquals(emptyMap(), judge.names)
        assertEquals(emptyMap(), judge.hits)
        assertFalse(referee.judgeText().contains("Anna"))
        assertEquals(0, judge.score(Fencer.BLUE))
    }

    @Test
    fun `a judge sees each fencer's hit points under a ruleset with hit points, before a hit and after one`() {
        val referee = BoutState().then(RefereeAction.SaveRuleset(Ruleset("Health", hits = listOf(3, 2), hitPoints = true)))

        val judge = judged(referee.then(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange))

        assertEquals(10, judged(referee).score(Fencer.RED))
        assertEquals(10, judged(referee).score(Fencer.BLUE))
        assertEquals(10, judge.score(Fencer.RED))
        assertEquals(7, judge.score(Fencer.BLUE))
    }

    @Test
    fun `undo and a new bout reach the judge as the referee's bout after them`() {
        val referee = nordic.then(RefereeAction.EnterHit(Fencer.RED, 2), RefereeAction.ConfirmExchange, RefereeAction.RecordDouble)

        assertEquals(0, judged(referee.then(RefereeAction.Undo)).doubles)
        assertEquals(2, judged(referee.then(RefereeAction.Undo)).score(Fencer.RED))
        assertEquals(0, judged(referee.then(RefereeAction.NewBout)).score(Fencer.RED))
        assertEquals(nordic.timeRemaining, judged(referee.then(RefereeAction.NewBout)).timeRemaining)
    }

    @Test
    fun `the bout timer reading changes for the judge once a second, not at every frame`() {
        val running = nordic.then(RefereeAction.ToggleTimer)

        assertEquals(running.elapse(100.milliseconds).state.judgeText(), running.elapse(900.milliseconds).state.judgeText())
        assertFalse(running.elapse(900.milliseconds).state.judgeText() == running.elapse(1100.milliseconds).state.judgeText())
    }

    @Test
    fun `text of another link version, or cut short, is no bout`() {
        val text = nordic.judgeText()

        assertNull(judgedBout(text.replaceFirst("$JUDGE_LINK_VERSION ", "${JUDGE_LINK_VERSION + 1} ")))
        assertNull(judgedBout(text.dropLast(3)))
        assertNull(judgedBout(text.substringAfter(' ')))
        assertNull(judgedBout(""))
    }
}
