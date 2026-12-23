package io.github.iirorantanen.hemascorepad.bout

/** The control in the pool dialog's last row that exports the Pool report, or an open tournament's Tournament report. */
const val EXPORT_REPORT = "Export report"

/** Export report, as a screen reader names it: "Export the pool report", "Export the tournament report". */
fun exportReportName(tournament: Boolean): String = "Export the ${poolWord(tournament)} report"

/** The suggested file name of the Pool report, or the [tournament]'s, exported on [date], given as yyyy-mm-dd. */
fun reportFileName(date: String, tournament: Boolean): String = "hema-scorepad-${poolWord(tournament)}-$date.txt"

/** The [counts] of a row under the column names [heads], as a report gives them: "W 2, T 0", or "bouts not counted". */
internal fun PoolRow.reportCounts(heads: List<String>, counts: List<String>): String =
    if (counted) heads.zip(counts).joinToString(", ") { (head, count) -> "$head $count" } else BOUTS_NOT_COUNTED

/**
 * The Tournament report exported on [date], yyyy-mm-dd: the placings once they show, then the ranking with its table
 * order, a line per pool with another scoreboard, and per fencer the counts under the ranking's column names.
 */
fun Tournament.reportText(date: String): String {
    val heads = listOfNotNull("B", "TP".takeIf { showsTablePoints }, "W", "T", "L", "+", "−", "±")
    val placingLines = placings?.let { placed -> listOf(PLACINGS_HEADING) + placed.mapIndexed { index, name -> placingText(index + 1, name) } + "" }.orEmpty()
    val rankingLines = ranking.mapIndexed { index, ranked ->
        "${placingText(index + 1, ranked.row.name)}, ${ranked.noteText()}: ${ranked.row.reportCounts(heads, countTexts(ranked.row))}"
    }
    return (listOf("Tournament, HEMA Scorepad", "Exported $date", "") + placingLines + "Ranking" + "Table order: ${tableOrder.label}" + handedOverTexts + rankingLines)
        .joinToString("\n", postfix = "\n")
}
