package io.github.iirorantanen.hemascorepad.bout

import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

/** The version of what a scoreboard and its judges and spectators send each other. A release that speaks another shows the scoreboard as "Different release". */
const val JUDGE_LINK_VERSION = 5

// The scoreboard's GATT service and its characteristics, as the Android app opens them and a judge's or spectator's
// device, in the Android app or in Chrome, finds them. Every release keeps the service, so "Different release" can show.

/** What a scoreboard with Judges, Spectators or Scoreboards can join on advertises, and a device that joins it looks for. */
const val LINK_SERVICE = "6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d46"

/**
 * The bout as [judgeText] writes it, to an accepted judge and to a spectator: read, and notified at each change. A waiting
 * judge is notified [waitingText] instead. A read answers each device what it would be notified (ADR 0043).
 */
const val LINK_BOUT = "6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d47"

/** A judge's call as [callText] writes it: written by the judge's device. */
const val LINK_CALL = "6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d48"

/** The identifier a judge's device writes before it subscribes to [LINK_BOUT], so the scoreboard knows a judge who joins again, with My name as [joinText] writes them. */
const val LINK_JUDGE = "6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d49"

/** What a spectator's device writes, the link version, before it subscribes to [LINK_BOUT]: it then follows with no place and no call. */
const val LINK_SPECTATOR = "6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d4a"

/** What the scoreboard tells of itself, as [advertisedBytes] writes it, readable by any device: the same five bytes as the scan response's service data, which a web page cannot read. */
const val LINK_ROLES = "6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d4b"

/**
 * The line [onDeckText] writes, readable by a spectator's device: empty with nothing on deck, and for any other device. Read
 * after subscribing to [LINK_BOUT], and again on [READ_TEXT] (ADR 0049). A v1.9 scoreboard has no such characteristic.
 */
const val LINK_ON_DECK = "6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d4c"

/** The settings' control that finds a scoreboard to follow as a spectator, and its name for a screen reader. */
const val FOLLOW_A_BOUT = "Follow a bout"
const val FOLLOW_A_BOUT_NAME = "Find a scoreboard to follow"

/** A scoreboard as a device that joins it names it, by its [number]. */
fun scoreboardText(number: Int) = "Scoreboard $number"

/** The name for a screen reader of the control that joins the scoreboard of [number] as its [verb] says: Judge, Follow or Film. */
fun joinScoreboardName(verb: String, number: Int) = "$verb scoreboard $number"

/** The most judges one scoreboard takes. */
const val MAX_JUDGES = 4

/**
 * A judge's place on the referee's judge list: the identifier the judge's device sent on joining, that device while
 * connected, or null while the judge is gone, and the name under My name the device sent, or null for none. A gone judge
 * keeps their number and name until they join again or the referee removes them, which is the list without that number.
 * The name is held in memory only, and goes into nothing the scoreboard saves or shares.
 */
data class JudgePlace<D>(val id: String, val device: D?, val name: String? = null)

/** The judge of [number] as the settings list them: "Anna (Judge 1)" with a name, "Judge 1" without. */
fun JudgePlace<*>.listedAs(number: Int): String = if (name == null) "Judge $number" else "$name (Judge $number)"

/** The judge of [number] as the line under the bout timer names them: the name alone, or "Judge 1" without one. */
fun JudgePlace<*>.shownAs(number: Int): String = name ?: "Judge $number"

/**
 * The judge list with [device] joined: in the place [id] holds, connected again, or else as the judge of the lowest
 * number, 1 to [MAX_JUDGES], that no judge holds, gone or not, in number order. Null when every number is held.
 */
fun <D> Map<Int, JudgePlace<D>>.join(id: String, device: D, name: String? = null): Map<Int, JudgePlace<D>>? {
    val number = entries.firstOrNull { it.value.id == id }?.key ?: (1..MAX_JUDGES).firstOrNull { it !in this } ?: return null
    return (this + (number to JudgePlace(id, device, name))).entries.sortedBy { it.key }.associate { it.toPair() }
}

/** The judge list with the judge of [device] gone: they keep their number and place. */
fun <D> Map<Int, JudgePlace<D>>.drop(device: D): Map<Int, JudgePlace<D>> = mapValues { (_, place) -> if (place.device == device) place.copy(device = null) else place }

/** The numbers of the judges connected, whose calls count. */
val <D> Map<Int, JudgePlace<D>>.connected: Set<Int> get() = filterValues { it.device != null }.keys

/** A judge asking to join: the identifier their device sent, that device, the code both devices show, 10 to 99, and the name under My name the device sent, or null for none. */
data class WaitingJudge<D>(val id: String, val device: D, val code: Int, val name: String? = null)

/** A judge asking to join as the settings and the line under the bout timer show them: "Asking to join: Anna (37)" with a name, "Asking to join: 37" without. */
val WaitingJudge<*>.asking: String get() = "Asking to join: " + if (name == null) "$code" else "$name ($code)"

/**
 * The referee's judge list: the judges holding a place, by number in number order, and the judges asking to join, in the
 * order they asked. A waiting judge holds no number and counts toward no place until the referee accepts them.
 */
data class JudgeList<D>(val places: Map<Int, JudgePlace<D>> = emptyMap(), val waiting: List<WaitingJudge<D>> = emptyList()) {
    /**
     * The list with [device] joining with [id] and [name]: back in the place [id] holds with no acceptance, still waiting
     * under the code [id] waits under, or else waiting under a code no waiting judge has, each with the name sent this
     * time. Null when every number is held, or every code.
     */
    fun ask(id: String, device: D, name: String? = null, random: Random = Random): JudgeList<D>? {
        places.entries.firstOrNull { it.value.id == id }?.let { return copy(places = places + (it.key to JudgePlace(id, device, name))) }
        // A waiting judge asking again, over a new link before the old one is known to be gone, keeps their one code.
        if (waiting.any { it.id == id }) return copy(waiting = waiting.map { if (it.id == id) it.copy(device = device, name = name) else it })
        if (places.size >= MAX_JUDGES) return null
        val code = ((10..99) - waiting.map { it.code }.toSet()).randomOrNull(random) ?: return null
        return copy(waiting = waiting + WaitingJudge(id, device, code, name))
    }

    /** The list with the judge waiting under [code] given the lowest free number. Once every number is held, every other waiting judge is let go. */
    fun accept(code: Int): JudgeList<D> {
        val judge = waiting.firstOrNull { it.code == code } ?: return this
        val joined = places.join(judge.id, judge.device, judge.name) ?: return this
        return JudgeList(joined, if (joined.size >= MAX_JUDGES) emptyList() else waiting - judge)
    }

    /** The list without the judge waiting under [code]. */
    fun refuse(code: Int): JudgeList<D> = copy(waiting = waiting.filterNot { it.code == code })

    /** The list with the judge of [device] gone: holding their place, or no longer waiting. */
    fun drop(device: D): JudgeList<D> = JudgeList(places.drop(device), waiting.filterNot { it.device == device })

    /** The list with the place of [number] free. */
    fun remove(number: Int): JudgeList<D> = copy(places = places - number)
}

/** The most characters of the name under My name: four judges' names share the line under the bout timer. */
const val LONGEST_MY_NAME = 16

/** The name of the My name field, shown above it and said by a screen reader, in both versions. */
const val MY_NAME = "My name"

/** What a judge's device writes on joining: its identifier, then, where the phone has a name under My name, a line with that name. */
fun joinText(id: String, myName: String): String = if (myName.isEmpty()) id else "$id\n$myName"

/**
 * The identifier and the name of a text [joinText] wrote, the name kept as My name keeps it, or null for none. Any phone
 * nearby can write one, so the name loses its format characters, which could hide it or turn the line it shows on around.
 */
fun readJoin(text: String): Pair<String, String?> = text.substringBefore('\n') to sentName(text.substringAfter('\n', ""))

/** A name under My name another phone sent, kept as My name keeps it, or null for none. */
internal fun sentName(name: String): String? = cutName(name.filterNot { it.category == CharCategory.FORMAT }, LONGEST_MY_NAME).ifEmpty { null }

/** What the scoreboard sends a waiting judge's device: the code it shows. */
fun waitingText(code: Int): String = "$JUDGE_LINK_VERSION wait $code"

/** The code of a text [waitingText] wrote, or null when the text is not one. */
fun waitingCode(text: String): Int? {
    val words = text.split(' ')
    return if (words.size == 3 && words[0] == "$JUDGE_LINK_VERSION" && words[1] == "wait") words[2].toIntOrNull() else null
}

/** What the scoreboard sends a waiting judge's device it lets go because every number is held. */
const val JUDGES_FULL_TEXT = "$JUDGE_LINK_VERSION full"

/** What the scoreboard notifies a judge's or spectator's device to have it read [LINK_BOUT], which answers with that device's own value (ADR 0043), and a spectator's [LINK_ON_DECK] and [LINK_TOURNAMENT_HEAD] too. */
const val READ_TEXT = "$JUDGE_LINK_VERSION read"

/**
 * What a scoreboard with Judges, Spectators or Scoreboards can join on tells a device before it joins: in its scan
 * response, and in a characteristic a browser reads, which cannot read a scan response. The link version, the count of
 * judges holding a place, gone ones included, the number, which the device shows the scoreboard by, and which of the three
 * is on.
 */
data class Advertised(val version: Int, val judges: Int, val number: Int, val judgesOn: Boolean, val spectatorsOn: Boolean, val scoreboardsOn: Boolean = false)

// The bits of the roles byte. The local name has one digit for them, so there is no room for a fourth. v1.9 passes over the third.
private const val JUDGES_BIT = 1
private const val SPECTATORS_BIT = 2
private const val SCOREBOARDS_BIT = 4

/** The roles of the bytes and of the local name: which of Judges, Spectators and Scoreboards can join is on, as its bits. */
private fun roles(judgesOn: Boolean, spectatorsOn: Boolean, scoreboardsOn: Boolean): Int =
    (if (judgesOn) JUDGES_BIT else 0) or (if (spectatorsOn) SPECTATORS_BIT else 0) or (if (scoreboardsOn) SCOREBOARDS_BIT else 0)

private fun advertised(version: Int, judges: Int, number: Int, roles: Int) =
    Advertised(version, judges, number, roles and JUDGES_BIT != 0, roles and SPECTATORS_BIT != 0, roles and SCOREBOARDS_BIT != 0)

/** The five bytes of [Advertised], as this release writes them: the version first, as every release keeps it. */
fun advertisedBytes(judges: Int, number: Int, judgesOn: Boolean, spectatorsOn: Boolean, scoreboardsOn: Boolean = false): ByteArray =
    byteArrayOf(JUDGE_LINK_VERSION.toByte(), judges.toByte(), (number shr 8).toByte(), number.toByte(), roles(judgesOn, spectatorsOn, scoreboardsOn).toByte())

/** The scoreboard [bytes] tell of, read as this release writes them, or null when they are too short to hold its number. A missing roles byte has none on. */
fun readAdvertised(bytes: ByteArray): Advertised? {
    if (bytes.size < 4) return null
    return advertised(bytes[0].toInt(), bytes[1].toInt() and 0xff, (bytes[2].toInt() and 0xff shl 8) or (bytes[3].toInt() and 0xff), bytes.getOrNull(4)?.toInt() ?: 0)
}

/**
 * [Advertised] as a Bluetooth local name, for a scoreboard that cannot send service data (ADR 0042): the four-digit number,
 * the link version, the count of judges and the roles digit, as decimal digits with nothing between. "1234523" is
 * scoreboard 1234, link version 5, two judges, Judges and Spectators on.
 */
fun advertisedName(judges: Int, number: Int, judgesOn: Boolean, spectatorsOn: Boolean, scoreboardsOn: Boolean = false): String =
    "$number$JUDGE_LINK_VERSION$judges${roles(judgesOn, spectatorsOn, scoreboardsOn)}"

/** The scoreboard a local name [advertisedName] wrote tells of, the digits between the number and the last two being the version, or null for any other name, and for a version too long for an Int. */
fun readAdvertisedName(name: String): Advertised? {
    // Any phone nearby can carry a name, so only ASCII digits read, which Char.isDigit is wider than.
    if (name.length < 7 || name.any { it !in '0'..'9' }) return null
    val version = name.substring(4, name.length - 2).toIntOrNull() ?: return null
    return advertised(version, name[name.length - 2].digitToInt(), name.take(4).toInt(), name.last().digitToInt())
}

/** The scoreboard [bytes] tell of when it is of this release, or null for [DIFFERENT_RELEASE_TEXT]: fewer than the five bytes this release writes, or another link version. */
fun readSameRelease(bytes: ByteArray): Advertised? = readAdvertised(bytes)?.takeIf { bytes.size >= 5 && it.version == JUDGE_LINK_VERSION }

/** The line a scoreboard of another link version shows by, on a judge's or spectator's device. */
const val DIFFERENT_RELEASE_TEXT = "Different release"

/** The line a judge's device shows once the scoreboard has every number held. */
const val JUDGES_FULL_LINE = "Full: four judges"

/**
 * Why a judge's device that reads [bytes] after connecting cannot join that scoreboard, as the line it shows, or null
 * when it can. A scoreboard with every number held can still hold this judge's place when the judge is [rejoining].
 * This release writes all five bytes, so fewer are another release's.
 */
fun judgeProblem(bytes: ByteArray, rejoining: Boolean): String? {
    val scoreboard = readAdvertised(bytes)
    return when {
        scoreboard == null || bytes.size < 5 || scoreboard.version != JUDGE_LINK_VERSION -> DIFFERENT_RELEASE_TEXT
        !scoreboard.judgesOn -> "Scoreboard ${scoreboard.number} has Judges off"
        !rejoining && scoreboard.judges >= MAX_JUDGES -> JUDGES_FULL_LINE
        else -> null
    }
}

/** The line of the scoreboard a judge's device joined: [away], why it does not follow the scoreboard, or the code it waits under, or the scoreboard and the name under My name of whoever runs it, in any role. */
fun joinedText(number: Int, away: String?, code: Int?, refereeName: String?): String =
    away ?: code?.let { "Waiting for the referee · Code $it" } ?: ("Judging scoreboard $number" + refereeName?.let { ", run by $it" }.orEmpty())

/** The line while Join again looks for the scoreboard of [number]. */
fun lookingText(number: Int): String = "Looking for scoreboard $number"

/** The line once Join again has not found the scoreboard of [number]. */
fun notFoundText(number: Int): String = "Scoreboard $number not found"

/** The control in the settings that finds a scoreboard to judge, and its screen reader name. */
const val JUDGE_A_BOUT = "Judge a bout"
const val JUDGE_A_BOUT_NAME = "Find a scoreboard to judge"

const val JOIN_AGAIN = "Join again"

/** The screen reader name of Join again. */
fun joinAgainName(number: Int): String = "Join scoreboard $number again"

/**
 * Confirm as a screen reader names it, the referee's, then a judge's before the call is sent, then a judge's text and name
 * once sent, each name followed by the hits.
 */
const val CONFIRM_THE_EXCHANGE = "Confirm the exchange"
const val SEND_THE_CALL = "Send the call"
const val SENT = "Sent"

/** The screen reader name of Leave. */
const val LEAVE_NAME = "Leave the scoreboard and return to this device's bout"

/** The words of the first line of [judgeText], the version first. */
private const val JUDGE_WORDS = 13

/**
 * The bout as the referee's device sends it to a judge's: the score, the counts of doubles and warnings, the bout timer
 * reading in whole seconds, "Last exchange", the side arrangement, the count of exchanges ended, whether the bout has
 * ended, which the counts alone do not tell, as at the exchange limit, and the count of exchanges standing in the point log, 0 with the exchange limit off, so the word stays as short as the limit, then a line for each fencer's name, Red first,
 * empty for no name, then a line for [refereeName], the referee's My name, which only a judge is sent, then the settings.
 * Without the hits not confirmed, the calls, the point log's entries and the custom rulesets. The reading is rounded up as
 * [reading] rounds it, so the text changes once a second while the bout timer runs, not at every frame.
 */
// Seconds, and 1 or 0 for each yes or no, so the longest names of every kind still fit in one notification.
fun BoutState.judgeText(refereeName: String = ""): String = "$JUDGE_LINK_VERSION ${timeRemainingSent.secondsUp} ${timerRunning.bit} ${inLastExchange.bit} ${sidesSwapped.bit} " +
    "${score(Fencer.RED)} ${score(Fencer.BLUE)} $doubles ${warnings(Fencer.RED)} ${warnings(Fencer.BLUE)} $exchange ${(!hitsCanBeEntered).bit} ${if (settings.ruleset.exchangeLimitOn) exchangesStanding else 0}\n" +
    // The settings last, as a text cut short inside a name would still read as a bout.
    Fencer.entries.joinToString("") { names[it].orEmpty() + "\n" } + refereeName + "\n" + settings.toText()

/** The referee's name in a text [judgeText] wrote, kept as My name keeps it, or null for none or a text that is no bout. */
fun refereeName(text: String): String? = if (judgedBout(text) == null) null else sentName(text.lines()[3])

/**
 * The bout a judge's device shows for [text] that [judgeText] wrote, or null when the text is not such a bout: another
 * link version, or cut short, as a text written before the names were sent is. Its point log holds no entries of the
 * referee's, only what keeps the score and the counts.
 */
fun judgedBout(text: String): BoutState? = readOrNull {
    val (first, redName, blueName, _, settingsLine) = text.lines().also { require(it.size == 5) }
    val words = first.split(' ')
    require(words.size == JUDGE_WORDS && words[0] == "$JUDGE_LINK_VERSION")
    val settings = readSettings(settingsLine)
    val time = words[1].toLong().seconds
    val (red, blue, doubles) = words.subList(5, 8).map(String::toInt)
    val warnings = Fencer.entries.zip(words.subList(8, 10).map(String::toInt))
    val start = if (settings.ruleset.hitPoints) settings.pointCap else 0
    val score = LoggedPoint(null, time, red, blue, points = 0)
    BoutState(
        settings = settings,
        // Kept as the referee's device keeps a name: the text comes over Bluetooth.
        names = Fencer.entries.zip(listOf(redName, blueName)).mapNotNull { (fencer, name) -> cleanedName(name)?.let { fencer to it } }.toMap(),
        log = List(doubles) { score.copy(double = true) } +
            warnings.flatMap { (fencer, count) -> List(count) { score.copy(fencer = fencer, warning = true) } } +
            listOfNotNull(score.takeIf { red != start || blue != start }),
        timeRemaining = time,
        timerRunning = readBit(words[2]),
        inLastExchange = readBit(words[3]),
        sidesSwapped = readBit(words[4]),
        exchange = words[10].toInt(),
        endedForJudge = readBit(words[11]),
        exchangesForJudge = words[12].toInt(),
    )
}

internal val Boolean.bit: Int get() = if (this) 1 else 0

private fun readBit(word: String): Boolean = when (word) {
    "1" -> true
    "0" -> false
    else -> error("Not 1 or 0: $word")
}

/** The call a judge's device sends for the hits entered on the bout [judgedBout] read: the exchange it is for, then the hits. */
fun BoutState.callText(): String = "$exchange ${hits.hitWords()}"

/** The exchange and the hits of a call [callText] wrote, or null when the text is not one. */
internal fun readCall(text: String): Pair<Int, Map<Fencer, Int>>? = readOrNull {
    val words = text.split(' ')
    words[0].toInt() to readHits(words.drop(1))
}
