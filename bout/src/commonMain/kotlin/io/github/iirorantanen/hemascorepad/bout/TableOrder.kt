package io.github.iirorantanen.hemascorepad.bout

/** What a table order compares after table points, as its "Then by" rows name it. Each key puts the higher first. */
enum class TableKey(val label: String) {
    WINS("Wins"),
    DIFFERENCE("Difference"),
    SCORED("Points scored"),
    FEWEST_RECEIVED("Fewest received"),
    FEWEST_LOSSES("Fewest losses"),
    FEWEST_DOUBLES("Fewest doubles"),
    HEAD_TO_HEAD("Head to head"),
    NOTHING("Nothing"),
}

/** A bout's outcome for a fencer, by which a table order gives table points. */
enum class TableOutcome(internal val word: String) { WIN("win"), TIE("tie"), LOSS("loss") }

/** The table points a table order can give per bout won, tied or lost. */
val TABLE_POINTS = 0..9

/** The count of "Then by" keys of a table order. */
const val THEN_BY_KEYS = 3

/**
 * The way a pool's table is ordered, named by its [label]: the table points a [win], a [tie] and a [loss] give, then the
 * [thenBy] keys in turn, [TableKey.NOTHING] skipped, then the order the names were entered.
 */
data class TableOrder(
    val label: String,
    val win: Int = 1,
    val tie: Int = 0,
    val loss: Int = 0,
    val thenBy: List<TableKey> = listOf(TableKey.DIFFERENCE, TableKey.SCORED, TableKey.NOTHING),
) {
    companion object {
        /** The built-in table order, which cannot be edited or deleted: the pool table's order before table orders. */
        val WINS = TableOrder("Wins")
    }
}

/** A row's table points: bouts won, tied and lost, a bout lost by both among the lost, each times its table points. */
fun TableOrder.tablePoints(row: PoolRow): Int = row.won * win + row.tied * tie + row.lost * loss

/** The table points [outcome] gives. */
fun TableOrder.points(outcome: TableOutcome): Int = when (outcome) {
    TableOutcome.WIN -> win
    TableOutcome.TIE -> tie
    TableOutcome.LOSS -> loss
}

/** The table order editor's table points of [outcome] stepped by [steps], within [TABLE_POINTS]. */
fun TableOrder.steppedPoints(outcome: TableOutcome, steps: Int): TableOrder = (points(outcome) + steps).coerceIn(TABLE_POINTS).let {
    when (outcome) {
        TableOutcome.WIN -> copy(win = it)
        TableOutcome.TIE -> copy(tie = it)
        TableOutcome.LOSS -> copy(loss = it)
    }
}

/** The table order editor's [index]th "Then by" key, from 0, changed to [key]. */
fun TableOrder.withThenBy(index: Int, key: TableKey): TableOrder = copy(thenBy = thenBy.mapIndexed { i, it -> if (i == index) key else it })

private fun TableKey.value(row: PoolRow): Int = when (this) {
    TableKey.WINS -> row.won
    TableKey.DIFFERENCE -> row.scored - row.received
    TableKey.SCORED -> row.scored
    TableKey.FEWEST_RECEIVED -> -row.received
    TableKey.FEWEST_LOSSES -> -row.lost
    TableKey.FEWEST_DOUBLES -> -row.doubles
    // "Nothing"; "Head to head" needs the level group, so [sorted] counts it in place of this.
    else -> 0
}

/**
 * [items] in the table order, by their [row]: the rows whose bouts are counted first, then by table points, then by each
 * key, each count as [measure] makes it; a stable sort keeps the order given after them. [TableKey.HEAD_TO_HEAD] gives
 * each item of a group still level the value [headToHead] makes of it among that group, the group included.
 */
internal fun <T> TableOrder.sorted(items: List<T>, row: (T) -> PoolRow, measure: PoolRow.(Int) -> Double, headToHead: (T, List<T>) -> Double): List<T> {
    val steps = listOf<(T, List<T>) -> Double>({ it, _ -> if (row(it).counted) 1.0 else 0.0 }, { it, _ -> row(it).measure(tablePoints(row(it))) }) +
        thenBy.map { key -> if (key == TableKey.HEAD_TO_HEAD) headToHead else { it, _ -> row(it).measure(key.value(row(it))) } }
    // Each step orders each level group, the higher first, and splits it where the value changes.
    return steps.fold(listOf(items)) { groups, step ->
        groups.flatMap { group -> group.map { it to step(it, group) }.sortedByDescending { it.second }.groupBy({ it.second }, { it.first }).values }
    }.flatten()
}

/** A count per bout fenced, as the pools of a tournament can differ in size by one; 0 with no bout fenced. Equal quotients of whole numbers are equal doubles, so a tie on a ratio stays a tie. */
internal fun perBout(count: Int, fenced: Int): Double = if (fenced == 0) 0.0 else count.toDouble() / fenced

/** Whether a custom table order is one the scoreboard keeps: a name as [cleanedName] leaves it, and values the editor allows. */
internal val TableOrder.valid: Boolean
    get() = cleanedName(label) == label && listOf(win, tie, loss).all { it in TABLE_POINTS } && thenBy.size == THEN_BY_KEYS

internal const val TABLE_ORDER_WORDS = 4 + THEN_BY_KEYS

// A table order as one line of words: the table points of a win, a tie and a loss, the keys, then the name with "%" and
// plain spaces escaped, so it is one word. A line of any other count of words is not read (ADR 0030).
// A shared table order holds the same words, so a change to them takes its next version mark too (ADR 0053).
internal fun TableOrder.toWords(): String = "$win $tie $loss ${thenBy.joinToString(" ") { it.name }} ${label.replace("%", "%25").replace(" ", "%20")}"

/** The table order [toWords] wrote; throws for any other text. */
internal fun readTableOrder(words: String): TableOrder {
    val all = words.split(' ')
    require(all.size == TABLE_ORDER_WORDS)
    val (win, tie, loss) = all.take(3).map { it.toInt() }
    val label = all.last().replace("%20", " ").replace("%25", "%")
    return TableOrder(label, win, tie, loss, all.subList(3, 3 + THEN_BY_KEYS).map(TableKey::valueOf)).also { require(it.valid) }
}

/** The custom table orders kept on a device, in the order created, the [chosen] one, and the lines this release does not read, kept as they are. */
internal class KeptTableOrders(val chosen: TableOrder, val custom: List<TableOrder>, val unread: List<String> = emptyList())

// The name of the chosen table order on the first line, then a line per custom table order, then the lines not read, so a
// device that went back a release keeps a later release's table orders. Kept apart from the bout and its settings, so a
// release before table orders reads the bout as before (ADR 0030).
internal fun KeptTableOrders.toText(): String = (listOf(chosen.label) + custom.map { it.toWords() } + unread).joinToString("\n")

/** What [toText] wrote, each line that does not read kept unread; none and "Wins" chosen for no text. */
internal fun keptTableOrders(text: String?): KeptTableOrders {
    val lines = text?.lines().orEmpty()
    val read = lines.drop(1).map { it to readOrNull { readTableOrder(it) } }
    val custom = read.mapNotNull { it.second }.distinctBy { it.label }
    return KeptTableOrders(custom.firstOrNull { it.label == lines.firstOrNull() } ?: TableOrder.WINS, custom, read.filter { it.second == null }.map { it.first })
}

// The words of the table order choice and its editor, here so both UIs use the same ones.

const val TABLE_ORDER_NAME = "Table order"
const val NEW_TABLE_ORDER = "New table order"
const val EDIT_TABLE_ORDER = "Edit table order"
const val THEN_BY_NAME = "Then by"
const val TABLE_ORDER_NAME_FIELD = "The table order's name"
const val CANCEL_TABLE_ORDER = "Close the table order editor without saving"
const val SAVE_TABLE_ORDER = "Save the table order"
const val KEEP_TABLE_ORDER = "Keep the table order"
const val DELETE_TABLE_ORDER = "Delete the table order"

/** "Create a table order from Wins", as a screen reader names New table order. */
fun TableOrder.newDescription(): String = "Create a table order from $label"

/** "Edit the table order Club", as a screen reader names Edit. */
fun TableOrder.editDescription(): String = "Edit the table order $label"

/** "Delete the table order Club", as a screen reader names the editor's Delete. */
fun TableOrder.deleteDescription(): String = "$DELETE_TABLE_ORDER $label"

/** The editor's row of [this] outcome's table points: "A win gives". */
val TableOutcome.rowName: String get() = "A $word gives"

/** The step of [this] outcome's table points, as a screen reader names it: "Raise the table points of a win by 1". */
fun TableOutcome.stepName(up: Boolean): String = "${if (up) "Raise" else "Lower"} the table points of a $word by 1"

/** A count of table points: "1 table point" or "3 table points". */
fun tablePointsText(points: Int): String = if (points == 1) "1 table point" else "$points table points"

/** The [index]th "Then by" choice of [key], from 0, as a screen reader names it: "Then by 1, Difference". */
fun thenByDescription(index: Int, key: TableKey): String = "$THEN_BY_NAME ${index + 1}, ${key.label}"
