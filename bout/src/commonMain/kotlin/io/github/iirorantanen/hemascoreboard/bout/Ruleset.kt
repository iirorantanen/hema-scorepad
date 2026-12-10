package io.github.iirorantanen.hemascoreboard.bout

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The rules a bout is scored by, named by its [label]. [hits] are the values a hit can have, highest first: none where
 * the referee awards each point directly. With hits, an exchange gives the higher hit minus the lower to the fencer with
 * the higher, or, with [eachHitCounts], each fencer their own hit, or, with [lowerLoses], takes it from the fencer with
 * the lower where both hit, a hit alone still giving its fencer the hit. With [hitPoints], each fencer starts with the point
 * cap's value as hit points and each fencer's hit takes its value from the other's. The bout length and the point cap,
 * each with its switch, are the defaults choosing the ruleset sets; hit points are on whatever the point cap's switch.
 * A double gives both fencers [doublePoints], or under hit points takes them from both, and with [doubleLimitOn] the bout
 * ends, lost by both, once [doubleLimit] doubles stand in the point log. The double limit keeps its value while off.
 * With hits and [exchangeLimitOn], the bout ends once [exchangeLimit] exchanges, doubles among them, stand in the point
 * log. The exchange limit keeps its value while off. The last exchange is called when [lastExchange] remains on the bout timer.
 * With [warningCostOn], a fencer's 1st, 2nd and 3rd warning each take the points, or hit points, [warningCosts] sets for
 * it, and each warning after takes the last of them, as a deduction does. The costs keep their values while off.
 * With [warningLimitOn], the bout ends, lost by the fencer, once [warningLimit] of a fencer's warnings stand in the point
 * log; with [warningLimitDisqualifies] the fencer is disqualified too, and a pool asks whether to withdraw them. The count
 * and the choice keep their values while off. With [warningLimitAcrossBoutsOn], a pool bout ends, lost by the fencer, who
 * is disqualified, once [warningLimitAcrossBouts] of the fencer's warnings stand in the bouts of their pool that count,
 * the bout on the scoreboard among them, and a pool asks whether to withdraw them; in a tournament's elimination the
 * count carries on, over the fencer's recorded elimination bouts. The count keeps its value while off.
 * With [belowZero], a deduction, a warning's cost, and under [lowerLoses] an exchange, can take a score below 0; never
 * under [hitPoints]. With it and
 * [losingScoreOn], the bout ends once an entry takes a fencer's score to [losingScore] or below. The losing score keeps
 * its value while off.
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
    val warningCostOn: Boolean = false,
    // One point from the 2nd warning, as warningCostsFrom(2) gives; a call here would start this file's values before the class's.
    val warningCosts: List<Int> = listOf(0, 1, 1, 1),
    val warningLimit: Int = 3,
    val warningLimitOn: Boolean = false,
    val warningLimitDisqualifies: Boolean = false,
    val warningLimitAcrossBouts: Int = 3,
    val warningLimitAcrossBoutsOn: Boolean = false,
    val belowZero: Boolean = false,
    val losingScore: Int = -3,
    val losingScoreOn: Boolean = false,
    val lowerLoses: Boolean = false,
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

/** The values a losing score can have. */
val LOSING_SCORES = -9..-1

/** The points a double can give both fencers, 0 for none. */
val DOUBLE_POINTS = 0..9

/** The values a double limit can have. */
val DOUBLE_LIMITS = 1..9

/** The values an exchange limit can have. */
val EXCHANGE_LIMITS = 1..30

/** The times before the end of the bout a custom ruleset can call the last exchange at. */
val LAST_EXCHANGE_TIMES = listOf(10.seconds, 15.seconds, 20.seconds)

/** The values a warning limit can have. */
val WARNING_LIMITS = 1..9

/** The warnings from which a ruleset stored before each warning had its own cost could cost a point: the 1st, 2nd or 3rd. */
internal val WARNING_COSTS_FROM = 1..3

/** The warnings a custom ruleset sets a cost for, as the ruleset editor names them. */
val WARNING_COST_NAMES = listOf("1st warning", "2nd warning", "3rd warning", "Each after")

/** The costs of the same warnings, as their step controls name them: "Lower the cost of the 2nd warning by 1". */
val WARNING_COST_STEP_NAMES = listOf("cost of the 1st warning", "cost of the 2nd warning", "cost of the 3rd warning", "cost of each warning after the 3rd")

/** The costs of a ruleset stored with one point for each warning from the [from]th onwards, and none before. */
internal fun warningCostsFrom(from: Int): List<Int> = List(EACH_WARNING_COST_WORDS) { if (it + 1 >= from) 1 else 0 }

/**
 * The warning from which a release that stored one cost for every warning reads the ruleset's warnings as costing a point:
 * the first that costs anything, at most the 3rd it reads, or the 2nd where none does (ADR 0021).
 */
internal val Ruleset.warningCostFrom: Int get() =
    (warningCosts.indexOfFirst { it > 0 } + 1).takeIf { it > 0 }?.coerceAtMost(WARNING_COSTS_FROM.last) ?: 2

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
        warningCosts.size == EACH_WARNING_COST_WORDS &&
        warningCosts.all { it in DOUBLE_POINTS } &&
        warningLimit in WARNING_LIMITS &&
        warningLimitAcrossBouts in WARNING_LIMITS &&
        losingScore in LOSING_SCORES &&
        !(losingScoreOn && !belowZero) &&
        !(exchangeLimitOn && hits.isEmpty()) &&
        !(hitPoints && (eachHitCounts || hits.isEmpty() || belowZero)) &&
        !(lowerLoses && (eachHitCounts || hitPoints || hits.isEmpty()))

/** Whether the ruleset's double rules are those of a ruleset written before they were: no points and no double limit. */
internal val Ruleset.plainDoubles: Boolean get() = doubleWords() == Ruleset(label).doubleWords()

/** Whether the ruleset's exchange limit is that of a ruleset written before it was: off at 10. */
internal val Ruleset.plainExchangeLimit: Boolean get() = exchangeLimitWords() == Ruleset(label).exchangeLimitWords()

/** Whether the ruleset calls the last exchange as a ruleset written before the time was: at ten seconds. */
internal val Ruleset.plainLastExchange: Boolean get() = lastExchange == Ruleset(label).lastExchange

/** Whether the ruleset's warning cost is that of a ruleset written before it was: off, from the 2nd. */
internal val Ruleset.plainWarningCost: Boolean get() = warningCostOn == Ruleset(label).warningCostOn && warningCostFrom == Ruleset(label).warningCostFrom

/** Whether the ruleset's costs are what its [warningCostFrom] alone says: none before it, and one point from it on. */
internal val Ruleset.plainEachWarningCost: Boolean get() = warningCosts == warningCostsFrom(warningCostFrom)

/** Whether the ruleset's warning limit is that of a ruleset written before it was: off at 3, losing the bout. */
internal val Ruleset.plainWarningLimit: Boolean get() = warningLimitWords() == Ruleset(label).warningLimitWords()

/** Whether the ruleset's warning limit across bouts is that of a ruleset written before it was: off at 3. */
internal val Ruleset.plainWarningLimitAcrossBouts: Boolean get() = warningLimitAcrossBoutsWords() == Ruleset(label).warningLimitAcrossBoutsWords()

/** Whether the ruleset's losing score is that of a ruleset written before it was: off at −3. */
internal val Ruleset.plainLosingScore: Boolean get() = losingScoreWords() == Ruleset(label).losingScoreWords()

/**
 * The words a custom ruleset is written out as: its name with "%" and plain spaces escaped, so it is one word, then
 * [DOUBLE_RULE_WORDS] for its double rules, which releases before them leave unread, then [EXCHANGE_LIMIT_WORDS] for its
 * exchange limit, which releases before it leave unread in turn (ADR 0018), then its [lastExchangeWord] (ADR 0019), then
 * [warningCostWords] for its warning cost (ADR 0020 and ADR 0021), then [WARNING_LIMIT_WORDS] for its warning limit (ADR 0022),
 * then [WARNING_LIMIT_ACROSS_BOUTS_WORDS] for its warning limit across bouts (ADR 0023), then [Ruleset.belowZero] (ADR 0024),
 * then [LOSING_SCORE_WORDS] for its losing score (ADR 0027).
 */
internal fun Ruleset.toWords(): String =
    "${toWordsBeforeDoubles()} ${doubleWords()} ${exchangeLimitWords()} ${lastExchangeWord()} ${warningCostWords()} ${warningLimitWords()} " +
        "${warningLimitAcrossBoutsWords()} $belowZero ${losingScoreWords()}"

/**
 * The first [RULESET_WORDS] of [toWords], as releases before the double rules wrote a custom ruleset. The second word is
 * the way of scoring hits: true or false for [Ruleset.eachHitCounts], or [HIT_POINTS_WORD], which v1.8 and earlier
 * cannot read, so they fall back as for any stored text they cannot read (ADR 0015), or [LOWER_LOSES_WORD], which the
 * releases before it cannot read in turn (ADR 0028).
 */
internal fun Ruleset.toWordsBeforeDoubles(): String =
    "${hits.joinToString(",").ifEmpty { "-" }} ${wayWord()} ${boutLength.inWholeNanoseconds} $timerOn $pointCap $pointCapOn " +
        label.replace("%", "%25").replace(" ", "%20")

/** The way of scoring hits, the second word of [toWordsBeforeDoubles]. */
private fun Ruleset.wayWord(): String = when {
    hitPoints -> HIT_POINTS_WORD
    lowerLoses -> LOWER_LOSES_WORD
    else -> "$eachHitCounts"
}

/** The last [DOUBLE_RULE_WORDS] of [toWords]. */
internal fun Ruleset.doubleWords(): String = "$doublePoints $doubleLimit $doubleLimitOn"

/** The words of the exchange limit, which follow the double rules in [toWords]. */
internal fun Ruleset.exchangeLimitWords(): String = "$exchangeLimit $exchangeLimitOn"

/** The last-exchange time in whole seconds, the word that follows the exchange limit in [toWords]. */
internal fun Ruleset.lastExchangeWord(): String = "${lastExchange.inWholeSeconds}"

/**
 * The words of the warning cost, which follow the last-exchange time in [toWords]: [WARNING_COST_WORDS] as releases with
 * one cost for every warning wrote them (ADR 0020), then [EACH_WARNING_COST_WORDS], the cost of each warning, which those
 * releases leave unread (ADR 0021).
 */
internal fun Ruleset.warningCostWords(): String = "$warningCostFrom $warningCostOn ${warningCosts.joinToString(" ")}"

/** The words of the warning limit, which follow the warning cost in [toWords]: the count, the switch and whether it disqualifies. */
internal fun Ruleset.warningLimitWords(): String = "$warningLimit $warningLimitOn $warningLimitDisqualifies"

/** The words of the warning limit across bouts, which follow the warning limit's in [toWords]: the count and the switch. */
internal fun Ruleset.warningLimitAcrossBoutsWords(): String = "$warningLimitAcrossBouts $warningLimitAcrossBoutsOn"

/** The words of the losing score, which follow whether scores go below 0 in [toWords]: the value and the switch. */
internal fun Ruleset.losingScoreWords(): String = "$losingScore $losingScoreOn"

internal const val RULESET_WORDS = 7
internal const val DOUBLE_RULE_WORDS = 3
internal const val EXCHANGE_LIMIT_WORDS = 2
internal const val WARNING_COST_WORDS = 2
internal const val EACH_WARNING_COST_WORDS = 4
internal const val WARNING_LIMIT_WORDS = 3
internal const val WARNING_LIMIT_ACROSS_BOUTS_WORDS = 2
internal const val BELOW_ZERO_WORDS = 1
internal const val LOSING_SCORE_WORDS = 2
internal const val HIT_POINTS_WORD = "hitpoints"
internal const val LOWER_LOSES_WORD = "lowerloses"

/**
 * The custom ruleset [toWords] wrote, from [words]: the first [RULESET_WORDS], then the double rules, the exchange limit
 * the last-exchange time, the warning cost, the warning limit, the warning limit across bouts, whether scores go
 * below 0 and the losing score, each where it follows.
 */
internal fun readRuleset(words: List<String>): Ruleset {
    val (hits, way, boutLength, timerOn, pointCap) = words
    val ruleset = Ruleset(
        label = words[6].replace("%20", " ").replace("%25", "%"),
        hits = if (hits == "-") emptyList() else hits.split(',').map { it.toInt() },
        eachHitCounts = way != HIT_POINTS_WORD && way != LOWER_LOSES_WORD && way.toBooleanStrict(),
        boutLength = boutLength.toLong().nanoseconds,
        timerOn = timerOn.toBooleanStrict(),
        pointCap = pointCap.toInt(),
        pointCapOn = words[5].toBooleanStrict(),
        hitPoints = way == HIT_POINTS_WORD,
        lowerLoses = way == LOWER_LOSES_WORD,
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
    val withCost = if (cost.size < WARNING_COST_WORDS) {
        withTime
    } else {
        val from = cost[0].toInt().also { require(it in WARNING_COSTS_FROM) }
        // Releases with one cost for every warning wrote no cost of each: one point from their warning on.
        val each = cost.drop(WARNING_COST_WORDS)
        val costs = if (each.size < EACH_WARNING_COST_WORDS) warningCostsFrom(from) else each.take(EACH_WARNING_COST_WORDS).map { it.toInt() }
        withTime.copy(warningCostOn = cost[1].toBooleanStrict(), warningCosts = costs)
    }
    // Releases before the warning limit wrote none: those rulesets have it off at 3, losing the bout.
    val limit = cost.drop(WARNING_COST_WORDS + EACH_WARNING_COST_WORDS)
    val withLimit = if (limit.size < WARNING_LIMIT_WORDS) {
        withCost
    } else {
        withCost.copy(warningLimit = limit[0].toInt(), warningLimitOn = limit[1].toBooleanStrict(), warningLimitDisqualifies = limit[2].toBooleanStrict())
    }
    // Releases before the warning limit across bouts wrote none: those rulesets have it off at 3.
    val across = limit.drop(WARNING_LIMIT_WORDS)
    val withAcross = if (across.size < WARNING_LIMIT_ACROSS_BOUTS_WORDS) {
        withLimit
    } else {
        withLimit.copy(warningLimitAcrossBouts = across[0].toInt(), warningLimitAcrossBoutsOn = across[1].toBooleanStrict())
    }
    // v1.8 and the builds before scores could go below 0 wrote no such word: those rulesets stop at 0.
    val belowZero = across.drop(WARNING_LIMIT_ACROSS_BOUTS_WORDS).firstOrNull()?.toBooleanStrict() ?: false
    // v1.8 and the builds before the losing score wrote none: those rulesets have it off at −3, and a short tail reads the same.
    val losing = across.drop(WARNING_LIMIT_ACROSS_BOUTS_WORDS + BELOW_ZERO_WORDS)
    val withLosing = if (losing.size < LOSING_SCORE_WORDS) withAcross else withAcross.copy(losingScore = losing[0].toInt(), losingScoreOn = losing[1].toBooleanStrict())
    return withLosing.copy(belowZero = belowZero).also { require(it.valid) }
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
enum class Way { HIGHER_MINUS_LOWER, EACH_HIT_COUNTS, HIT_POINTS, LOWER_LOSES }

/** The name of the way [Way.LOWER_LOSES] in the ruleset editor's way choice. */
const val LOWER_LOSES_NAME = "Lower hit loses the difference"

/** The ruleset's way, from [Ruleset.eachHitCounts], [Ruleset.hitPoints] and [Ruleset.lowerLoses]. */
val Ruleset.way: Way get() = when {
    hitPoints -> Way.HIT_POINTS
    lowerLoses -> Way.LOWER_LOSES
    eachHitCounts -> Way.EACH_HIT_COUNTS
    else -> Way.HIGHER_MINUS_LOWER
}

/** The ruleset with [way], and under hit points stopping at 0, as hit points always do. */
fun Ruleset.withWay(way: Way): Ruleset =
    copy(eachHitCounts = way == Way.EACH_HIT_COUNTS, hitPoints = way == Way.HIT_POINTS, lowerLoses = way == Way.LOWER_LOSES).withBelowZero(belowZero && way != Way.HIT_POINTS)

/** The ruleset with scores going below 0 or not; with them off, the losing score is off too, keeping its value. */
fun Ruleset.withBelowZero(on: Boolean): Ruleset = copy(belowZero = on, losingScoreOn = losingScoreOn && on)

/**
 * The ruleset editor switched to Points: no hits, so no hit points, no lower hit losing the difference and no exchange
 * limit, though the limit keeps its value. [Ruleset.eachHitCounts] stays, so Hits after it brings that way back.
 */
fun Ruleset.enteringPoints(): Ruleset = copy(hits = emptyList(), hitPoints = false, lowerLoses = false, exchangeLimitOn = false)

/** The ruleset editor switched to Hits: [FIRST_HITS] for a ruleset without hits, a ruleset with hits as it is. */
fun Ruleset.enteringHits(): Ruleset = if (hits.isEmpty()) copy(hits = FIRST_HITS) else this

/**
 * The ruleset editor's bout length and point cap stepped as the settings' are, and what a double gives, the double
 * limit, the exchange limit, the last-exchange time, the warning limit, the warning limit across bouts and the losing
 * score by one, each within its values.
 */
fun Ruleset.stepped(
    boutLengthSteps: Int = 0,
    pointCapSteps: Int = 0,
    doublePointsSteps: Int = 0,
    doubleLimitSteps: Int = 0,
    exchangeLimitSteps: Int = 0,
    lastExchangeSteps: Int = 0,
    warningLimitSteps: Int = 0,
    warningLimitAcrossBoutsSteps: Int = 0,
    losingScoreSteps: Int = 0,
): Ruleset = copy(
    boutLength = boutLength.steppedBoutLength(boutLengthSteps),
    pointCap = pointCap.steppedPointCap(pointCapSteps),
    doublePoints = (doublePoints + doublePointsSteps).coerceIn(DOUBLE_POINTS),
    doubleLimit = (doubleLimit + doubleLimitSteps).coerceIn(DOUBLE_LIMITS),
    exchangeLimit = (exchangeLimit + exchangeLimitSteps).coerceIn(EXCHANGE_LIMITS),
    lastExchange = LAST_EXCHANGE_TIMES[(LAST_EXCHANGE_TIMES.indexOf(lastExchange) + lastExchangeSteps).coerceIn(LAST_EXCHANGE_TIMES.indices)],
    warningLimit = (warningLimit + warningLimitSteps).coerceIn(WARNING_LIMITS),
    warningLimitAcrossBouts = (warningLimitAcrossBouts + warningLimitAcrossBoutsSteps).coerceIn(WARNING_LIMITS),
    losingScore = (losingScore + losingScoreSteps).coerceIn(LOSING_SCORES),
)

/** The ruleset editor's cost of the [warning]th of [WARNING_COST_NAMES], from 0, stepped by one, within a double's points. */
fun Ruleset.steppedWarningCost(warning: Int, steps: Int): Ruleset =
    copy(warningCosts = warningCosts.mapIndexed { i, cost -> if (i == warning) (cost + steps).coerceIn(DOUBLE_POINTS) else cost })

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

/** The warning limit, as the ruleset editor shows it: "1 warning" or "3 warnings". */
val Ruleset.warningLimitText: String get() = warningCountText(warningLimit)

/** The warning limit across bouts, as the ruleset editor shows it: "1 warning" or "3 warnings". */
val Ruleset.warningLimitAcrossBoutsText: String get() = warningCountText(warningLimitAcrossBouts)

/** A count of warnings: "1 warning" or "3 warnings". */
internal fun warningCountText(count: Int): String = if (count == 1) "1 warning" else "$count warnings"

/** What the warning limit gives, as the ruleset editor's choice names it: "Loses the bout", or with [disqualifies] "Disqualified". */
fun warningLimitChoiceText(disqualifies: Boolean): String = if (disqualifies) "Disqualified" else "Loses the bout"

/** New ruleset in the settings, and the title of the ruleset editor for a new ruleset. */
const val NEW_RULESET = "New ruleset"

/** The title of the ruleset editor for an edit of a custom ruleset. */
const val EDIT_RULESET = "Edit ruleset"

/** The ruleset editor's name field, as a screen reader names it. */
const val RULESET_NAME_FIELD = "The ruleset's name"

/** The step of hit value [hit], [up] or down, as a screen reader names it: "Lower the hit value 3". */
fun hitStepName(hit: Int, up: Boolean): String = "${if (up) "Raise" else "Lower"} the hit value $hit"

/** Remove beside hit value [hit], as a screen reader names it: "Remove the hit value 3". */
fun removeHitName(hit: Int): String = "Remove the hit value $hit"

/** The control that adds a hit value. */
const val ADD_HIT_VALUE = "Add a hit value"

/** The ruleset editor's choice of [Way.HIGHER_MINUS_LOWER]. */
const val HIGHER_MINUS_LOWER_NAME = "Higher hit minus lower"

/** The ruleset editor's choice of [Way.EACH_HIT_COUNTS]. */
const val EACH_HIT_COUNTS_NAME = "Each fencer's hit counts"

/** The ruleset editor's choice of [Way.HIT_POINTS]. */
const val HIT_POINTS_WAY_NAME = "Each hit takes hit points"

/** The ruleset editor's switch of scores below 0. */
const val BELOW_ZERO_NAME = "Scores go below 0"

/** The ruleset editor's Cancel, as a screen reader names it. */
const val CANCEL_RULESET = "Close the ruleset editor without saving"

/** The ruleset editor's Save, as a screen reader names it. */
const val SAVE_RULESET = "Save the ruleset"

/** Cancel of the question before a custom ruleset is deleted, as a screen reader names it. */
const val KEEP_RULESET = "Keep the ruleset"

/** Delete of the question before a custom ruleset is deleted, as a screen reader names it. */
const val DELETE_RULESET = "Delete the ruleset"

/** "Delete the ruleset Club", as a screen reader names the editor's Delete. */
fun Ruleset.deleteDescription(): String = "$DELETE_RULESET $label"

/** "Share the ruleset Club as text", as a screen reader names Share in the settings. */
fun Ruleset.shareDescription(): String = "Share the ruleset $label as text"

/** The step of the double limit, the exchange limit, both warning limits and each warning cost, as their step controls show it: "1". */
const val ONE_STEP_TEXT = "1"

/** What a double gives, as the ruleset editor names its row: "A double gives", or under hit points "A double takes". */
val Ruleset.doublePointsName: String get() = if (hitPoints) "A double takes" else "A double gives"

/** The double row's step, [more] or fewer, as a screen reader names it: "Give one point fewer for a double", or under hit points "Take one hit point fewer for a double". */
fun Ruleset.doublePointsStepName(more: Boolean): String =
    "${if (hitPoints) "Take one hit point" else "Give one point"} ${if (more) "more" else "fewer"} for a double"

/** The name of the ruleset editor's row for the double limit. */
const val DOUBLE_LIMIT_NAME = "Bout ends after"

/** The double limit as its step controls name it: "Lower the double limit by 1". */
const val DOUBLE_LIMIT_STEP_NAME = "double limit"

/** The note below the double limit. */
const val DOUBLES_COUNT_NOTE = "Doubles count with doubles switched on in the settings."

/** The double limit's row, as a screen reader names its switch: "Bout ends after 3 doubles". */
val Ruleset.doubleLimitDescription: String get() = "$DOUBLE_LIMIT_NAME $doubleLimitText"

/** The name of the ruleset editor's row for the exchange limit, the same as the double limit's. */
const val EXCHANGE_LIMIT_NAME = DOUBLE_LIMIT_NAME

/** The exchange limit as its step controls name it: "Lower the exchange limit by 1". */
const val EXCHANGE_LIMIT_STEP_NAME = "exchange limit"

/** The exchange limit's row, as a screen reader names its switch: "Bout ends after 10 exchanges". */
val Ruleset.exchangeLimitDescription: String get() = "$EXCHANGE_LIMIT_NAME $exchangeLimitText"

/** The name of the ruleset editor's switch for the warning costs. */
const val WARNING_COST_NAME = "Warnings cost points"

/** The cost of the [warning]th of [WARNING_COST_NAMES], from 0, as a screen reader names it: "2nd warning, 1 point". */
fun Ruleset.warningCostDescription(warning: Int): String = "${WARNING_COST_NAMES[warning]}, ${warningCostText(warning)}"

/** The name of the ruleset editor's row for the warning limit. */
const val WARNING_LIMIT_NAME = "Warning limit"

/** The warning limit as its step controls name it: "Lower the warning limit by 1". */
const val WARNING_LIMIT_STEP_NAME = "warning limit"

/** The warning limit's row, as a screen reader names its switch: "Warning limit, 3 warnings". */
val Ruleset.warningLimitDescription: String get() = "$WARNING_LIMIT_NAME, $warningLimitText"

/** The name of the ruleset editor's choice of what the warning limit gives. */
const val WARNING_LIMIT_CHOICE_NAME = "At the limit"

/** A choice of what the warning limit gives, as the Android app's screen reader names it: "At the limit, Disqualified". */
fun warningLimitChoiceDescription(disqualifies: Boolean): String = "$WARNING_LIMIT_CHOICE_NAME, ${warningLimitChoiceText(disqualifies)}"

/** The name of the ruleset editor's row for the warning limit across bouts. */
const val WARNING_LIMIT_ACROSS_BOUTS_NAME = "Warning limit across bouts"

/** The warning limit across bouts as its step controls name it: "Lower the warning limit across bouts by 1". */
const val WARNING_LIMIT_ACROSS_BOUTS_STEP_NAME = "warning limit across bouts"

/** The note below the warning limit across bouts. */
const val WARNINGS_COUNT_NOTE = "Warnings count with warnings switched on in the settings."

/** The warning limit across bouts' row, as a screen reader names its switch: "Warning limit across bouts, 3 warnings". */
val Ruleset.warningLimitAcrossBoutsDescription: String get() = "$WARNING_LIMIT_ACROSS_BOUTS_NAME, $warningLimitAcrossBoutsText"

/** The name of the ruleset editor's row for the last-exchange time. */
const val LAST_EXCHANGE_NAME = "Last exchange"

/** The last-exchange time's step down, as a screen reader names it. */
const val LAST_EXCHANGE_LATER_NAME = "Call the last exchange 5 seconds later"

/** The last-exchange time's step up, as a screen reader names it. */
const val LAST_EXCHANGE_EARLIER_NAME = "Call the last exchange 5 seconds earlier"

/** The last-exchange time's row, as a screen reader names it: "Last exchange, 10 seconds left". */
val Ruleset.lastExchangeDescription: String get() = "$LAST_EXCHANGE_NAME, $lastExchangeText"

/** The name of the ruleset editor's row for the losing score. */
const val LOSING_SCORE_NAME = "A fencer loses at"

/** The losing score as its step controls name it: "Lower the losing score by 1". */
const val LOSING_SCORE_STEP_NAME = "losing score"

/** The losing score, as the ruleset editor shows it: "−3". */
val Ruleset.losingScoreText: String get() = scoreText(losingScore)

/** The losing score's row, as a screen reader names its switch: "A fencer loses at −3". */
val Ruleset.losingScoreDescription: String get() = "$LOSING_SCORE_NAME $losingScoreText"

/** The last-exchange time, as the ruleset editor shows it: "10 seconds left". */
val Ruleset.lastExchangeText: String get() = "${lastExchange.inWholeSeconds} seconds left"

/**
 * The cost of the [warning]th of [WARNING_COST_NAMES], from 0, as the ruleset editor shows it: "Free", "1 point" or
 * "2 points", or under hit points "1 hit point" or "2 hit points".
 */
fun Ruleset.warningCostText(warning: Int): String {
    val point = if (hitPoints) "hit point" else "point"
    return when (val cost = warningCosts[warning]) {
        0 -> "Free"
        1 -> "1 $point"
        else -> "$cost ${point}s"
    }
}
