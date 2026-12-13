package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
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
    fun `a judge sees the fencers' names and no hits entered and not confirmed`() {
        val referee = nordic.then(
            RefereeAction.NameFencer(Fencer.RED, "Anna Maria van der Berg"),
            RefereeAction.NameFencer(Fencer.BLUE, "Bea"),
            RefereeAction.EnterHit(Fencer.BLUE, 2),
        )

        val judge = judged(referee)

        assertEquals(mapOf(Fencer.RED to "Anna Maria van der Berg", Fencer.BLUE to "Bea"), judge.names)
        assertEquals(emptyMap(), judge.hits)
        assertEquals(0, judge.score(Fencer.BLUE))
    }

    @Test
    fun `a judge sees a name of the longest length, and no name where the referee entered none`() {
        val longest = "A".repeat(LONGEST_NAME)

        assertEquals(mapOf(Fencer.BLUE to longest), judged(nordic.then(RefereeAction.NameFencer(Fencer.BLUE, longest))).names)
        assertEquals(mapOf(Fencer.RED to "Anna"), judged(nordic.then(RefereeAction.NameFencer(Fencer.RED, "Anna"))).names)
        assertEquals(emptyMap(), judged(nordic).names)
    }

    @Test
    fun `a bout under a custom ruleset with the longest names fits in one notification of the link`() {
        // Three bytes a character, the most a character written in one takes: a character in two is two of the name's characters.
        val longest = "語".repeat(LONGEST_NAME)
        val referee = BoutState().then(
            RefereeAction.SaveRuleset(Ruleset(longest, hits = listOf(9, 8, 7), boutLength = 99.minutes, pointCap = 99, losingScore = -9)),
            RefereeAction.NameFencer(Fencer.RED, longest),
            RefereeAction.NameFencer(Fencer.BLUE, longest),
        )
        val refereeName = "語".repeat(LONGEST_MY_NAME)
        val text = referee.judgeText(refereeName)

        assertEquals(longest, referee.settings.ruleset.label)
        // The judge's device asks for an MTU of 517, which leaves 514 bytes for a notification.
        assertTrue(text.encodeToByteArray().size <= 514, "${text.encodeToByteArray().size} bytes")
        assertEquals(referee.names, judgedBout(text)?.names)
        assertEquals(refereeName, refereeName(text))
    }

    @Test
    fun `a name changed or cleared, and a new bout clearing the names, reach the judge`() {
        val referee = nordic.then(RefereeAction.NameFencer(Fencer.RED, "Anna"), RefereeAction.NameFencer(Fencer.BLUE, "Bea"))

        assertEquals("Anja", judged(referee.then(RefereeAction.NameFencer(Fencer.RED, "Anja"))).names[Fencer.RED])
        assertEquals(mapOf(Fencer.RED to "Anna"), judged(referee.then(RefereeAction.NameFencer(Fencer.BLUE, ""))).names)
        assertEquals(emptyMap(), judged(referee.then(RefereeAction.NewBout)).names)
    }

    @Test
    fun `a judge reads the referee's name, a name with spaces inside, and none where the referee has none`() {
        assertEquals("Anna", refereeName(nordic.judgeText("Anna")))
        assertEquals("Anna Maria Berg", refereeName(nordic.judgeText("Anna Maria Berg")))
        assertNull(refereeName(nordic.judgeText("")))
        assertNull(refereeName(nordic.judgeText()))
        assertEquals(nordic.judgeText().let(::judgedBout), judgedBout(nordic.judgeText("Anna")))
    }

    @Test
    fun `a referee's name with format characters reads without them`() {
        assertEquals("Anna", refereeName(nordic.judgeText("An‮na​")))
        assertNull(refereeName(nordic.judgeText("​")))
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
        val text = nordic.then(RefereeAction.NameFencer(Fencer.RED, "Anna"), RefereeAction.NameFencer(Fencer.BLUE, "Bea")).judgeText("Cat")
        // As the referee's device wrote the bout before the names were sent: the first line and the settings.
        val unnamed = text.lines().let { "${it.first()}\n${it.last()}" }
        // As it wrote the bout before the referee's name was sent: without the line after Blue's name.
        val noReferee = text.lines().filterIndexed { line, _ -> line != 3 }.joinToString("\n")

        assertNull(judgedBout(text.replaceFirst("$JUDGE_LINK_VERSION ", "${JUDGE_LINK_VERSION + 1} ")))
        assertNull(judgedBout(unnamed))
        assertNull(judgedBout(noReferee))
        // Each yes or no as 1 or 0, not as the words an earlier test build wrote.
        val (version, time, running) = text.split(' ')
        assertEquals("0", running)
        assertNull(judgedBout(text.replaceFirst("$version $time 0 ", "$version $time false ")))
        assertNull(judgedBout(text.replaceFirst("$version $time 0 ", "$version $time 2 ")))
        assertNull(refereeName(noReferee))
        assertNull(refereeName(text.dropLast(3)))
        assertNull(judgedBout(text.dropLast(3)))
        assertNull(judgedBout(text.substringBeforeLast('\n')))
        assertNull(judgedBout(text.substringBeforeLast('\n').dropLast(1)))
        assertNull(judgedBout(text.substringBefore('\n')))
        assertNull(judgedBout(text.substringAfter(' ')))
        assertNull(judgedBout(""))
    }
}
