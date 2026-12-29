package io.github.iirorantanen.hemascorepad.bout

/**
 * A joined scoreboard's requests to the scoreboard that hosts the tournament, one at a time, as a GATT client runs them
 * (ADR 0050). It reads [LINK_BOUT] once after subscribing and again on [READ_TEXT], as [BoutReads] does, and gives [take]
 * what it is told there. Told that a pool waits, it asks for each part in turn on [LINK_TOURNAMENT], a write and then a
 * read, and gives [takePool] the pool once every part arrived: one cut off on its way gives nothing. The pool this
 * scoreboard has goes back the same way, a write per part, while the host takes it (ADR 0052), and [sent] gets each that
 * arrived whole. [startRead], [startPartRead] and [startWrite] start a request, false where it did not start. A request that
 * fails calls [fail], as joining again then sorts out what each side has. Over [webBluetooth], as in Chrome, a read of
 * [LINK_BOUT] also comes as a notification, which is told apart as [BoutReads] does.
 */
class PoolReads(
    private val startRead: () -> Boolean,
    private val startPartRead: () -> Boolean,
    private val startWrite: (String) -> Boolean,
    private val take: (String) -> Unit,
    private val takePool: (String) -> Unit,
    private val sent: (String) -> Unit,
    private val fail: () -> Unit,
    private val webBluetooth: Boolean = false,
) {
    private enum class Request { READ, WRITE, ASK_PART, READ_PART, SEND_PART }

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

    /** The pool on its way back, in its [number]th sending, as it was when that started: a later change goes in the next one. */
    private class Leaving(val number: Int, val text: String) {
        val parts = poolParts(text)
        var written = 0
    }

    private var leaving: Leaving? = null
    private var sendings = 0

    /** The pool the host is to have, or null for none, and the one it has over this link. */
    private var pool: String? = null
    private var hostHas: String? = null

    /** Whether the host takes this scoreboard's pool, as far as it told. */
    private var taken = false

    /** The subscription to [LINK_BOUT] succeeded. */
    fun subscribed() {
        subscribed = true
        readWanted = true
        next()
    }

    /** The host notified [value]. */
    fun notified(value: ByteArray) {
        if (request == Request.READ && webBluetooth) {
            held += value
            return
        }
        receive(value)
        next()
    }

    /** The notifications during a read over [webBluetooth], which wait for it. */
    private val held = mutableListOf<ByteArray>()

    private fun receive(value: ByteArray) {
        val text = value.decodeToString()
        if (text == READ_TEXT) {
            readWanted = true
        } else {
            if (request == Request.READ) overtaken = true
            told(text)
        }
    }

    /** The read of [LINK_BOUT] came back with [value], or null where it failed. An empty one, or one a notification overtook, changes nothing. */
    fun read(value: ByteArray?) {
        if (value == null) return fail()
        request = null
        // The last notification with the read's value is the read itself.
        if (held.lastOrNull().contentEquals(value)) held.removeAt(held.lastIndex)
        val notifications = held.toList()
        held.clear()
        if (value.isNotEmpty() && !overtaken && notifications.isEmpty()) told(value.decodeToString())
        overtaken = false
        notifications.forEach(::receive)
        next()
    }

    /** Writes [text], [hasPoolText] or [LEAVE_TEXT], now or once the requests before it are back. */
    fun write(text: String) {
        writes += text
        next()
    }

    /** Has the host have [pool], this scoreboard's as a shared pool, or null for none, now and each time this is called with another. */
    fun send(pool: String?) {
        this.pool = pool
        // Ended here: the same pool, given again, goes back again.
        if (pool == null) {
            leaving = null
            hostHas = null
        }
        next()
    }

    /** The write on its way came back. */
    fun wrote(succeeded: Boolean) {
        if (!succeeded) return fail()
        val done = request
        request = null
        if (done == Request.ASK_PART) return start(Request.READ_PART, startPartRead)
        val pool = leaving
        if (done == Request.SEND_PART && pool != null && ++pool.written == pool.parts.size) {
            leaving = null
            hostHas = pool.text
            sent(pool.text)
        }
        next()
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
        taken = acceptedInTournament(text) && text != NO_MORE_TEXT
        if (!taken) leaving = null
        take(text)
    }

    private fun start(starting: Request, start: () -> Boolean) {
        request = starting
        if (!start()) fail()
    }

    private fun next() {
        if (!subscribed || request != null) return
        val arriving = arriving
        val leaving = leaving ?: pool?.takeIf { taken && it != hostHas && writes.isEmpty() }?.let { Leaving(++sendings, it) }
        when {
            writes.isNotEmpty() -> writes.removeAt(0).let { text -> start(Request.WRITE) { startWrite(text) } }
            readWanted -> {
                readWanted = false
                start(Request.READ, startRead)
            }
            arriving != null -> start(Request.ASK_PART) { startWrite(askPartText(arriving.transfer, arriving.parts.size + 1)) }
            leaving != null -> {
                this.leaving = leaving
                start(Request.SEND_PART) { startWrite(scoresText(leaving.number, leaving.written + 1, leaving.parts.size, leaving.parts[leaving.written])) }
            }
        }
    }

    private companion object {
        const val MOST_MISSES = 10
    }
}
