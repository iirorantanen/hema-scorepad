package io.github.iirorantanen.hemascoreboard

import io.github.iirorantanen.hemascoreboard.bout.BETWEEN_SIGNALS
import io.github.iirorantanen.hemascoreboard.bout.Signal
import io.github.iirorantanen.hemascoreboard.bout.SignalQueue
import io.github.iirorantanen.hemascoreboard.bout.flashedPulses
import io.github.iirorantanen.hemascoreboard.bout.rhythm
import io.github.iirorantanen.hemascoreboard.bout.sounded
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.delay

/** What gives a signal on a device besides the flash: the vibration and the sound of the Android app, the sound of the desktop app. */
interface DeviceEffects {
    /** Starts a vibration of [timings], which alternate off, on, off, on, in milliseconds. One started while another plays replaces it. */
    fun vibrate(timings: LongArray)

    /** Starts the tone of a sounded signal, a steady tone of two pitches (941 and 1336 Hz), for [milliseconds]. */
    fun tone(milliseconds: Int)

    /** Frees what the tone holds, when the player ends. */
    fun release()
}

/**
 * At each [wake], plays the [signals] from the one playing until none waits, each to its end before the next, as a
 * vibration, while [flashOn] as a flash, and while [soundOn] as a sound for the [sounded] signals: [light] gets the
 * signal while its flash shows and null between.
 */
suspend fun play(
    signals: SignalQueue,
    wake: ReceiveChannel<Unit>,
    effects: DeviceEffects,
    flashOn: () -> Boolean,
    soundOn: () -> Boolean,
    light: (Signal?) -> Unit,
) {
    try {
        for (woken in wake) {
            // The sequence asks for the next signal only once the one before has played.
            generateSequence(signals.playing) { signals.next() }.forEach { signal ->
                // The timings alternate off, on, off, on: the rhythm, after no wait.
                val timings = (listOf(0L) + signal.rhythm.map { it.inWholeMilliseconds }).toLongArray()
                // Asked for with the flash on too. Where the device has vibration switched off or no motor, nothing plays.
                effects.vibrate(timings)
                val flash = flashOn()
                val sound = soundOn() && signal.sounded
                // The flash and the sound follow the vibration's rhythm. Timing i = 2k + 1 is pulse k.
                timings.forEachIndexed { i, ms ->
                    light(signal.takeIf { flash && i % 2 == 1 && i / 2 < signal.flashedPulses })
                    if (sound && i % 2 == 1) effects.tone(ms.toInt())
                    delay(ms)
                }
                light(null)
                delay(BETWEEN_SIGNALS)
            }
        }
    } finally {
        effects.release()
    }
}
