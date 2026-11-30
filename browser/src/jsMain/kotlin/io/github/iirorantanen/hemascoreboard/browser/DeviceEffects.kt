package io.github.iirorantanen.hemascoreboard.browser

import io.github.iirorantanen.hemascoreboard.bout.BETWEEN_SIGNALS
import io.github.iirorantanen.hemascoreboard.bout.Signal
import io.github.iirorantanen.hemascoreboard.bout.flashedPulses
import io.github.iirorantanen.hemascoreboard.bout.rhythm
import kotlinx.browser.document
import kotlinx.browser.window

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
    // The browser's timings alternate on, off, on: the rhythm as it is.
    val timings = signal.rhythm.map { it.inWholeMilliseconds.toInt() }.toTypedArray()
    // Asked for with the flash on too.
    if (window.navigator.asDynamic().vibrate != undefined) window.navigator.vibrate(timings)
    // The flash follows the vibration's rhythm. Timing i = 2k is pulse k.
    if (flashOn()) {
        var at = 0
        timings.forEachIndexed { i, ms ->
            if (i % 2 == 0 && i / 2 < signal.flashedPulses) {
                window.setTimeout({ light(signal) }, at)
                window.setTimeout({ light(null) }, at + ms)
            }
            at += ms
        }
    }
    window.setTimeout(::playNext, timings.sum() + BETWEEN_SIGNALS.inWholeMilliseconds.toInt())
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
