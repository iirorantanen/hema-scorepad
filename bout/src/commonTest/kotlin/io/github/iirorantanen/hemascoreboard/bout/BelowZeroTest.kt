package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

private val below = Ruleset("Below", belowZero = true)
private val belowHits = Ruleset("Below hits", hits = listOf(3, 2), belowZero = true)

/** A bout not begun under [ruleset], saved and chosen, with the warnings and doubles switches on. */
private fun under(ruleset: Ruleset): BoutState = BoutState(Settings(warningsOn = true, doublesOn = true)).handle(RefereeAction.SaveRuleset(ruleset)).state

/** A scoreboard out of simple mode, which plays Points only, with [ruleset] saved and chosen. */
private fun scoreboard(ruleset: Ruleset, store: InMemoryBoutStore = InMemoryBoutStore()) = Scoreboard(store) {}.apply {
    handle(RefereeAction.ChangeSettings(Settings()))
    handle(RefereeAction.SaveRuleset(ruleset))
}

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private val deductRed = RefereeAction.DeductPoint(Fencer.RED)

class BelowZeroTest {
    @Test
    fun `a new ruleset and the built-in ones stop at 0, and a ruleset with hit points cannot go below it`() {
        assertFalse(Ruleset("New").belowZero)
        Ruleset.builtIn.values.forEach { assertFalse(it.belowZero) }
        assertEquals(below, under(below).customRulesets.single())
        val health = Ruleset("Health", hits = listOf(3, 2), hitPoints = true, belowZero = true)
        assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(health)).state)
        // Choosing hit points in the editor switches it off, so the ruleset still saves.
        assertFalse(belowHits.withWay(Way.HIT_POINTS).belowZero)
        assertTrue(belowHits.withWay(Way.EACH_HIT_COUNTS).belowZero)
    }

    @Test
    fun `a deduction at 0 takes the score to −1, with its entry and the deduction signal, and undo brings it back to 0`() {
        val bout = under(below)
        assertTrue(bout.pointCanBeDeducted(Fencer.RED))

        val update = bout.handle(deductRed)

        assertEquals(listOf(Signal.DEDUCTION), update.signals)
        assertEquals(-1, update.state.score(Fencer.RED))
        assertEquals("Red −1", update.state.log.single().label())
        assertEquals("Red −1 – Blue 0", update.state.log.single().scoreText().replace(Typography.nbsp, ' '))
        assertEquals("Red loses a point. Red −1, Blue 0", bout.announcement(deductRed, update))
        assertEquals(-2, update.state.then(deductRed).score(Fencer.RED))
        assertEquals(0, update.state.handle(RefereeAction.Undo).state.score(Fencer.RED))
    }

    @Test
    fun `with the switch off, under Points only, under Nordic 3–2 and under hit points, a deduction at 0 does nothing`() {
        val health = Ruleset("Health", hits = listOf(3, 2), hitPoints = true, pointCap = 1)
        val off = listOf(under(below.copy(belowZero = false)), BoutState(), BoutState(Settings(ruleset = Ruleset.NORDIC_3_2)))
        val spent = under(health).then(RefereeAction.EnterHit(Fencer.BLUE, 3), RefereeAction.ConfirmExchange)
        assertEquals(0, spent.score(Fencer.RED))

        (off + spent).forEach { bout ->
            assertFalse(bout.pointCanBeDeducted(Fencer.RED))
            assertEquals(BoutUpdate(bout, emptyList()), bout.handle(deductRed))
        }
        assertTrue(spent.reachedPointCap)
    }

    @Test
    fun `a fencer at −2 who gains 3 in an exchange is at 1, and no exchange or double lowers a score`() {
        val bout = under(belowHits.copy(doublePoints = 1)).then(deductRed, deductRed)

        val gained = bout.then(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange)

        assertEquals(1, gained.score(Fencer.RED))
        assertEquals(-1, bout.then(RefereeAction.RecordDouble).score(Fencer.RED))
        assertEquals(-2, bout.then(RefereeAction.RecordDouble, RefereeAction.Undo).score(Fencer.RED))
        assertEquals(-2, bout.then(RefereeAction.EnterHit(Fencer.BLUE, 3), RefereeAction.ConfirmExchange).score(Fencer.RED))
    }

    @Test
    fun `with the switch on, a warning that costs a point at 0 takes the score below 0, and with it off it takes nothing`() {
        val costly = below.copy(warningCostOn = true, warningCosts = listOf(1, 2, 2, 2))
        val warning = RefereeAction.RecordWarning(Fencer.RED)

        val first = under(costly).handle(warning)
        val second = first.state.handle(warning)

        assertEquals(listOf(Signal.DEDUCTION), first.signals)
        assertEquals(-1, first.state.score(Fencer.RED))
        assertEquals(-3, second.state.score(Fencer.RED))
        assertEquals("Red warning −2", second.state.log.last().label())
        assertEquals(-1, second.state.handle(RefereeAction.Undo).state.score(Fencer.RED))
        assertEquals(0, first.state.handle(RefereeAction.Undo).state.score(Fencer.RED))
        assertEquals(0, under(costly.copy(belowZero = false)).then(warning).score(Fencer.RED))
        // Read back, the warning's cost is worked out again from the score before it.
        assertEquals(second.state.log, BoutState.fromText(second.state.toText())!!.log)
    }

    @Test
    fun `a score below 0 shows with the minus sign on the half, in the shared text, in Results and in the pool`() {
        val bout = under(below).then(deductRed, deductRed, RefereeAction.AwardPoint(Fencer.BLUE))

        assertEquals(listOf("−12", "−2", "0", "3"), listOf(-12, -2, 0, 3).map(::scoreText))
        assertTrue("Red −2 – Blue 1" in bout.shareText().lines(), bout.shareText())
        assertTrue(bout.shareText().lines().last().endsWith("Red −2 – Blue 1"), bout.shareText())
        val result = bout.result(Instant.fromEpochMilliseconds(0))
        assertEquals("−2", result.scoreText(Fencer.RED))
        assertEquals("On the scoreboard: −2–1", bout.onScoreboardText())
    }

    @Test
    fun `a pool bout that ends −1 to 2 counts as recorded, in + and −, the difference and the bout order`() {
        val scoreboard = scoreboard(below).apply {
            startPool(listOf("Anna", "Bertil", "Cecilia"), 1)
            openPoolBout(0)
            handle(deductRed)
            repeat(2) { handle(RefereeAction.AwardPoint(Fencer.BLUE)) }
        }
        val names = scoreboard.bout.names

        assertEquals("${names[Fencer.RED]} −1 – ${names[Fencer.BLUE]} 2", scoreboard.text(Question.RecordScore)?.body)
        scoreboard.recordScore()

        val pool = scoreboard.pool!!
        val red = pool.table.first { it.name == names[Fencer.RED] }
        assertEquals(PoolRow(red.name, won = 0, tied = 0, lost = 1, scored = -1, received = 2), red)
        assertEquals(listOf("0", "0", "1", "−1", "2", "−3"), red.countTexts())
        assertEquals("−1–2", pool.recordedText(0))
        assertEquals("${names[Fencer.RED]} −1 – ${names[Fencer.BLUE]} 2", pool.deleteText(0))
        // Read back from the stored pool as recorded.
        assertEquals(pool.scores, poolFromText(pool.toText())!!.scores)
    }

    @Test
    fun `a bout, a kept result and the settings with a score of −2 read back as −2, the switch with them`() {
        val store = InMemoryBoutStore()
        val scoreboard = scoreboard(below, store)
        scoreboard.handle(deductRed)
        scoreboard.handle(deductRed)
        val bout = scoreboard.bout

        assertEquals(bout.copy(timerRunning = false), BoutState.fromText(bout.toText()))
        assertEquals(listOf(below), BoutState.newBoutFromText(bout.toText())?.customRulesets)
        assertEquals(bout.settings, readSettings(bout.settings.toText()))
        scoreboard.handle(RefereeAction.NewBout)
        assertEquals(-2, Scoreboard(store) {}.results.single().scores.getValue(Fencer.RED))
    }

    @Test
    fun `the switch is the word after the warning limit across bouts, text without it stops at 0, and an earlier reader reads past it`() {
        // Without the losing score's words, which follow it (ADR 0027).
        val words = below.toWords().split(' ').dropLast(LOSING_SCORE_WORDS)

        assertEquals("true", words.last())
        // The words an earlier release reads, which leaves the last unread: a ruleset that stops at 0.
        assertEquals(below.copy(belowZero = false), readRuleset(words.dropLast(1)))
        assertEquals(below, readRuleset(words + "later"))
    }

    @Test
    fun `a shared ruleset with the switch on is marked HSR8 and reads back, and one with it off is shared as before`() {
        val text = below.sharedText().lines().last()

        assertEquals("HSR8 - false 180000000000 true 10 true Below 0 3 false 10 false 10 2 false 0 1 1 1 3 false false 3 false true", text)
        assertEquals(SharedRulesetReading.Adds(below), BoutState().readSharedRuleset(below.sharedText()))
        assertEquals(SharedRulesetReading.Adds(belowHits), BoutState().readSharedRuleset(belowHits.sharedText()))
        assertEquals("HSR1 - false 180000000000 true 10 true Below", below.copy(belowZero = false).sharedText().lines().last())
        assertEquals(
            "HSR7 - false 180000000000 true 10 true Across 0 3 false 10 false 10 2 false 0 1 1 1 3 false false 3 true",
            Ruleset("Across", warningLimitAcrossBoutsOn = true).sharedText().lines().last(),
        )
        assertEquals(SharedRulesetReading.NeedsNewerRelease, BoutState().readSharedRuleset(text.replace("HSR8", "HSR10")))
    }
}
