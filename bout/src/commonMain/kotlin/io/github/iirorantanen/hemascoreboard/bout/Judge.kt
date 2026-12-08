package io.github.iirorantanen.hemascoreboard.bout

import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/** The version of what a scoreboard and its judges send each other. A judge's release that speaks another shows the scoreboard as "Different release". */
const val JUDGE_LINK_VERSION = 3

/** The most judges one scoreboard takes. */
const val MAX_JUDGES = 4

/**
 * The judge list with [device] joined as the judge of the lowest free number, 1 to [MAX_JUDGES], in number order; as it
 * was for a device already joined; or null when every number is taken.
 */
fun <D> Map<Int, D>.join(device: D): Map<Int, D>? {
    if (device in values) return this
    val number = (1..MAX_JUDGES).firstOrNull { it !in this } ?: return null
    return (this + (number to device)).entries.sortedBy { it.key }.associate { it.toPair() }
}

/** The judge list without [device]: the other judges keep their numbers. */
fun <D> Map<Int, D>.leave(device: D): Map<Int, D> = filterValues { it != device }

/** The words of the first line of [judgeText], the version first. */
private const val JUDGE_WORDS = 11

/**
 * The bout as the referee's device sends it to a judge's: the settings, the score, the counts of doubles and warnings, the
 * bout timer reading in whole seconds, "Last exchange", the side arrangement and the count of exchanges ended. Without the
 * fencers' names, the hits not confirmed, the calls, the point log's entries and the custom rulesets. The reading is rounded
 * up as [reading] rounds it, so the text changes once a second while the bout timer runs, not at every frame.
 */
fun BoutState.judgeText(): String = "$JUDGE_LINK_VERSION ${timeRemaining.secondsUp.seconds.inWholeNanoseconds} $timerRunning $inLastExchange $sidesSwapped " +
    "${score(Fencer.RED)} ${score(Fencer.BLUE)} $doubles ${warnings(Fencer.RED)} ${warnings(Fencer.BLUE)} $exchange\n${settings.toText()}"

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
    )
}

/** The call a judge's device sends for the hits entered on the bout [judgedBout] read: the exchange it is for, then the hits. */
fun BoutState.callText(): String = "$exchange ${hits.hitWords()}"

/** The exchange and the hits of a call [callText] wrote, or null when the text is not one. */
internal fun readCall(text: String): Pair<Int, Map<Fencer, Int>>? = readOrNull {
    val words = text.split(' ')
    words[0].toInt() to readHits(words.drop(1))
}
