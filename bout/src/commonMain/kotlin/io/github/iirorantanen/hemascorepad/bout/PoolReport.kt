package io.github.iirorantanen.hemascorepad.bout

/**
 * The Pool report exported on [date], yyyy-mm-dd: the pool table with its table order, and per fencer the counts under
 * the pool table's column names. An added shared pool's has its letter in the first line.
 */
fun Pool.reportText(date: String): String {
    val title = if (letter == null) "Pool" else "Pool $letter"
    val lines = table.mapIndexed { index, row -> "${placingText(index + 1, row.nameText())}: ${row.reportCounts(tableHeads, countTexts(row))}" }
    return (listOf("$title, HEMA Scorepad", "Exported $date", "", POOL_TABLE_HEADING, "Table order: ${tableOrder.label}") + lines).joinToString("\n", postfix = "\n")
}
