package io.github.iirorantanen.hemascoreboard.bout

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The rules a bout is scored by, named by its [label]. [hits] are the values a hit can have, highest first: none where
 * the referee awards each point directly. With hits, an exchange gives the higher hit minus the lower to the fencer with
 * the higher, or, with [eachHitCounts], each fencer their own hit. With [hitPoints], each fencer starts with the point
 * cap's value as hit points and each fencer's hit takes its value from the other's. The bout length and the point cap,
 * each with its switch, are the defaults choosing the ruleset sets; hit points are on whatever the point cap's switch.
 * A double gives both fencers [doublePoints], or under hit points takes them from both, and with [doubleLimitOn] the bout
 * ends, lost by both, once [doubleLimit] doubles stand in the point log. The double limit keeps its value while off.
 * With hits and [exchangeLimitOn], the bout ends once [exchangeLimit] exchanges, doubles among them, stand in the point
 * log. The exchange limit keeps its value while off. The last exchange is called when [lastExchange] remains on the bout timer.
 * With [warningCostOn], each of a fencer's warnings from the [warningCostFrom]th onwards takes one point, or one hit point,
 * as a deduction does. The warning keeps its value while off.
 */
data class Ruleset(
    val label: String,
    val hits: List<Int> = emptyList(),
    val eachHitCounts: Boolean = false,
    val boutLength: Duration = 3.minutes,
    val timerOn: Boolean = true,
    val pointCap: Int = 10,
    val pointCapOn: Boolean = true,
    val doublePoints: Int = 0,
    val doubleLimit: Int = 3,
    val doubleLimitOn: Boolean = false,
    val hitPoints: Boolean = false,
    val exchangeLimit: Int = 10,
    val exchangeLimitOn: Boolean = false,
    val lastExchange: Duration = 10.seconds,
    val warningCostFrom: Int = 2,
    val warningCostOn: Boolean = false,
) {
    companion object {
        val POINTS_ONLY = Ruleset("Points only")
        val NORDIC_3_2 = Ruleset("Nordic 3–2", listOf(3, 2))

        /** The built-in rulesets, by the word stored text names each with, as when they were an enum. */
        internal val builtIn = mapOf("POINTS_ONLY" to POINTS_ONLY, "NORDIC_3_2" to NORDIC_3_2)
    }
}

/**
 * A name the referee typed, for a sentence on the screen: between First Strong Isolate and Pop Directional Isolate, so
 * the name takes its direction from its own first letter and a right-to-left name leaves the sentence's English words and
 * punctuation in their order. Direction controls in the name are left out, so none ends the isolate early. Not for a
 * text handed out or a spoken label, which stay as they were.
 */
fun isolatedName(name: String) = "$FIRST_STRONG_ISOLATE${name.filterNot { it in DIRECTION_EMBEDDINGS || it in DIRECTION_ISOLATES }}$POP_DIRECTIONAL_ISOLATE"

// The Unicode direction controls, by code point so none sits invisibly in the source.
private val FIRST_STRONG_ISOLATE = Char(0x2068)
private val POP_DIRECTIONAL_ISOLATE = Char(0x2069)
private val DIRECTION_EMBEDDINGS = Char(0x202A)..Char(0x202E)
private val DIRECTION_ISOLATES = Char(0x2066)..Char(0x2069)

// Longer than the longest of LAST_EXCHANGE_TIMES, so the last exchange never starts with the bout.
internal val LOWEST_BOUT_LENGTH = 30.seconds
internal const val LOWEST_POINT_CAP = 1

/** The step the bout length changes by in the settings and the ruleset editor. */
internal val BOUT_LENGTH_STEP = 30.seconds

/** The step the point cap, or the hit points in its place, changes by in the settings and the ruleset editor. */
internal const val POINT_CAP_STEP = 1

/** The bout length's step as its step controls show it: "30 s". */
val BOUT_LENGTH_STEP_TEXT = "${BOUT_LENGTH_STEP.inWholeSeconds} s"

/** The point cap's step as its step controls show it: "1". */
const val POINT_CAP_STEP_TEXT = "$POINT_CAP_STEP"

private fun Duration.steppedBoutLength(steps: Int) = (this + BOUT_LENGTH_STEP * steps).coerceAtLeast(LOWEST_BOUT_LENGTH)

private fun Int.steppedPointCap(steps: Int) = (this + POINT_CAP_STEP * steps).coerceAtLeast(LOWEST_POINT_CAP)

/** The settings' bout length and point cap each moved by a number of steps, neither below its lowest value. */
fun Settings.stepped(boutLengthSteps: Int = 0, pointCapSteps: Int = 0): Settings =
    copy(boutLength = boutLength.steppedBoutLength(boutLengthSteps), pointCap = pointCap.steppedPointCap(pointCapSteps))

/** The most hit values a ruleset has, as the owner chose on #62. */
const val MOST_HITS = 3

/** The values a hit can have. */
val HIT_VALUES = 1..9

/** The hit values a ruleset starts with when the referee switches the ruleset editor to Hits from a ruleset without: Nordic 3–2's. */
val FIRST_HITS = Ruleset.NORDIC_3_2.hits

/** The points a double can give both fencers, 0 for none. */
val DOUBLE_POINTS = 0..9

/** The values a double limit can have. */
val DOUBLE_LIMITS = 1..9

/** The values an exchange limit can have. */
val EXCHANGE_LIMITS = 1..30

/** The times before the end of the bout a custom ruleset can call the last exchange at. */
val LAST_EXCHANGE_TIMES = listOf(10.seconds, 15.seconds, 20.seconds)

/** The warnings from which a custom ruleset's warnings can cost a point: the 1st, 2nd or 3rd. */
val WARNING_COSTS_FROM = 1..3

/** Whether a custom ruleset is one the bout keeps: a name as [cleanedName] leaves it, and hits and defaults the editor allows. */
internal val Ruleset.valid: Boolean get() =
    cleanedName(label) == label &&
        hits.size <= MOST_HITS &&
        hits.all { it in HIT_VALUES } &&
        hits == hits.distinct().sortedDescending() &&
        boutLength >= LOWEST_BOUT_LENGTH &&
        pointCap >= LOWEST_POINT_CAP &&
        doublePoints in DOUBLE_POINTS &&
        doubleLimit in DOUBLE_LIMITS &&
        exchangeLimit in EXCHANGE_LIMITS &&
        lastExchange in LAST_EXCHANGE_TIMES &&
        warningCostFrom in WARNING_COSTS_FROM &&
        !(exchangeLimitOn && hits.isEmpty()) &&
        !(hitPoints && (eachHitCounts || hits.isEmpty()))

/** Whether the ruleset's double rules are those of a ruleset written before they were: no points and no double limit. */
internal val Ruleset.plainDoubles: Boolean get() = doubleWords() == Ruleset(label).doubleWords()

/** Whether the ruleset's exchange limit is that of a ruleset written before it was: off at 10. */
internal val Ruleset.plainExchangeLimit: Boolean get() = exchangeLimitWords() == Ruleset(label).exchangeLimitWords()

/** Whether the ruleset calls the last exchange as a ruleset written before the time was: at ten seconds. */
internal val Ruleset.plainLastExchange: Boolean get() = lastExchange == Ruleset(label).lastExchange

/** Whether the ruleset's warning cost is that of a ruleset written before it was: off at the 2nd. */
internal val Ruleset.plainWarningCost: Boolean get() = warningCostWords() == Ruleset(label).warningCostWords()

/**
 * The words a custom ruleset is written out as: its name with "%" and plain spaces escaped, so it is one word, then
 * [DOUBLE_RULE_WORDS] for its double rules, which releases before them leave unread, then [EXCHANGE_LIMIT_WORDS] for its
 * exchange limit, which releases before it leave unread in turn (ADR 0018), then its [lastExchangeWord] (ADR 0019), then
 * [WARNING_COST_WORDS] for its warning cost (ADR 0020).
 */
internal fun Ruleset.toWords(): String = "${toWordsBeforeDoubles()} ${doubleWords()} ${exchangeLimitWords()} ${lastExchangeWord()} ${warningCostWords()}"

/**
 * The first [RULESET_WORDS] of [toWords], as releases before the double rules wrote a custom ruleset. The second word is
 * the way of scoring hits: true or false for [Ruleset.eachHitCounts], or [HIT_POINTS_WORD], which v1.8 and earlier
 * cannot read, so they fall back as for any stored text they cannot read (ADR 0015).
 */
internal fun Ruleset.toWordsBeforeDoubles(): String =
    "${hits.joinToString(",").ifEmpty { "-" }} ${if (hitPoints) HIT_POINTS_WORD else eachHitCounts} ${boutLength.inWholeNanoseconds} $timerOn $pointCap $pointCapOn " +
        label.replace("%", "%25").replace(" ", "%20")

/** The last [DOUBLE_RULE_WORDS] of [toWords]. */
internal fun Ruleset.doubleWords(): String = "$doublePoints $doubleLimit $doubleLimitOn"

/** The words of the exchange limit, which follow the double rules in [toWords]. */
internal fun Ruleset.exchangeLimitWords(): String = "$exchangeLimit $exchangeLimitOn"

/** The last-exchange time in whole seconds, the word that follows the exchange limit in [toWords]. */
internal fun Ruleset.lastExchangeWord(): String = "${lastExchange.inWholeSeconds}"

/** The words of the warning cost, which follow the last-exchange time in [toWords]. */
internal fun Ruleset.warningCostWords(): String = "$warningCostFrom $warningCostOn"

internal const val RULESET_WORDS = 7
internal const val DOUBLE_RULE_WORDS = 3
internal const val EXCHANGE_LIMIT_WORDS = 2
internal const val WARNING_COST_WORDS = 2
internal const val HIT_POINTS_WORD = "hitpoints"

/**
 * The custom ruleset [toWords] wrote, from [words]: the first [RULESET_WORDS], then the double rules, the exchange limit
 * the last-exchange time and the warning cost, each where it follows.
 */
internal fun readRuleset(words: List<String>): Ruleset {
    val (hits, way, boutLength, timerOn, pointCap) = words
    val ruleset = Ruleset(
        label = words[6].replace("%20", " ").replace("%25", "%"),
        hits = if (hits == "-") emptyList() else hits.split(',').map { it.toInt() },
        eachHitCounts = way != HIT_POINTS_WORD && way.toBooleanStrict(),
        boutLength = boutLength.toLong().nanoseconds,
        timerOn = timerOn.toBooleanStrict(),
        pointCap = pointCap.toInt(),
        pointCapOn = words[5].toBooleanStrict(),
        hitPoints = way == HIT_POINTS_WORD,
    )
    // Releases before the double rules wrote none: those rulesets give no points for a double and have no double limit.
    // A tail too short to be the double rules is read the same, so it does not cost the ruleset.
    val doubles = words.drop(RULESET_WORDS)
    val withDoubles = if (doubles.size < DOUBLE_RULE_WORDS) ruleset else ruleset.copy(doublePoints = doubles[0].toInt(), doubleLimit = doubles[1].toInt(), doubleLimitOn = doubles[2].toBooleanStrict())
    // Releases before the exchange limit wrote none: those rulesets have it off at 10, and a short tail reads the same.
    val exchanges = doubles.drop(DOUBLE_RULE_WORDS)
    val withExchanges = if (exchanges.size < EXCHANGE_LIMIT_WORDS) withDoubles else withDoubles.copy(exchangeLimit = exchanges[0].toInt(), exchangeLimitOn = exchanges[1].toBooleanStrict())
    // Releases before the last-exchange time wrote none: those rulesets call it at ten seconds.
    val time = exchanges.drop(EXCHANGE_LIMIT_WORDS).firstOrNull()
    val withTime = if (time == null) withExchanges else withExchanges.copy(lastExchange = time.toInt().seconds)
    // Releases before the warning cost wrote none: those rulesets have it off at the 2nd, and a short tail reads the same.
    val cost = exchanges.drop(EXCHANGE_LIMIT_WORDS + 1)
    return (if (cost.size < WARNING_COST_WORDS) withTime else withTime.copy(warningCostFrom = cost[0].toInt(), warningCostOn = cost[1].toBooleanStrict()))
        .also { require(it.valid) }
}

/**
 * The hit values of the ruleset editor with [hit] stepped up or down to the next value from 1 to 9 that no other hit
 * has, highest first. Unchanged when there is none.
 */
fun List<Int>.stepHit(hit: Int, up: Boolean): List<Int> {
    val next = (if (up) hit + 1..HIT_VALUES.last else hit - 1 downTo HIT_VALUES.first).firstOrNull { it !in this } ?: return this
    return map { if (it == hit) next else it }.sortedDescending()
}

/**
 * The hit values of the ruleset editor, one or two, with one more: the highest free value below the lowest, or else the
 * lowest free one.
 */
fun List<Int>.addHit(): List<Int> =
    (this + ((min() - 1 downTo HIT_VALUES.first).firstOrNull { it !in this } ?: HIT_VALUES.first { it !in this })).sortedDescending()

/** How a custom ruleset with hits turns an exchange's hits into points, as the ruleset editor offers it. */
enum class Way { HIGHER_MINUS_LOWER, EACH_HIT_COUNTS, HIT_POINTS }

/** The ruleset's way, from [Ruleset.eachHitCounts] and [Ruleset.hitPoints]. */
val Ruleset.way: Way get() = when {
    hitPoints -> Way.HIT_POINTS
    eachHitCounts -> Way.EACH_HIT_COUNTS
    else -> Way.HIGHER_MINUS_LOWER
}

/** The ruleset with [way] and nothing else changed. */
fun Ruleset.withWay(way: Way): Ruleset = copy(eachHitCounts = way == Way.EACH_HIT_COUNTS, hitPoints = way == Way.HIT_POINTS)

/**
 * The ruleset editor switched to Points: no hits, so no hit points and no exchange limit, though the limit keeps its value.
 * [Ruleset.eachHitCounts] stays, so Hits after it brings that way back.
 */
fun Ruleset.enteringPoints(): Ruleset = copy(hits = emptyList(), hitPoints = false, exchangeLimitOn = false)

/** The ruleset editor switched to Hits: [FIRST_HITS] for a ruleset without hits, a ruleset with hits as it is. */
fun Ruleset.enteringHits(): Ruleset = if (hits.isEmpty()) copy(hits = FIRST_HITS) else this

/**
 * The ruleset editor's bout length and point cap stepped as the settings' are, and what a double gives, the double
 * limit, the exchange limit, the last-exchange time and the warning that costs a point by one, each within its values.
 */
fun Ruleset.stepped(
    boutLengthSteps: Int = 0,
    pointCapSteps: Int = 0,
    doublePointsSteps: Int = 0,
    doubleLimitSteps: Int = 0,
    exchangeLimitSteps: Int = 0,
    lastExchangeSteps: Int = 0,
    warningCostSteps: Int = 0,
): Ruleset = copy(
    boutLength = boutLength.steppedBoutLength(boutLengthSteps),
    pointCap = pointCap.steppedPointCap(pointCapSteps),
    doublePoints = (doublePoints + doublePointsSteps).coerceIn(DOUBLE_POINTS),
    doubleLimit = (doubleLimit + doubleLimitSteps).coerceIn(DOUBLE_LIMITS),
    exchangeLimit = (exchangeLimit + exchangeLimitSteps).coerceIn(EXCHANGE_LIMITS),
    lastExchange = LAST_EXCHANGE_TIMES[(LAST_EXCHANGE_TIMES.indexOf(lastExchange) + lastExchangeSteps).coerceIn(LAST_EXCHANGE_TIMES.indices)],
    warningCostFrom = (warningCostFrom + warningCostSteps).coerceIn(WARNING_COSTS_FROM),
)

/**
 * What a double gives, as the ruleset editor shows it: "No points", "1 point each" or "2 points each", or under hit
 * points what it takes: "No hit points", "1 hit point each" or "2 hit points each".
 */
val Ruleset.doublePointsText: String get() {
    val point = if (hitPoints) "hit point" else "point"
    return when (doublePoints) {
        0 -> "No ${point}s"
        1 -> "1 $point each"
        else -> "$doublePoints ${point}s each"
    }
}

/** The double limit, as the ruleset editor shows it: "1 double" or "3 doubles". */
val Ruleset.doubleLimitText: String get() = if (doubleLimit == 1) "1 double" else "$doubleLimit doubles"

/** The exchange limit, as the ruleset editor shows it: "1 exchange" or "10 exchanges". */
val Ruleset.exchangeLimitText: String get() = if (exchangeLimit == 1) "1 exchange" else "$exchangeLimit exchanges"

/** The last-exchange time, as the ruleset editor shows it: "10 seconds left". */
val Ruleset.lastExchangeText: String get() = "${lastExchange.inWholeSeconds} seconds left"

/** The warning from which warnings cost a point, as the ruleset editor shows it: "From the 2nd warning". */
val Ruleset.warningCostText: String get() = "From the $warningCostFrom${listOf("st", "nd", "rd")[warningCostFrom - 1]} warning"
