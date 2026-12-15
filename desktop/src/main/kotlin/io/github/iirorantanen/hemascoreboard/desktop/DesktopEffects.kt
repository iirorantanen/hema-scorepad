package io.github.iirorantanen.hemascoreboard.desktop

import io.github.iirorantanen.hemascoreboard.DeviceEffects
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import kotlin.math.PI
import kotlin.math.sin

internal const val RATE = 44_100

/** The signal tone for [milliseconds], as one channel of 16-bit samples at [RATE] a second, low byte first: 941 and 1336 Hz, each at a quarter of full scale. */
internal fun toneSamples(milliseconds: Int): ByteArray {
    val samples = ByteArray(RATE * milliseconds / 1000 * 2)
    for (i in 0 until samples.size / 2) {
        val t = 2 * PI * i / RATE
        val sample = ((sin(941 * t) + sin(1336 * t)) * 0.25 * Short.MAX_VALUE).toInt()
        samples[2 * i] = sample.toByte()
        samples[2 * i + 1] = (sample shr 8).toByte()
    }
    return samples
}

/** The sound of a signal on a computer, which has no vibration: the two pitches the other versions play, from the default output. */
class DesktopEffects : DeviceEffects {
    private var clip: Clip? = null

    override fun vibrate(timings: LongArray) = Unit

    // A computer with no sound output plays none, and the signal goes on without its sound.
    override fun tone(milliseconds: Int) {
        runCatching {
            val samples = toneSamples(milliseconds)
            release()
            clip = AudioSystem.getClip().apply {
                open(AudioFormat(RATE.toFloat(), 16, 1, true, false), samples, 0, samples.size)
                start()
            }
        }
    }

    override fun release() {
        clip?.close()
        clip = null
    }
}
