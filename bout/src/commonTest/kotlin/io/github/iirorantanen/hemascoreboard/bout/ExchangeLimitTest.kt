package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val threeExchanges = Ruleset("Three exchanges", hits = listOf(3, 2), exchangeLimit = 3, exchangeLimitOn = true)

/** A bout not begun under [ruleset], saved and chosen, with the doubles and warnings switches on and the bout timer running. */
private fun under(ruleset: Ruleset, settings: Settings = Settings()): BoutState {
    val saved = BoutState(settings.copy(doublesOn = true, warningsOn = true)).handle(RefereeAction.SaveRuleset(ruleset)).state
    return saved.handle(RefereeAction.ToggleTimer).state
}

/** The settings as a build before the exchange limit writes them: without its words, the last-exchange time, the warning cost or the clicker switch, which follow every other word. */
internal fun Settings.textBeforeExchangeLimit(): String =
    textBeforeWarningLimit().substringBeforeLast(' ').removeSuffix(" ${ruleset.exchangeLimitWords()} ${ruleset.lastExchangeWord()} ${ruleset.warningCostWords()}")

/**
 * The settings as a build before the warning limit wrote them: without a custom ruleset's warning limit, or its warning
 * limit across bouts, whether its scores go below 0 or its losing score, after the clicker switch.
 */
internal fun Settings.textBeforeWarningLimit(): String = if (ruleset in Ruleset.builtIn.values) {
    toText()
} else {
    toText().removeSuffix(" ${ruleset.warningLimitWords()} ${ruleset.warningLimitAcrossBoutsWords()} ${ruleset.belowZero} ${ruleset.losingScoreWords()}")
}

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

/** [times] exchanges, each a hit of 3 for Red, confirmed. */
private fun BoutState.exchanges(times: Int) =
    then(*Array(times) { listOf(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange) }.flatMap { it }.toTypedArray())

class ExchangeLimitTest {
    @Test
    fun `the exchange that reaches the limit gives its point signal, then the end-of-bout signal, which sounds, and stops the bout timer`() {
        val bout = under(threeExchanges).exchanges(2).handle(RefereeAction.EnterHit(Fencer.BLUE, 2)).state

        val update = bout.handle(RefereeAction.ConfirmExchange)

        assertEquals(listOf(Signal.BLUE_POINT, Signal.END_OF_BOUT), update.signals)
        assertTrue(Signal.END_OF_BOUT.sounded)
        assertFalse(update.state.timerRunning)
        assertTrue(update.state.reachedExchangeLimit)
    }

    @Test
    fun `after the exchange limit no hit is entered, no exchange confirmed and no double recorded, while a deduction is made`() {
        val ended = under(threeExchanges).exchanges(3)

        assertFalse(ended.hitsCanBeEntered)
        assertFalse(ended.doubleCanBeRecorded)
        assertEquals(BoutUpdate(ended, emptyList()), ended.handle(RefereeAction.EnterHit(Fencer.RED, 3)))
        assertEquals(BoutUpdate(ended, emptyList()), ended.handle(RefereeAction.ConfirmExchange))
        assertEquals(BoutUpdate(ended, emptyList()), ended.handle(RefereeAction.RecordDouble))
        val deducted = ended.handle(RefereeAction.DeductPoint(Fencer.RED))
        assertEquals(listOf(Signal.DEDUCTION), deducted.signals)
        assertEquals(8, deducted.state.score(Fencer.RED))
    }

    @Test
    fun `a double counts as an exchange, and the double that reaches the limit gives the double signal, then the end-of-bout signal`() {
        val update = under(threeExchanges).exchanges(2).handle(RefereeAction.RecordDouble)

        assertEquals(listOf(Signal.DOUBLE, Signal.END_OF_BOUT), update.signals)
        assertFalse(update.state.timerRunning)
        assertFalse(update.state.hitsCanBeEntered)
    }

    @Test
    fun `a warning and a deduction do not count toward the limit`() {
        val bout = under(threeExchanges).exchanges(2)
            .then(RefereeAction.RecordWarning(Fencer.RED), RefereeAction.DeductPoint(Fencer.BLUE), RefereeAction.DeductPoint(Fencer.RED))

        assertFalse(bout.reachedExchangeLimit)
        assertTrue(bout.hitsCanBeEntered)
        assertEquals(listOf(Signal.RED_POINT, Signal.END_OF_BOUT), bout.then(RefereeAction.EnterHit(Fencer.RED, 3)).handle(RefereeAction.ConfirmExchange).signals)
    }

    @Test
    fun `an exchange the judges' calls combine to no hit stands in the point log and counts toward the limit`() {
        val bout = under(threeExchanges).exchanges(2).then(RefereeAction.ConnectJudges(setOf(1, 2)), RefereeAction.EnterHit(Fencer.RED, 3))
        val noHit = checkNotNull(judgedBout(bout.judgeText())).callText()

        val update = bout.then(RefereeAction.SendCall(1, noHit), RefereeAction.SendCall(2, noHit)).handle(RefereeAction.ConfirmExchange)

        assertEquals("No points", update.state.log.last().label())
        assertEquals(listOf(Signal.END_OF_BOUT), update.signals)
        assertTrue(update.state.reachedExchangeLimit)
        assertFalse(update.state.timerRunning)
    }

    @Test
    fun `reaching the exchange limit together with the point cap, the double limit or a fencer's last hit point gives one end-of-bout signal`() {
        val atCap = under(threeExchanges.copy(pointCap = 9)).exchanges(2).then(RefereeAction.EnterHit(Fencer.RED, 3))
        val atDoubleLimit = under(threeExchanges.copy(doubleLimit = 1, doubleLimitOn = true)).exchanges(2)
        val atLastHitPoint = under(threeExchanges.copy(hitPoints = true, pointCap = 9)).exchanges(2).then(RefereeAction.EnterHit(Fencer.RED, 3))

        assertEquals(listOf(Signal.RED_POINT, Signal.END_OF_BOUT), atCap.handle(RefereeAction.ConfirmExchange).signals)
        assertEquals(listOf(Signal.DOUBLE, Signal.END_OF_BOUT), atDoubleLimit.handle(RefereeAction.RecordDouble).signals)
        assertEquals(listOf(Signal.RED_POINT, Signal.END_OF_BOUT), atLastHitPoint.handle(RefereeAction.ConfirmExchange).signals)
    }

    @Test
    fun `undoing the exchange that reached the limit opens the bout again with the bout timer paused`() {
        val reopened = under(threeExchanges).exchanges(3).handle(RefereeAction.Undo).state

        assertFalse(reopened.reachedExchangeLimit)
        assertFalse(reopened.timerRunning)
        assertTrue(reopened.timerCanBeStarted)
        assertEquals(mapOf(Fencer.RED to 3), reopened.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state.hits)
    }

    @Test
    fun `the bout timer cannot be started once the exchange limit has ended the bout`() {
        val ended = under(threeExchanges).exchanges(3)

        assertFalse(ended.timerCanBeStarted)
        assertFalse(ended.handle(RefereeAction.ToggleTimer).state.timerRunning)
    }

    @Test
    fun `with the limit switched off the bout runs past any number of exchanges`() {
        val bout = under(threeExchanges.copy(exchangeLimitOn = false, pointCapOn = false)).exchanges(30)

        assertTrue(bout.hitsCanBeEntered)
        assertTrue(bout.timerRunning)
    }

    @Test
    fun `under hit points the limit ends the bout the same way`() {
        val bout = under(threeExchanges.copy(hitPoints = true)).exchanges(2).then(RefereeAction.EnterHit(Fencer.BLUE, 2))

        val update = bout.handle(RefereeAction.ConfirmExchange)

        assertEquals(listOf(Signal.BLUE_POINT, Signal.END_OF_BOUT), update.signals)
        assertFalse(update.state.timerRunning)
        assertFalse(update.state.hitsCanBeEntered)
    }

    @Test
    fun `the editor starts the limit off at 10, steps it from 1 to 30, and other values or a limit without hits save nothing`() {
        val copied = Ruleset.NORDIC_3_2.copy(label = "Copy")
        assertEquals(10, copied.exchangeLimit)
        assertFalse(copied.exchangeLimitOn)
        assertEquals(1, threeExchanges.stepped(exchangeLimitSteps = -5).exchangeLimit)
        assertEquals(30, threeExchanges.stepped(exchangeLimitSteps = 40).exchangeLimit)
        listOf(threeExchanges.copy(exchangeLimit = 0), threeExchanges.copy(exchangeLimit = 31), threeExchanges.copy(hits = emptyList()))
            .forEach { assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(it)).state, it.toString()) }
        // Kept while off, as the double limit is.
        assertEquals(threeExchanges.copy(exchangeLimitOn = false), BoutState().handle(RefereeAction.SaveRuleset(threeExchanges.copy(exchangeLimitOn = false))).state.customRulesets.single())
    }

    @Test
    fun `the editor says the limit in exchanges`() {
        assertEquals(listOf("1 exchange", "10 exchanges"), listOf(1, 10).map { threeExchanges.copy(exchangeLimit = it).exchangeLimitText })
    }

    @Test
    fun `a ruleset with the limit on at 7 reads back from the settings, a bout brought back and the list of custom rulesets`() {
        val ruleset = threeExchanges.copy(exchangeLimit = 7)
        val bout = under(ruleset, Settings(pauseOn = true, countUpOn = true)).exchanges(1)

        val read = BoutState.fromText(bout.toText())

        assertEquals(bout.copy(timerRunning = false, exchange = 0), read)
        assertEquals(ruleset, read?.settings?.ruleset)
        assertEquals(ruleset, read?.nextSettings?.ruleset)
        assertEquals(listOf(ruleset), read?.customRulesets)
        assertEquals(listOf(ruleset), BoutState.newBoutFromText(bout.toText())?.customRulesets)
    }

    @Test
    fun `text written before the exchange limit reads back with it off at 10`() {
        val stored = "180000000000 true 10 true CUSTOM false false true false 3,2 false 180000000000 true 10 true Counter STANDARD false 0 3 false false true false\n" +
            "180000000000 true 10 true CUSTOM false false true false 3,2 false 180000000000 true 10 true Counter STANDARD false 0 3 false false true false\n" +
            "180000000000 false false\n" +
            "ruleset 3,2 false 180000000000 true 10 true Counter 0 3 false"

        val bout = BoutState.fromText(stored)

        val counter = Ruleset("Counter", hits = listOf(3, 2))
        assertEquals(counter, bout?.settings?.ruleset)
        assertEquals(listOf(counter), bout?.customRulesets)
        assertTrue(bout!!.settings.pauseOn)
        assertFalse(bout.settings.countUpOn)
    }

    @Test
    fun `text with the exchange limit still reads in a reader that stops after the double rules`() {
        // What a release before the exchange limit writes, and reads, then the two words, which it leaves unread.
        val rulesetBefore = "3,2 false 180000000000 true 10 true Three%20exchanges 0 3 false"
        val settingsBefore = "180000000000 true 10 true CUSTOM false false false false 3,2 false 180000000000 true 10 true Three%20exchanges STANDARD false 0 3 false false true true"

        // The last-exchange time follows the two words (ADR 0019), the warning cost the time (ADR 0020), and the clicker switch the cost.
        assertEquals("$rulesetBefore 3 true 10 2 false 0 1 1 1 3 false false 3 false false -3 false", threeExchanges.toWords())
        assertEquals("$settingsBefore 3 true 10 2 false 0 1 1 1 false 3 false false 3 false false -3 false", Settings(ruleset = threeExchanges, pauseOn = true, countUpOn = true).toText())
    }

    @Test
    fun `a shared ruleset with the limit on, or off at another value, is marked HSR3 and reads back, and one off at 10 is shared as before`() {
        val off = threeExchanges.copy(exchangeLimitOn = false)
        val offAt10 = off.copy(exchangeLimit = 10)

        assertEquals("HSR3 3,2 false 180000000000 true 10 true Three%20exchanges 0 3 false 3 true", threeExchanges.sharedText().lines().last())
        assertEquals("HSR3 3,2 false 180000000000 true 10 true Three%20exchanges 0 3 false 3 false", off.sharedText().lines().last())
        assertEquals("HSR1 3,2 false 180000000000 true 10 true Three%20exchanges", offAt10.sharedText().lines().last())
        assertEquals("HSR2 3,2 hitpoints 180000000000 true 10 true Three%20exchanges 0 3 false", offAt10.copy(hitPoints = true).sharedText().lines().last())
        listOf(threeExchanges, off, offAt10, threeExchanges.copy(hitPoints = true, doubleLimitOn = true))
            .forEach { assertEquals(SharedRulesetReading.Adds(it), BoutState().readSharedRuleset(it.sharedText()), it.toString()) }
        assertEquals(SharedRulesetReading.NotASharedRuleset, BoutState().readSharedRuleset("HSR3 3,2 false 180000000000 true 10 true Three%20exchanges 0 3 false 3"))
        assertEquals(SharedRulesetReading.NotASharedRuleset, BoutState().readSharedRuleset("HSR3 3,2 false 180000000000 true 10 true Three%20exchanges 0 3 false 31 true"))
    }

    @Test
    fun `a bout ended at the exchange limit shows no result in the point log or the shared text`() {
        fun bout(limitOn: Boolean) = BoutState(Settings(timerOn = false))
            .handle(RefereeAction.SaveRuleset(threeExchanges.copy(exchangeLimit = 1, exchangeLimitOn = limitOn, timerOn = false))).state
            .exchanges(1)
        val ended = bout(limitOn = true)
        val running = bout(limitOn = false)

        assertTrue(ended.reachedExchangeLimit)
        assertEquals(running.log.map { it.label() }, ended.log.map { it.label() })
        assertEquals(running.shareText(), ended.shareText())
    }

    @Test
    fun `editing the exchange limit of a bout's ruleset changes nothing in that bout`() {
        val bout = under(threeExchanges).exchanges(1)

        val edited = bout.handle(RefereeAction.SaveRuleset(threeExchanges.copy(exchangeLimit = 1), threeExchanges)).state

        assertEquals(threeExchanges, edited.settings.ruleset)
        assertTrue(edited.hitsCanBeEntered)
    }

    @Test
    fun `a pool bout ended at the exchange limit counts by its recorded score`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}.apply {
            handle(RefereeAction.SaveRuleset(threeExchanges))
            handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(ruleset = threeExchanges, simpleModeOn = false)))
            startPool(listOf("Anna", "Bertil", "Cecilia"))
            openPoolBout(0)
            repeat(3) {
                handle(RefereeAction.EnterHit(Fencer.RED, 3))
                handle(RefereeAction.ConfirmExchange)
            }
        }
        assertTrue(scoreboard.bout.reachedExchangeLimit)

        scoreboard.recordScore()

        assertEquals(PoolRow("Anna", won = 1, tied = 0, lost = 0, scored = 9, received = 0), scoreboard.pool!!.table.first { it.name == "Anna" })
        assertEquals(emptySet(), scoreboard.pool!!.lostByBoth)
    }
}
