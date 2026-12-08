package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val threeDoubles = Ruleset("Three doubles", doubleLimitOn = true)
private val health = Ruleset("Health", hits = listOf(3, 2), hitPoints = true)

/** A bout not begun under [ruleset], chosen, and saved first when custom, with the doubles switch on and the bout timer running. */
private fun under(ruleset: Ruleset): BoutState {
    val settings = Settings(doublesOn = true)
    val saved = BoutState(settings).handle(RefereeAction.SaveRuleset(ruleset)).state
    return saved.then(RefereeAction.ChangeSettings(saved.nextSettings.copy(ruleset = ruleset)), RefereeAction.ToggleTimer)
}

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private fun BoutState.award(red: Int, blue: Int) =
    then(*Array(red) { RefereeAction.AwardPoint(Fencer.RED) }, *Array(blue) { RefereeAction.AwardPoint(Fencer.BLUE) })

private fun BoutState.exchanges(times: Int, red: Int) =
    then(*Array(times) { listOf(RefereeAction.EnterHit(Fencer.RED, red), RefereeAction.ConfirmExchange) }.flatMap { it }.toTypedArray())

/** Each action a half, a zone or Double offers, and whether the bout says it is offered. */
private fun BoutState.offers(): Map<RefereeAction, Boolean> = Fencer.entries.flatMap { fencer ->
    listOf(
        RefereeAction.AwardPoint(fencer) to pointCanBeAwarded(fencer),
        RefereeAction.DeductPoint(fencer) to pointCanBeDeducted(fencer),
    ) + settings.ruleset.hits.map { RefereeAction.EnterHit(fencer, it) to hitsCanBeEntered }
}.toMap() + (RefereeAction.RecordDouble to doubleCanBeRecorded)

class OfferedActionTest {
    private val bouts = mapOf(
        "Points only at 0–0" to under(Ruleset.POINTS_ONLY),
        "Points only with Red at the point cap" to under(Ruleset.POINTS_ONLY).award(0, 4).award(10, 0),
        "Points only at the double limit" to under(threeDoubles).award(2, 1).then(RefereeAction.RecordDouble, RefereeAction.RecordDouble, RefereeAction.RecordDouble),
        "Nordic 3–2 at 0–0" to under(Ruleset.NORDIC_3_2),
        "Nordic 3–2 with a hit entered" to under(Ruleset.NORDIC_3_2).then(RefereeAction.EnterHit(Fencer.RED, 3)),
        "Nordic 3–2 at the point cap" to under(Ruleset.NORDIC_3_2).exchanges(4, red = 3),
        "Hit points with none left for Blue" to under(health).exchanges(4, red = 3),
    )

    @Test
    fun `each action changes the bout exactly when the bout says it is offered`() {
        bouts.forEach { (name, bout) ->
            bout.offers().forEach { (action, offered) ->
                assertEquals(offered, bout.handle(action).state != bout, "$name: $action")
            }
        }
    }

    @Test
    fun `at the point cap only the fencer there is offered no point, and both are offered a deduction`() {
        val bout = bouts.getValue("Points only with Red at the point cap")

        assertFalse(bout.pointCanBeAwarded(Fencer.RED))
        assertTrue(bout.pointCanBeAwarded(Fencer.BLUE))
        assertTrue(Fencer.entries.all { bout.pointCanBeDeducted(it) })
    }

    @Test
    fun `at 0–0 no deduction is offered, and at the double limit no point`() {
        val start = bouts.getValue("Points only at 0–0")
        val limit = bouts.getValue("Points only at the double limit")

        assertTrue(Fencer.entries.none { start.pointCanBeDeducted(it) })
        assertTrue(Fencer.entries.all { start.pointCanBeAwarded(it) })
        assertTrue(Fencer.entries.none { limit.pointCanBeAwarded(it) })
        assertFalse(limit.doubleCanBeRecorded)
    }

    @Test
    fun `under a ruleset with hits no point is awarded by a tap, and past the point cap no hit is entered`() {
        val start = bouts.getValue("Nordic 3–2 at 0–0")
        val capped = bouts.getValue("Nordic 3–2 at the point cap")

        assertTrue(Fencer.entries.none { start.pointCanBeAwarded(it) })
        assertTrue(start.hitsCanBeEntered)
        assertFalse(capped.hitsCanBeEntered)
        assertTrue(capped.pointCanBeDeducted(Fencer.RED))
        assertFalse(capped.pointCanBeDeducted(Fencer.BLUE))
    }

    @Test
    fun `under hit points a fencer with none left is offered no deduction`() {
        val bout = bouts.getValue("Hit points with none left for Blue")

        assertEquals(0, bout.score(Fencer.BLUE))
        assertFalse(bout.pointCanBeDeducted(Fencer.BLUE))
        assertTrue(bout.pointCanBeDeducted(Fencer.RED))
    }

    @Test
    fun `a deduction or an undo offers each action again`() {
        val capped = bouts.getValue("Points only with Red at the point cap")
        val deducted = capped.handle(RefereeAction.DeductPoint(Fencer.RED)).state
        val undone = capped.handle(RefereeAction.Undo).state

        listOf(deducted, undone).forEach { bout ->
            assertTrue(Fencer.entries.all { bout.pointCanBeAwarded(it) && bout.pointCanBeDeducted(it) })
            assertTrue(bout.doubleCanBeRecorded)
        }
    }
}
