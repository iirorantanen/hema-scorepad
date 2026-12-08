package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A Nordic 3–2 scoreboard, its signals, and [judges] connected. */
private class Refereeing(vararg judges: Int, val store: InMemoryBoutStore = InMemoryBoutStore()) {
    val signals = mutableListOf<Signal>()
    val scoreboard = Scoreboard(store) { signals += it }

    init {
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, doublesOn = true)))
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
}

private val noHit = emptyMap<Fencer, Int>()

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
        bout.referee(RefereeAction.EnterHit(Fencer.RED, 3))
        bout.judge(1, noHit)
        bout.judge(2, noHit)

        bout.referee(RefereeAction.ConfirmExchange)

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
        assertEquals(
            "3:00  No points\nHits: Red no hit, Blue no hit\nReferee: Red 3, Blue no hit\nJudge 1: Red no hit, Blue no hit\nJudge 2: Red no hit, Blue no hit",
            bout.bout.entryText(entry),
        )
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
    fun `in a bout under a custom ruleset with hits, judges connected for the next bout's Nordic 3–2 make no calls`() {
        val bout = Refereeing()
        bout.referee(RefereeAction.SaveRuleset(Ruleset("Same hits", hits = listOf(3, 2))), RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange)
        bout.referee(RefereeAction.ChangeSettings(bout.bout.nextSettings.copy(ruleset = Ruleset.NORDIC_3_2)), RefereeAction.ConnectJudges(setOf(1, 2)))
        bout.judge(1, mapOf(Fencer.BLUE to 2))
        bout.judge(2, mapOf(Fencer.BLUE to 2))
        assertEquals(emptyMap(), bout.bout.calls)

        bout.referee(RefereeAction.EnterHit(Fencer.RED, 2), RefereeAction.ConfirmExchange)

        assertFalse(bout.bout.judgesCall)
        assertEquals(mapOf(Fencer.RED to 2), bout.bout.log.last().hits)
        assertEquals(emptyMap(), bout.bout.log.last().calls)
    }
}
