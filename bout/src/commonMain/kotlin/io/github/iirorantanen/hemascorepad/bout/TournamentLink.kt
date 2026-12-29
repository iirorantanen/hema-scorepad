package io.github.iirorantanen.hemascorepad.bout

// How the open tournament goes to a spectator's device (ADR 0051): in parts, each a characteristic of its own, apart from the bout.

/**
 * Whether the bout has begun, and which tournament the [LINK_TOURNAMENT_PARTS] hold, as [SentTournament] writes them:
 * readable by a spectator's device, and empty for any other. Read after [LINK_ON_DECK]. A v1.9 scoreboard has no such
 * characteristic, nor the parts.
 */
const val LINK_TOURNAMENT_HEAD = "6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d4e"

/** An attribute of a GATT service holds 512 bytes. */
private const val PART_BYTES = 512

/** The parts of the open tournament's text in order, readable by a spectator's device: more than the largest tournament takes. */
val LINK_TOURNAMENT_PARTS: List<String> = List(32) { "6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8e" + it.toString(16).padStart(2, '0') }

/** The characteristics a device reads and is never notified on, in the order a host lists them in the service. */
val LINK_READ_ONLY: List<String> = listOf(LINK_ROLES, LINK_ON_DECK, LINK_TOURNAMENT_HEAD) + LINK_TOURNAMENT_PARTS

/** FNV-1a over [bytes], which tells one tournament's text from another, and a whole text from one cut short or mixed of two. */
private fun fingerprint(bytes: ByteArray): String = bytes.fold(-2128831035) { hash, byte -> (hash xor (byte.toInt() and 0xff)) * 16777619 }.toString()

/** What a scoreboard sends its spectators of the open tournament, as a text in parts, or null for none. */
class SentTournament internal constructor(text: String?) {
    /**
     * The open [tournament], null for none, with the [onDeck] line at the top of its view: in the one text, so the line and
     * the tables are never of two states. Neither the role chosen for the tournament nor its mark is sent, nor
     * a bout length and a point cap of the elimination's own, which a device of a release before them could not read.
     */
    constructor(tournament: Tournament?, onDeck: String?) : this(
        tournament?.let { open ->
            val elimination = open.elimination?.copy(settings = open.pools[0].settings)
            "${onDeck.orEmpty()}\n${open.copy(mark = null, role = null, elimination = elimination).toText()}"
        },
    )

    private val bytes = text.orEmpty().encodeToByteArray()
    private val parts = bytes.toList().chunked(PART_BYTES) { it.toByteArray() }
    private val described = if (text == null) "" else " ${fingerprint(bytes)}"

    /** What [LINK_TOURNAMENT_HEAD] reads: "1" once the bout has [begun], else "0", then with a tournament open its fingerprint. */
    fun head(begun: Boolean): String = "${begun.bit}$described"

    /** What a spectator's read of [characteristic], [LINK_TOURNAMENT_HEAD] or one of the [LINK_TOURNAMENT_PARTS], answers: nothing past the last part. */
    fun read(characteristic: String, begun: Boolean): ByteArray =
        if (characteristic == LINK_TOURNAMENT_HEAD) head(begun).encodeToByteArray() else parts.getOrNull(LINK_TOURNAMENT_PARTS.indexOf(characteristic)) ?: ByteArray(0)
}

/**
 * What a spectator's device holds of the scoreboard's tournament, in memory only: whether the bout on the scoreboard has
 * [begun], and the last [tournament] that arrived whole, with the [lines] at the top of its view, its bout on the scoreboard
 * and its bout on deck, or null for none or for one this release cannot read.
 */
data class FollowedTournament(val begun: Boolean, val tournament: Tournament? = null, val lines: List<String> = emptyList())

/** Whether a spectator's device shows the tournament it [followed] in place of this bout, by the rule of the spectator window. */
fun BoutState.showsTournamentView(followed: FollowedTournament?): Boolean = followed != null && !followed.begun && showsTournamentView(followed.tournament)

/** The reads of the tournament on a spectator's device, which [BoutReads] runs one at a time after those of the bout and of the "On deck" line. */
internal class TournamentReads {
    private var headWanted = false
    private var followed = FollowedTournament(begun = false)

    // The fingerprint of the tournament held, and of the one whose parts are read, the same once all are.
    private var held = ""
    private var coming = ""
    private var parts = ByteArray(0)

    // One more try after a read that failed or parts that do not match: the scoreboard says to read again only after a change.
    private var retry = false

    /** The scoreboard may have changed what [LINK_TOURNAMENT_HEAD] reads. */
    fun readHead() {
        headWanted = true
        retry = true
    }

    private fun failed(): FollowedTournament? {
        headWanted = retry
        retry = false
        return null
    }

    /** The characteristic to read next, or null for none. */
    val wanted: String?
        get() = if (headWanted) LINK_TOURNAMENT_HEAD else LINK_TOURNAMENT_PARTS.getOrNull(parts.size / PART_BYTES).takeIf { coming != held }

    /** Takes the [value] read, null where the read failed and empty where the scoreboard let this device go, and gives what the device then holds, or null for no change. */
    fun read(value: ByteArray?): FollowedTournament? {
        if (!headWanted) return readPart(value ?: ByteArray(0))
        headWanted = false
        if (value == null) return failed()
        return if (value.isEmpty()) null else readHead(value.decodeToString())
    }

    private fun readHead(text: String): FollowedTournament {
        val fingerprint = text.substringAfter(' ', "")
        if (fingerprint != coming) {
            coming = fingerprint
            parts = ByteArray(0)
        }
        // The last tournament stays until the whole of the next has arrived, and goes at once where none is open.
        if (fingerprint.isEmpty()) {
            held = ""
            followed = FollowedTournament(begun = false)
        }
        followed = followed.copy(begun = text.startsWith("1"))
        return followed
    }

    private fun readPart(part: ByteArray): FollowedTournament? {
        parts += part
        if (fingerprint(parts) != coming) {
            if (part.size == PART_BYTES) return null
            // The last part, of a text cut short or mixed of two states.
            coming = held
            return failed()
        }
        held = coming
        followed = readOrNull {
            val (onDeck, text) = parts.decodeToString().split('\n', limit = 2)
            val tournament = checkNotNull(tournamentFromText(text))
            followed.copy(tournament = tournament, lines = listOfNotNull(tournament.onScoreboardText(), onDeck.ifEmpty { null }))
        } ?: FollowedTournament(followed.begun)
        return followed
    }
}
