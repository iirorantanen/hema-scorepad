package io.github.iirorantanen.hemascoreboard.desktop

/**
 * Says which presses of the full-screen key switch the window: one per press. A press while the key is down is a repeat, and
 * so is one at the moment of its release, which on Linux is how a held key repeats. Times are the key events' own, in ms.
 */
class FullScreenKey {
    private var down = false
    private var releasedAt: Long? = null

    /** Whether this press switches the window. */
    fun press(at: Long): Boolean {
        val repeat = down || releasedAt?.let { at - it < REPEAT_MILLIS } == true
        down = true
        return !repeat
    }

    fun release(at: Long) {
        down = false
        releasedAt = at
    }

    /** Another window in front gets the release: the next press switches. */
    fun clear() {
        down = false
        releasedAt = null
    }
}
