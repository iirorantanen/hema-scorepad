package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals

/** The signal playing and each one after it, in the order they play, each played to its end before the next. */
private fun SignalQueue.played(): List<Signal> = generateSequence(playing) { next() }.toList()

class SignalQueueTest {
    @Test
    fun `a fast run of signals given while one plays plays the first and then the three newest, in order`() {
        val queue = SignalQueue()
        val run = listOf(Signal.RED_POINT, Signal.BLUE_POINT, Signal.DEDUCTION, Signal.DOUBLE, Signal.RED_POINT, Signal.LAST_EXCHANGE)

        val startsAtOnce = run.map { queue.give(it) }

        assertEquals(listOf(true, false, false, false, false, false), startsAtOnce)
        assertEquals(listOf(Signal.RED_POINT, Signal.DOUBLE, Signal.RED_POINT, Signal.LAST_EXCHANGE), queue.played())
        assertEquals(true, queue.give(Signal.BLUE_POINT))
    }

    @Test
    fun `the end-of-bout signal of an exchange in which both fencers gain and the point cap is reached still plays when other signals wait`() {
        val queue = SignalQueue()
        val scoreboard = Scoreboard(storeOutOfSimpleMode()) { queue.give(it) }
        scoreboard.handle(RefereeAction.SaveRuleset(Ruleset("Each counts", hits = listOf(3, 2), eachHitCounts = true, pointCap = 5)))
        scoreboard.handle(RefereeAction.ToggleTimer)
        fun exchange(red: Int, blue: Int) {
            scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, red))
            scoreboard.handle(RefereeAction.EnterHit(Fencer.BLUE, blue))
            scoreboard.handle(RefereeAction.ConfirmExchange)
        }

        // Red's point plays and Blue's waits; then 3 against 3 takes both past the point cap of 5.
        exchange(3, 2)
        exchange(3, 3)

        assertEquals(listOf(Signal.RED_POINT, Signal.RED_POINT, Signal.BLUE_POINT, Signal.END_OF_BOUT), queue.played())
    }
}
