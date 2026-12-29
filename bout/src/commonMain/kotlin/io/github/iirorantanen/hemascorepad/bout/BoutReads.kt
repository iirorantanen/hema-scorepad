package io.github.iirorantanen.hemascorepad.bout

/**
 * A judge's or spectator's device's requests to the scoreboard, one at a time, as a GATT client runs them (ADR 0043). It
 * reads [LINK_BOUT] once after subscribing, and again on [READ_TEXT]. What it reads, and every other notification, goes to
 * [take] as the scoreboard sent it, but a read that is empty, or that a notification overtook, changes nothing. A read
 * wanted, or a judge's call made, while a request is on its way starts once it is back. Over [webBluetooth], as in
 * Chrome, a read also comes as a notification, so the notifications during a read wait for it, and the last of them with
 * the read's value is the read itself; and a notification cut short is read whole, as the browser version did before.
 * [startRead] starts a read, false where it did not start.
 *
 * A spectator's device reads [LINK_ON_DECK] after each of those reads that brought a bout (ADR 0049): [startOnDeckRead]
 * starts it, false where it did not start, as on a judge's device, and [takeOnDeck] takes the line, or null for none. After
 * the line it reads the tournament (ADR 0051), a characteristic at a time, each once nothing else waits, so the bout waits for
 * one of them at most: [startTournamentRead] starts the read of the one it is given, false where it did not start, and [takeTournament]
 * takes what the device then holds.
 */
class BoutReads(
    private val webBluetooth: Boolean,
    private val startRead: () -> Boolean,
    private val startOnDeckRead: () -> Boolean = { false },
    private val takeOnDeck: (String?) -> Unit = {},
    private val startTournamentRead: (characteristic: String) -> Boolean = { false },
    private val takeTournament: (FollowedTournament) -> Unit = {},
    private val take: (ByteArray) -> Unit,
) {
    private val tournament = TournamentReads()
    private var reading = false
    private var readingOnDeck = false
    private var readingTournament = false
    private var writing = false
    private var readWanted = false
    private var onDeckWanted = false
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
        if (reading && webBluetooth) {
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
        // An empty bout is no spectator's: the line would read empty too, and the last one stays.
        onDeckWanted = value != null && value.isNotEmpty()
        // Also after a read that failed: the scoreboard says to read again only after a change.
        if (value == null || onDeckWanted) tournament.readHead()
        notifications.forEach(::receive)
        next()
    }

    /** The read of the "On deck" line came back with [value], or null where it failed, which leaves the last line showing. */
    fun onDeckRead(value: ByteArray?) {
        readingOnDeck = false
        if (value != null) takeOnDeck(value.decodeToString().ifEmpty { null })
        next()
    }

    /** The read [startTournamentRead] started came back with [value], or null where it failed, which leaves the last tournament showing. */
    fun tournamentRead(value: ByteArray?) {
        readingTournament = false
        tournament.read(value)?.let(takeTournament)
        next()
    }

    /** The call's write came back. */
    fun wrote() {
        writing = false
        next()
    }

    private fun receive(value: ByteArray) {
        val text = value.decodeToString()
        // A bout cut short is none of the link's texts, which the Android app leaves as it is, showing the last bout.
        val cutShort = webBluetooth && value.isNotEmpty() && text != JUDGES_FULL_TEXT && waitingCode(text) == null && judgedBout(text) == null
        if (text == READ_TEXT || cutShort) readWanted = true else take(value)
    }

    private fun next() {
        if (reading || readingOnDeck || readingTournament || writing) return
        call?.let {
            call = null
            writing = it()
            if (writing) return
        }
        if (readWanted) {
            readWanted = false
            reading = startRead()
        } else if (onDeckWanted) {
            onDeckWanted = false
            readingOnDeck = startOnDeckRead()
        } else {
            tournament.wanted?.let { readingTournament = startTournamentRead(it) }
        }
    }
}
