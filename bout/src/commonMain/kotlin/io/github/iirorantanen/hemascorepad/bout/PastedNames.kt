package io.github.iirorantanen.hemascorepad.bout

/** Paste names, as a screen reader names it in the pool. */
const val PASTE_NAMES_NAME = "Paste a list of the fencers' names"

/** The words of Paste names, in the pool while none is open. */
val PASTE_NAMES = PasteText("Paste names", "The list of names", "Paste or type the names, one per line", KEEP_NAMES, "Use the names", confirm = "Use names")

/**
 * The fencers' [names] in the list the referee gave Paste names, in its order, each as a fencer's name is kept, and how
 * many of them were [cut] to [LONGEST_NAME] characters.
 */
data class PastedNames(val names: List<String>, val cut: Int) {
    /** Whether the names can go into the name fields: there is one, and no more than the most pools take. */
    val canUse: Boolean get() = names.size in 1..MOST_IN_POOL * MOST_POOLS

    /** What the name fields hold once the names are used: a name each, and empty ones up to [FEWEST_IN_POOL]. */
    val fields: List<String> get() = names + List((FEWEST_IN_POOL - names.size).coerceAtLeast(0)) { "" }

    /** The line under the list, where the name fields hold [entered]: "12 names, 2 cut to 24 characters, in place of the 5 entered". */
    fun lineText(entered: List<String>): String {
        if (names.isEmpty()) return PASTE_NAMES.prompt
        if (!canUse) return poolNamesProblem(names, MOST_POOLS)!!
        val replaced = entered.count { cleanedName(it) != null }
        return (if (names.size == 1) "1 name" else "${names.size} names") +
            (if (cut > 0) ", $cut cut to $LONGEST_NAME characters" else "") +
            (if (replaced > 0) ", in place of the $replaced entered" else "")
    }
}

private val listNumber = Regex("^[0-9]+[.)]")

/**
 * Reads [text] as a list of fencers' names, one per line. A number at the start of a line is dropped when "." or ")"
 * follows it, and a line with no name in it is passed over.
 */
fun readPastedNames(text: String): PastedNames {
    val lines = text.lines().map { it.trim().replaceFirst(listNumber, "").trim() }.filter { cleanedName(it) != null }
    return PastedNames(lines.map { cleanedName(it)!! }, cut = lines.count { it.length > LONGEST_NAME })
}
