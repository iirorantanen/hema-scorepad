package io.github.iirorantanen.hemascorepad.bout

// Scoreboards that join a tournament over the judge link (GLOSSARY.md, ADR 0050): what they and the scoreboard that hosts
// them send each other, the list the host keeps of them, and the words both show.

/**
 * What a scoreboard that joins a tournament writes, as [joinTournamentText], [hasPoolText], [askPartText] and [LEAVE_TEXT]
 * write it, the first before it subscribes to [LINK_BOUT]; and the part of the pool it asked for last, readable by that
 * scoreboard alone. On [LINK_BOUT] it is told [waitingText], [JOINED_TEXT], [poolWaitsText] or [JUDGES_FULL_TEXT], and no bout.
 */
const val LINK_TOURNAMENT = "6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d4d"

/** What the host tells an accepted scoreboard while no pool waits for it. */
const val JOINED_TEXT = "$JUDGE_LINK_VERSION joined"

/** What a scoreboard writes on Leave, which frees its place. */
const val LEAVE_TEXT = "$JUDGE_LINK_VERSION leave"

// A Bluetooth value holds 512 bytes at most. A shared pool is ASCII, so a character is a byte, and a part's first line fits the rest.
private const val PART_LENGTH = 480

/** What the host tells a scoreboard that the pool of [transfer] waits for it, in [parts] parts. */
internal fun poolWaitsText(transfer: Int, parts: Int) = "$JUDGE_LINK_VERSION pool $transfer $parts"

/** The transfer and the count of parts of a text [poolWaitsText] wrote, or null for another text. */
internal fun readPoolWaits(text: String): Pair<Int, Int>? = readOrNull {
    val words = text.split(' ')
    require(words.size == 4 && words[0] == "$JUDGE_LINK_VERSION" && words[1] == "pool")
    (words[2].toInt() to words[3].toInt()).also { require(it.second > 0) }
}

/** Whether [text], told on [LINK_BOUT], says that the host accepted this scoreboard. */
fun acceptedInTournament(text: String): Boolean = text == JOINED_TEXT || readPoolWaits(text) != null

/** What a scoreboard writes on joining: its identifier, its [role], the pool it has as [Scoreboard.sharedPoolKey] names it, or null, and [myName]. */
fun joinTournamentText(id: String, role: Role, pool: String?, myName: String): String =
    "$JUDGE_LINK_VERSION join\n$id\n${role.name}\n${pool.orEmpty()}\n$myName"

/** What a joined scoreboard writes when the pool it has changes: [pool] as [Scoreboard.sharedPoolKey] names it, or null for none. */
fun hasPoolText(pool: String?): String = "$JUDGE_LINK_VERSION has ${pool.orEmpty()}"

/** What a joined scoreboard writes to read the [part]th part, from 1, of the pool of [transfer] next. */
internal fun askPartText(transfer: Int, part: Int) = "$JUDGE_LINK_VERSION part $transfer $part"

/** A text a joining or joined scoreboard wrote to [LINK_TOURNAMENT]. */
sealed interface TournamentRequest {
    data class Join(val id: String, val role: Role, val pool: String?, val name: String?) : TournamentRequest

    data class Has(val pool: String?) : TournamentRequest

    data class Part(val transfer: Int, val part: Int) : TournamentRequest

    data object Leave : TournamentRequest
}

/** Reads a [text] written to [LINK_TOURNAMENT], or gives null for any other: any device nearby can write one. */
fun readTournamentRequest(text: String): TournamentRequest? = readOrNull {
    val lines = text.lines()
    val words = lines[0].split(' ')
    require(words[0] == "$JUDGE_LINK_VERSION")
    when (words[1]) {
        "join" -> TournamentRequest.Join(
            id = lines[1].also { require(it.isNotEmpty()) },
            role = rolesFor(tournament = false).first { it.name == lines[2] },
            pool = lines[3].ifEmpty { null },
            name = sentName(lines[4]),
        )
        "has" -> TournamentRequest.Has(lines[0].substringAfter("has ").ifEmpty { null })
        "part" -> TournamentRequest.Part(words[2].toInt(), words[3].toInt())
        "leave" -> TournamentRequest.Leave
        else -> error("Not a request: ${words[1]}")
    }
}

/** "B K7M2QX" for Pool B of the tournament with that mark: how the link names a pool a joined scoreboard has. */
internal val SharedFrom.key: String get() = poolKey(letter, mark)

private fun poolKey(letter: Char, mark: String?) = "$letter $mark"

/** The [SharedFrom.key] of the shared pool this scoreboard runs, or null where it runs none. */
val Scoreboard.sharedPoolKey: String? get() = pool?.shared?.key

/** The pool at [index] of the tournament, given to a joined scoreboard as its shared pool [text], under a number of its own, [transfer]. */
internal data class GivenPool(val index: Int, val text: String, val transfer: Int) {
    val key: String = (readSharedPool(text) as SharedPoolReading.Adds).from.key
    val parts: List<String> get() = text.chunked(PART_LENGTH)
}

/**
 * What the scoreboard that hosts a tournament keeps of the scoreboards that join it, in memory only: their places and
 * requests, a [JudgeList] of their own by the rules judges have, each one's role and the pool it has, and the pool given to
 * each. Each has one pool at a time.
 */
data class JoinedScoreboards<D> internal constructor(
    val list: JudgeList<D> = JudgeList(),
    /** The role and the pool each scoreboard sent, by its identifier. */
    private val roles: Map<String, Role> = emptyMap(),
    private val pools: Map<String, String> = emptyMap(),
    /** The pool given to the scoreboard of each place, until that scoreboard ends it or the host has it back. */
    private val given: Map<Int, GivenPool> = emptyMap(),
    private val transfers: Int = 0,
) {
    constructor() : this(JudgeList())

    // Only what belongs to a place held or a request is kept.
    private fun with(list: JudgeList<D>): JoinedScoreboards<D> {
        val ids = (list.places.values.map { it.id } + list.waiting.map { it.id }).toSet()
        return copy(list = list, roles = roles.filterKeys { it in ids }, pools = pools.filterKeys { it in ids }, given = given.filterKeys { it in list.places })
    }

    private fun placeOf(device: D): Map.Entry<Int, JudgePlace<D>>? = list.places.entries.firstOrNull { it.value.device == device }

    /** The devices connected or waiting. */
    val devices: List<D> get() = list.places.values.mapNotNull { it.device } + list.waiting.map { it.device }

    /** The list with [device] joining as [join] says, as [JudgeList.ask] has it, or null when it is full. */
    fun ask(join: TournamentRequest.Join, device: D): JoinedScoreboards<D>? {
        val asked = list.ask(join.id, device, join.name) ?: return null
        return copy(list = asked, roles = roles + (join.id to join.role)).having(join.id, join.pool)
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
        // The pool given arrived earlier, and that scoreboard has ended it since: it is not sent again.
        val ended = given[number]?.let { it.key == pools[id] && it.key != pool } == true
        return copy(pools = if (pool == null) pools - id else pools + (id to pool), given = if (ended) given - number!! else given)
    }

    fun accept(code: Int): JoinedScoreboards<D> = with(list.accept(code))

    fun refuse(code: Int): JoinedScoreboards<D> = with(list.refuse(code))

    fun drop(device: D): JoinedScoreboards<D> = with(list.drop(device))

    fun remove(number: Int): JoinedScoreboards<D> = with(list.remove(number))

    /** The list with the scoreboard of [device] gone for good, as it left. */
    fun leave(device: D): JoinedScoreboards<D> {
        val place = placeOf(device) ?: return drop(device)
        return remove(place.key)
    }

    /** The places of the scoreboards a pool can be given to: connected, with no pool. */
    val free: List<Int> get() = list.places.filter { (number, place) -> place.device != null && place.id !in pools && number !in given }.keys.toList()

    /** The list with the pool at [index], as the shared pool [text], given to the scoreboard of [number], one of the [free]. */
    fun give(number: Int, index: Int, text: String): JoinedScoreboards<D> =
        if (number in free) copy(given = given + (number to GivenPool(index, text, transfers + 1)), transfers = transfers + 1) else this

    /** The list with each pool given that is no longer with another scoreboard in [tournament], as after Take back, given no more. */
    fun following(tournament: Tournament): JoinedScoreboards<D> = copy(given = given.filterValues { tournament.pools.getOrNull(it.index)?.handedOver == true })

    // Of a scoreboard that a pool was given to.
    private fun arrived(number: Int) = given.getValue(number).key == pools[list.places.getValue(number).id]

    /** What the scoreboard of [device] is told on [LINK_BOUT], or null for a device that is none: a pool given waits until it arrived. */
    fun told(device: D): String? {
        list.waiting.firstOrNull { it.device == device }?.let { return waitingText(it.code) }
        val (number, place) = placeOf(device) ?: return null
        val pool = given[number]
        return if (pool != null && place.id !in pools) poolWaitsText(pool.transfer, pool.parts.size) else JOINED_TEXT
    }

    /** The part [asked] of the pool given to the scoreboard of [device], and of no other: a line naming the part, then the part. Null for any other. */
    fun part(device: D, asked: TournamentRequest.Part): String? {
        val pool = given[placeOf(device)?.key] ?: return null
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
        val pool = tournament.pools.indices.map { 'A' + it }.firstOrNull { pools[place.id] == poolKey(it, tournament.mark) }?.let { " · Pool $it" }
        return shownAs(number) + pool.orEmpty() + if (place.device == null) " gone" else ""
    }

    /** A scoreboard asking to join, as Pool shows it: "Asking to join: Anna, Table (37)". */
    fun asking(waiting: WaitingJudge<*>): String = "Asking to join: ${nameOf(waiting.id, waiting.name)} (${waiting.code})"

    /** The same scoreboard as a screen reader names it in Accept and Refuse: "Anna, Table, code 37". */
    fun askingName(waiting: WaitingJudge<*>): String = "${nameOf(waiting.id, waiting.name)}, code ${waiting.code}"

    /**
     * The line of the pool at [index] while a joined scoreboard has it: "With Anna, Table", and "Not arrived" after it while
     * that scoreboard's link is down before all of the pool arrived. Null for a pool with none of them, [HANDED_OVER_NOTE].
     */
    fun handedOverText(index: Int): String? {
        val number = given.entries.firstOrNull { it.value.index == index }?.key ?: return null
        return "With ${shownAs(number)}" + if (!arrived(number) && list.places.getValue(number).device == null) " · Not arrived" else ""
    }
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
