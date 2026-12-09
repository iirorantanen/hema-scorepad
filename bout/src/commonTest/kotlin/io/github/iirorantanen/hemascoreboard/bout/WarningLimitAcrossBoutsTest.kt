package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val across = Ruleset("Across", warningLimitAcrossBoutsOn = true)
private val redWarning = RefereeAction.RecordWarning(Fencer.RED)
private val blueWarning = RefereeAction.RecordWarning(Fencer.BLUE)

class WarningLimitAcrossBoutsTest {
    // The order of 4: Anna–David, Bertil–Cecilia, Anna–Cecilia, Bertil–David, Cecilia–David, Anna–Bertil. Anna is Red in
    // each of hers, at places 0, 2 and 5.
    private val names = listOf("Anna", "Bertil", "Cecilia", "David")

    private class Board(val scoreboard: Scoreboard, val signals: MutableList<Signal>, val announced: MutableList<String>)

    /** A scoreboard with a pool, or a tournament of [pools], of [names] open under [ruleset], warnings on unless [warningsOn] is false. */
    private fun pool(
        ruleset: Ruleset = across,
        names: List<String> = this.names,
        pools: Int = 1,
        warningsOn: Boolean = true,
        store: InMemoryBoutStore = InMemoryBoutStore(),
    ): Board {
        val signals = mutableListOf<Signal>()
        val announced = mutableListOf<String>()
        val scoreboard = Scoreboard(store, announce = { announced += it }) { signals += it }.apply {
            handle(RefereeAction.SaveRuleset(ruleset))
            handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(warningsOn = warningsOn, doublesOn = true, simpleModeOn = false)))
            startPool(names, pools)
        }
        return Board(scoreboard, signals, announced)
    }

    /** Opens the bout at [place] of the [pool]th pool, fences it and records it. */
    private fun Scoreboard.record(place: Int, red: Int = 0, blue: Int = 0, redWarnings: Int = 0, blueWarnings: Int = 0, pool: Int = 0) {
        openPoolBout(place, pool)
        fence(red, blue, redWarnings, blueWarnings)
        recordScore()
    }

    private fun Scoreboard.fence(red: Int = 0, blue: Int = 0, redWarnings: Int = 0, blueWarnings: Int = 0) {
        repeat(red) { handle(RefereeAction.AwardPoint(Fencer.RED)) }
        repeat(blue) { handle(RefereeAction.AwardPoint(Fencer.BLUE)) }
        repeat(redWarnings) { handle(redWarning) }
        repeat(blueWarnings) { handle(blueWarning) }
    }

    /** A pool whose Anna has one warning in each of her first two bouts, recorded, and her third bout on the scoreboard. */
    private fun twoWarned(ruleset: Ruleset = across, store: InMemoryBoutStore = InMemoryBoutStore()) = pool(ruleset, store = store).apply {
        scoreboard.record(0, red = 1, redWarnings = 1)
        scoreboard.record(2, red = 1, redWarnings = 1)
        scoreboard.openPoolBout(5)
    }

    private fun Scoreboard.row(name: String) = pools.flatMap { it.table }.first { it.name == name }

    @Test
    fun `Anna's first warning of her third bout ends it, with the end-of-bout signal, the bout timer stopped and the announcement`() {
        val board = twoWarned()
        val scoreboard = board.scoreboard
        scoreboard.handle(RefereeAction.ToggleTimer)
        board.signals.clear()

        scoreboard.handle(redWarning)

        assertEquals(listOf(Signal.END_OF_BOUT), board.signals)
        assertFalse(scoreboard.bout.timerRunning)
        assertFalse(scoreboard.bout.timerCanBeStarted)
        assertEquals("Red warning. Red 0, Blue 0. Warning limit reached", board.announced.last())
        // The Warning control counts the bout's own warnings.
        assertEquals(1, scoreboard.bout.warnings(Fencer.RED))
        assertTrue(scoreboard.bout.reachedWarningLimit(Fencer.RED))
        assertFalse(scoreboard.bout.reachedWarningLimit(Fencer.BLUE))
    }

    @Test
    fun `after the limit no point or double can be entered, and undoing the warning opens the bout again, paused`() {
        val scoreboard = twoWarned().scoreboard
        scoreboard.fence(redWarnings = 1)
        val ended = scoreboard.bout

        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        scoreboard.handle(RefereeAction.RecordDouble)
        assertEquals(ended, scoreboard.bout)
        assertFalse(Fencer.entries.any(ended::pointCanBeAwarded))
        assertFalse(ended.doubleCanBeRecorded)
        assertFalse(ended.hitsCanBeEntered)

        scoreboard.handle(RefereeAction.Undo)

        assertFalse(scoreboard.bout.reachedWarningLimit(Fencer.RED))
        assertFalse(scoreboard.bout.timerRunning)
        assertTrue(scoreboard.bout.timerCanBeStarted)
        assertTrue(scoreboard.bout.pointCanBeAwarded(Fencer.BLUE))
    }

    @Test
    fun `a bout recorded again with fewer warnings lowers the count, and an opened bout leaves its own stored warnings out`() {
        val scoreboard = twoWarned().scoreboard
        // Anna–David opened again: its stored warning is left out while it is on the scoreboard, and it is recorded again
        // with none.
        scoreboard.openPoolBout(0)
        assertEquals("1 warning", scoreboard.row("Anna").noteText())
        scoreboard.fence(red = 1)
        scoreboard.recordScore()

        scoreboard.openPoolBout(5)
        scoreboard.fence(redWarnings = 1)

        assertFalse(scoreboard.bout.reachedWarningLimit(Fencer.RED))
        assertEquals("2 warnings", scoreboard.row("Anna").noteText())
        scoreboard.fence(redWarnings = 1)
        assertTrue(scoreboard.bout.reachedWarningLimit(Fencer.RED))
    }

    @Test
    fun `a bout that does not count after a withdrawal adds no warnings, nor one fenced with warnings off`() {
        val board = pool()
        val scoreboard = board.scoreboard
        // Anna–Bertil recorded with a warning each, then Bertil withdrawn with Bertil–Cecilia not recorded.
        scoreboard.record(5, redWarnings = 2, blueWarnings = 2)
        scoreboard.withdraw("Bertil")
        scoreboard.openPoolBout(0)
        scoreboard.fence(redWarnings = 2)
        assertFalse(scoreboard.bout.reachedWarningLimit(Fencer.RED))
        // Only those of the bout on the scoreboard.
        assertEquals("2 warnings", scoreboard.row("Anna").noteText())

        val off = pool(warningsOn = false).scoreboard
        off.record(0, redWarnings = 3)
        off.handle(RefereeAction.ChangeSettings(off.bout.nextSettings.copy(warningsOn = true)))
        off.openPoolBout(2)
        off.fence(redWarnings = 2)

        assertFalse(off.bout.reachedWarningLimit(Fencer.RED))
        assertNull(off.pool!!.warnings[0])
    }

    @Test
    fun `a warning reaching both limits ends the bout once and disqualifies, and both fencers at a limit, or the double limit, lose both`() {
        val both = twoWarned(across.copy(warningLimitOn = true, warningLimit = 1))
        // Anna–David, which the warning limit ended before her count across bouts reached the limit, is lost by her.
        assertEquals("1–0, lost by Anna", both.scoreboard.pool!!.recordedText(0))
        both.scoreboard.handle(RefereeAction.ToggleTimer)
        both.signals.clear()
        both.scoreboard.fence(redWarnings = 1)

        assertEquals(listOf(Signal.END_OF_BOUT), both.signals)
        assertEquals("Anna 0 – Bertil 0\nAnna disqualified: the warning limit across bouts was reached.", both.scoreboard.text(Question.RecordScore)?.body)
        both.scoreboard.recordScore()
        assertEquals("Anna", both.scoreboard.withdrawalAsked)
        assertEquals("0–0, Anna disqualified", both.scoreboard.pool!!.recordedText(5))

        val twoFencers = twoWarned(across.copy(warningLimitOn = true, warningLimit = 1)).scoreboard
        twoFencers.fence(redWarnings = 1, blueWarnings = 1)
        assertTrue(twoFencers.bout.lostByBoth)
        val doubles = twoWarned(across.copy(doubleLimitOn = true, doubleLimit = 1)).scoreboard
        doubles.handle(RefereeAction.RecordDouble)
        doubles.fence(redWarnings = 1)
        assertTrue(doubles.bout.lostByBoth)
        doubles.recordScore()
        assertEquals(setOf(5), doubles.pool!!.lostByBoth)
    }

    @Test
    fun `the bout recorded is lost by Anna, the bout order and questions say so, and Withdraw Anna is asked, Cancel keeping her in`() {
        val scoreboard = twoWarned().scoreboard
        scoreboard.fence(red = 4, blue = 2, redWarnings = 1)
        assertEquals("Anna 4 – Bertil 2\nAnna disqualified: the warning limit across bouts was reached.", scoreboard.text(Question.RecordScore)?.body)

        scoreboard.recordScore()

        assertEquals(PoolRow("Anna", won = 2, tied = 0, lost = 1, scored = 6, received = 2, warnings = 3), scoreboard.row("Anna"))
        assertEquals(1, scoreboard.row("Bertil").won)
        assertEquals("4–2, Anna disqualified", scoreboard.pool!!.recordedText(5))
        assertEquals("Anna 4 – Bertil 2\nAnna disqualified: the warning limit across bouts was reached.", scoreboard.pool!!.deleteText(5))
        assertTrue(poolText(scoreboard).lines().contains("score 5 4 2 red warnings:1,0"))
        assertEquals("Anna", scoreboard.withdrawalAsked)

        scoreboard.answerWithdrawal(withdraw = false)

        assertEquals(emptySet(), scoreboard.pool!!.withdrawn)
        // Her next warning, in Anna–David opened again, ends that bout too.
        scoreboard.openPoolBout(0)
        assertFalse(scoreboard.bout.reachedWarningLimit(Fencer.RED))
        scoreboard.fence(redWarnings = 1)
        assertTrue(scoreboard.bout.reachedWarningLimit(Fencer.RED))
    }

    @Test
    fun `Anna kept in at the limit fences her next bout until her next warning ends it`() {
        val scoreboard = pool().scoreboard
        scoreboard.record(0, redWarnings = 3)
        scoreboard.answerWithdrawal(withdraw = false)

        scoreboard.openPoolBout(2)

        assertFalse(scoreboard.bout.reachedWarningLimit(Fencer.RED))
        assertTrue(scoreboard.bout.timerCanBeStarted)
        scoreboard.fence(red = 1)
        assertEquals(1, scoreboard.bout.score(Fencer.RED))
        scoreboard.fence(redWarnings = 1)
        assertTrue(scoreboard.bout.reachedWarningLimit(Fencer.RED))
    }

    @Test
    fun `Next bout asks to withdraw Anna, then opens the next bout that counts`() {
        val scoreboard = twoWarned().scoreboard
        scoreboard.fence(redWarnings = 1)

        scoreboard.nextBout()
        assertEquals("Anna", scoreboard.withdrawalAsked)
        scoreboard.answerWithdrawal(withdraw = true)

        assertEquals(setOf("Anna"), scoreboard.pool!!.withdrawn)
        assertEquals(mapOf(Fencer.RED to "Bertil", Fencer.BLUE to "Cecilia"), scoreboard.bout.names)
    }

    @Test
    fun `the pool table shows the count across bouts under the name, and with the limit off nothing`() {
        val board = twoWarned()
        val scoreboard = board.scoreboard
        scoreboard.fence(blueWarnings = 1)
        val off = pool(across.copy(warningLimitAcrossBoutsOn = false)).scoreboard
        off.record(0, redWarnings = 2)

        assertEquals("2 warnings", scoreboard.row("Anna").noteText())
        assertEquals("Anna, 2 warnings", scoreboard.row("Anna").nameText())
        // The bout on the scoreboard counts too.
        assertEquals("1 warning", scoreboard.row("Bertil").noteText())
        assertNull(scoreboard.row("Cecilia").noteText())
        assertEquals("Cecilia", scoreboard.row("Cecilia").nameText())
        assertNull(off.row("Anna").noteText())

        // Anna–Bertil recorded with no warning, so each of Anna's bouts is recorded and counts once she is withdrawn.
        scoreboard.handle(RefereeAction.Undo)
        scoreboard.fence(red = 1)
        scoreboard.recordScore()
        scoreboard.withdraw("Anna")

        assertEquals("Withdrawn, 2 warnings", scoreboard.row("Anna").noteText())
        assertEquals("Anna, withdrawn, 2 warnings", scoreboard.row("Anna").nameText())
    }

    @Test
    fun `in a tournament each pool counts its own fencers' bouts`() {
        val scoreboard = pool(names = names + listOf("Erik", "Frida"), pools = 2).scoreboard
        // Pool B's first bout, recorded with two warnings for Red, then the same fencer's next bout in Pool B.
        scoreboard.openPoolBout(0, pool = 1)
        val red = scoreboard.bout.names.getValue(Fencer.RED)
        scoreboard.fence(redWarnings = 2)
        scoreboard.recordScore()
        val next = scoreboard.pools[1].order.indices.first { it != 0 && red in scoreboard.pools[1].order[it].values }
        scoreboard.openPoolBout(next, pool = 1)
        val fencer = Fencer.entries.first { scoreboard.bout.names[it] == red }
        assertEquals("2 warnings", scoreboard.row(red).noteText())

        scoreboard.handle(RefereeAction.RecordWarning(fencer))

        assertTrue(scoreboard.bout.reachedWarningLimit(fencer))
        // A bout of Pool A counts nothing of Pool B's.
        scoreboard.openPoolBout(0, pool = 0)
        scoreboard.fence(redWarnings = 2)
        assertFalse(scoreboard.bout.reachedWarningLimit(Fencer.RED))
    }

    @Test
    fun `another tab's change that leaves this tab's bout no longer of the pools leaves it counting nothing`() {
        // Another tab withdraws Anna, with Anna–Bertil not recorded: her bouts stop counting.
        val store = InMemoryBoutStore()
        val withdrawn = twoWarned(store = store).scoreboard
        Scoreboard(store) {}.withdraw("Anna")
        // Another tab ends the pool and starts a pool of 3, with no place 5.
        val smallerStore = InMemoryBoutStore()
        val smaller = twoWarned(store = smallerStore).scoreboard
        Scoreboard(smallerStore) {}.apply {
            endPool()
            startPool(names.take(3))
        }
        // Another tab ends a tournament and starts a pool alone, with no Pool B.
        val tournamentStore = InMemoryBoutStore()
        val tournament = pool(names = names + listOf("Erik", "Frida"), pools = 2, store = tournamentStore).scoreboard
        tournament.openPoolBout(0, pool = 1)
        Scoreboard(tournamentStore) {}.apply {
            endPool()
            startPool(names)
        }

        // Anna's third warning would end the bout if her two earlier warnings still counted.
        listOf(withdrawn, smaller, tournament).forEach {
            it.handle(redWarning)
            assertFalse(it.bout.reachedWarningLimit(Fencer.RED))
        }
    }

    @Test
    fun `a plain bout, also one New bout left plain, is unaffected`() {
        val scoreboard = twoWarned().scoreboard
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.fence(redWarnings = 2)
        assertFalse(scoreboard.bout.reachedWarningLimit(Fencer.RED))
        assertTrue(scoreboard.bout.pointCanBeAwarded(Fencer.RED))
    }

    @Test
    fun `with the limit across bouts off, warnings behave as before`() {
        val scoreboard = twoWarned(across.copy(warningLimitAcrossBoutsOn = false)).scoreboard
        scoreboard.fence(redWarnings = 3)
        assertFalse(scoreboard.bout.reachedWarningLimit(Fencer.RED))
        scoreboard.recordScore()
        assertNull(scoreboard.withdrawalAsked)
        assertEquals("0–0", scoreboard.pool!!.recordedText(5))
        assertTrue(poolText(scoreboard).lines().contains("score 5 0 0"))
    }

    @Test
    fun `the editor steps the limit from 1 to 9 and names it, and a new ruleset and the built-in ones have it off at 3`() {
        val one = across.stepped(warningLimitAcrossBoutsSteps = -5)

        assertEquals(1, one.warningLimitAcrossBouts)
        assertEquals(9, across.stepped(warningLimitAcrossBoutsSteps = 20).warningLimitAcrossBouts)
        assertEquals("1 warning", one.warningLimitAcrossBoutsText)
        assertEquals("3 warnings", across.warningLimitAcrossBoutsText)
        assertEquals(3 to false, Ruleset("New").let { it.warningLimitAcrossBouts to it.warningLimitAcrossBoutsOn })
        Ruleset.builtIn.values.forEach { assertFalse(it.warningLimitAcrossBoutsOn) }
        val keptOff = Ruleset("Kept", warningLimitAcrossBouts = 5)
        assertEquals(keptOff, BoutState().handle(RefereeAction.SaveRuleset(keptOff)).state.customRulesets.single())
        listOf(0, 10).map { across.copy(warningLimitAcrossBouts = it) }
            .forEach { assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(it)).state, it.toString()) }
    }

    @Test
    fun `the limit reads back from the settings, a bout and the list of custom rulesets, and text without it has it off at 3`() {
        val ruleset = across.copy(warningLimitAcrossBouts = 4)
        val bout = BoutState(Settings(warningsOn = true)).handle(RefereeAction.SaveRuleset(ruleset)).state.handle(redWarning).state

        assertEquals(bout, BoutState.fromText(bout.toText()))
        assertEquals(listOf(ruleset), BoutState.newBoutFromText(bout.toText())?.customRulesets)
        assertEquals(bout.nextSettings.copy(clickerOn = true), readSettings(bout.nextSettings.copy(clickerOn = true).toText()))
        assertEquals("4 true", ruleset.toWords().split(' ').dropLast(BELOW_ZERO_WORDS + LOSING_SCORE_WORDS).takeLast(2).joinToString(" "))
        val earlier = "- false 180000000000 true 10 true C 0 3 false 10 false 10 2 false 0 1 1 1 3 false false"
        assertEquals(Ruleset("C"), readRuleset(earlier.split(' ')))
        // A later release's words after the limit are read past.
        assertEquals(Ruleset("C", warningLimitAcrossBoutsOn = true), readRuleset("$earlier 3 true false -3 false later words".split(' ')))
    }

    @Test
    fun `a shared ruleset with the limit on, or off at another count, is marked HSR7, and every other as before`() {
        val keptOff = across.copy(warningLimitAcrossBoutsOn = false, warningLimitAcrossBouts = 4)

        assertEquals("HSR7 - false 180000000000 true 10 true Across 0 3 false 10 false 10 2 false 0 1 1 1 3 false false 3 true", across.sharedText().lines().last())
        assertEquals("HSR7 - false 180000000000 true 10 true Across 0 3 false 10 false 10 2 false 0 1 1 1 3 false false 4 false", keptOff.sharedText().lines().last())
        assertEquals("HSR1 - false 180000000000 true 10 true Across", across.copy(warningLimitAcrossBoutsOn = false).sharedText().lines().last())
        assertEquals(
            "HSR6 - false 180000000000 true 10 true Three 0 3 false 10 false 10 2 false 0 1 1 1 3 true false",
            Ruleset("Three", warningLimitOn = true).sharedText().lines().last(),
        )
        listOf(across, keptOff).forEach { assertEquals(SharedRulesetReading.Adds(it), BoutState().readSharedRuleset(it.sharedText()), it.toString()) }
        assertEquals(SharedRulesetReading.NeedsNewerRelease, BoutState().readSharedRuleset(across.sharedText().replace("HSR7", "HSR10")))
    }

    @Test
    fun `a pool under the limit stores each bout's warnings on its score line and reads them back, and every other pool as before`() {
        val store = InMemoryBoutStore()
        val board = twoWarned(store = store)
        val text = store.readPool()!!

        assertTrue(text.lines().containsAll(listOf("score 0 1 0 warnings:1,0", "score 2 1 0 warnings:1,0")))
        val read = Scoreboard(store) {}
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 1, Fencer.BLUE to 0), 2 to mapOf(Fencer.RED to 1, Fencer.BLUE to 0)), read.pool!!.warnings)
        read.handle(redWarning)
        assertTrue(read.bout.reachedWarningLimit(Fencer.RED))
        assertNull(poolFromText(text.replace("warnings:1,0", "warnings:1")))
        assertNull(poolFromText(text.replace("warnings:1,0", "warnings:-1,0")))
        assertEquals(emptyMap(), poolFromText(text.replace(" warnings:1,0", ""))!!.warnings)
        assertEquals(2, board.scoreboard.pool!!.warnings.size)
        val plain = pool(Ruleset("Plain"))
        plain.scoreboard.record(0, red = 1, redWarnings = 1)
        assertTrue(poolText(plain.scoreboard).lines().contains("score 0 1 0"))
    }

    @Test
    fun `a kept result keeps the score and the bout's own counts of warnings, and nothing more`() {
        val scoreboard = twoWarned().scoreboard
        scoreboard.fence(blue = 1, redWarnings = 1)

        scoreboard.handle(RefereeAction.NewBout)

        val result = scoreboard.results.single { it.names[Fencer.BLUE] == "Bertil" }
        assertEquals(mapOf(Fencer.RED to 0, Fencer.BLUE to 1), result.scores)
        assertEquals(mapOf(Fencer.RED to 1, Fencer.BLUE to 0), result.warnings)
    }

    // The text the scoreboard's pool is stored as.
    private fun poolText(scoreboard: Scoreboard): String = scoreboard.pool!!.toText()
}
