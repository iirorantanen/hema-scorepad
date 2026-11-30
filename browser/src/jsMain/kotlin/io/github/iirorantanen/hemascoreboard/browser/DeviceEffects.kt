package io.github.iirorantanen.hemascoreboard.browser

import io.github.iirorantanen.hemascoreboard.bout.Signal
import kotlinx.browser.document
import kotlinx.browser.window

// The Android app's timings (its DeviceEffects.kt).
private const val PULSE_MS = 120
private const val GAP_MS = 150
private const val LAST_EXCHANGE_MS = 1000
private const val END_OF_BOUT_PULSE_MS = 400

// Longer than the gap inside a Blue point, so Red then Blue does not feel like Blue then Red.
private const val BETWEEN_SIGNALS_MS = 400

/**
 * One pulse for a Red point, two for a Blue point, three for a deduction, one long vibration for the last exchange,
 * three medium pulses for the end of the bout.
 * Timings alternate on, off, on.
 */
private fun Signal.timings(): Array<Int> = when (this) {
    Signal.RED_POINT -> arrayOf(PULSE_MS)
    Signal.BLUE_POINT -> arrayOf(PULSE_MS, GAP_MS, PULSE_MS)
    Signal.DEDUCTION -> arrayOf(PULSE_MS, GAP_MS, PULSE_MS, GAP_MS, PULSE_MS)
    Signal.LAST_EXCHANGE -> arrayOf(LAST_EXCHANGE_MS)
    Signal.END_OF_BOUT -> arrayOf(END_OF_BOUT_PULSE_MS, GAP_MS, END_OF_BOUT_PULSE_MS, GAP_MS, END_OF_BOUT_PULSE_MS)
}

// Signals given close together play one after another. Three wait behind the one playing:
// enough for a double that reaches the point cap, and a mash does not vibrate long after the last tap.
// The oldest waiting gives way, so the end-of-bout signal, always the newest of its burst, still plays.
private const val MOST_WAITING = 3
private val waiting = ArrayDeque<Pair<Signal, () -> Boolean>>()
private var playing = false

/**
 * Gives a signal as vibration, where the browser has a vibration interface, and as a flash while [flashOn] when it starts.
 * Where the browser has no vibration interface the flash plays alone, or nothing does.
 */
fun play(signal: Signal, flashOn: () -> Boolean) {
    if (waiting.size == MOST_WAITING) waiting.removeFirst()
    waiting.addLast(signal to flashOn)
    if (!playing) playNext()
}

/** Plays each signal to its end before the next. A vibration started while another plays would replace it. */
private fun playNext() {
    val next = waiting.removeFirstOrNull()
    playing = next != null
    if (next == null) return
    val (signal, flashOn) = next
    val timings = signal.timings()
    // Asked for with the flash on too.
    if (window.navigator.asDynamic().vibrate != undefined) window.navigator.vibrate(timings)
    // The flash follows the vibration's rhythm, so at most three flashes fit in a second (WCAG 2.3.1):
    // a timing change must keep that. A point flashes once, as one pulse: the half's colour says whose point.
    if (flashOn()) {
        val pulses = if (signal.fencer != null) 1 else timings.size
        var at = 0
        timings.take(pulses).forEachIndexed { i, ms ->
            if (i % 2 == 0) {
                window.setTimeout({ light(signal) }, at)
                window.setTimeout({ light(null) }, at + ms)
            }
            at += ms
        }
    }
    window.setTimeout(::playNext, timings.sum() + BETWEEN_SIGNALS_MS)
}

/** Shows [signal]'s flash in index.html, over the half of the fencer whose point it is or the whole display, or puts it out for null. */
private fun light(signal: Signal?) {
    document.querySelector(".flash")?.classList?.remove("flash")
    if (signal == null) return
    // The ids of the halves in index.html are the fencers' names.
    val lit = signal.fencer?.let { document.getElementById(it.name.lowercase()) } ?: document.querySelector("main")
    lit?.classList?.add("flash")
}

/**
 * Keeps the screen awake while the page is visible, where the browser has a wake lock. Where it has none, the screen may lock.
 * The referee watches the fencers, not the display: it must not dim or lock while the scoreboard is in front.
 */
fun keepScreenAwake() {
    // The browser may refuse, in battery saver for example, and refuses a hidden page. The scoreboard works either way.
    fun request() = window.navigator.asDynamic().wakeLock?.request("screen")?.catch { }
    request()
    // The browser releases the wake lock when the page is hidden, so every return to the page asks again.
    document.addEventListener("visibilitychange", { request() })
}
