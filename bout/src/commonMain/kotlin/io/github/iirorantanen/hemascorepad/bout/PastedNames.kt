package io.github.iirorantanen.hemascorepad.bout

/** Paste names, as a screen reader names it in the pool. */
const val PASTE_NAMES_NAME = "Paste a list of the fencers' names"

/** The words of Paste names, in the pool while none is open. */
val PASTE_NAMES = PasteText(
    "Paste names",
    "The list of names",
    "Paste or type the names, one per line, with a rating after the name if there is one",
    KEEP_NAMES,
    "Use the names",
    confirm = "Use names",
)

/**
 * The fencers' [names] in the list the referee gave Paste names, the highest rating first and otherwise in its order,
 * each as a fencer's name is kept, how many of them had a rating, [rated], and how many were [cut] to [LONGEST_NAME]
 * characters.
 */
data class PastedNames(val names: List<String>, val rated: Int, val cut: Int) {
    /** Whether the names can go into the name fields: there is one, and no more than the most pools take. */
    val canUse: Boolean get() = names.size in 1..MOST_IN_POOL * MOST_POOLS

    /** What the name fields hold once the names are used: a name each, and empty ones up to [FEWEST_IN_POOL]. */
    val fields: List<String> get() = names + List((FEWEST_IN_POOL - names.size).coerceAtLeast(0)) { "" }

    /** The line under the list, where the name fields hold [entered]: "12 names, 10 with a rating, highest first, 2 cut to 24 characters, in place of the 5 entered". */
    fun lineText(entered: List<String>): String {
        if (names.isEmpty()) return PASTE_NAMES.prompt
        if (!canUse) return poolNamesProblem(names, MOST_POOLS)!!
        val replaced = entered.count { cleanedName(it) != null }
        return (if (names.size == 1) "1 name" else "${names.size} names") +
            (if (rated > 0) ", $rated with a rating, highest first" else "") +
            (if (cut > 0) ", $cut cut to $LONGEST_NAME characters" else "") +
            (if (replaced > 0) ", in place of the $replaced entered" else "")
    }
}

private val listNumber = Regex("^[0-9]+[.)]")

// A name, what parts it from its rating, and the rating. \u00A0 is the no-break space of a list copied from a web page.
private val ratedLine = Regex("^(.*?[^ \t\u00A0,;])([ \t\u00A0,;]+)([0-9]{3,}(?:[.,][0-9]+)?)$")

/** The name in [line] and its rating, or all of [line] and null with no rating in it. */
private fun readRating(line: String): Pair<String, Double?> {
    val match = ratedLine.find(line) ?: return line to null
    val (name, between, rating) = match.destructured
    // "Anna 1,480": a comma alone between two digits is within a number.
    if (cleanedName(name) == null || between == "," && name.last().isDigit()) return line to null
    return name to rating.replace(',', '.').toDouble()
}

/**
 * Reads [text] as a list of fencers' names, one per line. A number at the start of a line is dropped when "." or ")"
 * follows it, and a line with no name in it is passed over. A number of three digits or more at the end of a line, after
 * a name, is the fencer's rating: the names go in the order of the ratings, the highest first, then those with none.
 */
fun readPastedNames(text: String): PastedNames {
    val lines = text.lines().map { it.trim().replaceFirst(listNumber, "").trim() }.filter { cleanedName(it) != null }
        .map(::readRating).sortedByDescending { (_, rating) -> rating }
    return PastedNames(
        lines.map { (name, _) -> cleanedName(name)!! },
        rated = lines.count { (_, rating) -> rating != null },
        cut = lines.count { (name, _) -> name.length > LONGEST_NAME },
    )
}
