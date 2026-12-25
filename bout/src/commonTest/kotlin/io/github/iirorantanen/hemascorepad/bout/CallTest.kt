package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A scoreboard under [ruleset], Nordic 3–2 unless given, its signals and announcements, and [judges] connected. */
private class Refereeing(vararg judges: Int, val store: InMemoryBoutStore = InMemoryBoutStore(), ruleset: Ruleset = Ruleset.NORDIC_3_2) {
    val signals = mutableListOf<Signal>()
    val said = mutableListOf<String>()
    val scoreboard = Scoreboard(store, announce = { said += it }) { signals += it }

    init {
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, doublesOn = true)))
        // Saving chooses the ruleset with its own defaults.
        if (ruleset != Ruleset.NORDIC_3_2) scoreboard.handle(RefereeAction.SaveRuleset(ruleset))
        check(scoreboard.bout.settings.ruleset == ruleset) { "The scoreboard did not take $ruleset" }
        if (judges.isNotEmpty()) scoreboard.handle(RefereeAction.ConnectJudges(judges.toSet()))
    }

    val bout get() = scoreboard.bout

    fun referee(vararg actions: RefereeAction) = actions.forEach { scoreboard.handle(it) }

    /** Judge [judge] enters [hits] on their own device, from the bout the referee's device sent, and sends the call. */
    fun judge(judge: Int, hits: Map<Fencer, Int>) {
        val judged = checkNotNull(judgedBout(bout.judgeText()))
        val entered = hits.entries.fold(judged) { it, (fencer, hit) -> it.handle(RefereeAction.EnterHit(fencer, hit)).state }
        scoreboard.handle(RefereeAction.SendCall(judge, entered.callText()))
    }

    /** The referee's Red 3 against no hit from judges 1 and 2, confirmed. */
    fun combineToNoHit() {
        referee(RefereeAction.EnterHit(Fencer.RED, 3))
        judge(1, noHit)
        judge(2, noHit)
        referee(RefereeAction.ConfirmExchange)
    }
}

private val noHit = emptyMap<Fencer, Int>()

/** The point log entry [Refereeing.combineToNoHit] gives. */
private const val NO_HIT_ENTRY =
    "3:00  No points\nHits: Red no hit, Blue no hit\nReferee: Red 3, Blue no hit\nJudge 1: Red no hit, Blue no hit\nJudge 2: Red no hit, Blue no hit"

class CallTest {
    @Test
    fun `with two judges calling Red 2 and Blue 2 against the referee's Red 3, each fencer's hit is the one most calls give`() {
        val bout = Refereeing(1, 2)
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(1, mapOf(Fencer.RED to 2, Fencer.BLUE to 2))
        bout.judge(2, mapOf(Fencer.RED to 2, Fencer.BLUE to 2))

        bout.referee(RefereeAction.ConfirmExchange)

        val entry = bout.bout.log.single()
        assertEquals(mapOf(Fencer.RED to 2, Fencer.BLUE to 2), entry.hits)
        assertEquals(null, entry.fencer)
        assertEquals(0, bout.bout.score(Fencer.RED))
        assertEquals(0, bout.bout.score(Fencer.BLUE))
        assertEquals(emptyList(), bout.signals)
    }

    @Test
    fun `with four judges and no hit given by more than half the calls, the fencer's hit is the referee's`() {
        val bout = Refereeing(1, 2, 3, 4)
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(1, mapOf(Fencer.RED to 3))
        bout.judge(2, mapOf(Fencer.RED to 2, Fencer.BLUE to 2))
        bout.judge(3, mapOf(Fencer.RED to 2, Fencer.BLUE to 2))
        bout.judge(4, noHit)

        bout.referee(RefereeAction.ConfirmExchange)

        // Red: 3, 3, 2, 2, no hit; Blue: no hit three times of five.
        assertEquals(mapOf(Fencer.RED to 3), bout.bout.log.single().hits)
        assertEquals(3, bout.bout.score(Fencer.RED))
        assertEquals(listOf(Signal.RED_POINT), bout.signals)
    }

    @Test
    fun `the gaining fencer's signal plays once, from the combined hits`() {
        val bout = Refereeing(1, 2)
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(1, mapOf(Fencer.BLUE to 2))
        bout.judge(2, mapOf(Fencer.BLUE to 2))

        bout.referee(RefereeAction.ConfirmExchange)

        assertEquals(2, bout.bout.score(Fencer.BLUE))
        assertEquals(listOf(Signal.BLUE_POINT), bout.signals)
    }

    @Test
    fun `a judge who has not sent a call has none in the exchange, and the referee's Confirm does not wait`() {
        val bout = Refereeing(1, 2)
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(2, mapOf(Fencer.RED to 2))

        bout.referee(RefereeAction.ConfirmExchange)

        val entry = bout.bout.log.single()
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 3), 2 to mapOf(Fencer.RED to 2)), entry.calls)
        // Two calls, 3 and 2: neither is more than half, so the referee's.
        assertEquals(mapOf(Fencer.RED to 3), entry.hits)
        assertEquals(listOf("Referee: Red 3, Blue no hit", "Judge 2: Red 2, Blue no hit"), entry.callLines())
    }

    @Test
    fun `an exchange combined to no hit for both fencers stands as No points with its calls, and gives no signal`() {
        val bout = Refereeing(1, 2)
        bout.combineToNoHit()

        val entry = bout.bout.log.single()
        assertEquals("No points", entry.label())
        assertEquals(noHit, entry.hits)
        assertEquals(
            listOf("Referee: Red 3, Blue no hit", "Judge 1: Red no hit, Blue no hit", "Judge 2: Red no hit, Blue no hit"),
            entry.callLines(),
        )
        assertEquals(emptyList(), bout.signals)
        assertTrue(
            bout.bout.shareText().endsWith(
                "No points (Red no hit, Blue no hit; Referee: Red 3, Blue no hit; Judge 1: Red no hit, Blue no hit; Judge 2: Red no hit, Blue no hit)  ·  Red 0 – Blue 0",
            ),
        )
        // The point log gives the hits line too, for the calls under it.
        assertEquals(NO_HIT_ENTRY, bout.bout.entryText(entry))
    }

    @Test
    fun `under each way of scoring hits, an exchange combined to no hit reads and is announced as No points, and gives no signal`() {
        // Each way with the score both fencers start with.
        val ways = mapOf(
            Ruleset("Higher minus lower", hits = listOf(3, 2)) to 0,
            Ruleset("Both count", hits = listOf(3, 2), eachHitCounts = true) to 0,
            Ruleset("Health", hits = listOf(3, 2), hitPoints = true) to 10,
            Ruleset("Lower", hits = listOf(3, 2), lowerLoses = true) to 0,
        )
        for ((ruleset, score) in ways) {
            val bout = Refereeing(1, 2, ruleset = ruleset)
            bout.combineToNoHit()

            assertEquals(NO_HIT_ENTRY, bout.bout.entryText(bout.bout.log.single()), ruleset.label)
            assertEquals(
                "3:00  No points (Red no hit, Blue no hit; Referee: Red 3, Blue no hit; Judge 1: Red no hit, Blue no hit; Judge 2: Red no hit, Blue no hit)  ·  Red $score – Blue $score",
                bout.bout.shareText().lines().last(),
                ruleset.label,
            )
            assertEquals(emptyList(), bout.signals, ruleset.label)

            bout.referee(RefereeAction.Undo)
            assertEquals(listOf("No points. Red $score, Blue $score", "Undone: No points. Red $score, Blue $score"), bout.said, ruleset.label)
        }
    }

    @Test
    fun `where each fencer's hit counts, an exchange combined to no hit that reaches the exchange limit is announced as No points, then the limit`() {
        val bout = Refereeing(1, 2, ruleset = Ruleset("Both count", hits = listOf(3, 2), eachHitCounts = true, exchangeLimit = 1, exchangeLimitOn = true))
        bout.combineToNoHit()

        assertEquals(listOf("No points. Red 0, Blue 0. Exchange limit reached"), bout.said)
        assertEquals(listOf(Signal.END_OF_BOUT), bout.signals)
    }

    @Test
    fun `where each fencer's hit counts, an exchange combined to no hit stored by v1_9 is brought back as No points, and is stored the same way now`() {
        // Written by v1.9, the first release with calls under every ruleset with hits.
        val settings = "180000000000 true 10 true CUSTOM false false false false 3,2 true 180000000000 true 10 true Both%20count STANDARD " +
            "false 0 3 false false false false 10 false 10 2 false 0 1 1 1 false 3 false false 3 false false -3 false"
        val exchange = "exchange 180000000000 0 0 - - 0 3 - 1 - - 2 - -"
        val stored = "$settings\n$settings\n180000000000 false false\n$exchange\n" +
            "ruleset 3,2 true 180000000000 true 10 true Both%20count 0 3 false 10 false 10 2 false 0 1 1 1 3 false false 3 false false -3 false"

        val back = Scoreboard(InMemoryBoutStore(stored)) {}.bout
        assertEquals(NO_HIT_ENTRY, back.entryText(back.log.single()))

        val bout = Refereeing(1, 2, ruleset = Ruleset("Both count", hits = listOf(3, 2), eachHitCounts = true))
        bout.combineToNoHit()
        assertEquals(bout.bout.log, back.log)
        assertEquals(listOf(exchange, exchange), listOf(back, bout.bout).map { it.toText().lines().single { line -> line.startsWith("exchange ") } })
    }

    @Test
    fun `the point log lists the referee's call first, then each judge's by number, and Share gives them in brackets`() {
        val bout = Refereeing(1, 2)
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(2, mapOf(Fencer.RED to 3, Fencer.BLUE to 2))
        bout.judge(1, mapOf(Fencer.RED to 3))

        bout.referee(RefereeAction.ConfirmExchange)

        val entry = bout.bout.log.single()
        assertEquals(listOf("Referee: Red 3, Blue no hit", "Judge 1: Red 3, Blue no hit", "Judge 2: Red 3, Blue 2"), entry.callLines())
        assertTrue(
            bout.bout.shareText().endsWith(
                "Red +3 (Red 3, Blue no hit; Referee: Red 3, Blue no hit; Judge 1: Red 3, Blue no hit; Judge 2: Red 3, Blue 2)  ·  Red 3 – Blue 0",
            ),
        )
    }

    @Test
    fun `with no judge connected an exchange has no calls, and the point log and Share show it as before`() {
        val bout = Refereeing()
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange)

        val entry = bout.bout.log.single()
        assertEquals(emptyMap(), entry.calls)
        assertEquals(emptyList(), entry.callLines())
        assertTrue(bout.bout.shareText().endsWith("Red +3 (Red 3, Blue no hit)  ·  Red 3 – Blue 0"))
    }

    @Test
    fun `the referee sees how many connected judges have sent a call, and not their hits`() {
        val bout = Refereeing(1, 2, 3)
        bout.judge(1, mapOf(Fencer.RED to 3))
        bout.judge(3, noHit)

        assertEquals(setOf(1, 2, 3), bout.bout.judges)
        assertEquals(setOf(1, 3), bout.bout.calls.keys)
        assertEquals(noHit, bout.bout.hits)
    }

    @Test
    fun `a sent call cannot change`() {
        val bout = Refereeing(1)
        bout.judge(1, mapOf(Fencer.RED to 3))
        bout.judge(1, mapOf(Fencer.BLUE to 2))

        assertEquals(mapOf(1 to mapOf(Fencer.RED to 3)), bout.bout.calls)
    }

    @Test
    fun `undo with hits entered leaves the judges' calls, and a double or a new bout drops them`() {
        val bout = Refereeing(1)
        bout.judge(1, mapOf(Fencer.RED to 3))
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 2), RefereeAction.Undo)
        assertEquals(setOf(1), bout.bout.calls.keys)

        bout.referee(RefereeAction.RecordDouble)
        assertEquals(emptyMap(), bout.bout.calls)

        bout.judge(1, mapOf(Fencer.RED to 3))
        bout.referee(RefereeAction.NewBout)
        assertEquals(emptyMap(), bout.bout.calls)
        assertEquals(setOf(1), bout.bout.judges)
    }

    @Test
    fun `undoing a confirmed exchange takes its calls with it`() {
        val bout = Refereeing(1)
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(1, mapOf(Fencer.RED to 3))
        bout.referee(RefereeAction.ConfirmExchange, RefereeAction.Undo)

        assertEquals(emptyList(), bout.bout.log)
        assertEquals(0, bout.bout.score(Fencer.RED))
        assertEquals(emptyMap(), bout.bout.calls)
    }

    @Test
    fun `a judge who leaves loses the call sent, and has none in the exchange`() {
        val bout = Refereeing(1, 2)
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(1, noHit)
        bout.judge(2, noHit)

        bout.referee(RefereeAction.ConnectJudges(setOf(2)), RefereeAction.ConfirmExchange)

        assertEquals(setOf(0, 2), bout.bout.log.single().calls.keys)
        // Two calls, 3 and no hit: neither is more than half, so the referee's.
        assertEquals(mapOf(Fencer.RED to 3), bout.bout.log.single().hits)
    }

    @Test
    fun `with every judge gone an exchange has no calls`() {
        val bout = Refereeing(1)
        bout.judge(1, noHit)
        bout.referee(RefereeAction.ConnectJudges(emptySet()), RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange)

        assertEquals(emptyMap(), bout.bout.log.single().calls)
        assertEquals(mapOf(Fencer.RED to 3), bout.bout.log.single().hits)
    }

    @Test
    fun `a call made before the referee ended the exchange does not count in the next one`() {
        val bout = Refereeing(1)
        val before = checkNotNull(judgedBout(bout.bout.judgeText())).handle(RefereeAction.EnterHit(Fencer.BLUE, 2)).state
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange)

        bout.referee(RefereeAction.SendCall(1, before.callText()))

        assertEquals(emptyMap(), bout.bout.calls)
    }

    @Test
    fun `a judge's device sees the exchange end at Confirm, a double and a new bout, and not at a deduction, a warning or an undo of hits`() {
        val bout = Refereeing(1)
        fun exchange() = checkNotNull(judgedBout(bout.bout.judgeText())).exchange
        val first = exchange()

        bout.referee(
            RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, doublesOn = true, warningsOn = true)),
            RefereeAction.EnterHit(Fencer.RED, 3),
            RefereeAction.Undo,
            RefereeAction.DeductPoint(Fencer.RED),
            RefereeAction.RecordWarning(Fencer.BLUE),
        )
        assertEquals(first, exchange())

        val seen = mutableSetOf(first)
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange)
        assertTrue(seen.add(exchange()))
        bout.referee(RefereeAction.RecordDouble)
        assertTrue(seen.add(exchange()))
        bout.referee(RefereeAction.NewBout)
        assertTrue(seen.add(exchange()))
    }

    @Test
    fun `past the point cap a judge can enter no hit and send no call`() {
        val bout = Refereeing(1)
        bout.referee(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, pointCap = 3)), RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange)
        val judged = checkNotNull(judgedBout(bout.bout.judgeText()))

        assertFalse(judged.hitsCanBeEntered)
        assertEquals(noHit, judged.handle(RefereeAction.EnterHit(Fencer.BLUE, 2)).state.hits)
        bout.referee(RefereeAction.SendCall(1, judged.callText()))
        assertEquals(emptyMap(), bout.bout.calls)
    }

    @Test
    fun `a call from a judge not connected, or text that is not a call, is not taken`() {
        val bout = Refereeing(1)
        val judged = checkNotNull(judgedBout(bout.bout.judgeText()))

        bout.referee(
            RefereeAction.SendCall(2, judged.callText()),
            RefereeAction.SendCall(1, ""),
            RefereeAction.SendCall(1, "${judged.exchange} 5 -"),
            RefereeAction.SendCall(1, "${judged.exchange} 3"),
        )

        assertEquals(emptyMap(), bout.bout.calls)
    }

    @Test
    fun `a bout brought back at the next launch lists each exchange's calls, and not the calls of the exchange in progress`() {
        val bout = Refereeing(1, 2)
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(1, noHit)
        bout.judge(2, noHit)
        bout.referee(RefereeAction.ConfirmExchange, RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(1, mapOf(Fencer.BLUE to 2))
        bout.judge(2, mapOf(Fencer.RED to 2))
        bout.referee(RefereeAction.ConfirmExchange)
        bout.judge(1, mapOf(Fencer.RED to 3))
        val log = bout.bout.log

        val back = Scoreboard(bout.store) {}.bout

        assertEquals(log, back.log)
        assertEquals(2, back.log.size)
        assertEquals(setOf(0, 1, 2), back.log[0].calls.keys)
        assertEquals(emptyMap(), back.calls)
        assertEquals(bout.bout.shareText(), back.shareText())
    }

    @Test
    fun `under Points only a judge's call is not taken`() {
        val bout = Refereeing(1)
        bout.referee(RefereeAction.ChangeSettings(Settings()))
        bout.judge(1, noHit)

        assertEquals(emptyMap(), bout.bout.calls)
        assertFalse(bout.bout.judgesCall)
    }

    @Test
    fun `in a bout under Points only, judges connected for the next bout's ruleset with hits make no calls`() {
        val bout = Refereeing()
        bout.referee(RefereeAction.ChangeSettings(Settings()), RefereeAction.AwardPoint(Fencer.RED))
        bout.referee(RefereeAction.ChangeSettings(bout.bout.nextSettings.copy(ruleset = Ruleset.NORDIC_3_2)), RefereeAction.ConnectJudges(setOf(1)))
        bout.judge(1, mapOf(Fencer.BLUE to 2))

        assertFalse(bout.bout.judgesCall)
        assertEquals(emptyMap(), bout.bout.calls)
    }

    @Test
    fun `under a custom ruleset with hits 4 and 1, the judge's zones are 4 and 1 and the call is taken`() {
        val bout = Refereeing(1, ruleset = Ruleset("Four one", hits = listOf(4, 1)))
        val judged = checkNotNull(judgedBout(bout.bout.judgeText()))

        bout.judge(1, mapOf(Fencer.RED to 4))

        assertEquals(listOf(4, 1), judged.settings.ruleset.hits)
        assertTrue(judged.judgesCall)
        assertEquals(mapOf(1 to mapOf(Fencer.RED to 4)), bout.bout.calls)
    }

    @Test
    fun `under higher hit minus lower, the referee's and two judges' Red 4, Blue 1 against one judge's Red 1, Blue 1 give Red three points`() {
        val bout = Refereeing(1, 2, 3, ruleset = Ruleset("Four one", hits = listOf(4, 1)))
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 4), RefereeAction.EnterHit(Fencer.BLUE, 1))
        bout.judge(1, mapOf(Fencer.RED to 4, Fencer.BLUE to 1))
        bout.judge(2, mapOf(Fencer.RED to 4, Fencer.BLUE to 1))
        bout.judge(3, mapOf(Fencer.RED to 1, Fencer.BLUE to 1))

        bout.referee(RefereeAction.ConfirmExchange)

        assertEquals(3, bout.bout.score(Fencer.RED))
        assertEquals(0, bout.bout.score(Fencer.BLUE))
        assertEquals(4, bout.bout.log.single().calls.size)
        assertEquals(listOf(Signal.RED_POINT), bout.signals)
    }

    @Test
    fun `under each fencer's hit counts, a combined Red 3, Blue 2 is one entry for both, with Red's signal, then Blue's`() {
        val bout = Refereeing(1, 2, ruleset = Ruleset("Both count", hits = listOf(3, 2), eachHitCounts = true))
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(1, mapOf(Fencer.RED to 3, Fencer.BLUE to 2))
        bout.judge(2, mapOf(Fencer.RED to 3, Fencer.BLUE to 2))

        bout.referee(RefereeAction.ConfirmExchange)

        val entry = bout.bout.log.single()
        assertEquals("Red +3, Blue +2", entry.label())
        assertEquals(listOf("Referee: Red 3, Blue no hit", "Judge 1: Red 3, Blue 2", "Judge 2: Red 3, Blue 2"), entry.callLines())
        assertEquals(listOf(Signal.RED_POINT, Signal.BLUE_POINT), bout.signals)
        assertTrue(bout.bout.shareText().endsWith("Red +3, Blue +2 (Red 3, Blue 2; Referee: Red 3, Blue no hit; Judge 1: Red 3, Blue 2; Judge 2: Red 3, Blue 2)  ·  Red 3 – Blue 2"))

        bout.referee(RefereeAction.Undo)
        assertEquals(emptyList(), bout.bout.log)
    }

    @Test
    fun `under hit points, a combined hit is taken from the other fencer, and the judge sees the hit points left`() {
        val bout = Refereeing(1, 2, ruleset = Ruleset("Health", hits = listOf(3, 2), hitPoints = true))
        bout.referee(RefereeAction.EnterHit(Fencer.BLUE, 2))
        bout.judge(1, mapOf(Fencer.RED to 3))
        bout.judge(2, mapOf(Fencer.RED to 3))

        bout.referee(RefereeAction.ConfirmExchange)

        assertEquals(10, bout.bout.score(Fencer.RED))
        assertEquals(7, bout.bout.score(Fencer.BLUE))
        assertEquals(7, checkNotNull(judgedBout(bout.bout.judgeText())).score(Fencer.BLUE))
    }

    @Test
    fun `under hit points, with a fencer at none a judge can enter no hit and send no call`() {
        val bout = Refereeing(1, ruleset = Ruleset("Health", hits = listOf(3, 2), hitPoints = true, pointCap = 3))
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange)
        val judged = checkNotNull(judgedBout(bout.bout.judgeText()))

        assertEquals(0, judged.score(Fencer.BLUE))
        assertFalse(judged.hitsCanBeEntered)
        assertEquals(noHit, judged.handle(RefereeAction.EnterHit(Fencer.RED, 2)).state.hits)
        bout.referee(RefereeAction.SendCall(1, judged.callText()))
        assertEquals(emptyMap(), bout.bout.calls)
    }

    @Test
    fun `where the lower hit loses the difference, a combined Red 3, Blue 2 takes one from Blue`() {
        val bout = Refereeing(1, 2, ruleset = Ruleset("Lower", hits = listOf(3, 2), lowerLoses = true, belowZero = true))
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(1, mapOf(Fencer.RED to 3, Fencer.BLUE to 2))
        bout.judge(2, mapOf(Fencer.RED to 3, Fencer.BLUE to 2))

        bout.referee(RefereeAction.ConfirmExchange)

        assertEquals(0, bout.bout.score(Fencer.RED))
        assertEquals(-1, bout.bout.score(Fencer.BLUE))
        assertEquals(listOf(Signal.RED_POINT), bout.signals)
    }

    @Test
    fun `an exchange with calls counts toward the exchange limit, after which a judge can enter no hit`() {
        val bout = Refereeing(1, ruleset = Ruleset("One exchange", hits = listOf(3, 2), exchangeLimit = 1, exchangeLimitOn = true))
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(1, mapOf(Fencer.RED to 3))

        bout.referee(RefereeAction.ConfirmExchange)
        val judged = checkNotNull(judgedBout(bout.bout.judgeText()))

        assertEquals(listOf(Signal.RED_POINT, Signal.END_OF_BOUT), bout.signals)
        assertFalse(judged.hitsCanBeEntered)
        bout.referee(RefereeAction.SendCall(1, judged.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state.callText()))
        assertEquals(emptyMap(), bout.bout.calls)
    }

    @Test
    fun `at the double limit a judge can enter no hit`() {
        val bout = Refereeing(1, ruleset = Ruleset("One double", hits = listOf(3, 2), doubleLimit = 1, doubleLimitOn = true))

        bout.referee(RefereeAction.RecordDouble)

        assertFalse(checkNotNull(judgedBout(bout.bout.judgeText())).hitsCanBeEntered)
    }

    @Test
    fun `judges can connect under a ruleset with hits, and not under Points only or in simple mode`() {
        val bout = Refereeing(1, 2)
        assertTrue(bout.bout.judgesCanConnect)

        bout.referee(RefereeAction.SaveRuleset(Ruleset("Four one", hits = listOf(4, 1))))
        assertTrue(bout.bout.judgesCanConnect)
        assertEquals(setOf(1, 2), bout.bout.judges)

        bout.referee(RefereeAction.ChangeSettings(bout.bout.nextSettings.copy(simpleModeOn = true)))
        assertFalse(bout.bout.judgesCanConnect)

        bout.referee(RefereeAction.ChangeSettings(bout.bout.nextSettings.copy(simpleModeOn = false, ruleset = Ruleset.POINTS_ONLY)))
        assertFalse(bout.bout.judgesCanConnect)
    }

    @Test
    fun `an edit of the chosen custom ruleset that keeps hits keeps judges, and one to Points or deleting it does not`() {
        val four = Ruleset("Four one", hits = listOf(4, 1))
        val bout = Refereeing(1, ruleset = four)

        val eachCounts = four.withWay(Way.EACH_HIT_COUNTS)
        bout.referee(RefereeAction.SaveRuleset(eachCounts, replacing = four))
        assertTrue(bout.bout.judgesCanConnect)

        val points = eachCounts.enteringPoints()
        bout.referee(RefereeAction.SaveRuleset(points, replacing = eachCounts))
        assertFalse(bout.bout.judgesCanConnect)

        bout.referee(RefereeAction.SaveRuleset(four, replacing = points), RefereeAction.DeleteRuleset(four))
        assertFalse(bout.bout.judgesCanConnect)
    }

    @Test
    fun `before the bout has begun, another ruleset with hits that scores differently drops the calls and ends the exchange on the judges' devices`() {
        val bout = Refereeing(1)
        bout.judge(1, mapOf(Fencer.RED to 3))
        val before = checkNotNull(judgedBout(bout.bout.judgeText())).exchange

        bout.referee(RefereeAction.SaveRuleset(Ruleset("Four one", hits = listOf(4, 1))))

        assertEquals(emptyMap(), bout.bout.calls)
        assertTrue(checkNotNull(judgedBout(bout.bout.judgeText())).exchange != before)
    }

    @Test
    fun `an undo back to a bout not begun under another ruleset with hits drops the calls made under the old one`() {
        val bout = Refereeing(1, 2)
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange, RefereeAction.SaveRuleset(Ruleset("Four one", hits = listOf(4, 1))))
        bout.judge(1, mapOf(Fencer.BLUE to 2))
        bout.judge(2, mapOf(Fencer.BLUE to 2))

        bout.referee(RefereeAction.Undo, RefereeAction.EnterHit(Fencer.RED, 1), RefereeAction.ConfirmExchange)

        assertEquals(mapOf(Fencer.RED to 1), bout.bout.log.single().hits)
        assertEquals(setOf(REFEREE), bout.bout.log.single().calls.keys)
    }

    @Test
    fun `after a warning that cost a point at the point cap, a judge can still enter no hit`() {
        val bout = Refereeing(1, ruleset = Ruleset("Costly", hits = listOf(3, 2), pointCap = 3, warningCostOn = true))
        bout.referee(RefereeAction.ChangeSettings(bout.bout.nextSettings.copy(warningsOn = true)))
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange, RefereeAction.RecordWarning(Fencer.RED), RefereeAction.RecordWarning(Fencer.RED))

        assertEquals(2, bout.bout.score(Fencer.RED))
        assertFalse(bout.bout.hitsCanBeEntered)
        assertFalse(checkNotNull(judgedBout(bout.bout.judgeText())).hitsCanBeEntered)
    }

    @Test
    fun `after a change to another ruleset with hits, the next bout's judges call under it`() {
        val bout = Refereeing(1)
        bout.referee(RefereeAction.SaveRuleset(Ruleset("Four one", hits = listOf(4, 1))), RefereeAction.NewBout)
        bout.judge(1, mapOf(Fencer.RED to 4))

        assertEquals(setOf(1), bout.bout.judges)
        assertEquals(mapOf(1 to mapOf(Fencer.RED to 4)), bout.bout.calls)
    }
}
