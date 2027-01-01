package io.github.iirorantanen.hemascorepad.bout

/**
 * The Pool report exported on [date], yyyy-mm-dd: the pool table with its table order, and per fencer the counts under
 * the pool table's column names, then the [reportBouts]. An added shared pool's has its letter in the first line.
 */
fun Pool.reportText(date: String): String {
    val title = if (letter == null) "Pool" else "Pool $letter"
    val lines = table.mapIndexed { index, row -> "${placingText(index + 1, row.nameText())}: ${row.reportCounts(tableHeads, countTexts(row))}" }
    return (listOf("$title, HEMA Scorepad", "Exported $date", "", POOL_TABLE_HEADING, "Table order: ${tableOrder.label}") + lines + "" + "Bouts" + reportBouts())
        .joinToString("\n", postfix = "\n")
}

/** A line per bout in the bout order, as a report gives them: a [reportBout], or "Anna – David, not counted" for one that does not [Pool.counts]. */
internal fun Pool.reportBouts(): List<String> =
    order.mapIndexed { place, names -> if (counts(place)) reportBout(names, recordedText(place)) else "${plainPair(names)}, not counted" }

/** A bout of a report by its [names], with its recorded score [recorded]: "Anna – Bertil 4–2", or "Anna – Bertil, not recorded" for null. */
internal fun reportBout(names: Map<Fencer, String>, recorded: String?): String = plainPair(names) + if (recorded == null) ", not recorded" else " $recorded"
