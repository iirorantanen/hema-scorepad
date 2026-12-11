package io.github.iirorantanen.hemascoreboard.bout

import kotlin.random.Random
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/** The version of what a scoreboard and its judges send each other. A judge's release that speaks another shows the scoreboard as "Different release". */
const val JUDGE_LINK_VERSION = 4

/** The most judges one scoreboard takes. */
const val MAX_JUDGES = 4

/**
 * A judge's place on the referee's judge list: the identifier the judge's device sent on joining, and that device while
 * connected, or null while the judge is gone. A gone judge keeps their number until they join again or the referee
 * removes them, which is the list without that number.
 */
data class JudgePlace<D>(val id: String, val device: D?)

/**
 * The judge list with [device] joined: in the place [id] holds, connected again, or else as the judge of the lowest
 * number, 1 to [MAX_JUDGES], that no judge holds, gone or not, in number order. Null when every number is held.
 */
fun <D> Map<Int, JudgePlace<D>>.join(id: String, device: D): Map<Int, JudgePlace<D>>? {
    val number = entries.firstOrNull { it.value.id == id }?.key ?: (1..MAX_JUDGES).firstOrNull { it !in this } ?: return null
    return (this + (number to JudgePlace(id, device))).entries.sortedBy { it.key }.associate { it.toPair() }
}

/** The judge list with the judge of [device] gone: they keep their number and place. */
fun <D> Map<Int, JudgePlace<D>>.drop(device: D): Map<Int, JudgePlace<D>> = mapValues { (_, place) -> if (place.device == device) place.copy(device = null) else place }

/** The numbers of the judges connected, whose calls count. */
val <D> Map<Int, JudgePlace<D>>.connected: Set<Int> get() = filterValues { it.device != null }.keys

/** A judge asking to join: the identifier their device sent, that device, and the code both devices show, 10 to 99. */
data class WaitingJudge<D>(val id: String, val device: D, val code: Int)

/**
 * The referee's judge list: the judges holding a place, by number in number order, and the judges asking to join, in the
 * order they asked. A waiting judge holds no number and counts toward no place until the referee accepts them.
 */
data class JudgeList<D>(val places: Map<Int, JudgePlace<D>> = emptyMap(), val waiting: List<WaitingJudge<D>> = emptyList()) {
    /**
     * The list with [device] joining with [id]: back in the place [id] holds with no acceptance, still waiting under the
     * code [id] waits under, or else waiting under a code no waiting judge has. Null when every number is held, or every code.
     */
    fun ask(id: String, device: D, random: Random = Random): JudgeList<D>? {
        places.entries.firstOrNull { it.value.id == id }?.let { return copy(places = places + (it.key to JudgePlace(id, device))) }
        // A waiting judge asking again, over a new link before the old one is known to be gone, keeps their one code.
        if (waiting.any { it.id == id }) return copy(waiting = waiting.map { if (it.id == id) it.copy(device = device) else it })
        if (places.size >= MAX_JUDGES) return null
        val code = ((10..99) - waiting.map { it.code }.toSet()).randomOrNull(random) ?: return null
        return copy(waiting = waiting + WaitingJudge(id, device, code))
    }

    /** The list with the judge waiting under [code] given the lowest free number. Once every number is held, every other waiting judge is let go. */
    fun accept(code: Int): JudgeList<D> {
        val judge = waiting.firstOrNull { it.code == code } ?: return this
        val joined = places.join(judge.id, judge.device) ?: return this
        return JudgeList(joined, if (joined.size >= MAX_JUDGES) emptyList() else waiting - judge)
    }

    /** The list without the judge waiting under [code]. */
    fun refuse(code: Int): JudgeList<D> = copy(waiting = waiting.filterNot { it.code == code })

    /** The list with the judge of [device] gone: holding their place, or no longer waiting. */
    fun drop(device: D): JudgeList<D> = JudgeList(places.drop(device), waiting.filterNot { it.device == device })

    /** The list with the place of [number] free. */
    fun remove(number: Int): JudgeList<D> = copy(places = places - number)
}

/** What the scoreboard sends a waiting judge's device: the code it shows. */
fun waitingText(code: Int): String = "$JUDGE_LINK_VERSION wait $code"

/** The code of a text [waitingText] wrote, or null when the text is not one. */
fun waitingCode(text: String): Int? {
    val words = text.split(' ')
    return if (words.size == 3 && words[0] == "$JUDGE_LINK_VERSION" && words[1] == "wait") words[2].toIntOrNull() else null
}

/** What the scoreboard sends a waiting judge's device it lets go because every number is held. */
const val JUDGES_FULL_TEXT = "$JUDGE_LINK_VERSION full"

/** The words of the first line of [judgeText], the version first. */
private const val JUDGE_WORDS = 12

/**
 * The bout as the referee's device sends it to a judge's: the settings, the score, the counts of doubles and warnings, the
 * bout timer reading in whole seconds, "Last exchange", the side arrangement, the count of exchanges ended and whether the
 * bout has ended, which the counts alone do not tell, as at the exchange limit. Without the fencers' names, the hits not
 * confirmed, the calls, the point log's entries and the custom rulesets. The reading is rounded up as [reading] rounds it,
 * so the text changes once a second while the bout timer runs, not at every frame.
 */
fun BoutState.judgeText(): String = "$JUDGE_LINK_VERSION ${timeRemaining.secondsUp.seconds.inWholeNanoseconds} $timerRunning $inLastExchange $sidesSwapped " +
    "${score(Fencer.RED)} ${score(Fencer.BLUE)} $doubles ${warnings(Fencer.RED)} ${warnings(Fencer.BLUE)} $exchange ${!hitsCanBeEntered}\n${settings.toText()}"

/**
 * The bout a judge's device shows for [text] that [judgeText] wrote, or null when the text is not such a bout: another
 * link version, or cut short. Its point log holds no entries of the referee's, only what keeps the score and the counts.
 */
fun judgedBout(text: String): BoutState? = readOrNull {
    val (first, settingsLine) = text.lines().also { require(it.size == 2) }
    val words = first.split(' ')
    require(words.size == JUDGE_WORDS && words[0] == "$JUDGE_LINK_VERSION")
    val settings = readSettings(settingsLine)
    val time = words[1].toLong().nanoseconds
    val (red, blue, doubles) = words.subList(5, 8).map(String::toInt)
    val warnings = Fencer.entries.zip(words.subList(8, 10).map(String::toInt))
    val start = if (settings.ruleset.hitPoints) settings.pointCap else 0
    val score = LoggedPoint(null, time, red, blue, points = 0)
    BoutState(
        settings = settings,
        log = List(doubles) { score.copy(double = true) } +
            warnings.flatMap { (fencer, count) -> List(count) { score.copy(fencer = fencer, warning = true) } } +
            listOfNotNull(score.takeIf { red != start || blue != start }),
        timeRemaining = time,
        timerRunning = words[2].toBooleanStrict(),
        inLastExchange = words[3].toBooleanStrict(),
        sidesSwapped = words[4].toBooleanStrict(),
        exchange = words[10].toInt(),
        endedForJudge = words[11].toBooleanStrict(),
    )
}

/** The call a judge's device sends for the hits entered on the bout [judgedBout] read: the exchange it is for, then the hits. */
fun BoutState.callText(): String = "$exchange ${hits.hitWords()}"

/** The exchange and the hits of a call [callText] wrote, or null when the text is not one. */
internal fun readCall(text: String): Pair<Int, Map<Fencer, Int>>? = readOrNull {
    val words = text.split(' ')
    words[0].toInt() to readHits(words.drop(1))
}
