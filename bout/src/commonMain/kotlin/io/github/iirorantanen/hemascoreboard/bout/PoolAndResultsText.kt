package io.github.iirorantanen.hemascoreboard.bout

// The words of the pool and of Results, here so both UIs use the same ones.

/** The line under the title of a pool of a tournament that is with another scoreboard ([Pool.handedOver]). */
const val HANDED_OVER_NOTE = "With another scoreboard"

/** The bout at [place] in the bout order, as its accessible names give it: "Anna against Bertil". */
fun Pool.pairText(place: Int): String = order[place].let { "${it.getValue(Fencer.RED)} against ${it.getValue(Fencer.BLUE)}" }

/**
 * The recorded score of the bout at [place]: "4–2", or "4–2, lost by both" for a bout [Pool.lostByBoth], and for a bout
 * [Pool.lostBy] one fencer "4–2, lost by Anna", or "4–2, Anna disqualified" where the pool's warning limit disqualifies
 * or the bout was lost at the warning limit across bouts; null when none is recorded.
 */
fun Pool.recordedText(place: Int): String? = scores[place]?.let { score ->
    val disqualified = settings.ruleset.warningLimitDisqualifies || lostAcrossBouts(place)
    Fencer.entries.joinToString("–") { scoreText(score.getValue(it)) } + when (place) {
        in lostByBoth -> ", lost by both"
        in lostBy -> order[place].getValue(lostBy.getValue(place)).let { if (disqualified) ", $it disqualified" else ", lost by $it" }
        else -> ""
    }
}

/** The line under the bout on the scoreboard in the bout order: "On the scoreboard: 1–0". */
fun BoutState.onScoreboardText(): String = "On the scoreboard: " + Fencer.entries.joinToString("–") { scoreText(score(it)) }

/** The line the questions that record a pool bout's score add when both fencers reached the warning limit, and not the double limit. */
private const val WARNING_LIMIT_BOTH_NOTE = "\nLost by both: the warning limit was reached."

/** The line the questions that record a pool bout's score add when [name] alone reached the warning limit of [ruleset]. */
private fun warningLimitNote(name: String, ruleset: Ruleset) =
    if (ruleset.warningLimitDisqualifies) "\n$name disqualified: the warning limit was reached." else "\nLost by $name: the warning limit was reached."

/** The line the questions that record a pool bout's score add when [name] alone reached the warning limit across bouts. */
private fun acrossBoutsNote(name: String) = "\n$name disqualified: the warning limit across bouts was reached."

/**
 * The body of the "Record the score?" question for a pool bout, which has both names: "Anna 1 – Bertil 0", and a line
 * more when the bout ended at the double limit, the warning limit or the warning limit across bouts.
 */
internal fun BoutState.recordText(): String =
    Fencer.entries.joinToString(" – ") { "${names.getValue(it)} ${scoreText(score(it))}" } + when {
        reachedDoubleLimit -> DOUBLE_LIMIT_NOTE
        lostByBoth -> WARNING_LIMIT_BOTH_NOTE
        else -> lostAtWarningLimit?.let {
            if (reachedWarningLimitAcrossBouts(it)) acrossBoutsNote(names.getValue(it)) else warningLimitNote(names.getValue(it), settings.ruleset)
        }.orEmpty()
    }

/**
 * The body of the "Delete the recorded score?" question for the bout at [place], as [recordText] words it from the
 * recorded score: "Anna 1 – Bertil 0", with a line more for each withdrawn fencer whose bouts would then stop counting.
 */
fun Pool.deleteText(place: Int): String = scores.getValue(place).let { score ->
    // shortcut: a bout lost by both is said to be at the warning limit only where the pool's ruleset has no double limit, as
    // the pool does not store which limit it was; store it if a ruleset with both limits makes that matter.
    val lost = when (place) {
        in lostByBoth -> if (settings.ruleset.warningLimitOn && !settings.ruleset.doubleLimitOn) WARNING_LIMIT_BOTH_NOTE else DOUBLE_LIMIT_NOTE
        in lostBy -> order[place].getValue(lostBy.getValue(place)).let { if (lostAcrossBouts(place)) acrossBoutsNote(it) else warningLimitNote(it, settings.ruleset) }
        else -> ""
    }
    Fencer.entries.joinToString(" – ") { "${order[place].getValue(it)} ${scoreText(score.getValue(it))}" } +
        lost +
        order[place].values.filter { it in withdrawn }.joinToString("") { "\nNone of $it's bouts will count." }
}

/** The body of the "Withdraw <name>?" question for [name], a fencer of this pool: whether their recorded bouts still count. */
internal fun Pool.withdrawText(name: String): String =
    "Their bouts not yet fenced will not be fenced.\n" + if (allRecorded(name)) "Their recorded bouts still count." else "None of their bouts will count."

/** "Not counted", in place of a recorded score in the bout order, for the bout at [place] when it does not [Pool.counts]. */
fun Pool.notCountedText(place: Int): String? = "Not counted".takeUnless { counts(place) }

/**
 * The note under the name in a row of the pool table: "Withdrawn" for a withdrawn fencer, the count of [PoolRow.warnings]
 * above 0, "2 warnings", or both, "Withdrawn, 2 warnings"; null for neither.
 */
fun PoolRow.noteText(): String? =
    listOfNotNull("Withdrawn".takeIf { withdrawn }, warningCountText(warnings).takeIf { warnings > 0 }).joinToString(", ").ifEmpty { null }

/** The ± of a row of the pool table or the ranking, points scored minus received: "+4", "0", or "−4" with U+2212 as the "−" heading. */
fun PoolRow.differenceText(): String = (scored - received).let { if (it > 0) "+$it" else scoreText(it) }

/**
 * The counts of a row of the pool table in its columns W, T, L, +, − and ±, with B, the bouts fenced, first in the
 * [ranked] row of the ranking; "–" in each while the row's bouts do not count.
 */
fun PoolRow.countTexts(ranked: Boolean = false): List<String> =
    (listOfNotNull(fenced.takeIf { ranked }, won, tied, lost, scored, received).map(::scoreText) + differenceText()).map { if (counted) it else "–" }

// Whether a table shows the column TP, table points: under a custom table order.
private val TableOrder.shown: Boolean get() = this != TableOrder.WINS

// The TP of [row], "–" while its bouts do not count, or nothing where TP does not show.
private fun TableOrder.pointsTexts(row: PoolRow): List<String> = if (shown) listOf(if (row.counted) scoreText(tablePoints(row)) else "–") else emptyList()

private fun TableOrder.pointsSaid(row: PoolRow): String = if (shown && row.counted) "${tablePointsText(tablePoints(row))}, " else ""

/** Whether the pool table shows the column TP, table points, before W: under a custom table order. */
val Pool.showsTablePoints: Boolean get() = tableOrder.shown

/**
 * The counts of [row] of the pool table as [countTexts] gives them, with its table points first where [showsTablePoints]
 * and its doubles last, the column D, where the pool [Pool.countsDoubles], "–" there too while its bouts do not count.
 */
fun Pool.countTexts(row: PoolRow): List<String> =
    tableOrder.pointsTexts(row) + row.countTexts() + listOfNotNull((if (row.counted) scoreText(row.doubles) else "–").takeIf { countsDoubles })

/** What a screen reader says of [row]'s table points before its counts: "3 table points, ", or nothing where TP does not show or the row is not counted. */
fun Pool.tablePointsSaid(row: PoolRow): String = tableOrder.pointsSaid(row)

/** What a screen reader says of [row]'s doubles after its counts: ", doubles 2", or nothing where D does not show or the row is not counted. */
fun Pool.doublesSaid(row: PoolRow): String = if (countsDoubles && row.counted) ", doubles ${row.doubles}" else ""

/** Whether the ranking shows the column TP, the total table points, after B and before W: under a custom table order. */
val Tournament.showsTablePoints: Boolean get() = tableOrder.shown

/** The counts of [row] of the ranking as [PoolRow.countTexts] gives them for it, with its total table points after B where [showsTablePoints]. */
fun Tournament.countTexts(row: PoolRow): List<String> = row.countTexts(ranked = true).let { it.take(1) + tableOrder.pointsTexts(row) + it.drop(1) }

/** What a screen reader says of [row]'s table points after its bouts fenced: "3 table points, ", or nothing where TP does not show or the row is not counted. */
fun Tournament.tablePointsSaid(row: PoolRow): String = tableOrder.pointsSaid(row)

/** The name of a row of the pool table, as a screen reader says it: "Anna", "Anna, withdrawn", "Anna, withdrawn, 2 warnings". */
fun PoolRow.nameText(): String = listOfNotNull(name, noteText()?.lowercase()).joinToString(", ")

/** The note under the name in a row of the ranking: "Pool A", or "Pool B, withdrawn" for a withdrawn fencer. */
fun RankingRow.noteText(): String = "Pool $pool" + if (row.withdrawn) ", withdrawn" else ""

/** [fencer]'s name in the result, or their colour when none was entered: "Anna", "Blue". */
fun Result.nameText(fencer: Fencer): String = names[fencer] ?: fencer.label

/** [fencer]'s score in the result: "3", or "3 hit points left" for a result with hit points. */
fun Result.scoreText(fencer: Fencer): String = scoreText(scores.getValue(fencer)) + if (hitPoints) " hit points left" else ""

/** "Doubles: 2", or null for a result that kept no count of doubles. */
fun Result.doublesText(): String? = doubles?.let(::doublesLine)

/** Each fencer's count of warnings, Red first: "Warnings: Red 0, Blue 1", or null for a result that kept none. */
fun Result.warningsText(): String? = warnings?.let { counts -> warningsLine(counts::getValue) }

internal fun doublesLine(doubles: Int) = "Doubles: $doubles"

internal fun warningsLine(count: (Fencer) -> Int) = "Warnings: ${Fencer.entries.joinToString(", ") { "${it.label} ${count(it)}" }}"
