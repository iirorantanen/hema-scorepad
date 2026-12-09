package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val lower = Ruleset("Lower", hits = listOf(3, 2, 1), lowerLoses = true)

/** A bout not begun under [ruleset], saved and chosen, with the doubles switch on and the bout timer running. */
private fun under(ruleset: Ruleset = lower): BoutState =
    BoutState(Settings(doublesOn = true)).handle(RefereeAction.SaveRuleset(ruleset)).state.handle(RefereeAction.ToggleTimer).state

private fun BoutState.exchange(red: Int?, blue: Int?): BoutUpdate =
    listOfNotNull(red?.let { RefereeAction.EnterHit(Fencer.RED, it) }, blue?.let { RefereeAction.EnterHit(Fencer.BLUE, it) })
        .fold(this) { bout, action -> bout.handle(action).state }
        .handle(RefereeAction.ConfirmExchange)

private val BoutState.scores get() = Fencer.entries.map { score(it) }

/** Red at [red] and Blue at 0, from Red's hits alone. */
private fun BoutState.redAt(red: Int): BoutState = (1..red).fold(this) { bout, _ -> bout.exchange(1, null).state }

class LowerLosesTest {
    @Test
    fun `the editor offers lower hit loses the difference as a fourth way, and hit points or Points leave it for higher hit minus lower`() {
        assertEquals(listOf(Way.HIGHER_MINUS_LOWER, Way.EACH_HIT_COUNTS, Way.HIT_POINTS, Way.LOWER_LOSES), Way.entries)
        val chosen = Ruleset("Editor", hits = listOf(3, 2)).withWay(Way.LOWER_LOSES)
        assertEquals(Way.LOWER_LOSES, chosen.way)
        assertEquals(listOf(chosen), BoutState().handle(RefereeAction.SaveRuleset(chosen)).state.customRulesets)
        assertEquals(Way.HIGHER_MINUS_LOWER, chosen.withWay(Way.HIT_POINTS).withWay(Way.HIGHER_MINUS_LOWER).way)
        assertFalse(chosen.withWay(Way.HIT_POINTS).lowerLoses)
        assertEquals(Way.HIGHER_MINUS_LOWER, chosen.enteringPoints().enteringHits().way)
        assertEquals(listOf(chosen.enteringPoints()), BoutState().handle(RefereeAction.SaveRuleset(chosen.enteringPoints())).state.customRulesets)
        // Scores below 0 stay with this way, as with any way but hit points.
        assertTrue(chosen.withBelowZero(true).withWay(Way.LOWER_LOSES).belowZero)
    }

    @Test
    fun `a ruleset of this way with another way, or without hits, is not saved`() {
        listOf(lower.copy(eachHitCounts = true), lower.copy(hitPoints = true), lower.copy(hits = emptyList()))
            .forEach { assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(it)).state, it.toString()) }
    }

    @Test
    fun `Red 2 against Blue 3 takes one point from Red, Blue gains nothing, with Blue's signal once, and undo gives it back`() {
        val bout = under().redAt(2)

        val update = bout.exchange(2, 3)

        assertEquals(listOf(1, 0), update.state.scores)
        assertEquals(listOf(Signal.BLUE_POINT), update.signals)
        assertEquals("Red −1", update.state.log.last().label())
        assertEquals("Red loses 1 point. Red 1, Blue 0", bout.handle(RefereeAction.EnterHit(Fencer.RED, 2)).state.handle(RefereeAction.EnterHit(Fencer.BLUE, 3)).state.announcement(RefereeAction.ConfirmExchange, update))
        assertEquals(listOf(2, 0), update.state.handle(RefereeAction.Undo).state.scores)
    }

    @Test
    fun `Red 3 against Blue 1 takes up to two points from Blue, stopping at 0 unless scores go below 0, with Red's signal`() {
        val bout = under().redAt(1).exchange(1, null).state.exchange(null, 1).state

        val entered = bout.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state.handle(RefereeAction.EnterHit(Fencer.BLUE, 1)).state
        val update = entered.handle(RefereeAction.ConfirmExchange)

        assertEquals(listOf(2, 0), update.state.scores)
        assertEquals(listOf(Signal.RED_POINT), update.signals)
        assertEquals("Blue −1", update.state.log.last().label())
        assertEquals("Blue loses 1 point. Red 2, Blue 0", entered.announcement(RefereeAction.ConfirmExchange, update))

        val below = under(lower.copy(belowZero = true))
        val two = below.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state.handle(RefereeAction.EnterHit(Fencer.BLUE, 1)).state
        val taken = two.handle(RefereeAction.ConfirmExchange)
        assertEquals(listOf(0, -2), taken.state.scores)
        assertEquals("Blue −2", taken.state.log.last().label())
        assertEquals("Blue loses 2 points. Red 0, Blue −2", two.announcement(RefereeAction.ConfirmExchange, taken))
    }

    @Test
    fun `equal hits change no score and give no signal, a hit alone gives that fencer their hit, and a double gives what the ruleset says`() {
        val equal = under().redAt(1).exchange(2, 2)
        assertEquals(listOf(1, 0), equal.state.scores)
        assertEquals(emptyList(), equal.signals)
        assertEquals("No points", equal.state.log.last().label())

        val alone = under().exchange(null, 3)
        assertEquals(listOf(0, 3), alone.state.scores)
        assertEquals(listOf(Signal.BLUE_POINT), alone.signals)
        assertEquals("Blue +3", alone.state.log.last().label())

        assertEquals(listOf(2, 2), under(lower.copy(doublePoints = 2)).handle(RefereeAction.RecordDouble).state.scores)
    }

    @Test
    fun `with scores stopping at 0, a fencer at 1 who loses 2 is at 0, and one at 0 loses nothing and reads No points`() {
        val atOne = under().redAt(1).exchange(1, 3)
        assertEquals(listOf(0, 0), atOne.state.scores)
        assertEquals("Red −1", atOne.state.log.last().label())

        val atZero = atOne.state.handle(RefereeAction.EnterHit(Fencer.RED, 2)).state.handle(RefereeAction.EnterHit(Fencer.BLUE, 3)).state
        val nothing = atZero.handle(RefereeAction.ConfirmExchange)
        assertEquals(listOf(0, 0), nothing.state.scores)
        assertEquals(listOf(Signal.BLUE_POINT), nothing.signals)
        assertEquals("No points", nothing.state.log.last().label())
        assertEquals("No points. Red 0, Blue 0", atZero.announcement(RefereeAction.ConfirmExchange, nothing))
    }

    @Test
    fun `with scores below 0, a fencer at 0 who loses 1 is at −1`() {
        assertEquals(listOf(-1, 0), under(lower.copy(belowZero = true)).exchange(2, 3).state.scores)
    }

    @Test
    fun `only a clean exchange reaches the point cap, and it ends the bout as today`() {
        val bout = under(lower.copy(pointCap = 3)).redAt(2)
        assertTrue(bout.hitsCanBeEntered)

        val update = bout.exchange(3, null)

        assertEquals(listOf(5, 0), update.state.scores)
        assertEquals(listOf(Signal.RED_POINT, Signal.END_OF_BOUT), update.signals)
        assertFalse(update.state.timerRunning)
    }

    @Test
    fun `an exchange that takes a score past the losing score ends the bout, and the score is not stopped at it`() {
        val losing = lower.copy(belowZero = true, losingScoreOn = true, losingScore = -1)
        val entered = under(losing).handle(RefereeAction.EnterHit(Fencer.RED, 1)).state.handle(RefereeAction.EnterHit(Fencer.BLUE, 3)).state

        val update = entered.handle(RefereeAction.ConfirmExchange)

        assertEquals(listOf(-2, 0), update.state.scores)
        assertEquals(listOf(Signal.BLUE_POINT, Signal.END_OF_BOUT), update.signals)
        assertFalse(update.state.timerRunning)
        assertFalse(update.state.hitsCanBeEntered)
        assertEquals("Red loses 2 points. Red −2, Blue 0. Losing score reached", entered.announcement(RefereeAction.ConfirmExchange, update))
    }

    @Test
    fun `the point log and its shared text show the point taken with the hits below it and the score after it`() {
        val bout = under(lower.copy(timerOn = false)).redAt(1).exchange(1, 3).state.exchange(2, 3).state

        // The point log keeps the minus with its fencer, by a no-break space.
        assertEquals("Red −1\nHits: Red 1, Blue 3", bout.entryText(bout.log[1]))
        assertEquals("No points\nHits: Red 2, Blue 3", bout.entryText(bout.log[2]))
        assertEquals(
            "HEMA Scorepad — Lower, point cap 10\nRed 0 – Blue 0\nDoubles: 0\n\n" +
                "Red +1 (Red 1, Blue no hit)  ·  Red 1 – Blue 0\n" +
                "Red −1 (Red 1, Blue 3)  ·  Red 0 – Blue 0\n" +
                "No points (Red 2, Blue 3)  ·  Red 0 – Blue 0",
            bout.shareText(),
        )
    }

    @Test
    fun `a ruleset of this way is stored with its own word, and its bout reads back with the same point log and scores`() {
        val bout = under().redAt(2).handle(RefereeAction.RecordDouble).state.exchange(1, 3).state.exchange(2, 3).state.exchange(3, 3).state
        val below = under(lower.copy(belowZero = true)).exchange(1, 3).state

        val text = bout.toText()
        val read = BoutState.fromText(text)

        // The count of exchanges ended is not written out.
        assertEquals(bout.copy(timerRunning = false, exchange = 0), read)
        assertEquals(below.copy(timerRunning = false, exchange = 0), BoutState.fromText(below.toText()))
        assertEquals(listOf("Red +1", "Red +1", "Double", "Red −2", "No points", "No points"), read?.log?.map { it.label() })
        assertEquals("ruleset 3,2,1 lowerloses 180000000000 true 10 true Lower 0 3 false 10 false 10 2 false 0 1 1 1 3 false false 3 false false -3 false", text.lines().last())
        assertEquals("3,2,1 false", lower.copy(lowerLoses = false).toWords().split(' ').take(2).joinToString(" "))
    }

    @Test
    fun `the previous release's reader of the way word fails on the new word, so it falls back as for text it cannot read`() {
        // The previous release read any word but hitpoints with toBooleanStrict.
        val previousReader = { way: String -> way == "hitpoints" || way.toBooleanStrict() }
        val way = lower.toWords().split(' ')[1]

        assertNull(readOrNull { previousReader(way) })
        assertEquals(false, previousReader(lower.copy(lowerLoses = false).toWords().split(' ')[1]))
    }

    @Test
    fun `a shared ruleset of this way is version 10 and reads back as this way, and any other keeps its version`() {
        val line = lower.sharedText().lines().last()

        assertTrue(line.startsWith("HSR10 3,2,1 lowerloses "), line)
        assertEquals(SharedRulesetReading.Adds(lower), BoutState().readSharedRuleset(line))
        assertEquals("${FSI}Lower$PDI: hits 3, 2, 1, lower hit loses the difference", BoutState().readSharedRuleset(line).line)
        assertTrue(lower.copy(lowerLoses = false).sharedText().lines().last().startsWith("HSR1 "))
        // The reader of version 9 refuses every mark after its own, as this release refuses version 11.
        assertEquals(SharedRulesetReading.NeedsNewerRelease, BoutState().readSharedRuleset(line.replaceFirst("HSR10", "HSR11")))
    }

    @Test
    fun `choosing this way's ruleset over the same hits under higher hit minus lower clears the hits entered`() {
        val plain = BoutState().handle(RefereeAction.SaveRuleset(lower.copy(label = "Plain", lowerLoses = false))).state
            .handle(RefereeAction.EnterHit(Fencer.RED, 3)).state

        assertEquals(emptyMap(), plain.handle(RefereeAction.SaveRuleset(lower)).state.hits)
    }
}
