package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val tap = RefereeAction.ToggleTimer

/** A 2:00 bout with doubles and warnings on, so each entry can be made. */
private val twoMinutes = Settings(boutLength = 2.minutes, doublesOn = true, warningsOn = true)

private val BoutState.reading get() = reading(timeRemaining)

private fun Scoreboard.award(vararg fencers: Fencer) = fencers.forEach { handle(RefereeAction.AwardPoint(it)) }

/** One hit of the ruleset's highest value for each of the [fencers], confirmed as one exchange. */
private fun Scoreboard.exchange(vararg fencers: Fencer) {
    fencers.forEach { handle(RefereeAction.EnterHit(it, bout.settings.ruleset.hits.first())) }
    handle(RefereeAction.ConfirmExchange)
}

/** A scoreboard with the first semifinal of a tournament under [settings] open on it, each signal given from then on kept in [signals] and each announcement in [said]. */
private fun semifinal(settings: Settings = twoMinutes, signals: MutableList<Signal> = mutableListOf(), store: InMemoryBoutStore = InMemoryBoutStore(), said: MutableList<String> = mutableListOf()): Scoreboard {
    store.text = BoutState(settings).toText()
    return Scoreboard(store, announce = { said += it }) { signals += it }.apply {
        startPool((1..6).map { "Fencer $it" }, pools = 2)
        tournament!!.pools.forEachIndexed { pool, it ->
            it.order.indices.forEach { place ->
                openPoolBout(place, pool)
                if (settings.ruleset.hits.isEmpty()) award(Fencer.RED) else exchange(Fencer.RED)
                recordScore()
            }
        }
        startElimination(4)
        openEliminationBout(0)
        signals.clear()
        said.clear()
    }
}

/** Runs the bout timer out, or counting up to 5 seconds before its length, and pauses it there. */
private fun Scoreboard.runOut() {
    handle(tap)
    if (bout.settings.countUpOn) {
        elapse(bout.settings.boutLength - 5.seconds)
        handle(tap)
    } else {
        elapse(bout.timeRemaining)
    }
}

/** The [semifinal] in its extra time, on 1–1, or under a ruleset with hits on equal scores after one exchange. */
private fun inExtraTime(settings: Settings = twoMinutes, signals: MutableList<Signal> = mutableListOf(), store: InMemoryBoutStore = InMemoryBoutStore(), said: MutableList<String> = mutableListOf()) = semifinal(settings, signals, store, said).apply {
    if (settings.ruleset.hits.isEmpty()) award(Fencer.RED, Fencer.BLUE) else exchange(Fencer.RED, Fencer.BLUE)
    runOut()
    startExtraTime()
    signals.clear()
    said.clear()
}

class ExtraTimeTest {
    @Test
    fun `at 0_00 on equal scores an extra time starts at 1_00, paused, and changes only the bout timer and Last exchange`() {
        val scoreboard = semifinal(twoMinutes.copy(ruleset = Ruleset.NORDIC_3_2))
        scoreboard.exchange(Fencer.RED, Fencer.BLUE)
        scoreboard.handle(RefereeAction.SwapSides)
        scoreboard.runOut()
        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 2))
        val before = scoreboard.bout
        assertTrue(before.inLastExchange)
        assertTrue(scoreboard.needsWinner)
        assertTrue(scoreboard.canStartExtraTime)

        val started = scoreboard.startExtraTime()

        assertEquals("1:00", started.reading)
        assertFalse(started.timerRunning)
        assertFalse(started.inLastExchange)
        assertEquals("Extra time", started.extraTimeText)
        assertEquals(before, started.copy(timeRemaining = before.timeRemaining, inLastExchange = true, extraTimes = 0))
        assertTrue(scoreboard.needsWinner)
        assertTrue(scoreboard.handle(tap).timerRunning)
        assertEquals("0:59", scoreboard.elapse(1.seconds).reading)
    }

    @Test
    fun `no extra time starts with time left, on unequal scores, after a limit, with the bout timer off, or on a pool bout or a plain bout`() {
        fun refused(scoreboard: Scoreboard, why: String) {
            val before = scoreboard.bout
            assertFalse(scoreboard.canStartExtraTime, why)
            assertEquals(before, scoreboard.startExtraTime(), why)
            assertNull(scoreboard.bout.extraTimeText, why)
        }
        fun tied(settings: Settings = twoMinutes) = semifinal(settings).apply { award(Fencer.RED, Fencer.BLUE) }

        refused(tied().apply { handle(tap) }.apply { elapse(2.minutes - 1.seconds) }.apply { handle(tap) }, "time left")
        refused(tied().apply { award(Fencer.RED) }.apply { runOut() }, "unequal scores")
        refused(tied(twoMinutes.copy(pointCap = 1)), "point cap")
        refused(tied().apply { runOut() }.apply { award(*Array(9) { Fencer.RED }, *Array(9) { Fencer.BLUE }) }, "point cap at 0:00")
        val doubleLimit = Ruleset("Three doubles", doubleLimit = 1, doubleLimitOn = true)
        refused(tied(twoMinutes.copy(ruleset = doubleLimit)).apply { runOut() }.apply { handle(RefereeAction.RecordDouble) }, "double limit")
        refused(tied(twoMinutes.copy(timerOn = false)), "bout timer off")

        val plain = Scoreboard(InMemoryBoutStore(BoutState(twoMinutes).toText())) {}
        plain.award(Fencer.RED, Fencer.BLUE)
        plain.runOut()
        refused(plain, "plain bout")
        val pool = Scoreboard(InMemoryBoutStore(BoutState(twoMinutes).toText())) {}
        pool.startPool(listOf("Anna", "Bertil", "Cecilia"))
        pool.openPoolBout(0)
        pool.award(Fencer.RED, Fencer.BLUE)
        pool.runOut()
        refused(pool, "pool bout")
    }

    @Test
    fun `undoing the point that parted the scores, or the double that reached the double limit, lets an extra time start again`() {
        val oneDouble = twoMinutes.copy(ruleset = Ruleset("One double", doubleLimit = 1, doubleLimitOn = true))
        listOf(RefereeAction.AwardPoint(Fencer.RED), RefereeAction.RecordDouble).forEach { entry ->
            val scoreboard = semifinal(oneDouble)
            scoreboard.award(Fencer.RED, Fencer.BLUE)
            scoreboard.runOut()
            assertTrue(scoreboard.canStartExtraTime, "$entry")

            scoreboard.handle(entry)
            assertFalse(scoreboard.canStartExtraTime, "$entry")

            scoreboard.handle(RefereeAction.Undo)
            assertTrue(scoreboard.canStartExtraTime, "$entry undone")
        }
    }

    @Test
    fun `counting up, an extra time starts while Last exchange shows and the bout timer is paused, from 0_00 and on past 1_00`() {
        val scoreboard = semifinal(twoMinutes.copy(countUpOn = true))
        scoreboard.award(Fencer.RED, Fencer.BLUE)
        scoreboard.handle(tap)
        scoreboard.elapse(1.minutes)
        scoreboard.handle(tap)
        assertFalse(scoreboard.canStartExtraTime)
        scoreboard.handle(tap)
        scoreboard.elapse(55.seconds)
        assertTrue(scoreboard.bout.inLastExchange)
        assertFalse(scoreboard.canStartExtraTime)
        scoreboard.handle(tap)
        assertTrue(scoreboard.canStartExtraTime)

        assertEquals("0:00", scoreboard.startExtraTime().reading)

        assertFalse(scoreboard.bout.inLastExchange)
        scoreboard.handle(tap)
        val past = scoreboard.elapse(1.minutes + 7.seconds)
        assertEquals("1:07", past.reading)
        assertTrue(past.timerRunning)
    }

    @Test
    fun `the last-exchange signal is given once in each extra time, at the ruleset's time`() {
        listOf(10, 15, 20).forEach { time ->
            val signals = mutableListOf<Signal>()
            val scoreboard = inExtraTime(twoMinutes.copy(ruleset = Ruleset("Timed", lastExchange = time.seconds)), signals)
            repeat(2) {
                signals.clear()
                scoreboard.handle(tap)
                assertFalse(scoreboard.elapse(59.seconds - time.seconds).inLastExchange)
                assertTrue(scoreboard.elapse(1.seconds).inLastExchange)
                scoreboard.elapse(1.minutes)
                assertEquals(listOf(Signal.LAST_EXCHANGE), signals)
                scoreboard.startExtraTime()
            }
        }
    }

    @Test
    fun `an extra time that runs out on equal scores can be followed by another, Extra time 2`() {
        val scoreboard = inExtraTime()
        assertFalse(scoreboard.canStartExtraTime)
        scoreboard.runOut()
        assertTrue(scoreboard.canStartExtraTime)

        assertEquals("Extra time 2", scoreboard.startExtraTime().extraTimeText)
        assertEquals("1:00", scoreboard.bout.reading)
    }

    @Test
    fun `the steps stop at 0_00 and 1_00 in an extra time, whatever the bout length`() {
        listOf(30.seconds, 5.minutes).forEach { length ->
            listOf(false, true).forEach { countUp ->
                val scoreboard = inExtraTime(twoMinutes.copy(boutLength = length, countUpOn = countUp))
                assertFalse(scoreboard.bout.timerCanBeCorrected(add = !countUp))
                repeat(13) { scoreboard.handle(RefereeAction.CorrectTimer(add = countUp)) }
                assertEquals(if (countUp) "1:00" else "0:00", scoreboard.bout.reading)
                repeat(13) { scoreboard.handle(RefereeAction.CorrectTimer(add = !countUp)) }
                assertEquals(if (countUp) "0:00" else "1:00", scoreboard.bout.reading)
            }
        }
    }

    @Test
    fun `a bout in an extra time has begun, also with an empty point log and a reading of 1_00`() {
        // A bout length of 1:00, which the reading then equals.
        val scoreboard = semifinal(twoMinutes.copy(boutLength = 1.minutes))
        scoreboard.runOut()
        scoreboard.startExtraTime()
        assertTrue(scoreboard.bout.begun)
        scoreboard.handle(RefereeAction.CorrectTimer(add = false))

        val corrected = scoreboard.handle(RefereeAction.CorrectTimer(add = true))

        assertEquals("1:00", corrected.reading)
        assertTrue(corrected.begun)
        assertEquals("Extra time", corrected.extraTimeText)
    }

    @Test
    fun `the first point, exchange, deduction or warning that costs points to part the scores ends the bout, with its own signal and then the end`() {
        val costly = Ruleset("Costly", hits = listOf(1), eachHitCounts = true, warningCostOn = true, warningCosts = listOf(1, 1, 1, 1))
        val health = Ruleset("Health", hits = listOf(1), hitPoints = true)
        listOf<Triple<Ruleset, Signal, Scoreboard.() -> Unit>>(
            Triple(Ruleset.POINTS_ONLY, Signal.RED_POINT) { award(Fencer.RED) },
            Triple(Ruleset.NORDIC_3_2, Signal.BLUE_POINT) { exchange(Fencer.BLUE) },
            Triple(health, Signal.RED_POINT) { exchange(Fencer.RED) },
            Triple(Ruleset.POINTS_ONLY, Signal.DEDUCTION) { handle(RefereeAction.DeductPoint(Fencer.RED)) },
            Triple(costly, Signal.DEDUCTION) { handle(RefereeAction.DeductPoint(Fencer.RED)) },
            Triple(costly, Signal.DEDUCTION) { handle(RefereeAction.RecordWarning(Fencer.BLUE)) },
        ).forEach { (ruleset, signal, enter) ->
            val signals = mutableListOf<Signal>()
            val scoreboard = inExtraTime(twoMinutes.copy(ruleset = ruleset), signals)
            scoreboard.handle(tap)
            scoreboard.elapse(20.seconds)
            // Entered and not confirmed, where the entry is no exchange.
            if (ruleset == costly) assertEquals(1, scoreboard.handle(RefereeAction.EnterHit(Fencer.BLUE, 1)).hits.size)

            scoreboard.enter()

            assertEquals(listOf(signal, Signal.END_OF_BOUT), signals)
            assertFalse(scoreboard.bout.timerRunning)
            assertEquals("0:40", scoreboard.bout.reading)
            assertEquals(emptyMap(), scoreboard.bout.hits)
            assertFalse(scoreboard.needsWinner)
        }
    }

    @Test
    fun `equal hits, a double and a warning that costs nothing leave equal scores equal, and the bout goes on`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = inExtraTime(twoMinutes.copy(ruleset = Ruleset.NORDIC_3_2), signals)
        scoreboard.handle(tap)

        scoreboard.exchange(Fencer.RED, Fencer.BLUE)
        scoreboard.handle(RefereeAction.RecordDouble)
        scoreboard.handle(RefereeAction.RecordWarning(Fencer.RED))

        assertEquals(listOf(Signal.DOUBLE), signals)
        assertTrue(scoreboard.bout.timerRunning)
        assertTrue(scoreboard.bout.hitsCanBeEntered)
        assertEquals(4, scoreboard.bout.log.size)
    }

    @Test
    fun `once decided no point, hit or double is entered and the bout timer does not start, until a deduction evens the scores`() {
        val nordic = inExtraTime(twoMinutes.copy(ruleset = Ruleset.NORDIC_3_2))
        nordic.exchange(Fencer.RED)
        assertEquals(emptyMap(), nordic.handle(RefereeAction.EnterHit(Fencer.BLUE, 3)).hits)

        val signals = mutableListOf<Signal>()
        val scoreboard = inExtraTime(signals = signals)
        scoreboard.award(Fencer.RED)
        val decided = scoreboard.bout
        scoreboard.award(Fencer.BLUE)
        scoreboard.handle(RefereeAction.RecordDouble)
        scoreboard.handle(tap)
        assertEquals(decided, scoreboard.bout)

        signals.clear()
        scoreboard.handle(RefereeAction.RecordWarning(Fencer.BLUE))
        scoreboard.handle(RefereeAction.DeductPoint(Fencer.BLUE))
        assertEquals(listOf(Signal.DEDUCTION), signals)
        assertFalse(scoreboard.bout.timerCanBeStarted)

        scoreboard.handle(RefereeAction.DeductPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.DeductPoint(Fencer.RED))
        assertEquals(List(3) { Signal.DEDUCTION }, signals)
        assertTrue(scoreboard.needsWinner)
        assertFalse(scoreboard.bout.timerRunning)
        assertTrue(scoreboard.bout.pointCanBeAwarded(Fencer.BLUE))
        assertTrue(scoreboard.handle(tap).timerRunning)
    }

    @Test
    fun `undoing the deciding entry opens the bout again, paused, with its reading`() {
        val scoreboard = inExtraTime()
        scoreboard.handle(tap)
        scoreboard.elapse(20.seconds)
        scoreboard.award(Fencer.RED)

        val undone = scoreboard.handle(RefereeAction.Undo)

        assertFalse(undone.timerRunning)
        assertEquals("0:40", undone.reading)
        assertTrue(scoreboard.needsWinner)
        assertTrue(scoreboard.handle(tap).timerRunning)
    }

    @Test
    fun `undo past the start keeps the extra time, and the next entry counts as made in it`() {
        val scoreboard = inExtraTime()
        scoreboard.handle(RefereeAction.CorrectTimer(add = false))
        scoreboard.handle(RefereeAction.Undo)
        assertEquals("Extra time", scoreboard.bout.extraTimeText)
        assertEquals("0:55", scoreboard.bout.reading)

        // On 1–0 neither parts the scores.
        scoreboard.handle(RefereeAction.RecordWarning(Fencer.RED))
        scoreboard.handle(RefereeAction.RecordDouble)
        assertTrue(scoreboard.bout.timerCanBeStarted)
        scoreboard.award(Fencer.BLUE)
        assertTrue(scoreboard.needsWinner)
        assertTrue(scoreboard.bout.timerCanBeStarted)

        repeat(4) { scoreboard.handle(RefereeAction.Undo) }
        assertEquals(emptyList(), scoreboard.bout.log)
        assertEquals("Extra time", scoreboard.bout.extraTimeText)
        scoreboard.award(Fencer.RED)
        assertFalse(scoreboard.bout.timerCanBeStarted)
    }

    @Test
    fun `an entry made once the extra time has run out still decides the bout`() {
        val signals = mutableListOf<Signal>()
        val scoreboard = inExtraTime(signals = signals)
        scoreboard.runOut()
        signals.clear()

        scoreboard.award(Fencer.BLUE)

        assertEquals(listOf(Signal.BLUE_POINT, Signal.END_OF_BOUT), signals)
        assertFalse(scoreboard.canStartExtraTime)
    }

    @Test
    fun `each limit ends a bout in an extra time, with one end-of-bout signal and its own announcement, and undo opens it again`() {
        val red = Fencer.RED
        fun ends(settings: Settings, ending: String, score: Int = 1, enter: Scoreboard.() -> Unit) {
            val signals = mutableListOf<Signal>()
            val said = mutableListOf<String>()
            val scoreboard = if (score > 0) {
                inExtraTime(settings, signals, said = said)
            } else {
                semifinal(settings, signals, said = said).apply { runOut() }.apply { startExtraTime() }.also { signals.clear() }
            }
            scoreboard.enter()
            assertEquals(1, signals.count { it == Signal.END_OF_BOUT }, ending)
            assertTrue(said.any { it.endsWith(ending) }, "$said")
            assertFalse(scoreboard.bout.timerCanBeStarted, ending)
            scoreboard.handle(RefereeAction.Undo)
            assertTrue(scoreboard.bout.timerCanBeStarted, "$ending, undone")
        }
        fun under(ruleset: Ruleset) = twoMinutes.copy(ruleset = ruleset)
        val twoExchanges = Ruleset("Two exchanges", hits = listOf(1), exchangeLimit = 2, exchangeLimitOn = true)

        ends(twoMinutes.copy(pointCap = 2), "Point cap reached") { award(red) }
        ends(under(Ruleset("Health", hits = listOf(1), hitPoints = true)).copy(pointCap = 2), "No hit points left") { exchange(red) }
        ends(under(twoExchanges), "Exchange limit reached") { exchange(red) }
        ends(under(twoExchanges), "Exchange limit reached") { exchange(red, Fencer.BLUE) }
        ends(under(Ruleset("One double", doubleLimit = 1, doubleLimitOn = true)), "Double limit reached") { handle(RefereeAction.RecordDouble) }
        ends(under(Ruleset("Warned", warningLimit = 1, warningLimitOn = true, warningCostOn = true, warningCosts = listOf(1, 1, 1, 1))), "Warning limit reached") { handle(RefereeAction.RecordWarning(red)) }
        ends(under(Ruleset("Losing", belowZero = true, losingScore = -1, losingScoreOn = true)), "Losing score reached", score = 0) { handle(RefereeAction.DeductPoint(red)) }
    }

    @Test
    fun `a screen reader is told Decided in extra time after the deciding entry and the score`() {
        fun said(action: RefereeAction) = mutableListOf<String>().also { inExtraTime(said = it).handle(action) }.single()

        assertEquals("Red gains a point. Red 2, Blue 1. Decided in extra time", said(RefereeAction.AwardPoint(Fencer.RED)))
        assertEquals("Red loses a point. Red 0, Blue 1. Decided in extra time", said(RefereeAction.DeductPoint(Fencer.RED)))
    }

    @Test
    fun `a decided bout is recorded with Record score and with Next bout, and its winner goes on`() {
        listOf(Question.RecordScore, Question.NextBout).forEach { question ->
            val scoreboard = inExtraTime()
            val winner = scoreboard.bout.names[Fencer.BLUE]
            scoreboard.confirm(question)
            assertEquals(emptyMap(), scoreboard.tournament!!.elimination!!.scores)
            scoreboard.award(Fencer.BLUE)

            scoreboard.confirm(question)

            val elimination = scoreboard.tournament!!.elimination!!
            assertEquals(mapOf(0 to mapOf(Fencer.RED to 1, Fencer.BLUE to 2)), elimination.scores)
            assertTrue(winner in elimination.entrants(3).values)
            assertEquals(if (question == Question.NextBout) null else "Extra time", scoreboard.bout.extraTimeText)
        }
    }

    /** 1–1, an extra time with no entry of its own, then a second with a warning at 0:50 and Red's deciding point at 0:45. */
    private fun fencedToTheSecond(countUp: Boolean = false, store: InMemoryBoutStore = InMemoryBoutStore()) = inExtraTime(twoMinutes.copy(countUpOn = countUp), store = store).apply {
        runOut()
        startExtraTime()
        handle(tap)
        elapse(10.seconds)
        handle(RefereeAction.RecordWarning(Fencer.BLUE))
        elapse(5.seconds)
        award(Fencer.RED)
    }

    private val BoutState.linesAbove get() = log.indices.map(::extraTimeAbove)

    @Test
    fun `the point log and the shared text have a line above the first entry of each extra time that has one`() {
        assertEquals(listOf(null, null, "Extra time 2", null), fencedToTheSecond().bout.linesAbove)
        assertTrue(
            fencedToTheSecond().bout.shareText().endsWith(
                "\n\n2:00  Red  ·  Red 1 – Blue 0\n2:00  Blue  ·  Red 1 – Blue 1\nExtra time 2\n0:50  Blue warning  ·  Red 1 – Blue 1\n0:45  Red  ·  Red 2 – Blue 1",
            ),
        )

        // The two entries before it undone, the next is the first of both the point log and the extra time.
        val undone = inExtraTime()
        assertEquals(listOf(null, null), undone.bout.linesAbove)
        repeat(2) { undone.handle(RefereeAction.Undo) }
        undone.award(Fencer.RED)
        assertEquals(listOf<String?>("Extra time"), undone.bout.linesAbove)
    }

    @Test
    fun `counting up, an entry made in an extra time reads the time elapsed in it, and one before it the time elapsed then`() {
        val scoreboard = semifinal(twoMinutes.copy(countUpOn = true))
        scoreboard.handle(tap)
        scoreboard.elapse(20.seconds)
        scoreboard.award(Fencer.RED, Fencer.BLUE)
        scoreboard.elapse(95.seconds)
        scoreboard.handle(tap)
        scoreboard.startExtraTime()
        scoreboard.handle(tap)
        scoreboard.elapse(12.seconds)
        scoreboard.award(Fencer.RED)

        val bout = scoreboard.bout

        assertEquals(listOf("0:20  Red", "0:20  Blue", "0:12  Red"), bout.log.map(bout::entryText))
    }

    @Test
    fun `a bout in an extra time comes back at the next launch, paused, and is stored with one more word`() {
        val stores = listOf(false, true).map { countUp -> InMemoryBoutStore().also { fencedToTheSecond(countUp, it) } }
        stores.forEach { store ->
            // Two entries stood when each extra time started.
            assertTrue(store.text!!.lines()[2].endsWith(" false false 2,2"), store.text)
            val back = Scoreboard(store) {}
            assertEquals("Extra time 2", back.bout.extraTimeText)
            assertFalse(back.bout.timerCanBeStarted)
            assertTrue(back.canRecordScore)
            back.handle(RefereeAction.Undo)
            assertTrue(back.bout.timerCanBeStarted)
        }

        val running = inExtraTime(twoMinutes.copy(ruleset = Ruleset.NORDIC_3_2))
        running.exchange(Fencer.RED, Fencer.BLUE)
        running.handle(tap)
        running.elapse(7.seconds)
        assertEquals(running.bout.copy(timerRunning = false, exchange = 0, otherBoutsWarnings = emptyMap()), BoutState.fromText(running.bout.toText()))
    }

    @Test
    fun `a bout without an extra time is stored as before, and undo past the start of one stores the entries left`() {
        val scoreboard = semifinal()
        scoreboard.award(Fencer.RED, Fencer.BLUE)
        assertEquals("120000000000 false false", scoreboard.bout.toText().lines()[2])

        scoreboard.runOut()
        scoreboard.startExtraTime()
        scoreboard.handle(RefereeAction.Undo)
        assertEquals("60000000000 false false 1", scoreboard.bout.toText().lines()[2])
    }

    @Test
    fun `a judge's or spectator's device shows the scoreboard's reading in an extra time, without the line, and its end`() {
        listOf(30.seconds, 1.minutes, 5.minutes).forEach { length ->
            listOf(false, true).forEach { countUp ->
                val scoreboard = inExtraTime(twoMinutes.copy(boutLength = length, countUpOn = countUp))
                assertEquals(scoreboard.bout.reading, judgedBout(scoreboard.bout.judgeText())!!.reading)
                scoreboard.handle(tap)
                scoreboard.elapse(51.5.seconds)

                val followed = judgedBout(scoreboard.bout.judgeText())!!

                assertEquals(if (countUp) "0:51" else "0:09", followed.reading)
                assertTrue(followed.inLastExchange)
                assertNull(followed.extraTimeText)
                assertTrue(followed.hitsCanBeEntered)
                scoreboard.award(Fencer.RED)
                assertFalse(judgedBout(scoreboard.bout.judgeText())!!.hitsCanBeEntered)
            }
        }
    }

    @Test
    fun `New bout leaves no extra time`() {
        val bout = inExtraTime().handle(RefereeAction.NewBout)

        assertNull(bout.extraTimeText)
        assertFalse(bout.begun)
        assertEquals("2:00", bout.reading)
    }
}
