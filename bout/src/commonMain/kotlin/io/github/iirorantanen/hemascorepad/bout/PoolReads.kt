package io.github.iirorantanen.hemascorepad.bout

/**
 * A joined scoreboard's requests to the scoreboard that hosts the tournament, one at a time, as a GATT client runs them
 * (ADR 0050). It reads [LINK_BOUT] once after subscribing and again on [READ_TEXT], as [BoutReads] does, and gives [take]
 * what it is told there. Told that a pool waits, it asks for each part in turn on [LINK_TOURNAMENT], a write and then a
 * read, and gives [takePool] the pool once every part arrived: one cut off on its way gives nothing. [startRead],
 * [startPartRead] and [startWrite] start a request, false where it did not start. A request that fails calls [fail], as
 * joining again then sorts out what each side has.
 */
class PoolReads(
    private val startRead: () -> Boolean,
    private val startPartRead: () -> Boolean,
    private val startWrite: (String) -> Boolean,
    private val take: (String) -> Unit,
    private val takePool: (String) -> Unit,
    private val fail: () -> Unit,
) {
    private enum class Request { READ, WRITE, ASK_PART, READ_PART }

    /** The request on its way, or null. */
    private var request: Request? = null
    private var subscribed = false
    private var readWanted = false
    private var overtaken = false
    private val writes = mutableListOf<String>()

    /** The pool on its way: its transfer, its count of parts and the parts so far. */
    private class Arriving(val transfer: Int, val count: Int, val parts: MutableList<String> = mutableListOf())

    private var arriving: Arriving? = null

    /** The transfer that arrived last: the host can still name it until it knows. */
    private var arrived: Int? = null
    private var misses = 0

    /** The subscription to [LINK_BOUT] succeeded. */
    fun subscribed() {
        subscribed = true
        readWanted = true
        next()
    }

    /** The host notified [value]. */
    fun notified(value: ByteArray) {
        val text = value.decodeToString()
        if (text == READ_TEXT) {
            readWanted = true
        } else {
            if (request == Request.READ) overtaken = true
            told(text)
        }
        next()
    }

    /** The read of [LINK_BOUT] came back with [value], or null where it failed. An empty one, or one a notification overtook, changes nothing. */
    fun read(value: ByteArray?) {
        if (value == null) return fail()
        request = null
        if (value.isNotEmpty() && !overtaken) told(value.decodeToString())
        overtaken = false
        next()
    }

    /** Writes [text], [hasPoolText] or [LEAVE_TEXT], now or once the requests before it are back. */
    fun write(text: String) {
        writes += text
        next()
    }

    /** The write on its way came back. */
    fun wrote(succeeded: Boolean) {
        if (!succeeded) return fail()
        val asked = request == Request.ASK_PART
        request = null
        if (asked) start(Request.READ_PART, startPartRead) else next()
    }

    /** The read of the part asked for came back with [value], or null where it failed. */
    fun partRead(value: ByteArray?) {
        if (value == null) return fail()
        request = null
        arriving?.let { pool ->
            val text = value.decodeToString()
            val head = "${pool.transfer} ${pool.parts.size + 1}\n"
            if (text.startsWith(head)) {
                misses = 0
                pool.parts += text.removePrefix(head)
            } else if (++misses == MOST_MISSES) {
                // The part of a pool given before, or none, as the host took the pool back: it tells so next.
                return fail()
            }
            if (pool.parts.size == pool.count) {
                arriving = null
                arrived = pool.transfer
                takePool(pool.parts.joinToString(""))
            }
        }
        next()
    }

    private fun told(text: String) {
        val waits = readPoolWaits(text)
        if (waits == null) {
            arriving = null
        } else if (waits.first !in listOf(arriving?.transfer, arrived)) {
            arriving = Arriving(waits.first, waits.second)
            misses = 0
        }
        take(text)
    }

    private fun start(starting: Request, start: () -> Boolean) {
        request = starting
        if (!start()) fail()
    }

    private fun next() {
        if (!subscribed || request != null) return
        val pool = arriving
        when {
            writes.isNotEmpty() -> writes.removeAt(0).let { text -> start(Request.WRITE) { startWrite(text) } }
            readWanted -> {
                readWanted = false
                start(Request.READ, startRead)
            }
            pool != null -> start(Request.ASK_PART) { startWrite(askPartText(pool.transfer, pool.parts.size + 1)) }
        }
    }

    private companion object {
        const val MOST_MISSES = 10
    }
}
