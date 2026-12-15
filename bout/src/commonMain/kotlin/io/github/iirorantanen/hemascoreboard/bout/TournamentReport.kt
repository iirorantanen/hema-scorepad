package io.github.iirorantanen.hemascoreboard.bout

/** The control in the pool dialog's last row of an open tournament that exports the Tournament report. */
const val EXPORT_REPORT = "Export report"

/** Export report, as a screen reader names it. */
const val EXPORT_REPORT_NAME = "Export the tournament report"

/** The line the pool dialog shows when the Tournament report could not be written. */
const val REPORT_NOT_SAVED = "The report could not be saved."

/** The suggested file name of the Tournament report exported on [date], given as yyyy-mm-dd. */
fun reportFileName(date: String): String = "hema-scorepad-tournament-$date.txt"

/**
 * The Tournament report exported on [date], yyyy-mm-dd: the placings once they show, then the ranking with its table
 * order, a line per pool with another scoreboard, and per fencer the counts under the ranking's column names.
 */
fun Tournament.reportText(date: String): String {
    val heads = listOfNotNull("B", "TP".takeIf { showsTablePoints }, "W", "T", "L", "+", "−", "±")
    val placingLines = placings?.let { placed -> listOf(PLACINGS_HEADING) + placed.mapIndexed { index, name -> placingText(index + 1, name) } + "" }.orEmpty()
    val rankingLines = ranking.mapIndexed { index, ranked ->
        val counts = if (ranked.row.counted) heads.zip(countTexts(ranked.row)).joinToString(", ") { (head, count) -> "$head $count" } else BOUTS_NOT_COUNTED
        "${placingText(index + 1, ranked.row.name)}, ${ranked.noteText()}: $counts"
    }
    return (listOf("Tournament, HEMA Scorepad", "Exported $date", "") + placingLines + "Ranking" + "Table order: ${tableOrder.label}" + handedOverTexts + rankingLines)
        .joinToString("\n", postfix = "\n")
}
