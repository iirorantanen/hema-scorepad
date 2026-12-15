package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/** The strip a filming phone draws for the referee's bout on [this] scoreboard, read as a spectator's phone reads it. */
private fun Scoreboard.filmed(): Strip = checkNotNull(judgedBout(bout.judgeText())).strip()

private fun scoreboard(settings: Settings = Settings(), vararg actions: RefereeAction) = Scoreboard(InMemoryBoutStore()) {}.apply {
    handle(RefereeAction.ChangeSettings(settings))
    actions.forEach { handle(it) }
}

class StripTest {
    @Test
    fun `the strip shows each fencer's name or colour and score around the bout timer, in the referee's side arrangement`() {
        val scoreboard = scoreboard(
            Settings(),
            RefereeAction.NameFencer(Fencer.RED, "Anna"),
            RefereeAction.AwardPoint(Fencer.RED),
            RefereeAction.AwardPoint(Fencer.RED),
            RefereeAction.AwardPoint(Fencer.BLUE),
        )

        assertEquals(Strip(StripSide(Fencer.RED, "Anna", "2"), "3:00", StripSide(Fencer.BLUE, "Blue", "1")), scoreboard.filmed())

        scoreboard.handle(RefereeAction.SwapSides)

        assertEquals(Strip(StripSide(Fencer.BLUE, "Blue", "1"), "3:00", StripSide(Fencer.RED, "Anna", "2")), scoreboard.filmed())
    }

    @Test
    fun `a flipped strip has its sides the other way round, and goes on following the referee's side arrangement`() {
        val scoreboard = scoreboard(Settings(), RefereeAction.NameFencer(Fencer.RED, "Anna"))
        val flipped = { checkNotNull(judgedBout(scoreboard.bout.judgeText())).strip(flipped = true).run { left.name to right.name } }

        assertEquals("Blue" to "Anna", flipped())

        scoreboard.handle(RefereeAction.SwapSides)

        assertEquals("Anna" to "Blue", flipped())
    }

    @Test
    fun `the strip shows the bout timer's reading only while the bout has a length`() {
        val timed = scoreboard(Settings(), RefereeAction.ToggleTimer)
        timed.elapse(10.seconds)

        assertEquals("2:50", timed.filmed().timer)
        assertEquals(null, scoreboard(Settings(timerOn = false)).filmed().timer)
    }

    @Test
    fun `the strip shows hit points under a ruleset with hit points`() {
        val health = Ruleset("Health", hits = listOf(3, 2), hitPoints = true, pointCap = 10)
        val scoreboard = scoreboard(Settings(), RefereeAction.SaveRuleset(health), RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange)

        assertEquals(listOf("10", "7"), scoreboard.filmed().run { listOf(left.score, right.score) })
    }

    @Test
    fun `the strip shows a score below 0 with a minus sign, and undo brings back the 0`() {
        val scoreboard = scoreboard(Settings(), RefereeAction.SaveRuleset(Ruleset("Below", belowZero = true)), RefereeAction.DeductPoint(Fencer.RED))

        assertEquals("−1", scoreboard.filmed().left.score)

        scoreboard.handle(RefereeAction.Undo)

        assertEquals("0", scoreboard.filmed().left.score)
    }

    @Test
    fun `a video is named for the moment filming started, with the extension of its kind`() {
        assertEquals("HEMA Scorepad 2026-12-10 14.05.33.mp4", videoFileName("2026-12-10 14.05.33", "mp4"))
    }
}
