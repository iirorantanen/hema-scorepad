package io.github.iirorantanen.hemascoreboard.bout

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The rules a bout is scored by, named by its [label]. [hits] are the values a hit can have, highest first: none where
 * the referee awards each point directly. With hits, an exchange gives the higher hit minus the lower to the fencer with
 * the higher, or, with [eachHitCounts], each fencer their own hit. The bout length and the point cap, each with its
 * switch, are the defaults choosing the ruleset sets.
 */
data class Ruleset(
    val label: String,
    val hits: List<Int> = emptyList(),
    val eachHitCounts: Boolean = false,
    val boutLength: Duration = 3.minutes,
    val timerOn: Boolean = true,
    val pointCap: Int = 10,
    val pointCapOn: Boolean = true,
) {
    companion object {
        val POINTS_ONLY = Ruleset("Points only")
        val NORDIC_3_2 = Ruleset("Nordic 3–2", listOf(3, 2))

        /** The built-in rulesets, by the word stored text names each with, as when they were an enum. */
        internal val builtIn = mapOf("POINTS_ONLY" to POINTS_ONLY, "NORDIC_3_2" to NORDIC_3_2)
    }
}

// Longer than the last ten seconds, so the last exchange never starts with the bout.
internal val LOWEST_BOUT_LENGTH = 30.seconds
internal const val LOWEST_POINT_CAP = 1

/** The most hit values a ruleset has, as the owner chose on #62. */
const val MOST_HITS = 3

/** The values a hit can have. */
val HIT_VALUES = 1..9

/** The hit values a ruleset starts with when the referee switches the ruleset editor to Hits from a ruleset without: Nordic 3–2's. */
val FIRST_HITS = Ruleset.NORDIC_3_2.hits

/** Whether a custom ruleset is one the bout keeps: a name as [cleanedName] leaves it, and hits and defaults the editor allows. */
internal val Ruleset.valid: Boolean get() =
    cleanedName(label) == label &&
        hits.size <= MOST_HITS &&
        hits.all { it in HIT_VALUES } &&
        hits == hits.distinct().sortedDescending() &&
        boutLength >= LOWEST_BOUT_LENGTH &&
        pointCap >= LOWEST_POINT_CAP

/** The words a custom ruleset is written out as: its name last, with "%" and spaces escaped, so it is one word. */
internal fun Ruleset.toWords(): String =
    "${hits.joinToString(",").ifEmpty { "-" }} $eachHitCounts ${boutLength.inWholeNanoseconds} $timerOn $pointCap $pointCapOn " +
        label.replace("%", "%25").replace(" ", "%20")

internal const val RULESET_WORDS = 7

/** The custom ruleset [toWords] wrote, from the first [RULESET_WORDS] of [words]. */
internal fun readRuleset(words: List<String>): Ruleset {
    val (hits, eachHitCounts, boutLength, timerOn, pointCap) = words
    return Ruleset(
        label = words[6].replace("%20", " ").replace("%25", "%"),
        hits = if (hits == "-") emptyList() else hits.split(',').map { it.toInt() },
        eachHitCounts = eachHitCounts.toBooleanStrict(),
        boutLength = boutLength.toLong().nanoseconds,
        timerOn = timerOn.toBooleanStrict(),
        pointCap = pointCap.toInt(),
        pointCapOn = words[5].toBooleanStrict(),
    ).also { require(it.valid) }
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

/** The ruleset editor's bout length stepped by 30 seconds and its point cap by one, neither below its lowest value. */
fun Ruleset.stepped(boutLengthSteps: Int = 0, pointCapSteps: Int = 0): Ruleset = copy(
    boutLength = (boutLength + 30.seconds * boutLengthSteps).coerceAtLeast(LOWEST_BOUT_LENGTH),
    pointCap = (pointCap + pointCapSteps).coerceAtLeast(LOWEST_POINT_CAP),
)
