package io.github.iirorantanen.hemascoreboard.bout

import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/** The version of what a scoreboard sends its judge. A judge's release that speaks another shows the scoreboard as "Different release". */
const val JUDGE_LINK_VERSION = 1

/** The words of the first line of [judgeText], the version first. */
private const val JUDGE_WORDS = 10

/**
 * The bout as the referee's device sends it to a judge's: the settings, the score, the counts of doubles and warnings, the
 * bout timer reading in whole seconds, "Last exchange" and the side arrangement. Without the fencers' names, the hits not
 * confirmed, the point log's entries and the custom rulesets. The reading is rounded up as [reading] rounds it, so the
 * text changes once a second while the bout timer runs, not at every frame.
 */
fun BoutState.judgeText(): String {
    val seconds = (timeRemaining.inWholeMilliseconds + 999) / 1000
    return "$JUDGE_LINK_VERSION ${seconds.seconds.inWholeNanoseconds} $timerRunning $inLastExchange $sidesSwapped " +
        "${score(Fencer.RED)} ${score(Fencer.BLUE)} $doubles ${warnings(Fencer.RED)} ${warnings(Fencer.BLUE)}\n${settings.toText()}"
}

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
    )
}
