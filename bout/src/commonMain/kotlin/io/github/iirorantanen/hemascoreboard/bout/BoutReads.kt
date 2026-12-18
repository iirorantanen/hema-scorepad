package io.github.iirorantanen.hemascoreboard.bout

/**
 * A judge's or spectator's device's requests to the scoreboard, one at a time, as a GATT client runs them (ADR 0043). It
 * reads [LINK_BOUT] once after subscribing, and again on [READ_TEXT] or a notification cut short. What it reads, and every
 * other notification, goes to [take] as the scoreboard sent it, but a read that is empty, or that a notification
 * overtook, changes nothing. A read wanted, or a judge's call made, while a request is on its way starts once it is back.
 * Where a read also comes as a notification ([readsNotify]), as in Chrome, the notifications during a read wait for it,
 * and the last of them with the read's value is the read itself. [startRead] starts a read, false where it did not start.
 */
class BoutReads(private val readsNotify: Boolean, private val startRead: () -> Boolean, private val take: (ByteArray) -> Unit) {
    private var reading = false
    private var writing = false
    private var readWanted = false
    private var overtaken = false
    private var call: (() -> Boolean)? = null
    private val held = mutableListOf<ByteArray>()

    /** The subscription to the bout succeeded. */
    fun subscribed() {
        readWanted = true
        next()
    }

    /** The scoreboard notified [value]. */
    fun notified(value: ByteArray) {
        if (reading && readsNotify) {
            held += value
        } else {
            if (reading) overtaken = true
            receive(value)
        }
        next()
    }

    /** Starts the write of the judge's call, [write], now or once the request on its way is back. [write] is false where it did not start. */
    fun call(write: () -> Boolean) {
        call = write
        next()
    }

    /** The read came back with [value], or null where it failed. */
    fun read(value: ByteArray?) {
        reading = false
        if (value != null && held.lastOrNull().contentEquals(value)) held.removeAt(held.lastIndex)
        val notifications = held.toList()
        held.clear()
        if (value != null && value.isNotEmpty() && !overtaken && notifications.isEmpty()) take(value)
        overtaken = false
        notifications.forEach(::receive)
        next()
    }

    /** The call's write came back. */
    fun wrote() {
        writing = false
        next()
    }

    private fun receive(value: ByteArray) {
        val text = value.decodeToString()
        // READ_TEXT, and a bout cut short, are none of these: each has the device read.
        val known = value.isEmpty() || text == JUDGES_FULL_TEXT || waitingCode(text) != null || judgedBout(text) != null
        if (known) take(value) else readWanted = true
    }

    private fun next() {
        if (reading || writing) return
        call?.let {
            call = null
            writing = it()
            if (writing) return
        }
        if (readWanted) {
            readWanted = false
            reading = startRead()
        }
    }
}
