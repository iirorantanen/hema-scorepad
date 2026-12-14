package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** When each flash starts, for signals played one after another as a mash of taps gives them. */
private fun flashStarts(signals: List<Signal>): List<Duration> {
    var start = Duration.ZERO
    return signals.flatMap { signal ->
        // A pulse k starts after the k pulses and k gaps before it.
        val starts = (0 until signal.flashedPulses).map { k -> start + signal.rhythm.take(2 * k).fold(Duration.ZERO, Duration::plus) }
        start += signal.rhythm.fold(Duration.ZERO, Duration::plus) + BETWEEN_SIGNALS
        starts
    }
}

class SignalTest {
    @Test
    fun `a Red point is one pulse, a Blue point two, a deduction three, the last exchange one, the end of the bout three, a double two and the end of the injury break two`() {
        val pulses = Signal.entries.associateWith { (it.rhythm.size + 1) / 2 }

        assertEquals(
            mapOf(Signal.RED_POINT to 1, Signal.BLUE_POINT to 2, Signal.DEDUCTION to 3, Signal.LAST_EXCHANGE to 1, Signal.END_OF_BOUT to 3, Signal.DOUBLE to 2, Signal.END_OF_INJURY_BREAK to 2),
            pulses,
        )
    }

    @Test
    fun `a double is two pulses, each as long as a pulse of the end of the bout, with the usual gap`() {
        val endOfBout = Signal.END_OF_BOUT.rhythm

        assertEquals(endOfBout.take(3), Signal.DOUBLE.rhythm)
    }

    @Test
    fun `a point flashes once, every other signal flashes each pulse`() {
        val flashes = Signal.entries.associateWith { it.flashedPulses }

        assertEquals(
            mapOf(Signal.RED_POINT to 1, Signal.BLUE_POINT to 1, Signal.DEDUCTION to 3, Signal.LAST_EXCHANGE to 1, Signal.END_OF_BOUT to 3, Signal.DOUBLE to 2, Signal.END_OF_INJURY_BREAK to 2),
            flashes,
        )
    }

    @Test
    fun `only the last exchange, the end of the bout and the end of the injury break carry a sound`() {
        val sounded = Signal.entries.filter { it.sounded }

        assertEquals(listOf(Signal.LAST_EXCHANGE, Signal.END_OF_BOUT, Signal.END_OF_INJURY_BREAK), sounded)
    }

    @Test
    fun `the pause between two signals is longer than any gap inside one, so Red then Blue does not feel like Blue then Red`() {
        val longestGap = Signal.entries.flatMap { it.rhythm.filterIndexed { i, _ -> i % 2 == 1 } }.max()

        assertTrue(BETWEEN_SIGNALS > longestGap)
    }

    @Test
    fun `signals played one after another give no more than three flashes in any one second (WCAG 2_3_1)`() {
        // The shortest signal and its pause last over half a second, so a second touches at most three signals in a row.
        val runs = Signal.entries.flatMap { a -> Signal.entries.flatMap { b -> Signal.entries.map { c -> listOf(a, b, c) } } }

        runs.forEach { run ->
            val starts = flashStarts(run)
            val most = starts.maxOf { from -> starts.count { it >= from && it < from + 1.seconds } }
            assertTrue(most <= 3, "$most flashes in one second for $run")
        }
    }
}
