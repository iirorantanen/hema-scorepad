package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private val nordic = BoutState(Settings(ruleset = Ruleset.NORDIC_3_2, doublesOn = true))

class ShareTextTest {
    @Test
    fun `a Points only bout with the bout timer and the point cap on lists each point and deduction with its reading`() {
        val bout = BoutState().then(RefereeAction.ToggleTimer)
            .elapse(19.seconds).state.then(RefereeAction.AwardPoint(Fencer.RED))
            .elapse(31.seconds).state.then(RefereeAction.AwardPoint(Fencer.BLUE))
            .elapse(15.seconds).state.then(RefereeAction.DeductPoint(Fencer.BLUE))

        assertEquals(
            """
            HEMA Scorepad — Points only, 3:00, point cap 10
            Red 1 – Blue 0

            2:41  Red  ·  Red 1 – Blue 0
            2:10  Blue  ·  Red 1 – Blue 1
            1:55  Blue −1  ·  Red 1 – Blue 0
            """.trimIndent(),
            bout.shareText(),
        )
    }

    @Test
    fun `a Nordic 3-2 bout with doubles on counts the doubles and gives each exchange its hits`() {
        val bout = nordic.then(
            RefereeAction.EnterHit(Fencer.RED, 3),
            RefereeAction.EnterHit(Fencer.BLUE, 2),
            RefereeAction.ConfirmExchange,
            RefereeAction.EnterHit(Fencer.BLUE, 3),
            RefereeAction.ConfirmExchange,
            RefereeAction.EnterHit(Fencer.RED, 2),
            RefereeAction.EnterHit(Fencer.BLUE, 2),
            RefereeAction.ConfirmExchange,
            RefereeAction.RecordDouble,
        )

        assertEquals(
            """
            HEMA Scorepad — Nordic 3–2, 3:00, point cap 10
            Red 1 – Blue 3
            Doubles: 1

            3:00  Red +1 (Red 3, Blue 2)  ·  Red 1 – Blue 0
            3:00  Blue +3 (Red no hit, Blue 3)  ·  Red 1 – Blue 3
            3:00  No points (Red 2, Blue 2)  ·  Red 1 – Blue 3
            3:00  Double  ·  Red 1 – Blue 3
            """.trimIndent(),
            bout.shareText(),
        )
    }

    @Test
    fun `with the bout timer, the point cap and doubles off the text has no bout length, readings, point cap or doubles`() {
        val bout = BoutState(Settings(timerOn = false, pointCapOn = false)).then(RefereeAction.AwardPoint(Fencer.RED))

        assertEquals(
            """
            HEMA Scorepad — Points only
            Red 1 – Blue 0

            Red  ·  Red 1 – Blue 0
            """.trimIndent(),
            bout.shareText(),
        )
    }

    @Test
    fun `settings chosen during the bout do not change the header`() {
        val bout = BoutState().then(
            RefereeAction.AwardPoint(Fencer.RED),
            RefereeAction.ChangeSettings(Settings(boutLength = 5.minutes, pointCap = 15, timerOn = false, doublesOn = true)),
            RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2)),
        )

        assertEquals(
            """
            HEMA Scorepad — Points only, 3:00, point cap 10
            Red 1 – Blue 0

            3:00  Red  ·  Red 1 – Blue 0
            """.trimIndent(),
            bout.shareText(),
        )
    }

    @Test
    fun `hits entered and not confirmed are not in the text`() {
        val confirmed = nordic.then(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange)

        assertEquals(confirmed.shareText(), confirmed.then(RefereeAction.EnterHit(Fencer.BLUE, 2)).shareText())
    }

    @Test
    fun `an undone entry is not in the text and the last line's score is the score`() {
        val bout = BoutState(Settings(timerOn = false)).then(
            RefereeAction.AwardPoint(Fencer.RED),
            RefereeAction.AwardPoint(Fencer.BLUE),
            RefereeAction.Undo,
        )

        assertEquals(
            """
            HEMA Scorepad — Points only, point cap 10
            Red 1 – Blue 0

            Red  ·  Red 1 – Blue 0
            """.trimIndent(),
            bout.shareText(),
        )
    }
}
