package io.github.iirorantanen.hemascorepad.bout

// Scoreboards that join a tournament over the judge link (GLOSSARY.md, ADR 0050), and whose pool comes back over it
// (ADR 0052): what they and the scoreboard that hosts them send each other, the list the host keeps of them, and the words
// both show.

/**
 * What a scoreboard that joins a tournament writes, as [joinTournamentText], [hasPoolText], [askPartText], [scoresText] and
 * [LEAVE_TEXT] write it, the first before it subscribes to [LINK_BOUT], and with a pool [ASK_TOURNAMENT_TEXT] before that; and
 * what it asked for last, a part of its pool or [whichText], readable by that scoreboard alone. On [LINK_BOUT] it is told
 * [waitingText], [JOINED_TEXT], [poolWaitsText], [NO_MORE_TEXT], [LET_GO_TEXT], [OVER_TEXT] or [JUDGES_FULL_TEXT], and no bout.
 */
const val LINK_TOURNAMENT = "6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d4d"

/** What the host tells an accepted scoreboard while no pool waits for it. Its own pool, where it has one, is taken. */
const val JOINED_TEXT = "$JUDGE_LINK_VERSION joined"

/** What the host tells an accepted scoreboard whose pool it takes no more. */
const val NO_MORE_TEXT = "$JUDGE_LINK_VERSION no more"

/** What the host tells a scoreboard it lets go whose place it does not hold: that scoreboard does not connect again by itself. */
const val LET_GO_TEXT = "$JUDGE_LINK_VERSION gone"

/** What the host tells a scoreboard it lets go as the tournament ended or its elimination started: [LET_GO_TEXT] and [NO_MORE_TEXT] in one. */
const val OVER_TEXT = "$JUDGE_LINK_VERSION over"

/** What a scoreboard writes on Leave, which frees its place. */
const val LEAVE_TEXT = "$JUDGE_LINK_VERSION leave"

/** What a scoreboard with a pool writes before it sends its name, its role or its pool: it then reads [whichText]. */
const val ASK_TOURNAMENT_TEXT = "$JUDGE_LINK_VERSION which"

private const val WHICH_WORDS = "$JUDGE_LINK_VERSION tournament "

/** What the host answers [ASK_TOURNAMENT_TEXT] with: the tournament's mark. */
val Tournament.whichText: String get() = WHICH_WORDS + mark.orEmpty()

/** Whether [answer], a [whichText], names another tournament than that of the pool [Scoreboard.sharedPoolKey] names [pool]. */
fun fromAnotherTournament(pool: String, answer: String): Boolean = answer.startsWith(WHICH_WORDS) && answer.removePrefix(WHICH_WORDS) != pool.substringAfter(' ')

// A Bluetooth value holds 512 bytes at most. A shared pool is ASCII, so a character is a byte, and a part's first line fits the rest.
private const val PART_LENGTH = 480

/** The shared pool [pool] in the parts it goes in, either way. */
internal fun poolParts(pool: String): List<String> = pool.chunked(PART_LENGTH)

/** What the host tells a scoreboard that the pool of [transfer] waits for it, in [parts] parts. */
internal fun poolWaitsText(transfer: Int, parts: Int) = "$JUDGE_LINK_VERSION pool $transfer $parts"

/** The transfer and the count of parts of a text [poolWaitsText] wrote, or null for another text. */
internal fun readPoolWaits(text: String): Pair<Int, Int>? = readOrNull {
    val words = text.split(' ')
    require(words.size == 4 && words[0] == "$JUDGE_LINK_VERSION" && words[1] == "pool")
    (words[2].toInt() to words[3].toInt()).also { require(it.second > 0) }
}

/** Whether [text], told on [LINK_BOUT], says that the host accepted this scoreboard. */
fun acceptedInTournament(text: String): Boolean = text == JOINED_TEXT || text == NO_MORE_TEXT || readPoolWaits(text) != null

/**
 * What a scoreboard writes on joining: its identifier, its [role], the pool it has as [Scoreboard.sharedPoolKey] names it, or
 * null, and [myName]. One that connects [again] by itself says so, and is let go where the host holds no place for it.
 */
fun joinTournamentText(id: String, role: Role, pool: String?, myName: String, again: Boolean = false): String =
    "$JUDGE_LINK_VERSION ${if (again) "again" else "join"}\n$id\n${role.name}\n${pool.orEmpty()}\n$myName"

/** What a joined scoreboard writes when the pool it has changes: [pool] as [Scoreboard.sharedPoolKey] names it, or null for none. */
fun hasPoolText(pool: String?): String = "$JUDGE_LINK_VERSION has ${pool.orEmpty()}"

/** What a joined scoreboard writes to read the [part]th part, from 1, of the pool of [transfer] next. */
internal fun askPartText(transfer: Int, part: Int) = "$JUDGE_LINK_VERSION part $transfer $part"

/** What a joined scoreboard writes to send the [part]th part, from 1, of the [count] of its pool, [text], in its [number]th sending. */
internal fun scoresText(number: Int, part: Int, count: Int, text: String) = "$JUDGE_LINK_VERSION scores $number $part $count\n$text"

/** A text a joining or joined scoreboard wrote to [LINK_TOURNAMENT]. */
sealed interface TournamentRequest {
    data class Join(val id: String, val role: Role, val pool: String?, val name: String?, val again: Boolean = false) : TournamentRequest

    data class Has(val pool: String?) : TournamentRequest

    data class Part(val transfer: Int, val part: Int) : TournamentRequest

    data class Scores(val number: Int, val part: Int, val count: Int, val text: String) : TournamentRequest

    /** [ASK_TOURNAMENT_TEXT]. */
    data object Which : TournamentRequest

    data object Leave : TournamentRequest
}

/** Reads a [text] written to [LINK_TOURNAMENT], or gives null for any other: any device nearby can write one. */
fun readTournamentRequest(text: String): TournamentRequest? = readOrNull {
    val lines = text.lines()
    val words = lines[0].split(' ')
    require(words[0] == "$JUDGE_LINK_VERSION")
    when (words[1]) {
        "join", "again" -> TournamentRequest.Join(
            id = lines[1].also { require(it.isNotEmpty()) },
            role = rolesFor(tournament = false).first { it.name == lines[2] },
            pool = lines[3].ifEmpty { null },
            name = sentName(lines[4]),
            again = words[1] == "again",
        )
        "has" -> TournamentRequest.Has(lines[0].substringAfter("has ").ifEmpty { null })
        "part" -> TournamentRequest.Part(words[2].toInt(), words[3].toInt())
        "scores" -> TournamentRequest.Scores(words[2].toInt(), words[3].toInt(), words[4].toInt(), text.substringAfter('\n')).also { require(it.part in 1..it.count) }
        "which" -> TournamentRequest.Which
        "leave" -> TournamentRequest.Leave
        else -> error("Not a request: ${words[1]}")
    }
}

/** "B K7M2QX" for Pool B of the tournament with that mark: how the link names a pool a joined scoreboard has. */
internal val SharedFrom.key: String get() = poolKey(letter, mark)

private fun poolKey(letter: Char, mark: String?) = "$letter $mark"

private fun Tournament.keyOf(index: Int) = poolKey('A' + index, mark)

/** The [SharedFrom.key] of the shared pool this scoreboard runs, or null where it runs none. */
val Scoreboard.sharedPoolKey: String? get() = pool?.shared?.key

/**
 * The pool at [index] of the tournament that a joined scoreboard holds, by its [key]: given to it as its shared pool [text],
 * under a number of its own, [transfer], or with no text where that scoreboard brought it along, given to it as text.
 */
internal data class HeldPool(val index: Int, val key: String, val text: String = "", val transfer: Int = 0) {
    val parts: List<String> get() = poolParts(text)
}

/** The parts of the pools joined scoreboards send back, by device: a pool counts only once every part of one sending came, in order. */
class ReturnedParts<D> {
    private val gathered = mutableMapOf<D, Pair<Int, List<String>>>()

    /** Takes the [part] that [device] sent, and gives the pool it was the last of, or null for a pool not yet whole. A part out of its turn drops those before it. */
    fun add(device: D, part: TournamentRequest.Scores): String? {
        val (number, before) = gathered.remove(device)?.takeIf { part.part > 1 } ?: (part.number to emptyList())
        if (number != part.number || before.size != part.part - 1) return null
        val parts = before + part.text
        if (parts.size == part.count) return parts.joinToString("")
        gathered[device] = number to parts
        return null
    }

    /** Drops what [device] sent of a pool not yet whole. */
    fun drop(device: D) {
        gathered -= device
    }
}

/**
 * What the scoreboard that hosts a tournament keeps of the scoreboards that join it, in memory only: their places and
 * requests, a [JudgeList] of their own by the rules judges have, each one's role and the pool it has, and the pool each
 * holds. Each has one pool at a time, and a pool is held by one scoreboard: its scores are taken from that one alone.
 */
data class JoinedScoreboards<D> internal constructor(
    val list: JudgeList<D> = JudgeList(),
    /** The role and the pool each scoreboard sent, by its identifier. */
    private val roles: Map<String, Role> = emptyMap(),
    private val pools: Map<String, String> = emptyMap(),
    /** The pool the scoreboard of each place holds, given to it here or brought along, until that scoreboard ends it or the host has it back. */
    private val holding: Map<Int, HeldPool> = emptyMap(),
    private val transfers: Int = 0,
) {
    constructor() : this(JudgeList())

    // Only what belongs to a place held or a request is kept.
    private fun with(list: JudgeList<D>): JoinedScoreboards<D> {
        val ids = (list.places.values.map { it.id } + list.waiting.map { it.id }).toSet()
        return copy(list = list, roles = roles.filterKeys { it in ids }, pools = pools.filterKeys { it in ids }, holding = holding.filterKeys { it in list.places })
    }

    private fun placeOf(device: D): Map.Entry<Int, JudgePlace<D>>? = list.places.entries.firstOrNull { it.value.device == device }

    /** The devices connected or waiting. */
    val devices: List<D> get() = list.places.values.mapNotNull { it.device } + list.waiting.map { it.device }

    /** The pools held, by their index in the tournament. */
    val held: Set<Int> get() = holding.values.map { it.index }.toSet()

    /** Whether [join] can be answered: one that connects again by itself only in the place it holds. */
    fun takesBack(join: TournamentRequest.Join): Boolean = !join.again || list.places.values.any { it.id == join.id }

    /** The list with [device] joining as [join] says, as [JudgeList.ask] has it, or null when it is full. */
    fun ask(join: TournamentRequest.Join, device: D): JoinedScoreboards<D>? {
        // An app opened again asks under another identifier, maybe over the link of before, not yet known to be gone.
        val before = JudgeList(
            list.places.mapValues { (_, place) -> if (place.device == device && place.id != join.id) place.copy(device = null) else place },
            list.waiting.filterNot { it.device == device && it.id != join.id },
        )
        val asked = before.ask(join.id, device, join.name) ?: return null
        return with(asked).let { it.copy(roles = it.roles + (join.id to join.role)) }.having(join.id, join.pool)
    }

    /** The list once the scoreboard of [device], in its place or still asking for one, said it has [pool], or null for none. */
    fun has(device: D, pool: String?): JoinedScoreboards<D> {
        val waiting = list.waiting.firstOrNull { it.device == device }
        if (waiting != null) return having(waiting.id, pool)
        val place = placeOf(device) ?: return this
        return having(place.value.id, pool)
    }

    private fun having(id: String, pool: String?): JoinedScoreboards<D> {
        val number = list.places.entries.firstOrNull { it.value.id == id }?.key
        // The pool held arrived earlier, and that scoreboard has ended it since: it is not sent again.
        val ended = holding[number]?.let { it.key == pools[id] && it.key != pool } == true
        return copy(pools = if (pool == null) pools - id else pools + (id to pool), holding = if (ended) holding - number!! else holding)
    }

    /**
     * The list with the scoreboard waiting under [code] in a place. With a pool of the [tournament] that is handed over it
     * holds that pool from now on, unless another scoreboard, still connected, does. One whose link is down can be the same
     * scoreboard before its app was closed.
     */
    fun accept(code: Int, tournament: Tournament?): JoinedScoreboards<D> {
        val asking = list.waiting.firstOrNull { it.code == code } ?: return this
        val accepted = with(list.accept(code))
        val key = pools[asking.id]
        if (tournament == null || key == null) return accepted
        val index = tournament.pools.indices.firstOrNull { tournament.pools[it].handedOver && tournament.keyOf(it) == key } ?: return accepted
        val others = holding.filterValues { it.index != index }
        if ((holding - others.keys).keys.any { list.places.getValue(it).device != null }) return accepted
        // A scoreboard asking has a place once accepted: with none free it was let go.
        val number = accepted.list.places.entries.first { it.value.id == asking.id }.key
        return accepted.copy(holding = others + (number to HeldPool(index, key)))
    }

    fun refuse(code: Int): JoinedScoreboards<D> = with(list.refuse(code))

    fun drop(device: D): JoinedScoreboards<D> = with(list.drop(device))

    fun remove(number: Int): JoinedScoreboards<D> = with(list.remove(number))

    /** The list with the scoreboard of [device] gone for good, as it left. */
    fun leave(device: D): JoinedScoreboards<D> {
        val place = placeOf(device) ?: return drop(device)
        return remove(place.key)
    }

    /** The places of the scoreboards a pool can be given to: connected, with no pool. */
    val free: List<Int> get() = list.places.filter { (number, place) -> place.device != null && place.id !in pools && number !in holding }.keys.toList()

    /** The list with the pool at [index], as the shared pool [text], given to the scoreboard of [number], one of the [free]. */
    fun give(number: Int, index: Int, text: String): JoinedScoreboards<D> {
        if (number !in free) return this
        val key = (readSharedPool(text) as SharedPoolReading.Adds).from.key
        return copy(holding = holding + (number to HeldPool(index, key, text, transfers + 1)), transfers = transfers + 1)
    }

    /** The list with each pool that is no longer with another scoreboard in [tournament], as after Take back, held no more. */
    fun following(tournament: Tournament): JoinedScoreboards<D> =
        copy(holding = holding.filterValues { tournament.pools.getOrNull(it.index)?.handedOver == true && it.key == tournament.keyOf(it.index) })

    // Of a scoreboard that holds a pool.
    private fun arrived(number: Int) = holding.getValue(number).key == pools[list.places.getValue(number).id]

    /** The index in the tournament of the pool whose scores are taken from the scoreboard of [device], or null for none. */
    fun takesFrom(device: D): Int? = placeOf(device)?.key?.takeIf { it in holding && arrived(it) }?.let { holding.getValue(it).index }

    /** What the scoreboard of [device] is told on [LINK_BOUT], or null for a device that is none: a pool given waits until it arrived, and a pool it has and does not hold is taken no more. */
    fun told(device: D): String? {
        list.waiting.firstOrNull { it.device == device }?.let { return waitingText(it.code) }
        val (number, place) = placeOf(device) ?: return null
        val pool = holding[number]
        return when {
            place.id in pools -> if (takesFrom(device) != null) JOINED_TEXT else NO_MORE_TEXT
            pool != null -> poolWaitsText(pool.transfer, pool.parts.size)
            else -> JOINED_TEXT
        }
    }

    /** The part [asked] of the pool given to the scoreboard of [device], and of no other: a line naming the part, then the part. Null for any other. */
    fun part(device: D, asked: TournamentRequest.Part): String? {
        val pool = holding[placeOf(device)?.key] ?: return null
        if (pool.transfer != asked.transfer) return null
        return pool.parts.getOrNull(asked.part - 1)?.let { "${asked.transfer} ${asked.part}\n$it" }
    }

    // "Anna, Table", or with no name "Table".
    private fun nameOf(id: String, name: String?) = listOfNotNull(name, roles.getValue(id).label).joinToString(", ")

    /** The scoreboard of [number] by its name and role, "Anna, Table"; with no name, or where another reads alike, with its place: "Table 2", "Anna, Table 2". */
    fun shownAs(number: Int): String {
        val names = list.places.mapValues { (_, place) -> nameOf(place.id, place.name) }
        val name = names.getValue(number)
        return if (list.places.getValue(number).name == null || names.values.count { it == name } > 1) "$name $number" else name
    }

    /** The scoreboard of [number] as Pool lists it, with the pool of [tournament] it has, and while its link is down as gone: "Anna, Table · Pool B gone". */
    fun listedAs(number: Int, tournament: Tournament): String {
        val place = list.places.getValue(number)
        return shownAs(number) + poolOf(place.id, tournament)?.let { " · $it" }.orEmpty() + if (place.device == null) " gone" else ""
    }

    // "Pool B" for the pool of the [tournament] that the scoreboard of [id] has, or null for none.
    private fun poolOf(id: String, tournament: Tournament) = tournament.pools.indices.firstOrNull { pools[id] == tournament.keyOf(it) }?.let { "Pool ${'A' + it}" }

    /** A scoreboard asking to join, as Pool shows it, with the pool of [tournament] it has: "Asking to join: Anna, Table (37)", "Asking to join: Anna, Table · Pool B (37)". */
    fun asking(waiting: WaitingJudge<*>, tournament: Tournament): String =
        "Asking to join: ${nameOf(waiting.id, waiting.name)}${poolOf(waiting.id, tournament)?.let { " · $it" }.orEmpty()} (${waiting.code})"

    /** The same scoreboard as a screen reader names it in Accept and Refuse: "Anna, Table, code 37", "Anna, Table, Pool B, code 37". */
    fun askingName(waiting: WaitingJudge<*>, tournament: Tournament): String =
        listOfNotNull(nameOf(waiting.id, waiting.name), poolOf(waiting.id, tournament), "code ${waiting.code}").joinToString(", ")

    /**
     * The line of the pool at [index] while a joined scoreboard holds it: "With Anna, Table", and while that scoreboard's link
     * is down "Disconnected" after it, or "Not arrived" where not all of the pool had arrived. Null for a pool with none of
     * them, [HANDED_OVER_NOTE].
     */
    fun handedOverText(index: Int): String? {
        val number = holding.entries.firstOrNull { it.value.index == index }?.key ?: return null
        val down = list.places.getValue(number).device == null
        return "With ${shownAs(number)}" + if (!down) {
            ""
        } else if (arrived(number)) {
            " · $DISCONNECTED"
        } else {
            " · Not arrived"
        }
    }
}

/** The line of a link that is down. */
const val DISCONNECTED = "Disconnected"

/**
 * The tournament this scoreboard joined (ADR 0050), by the [number] of the scoreboard that hosts it, held in memory only
 * until Leave: the identifier this device joins it with, the [role] chosen last, which a pool given to it opens under, the [code]
 * it waits under, whether the host [accepted] it, and the line that shows while it is not connected. While the host is
 * [holding] its place, as far as it told, this device connects again by itself (ADR 0052). Of the pool this device has:
 * whether everything recorded in it was [scoresSent] and arrived, and whether the tournament takes [noMore] of it.
 */
data class JoinedTournament(
    val number: Int,
    val id: String,
    val role: Role,
    val code: Int? = null,
    val accepted: Boolean = false,
    val away: String? = null,
    val holding: Boolean = false,
    val scoresSent: Boolean = false,
    val noMore: Boolean = false,
) {
    /** This tournament with its link down, which shows [why]. The place stays held where the host holds it. */
    fun disconnected(why: String = DISCONNECTED): JoinedTournament = copy(code = null, accepted = false, away = why)

    /** This tournament with its link down for good, which shows [why]: only Join again connects. */
    fun letGo(why: String = DISCONNECTED): JoinedTournament = disconnected(why).copy(holding = false)

    /** This tournament once the pool of this device changed, or is [another] pool or none: [sent] where the host has it as it is now. */
    fun poolChanged(sent: Boolean, another: Boolean): JoinedTournament = copy(scoresSent = sent, noMore = noMore && !another)

    /**
     * This tournament once the host told [text] on [LINK_BOUT], while this device [hasPool] or not: with a line [away], the
     * host let it go for good, and the link is to drop. Null for any other text, as the empty one that lets this device go
     * with the place held where it was.
     */
    fun told(text: String, hasPool: Boolean): JoinedTournament? {
        val code = waitingCode(text)
        return when {
            text == JUDGES_FULL_TEXT -> letGo(SCOREBOARDS_FULL_LINE)
            text == LET_GO_TEXT -> letGo()
            text == OVER_TEXT -> letGo().copy(noMore = hasPool)
            code != null -> copy(code = code, accepted = false, holding = false, away = null)
            acceptedInTournament(text) -> copy(code = null, accepted = true, holding = true, away = null, noMore = text == NO_MORE_TEXT)
            else -> null
        }
    }
}

/**
 * The line in Pool of a scoreboard that joined a tournament and has its pool of [letter]: whether everything recorded was
 * [sent] and arrived, or that the tournament takes [noMore].
 */
fun scoresSentText(letter: Char, sent: Boolean, noMore: Boolean): String = when {
    noMore -> "The tournament takes no more scores for Pool $letter"
    sent -> "Scores sent"
    else -> "Scores not sent yet"
}

/** Whether the scoreboard can host scoreboards for this tournament: until the elimination starts. */
val Tournament.canBeJoined: Boolean get() = elimination == null

/** The switch in Pool that has other scoreboards join the tournament. */
const val SCOREBOARDS_CAN_JOIN = "Scoreboards can join"

/** The control in Pool that finds a tournament to join, and its screen reader name. */
const val JOIN_A_TOURNAMENT = "Join a tournament"
const val JOIN_A_TOURNAMENT_NAME = "Find a tournament to join"

/** The line of the joining scoreboard once the tournament has four. */
const val SCOREBOARDS_FULL_LINE = "Full: four scoreboards"

/** The screen reader name of Leave in Pool. */
const val LEAVE_TOURNAMENT_NAME = "Leave the tournament"

/** The choice of Hand over that shares the pool as text, and its screen reader name. */
const val AS_TEXT = "As text"
const val AS_TEXT_NAME = "Share the pool as text"

/** Cancel of the choice Hand over opens, as a screen reader names it. */
const val KEEP_POOL = "Keep the pool here"

/**
 * The line in Pool of a scoreboard that joined the tournament of [number]: [away], why it is not connected, or the [code] it
 * waits under, or once [accepted] that it has joined, and with no pool that it waits for one.
 */
fun joinedTournamentText(number: Int, away: String?, code: Int?, accepted: Boolean, hasPool: Boolean): String = when {
    away != null -> away
    code != null -> "Waiting for the tournament · Code $code"
    !accepted -> "Joining scoreboard $number"
    hasPool -> "Joined scoreboard $number"
    else -> "Joined scoreboard $number, waiting for a pool"
}
