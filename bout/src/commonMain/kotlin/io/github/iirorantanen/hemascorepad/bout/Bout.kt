package io.github.iirorantanen.hemascorepad.bout

import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

enum class Fencer { RED, BLUE }

/** The signal for a point gained by the fencer. */
private val Fencer.signal get() = Signal.entries.first { it.fencer == this }

sealed interface RefereeAction {
    data class AwardPoint(val fencer: Fencer) : RefereeAction

    /**
     * Takes one point off the fencer's score, or under hit points one hit point. A score never goes below 0. Taking the
     * last hit point ends the bout.
     */
    data class DeductPoint(val fencer: Fencer) : RefereeAction

    /**
     * A tap on one of the fencer's zones, under a ruleset with hits: enters that hit, changes the fencer's hit to it,
     * or clears it when it is the hit already entered. Nothing reaches the score before [ConfirmExchange].
     */
    data class EnterHit(val fencer: Fencer, val hit: Int) : RefereeAction

    /**
     * Ends the exchange whose hits are entered, and gives the points the bout's ruleset works out from them. With judges
     * connected, the hits are the calls combined: the referee's and each connected judge's sent call. Never waits for a judge.
     * Under hit points it does nothing once a fencer has none left.
     */
    data object ConfirmExchange : RefereeAction

    /**
     * The judges connected to the scoreboard, by number, as the judge link reports them. A judge no longer connected loses
     * the call sent for the exchange in progress.
     */
    data class ConnectJudges(val judges: Set<Int>) : RefereeAction

    /**
     * A connected judge's call for the exchange in progress, as [callText] on the judge's device wrote it. Taken once per
     * judge and exchange, and only while hits can be entered: a call for an exchange already ended is not.
     */
    data class SendCall(val judge: Int, val text: String) : RefereeAction

    /**
     * Records a double, with the doubles switch on: both fencers gain what the ruleset's double gives, none under the
     * built-in rulesets, or under hit points lose it, and hits entered and the judges' calls are cleared. Does nothing when [BoutState.doubleCanBeRecorded] is false.
     */
    data object RecordDouble : RefereeAction

    /**
     * Records a warning for the fencer, with the warnings switch on, at any time in the bout: no score changes, no signal
     * is given, and the hits entered stay. Under a ruleset whose warnings cost points, the warning also takes the cost the
     * ruleset sets for it from the fencer, as far as their score allows, as a deduction does, with its signals.
     */
    data class RecordWarning(val fencer: Fencer) : RefereeAction

    /**
     * Clears the hits being entered, if any, and leaves the judges' calls. Otherwise takes back the most recent entry in the point log, a point,
     * a deduction, an exchange, a double or a warning. There is no redo.
     */
    data object Undo : RefereeAction

    /** A tap on the bout timer: starts it, pauses it or resumes it. */
    data object ToggleTimer : RefereeAction

    /**
     * Corrects the paused bout timer's reading: [add] adds [TIMER_STEP], otherwise takes it off, stopping at 0:00 and at
     * the bout length, or in an extra time at 1:00. "Last exchange" follows the corrected reading, with no signal, and nothing else in the bout
     * changes. Not an entry in the point log. Does nothing when [BoutState.timerCanBeCorrected] is false.
     */
    data class CorrectTimer(val add: Boolean) : RefereeAction

    /** Exchanges which side of the display Red and Blue appear on. */
    data object SwapSides : RefereeAction

    /**
     * Clears the score, the point log, the bout timer and the fencers' names. The side arrangement and the settings are kept.
     * The [Scoreboard] keeps the result of a bout that has begun.
     */
    data object NewBout : RefereeAction

    /**
     * Gives the fencer a name, at once, also during a bout, without making a bout begun. The spaces at either end are
     * dropped, a line break becomes a space, and the name is cut to [LONGEST_NAME] characters. A name of only spaces
     * clears the fencer's name.
     */
    data class NameFencer(val fencer: Fencer, val name: String) : RefereeAction

    /**
     * Changes the ruleset, the bout length, the point cap, the flash switch, the sound switch, the volume buttons switch, the doubles switch, the theme, the warnings switch, simple mode, the pause switch and the count-up switch. Choosing a different ruleset sets the bout length and
     * the point cap, and whether each is on, to that ruleset's defaults, as [SaveRuleset] and [DeleteRuleset] do. The change applies from the next new bout,
     * or to this bout when it has not begun: no entry stands and the bout timer has not run. The flash switch, the sound switch, the volume buttons switch, the theme and the pause switch apply at once.
     * Simple mode changes what each of those is in effect, [Settings.inEffect], by the same rules.
     * A change stored for the next new bout applies to this bout once undo or [CorrectTimer] leaves it not begun.
     * The hits entered and not confirmed stay, except when a ruleset with other hit values or another way of scoring them applies to a bout not begun: that clears them.
     * A bout length below 30 seconds or a point cap below 1 is raised to that lowest value.
     */
    data class ChangeSettings(val settings: Settings) : RefereeAction

    /**
     * Saves a custom ruleset: a new one, or an edit of the custom ruleset [replacing], which keeps its place in the order
     * created. The name is kept as a fencer's name is, and the hit values highest first. The saved ruleset is chosen, with
     * its defaults, as [ChangeSettings] chooses a different ruleset: the editor edits only the chosen one. Does nothing when the
     * name has a [BoutState.rulesetNameProblem], the ruleset is not one the editor allows, or [replacing] is not a custom ruleset.
     */
    data class SaveRuleset(val ruleset: Ruleset, val replacing: Ruleset? = null) : RefereeAction

    /**
     * Deletes a custom ruleset. When it is the chosen one, Points only is chosen, with its defaults, as [ChangeSettings]
     * chooses a different ruleset. A bout under it keeps its copy. Does nothing to a built-in ruleset.
     */
    data class DeleteRuleset(val ruleset: Ruleset) : RefereeAction

    /**
     * Adds the ruleset of a shared ruleset, last among the custom rulesets, when [BoutState.readSharedRuleset] reads
     * [text] as one it adds. Chooses nothing, and the bout in progress is untouched. Does nothing otherwise.
     */
    data class AddSharedRuleset(val text: String) : RefereeAction
}

/** How the display looks. It never changes which fencer a colour stands for. */
enum class Theme(val label: String) {
    STANDARD("Standard"),
    LIGHT("Light"),
    FENCER_COLOURS("Fencer colours"),
}

/** The ruleset, a copy the bout keeps whatever becomes of a custom one, the bout length, the point cap, the flash switch, the sound switch, the volume buttons switch, the doubles switch, the theme, the warnings switch, simple mode, the pause switch, the count-up switch and the clicker switch. The bout length and the point cap can be switched off and keep their value while off. */
data class Settings(
    val boutLength: Duration = 3.minutes,
    val timerOn: Boolean = true,
    val pointCap: Int = 10,
    val pointCapOn: Boolean = true,
    val ruleset: Ruleset = Ruleset.POINTS_ONLY,
    /** Whether each signal is also given as a flash. Unlike the rest, a change takes effect at once, also during a bout. */
    val flashOn: Boolean = false,
    /** Whether the volume buttons score. Like the flash switch, a change takes effect at once, also during a bout. */
    val volumeButtonsOn: Boolean = false,
    /** Whether the referee can record doubles. Held back during a bout like the rest. */
    val doublesOn: Boolean = false,
    /** Whether the [sounded] signals also play from the speaker. Like the flash switch, a change takes effect at once, also during a bout. */
    val soundOn: Boolean = false,
    /** Like the flash switch, a change takes effect at once, also during a bout. */
    val theme: Theme = Theme.STANDARD,
    /** Whether the referee can record warnings. Held back during a bout like the doubles switch. */
    val warningsOn: Boolean = false,
    /** Whether simple mode is on, keeping the referee's own choices behind it: see [inEffect]. On for a scoreboard with no saved settings. */
    val simpleModeOn: Boolean = false,
    /** Whether each entry in the point log and each hit entered pauses a running bout timer. Like the flash switch, a change takes effect at once, also during a bout. */
    val pauseOn: Boolean = false,
    /**
     * Whether the bout timer counts up from 0:00, runs on past the bout length through the last exchange, and pauses at
     * each point, exchange or double entered during it. Held back during a bout like the bout length.
     */
    val countUpOn: Boolean = false,
    /** Whether the clicker keys score. Like the flash switch, a change takes effect at once, also during a bout. */
    val clickerOn: Boolean = false,
    /**
     * The phone's own name, which a judge's device sends the scoreboard it judges, or empty for none. Saved with the bout as
     * a line of its own, and not in [toText], so it goes into nothing else a scoreboard writes or sends.
     */
    val myName: String = "",
) {
    /**
     * The settings a bout is fenced under, as [BoutState.settings] holds them: these, or with simple mode on Points only,
     * with doubles, warnings, the flash, the sound, the volume buttons, the pause switch, the count-up switch and the clicker switch off and the Standard theme. The bout length and
     * the point cap stay. Simple mode itself is the referee's choice, so only [BoutState.nextSettings] holds it.
     */
    val inEffect: Settings
        get() = if (!simpleModeOn) {
            this
        } else {
            copy(ruleset = Ruleset.POINTS_ONLY, doublesOn = false, warningsOn = false, flashOn = false, soundOn = false, volumeButtonsOn = false, theme = Theme.STANDARD, simpleModeOn = false, pauseOn = false, countUpOn = false, clickerOn = false)
        }

    /** The first words of [toText], the bout length and the point cap with their switches, which a stored elimination has alone (ADR 0054). */
    internal fun boutLengthAndPointCapWords(): String = "${boutLength.inWholeNanoseconds} $timerOn $pointCap $pointCapOn"

    /** The settings written out as one line of a written-out bout. */
    internal fun toText(): String {
        // A custom ruleset is named CUSTOM where a built-in one is named, and its words follow the sound switch. The theme
        // comes next, then the warnings switch, which v1.8 leaves unread. A custom ruleset's double rules come last, as
        // the releases before them leave the words after the warnings switch unread. The simple mode switch is last, after
        // every word the builds before it read, and the pause switch and the count-up switch after it, for the same reason.
        // A custom ruleset's exchange limit follows the count-up switch, the last word the builds before it read, and its
        // last-exchange time follows the exchange limit, and its warning cost the time, for the same reason. The clicker
        // switch is last, after the warning cost, for the same reason, and a custom ruleset's warning limit after it, then
        // its warning limit across bouts, then whether its scores go below 0, then its losing score.
        val builtIn = Ruleset.builtIn.entries.firstOrNull { it.value == ruleset }?.key
        return "${boutLengthAndPointCapWords()} ${builtIn ?: "CUSTOM"} $flashOn $volumeButtonsOn $doublesOn $soundOn" +
            (if (builtIn == null) " ${ruleset.toWordsBeforeDoubles()}" else "") + " ${theme.name} $warningsOn" +
            (if (builtIn == null) " ${ruleset.doubleWords()}" else "") + " $simpleModeOn $pauseOn $countUpOn" +
            (if (builtIn == null) " ${ruleset.exchangeLimitWords()} ${ruleset.lastExchangeWord()} ${ruleset.warningCostWords()}" else "") + " $clickerOn" +
            (if (builtIn == null) " ${ruleset.warningLimitWords()} ${ruleset.warningLimitAcrossBoutsWords()} ${ruleset.belowZero} ${ruleset.losingScoreWords()}" else "")
    }
}

internal fun readSettings(text: String): Settings {
    val words = text.split(' ')
    val (boutLength, timerOn, pointCap, pointCapOn) = words
    val custom = words.getOrNull(4) == "CUSTOM"
    // A custom ruleset's words that follow the count-up switch: its exchange limit, last-exchange time and warning cost.
    val wordsAfterCountUp = EXCHANGE_LIMIT_WORDS + 1 + WARNING_COST_WORDS + EACH_WARNING_COST_WORDS
    val themeAt = 9 + if (custom) RULESET_WORDS else 0
    // v1.2 and earlier wrote four words, before rulesets: those settings are Points only.
    val ruleset = when {
        words.size <= 4 -> Ruleset.POINTS_ONLY
        // Only this release and later write a custom ruleset; its double rules, where written, follow the warnings switch,
        // and its exchange limit, last-exchange time and warning cost, where written, the count-up switch, and its warning
        // limit, warning limit across bouts, whether its scores go below 0 and its losing score, where written, the clicker switch.
        words[4] == "CUSTOM" -> readRuleset(
            words.subList(9, themeAt) + words.drop(themeAt + 2).take(DOUBLE_RULE_WORDS) +
                words.drop(themeAt + 2 + DOUBLE_RULE_WORDS + 3).take(wordsAfterCountUp) +
                words.drop(themeAt + 2 + DOUBLE_RULE_WORDS + 3 + wordsAfterCountUp + 1).take(WARNING_LIMIT_WORDS + WARNING_LIMIT_ACROSS_BOUTS_WORDS + BELOW_ZERO_WORDS + LOSING_SCORE_WORDS),
        )
        else -> Ruleset.builtIn.getValue(words[4])
    }
    // v1.4 and earlier wrote no flash switch: those settings have the flash off.
    val flashOn = if (words.size > 5) words[5].toBooleanStrict() else false
    // v1.5 and earlier wrote no volume buttons switch: those settings have it off.
    val volumeButtonsOn = if (words.size > 6) words[6].toBooleanStrict() else false
    // v1.5 and earlier wrote no doubles switch: those settings have it off.
    val doublesOn = if (words.size > 7) words[7].toBooleanStrict() else false
    // v1.7 and earlier wrote no sound switch: those settings have it off.
    val soundOn = if (words.size > 8) words[8].toBooleanStrict() else false
    // v1.7 and earlier wrote no theme, nor did the builds with custom rulesets before it: those settings are Standard.
    // A theme a newer release adds is Standard here, and words it adds after the warnings switch, and after a custom
    // ruleset's double rules, are left unread.
    val theme = Theme.entries.firstOrNull { words.size > themeAt && it.name == words[themeAt] } ?: Theme.STANDARD
    // v1.8 and earlier wrote no warnings switch: those settings have it off.
    val warningsOn = words.getOrNull(themeAt + 1)?.toBooleanStrict() ?: false
    // v1.8 and earlier, and the builds before simple mode, wrote no simple mode switch: those settings have it off.
    val simpleModeAt = themeAt + 2 + if (custom) DOUBLE_RULE_WORDS else 0
    val simpleModeOn = words.getOrNull(simpleModeAt)?.toBooleanStrict() ?: false
    // v1.8 and earlier, and the builds before the pause switch, wrote none: those settings have it off.
    val pauseOn = words.getOrNull(simpleModeAt + 1)?.toBooleanStrict() ?: false
    // The builds before the count-up switch wrote none: those settings have it off.
    val countUpOn = words.getOrNull(simpleModeAt + 2)?.toBooleanStrict() ?: false
    // v1.8 and every build before the clicker switch wrote none, each of them no word after its last: those settings have it off.
    val clickerAt = simpleModeAt + 3 + if (custom) wordsAfterCountUp else 0
    val clickerOn = words.getOrNull(clickerAt)?.toBooleanStrict() ?: false
    return Settings(boutLength.toLong().nanoseconds, timerOn.toBooleanStrict(), pointCap.toInt(), pointCapOn.toBooleanStrict(), ruleset, flashOn, volumeButtonsOn, doublesOn, soundOn, theme, warningsOn, simpleModeOn, pauseOn, countUpOn, clickerOn)
        // No version writes values below the lowest, and a point cap of 0 would block every point.
        .also { require(it.boutLength >= LOWEST_BOUT_LENGTH && it.pointCap >= LOWEST_POINT_CAP) }
}

/** What starts the line of a written-out bout that holds My name. */
private const val MY_NAME_WORDS = "my name "

/** My name as the line among [lines] that holds it gives it, or empty for none. */
private fun readMyName(lines: List<String>): String = lines.lastOrNull { it.startsWith(MY_NAME_WORDS) }?.let { cutName(it.removePrefix(MY_NAME_WORDS), LONGEST_MY_NAME) }.orEmpty()

/** How far one correction moves the bout timer's reading. */
val TIMER_STEP = 5.seconds

/** The length of an extra time. */
private val EXTRA_TIME = 1.minutes

/** The most characters a fencer's name or a ruleset's name has: a half is half a phone's width. */
const val LONGEST_NAME = 24

/**
 * A fencer's name or a ruleset's name as the bout keeps it, or null for no name. A line break would end the line it is
 * stored on, and a cut keeps no half of a character, such as an emoji, written in two.
 */
internal fun cleanedName(name: String): String? = cutName(name, LONGEST_NAME).ifEmpty { null }

/** [name] as [cleanedName] keeps it, cut at [length] characters, or empty for no name. */
internal fun cutName(name: String, length: Int): String {
    val cut = name.map { if (it.isISOControl()) ' ' else it }.joinToString("").trim().take(length)
    return (if (cut.lastOrNull()?.isHighSurrogate() == true) cut.dropLast(1) else cut).trimEnd()
}

// Stored text can come from another version or be damaged: every conversion then fails with a RuntimeException.
internal inline fun <T> readOrNull(read: () -> T): T? = try {
    read()
} catch (e: RuntimeException) {
    null
}

/**
 * A bout timer reading as the display shows it, in minutes and seconds.
 * Rounded up to whole seconds, so 0:00 shows only once the bout timer has stopped.
 */
fun Duration.reading(): String = minutesAndSeconds(secondsUp)

/** Whole seconds, rounded up; below zero too, where a count-up bout timer runs on past the bout length, or in an extra time past 1:00. */
internal val Duration.secondsUp: Long get() = -(-inWholeMilliseconds).floorDiv(1000L)

/** A count-up reading, as of the timer, in the bout timer's form: whole seconds passed, rounded down, with no upper limit. */
fun Duration.passedReading(): String = minutesAndSeconds(inWholeSeconds)

private fun minutesAndSeconds(seconds: Long) = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

data class BoutUpdate(val state: BoutState, val signals: List<Signal>)

/**
 * One entry in the point log, an awarded point, a deduction, an exchange, a double or a warning: the fencer who gained or
 * lost [points], or was warned, the bout timer reading at that moment, and the score after it.
 */
data class LoggedPoint(
    /** Null only for an exchange that gave no points, gave points to both fencers or under hit points took from both, and for a double. */
    val fencer: Fencer?,
    val timeRemaining: Duration,
    val red: Int,
    val blue: Int,
    /** A deduction, or an exchange under a ruleset where the lower hit loses the difference that took [points] from the fencer. */
    val deduction: Boolean = false,
    val points: Int = 1,
    /**
     * An exchange's hits, one per fencer who landed one. Empty for an awarded point or a deduction, but for the exchange
     * a deduction is where the lower hit loses the difference.
     */
    val hits: Map<Fencer, Int> = emptyMap(),
    /** A double: no fencer and no hits, and [points] gained by each fencer. */
    val double: Boolean = false,
    /** An exchange with a hit under a ruleset where each fencer's hit counts: each fencer with a hit gained it. */
    val eachHitCounts: Boolean = false,
    /** A warning for the fencer: no hits, and [points] 0, or the points the ruleset's warning cost took from the fencer. */
    val warning: Boolean = false,
    /** An exchange or a double under a ruleset with hit points: the hit points each fencer lost, for each who lost any. */
    val hitPointsLost: Map<Fencer, Int> = emptyMap(),
    /**
     * An exchange confirmed with judges connected: the calls its [hits] were combined from, by who made each, [REFEREE]
     * for the referee's and the judge's number for a judge's. Empty otherwise.
     */
    val calls: Map<Int, Map<Fencer, Int>> = emptyMap(),
    /** The extra time the entry was made in, 1 for the first, or 0 for none. */
    val extraTime: Int = 0,
)

/** The score of a warning's fencer before the warning's cost. */
private fun LoggedPoint.scoredBefore(): Int = (if (fencer == Fencer.RED) red else blue) + points

/** The referee's place among an exchange's calls, where each judge's is the judge's number. */
const val REFEREE = 0

/**
 * Each fencer's hit from the [calls] of an exchange: the one more than half of the calls give, "no hit" counting as one,
 * and where none does the [REFEREE]'s.
 */
private fun combined(calls: Map<Int, Map<Fencer, Int>>): Map<Fencer, Int> = Fencer.entries.mapNotNull { fencer ->
    val majority = calls.values.groupingBy { it[fencer] }.eachCount().entries.firstOrNull { it.value * 2 > calls.size }
    val hit = if (majority != null) majority.key else calls.getValue(REFEREE)[fencer]
    hit?.let { fencer to it }
}.toMap()

/** Each fencer's hit as the bout writes it out, in the order of Fencer.entries, "-" for none. */
internal fun Map<Fencer, Int>.hitWords() = Fencer.entries.joinToString(" ") { "${this[it] ?: "-"}" }

/** The hits [hitWords] wrote. */
internal fun readHits(words: List<String>): Map<Fencer, Int> {
    require(words.size == Fencer.entries.size)
    return Fencer.entries.zip(words).filter { it.second != "-" }.associate { it.first to it.second.toInt() }
}

/** The hit points each fencer lost from the score before, [red] and [blue], to the score after, for each who lost any. */
private fun hitPointsLost(red: Int, blue: Int, after: LoggedPoint) =
    mapOf(Fencer.RED to red - after.red, Fencer.BLUE to blue - after.blue).filterValues { it > 0 }

/**
 * The entry for an exchange, from the score before it: the higher hit minus the lower goes to the fencer with the
 * higher, and equal hits give nothing. Where each fencer's hit counts, each fencer gains their own hit instead. Under
 * hit points, each fencer's hit takes its value from the other fencer's hit points, which never go below 0. Where the
 * lower hit loses the difference, both fencers' hits take it from the fencer with the lower, down to 0 where scores
 * stop there, and that fencer's entry is a deduction of what it took, or with nothing taken an entry of no points.
 */
private fun exchangeEntry(hits: Map<Fencer, Int>, ruleset: Ruleset, timeRemaining: Duration, red: Int, blue: Int): LoggedPoint {
    val redHit = hits[Fencer.RED] ?: 0
    val blueHit = hits[Fencer.BLUE] ?: 0
    if (ruleset.lowerLoses && hits.size == Fencer.entries.size && redHit != blueHit) {
        val loser = if (redHit < blueHit) Fencer.RED else Fencer.BLUE
        val before = if (loser == Fencer.RED) red else blue
        val after = (before - abs(redHit - blueHit)).let { if (ruleset.belowZero) it else it.coerceAtLeast(0) }
        val taken = before - after
        val (redAfter, blueAfter) = if (loser == Fencer.RED) after to blue else red to after
        return LoggedPoint(loser.takeIf { taken > 0 }, timeRemaining, redAfter, blueAfter, deduction = taken > 0, points = taken, hits = hits)
    }
    if (ruleset.hitPoints) {
        // The fencer whose hit alone took hit points, as a Red signal means Red's hit counted.
        val entry = LoggedPoint(hits.keys.singleOrNull(), timeRemaining, (red - blueHit).coerceAtLeast(0), (blue - redHit).coerceAtLeast(0), points = 0, hits = hits)
        return entry.copy(hitPointsLost = hitPointsLost(red, blue, entry))
    }
    // With no hit, as judges' calls can combine to, nobody gained: the entry of no points below.
    if (ruleset.eachHitCounts && hits.isNotEmpty()) {
        val alone = hits.keys.singleOrNull()
        return LoggedPoint(alone, timeRemaining, red + redHit, blue + blueHit, points = alone?.let { hits.getValue(it) } ?: 0, hits = hits, eachHitCounts = true)
    }
    val points = abs(redHit - blueHit)
    return when {
        redHit > blueHit -> LoggedPoint(Fencer.RED, timeRemaining, red + points, blue, points = points, hits = hits)
        blueHit > redHit -> LoggedPoint(Fencer.BLUE, timeRemaining, red, blue + points, points = points, hits = hits)
        else -> LoggedPoint(null, timeRemaining, red, blue, points = 0, hits = hits)
    }
}

data class BoutState(
    /** The settings this bout started with. They hold for the whole bout. */
    val settings: Settings = Settings(),
    /** The settings the referee has chosen for the next new bout. */
    val nextSettings: Settings = settings,
    /** Every point still standing, oldest first. The score is the last entry's score. */
    val log: List<LoggedPoint> = emptyList(),
    /** Below zero once a count-up bout timer has run past the bout length, or in an extra time past 1:00. */
    val timeRemaining: Duration = settings.boutLength,
    val timerRunning: Boolean = false,
    /**
     * Set when the ruleset's [Ruleset.lastExchange] remains, or when counting up that long before the bout length, or in an
     * extra time before 1:00, and kept for the rest of the bout unless a [RefereeAction.CorrectTimer] takes the reading
     * above it or an extra time starts.
     */
    val inLastExchange: Boolean = false,
    /** The side arrangement: whether Red and Blue have swapped sides of the display. */
    val sidesSwapped: Boolean = false,
    /** The hits entered for the exchange not yet confirmed, one per fencer at most. Not written out. */
    val hits: Map<Fencer, Int> = emptyMap(),
    /** The fencers' names the referee entered, none by default. */
    val names: Map<Fencer, String> = emptyMap(),
    /** The custom rulesets the referee saved, in the order created. Kept by a new bout, as the settings are. */
    val customRulesets: List<Ruleset> = emptyList(),
    /** The judges connected to the scoreboard, by number. Not written out. */
    val judges: Set<Int> = emptySet(),
    /** The calls the connected judges sent for the exchange in progress, by judge. Not written out. */
    val calls: Map<Int, Map<Fencer, Int>> = emptyMap(),
    /**
     * Counts the exchanges ended by Confirm, a double or a new bout, so a judge's call names the exchange it is for and a
     * judge's device sees the exchange end. Not written out.
     */
    val exchange: Int = 0,
    /**
     * For a pool bout, each fencer's warnings stored with the other recorded bouts of their pool that count, and for an
     * elimination bout their pool's count and their other recorded elimination bouts' warnings, which the Scoreboard
     * sets; empty for a plain bout. Not written out.
     */
    val otherBoutsWarnings: Map<Fencer, Int> = emptyMap(),
    /** On a judge's device, the referee's bout has ended, whichever way: [judgedBout] rebuilds only the counts. Not written out. */
    val endedForJudge: Boolean = false,
    /**
     * On a judge's device, the exchanges standing in the referee's point log, 0 while the exchange limit is off:
     * [judgedBout] rebuilds only the counts. Not written out.
     */
    val exchangesForJudge: Int? = null,
    /** The extra times started in this bout: above 0, the bout is in the last of them until a new bout. */
    val extraTimes: Int = 0,
) {
    /**
     * The rulesets the referee can choose: the built-in ones, then the custom ones in the order created, then the chosen
     * one when it is none of them, as a pool another browser tab started under a custom ruleset this tab does not hold.
     */
    val rulesets: List<Ruleset>
        get() = held.let { if (nextSettings.ruleset in it) it else it + nextSettings.ruleset }

    /** The rulesets this scoreboard holds: the built-in ones and the custom ones, without a chosen one it does not hold. */
    internal val held: List<Ruleset> get() = Ruleset.builtIn.values + customRulesets

    /**
     * Why [name] cannot be saved as the name of a custom ruleset, the one [editing] or a new one, or null when it can.
     * The name is unique among all rulesets, the built-in ones included, once kept as a fencer's name is.
     */
    fun rulesetNameProblem(name: String, editing: Ruleset?): String? {
        val kept = cleanedName(name) ?: return "Name the ruleset"
        return "A ruleset of this name exists".takeIf { held.any { it != editing && it.label == kept } }
    }

    /**
     * The bout written out as text, for the device to store. [fromText] reads it back.
     * Whether the bout timer is running is left out: a bout read back is paused.
     */
    fun toText(): String = (
        listOf(settings.toText(), nextSettings.toText(), "${timeRemaining.inWholeNanoseconds} $inLastExchange $sidesSwapped${extraTimeWord()}") +
            log.map {
                val time = it.timeRemaining.inWholeNanoseconds
                when {
                    // The fencer and the points are worked out again from the hits when read back.
                    // An exchange combined to no hit has none, and its calls. v1.8 and earlier read no calls, so they read no
                    // bout holding one.
                    it.hits.isNotEmpty() || it.calls.isNotEmpty() ->
                        "exchange $time ${it.red} ${it.blue} ${it.hits.hitWords()}" +
                            it.calls.entries.joinToString("") { (who, hits) -> " $who ${hits.hitWords()}" }
                    it.double -> "double $time ${it.red} ${it.blue}"
                    // v1.8 and earlier read no warning, so they read no bout holding one.
                    else -> "${it.fencer} $time ${it.red} ${it.blue}" + when {
                        it.deduction -> " deduction"
                        it.warning -> " warning"
                        else -> ""
                    }
                }
            } +
            // After the point log, as v1.7 and earlier wrote no names.
            names.map { (fencer, name) -> "name $fencer $name" } +
            customRulesets.map { "ruleset ${it.toWords()}" } +
            // Last, as v1.8 wrote none.
            listOfNotNull(nextSettings.myName.ifEmpty { null }?.let { "$MY_NAME_WORDS$it" })
        ).joinToString("\n")

    /**
     * The last word of the bout timer's line, only in a bout with an extra time (ADR 0057): the entries that stood in the
     * point log when each started, " 12" or " 12,18". v1.9 and earlier leave it unread.
     */
    private fun extraTimeWord(): String =
        if (extraTimes == 0) "" else (1..extraTimes).joinToString(",", prefix = " ") { number -> "${log.count { it.extraTime < number }}" }

    companion object {
        /** The bout [toText] of any release since v0.5 wrote, paused, or null when the text is not such a bout. */
        fun fromText(text: String): BoutState? = readOrNull {
            val lines = text.lines()
            val timerWords = lines[2].split(' ')
            val (timeRemaining, inLastExchange, sidesSwapped) = timerWords
            // v1.9 and earlier wrote no fourth word: those bouts have no extra time.
            val extraTimeStarts = if (timerWords.size > 3) timerWords[3].split(',').map { it.toInt() } else emptyList()
            val settings = readSettings(lines[0])
            // v1.7 and earlier wrote no names: those bouts have none. Only this release and later write custom rulesets, and My name.
            val (myNameLines, boutLines) = lines.drop(3).partition { it.startsWith(MY_NAME_WORDS) }
            val (nameLines, otherLines) = boutLines.partition { it.startsWith("name ") }
            val (rulesetLines, logLines) = otherLines.partition { it.startsWith("ruleset ") }
            BoutState(
                settings = settings,
                nextSettings = readSettings(lines[1]).copy(myName = readMyName(myNameLines)),
                names = nameLines.associate { line ->
                    val (_, fencer, name) = line.split(' ', limit = 3)
                    Fencer.valueOf(fencer) to name
                },
                customRulesets = rulesetLines.map { readRuleset(it.split(' ').drop(1)) },
                log = logLines.map { line ->
                    val words = line.split(' ')
                    val (fencer, time, red, blue) = words
                    if (fencer == "double") {
                        require(words.size == 4)
                        // What a double gave is the bout's ruleset's, as a double written before the double rules gave none.
                        return@map LoggedPoint(null, time.toLong().nanoseconds, red.toInt(), blue.toInt(), points = settings.ruleset.doublePoints, double = true)
                    }
                    if (fencer == "exchange") {
                        // The hits, then each call as who made it and its hits; v1.8 and earlier wrote no calls.
                        val (hitWords, callWords) = words.drop(4).let { it.take(Fencer.entries.size) to it.drop(Fencer.entries.size) }
                        val hits = readHits(hitWords)
                        val calls = callWords.chunked(1 + Fencer.entries.size).associate { it[0].toInt() to readHits(it.drop(1)) }
                        require((hits.isNotEmpty() || calls.isNotEmpty()) && (calls.values + hits).all { it.values.all { hit -> hit in settings.ruleset.hits } })
                        return@map exchangeEntry(hits, settings.ruleset, time.toLong().nanoseconds, 0, 0)
                            .copy(red = red.toInt(), blue = blue.toInt(), calls = calls)
                    }
                    // An awarded point has four words, as v1.1 and earlier wrote every entry; a deduction or a warning adds a fifth.
                    val entry = LoggedPoint(Fencer.valueOf(fencer), time.toLong().nanoseconds, red.toInt(), blue.toInt())
                    when (words.drop(4)) {
                        emptyList<String>() -> entry
                        listOf("deduction") -> entry.copy(deduction = true)
                        listOf("warning") -> entry.copy(points = 0, warning = true)
                        else -> error("Not an entry: $line")
                    }
                }.let { read ->
                    // The hit points an exchange or a double took, whether a warning took a point, and what an exchange took
                    // where the lower hit loses the difference, are worked out again from the score before it, which the
                    // entry before holds.
                    val start = if (settings.ruleset.hitPoints) settings.pointCap else 0
                    read.mapIndexed { i, entry ->
                        val before = read.getOrNull(i - 1)
                        val red = before?.red ?: start
                        val blue = before?.blue ?: start
                        when {
                            // A warning takes from its own fencer only, so the fall in the total is its cost.
                            entry.warning -> entry.copy(points = (red + blue - entry.red - entry.blue).coerceAtLeast(0))
                            settings.ruleset.lowerLoses && entry.hits.isNotEmpty() ->
                                exchangeEntry(entry.hits, settings.ruleset, entry.timeRemaining, red, blue).copy(red = entry.red, blue = entry.blue, calls = entry.calls)
                            !settings.ruleset.hitPoints || entry.hits.isEmpty() && !entry.double -> entry
                            else -> entry.copy(hitPointsLost = hitPointsLost(red, blue, entry))
                        }.copy(extraTime = extraTimeStarts.count { it <= i })
                    }
                },
                extraTimes = extraTimeStarts.size,
                timeRemaining = timeRemaining.toLong().nanoseconds,
                inLastExchange = inLastExchange.toBooleanStrict(),
                sidesSwapped = sidesSwapped.toBooleanStrict(),
            )
        }

        /**
         * A bout not begun with the settings [toText] wrote, and the settings for the next new bout, the side arrangement and each custom ruleset where they read:
         * for text whose bout [fromText] cannot read. Null when the settings cannot be read either.
         */
        internal fun newBoutFromText(text: String): BoutState? {
            val lines = text.lines()
            val settings = readOrNull { readSettings(lines[0]) } ?: return null
            return BoutState(
                settings = settings,
                nextSettings = (readOrNull { readSettings(lines[1]) } ?: settings).copy(myName = readMyName(lines)),
                sidesSwapped = readOrNull { lines[2].split(' ')[2].toBooleanStrict() } ?: false,
                customRulesets = lines.filter { it.startsWith("ruleset ") }.mapNotNull { readOrNull { readRuleset(it.split(' ').drop(1)) } },
            )
        }
    }

    /** The fencer's score, or under a ruleset with hit points their hit points left, which start at the point cap's value. */
    fun score(fencer: Fencer): Int {
        val start = if (settings.ruleset.hitPoints) settings.pointCap else 0
        return when (fencer) {
            Fencer.RED -> log.lastOrNull()?.red ?: start
            Fencer.BLUE -> log.lastOrNull()?.blue ?: start
        }
    }

    /** Null when the point cap is off, so no score ever equals it. */
    private val pointCap: Int? get() = settings.pointCap.takeIf { settings.pointCapOn }

    /**
     * A fencer's score has reached or passed the point cap, or a warning that cost a point there stands, or under hit points
     * a fencer has none left: under a ruleset with hits no hit can be entered, and a double that gives points cannot be recorded.
     */
    internal val reachedPointCap: Boolean get() = when {
        settings.ruleset.hitPoints -> Fencer.entries.any { score(it) == 0 }
        // A warning that cost a point at the point cap keeps the bout ended while it stands, though it took the score below.
        else -> pointCap?.let { cap -> Fencer.entries.any { score(it) >= cap } || log.any { it.warning && it.points > 0 && it.scoredBefore() >= cap } } ?: false
    }

    /** The doubles in the point log have reached the ruleset's double limit: the bout has ended, lost by both fencers. */
    val reachedDoubleLimit: Boolean get() = settings.ruleset.doubleLimitOn && doubles >= settings.ruleset.doubleLimit

    /**
     * The exchanges in the point log, each confirmed exchange and each double, have reached the ruleset's exchange limit:
     * the bout has ended. A warning, a deduction and a halt with no hit are no exchange.
     */
    val reachedExchangeLimit: Boolean get() = settings.ruleset.exchangeLimitOn && exchangesStanding >= settings.ruleset.exchangeLimit

    /** The exchanges standing in the point log, as the exchange limit counts them; on a judge's device the referee's, and 0 while the limit is off. */
    val exchangesStanding: Int get() = exchangesForJudge ?: log.count { it.double || it.hits.isNotEmpty() || it.calls.isNotEmpty() }

    /**
     * With the warnings switch on, the fencer's warnings in the point log have reached the ruleset's warning limit, or in a
     * pool or elimination bout, with their [otherBoutsWarnings], its warning limit across bouts: the bout has ended, lost by them.
     */
    fun reachedWarningLimit(fencer: Fencer): Boolean =
        settings.warningsOn && (settings.ruleset.warningLimitOn && warnings(fencer) >= settings.ruleset.warningLimit || reachedWarningLimitAcrossBouts(fencer))

    /**
     * With the warnings switch on, a warning of the pool or elimination bout's has brought the fencer's warnings to the warning limit across bouts.
     * A fencer kept in at the limit fences their next bout until its first warning.
     */
    internal fun reachedWarningLimitAcrossBouts(fencer: Fencer): Boolean = settings.warningsOn &&
        settings.ruleset.warningLimitAcrossBoutsOn &&
        warnings(fencer) > 0 &&
        otherBoutsWarnings[fencer]?.let { it + warnings(fencer) >= settings.ruleset.warningLimitAcrossBouts } == true

    /** The fencer reached a warning limit that disqualifies: the limit across bouts, or the warning limit under "Disqualified". */
    internal fun disqualified(fencer: Fencer): Boolean =
        reachedWarningLimitAcrossBouts(fencer) || settings.ruleset.warningLimitDisqualifies && reachedWarningLimit(fencer)

    /** Either fencer has reached the warning limit. */
    private val anyAtWarningLimit: Boolean get() = Fencer.entries.any(::reachedWarningLimit)

    /** The bout has ended lost by both fencers: at the double limit, or with both at the warning limit. */
    val lostByBoth: Boolean get() = reachedDoubleLimit || Fencer.entries.all(::reachedWarningLimit)

    /** The one fencer the warning limit lost the bout for, or null where it lost it for neither or for both. */
    internal val lostAtWarningLimit: Fencer? get() = Fencer.entries.singleOrNull(::reachedWarningLimit)?.takeUnless { lostByBoth }

    /** Under a ruleset whose scores go below 0, with its losing score on, a fencer's score is at or below it: the bout has ended. */
    internal val reachedLosingScore: Boolean get() =
        settings.ruleset.belowZero && settings.ruleset.losingScoreOn && Fencer.entries.any { score(it) <= settings.ruleset.losingScore }

    /**
     * An entry made in the extra time has left the scores unequal: the bout has ended. A double and a warning that cost
     * nothing never do, also where undo past the start of the extra time has left the scores unequal.
     */
    internal val decidedInExtraTime: Boolean get() = extraTimes > 0 &&
        score(Fencer.RED) != score(Fencer.BLUE) &&
        log.any { it.extraTime == extraTimes && !it.double && !(it.warning && it.points == 0) }

    /**
     * The point cap, the double limit, the exchange limit, the warning limit, the losing score or an entry in an extra time
     * has ended the bout, or on a judge's device the referee's bout has ended, whichever way.
     */
    private val ended: Boolean get() = endedForJudge || reachedPointCap || reachedDoubleLimit || reachedExchangeLimit || anyAtWarningLimit || reachedLosingScore || decidedInExtraTime

    /** The log with [entry] made now. */
    private fun logWith(entry: LoggedPoint): List<LoggedPoint> = log + entry.copy(extraTime = extraTimes)

    /**
     * Until the point cap, the double limit, the exchange limit, the warning limit, the losing score or an entry in an extra
     * time ends the bout, on a judge's device the referee's: under a ruleset with hits, the referee or a judge can enter hits.
     */
    val hitsCanBeEntered: Boolean get() = !ended

    /**
     * A tap on the fencer's half awards them a point: under a ruleset without hits, before the double limit, the warning
     * limit and the losing score, and until an extra time is decided, with the fencer below the point cap. A double can take a score past the point cap.
     */
    fun pointCanBeAwarded(fencer: Fencer): Boolean =
        settings.ruleset.hits.isEmpty() && !reachedDoubleLimit && !anyAtWarningLimit && !reachedLosingScore && !decidedInExtraTime && pointCap?.let { score(fencer) < it } != false

    /** A hold deducts a point from the fencer, or under hit points a hit point: while they have one, or always under a ruleset whose scores go below 0. */
    fun pointCanBeDeducted(fencer: Fencer): Boolean = score(fencer) > 0 || settings.ruleset.belowZero

    /**
     * The bout is under a ruleset with hits, the rulesets judges connect under: the judges' calls count. In a bout under a
     * ruleset without, as one begun before the referee chose a ruleset with hits for the next, the judges connected make no call.
     */
    val judgesCall: Boolean get() = settings.ruleset.hits.isNotEmpty()

    /**
     * The ruleset chosen for the next bout, as simple mode leaves it, has hits: judges can connect. Choosing one without
     * hits, or simple mode, disconnects them at once, also during a bout; choosing another with hits keeps them.
     */
    val judgesCanConnect: Boolean get() = nextSettings.inEffect.ruleset.hits.isNotEmpty()

    /** Spectators can connect under every ruleset, and not in simple mode, which hides their switch and disconnects them at once. */
    val spectatorsCanConnect: Boolean get() = !nextSettings.simpleModeOn

    /** The doubles in the point log. */
    val doubles: Int get() = log.count { it.double }

    /** The fencer's warnings in the point log. */
    fun warnings(fencer: Fencer): Int = log.count { it.warning && it.fencer == fencer }

    /**
     * With the doubles switch on, before the double limit, the exchange limit, the warning limit and the losing score, and
     * until an extra time is decided, while either fencer can still be awarded a point; for a double that gives points, while no score has reached the point cap.
     */
    val doubleCanBeRecorded: Boolean get() = settings.doublesOn &&
        !reachedDoubleLimit &&
        !reachedExchangeLimit &&
        !anyAtWarningLimit &&
        !reachedLosingScore &&
        !decidedInExtraTime &&
        when {
            settings.ruleset.hits.isEmpty() && settings.ruleset.doublePoints == 0 -> pointCap?.let { cap -> Fencer.entries.any { score(it) < cap } } ?: true
            else -> !reachedPointCap
        }

    /**
     * The [timeRemaining] of this bout as the bout timer shows it: the time remaining, or with the count-up switch on the
     * time elapsed, rounded down, so 0:00 shows until the first second has passed.
     */
    fun reading(timeRemaining: Duration): String = reading(timeRemaining, timerLength)

    /** The reading of [entry] in the point log, in the extra time it was made in, or in none. */
    internal fun reading(entry: LoggedPoint): String = reading(entry.timeRemaining, lengthIn(entry.extraTime))

    private fun reading(timeRemaining: Duration, length: Duration): String =
        if (settings.countUpOn) (length - timeRemaining).passedReading() else timeRemaining.reading()

    /** What the bout timer counts down from, or up towards: the bout length, or in an extra time its length. */
    private fun lengthIn(extraTime: Int): Duration = if (extraTime > 0) EXTRA_TIME else settings.boutLength

    private val timerLength: Duration get() = lengthIn(extraTimes)

    /**
     * The time remaining as a judge's or spectator's device is sent it. Counting up, that device takes it from the bout
     * length, also in an extra time, which it is not told of.
     */
    internal val timeRemainingSent: Duration get() = if (settings.countUpOn) timeRemaining + settings.boutLength - timerLength else timeRemaining

    /**
     * On an elimination bout with equal scores, an extra time can start: the bout timer is on and has run out, or counting
     * up is paused with "Last exchange" shown, and nothing else has ended the bout. The Scoreboard knows the rest.
     */
    internal val extraTimeCanStart: Boolean get() =
        settings.timerOn && !timerRunning && !ended && if (settings.countUpOn) inLastExchange else timeRemaining == Duration.ZERO

    /** The bout in its next extra time, with the bout timer paused at its start. */
    internal fun withExtraTime(): BoutState = copy(timeRemaining = EXTRA_TIME, inLastExchange = false, extraTimes = extraTimes + 1)

    fun handle(action: RefereeAction): BoutUpdate {
        val update = take(action)
        // With the pause switch on, each entry the scoreboard takes pauses the bout timer; an action it ignores changes nothing.
        val entry = when (action) {
            is RefereeAction.AwardPoint, is RefereeAction.DeductPoint, is RefereeAction.EnterHit, RefereeAction.ConfirmExchange, RefereeAction.RecordDouble, is RefereeAction.RecordWarning -> true
            else -> false
        }
        // Counting up, a point, an exchange or a double entered in the last exchange ends it, and pauses the bout timer.
        val endsLastExchange = settings.countUpOn &&
            inLastExchange &&
            (action is RefereeAction.AwardPoint || action == RefereeAction.ConfirmExchange || action == RefereeAction.RecordDouble)
        return if ((settings.pauseOn && entry || endsLastExchange) && update.state != this) update.copy(state = update.state.copy(timerRunning = false)) else update
    }

    private fun take(action: RefereeAction): BoutUpdate = when (action) {
        is RefereeAction.AwardPoint -> if (!pointCanBeAwarded(action.fencer)) {
            BoutUpdate(this, emptyList())
        } else {
            val red = score(Fencer.RED) + if (action.fencer == Fencer.RED) 1 else 0
            val blue = score(Fencer.BLUE) + if (action.fencer == Fencer.BLUE) 1 else 0
            val after = copy(log = logWith(LoggedPoint(action.fencer, timeRemaining, red, blue)))
            // The bout ends once: the second fencer reaching the point cap gives no second signal.
            val ends = !reachedPointCap && (after.reachedPointCap || after.decidedInExtraTime)
            BoutUpdate(after.copy(timerRunning = timerRunning && !ends), listOf(action.fencer.signal) + listOfNotNull(Signal.END_OF_BOUT.takeIf { ends }))
        }
        is RefereeAction.DeductPoint -> if (!pointCanBeDeducted(action.fencer)) {
            BoutUpdate(this, emptyList())
        } else {
            deducting(action.fencer) { it.copy(deduction = true) }
        }
        is RefereeAction.EnterHit -> if (action.hit !in settings.ruleset.hits || !hitsCanBeEntered) {
            BoutUpdate(this, emptyList())
        } else {
            BoutUpdate(
                copy(hits = if (hits[action.fencer] == action.hit) hits - action.fencer else hits + (action.fencer to action.hit)),
                emptyList(),
            )
        }
        RefereeAction.ConfirmExchange -> if (hits.isEmpty() || settings.ruleset.hitPoints && reachedPointCap) {
            BoutUpdate(this, emptyList())
        } else {
            // With judges connected the referee's call counts among theirs, also when no judge has sent one. Hits entered
            // mean a ruleset with hits, so the judges call.
            val exchangeCalls = if (judges.isEmpty()) emptyMap() else mapOf(REFEREE to hits) + calls
            val combinedHits = if (exchangeCalls.isEmpty()) hits else combined(exchangeCalls)
            val entry = exchangeEntry(combinedHits, settings.ruleset, timeRemaining, score(Fencer.RED), score(Fencer.BLUE)).copy(calls = exchangeCalls)
            val after = copy(log = logWith(entry), hits = emptyMap(), calls = emptyMap(), exchange = exchange + 1)
            // No hit can be entered once the bout has ended, so an exchange that ends it is the first to.
            // Each fencer who gained gets their point signal, Red's first. Under hit points, each fencer with a hit does,
            // as no exchange is confirmed once a fencer has none left, so every hit takes some. Where the lower hit loses the
            // difference, the fencer with the higher hit does, as under higher hit minus lower, also where nothing was taken.
            val scored = Fencer.entries.filter {
                when {
                    settings.ruleset.hitPoints -> it in combinedHits
                    settings.ruleset.lowerLoses -> (combinedHits[it] ?: 0) > combinedHits.filterKeys { other -> other != it }.values.sum()
                    else -> after.score(it) > score(it)
                }
            }
            // Only an exchange where the lower hit loses the difference takes a score down, to the losing score.
            val ends = after.reachedPointCap || after.reachedExchangeLimit || after.reachedLosingScore || after.decidedInExtraTime
            BoutUpdate(
                after.copy(timerRunning = timerRunning && !ends),
                scored.map { it.signal } + listOfNotNull(Signal.END_OF_BOUT.takeIf { ends }),
            )
        }
        RefereeAction.RecordDouble -> if (!doubleCanBeRecorded) {
            BoutUpdate(this, emptyList())
        } else {
            val points = settings.ruleset.doublePoints
            // Under hit points a double takes its points from both fencers, never below 0; otherwise it adds them, to a score below 0 too.
            val (red, blue) = Fencer.entries.map { if (settings.ruleset.hitPoints) (score(it) - points).coerceAtLeast(0) else score(it) + points }
            val double = LoggedPoint(null, timeRemaining, red, blue, points = points, double = true)
            // Empty unless under hit points, where scores go down.
            val entry = double.copy(hitPointsLost = hitPointsLost(score(Fencer.RED), score(Fencer.BLUE), double))
            val after = copy(log = logWith(entry), hits = emptyMap(), calls = emptyMap(), exchange = exchange + 1)
            // A double that gives no points can follow one fencer reaching the point cap, whose end was given then.
            val ends = after.reachedDoubleLimit || after.reachedExchangeLimit || (!reachedPointCap && after.reachedPointCap)
            BoutUpdate(after.copy(timerRunning = timerRunning && !ends), listOf(Signal.DOUBLE) + listOfNotNull(Signal.END_OF_BOUT.takeIf { ends }))
        }
        is RefereeAction.RecordWarning -> if (!settings.warningsOn) {
            BoutUpdate(this, emptyList())
        } else {
            val update = if (warningCost(action.fencer) > 0) {
                deducting(action.fencer, warningCost(action.fencer)) { it.copy(warning = true) }
            } else {
                val entry = LoggedPoint(action.fencer, timeRemaining, score(Fencer.RED), score(Fencer.BLUE), points = 0, warning = true)
                BoutUpdate(copy(log = logWith(entry)), emptyList())
            }
            // The warning that reaches the limit in a bout not yet ended ends it, once, also where it took the last hit point.
            if (ended || !update.state.reachedWarningLimit(action.fencer) || Signal.END_OF_BOUT in update.signals) {
                update
            } else {
                BoutUpdate(update.state.copy(timerRunning = false, hits = emptyMap()), update.signals + Signal.END_OF_BOUT)
            }
        }
        RefereeAction.Undo -> if (hits.isNotEmpty()) {
            BoutUpdate(copy(hits = emptyMap()), emptyList())
        } else {
            val undone = copy(log = log.dropLast(1))
            // Undoing the only entry leaves a bout that has not begun, so a change stored during it applies now. The
            // judges' calls for the exchange in progress stay, unless that change scores differently, as after a correction.
            if (undone.begun) BoutUpdate(undone, emptyList()) else undone.change(nextSettings, rulesetChosen = false)
        }
        is RefereeAction.ConnectJudges -> BoutUpdate(copy(judges = action.judges, calls = calls.filterKeys { it in action.judges }), emptyList())
        is RefereeAction.SendCall -> {
            val call = readCall(action.text)
            val taken = call != null &&
                call.first == exchange &&
                action.judge in judges &&
                action.judge !in calls &&
                judgesCall &&
                hitsCanBeEntered &&
                call.second.values.all { it in settings.ruleset.hits }
            BoutUpdate(if (taken) copy(calls = calls + (action.judge to call.second)) else this, emptyList())
        }
        RefereeAction.ToggleTimer ->
            BoutUpdate(copy(timerRunning = !timerRunning && timerCanBeStarted), emptyList())
        is RefereeAction.CorrectTimer -> if (!timerCanBeCorrected(action.add)) {
            BoutUpdate(this, emptyList())
        } else {
            // Counting up, adding to the reading takes from the time remaining.
            val step = if (action.add != settings.countUpOn) TIMER_STEP else -TIMER_STEP
            // A count-up reading past the bout length, or in an extra time past 1:00, can only be stepped down, and need not reach it.
            val remaining = (timeRemaining + step).coerceIn(minOf(Duration.ZERO, timeRemaining), timerLength)
            val corrected = copy(timeRemaining = remaining, inLastExchange = remaining <= settings.ruleset.lastExchange)
            // A correction back to the full bout length of a bout with no entry leaves it not begun, so a change stored
            // during it applies now, as after undo. change() keeps the hits entered unless that change scores differently.
            if (corrected.begun) BoutUpdate(corrected, emptyList()) else corrected.change(nextSettings, rulesetChosen = false)
        }
        RefereeAction.SwapSides -> BoutUpdate(copy(sidesSwapped = !sidesSwapped), emptyList())
        RefereeAction.NewBout -> BoutUpdate(fresh(nextSettings, names = emptyMap()).copy(exchange = exchange + 1), emptyList())
        is RefereeAction.NameFencer -> {
            val name = cleanedName(action.name)
            BoutUpdate(copy(names = if (name == null) names - action.fencer else names + (action.fencer to name)), emptyList())
        }
        is RefereeAction.ChangeSettings -> change(action.settings, rulesetChosen = action.settings.ruleset != nextSettings.ruleset)
        is RefereeAction.SaveRuleset -> {
            val ruleset = action.ruleset.copy(label = cleanedName(action.ruleset.label).orEmpty(), hits = action.ruleset.hits.sortedDescending())
            val replacing = action.replacing
            if (rulesetNameProblem(ruleset.label, replacing) != null || !ruleset.valid || replacing != null && replacing !in customRulesets) {
                BoutUpdate(this, emptyList())
            } else {
                val listed = copy(customRulesets = if (replacing == null) customRulesets + ruleset else customRulesets.map { if (it == replacing) ruleset else it })
                // Saving counts as choosing the ruleset, so its defaults apply even when an edit changed nothing.
                listed.change(nextSettings.copy(ruleset = ruleset), rulesetChosen = true)
            }
        }
        is RefereeAction.DeleteRuleset -> if (action.ruleset !in customRulesets) {
            BoutUpdate(this, emptyList())
        } else {
            val listed = copy(customRulesets = customRulesets - action.ruleset)
            if (action.ruleset == nextSettings.ruleset) listed.change(nextSettings.copy(ruleset = Ruleset.POINTS_ONLY), rulesetChosen = true) else BoutUpdate(listed, emptyList())
        }
        is RefereeAction.AddSharedRuleset -> {
            val added = (readSharedRuleset(action.text) as? SharedRulesetReading.Adds)?.ruleset
            BoutUpdate(if (added == null) this else copy(customRulesets = customRulesets + added), emptyList())
        }
    }

    /**
     * The points the next warning for [fencer] takes: with the ruleset's warning cost on, the cost of the warning it brings
     * the fencer's warnings standing in the point log to, the last cost from the 4th on, as far as the fencer's score allows
     * where scores stop at 0.
     */
    private fun warningCost(fencer: Fencer): Int {
        val ruleset = settings.ruleset
        val cost = ruleset.warningCosts[minOf(warnings(fencer), ruleset.warningCosts.lastIndex)]
        return when {
            !ruleset.warningCostOn -> 0
            ruleset.belowZero -> cost
            else -> cost.coerceAtMost(score(fencer))
        }
    }

    /**
     * The bout after an entry that takes [points], or as many hit points, from [fencer], made by [kind] from an entry of those
     * points with the score after it: one deduction signal, and where it takes the last hit point, reaches the losing
     * score or decides an extra time, of a bout not yet ended, the end.
     */
    private fun deducting(fencer: Fencer, points: Int = 1, kind: (LoggedPoint) -> LoggedPoint): BoutUpdate {
        val red = score(Fencer.RED) - if (fencer == Fencer.RED) points else 0
        val blue = score(Fencer.BLUE) - if (fencer == Fencer.BLUE) points else 0
        val after = copy(log = logWith(kind(LoggedPoint(fencer, timeRemaining, red, blue, points = points))))
        val ends = !ended && (after.reachedPointCap || after.reachedLosingScore || after.decidedInExtraTime)
        // Ending the bout clears the hits entered, as no exchange is confirmed after the end; undo does not bring them back.
        return BoutUpdate(
            after.copy(timerRunning = timerRunning && !ends, hits = if (ends) emptyMap() else hits),
            listOf(Signal.DEDUCTION) + listOfNotNull(Signal.END_OF_BOUT.takeIf { ends }),
        )
    }

    /** Takes the [fixed] settings of an open pool as [RefereeAction.ChangeSettings] does, keeping their bout length and point cap whatever the ruleset. */
    internal fun underPool(fixed: Settings): BoutState = if (fixed == nextSettings) this else change(fixed, rulesetChosen = false).state

    /** Applies the [changed] settings. [rulesetChosen] says the ruleset is chosen anew, so it brings its bout length and point cap. */
    private fun change(changed: Settings, rulesetChosen: Boolean): BoutUpdate {
        val ruleset = changed.ruleset
        val settings = if (rulesetChosen) changed.copy(boutLength = ruleset.boutLength, timerOn = ruleset.timerOn, pointCap = ruleset.pointCap, pointCapOn = ruleset.pointCapOn) else changed
        val chosen = settings.copy(
            boutLength = settings.boutLength.coerceAtLeast(LOWEST_BOUT_LENGTH),
            pointCap = settings.pointCap.coerceAtLeast(LOWEST_POINT_CAP),
            myName = cutName(settings.myName, LONGEST_MY_NAME),
        )
        // The flash switch, the sound switch, the volume buttons switch, the clicker switch, the theme and the pause switch
        // are not held back: they change how signals are given, how points are entered, how the display looks and how the
        // bout timer is handled, not the bout.
        val effect = chosen.inEffect
        val current = this.settings.copy(flashOn = effect.flashOn, soundOn = effect.soundOn, volumeButtonsOn = effect.volumeButtonsOn, clickerOn = effect.clickerOn, theme = effect.theme, pauseOn = effect.pauseOn)
        val update = if (begun) {
            copy(settings = current, nextSettings = chosen)
        } else {
            // A hit belongs to the scoring it was entered under, so only a ruleset that scores differently clears the hits
            // entered: an edit of only a custom ruleset's name or defaults keeps them.
            val sameScoring = effect.ruleset.hits == this.settings.ruleset.hits &&
                effect.ruleset.eachHitCounts == this.settings.ruleset.eachHitCounts &&
                effect.ruleset.hitPoints == this.settings.ruleset.hitPoints &&
                effect.ruleset.lowerLoses == this.settings.ruleset.lowerLoses
            // Dropping the judges' calls ends the exchange, so their devices clear the hits they entered under the other scoring.
            if (sameScoring) fresh(chosen).copy(hits = hits, calls = calls) else fresh(chosen).copy(exchange = exchange + 1)
        }
        return BoutUpdate(update, emptyList())
    }

    /** False while the point log is empty and the bout timer has not run, or has been corrected back to the bout length. Always true in an extra time. */
    val begun: Boolean get() = log.isNotEmpty() || timerRunning || extraTimes > 0 || timeRemaining != settings.boutLength

    /**
     * A tap would start the bout timer: it is switched on, has time left or counts up, and neither a score has reached the point cap
     * or the losing score nor the doubles the double limit nor the exchanges the exchange limit nor a fencer's warnings the warning
     * limit nor an entry decided an extra time, any of which ends the bout. A deduction or an undo that opens the bout again lets it be started again.
     */
    val timerCanBeStarted: Boolean get() = settings.timerOn && (timeRemaining > Duration.ZERO || settings.countUpOn) && !ended

    /** A correction of the bout timer is offered, its steps shown: the bout timer is switched on and paused. */
    val timerCorrectionOffered: Boolean get() = settings.timerOn && !timerRunning

    /**
     * Whether a [RefereeAction.CorrectTimer] that adds, or with [add] false takes off, moves the reading: while
     * [timerCorrectionOffered], a reading below the bout length, or in an extra time below 1:00, to add and above 0:00 to take off.
     */
    fun timerCanBeCorrected(add: Boolean): Boolean {
        if (!timerCorrectionOffered) return false
        return if (add != settings.countUpOn) timeRemaining < timerLength else timeRemaining > Duration.ZERO
    }

    // A fresh state under the [chosen] settings in effect, so nothing else can carry over; only the side arrangement, the
    // names, the custom rulesets, the judges connected and the count of exchanges are kept, and with the names the pool's
    // earlier warnings.
    private fun fresh(chosen: Settings, names: Map<Fencer, String> = this.names) = BoutState(
        chosen.inEffect,
        chosen,
        sidesSwapped = sidesSwapped,
        names = names,
        customRulesets = customRulesets,
        judges = judges,
        exchange = exchange,
        otherBoutsWarnings = otherBoutsWarnings.takeIf { names == this.names }.orEmpty(),
    )

    /** Time has passed. The bout never reads a clock; the caller says how much. */
    fun elapse(elapsed: Duration): BoutUpdate {
        if (!timerRunning) return BoutUpdate(this, emptyList())
        // Counting up, it runs on past the bout length, or in an extra time past 1:00, with the time remaining below zero.
        val remaining = (timeRemaining - elapsed).let { if (settings.countUpOn) it else it.coerceAtLeast(Duration.ZERO) }
        val last = remaining <= settings.ruleset.lastExchange
        // Given once, on reaching the ruleset's last-exchange time, so pause and resume do not repeat it.
        // Not at 0:00: a countdown stops without a signal.
        val signal = last && !inLastExchange && (remaining > Duration.ZERO || settings.countUpOn)
        return BoutUpdate(
            copy(
                timeRemaining = remaining,
                timerRunning = remaining > Duration.ZERO || settings.countUpOn,
                inLastExchange = inLastExchange || last,
            ),
            if (signal) listOf(Signal.LAST_EXCHANGE) else emptyList(),
        )
    }
}
