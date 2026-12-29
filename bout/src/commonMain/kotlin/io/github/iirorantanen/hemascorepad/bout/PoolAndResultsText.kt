package io.github.iirorantanen.hemascorepad.bout

// The words of the pool and of Results, here so both UIs use the same ones.

/** The line under the title of a pool of a tournament that is with another scoreboard ([Pool.handedOver]). */
const val HANDED_OVER_NOTE = "With another scoreboard"

/** The bout at [place] in the bout order, as its accessible names give it: "Anna against Bertil". */
fun Pool.pairText(place: Int): String = order[place].let { "${it.getValue(Fencer.RED)} against ${it.getValue(Fencer.BLUE)}" }

/** The bout at [place] in the bout order, as a screen reader names it while it does not [Pool.counts]: "Anna against Bertil, not counted". */
fun Pool.notCountedDescription(place: Int): String = "${pairText(place)}, not counted"

/** Pool in the settings, as a screen reader names it. */
const val OPEN_POOL_NAME = "Open the pool"

/** Close of the pool, as a screen reader names it. */
const val CLOSE_POOL_NAME = "Close the pool"

/** The heading of the pool table. */
const val POOL_TABLE_HEADING = "Pool table"

/** The control that adds a name field to a pool not yet started. */
const val ADD_FENCER = "Add a fencer"

/** Remove beside the name field of the fencer at [index], from 0, as a screen reader names it: "Remove fencer 4". */
fun removeFencerName(index: Int): String = "Remove fencer ${index + 1}"

/** The name field of the fencer at [index] of a pool, from 0, as a screen reader names it: "Fencer 4's name". */
fun fencerNameFieldName(index: Int): String = "Fencer ${index + 1}'s name"

internal fun poolWord(tournament: Boolean) = if (tournament) "tournament" else "pool"

/** The control that starts the pool, or with more than one of [pools] the tournament: "Start pool", "Start tournament". */
fun startPoolText(pools: Int): String = "Start ${poolWord(pools > 1)}"

/** The same control, as a screen reader names it: "Start the pool", "Start the tournament". */
fun startPoolName(pools: Int): String = "Start the ${poolWord(pools > 1)}"

/** The control that ends the pool, or the [tournament]: "End pool", "End tournament". */
fun endPoolText(tournament: Boolean): String = "End ${poolWord(tournament)}"

/** The same control, as a screen reader names it: "End the pool", "End the tournament". */
fun endPoolName(tournament: Boolean): String = "End the ${poolWord(tournament)}"

/** Edit names, the control in the pool and the title of the dialog it opens. */
const val EDIT_NAMES = "Edit names"

/** Edit names' screen reader name in the pool. */
const val EDIT_NAMES_NAME = "Edit the fencers' names"

/** Cancel of Edit names, as a screen reader names it. */
const val KEEP_NAMES = "Keep the names"

/** Save of Edit names, as a screen reader names it. */
const val SAVE_NAMES = "Save the names"

/** Withdraw a fencer, the control in the pool and the title of the withdraw list. */
const val WITHDRAW_FENCER = "Withdraw a fencer"

/** Withdraw a fencer's screen reader name in the pool. */
const val WITHDRAW_FENCER_NAME = "Withdraw a fencer or return one to the pool"

/** Cancel of the withdraw list, as a screen reader names it. */
const val WITHDRAW_NO_ONE = "Withdraw no one"

/** The control that hands a pool of the tournament to another scoreboard. */
const val HAND_OVER = "Hand over"

/** The pool's line once Hand over or Hand back copied the shared pool, where the device has no share sheet. */
const val SHARED_POOL_COPIED = "The shared pool is copied."

/** Hand over, as a screen reader names it for Pool [letter]: "Hand Pool B to another scoreboard". */
fun handOverName(letter: Char): String = "Hand Pool $letter to another scoreboard"

/** The control that takes back a pool of the tournament that is with another scoreboard. */
const val TAKE_BACK = "Take back"

/** Take back, as a screen reader names it for Pool [letter]: "Take back Pool B from the other scoreboard". */
fun takeBackName(letter: Char): String = "Take back Pool $letter from the other scoreboard"

/** The control that hands a shared pool back to the scoreboard that started the tournament. */
const val HAND_BACK = "Hand back"

/** Hand back, as a screen reader names it for the shared Pool [letter]: "Hand Pool B back to the scoreboard that started the tournament". */
fun handBackName(letter: Char): String = "Hand Pool $letter back to the scoreboard that started the tournament"

/** Add shared pool, as a screen reader names it: "Add a pool shared from another scoreboard", or in a [tournament] "Add a pool handed back from another scoreboard". */
fun addSharedPoolName(tournament: Boolean): String = "Add a pool ${if (tournament) "handed back" else "shared"} from another scoreboard"

/** The screen reader name of the hold that asks before a recorded score is deleted, and of the question's Delete. */
const val DELETE_SCORE_NAME = "Delete the recorded score"

/** The question before the recorded score of the bout at [place] is deleted, with [deleteText] as its body. */
fun Pool.deleteScoreText(place: Int): QuestionText = QuestionText("$DELETE_SCORE_NAME?", deleteText(place), "Keep the score", "Delete", DELETE_SCORE_NAME)

/** Results in the settings, as a screen reader names it. */
const val SHOW_RESULTS_NAME = "Show the results"

/** Close of Results, as a screen reader names it. */
const val CLOSE_RESULTS_NAME = "Close the results"

/** The line Results shows with no result kept. */
const val NO_RESULTS = "No results yet."

/** Results' control that deletes every result. */
const val DELETE_ALL_RESULTS = "Delete all"

/** The same control, as a screen reader names it. */
const val DELETE_ALL_RESULTS_NAME = "Delete all results"

/** The question before one result is deleted, or [all] of them: "Delete this result?" or "Delete all results?". */
fun deleteResultsText(all: Boolean): QuestionText = if (all) {
    QuestionText("$DELETE_ALL_RESULTS_NAME?", null, "Keep the results", DELETE_ALL_RESULTS, DELETE_ALL_RESULTS_NAME)
} else {
    QuestionText("Delete this result?", null, "Keep the result", "Delete", "Delete the result")
}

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

private const val ON_THE_SCOREBOARD = "On the scoreboard: "

// "3–2", Red first.
private fun BoutState.scorePair() = Fencer.entries.joinToString("–") { scoreText(score(it)) }

/** The line under the bout on the scoreboard in the bout order: "On the scoreboard: 1–0". */
fun BoutState.onScoreboardText(): String = ON_THE_SCOREBOARD + scorePair()

/**
 * The tournament view's line naming the tournament's bout on the scoreboard, with its pool or its elimination round: "On the
 * scoreboard: Pool B, Anna – Bertil", and once it has begun its score, "On the scoreboard: Semifinals, Anna – Ben, 3–2". Null
 * on a plain bout or with no tournament open.
 */
fun Scoreboard.onScoreboardText(): String? {
    val line = tournament?.onScoreboardText() ?: return null
    return line + if (bout.begun) ", ${bout.scorePair()}" else ""
}

/** The same line while that bout has not begun, by the tournament alone, as a spectator's device words it. */
internal fun Tournament.onScoreboardText(): String? {
    val (where, names) = elimination?.let { open -> open.onScoreboard?.let { open.heading(it) to open.bout(it)!! } }
        ?: pools.indices.firstNotNullOfOrNull { index -> pools[index].run { onScoreboard?.let { "Pool ${'A' + index}" to order[it] } } }
        ?: return null
    return "$ON_THE_SCOREBOARD$where, ${plainPair(names)}"
}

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

/** The column names of the pool table, each above its count in [countTexts]. */
val Pool.tableHeads: List<String>
    get() = listOfNotNull("TP".takeIf { showsTablePoints }, "W", "T", "L", "+", "−", "±", "D".takeIf { countsDoubles })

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

/** What a screen reader, the Pool report and the Tournament report say in place of the counts of a row whose bouts do not count. */
const val BOUTS_NOT_COUNTED = "bouts not counted"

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

/** Results' Share, as a screen reader names it. */
const val SHARE_RESULTS_NAME = "Share the results"

/** Results' line once Share copied the results, where the device has no share sheet. */
const val RESULTS_COPIED = "The results are copied."

/**
 * The results as the text the referee shares from Results: a block per result, newest first, each with the date and time
 * [keptAt] gives in the device's own format, the ruleset and where it was fenced, then the score with each name entered,
 * Red first, and the doubles and warnings where kept. No winner is named.
 */
fun List<Result>.shareText(keptAt: (Result) -> String): String = (
    listOf("Results, HEMA Scorepad") + map { result ->
        listOfNotNull(
            listOfNotNull(keptAt(result), result.ruleset, result.fenced).joinToString(" · "),
            result.names.sharedScoreLine(result::scoreText),
            result.doublesText(),
            result.warningsText(),
        ).joinToString("\n")
    }
    ).joinToString("\n\n")

internal fun doublesLine(doubles: Int) = "Doubles: $doubles"

internal fun warningsLine(count: (Fencer) -> Int) = "Warnings: ${Fencer.entries.joinToString(", ") { "${it.label} ${count(it)}" }}"
