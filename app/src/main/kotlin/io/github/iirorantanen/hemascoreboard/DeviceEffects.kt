package io.github.iirorantanen.hemascoreboard

import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import io.github.iirorantanen.hemascoreboard.bout.BETWEEN_SIGNALS
import io.github.iirorantanen.hemascoreboard.bout.Signal
import io.github.iirorantanen.hemascoreboard.bout.SignalQueue
import io.github.iirorantanen.hemascoreboard.bout.flashedPulses
import io.github.iirorantanen.hemascoreboard.bout.rhythm
import io.github.iirorantanen.hemascoreboard.bout.sounded
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.delay

// Without a usage, Android treats a vibration of one pulse as touch feedback and drops it while that setting is off.
// Alarm is the usage that plays with touch feedback off and with the ringer silent.
// AudioAttributes carries the usage back to API 26; VibrationAttributes would need a branch at API 33 (ADR 0003).
private val SIGNAL_USAGE = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()

// A steady tone of two pitches for as long as asked; the browser version plays the same two pitches (941 and 1336 Hz).
private const val SIGNAL_TONE = ToneGenerator.TONE_DTMF_0

/**
 * At each [wake], plays the [signals] from the one playing until none waits, each to its end before the next, as a
 * vibration, while [flashOn] as a flash, and while [soundOn] as a sound for the [sounded] signals: [light] gets the
 * signal while its flash shows and null between.
 * A vibration started while another plays replaces it.
 */
suspend fun play(
    signals: SignalQueue,
    wake: ReceiveChannel<Unit>,
    vibrator: Vibrator?,
    flashOn: () -> Boolean,
    soundOn: () -> Boolean,
    light: (Signal?) -> Unit,
) {
    // Made at the first sounded signal, and asked for again at the next while Android refuses it for want of audio;
    // a refused signal plays without its sound.
    var tones: ToneGenerator? = null
    try {
        for (woken in wake) {
            // The sequence asks for the next signal only once the one before has played.
            generateSequence(signals.playing) { signals.next() }.forEach { signal ->
                // Android's timings alternate off, on, off, on: the rhythm, after no wait.
                val timings = (listOf(0L) + signal.rhythm.map { it.inWholeMilliseconds }).toLongArray()
                // Asked for with the flash on too. Where the device has vibration switched off or no motor, nothing plays.
                @Suppress("DEPRECATION") // deprecated at API 33, and the only overload that takes a usage at API 26
                vibrator?.vibrate(VibrationEffect.createWaveform(timings, -1), SIGNAL_USAGE)
                val flash = flashOn()
                val sound = soundOn() && signal.sounded
                // The media stream: the sound plays on silent, at the media volume.
                if (sound && tones == null) tones = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, ToneGenerator.MAX_VOLUME) }.getOrNull()
                // The flash and the sound follow the vibration's rhythm. Timing i = 2k + 1 is pulse k.
                timings.forEachIndexed { i, ms ->
                    light(signal.takeIf { flash && i % 2 == 1 && i / 2 < signal.flashedPulses })
                    if (sound && i % 2 == 1) tones?.startTone(SIGNAL_TONE, ms.toInt())
                    delay(ms)
                }
                light(null)
                delay(BETWEEN_SIGNALS)
            }
        }
    } finally {
        tones?.release()
    }
}
