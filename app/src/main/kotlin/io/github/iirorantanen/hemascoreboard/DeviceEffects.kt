package io.github.iirorantanen.hemascoreboard

import android.media.AudioAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import io.github.iirorantanen.hemascoreboard.bout.BETWEEN_SIGNALS
import io.github.iirorantanen.hemascoreboard.bout.Signal
import io.github.iirorantanen.hemascoreboard.bout.flashedPulses
import io.github.iirorantanen.hemascoreboard.bout.rhythm
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.delay

// Without a usage, Android treats a vibration of one pulse as touch feedback and drops it while that setting is off.
// Alarm is the usage that plays with touch feedback off and with the ringer silent.
// AudioAttributes carries the usage back to API 26; VibrationAttributes would need a branch at API 33 (ADR 0003).
private val SIGNAL_USAGE = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()

/**
 * Plays each signal to its end before the next, as a vibration and, while [flashOn], as a flash: [light] gets the
 * signal while its flash shows and null between. A vibration started while another plays replaces it.
 */
suspend fun play(signals: ReceiveChannel<Signal>, vibrator: Vibrator?, flashOn: () -> Boolean, light: (Signal?) -> Unit) {
    for (signal in signals) {
        // Android's timings alternate off, on, off, on: the rhythm, after no wait.
        val timings = (listOf(0L) + signal.rhythm.map { it.inWholeMilliseconds }).toLongArray()
        // Asked for with the flash on too. Where the device has vibration switched off or no motor, nothing plays.
        @Suppress("DEPRECATION") // deprecated at API 33, and the only overload that takes a usage at API 26
        vibrator?.vibrate(VibrationEffect.createWaveform(timings, -1), SIGNAL_USAGE)
        val flash = flashOn()
        // The flash follows the vibration's rhythm. Timing i = 2k + 1 is pulse k.
        timings.forEachIndexed { i, ms ->
            light(signal.takeIf { flash && i % 2 == 1 && i / 2 < signal.flashedPulses })
            delay(ms)
        }
        light(null)
        delay(BETWEEN_SIGNALS)
    }
}
