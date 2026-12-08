package io.github.iirorantanen.hemascoreboard.browser

import io.github.iirorantanen.hemascoreboard.bout.BETWEEN_SIGNALS
import io.github.iirorantanen.hemascoreboard.bout.Signal
import io.github.iirorantanen.hemascoreboard.bout.flashedPulses
import io.github.iirorantanen.hemascoreboard.bout.rhythm
import io.github.iirorantanen.hemascoreboard.bout.sounded
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.Element
import org.w3c.dom.asList

// Signals given close together play one after another. Three wait behind the one playing:
// enough for a double that reaches the point cap, and a mash does not vibrate long after the last tap.
// The oldest waiting gives way, so the end-of-bout signal, always the newest of its burst, still plays.
private const val MOST_WAITING = 3

/** Whether the browser has a vibration interface. Safari on an iPhone has none. The settings' note on it uses this too. */
val canVibrate: Boolean get() = window.navigator.asDynamic().vibrate != undefined

/**
 * Gives a signal as vibration, where the browser has a vibration interface, as a flash while [flashOn] when it starts,
 * and as a sound while [soundOn] when it starts, for the [sounded] signals. Where the browser has no vibration interface
 * the flash and the sound play alone, or nothing does.
 */
class SignalPlayer(private val flashOn: () -> Boolean, private val soundOn: () -> Boolean) {
    private val waiting = ArrayDeque<Signal>()
    private var playing = false

    // Null until the first tap with the sound on.
    private var audio: dynamic = null

    init {
        // A browser starts audio only from a tap, and the last exchange comes from the bout timer, not a tap:
        // every tap with the sound on readies the audio for the signals after it, the tap that switches it on included.
        document.addEventListener("click", {
            if (soundOn()) {
                if (audio == null) {
                    // Safari otherwise mutes the page's audio with the ring/silent switch, where it lets a page choose.
                    val session = window.navigator.asDynamic().audioSession
                    if (session != undefined) session.type = "playback"
                    audio = js("new AudioContext()")
                }
                // A browser may refuse, during a phone call for example. The next tap asks again.
                audio.resume().catch { }
            } else if (audio != null) {
                // A running audio context keeps the audio output awake, which a sound switched off does not need.
                audio.suspend().catch { }
            }
        })
    }

    fun play(signal: Signal) {
        if (waiting.size == MOST_WAITING) waiting.removeFirst()
        waiting.addLast(signal)
        if (!playing) playNext()
    }

    /** Plays each signal to its end before the next. A vibration started while another plays would replace it. */
    private fun playNext() {
        val signal = waiting.removeFirstOrNull()
        playing = signal != null
        if (signal == null) return
        // The browser's timings alternate on, off, on: the rhythm as it is.
        val timings = signal.rhythm.map { it.inWholeMilliseconds.toInt() }.toTypedArray()
        // Asked for with the flash on too.
        if (canVibrate) window.navigator.vibrate(timings)
        // The flash and the sound follow the vibration's rhythm. Timing i = 2k is pulse k.
        val flash = flashOn()
        val sound = soundOn() && signal.sounded
        var at = 0
        timings.forEachIndexed { i, ms ->
            if (i % 2 == 0) {
                if (flash && i / 2 < signal.flashedPulses) {
                    window.setTimeout({ light(signal) }, at)
                    window.setTimeout({ light(null) }, at + ms)
                }
                if (sound) tone(at, ms)
            }
            at += ms
        }
        window.setTimeout(::playNext, timings.sum() + BETWEEN_SIGNALS.inWholeMilliseconds.toInt())
    }

    /** Plays the Android app's tone, from [from] ms on for [length] ms, on the audio clock. Nothing plays until a tap readies the audio. */
    private fun tone(from: Int, length: Int) {
        val audio = audio ?: return
        // The audio clock stands still while the context is not running, and a tone scheduled then would play late.
        if (audio.state != "running") return
        val start = audio.currentTime + from / 1000.0
        // Two pitches at full scale would clip together, so each plays at half.
        val half = audio.createGain()
        half.gain.value = 0.5
        half.connect(audio.destination)
        listOf(941, 1336).forEach { pitch ->
            val oscillator = audio.createOscillator()
            oscillator.frequency.value = pitch
            oscillator.connect(half)
            oscillator.start(start)
            oscillator.stop(start + length / 1000.0)
        }
    }
}

/** Shows [signal]'s flash in index.html, over the half of the fencer whose point it is or the whole display, or puts it out for null. */
private fun light(signal: Signal?) {
    document.querySelectorAll(".flash").asList().forEach { (it as Element).classList.remove("flash") }
    if (signal == null) return
    // A half is two parts in index.html: the score's, whose id is the fencer's name, and the zones'.
    val lit = signal.fencer?.name?.lowercase()?.let { listOf("#$it", "#$it-zones") } ?: listOf("main")
    lit.forEach { document.querySelector(it)?.classList?.add("flash") }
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
