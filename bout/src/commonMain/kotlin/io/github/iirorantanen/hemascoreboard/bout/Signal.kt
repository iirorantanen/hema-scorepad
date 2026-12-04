package io.github.iirorantanen.hemascoreboard.bout

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Something the referee should be told about, without looking at the screen.
 * [fencer] is the fencer whose point it tells of, whose half its flash lights; for the rest the flash lights the whole display.
 */
enum class Signal(val fencer: Fencer? = null) { RED_POINT(Fencer.RED), BLUE_POINT(Fencer.BLUE), DEDUCTION, LAST_EXCHANGE, END_OF_BOUT, DOUBLE }

private val PULSE = 120.milliseconds
private val GAP = 150.milliseconds
private val LAST_EXCHANGE_PULSE = 1000.milliseconds
private val MEDIUM_PULSE = 400.milliseconds

/**
 * The signal's rhythm: the length of each pulse and of each gap between two pulses, alternating, a pulse first and last.
 * One pulse for a Red point, two for a Blue point, three for a deduction, one long pulse for the last exchange,
 * three medium pulses for the end of the bout, two medium pulses for a double.
 */
val Signal.rhythm: List<Duration> get() = when (this) {
    Signal.RED_POINT -> listOf(PULSE)
    Signal.BLUE_POINT -> listOf(PULSE, GAP, PULSE)
    Signal.DEDUCTION -> listOf(PULSE, GAP, PULSE, GAP, PULSE)
    Signal.LAST_EXCHANGE -> listOf(LAST_EXCHANGE_PULSE)
    Signal.END_OF_BOUT -> listOf(MEDIUM_PULSE, GAP, MEDIUM_PULSE, GAP, MEDIUM_PULSE)
    Signal.DOUBLE -> listOf(MEDIUM_PULSE, GAP, MEDIUM_PULSE)
}

/**
 * How many of the rhythm's pulses, from the first, the flash shows. A point flashes once, as one pulse:
 * the half's colour says whose point. The rest flash every pulse.
 */
val Signal.flashedPulses: Int get() = if (fencer != null) 1 else (rhythm.size + 1) / 2

/**
 * Whether the signal also plays from the speaker, one tone per pulse, while the sound is on. Only the two that concern
 * the whole bout: a tone for a point would announce the referee's call before the referee does.
 */
val Signal.sounded: Boolean get() = this == Signal.LAST_EXCHANGE || this == Signal.END_OF_BOUT

/**
 * The pause after a signal's rhythm before the next signal waiting starts.
 * Longer than the gap inside a Blue point, so Red then Blue does not feel like Blue then Red.
 */
val BETWEEN_SIGNALS = 400.milliseconds
