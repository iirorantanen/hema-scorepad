package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val twenty = Ruleset("Twenty", hits = listOf(3, 2), lastExchange = 20.seconds)
private val fifteen = twenty.copy(label = "Fifteen", lastExchange = 15.seconds)

/** A scoreboard whose bout is under [ruleset], saved and chosen, with [settings] and the bout timer started, each signal given kept in [signals]. */
private fun started(ruleset: Ruleset, signals: MutableList<Signal>, settings: Settings = Settings(soundOn = true)): Scoreboard {
    val scoreboard = Scoreboard(InMemoryBoutStore(BoutState(settings).toText())) { signals += it }
    scoreboard.handle(RefereeAction.SaveRuleset(ruleset))
    scoreboard.handle(RefereeAction.ToggleTimer)
    return scoreboard
}

class LastExchangeTimeTest {
    @Test
    fun `under a ruleset at 20 seconds the signal is given once at 0_20, sounds, and nothing comes at 0_10`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = started(twenty, signals)

        assertFalse(scoreboard.elapse(2.minutes + 39.seconds).inLastExchange)
        assertTrue(scoreboard.elapse(1.seconds).inLastExchange)
        assertEquals(listOf(Signal.LAST_EXCHANGE), signals)
        assertTrue(Signal.LAST_EXCHANGE.sounded)

        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(10.seconds)
        val brought = Scoreboard(InMemoryBoutStore(scoreboard.bout.toText())) { signals += it }
        brought.handle(RefereeAction.ToggleTimer)
        brought.elapse(5.seconds)

        assertEquals(listOf(Signal.LAST_EXCHANGE), signals)
        assertTrue(brought.bout.inLastExchange)
    }

    @Test
    fun `Points only, Nordic 3–2 and a custom ruleset at 10 seconds give the signal at 0_10`() {
        listOf(Ruleset.POINTS_ONLY, Ruleset.NORDIC_3_2, twenty.copy(lastExchange = 10.seconds)).forEach { ruleset ->
            val signals = mutableListOf<Signal>()
            val scoreboard = started(ruleset, signals, Settings(ruleset = ruleset))

            scoreboard.elapse(2.minutes + 49.seconds)
            assertEquals(emptyList(), signals, ruleset.label)
            scoreboard.elapse(1.seconds)
            assertEquals(listOf(Signal.LAST_EXCHANGE), signals, ruleset.label)
        }
    }

    @Test
    fun `with the bout timer off there is no last exchange`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = started(twenty.copy(timerOn = false), signals)

        val bout = scoreboard.elapse(3.minutes)

        assertEquals(emptyList(), signals)
        assertFalse(bout.inLastExchange)
    }

    @Test
    fun `a correction of the bout timer shows Last exchange at the ruleset's time`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = started(twenty, signals)
        scoreboard.elapse(2.minutes + 35.seconds)
        scoreboard.handle(RefereeAction.ToggleTimer)

        assertTrue(scoreboard.handle(RefereeAction.CorrectTimer(add = false)).inLastExchange)
        assertFalse(scoreboard.handle(RefereeAction.CorrectTimer(add = true)).inLastExchange)
    }

    @Test
    fun `counting up under a ruleset at 15 seconds the signal is given at the bout length minus 0_15`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = started(fifteen, signals, Settings(countUpOn = true))

        scoreboard.elapse(2.minutes + 44.seconds)
        assertEquals(emptyList(), signals)
        scoreboard.elapse(1.seconds)
        assertEquals(listOf(Signal.LAST_EXCHANGE), signals)
    }

    @Test
    fun `the editor starts a copy of a built-in ruleset at 10 seconds, a copy of a custom one at its time, and steps 10, 15, 20`() {
        assertEquals(10.seconds, Ruleset.NORDIC_3_2.copy(label = "Copy").lastExchange)
        assertEquals(15.seconds, fifteen.copy(label = "Copy").lastExchange)
        assertEquals(listOf(10.seconds, 15.seconds, 20.seconds), LAST_EXCHANGE_TIMES)
        assertEquals(15.seconds, twenty.stepped(lastExchangeSteps = -1).lastExchange)
        assertEquals(10.seconds, twenty.stepped(lastExchangeSteps = -5).lastExchange)
        assertEquals(20.seconds, fifteen.stepped(lastExchangeSteps = 5).lastExchange)
        assertEquals(listOf("10 seconds left", "15 seconds left", "20 seconds left"), LAST_EXCHANGE_TIMES.map { twenty.copy(lastExchange = it).lastExchangeText })
        listOf(twenty.copy(lastExchange = 5.seconds), twenty.copy(lastExchange = 12.seconds), twenty.copy(lastExchange = 30.seconds))
            .forEach { assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(it)).state, it.toString()) }
    }

    @Test
    fun `changing only the time during a bout keeps the hits entered and the bout's time until the next new bout`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = started(twenty, signals)
        scoreboard.elapse(1.seconds)
        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))

        scoreboard.handle(RefereeAction.SaveRuleset(twenty.copy(lastExchange = 10.seconds), twenty))

        assertEquals(mapOf(Fencer.RED to 3), scoreboard.bout.hits)
        assertEquals(20.seconds, scoreboard.bout.settings.ruleset.lastExchange)
        assertEquals(10.seconds, scoreboard.handle(RefereeAction.NewBout).settings.ruleset.lastExchange)
    }

    @Test
    fun `changing only the time before the bout has begun applies at once and keeps the hits entered`() {
        val bout = BoutState().handle(RefereeAction.SaveRuleset(twenty)).state.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state

        val edited = bout.handle(RefereeAction.SaveRuleset(fifteen.copy(label = "Twenty"), twenty)).state

        assertEquals(15.seconds, edited.settings.ruleset.lastExchange)
        assertEquals(mapOf(Fencer.RED to 3), edited.hits)
    }

    @Test
    fun `a ruleset at 15 seconds reads back from the settings, a bout brought back, the list of custom rulesets and a pool`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}.apply {
            handle(RefereeAction.SaveRuleset(fifteen))
            handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(simpleModeOn = false)))
            startPool(listOf("Anna", "Bertil", "Cecilia"))
            openPoolBout(0)
        }
        val store = InMemoryBoutStore(scoreboard.bout.toText(), pool = null)
        val read = BoutState.fromText(scoreboard.bout.toText())

        assertEquals(fifteen, read?.settings?.ruleset)
        assertEquals(fifteen, read?.nextSettings?.ruleset)
        assertEquals(listOf(fifteen), read?.customRulesets)
        assertEquals(listOf(fifteen), BoutState.newBoutFromText(scoreboard.bout.toText())?.customRulesets)
        assertEquals(fifteen, readSettings(Settings(ruleset = fifteen).toText()).ruleset)
        assertEquals(fifteen, Scoreboard(store.apply { pool = scoreboard.pool!!.toText() }) {}.pool?.settings?.ruleset)
    }

    @Test
    fun `text written before the time reads back at 10 seconds`() {
        val stored = "180000000000 true 10 true CUSTOM false false true false 3,2 false 180000000000 true 10 true Counter STANDARD false 0 3 false false true false 10 false\n" +
            "180000000000 true 10 true CUSTOM false false true false 3,2 false 180000000000 true 10 true Counter STANDARD false 0 3 false false true false 10 false\n" +
            "180000000000 false false\n" +
            "ruleset 3,2 false 180000000000 true 10 true Counter 0 3 false 10 false"

        val bout = BoutState.fromText(stored)

        val counter = Ruleset("Counter", hits = listOf(3, 2))
        assertEquals(counter, bout?.settings?.ruleset)
        assertEquals(listOf(counter), bout?.customRulesets)
        assertTrue(bout!!.settings.pauseOn)
    }

    @Test
    fun `text with the time still reads in a reader that stops after the exchange limit`() {
        // What the release before the time writes, and reads, then the word, which it leaves unread.
        val rulesetBefore = "3,2 false 180000000000 true 10 true Fifteen 0 3 false 10 false"
        val settingsBefore = "180000000000 true 10 true CUSTOM false false false false 3,2 false 180000000000 true 10 true Fifteen STANDARD false 0 3 false false true true 10 false"

        // The warning cost follows the time (ADR 0020), and the clicker switch the cost.
        assertEquals("$rulesetBefore 15 2 false 0 1 1 1 3 false false 3 false false -3 false", fifteen.toWords())
        assertEquals("$settingsBefore 15 2 false 0 1 1 1 false 3 false false 3 false false -3 false", Settings(ruleset = fifteen, pauseOn = true, countUpOn = true).toText())
        assertEquals(fifteen.copy(lastExchange = 10.seconds), readRuleset(fifteen.toWords().split(' ').take(12)))
    }

    @Test
    fun `a shared ruleset at 10 seconds is shared as before`() {
        val atTen = twenty.copy(lastExchange = 10.seconds)

        assertEquals("HSR1 3,2 false 180000000000 true 10 true Twenty", atTen.sharedText().lines().last())
        assertEquals("HSR2 3,2 false 180000000000 true 10 true Twenty 0 3 true", atTen.copy(doubleLimitOn = true).sharedText().lines().last())
        assertEquals("HSR3 3,2 false 180000000000 true 10 true Twenty 0 3 false 10 true", atTen.copy(exchangeLimitOn = true).sharedText().lines().last())
    }

    @Test
    fun `a shared ruleset at 15 seconds without hit points or double rules is HSR1 and reads back, and v1_8 reads its first 7 words`() {
        val line = fifteen.sharedText().lines().last()

        assertEquals("HSR1 3,2 false 180000000000 true 10 true Fifteen 0 3 false 15", line)
        assertEquals(SharedRulesetReading.Adds(fifteen), BoutState().readSharedRuleset(fifteen.sharedText()))
        assertEquals(fifteen.copy(lastExchange = 10.seconds), readRuleset(line.split(' ').drop(1).take(RULESET_WORDS)))
    }

    @Test
    fun `a shared ruleset at 20 seconds with a double limit is HSR2 and reads back, and a reader of 10 words reads the same ruleset`() {
        val limited = twenty.copy(doubleLimitOn = true)
        val line = limited.sharedText().lines().last()

        assertEquals("HSR2 3,2 false 180000000000 true 10 true Twenty 0 3 true 20", line)
        assertEquals(SharedRulesetReading.Adds(limited), BoutState().readSharedRuleset(limited.sharedText()))
        assertEquals(limited.copy(lastExchange = 10.seconds), readRuleset(line.split(' ').drop(1).take(RULESET_WORDS + DOUBLE_RULE_WORDS)))
    }

    @Test
    fun `a shared ruleset at 15 seconds with the exchange limit is HSR3 and reads back`() {
        val limited = fifteen.copy(exchangeLimitOn = true)

        assertEquals("HSR3 3,2 false 180000000000 true 10 true Fifteen 0 3 false 10 true 15", limited.sharedText().lines().last())
        assertEquals(SharedRulesetReading.Adds(limited), BoutState().readSharedRuleset(limited.sharedText()))
    }

    @Test
    fun `a shared ruleset whose name has non-breaking spaces keeps its name and time, and a name ending in numbers is not read as the time`() {
        val spaced = fifteen.copy(label = "Long sword")
        val numbered = Ruleset("Club 15", hits = listOf(3, 2))
        val numberedTwo = numbered.copy(doubleLimitOn = true)
        // In HSR1, four words ending in a number that are not "0 3 false" and a time stay the name.
        val notDoubleRules = listOf("Club A b c 15", "Pool 1 2 true 15").map { numbered.copy(label = it) }

        (listOf(spaced, spaced.copy(doubleLimitOn = true), spaced.copy(exchangeLimitOn = true), numbered, numberedTwo) + notDoubleRules)
            .forEach { assertEquals(SharedRulesetReading.Adds(it), BoutState().readSharedRuleset(it.sharedText()), it.toString()) }
    }

    @Test
    fun `neither the shared text's first line nor Add shared ruleset's line names the time`() {
        assertEquals("Fifteen, a ruleset for HEMA Scorepad", fifteen.sharedText().lines().first())
        assertEquals("${FSI}Fifteen$PDI: hits 3, 2, higher hit minus lower", BoutState().readSharedRuleset(fifteen.sharedText()).line)
    }

    @Test
    fun `a shared line with a time not among the choices is not a shared ruleset`() {
        assertEquals(SharedRulesetReading.NotASharedRuleset, BoutState().readSharedRuleset("HSR2 3,2 false 180000000000 true 10 true Twenty 0 3 true 25"))
    }
}
