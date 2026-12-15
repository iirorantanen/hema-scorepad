package io.github.iirorantanen.hemascoreboard

import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator

// Without a usage, Android treats a vibration of one pulse as touch feedback and drops it while that setting is off.
// Alarm is the usage that plays with touch feedback off and with the ringer silent.
// AudioAttributes carries the usage back to API 26; VibrationAttributes would need a branch at API 33 (ADR 0003).
private val SIGNAL_USAGE = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()

// A steady tone of two pitches for as long as asked; the browser version plays the same two pitches (941 and 1336 Hz).
private const val SIGNAL_TONE = ToneGenerator.TONE_DTMF_0

/** The vibration and the sound of a signal on an Android device. */
class AndroidEffects(private val vibrator: Vibrator?) : DeviceEffects {
    // Made at the first sounded signal, and asked for again at the next while Android refuses it for want of audio;
    // a refused signal plays without its sound.
    private var tones: ToneGenerator? = null

    @Suppress("DEPRECATION") // deprecated at API 33, and the only overload that takes a usage at API 26
    override fun vibrate(timings: LongArray) {
        vibrator?.vibrate(VibrationEffect.createWaveform(timings, -1), SIGNAL_USAGE)
    }

    override fun tone(milliseconds: Int) {
        // The media stream: the sound plays on silent, at the media volume.
        if (tones == null) tones = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, ToneGenerator.MAX_VOLUME) }.getOrNull()
        tones?.startTone(SIGNAL_TONE, milliseconds)
    }

    override fun release() {
        tones?.release()
    }
}
