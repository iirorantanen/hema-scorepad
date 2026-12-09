package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val three = Ruleset("Three", warningLimitOn = true)
private val disqualifying = three.copy(label = "Out", warningLimitDisqualifies = true)

/** A bout not begun under [ruleset], saved and chosen, with the warnings and doubles switches on and the bout timer running. */
private fun under(ruleset: Ruleset, warningsOn: Boolean = true): BoutState {
    val saved = BoutState(Settings(warningsOn = warningsOn, doublesOn = true)).handle(RefereeAction.SaveRuleset(ruleset)).state
    return saved.handle(RefereeAction.ToggleTimer).state
}

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private fun BoutState.points(red: Int, blue: Int) =
    then(*Array(red) { RefereeAction.AwardPoint(Fencer.RED) }, *Array(blue) { RefereeAction.AwardPoint(Fencer.BLUE) })

private val redWarning = RefereeAction.RecordWarning(Fencer.RED)
private val blueWarning = RefereeAction.RecordWarning(Fencer.BLUE)

class WarningLimitTest {
    @Test
    fun `Red's third warning ends the bout with the end-of-bout signal, the bout timer stopped and its announcement`() {
        val bout = under(three).points(3, 1).then(redWarning, redWarning)
        assertTrue(bout.timerRunning)

        val update = bout.handle(redWarning)

        assertEquals(listOf(Signal.END_OF_BOUT), update.signals)
        assertFalse(update.state.timerRunning)
        assertFalse(update.state.timerCanBeStarted)
        assertTrue(update.state.reachedWarningLimit(Fencer.RED))
        assertFalse(update.state.reachedWarningLimit(Fencer.BLUE))
        assertEquals("Red warning. Red 3, Blue 1. Warning limit reached", bout.announcement(redWarning, update))
        assertEquals("Red warning", update.state.log.last().label())
    }

    @Test
    fun `after the limit no point, hit or double can be entered, and a deduction and a warning still can, the bout staying ended`() {
        val ended = under(three).points(3, 1).then(redWarning, redWarning, redWarning)
        val hits = under(three.copy(label = "Hits", hits = listOf(3, 2))).then(RefereeAction.EnterHit(Fencer.BLUE, 3), redWarning, redWarning, redWarning)

        assertEquals(ended, ended.then(RefereeAction.AwardPoint(Fencer.BLUE), RefereeAction.RecordDouble))
        assertFalse(ended.doubleCanBeRecorded)
        assertFalse(hits.hitsCanBeEntered)
        // The hits entered before the end are cleared with it, so no exchange is confirmed after.
        assertEquals(emptyMap(), hits.hits)
        assertEquals(hits, hits.then(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange))
        // A volume button awards a point, so it does nothing either.
        assertFalse(Fencer.entries.any(ended::pointCanBeAwarded))

        val deducted = ended.handle(RefereeAction.DeductPoint(Fencer.BLUE))
        val warned = deducted.state.handle(redWarning)
        assertEquals(listOf(Signal.DEDUCTION), deducted.signals)
        assertEquals(0, deducted.state.score(Fencer.BLUE))
        assertEquals(emptyList(), warned.signals)
        assertEquals(4, warned.state.warnings(Fencer.RED))
        assertTrue(warned.state.reachedWarningLimit(Fencer.RED))
        assertFalse(warned.state.timerCanBeStarted)
    }

    @Test
    fun `undoing the warning that reached the limit opens the bout again, with the bout timer paused`() {
        val ended = under(three).points(3, 1).then(redWarning, redWarning, redWarning)

        val undone = ended.handle(RefereeAction.Undo).state

        assertFalse(undone.reachedWarningLimit(Fencer.RED))
        assertFalse(undone.timerRunning)
        assertTrue(undone.timerCanBeStarted)
        assertTrue(undone.pointCanBeAwarded(Fencer.BLUE))
        assertTrue(undone.doubleCanBeRecorded)
    }

    @Test
    fun `with the warnings switch off or the limit off, warnings end nothing`() {
        val off = under(three.copy(warningLimitOn = false)).points(3, 1).then(redWarning, redWarning, redWarning, redWarning)
        val switchedOff = under(three, warningsOn = false).points(3, 1).then(redWarning, redWarning, redWarning)

        assertFalse(off.reachedWarningLimit(Fencer.RED))
        assertTrue(off.timerRunning)
        assertTrue(off.pointCanBeAwarded(Fencer.RED))
        assertEquals(0, switchedOff.warnings(Fencer.RED))
        assertTrue(switchedOff.timerRunning)
    }

    @Test
    fun `a limit warning that costs a point gives the deduction signal, then the end, and one that takes the last hit point ends once`() {
        val costly = under(three.copy(warningCostOn = true, warningCosts = listOf(0, 0, 1, 1))).points(3, 1).then(redWarning, redWarning)
        val health = under(three.copy(label = "Health", hits = listOf(3, 2), hitPoints = true, pointCap = 3, warningCostOn = true, warningCosts = listOf(1, 1, 1, 1)))
            .then(redWarning, redWarning)

        val cost = costly.handle(redWarning)
        val last = health.handle(redWarning)

        assertEquals(listOf(Signal.DEDUCTION, Signal.END_OF_BOUT), cost.signals)
        assertEquals("Red warning, loses a point. Red 2, Blue 1. Warning limit reached", costly.announcement(redWarning, cost))
        assertEquals(listOf(Signal.DEDUCTION, Signal.END_OF_BOUT), last.signals)
        assertEquals("Red warning, loses a hit point. Red 0, Blue 3. Warning limit reached", health.announcement(redWarning, last))
    }

    @Test
    fun `a limit of 1 ends the bout at the first warning, and the editor steps it from 1 to 9 and names it`() {
        val one = three.stepped(warningLimitSteps = -5)

        assertEquals(1, one.warningLimit)
        assertEquals(9, three.stepped(warningLimitSteps = 20).warningLimit)
        assertEquals("1 warning", one.warningLimitText)
        assertEquals("3 warnings", three.warningLimitText)
        assertEquals(listOf(Signal.END_OF_BOUT), under(one).handle(blueWarning).signals)
        assertEquals(listOf("Loses the bout", "Disqualified"), listOf(false, true).map(::warningLimitChoiceText))
    }

    @Test
    fun `a new ruleset and the built-in ones have the limit off at 3, losing the bout, and saving keeps the count and choice while off`() {
        val kept = Ruleset("Kept", warningLimit = 5, warningLimitDisqualifies = true)

        assertEquals(Triple(3, false, false), Ruleset("New").let { Triple(it.warningLimit, it.warningLimitOn, it.warningLimitDisqualifies) })
        Ruleset.builtIn.values.forEach { assertFalse(it.warningLimitOn) }
        assertEquals(kept, BoutState().handle(RefereeAction.SaveRuleset(kept)).state.customRulesets.single())
        listOf(0, 10).map { three.copy(warningLimit = it) }
            .forEach { assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(it)).state, it.toString()) }
    }

    @Test
    fun `the limit reads back from the settings, a bout and the list of custom rulesets, and text without it has none`() {
        val bout = under(disqualifying.copy(warningLimit = 4)).points(1, 0).then(redWarning)

        val read = BoutState.fromText(bout.toText())

        assertEquals(bout.copy(timerRunning = false), read)
        assertEquals(listOf(disqualifying.copy(warningLimit = 4)), BoutState.newBoutFromText(bout.toText())?.customRulesets)
        assertEquals(bout.nextSettings.copy(clickerOn = true), readSettings(bout.nextSettings.copy(clickerOn = true).toText()))
        assertEquals("4 true true", disqualifying.copy(warningLimit = 4).toWords().split(' ').dropLast(WARNING_LIMIT_ACROSS_BOUTS_WORDS + BELOW_ZERO_WORDS + LOSING_SCORE_WORDS).takeLast(3).joinToString(" "))
        val earlier = "- false 180000000000 true 10 true C 0 3 false 10 false 10 2 false 0 1 1 1"
        assertEquals(Ruleset("C"), readRuleset(earlier.split(' ')))
        // A later release's words after the limit are read past.
        assertEquals(three.copy(label = "C"), readRuleset("$earlier 3 true false 3 false false -3 false later words".split(' ')))
    }

    @Test
    fun `a shared ruleset with the limit on, or off at another count or disqualifying, is marked HSR6 and reads back, and every other as before`() {
        val keptOff = three.copy(warningLimitOn = false, warningLimit = 4)
        val disqualifyingOff = disqualifying.copy(warningLimitOn = false)

        assertEquals("HSR6 - false 180000000000 true 10 true Three 0 3 false 10 false 10 2 false 0 1 1 1 3 true false", three.sharedText().lines().last())
        assertEquals("HSR6 - false 180000000000 true 10 true Three 0 3 false 10 false 10 2 false 0 1 1 1 4 false false", keptOff.sharedText().lines().last())
        assertEquals("HSR6 - false 180000000000 true 10 true Out 0 3 false 10 false 10 2 false 0 1 1 1 3 false true", disqualifyingOff.sharedText().lines().last())
        assertEquals("HSR1 - false 180000000000 true 10 true Three", three.copy(warningLimitOn = false).sharedText().lines().last())
        assertEquals(
            "HSR5 - false 180000000000 true 10 true Rising 0 3 false 10 false 10 2 true 0 1 2 2",
            Ruleset("Rising", warningCosts = listOf(0, 1, 2, 2), warningCostOn = true).sharedText().lines().last(),
        )
        listOf(three, keptOff, disqualifying, disqualifyingOff)
            .forEach { assertEquals(SharedRulesetReading.Adds(it), BoutState().readSharedRuleset(it.sharedText()), it.toString()) }
        assertEquals(SharedRulesetReading.NeedsNewerRelease, BoutState().readSharedRuleset(three.sharedText().replace("HSR6", "HSR10")))
    }

    @Test
    fun `both fencers at the limit, or the double limit too, lose the bout both`() {
        val both = under(three).then(redWarning, redWarning, redWarning, blueWarning, blueWarning)

        val blueToo = both.handle(blueWarning)

        assertEquals(emptyList(), blueToo.signals)
        assertTrue(blueToo.state.lostByBoth)
        assertFalse(both.lostByBoth)
        assertTrue(under(three.copy(doubleLimitOn = true, doubleLimit = 1)).then(redWarning, redWarning, RefereeAction.RecordDouble, redWarning).lostByBoth)
    }

    @Test
    fun `a kept result keeps the score and the counts of warnings, and nothing more`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(warningsOn = true)))
        scoreboard.handle(RefereeAction.SaveRuleset(three))
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        repeat(3) { scoreboard.handle(redWarning) }

        scoreboard.handle(RefereeAction.NewBout)

        val result = scoreboard.results.single()
        assertEquals(mapOf(Fencer.RED to 0, Fencer.BLUE to 1), result.scores)
        assertEquals(mapOf(Fencer.RED to 3, Fencer.BLUE to 0), result.warnings)
    }
}

class WarningLimitPoolTest {
    // The order of 4: Anna–David, Bertil–Cecilia, Anna–Cecilia, Bertil–David, Cecilia–David, Anna–Bertil.
    private val names = listOf("Anna", "Bertil", "Cecilia", "David")

    /** A scoreboard with a pool, or a tournament of two pools, of [names] open under [ruleset] with warnings on, and the pool's first bout on it. */
    private fun pool(ruleset: Ruleset = three, names: List<String> = this.names, pools: Int = 1, store: InMemoryBoutStore = InMemoryBoutStore()) =
        Scoreboard(store) {}.apply {
            handle(RefereeAction.SaveRuleset(ruleset))
            handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(warningsOn = true, doublesOn = true, simpleModeOn = false)))
            startPool(names, pools)
            openPoolBout(0)
        }

    private fun Scoreboard.fence(red: Int, blue: Int, redWarnings: Int = 0, blueWarnings: Int = 0) {
        repeat(red) { handle(RefereeAction.AwardPoint(Fencer.RED)) }
        repeat(blue) { handle(RefereeAction.AwardPoint(Fencer.BLUE)) }
        repeat(redWarnings) { handle(redWarning) }
        repeat(blueWarnings) { handle(blueWarning) }
    }

    private fun Scoreboard.row(name: String) = pools.flatMap { it.table }.first { it.name == name }

    @Test
    fun `a bout recorded after Anna reached the limit is lost by Anna whatever the score, its points still in + and −`() {
        val scoreboard = pool()
        scoreboard.fence(4, 2, redWarnings = 3)
        assertEquals("Anna 4 – David 2\nLost by Anna: the warning limit was reached.", scoreboard.text(Question.RecordScore)?.body)

        scoreboard.recordScore()

        assertEquals(PoolRow("Anna", won = 0, tied = 0, lost = 1, scored = 4, received = 2), scoreboard.row("Anna"))
        assertEquals(PoolRow("David", won = 1, tied = 0, lost = 0, scored = 2, received = 4), scoreboard.row("David"))
        assertEquals("4–2, lost by Anna", scoreboard.pool!!.recordedText(0))
        assertNull(scoreboard.withdrawalAsked)
    }

    @Test
    fun `undone below the limit and recorded again, the bout counts by its score`() {
        val scoreboard = pool()
        scoreboard.fence(4, 2, redWarnings = 3)
        scoreboard.recordScore()

        scoreboard.handle(RefereeAction.Undo)
        scoreboard.recordScore()

        assertEquals(PoolRow("Anna", won = 1, tied = 0, lost = 0, scored = 4, received = 2), scoreboard.row("Anna"))
        assertEquals("4–2", scoreboard.pool!!.recordedText(0))
    }

    @Test
    fun `both at the limit, or the double limit too, the pool bout is lost by both`() {
        val scoreboard = pool()
        scoreboard.fence(1, 0, redWarnings = 3, blueWarnings = 3)
        assertEquals("Anna 1 – David 0\nLost by both: the warning limit was reached.", scoreboard.text(Question.RecordScore)?.body)
        scoreboard.recordScore()
        val doubles = pool(three.copy(doubleLimitOn = true, doubleLimit = 1))
        doubles.fence(1, 0, redWarnings = 3)
        doubles.handle(RefereeAction.Undo)
        doubles.handle(RefereeAction.RecordDouble)
        doubles.handle(redWarning)
        doubles.recordScore()

        assertEquals("1–0, lost by both", scoreboard.pool!!.recordedText(0))
        assertEquals("Anna 1 – David 0\nLost by both: the warning limit was reached.", scoreboard.pool!!.deleteText(0))
        assertEquals(1, scoreboard.row("David").lost)
        assertEquals(setOf(0), doubles.pool!!.lostByBoth)
        assertEquals("1–0, lost by both", doubles.pool!!.recordedText(0))
        // The pool does not store which limit it was: under a ruleset with both, the delete question names the double limit.
        assertEquals("Anna 1 – David 0$DOUBLE_LIMIT_NOTE", doubles.pool!!.deleteText(0))
    }

    @Test
    fun `under Disqualified the bout order says so, and Record asks to withdraw Anna once the score is stored`() {
        val scoreboard = pool(disqualifying)
        scoreboard.fence(4, 2, redWarnings = 3)
        assertEquals("Anna 4 – David 2\nAnna disqualified: the warning limit was reached.", scoreboard.text(Question.RecordScore)?.body)

        scoreboard.recordScore()

        assertEquals("4–2, Anna disqualified", scoreboard.pool!!.recordedText(0))
        assertEquals("Anna", scoreboard.withdrawalAsked)
        scoreboard.answerWithdrawal(withdraw = true)
        assertEquals(setOf("Anna"), scoreboard.pool!!.withdrawn)
        assertNull(scoreboard.withdrawalAsked)
    }

    @Test
    fun `Cancel leaves Anna in, and Next bout then opens the next bout that counts`() {
        val kept = pool(disqualifying)
        kept.fence(4, 2, redWarnings = 3)
        val withdrawn = pool(disqualifying)
        withdrawn.fence(4, 2, redWarnings = 3)

        kept.nextBout()
        withdrawn.nextBout()

        // The bout on the scoreboard stays until the question is answered.
        assertEquals(mapOf(Fencer.RED to "Anna", Fencer.BLUE to "David"), kept.bout.names)
        kept.answerWithdrawal(withdraw = false)
        withdrawn.answerWithdrawal(withdraw = true)
        assertEquals(emptySet(), kept.pool!!.withdrawn)
        assertEquals(mapOf(Fencer.RED to "Bertil", Fencer.BLUE to "Cecilia"), kept.bout.names)
        assertEquals(1, kept.pool!!.onScoreboard)
        // Anna's bouts not fenced no longer count: Bertil–Cecilia comes next all the same, and the scoreboard holds it.
        assertEquals(setOf("Anna"), withdrawn.pool!!.withdrawn)
        assertEquals(1, withdrawn.pool!!.onScoreboard)
        assertEquals(mapOf(Fencer.RED to "Bertil", Fencer.BLUE to "Cecilia"), withdrawn.bout.names)
    }

    @Test
    fun `Next bout under Loses the bout asks nothing and opens the next bout at once`() {
        val scoreboard = pool()
        scoreboard.fence(4, 2, redWarnings = 3)

        scoreboard.nextBout()

        assertNull(scoreboard.withdrawalAsked)
        assertEquals(1, scoreboard.pool!!.onScoreboard)
    }

    @Test
    fun `no question where the fencer is already withdrawn or only two are still in`() {
        val three = pool(disqualifying, names = names.take(3))
        // Withdrawing Cecilia leaves two in.
        three.withdraw("Cecilia")
        three.fence(0, 0, redWarnings = 3)
        three.recordScore()
        // Anna's bouts, Anna–David, Anna–Cecilia and Anna–Bertil, all recorded, so they still count once she is withdrawn.
        val again = pool(disqualifying)
        listOf(0, 2, 5).forEach { place ->
            again.openPoolBout(place)
            again.fence(1, 0)
            again.recordScore()
        }
        again.withdraw("Anna")
        again.openPoolBout(0)
        again.fence(0, 0, redWarnings = 3)

        again.recordScore()

        assertNull(three.withdrawalAsked)
        assertEquals("0–0, Anna disqualified", again.pool!!.recordedText(0))
        assertNull(again.withdrawalAsked)
    }

    @Test
    fun `both disqualified, it asks for Red, then for Blue while a fencer can still be withdrawn`() {
        val four = pool(disqualifying)
        four.fence(0, 0, redWarnings = 3, blueWarnings = 3)
        val three = pool(disqualifying, names = names.take(3))
        three.fence(0, 0, redWarnings = 3, blueWarnings = 3)
        assertEquals("Anna 0 – Bertil 0\nLost by both: the warning limit was reached.", three.text(Question.RecordScore)?.body)

        four.recordScore()
        three.recordScore()

        assertEquals("Anna", four.withdrawalAsked)
        four.answerWithdrawal(withdraw = true)
        assertEquals("David", four.withdrawalAsked)
        four.answerWithdrawal(withdraw = true)
        assertEquals(setOf("Anna", "David"), four.pool!!.withdrawn)
        assertEquals("Anna", three.withdrawalAsked)
        three.answerWithdrawal(withdraw = true)
        assertNull(three.withdrawalAsked)
    }

    @Test
    fun `in a tournament the question withdraws the fencer from their pool`() {
        val scoreboard = pool(disqualifying, names = names + listOf("Erik", "Frida"), pools = 2)
        // A bout of Pool B, so the question finds the fencer past Pool A.
        scoreboard.openPoolBout(0, pool = 1)
        val pair = scoreboard.bout.names
        scoreboard.fence(0, 0, redWarnings = 3)

        scoreboard.recordScore()
        scoreboard.answerWithdrawal(withdraw = true)

        val red = pair.getValue(Fencer.RED)
        assertEquals(setOf(red), scoreboard.pools[1].withdrawn)
        assertEquals(emptySet(), scoreboard.pools[0].withdrawn)
        assertEquals("0–0, $red disqualified", scoreboard.pools[1].recordedText(0))
    }

    @Test
    fun `Next bout on a pool's last bout opens the next pool's bout once the question is answered, also with the pool handed over meanwhile`() {
        val six = names + listOf("Erik", "Frida")
        val answered = pool(disqualifying, names = six, pools = 2)
        val handed = pool(disqualifying, names = six, pools = 2)
        listOf(answered, handed).forEach { tab ->
            // Pool A's first two bouts recorded, then its last one disqualifies Red.
            (0..1).forEach { place ->
                tab.openPoolBout(place)
                tab.fence(1, 0)
                tab.recordScore()
            }
            tab.openPoolBout(2)
            tab.fence(0, 0, redWarnings = 3)
            tab.nextBout()
        }
        handed.handOver(0)

        answered.answerWithdrawal(withdraw = false)
        handed.answerWithdrawal(withdraw = false)

        listOf(answered, handed).forEach { tab ->
            assertEquals(tab.pools[1].order[0], tab.bout.names)
            assertEquals(listOf(null, 0), tab.pools.map { it.onScoreboard })
        }
    }

    @Test
    fun `with nothing asked an answer changes nothing, and Next bout opens nothing where no bout that counts is left or the pool has ended`() {
        val idle = pool(disqualifying)
        val before = idle.bout
        val lastLeft = pool(disqualifying, names = names.take(3))
        // Anna–Bertil, then Bertil–Cecilia recorded, leaving Anna–Cecilia, which Anna's withdrawal stops counting.
        lastLeft.fence(1, 0)
        lastLeft.recordScore()
        lastLeft.openPoolBout(1)
        lastLeft.fence(1, 0)
        lastLeft.recordScore()
        lastLeft.openPoolBout(0)
        lastLeft.handle(redWarning)
        lastLeft.handle(redWarning)
        lastLeft.handle(redWarning)
        val ended = pool(disqualifying)
        ended.fence(0, 0, redWarnings = 3, blueWarnings = 3)

        assertEquals(before, idle.answerWithdrawal(withdraw = true))
        lastLeft.nextBout()
        lastLeft.answerWithdrawal(withdraw = true)
        ended.nextBout()
        ended.endPool()
        ended.answerWithdrawal(withdraw = true)

        assertEquals(emptySet(), idle.pool!!.withdrawn)
        assertEquals(setOf("Anna"), lastLeft.pool!!.withdrawn)
        assertNull(lastLeft.pool!!.onScoreboard)
        assertNull(lastLeft.withdrawalAsked)
        assertNull(ended.pool)
        // Blue is no longer asked about once the pool has ended.
        assertNull(ended.withdrawalAsked)
        assertEquals(mapOf(Fencer.RED to "Anna", Fencer.BLUE to "David"), ended.bout.names)
    }

    @Test
    fun `a pool bout lost by one fencer reads back from the stored pool, with red or blue on its score line`() {
        val store = InMemoryBoutStore()
        val scoreboard = pool(store = store)
        scoreboard.fence(4, 2, blueWarnings = 3)
        scoreboard.recordScore()

        assertTrue(store.readPool()!!.lines().contains("score 0 4 2 blue"))
        val read = Scoreboard(store) {}.pool!!
        assertEquals(mapOf(0 to Fencer.BLUE), read.lostBy)
        assertEquals("4–2, lost by David", read.recordedText(0))
        assertNull(poolFromText(store.readPool()!!.replace("score 0 4 2 blue", "score 0 4 2 green")))
        assertEquals(emptyMap(), poolFromText(store.readPool()!!.replace("score 0 4 2 blue", "score 0 4 2"))!!.lostBy)
    }

    @Test
    fun `the delete question names the warning limit for a bout lost by one fencer`() {
        val scoreboard = pool(disqualifying)
        scoreboard.fence(4, 2, redWarnings = 3)
        scoreboard.recordScore()

        assertEquals("Anna 4 – David 2\nAnna disqualified: the warning limit was reached.", scoreboard.pool!!.deleteText(0))
        scoreboard.deleteRecordedScore(0)
        assertEquals(emptyMap(), scoreboard.pool!!.lostBy)
    }
}
