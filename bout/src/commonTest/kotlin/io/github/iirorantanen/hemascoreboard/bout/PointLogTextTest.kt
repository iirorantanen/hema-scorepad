package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

/**
 * Each entry of the point log as its two texts, the entry and the score after it. The no-break spaces keep a "+" or "−" by
 * its fencer and leave the space after the score's dash as its only break.
 */
private fun BoutState.rows(): List<Pair<String, String>> = log.map { entryText(it) to it.scoreText() }

private const val NBSP = ' '

private val eachCounts = Ruleset("Each counts", hits = listOf(3, 2), eachHitCounts = true)

private val health = Ruleset("Health", hits = listOf(3, 2), hitPoints = true)

/** A point to Red, a point to Blue, and a deduction from Blue. */
private fun pointsOnly(settings: Settings) = BoutState(settings).then(
    RefereeAction.AwardPoint(Fencer.RED),
    RefereeAction.AwardPoint(Fencer.BLUE),
    RefereeAction.DeductPoint(Fencer.BLUE),
)

/** An exchange "Blue +1", an exchange that gave no points, and a double. */
private fun nordic(settings: Settings) = BoutState(settings.copy(ruleset = Ruleset.NORDIC_3_2, doublesOn = true)).then(
    RefereeAction.EnterHit(Fencer.RED, 2),
    RefereeAction.EnterHit(Fencer.BLUE, 3),
    RefereeAction.ConfirmExchange,
    RefereeAction.EnterHit(Fencer.RED, 2),
    RefereeAction.EnterHit(Fencer.BLUE, 2),
    RefereeAction.ConfirmExchange,
    RefereeAction.RecordDouble,
)

class PointLogTextTest {
    @Test
    fun `with the bout timer on a point and a deduction start with the reading at that moment`() {
        val bout = BoutState().then(RefereeAction.ToggleTimer)
            .elapse(19.seconds).state.then(RefereeAction.AwardPoint(Fencer.RED))
            .elapse(11.seconds).state.then(RefereeAction.DeductPoint(Fencer.RED))

        assertEquals(
            listOf(
                "2:41  Red" to "Red${NBSP}1$NBSP– Blue${NBSP}0",
                "2:30  Red$NBSP−1" to "Red${NBSP}0$NBSP– Blue${NBSP}0",
            ),
            bout.rows(),
        )
    }

    @Test
    fun `with the bout timer off a point and a deduction have no reading`() {
        assertEquals(
            listOf(
                "Red" to "Red${NBSP}1$NBSP– Blue${NBSP}0",
                "Blue" to "Red${NBSP}1$NBSP– Blue${NBSP}1",
                "Blue$NBSP−1" to "Red${NBSP}1$NBSP– Blue${NBSP}0",
            ),
            pointsOnly(Settings(timerOn = false)).rows(),
        )
    }

    @Test
    fun `with the bout timer on an exchange gives its hits on a second line and a double gives none`() {
        assertEquals(
            listOf(
                "3:00  Blue$NBSP+1\nHits: Red 2, Blue 3" to "Red${NBSP}0$NBSP– Blue${NBSP}1",
                "3:00  No points\nHits: Red 2, Blue 2" to "Red${NBSP}0$NBSP– Blue${NBSP}1",
                "3:00  Double" to "Red${NBSP}0$NBSP– Blue${NBSP}1",
            ),
            nordic(Settings()).rows(),
        )
    }

    @Test
    fun `with the bout timer off an exchange and a double have no reading`() {
        assertEquals(
            listOf(
                "Blue$NBSP+1\nHits: Red 2, Blue 3" to "Red${NBSP}0$NBSP– Blue${NBSP}1",
                "No points\nHits: Red 2, Blue 2" to "Red${NBSP}0$NBSP– Blue${NBSP}1",
                "Double" to "Red${NBSP}0$NBSP– Blue${NBSP}1",
            ),
            nordic(Settings(timerOn = false)).rows(),
        )
    }

    @Test
    fun `under each fencer's hit counts the label breaks after the comma and never before a plus`() {
        val exchange = arrayOf(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.EnterHit(Fencer.BLUE, 2), RefereeAction.ConfirmExchange)

        assertEquals(
            listOf("3:00  Red$NBSP+3, Blue$NBSP+2\nHits: Red 3, Blue 2" to "Red${NBSP}3$NBSP– Blue${NBSP}2"),
            BoutState(Settings(ruleset = eachCounts)).then(*exchange).rows(),
        )
        assertEquals(
            listOf("Red$NBSP+3, Blue$NBSP+2\nHits: Red 3, Blue 2" to "Red${NBSP}3$NBSP– Blue${NBSP}2"),
            BoutState(Settings(ruleset = eachCounts, timerOn = false)).then(*exchange).rows(),
        )
    }

    @Test
    fun `under hit points the label breaks after the comma and never before a minus`() {
        val bout = BoutState(Settings(ruleset = health, timerOn = false)).then(
            RefereeAction.EnterHit(Fencer.RED, 3),
            RefereeAction.EnterHit(Fencer.BLUE, 2),
            RefereeAction.ConfirmExchange,
        )

        assertEquals(listOf("Blue$NBSP−3, Red$NBSP−2\nHits: Red 3, Blue 2" to "Red${NBSP}8$NBSP– Blue${NBSP}7"), bout.rows())
    }

    @Test
    fun `undoing an entry takes its texts out of the point log`() {
        assertEquals(
            listOf("Red" to "Red${NBSP}1$NBSP– Blue${NBSP}0", "Blue" to "Red${NBSP}1$NBSP– Blue${NBSP}1"),
            pointsOnly(Settings(timerOn = false)).then(RefereeAction.Undo).rows(),
        )
    }
}
