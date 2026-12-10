package io.github.iirorantanen.hemascoreboard.bout

import kotlin.time.Instant

/** The most results kept: keeping one more drops the oldest. */
const val MOST_RESULTS = 200

/** The final score of a bout that had begun, with the fencers' names, kept on the device when a new bout is confirmed. */
data class Result(
    /** The fencers' names the referee entered, none by default. */
    val names: Map<Fencer, String>,
    val scores: Map<Fencer, Int>,
    /** The count of doubles, or null when the doubles switch was off in the bout. */
    val doubles: Int?,
    /** The name of the bout's ruleset, as the bout had it. */
    val ruleset: String,
    /** When the new bout was confirmed, to the millisecond. */
    val kept: Instant,
    /** Whether [scores] are the hit points each fencer had left, under a ruleset with hit points. */
    val hitPoints: Boolean = false,
    /** Each fencer's count of warnings, or null when the warnings switch was off in the bout. */
    val warnings: Map<Fencer, Int>? = null,
    /** Where the bout was fenced, as Results shows it: "Pool", "Pool B", or its elimination round, "Semifinals"; null for a plain bout. */
    val fenced: String? = null,
)

/** The result of this bout, kept at [now], [fenced] where [Result.fenced] says. */
internal fun BoutState.result(now: Instant, fenced: String? = null) = Result(
    names = names,
    scores = Fencer.entries.associateWith(::score),
    doubles = doubles.takeIf { settings.doublesOn },
    ruleset = settings.ruleset.label,
    kept = Instant.fromEpochMilliseconds(now.toEpochMilliseconds()),
    hitPoints = settings.ruleset.hitPoints,
    warnings = Fencer.entries.associateWith(::warnings).takeIf { settings.warningsOn },
    fenced = fenced,
)

// One result a line, newest first. A tab parts the words: a name never holds one (cleanedName), and either name may be empty.
// The words: the time kept in milliseconds, Red's score, Blue's score, the count of doubles or "-", the ruleset, Red's name, Blue's name,
// then for hit points HIT_POINTS_WORD, which v1.8 leaves unread, showing the hit points left as scores (ADR 0015),
// then with warnings on WARNINGS_WORD and Red's and Blue's counts, as in "warnings:1,0", which v1.8 also leaves unread (ADR 0017),
// then for a pool or elimination bout FENCED_WORD and the code of where it was fenced, as in "fenced:pool-B", which v1.8 also leaves unread (ADR 0029).

internal const val WARNINGS_WORD = "warnings:"

private const val FENCED_WORD = "fenced:"

// The code stored for each place a result names, by the words Results shows for it: fixed, whatever those words become.
private val fencedCodes: Map<String, String> = mapOf("Pool" to "pool") + poolLetters.associate { "Pool $it" to "pool-$it" } +
    mapOf("Last 16" to "last-16", "Quarterfinals" to "quarterfinals", "Semifinals" to "semifinals", "Bronze match" to "bronze-match", "Final" to "final") +
    // A double elimination of 16 has the most second-chance rounds, 5.
    mapOf("Unbeaten final" to "unbeaten-final", "Second chance final" to "second-chance-final", "Final, second bout" to "final-second-bout") +
    (1..5).associate { "Second chance $it" to "second-chance-$it" }

/** The [WARNINGS_WORD] word of Red's and Blue's [counts], as in "warnings:1,0". */
internal fun warningsWord(counts: Map<Fencer, Int>): String = WARNINGS_WORD + Fencer.entries.joinToString(",") { "${counts.getValue(it)}" }

/** Red's and Blue's counts of a [warningsWord]; throws for a word that is not one. */
internal fun warningCounts(word: String): Map<Fencer, Int> {
    val counts = word.removePrefix(WARNINGS_WORD).split(',').map(String::toInt)
    require(counts.size == Fencer.entries.size)
    return Fencer.entries.zip(counts).toMap()
}

internal fun List<Result>.toText(): String = joinToString("\n") { result ->
    (
        listOf(result.kept.toEpochMilliseconds().toString()) +
            Fencer.entries.map { result.scores.getValue(it).toString() } +
            listOf(if (result.doubles == null) "-" else "${result.doubles}", result.ruleset) +
            Fencer.entries.map { result.names[it].orEmpty() } +
            listOfNotNull(
                HIT_POINTS_WORD.takeIf { result.hitPoints },
                result.warnings?.let(::warningsWord),
                result.fenced?.let { FENCED_WORD + fencedCodes.getValue(it) },
            )
        ).joinToString("\t")
}

/** The results [toText] wrote, or none when the text is not such a list, as one a later release saved may not be. */
internal fun resultsFromText(text: String?): List<Result> = if (text.isNullOrEmpty()) {
    emptyList()
} else {
    readOrNull {
        text.lines().map { line ->
            // Words a later release adds at the end of a line are left unread, so keeping a result does not drop its results.
            val words = line.split('\t')
            require(words.size >= 7)
            val (kept, red, blue, doubles, ruleset) = words
            Result(
                names = Fencer.entries.zip(words.subList(5, 7)).filter { it.second.isNotEmpty() }.toMap(),
                scores = mapOf(Fencer.RED to red.toInt(), Fencer.BLUE to blue.toInt()),
                doubles = if (doubles == "-") null else doubles.toInt(),
                ruleset = ruleset,
                kept = Instant.fromEpochMilliseconds(kept.toLong()),
                hitPoints = words.getOrNull(7) == HIT_POINTS_WORD,
                // A warnings word this release cannot read gives no counts, and the rest of the line is still read.
                warnings = words.drop(7).firstOrNull { it.startsWith(WARNINGS_WORD) }?.let { word ->
                    readOrNull { warningCounts(word) }
                },
                // A fenced word with a code this release does not know names nothing.
                fenced = words.drop(7).firstOrNull { it.startsWith(FENCED_WORD) }?.let { word ->
                    fencedCodes.entries.firstOrNull { FENCED_WORD + it.value == word }?.key
                },
            )
        }
    } ?: emptyList()
}
