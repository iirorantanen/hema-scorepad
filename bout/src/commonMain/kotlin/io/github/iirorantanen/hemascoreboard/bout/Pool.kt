package io.github.iirorantanen.hemascoreboard.bout

const val FEWEST_IN_POOL = 3
const val MOST_IN_POOL = 8

/**
 * The bout order of a pool of each size, by the places of the names as entered, counted from 1, the first of a pair on
 * Red. From 5 fencers no fencer fences two bouts in a row; 4 have the fewest places where one does, two, as the maintainer
 * chose on #48. The orders of 4 to 8 are those of the usual pool sheets.
 */
private val boutOrders = mapOf(
    3 to "1-2 2-3 1-3",
    4 to "1-4 2-3 1-3 2-4 3-4 1-2",
    5 to "1-2 3-4 5-1 2-3 5-4 1-3 2-5 4-1 3-5 4-2",
    6 to "1-2 4-5 2-3 5-6 3-1 6-4 2-5 1-4 5-3 1-6 4-2 3-6 5-1 3-4 6-2",
    7 to "1-4 2-5 3-6 7-1 5-4 2-3 6-7 5-1 4-3 6-2 5-7 3-1 4-6 7-2 3-5 1-6 2-4 7-3 6-5 1-2 4-7",
    8 to "2-3 1-5 7-4 6-8 1-2 3-4 5-6 8-7 4-1 5-2 8-3 6-7 4-2 8-1 7-5 3-6 2-8 5-4 6-1 3-7 4-8 2-6 3-5 1-7 4-6 8-5 7-2 1-3",
)

/**
 * Why a pool cannot start with [names] as entered, or null when it can: 3 to 8 names, each kept as a fencer's name is,
 * none empty and no two alike, whatever their case.
 */
fun poolNamesProblem(names: List<String>): String? {
    val kept = names.map { cleanedName(it) }
    return when {
        names.size < FEWEST_IN_POOL -> "Enter at least $FEWEST_IN_POOL names"
        names.size > MOST_IN_POOL -> "At most $MOST_IN_POOL names"
        null in kept -> "Fill in every name"
        kept.map { it!!.lowercase() }.distinct().size < kept.size -> "Two names are alike"
        else -> null
    }
}

/** A fencer's line in the pool table: bouts won, tied and lost, and points scored and received. */
data class PoolRow(val name: String, val won: Int, val tied: Int, val lost: Int, val scored: Int, val received: Int)

/**
 * A group of 3 to 8 fencers in which each fences each of the others once, one bout at a time on this device. Its
 * [settings] are the copy taken at its start: every bout of the pool is fenced under their ruleset, bout length, point
 * cap and doubles switch.
 */
data class Pool internal constructor(
    /** As entered, each kept as a fencer's name is. */
    val names: List<String>,
    internal val settings: Settings,
    /** The recorded score of each bout, by its place in the [order]. */
    val scores: Map<Int, Map<Fencer, Int>> = emptyMap(),
    /** The place in the [order] of the bout on the scoreboard, or null when the scoreboard holds none of the pool's. */
    val onScoreboard: Int? = null,
) {
    /** Each bout of the pool, the fencers' names on Red and Blue. */
    val order: List<Map<Fencer, String>> = boutOrders.getValue(names.size).split(' ').map { pair ->
        val (red, blue) = pair.split('-').map { names[it.toInt() - 1] }
        mapOf(Fencer.RED to red, Fencer.BLUE to blue)
    }

    /**
     * The place in the [order] of the bout Next bout opens, or null when Next bout does not show: the first bout, other
     * than the one [onScoreboard], with no recorded score, once the bout on the scoreboard has [begun].
     */
    fun nextBout(begun: Boolean): Int? = onScoreboard?.takeIf { begun }?.let { place ->
        order.indices.firstOrNull { it != place && it !in scores }
    }

    /**
     * A row per fencer, from the recorded scores only: a bout is won by the higher score, and equal scores are a tie.
     * Ordered by wins, then points scored minus received, then points scored, then the order the names were entered.
     */
    val table: List<PoolRow>
        get() = names.map { name ->
            val fenced = scores.mapNotNull { (place, score) ->
                val bout = order[place]
                val fencer = Fencer.entries.firstOrNull { bout[it] == name } ?: return@mapNotNull null
                score.getValue(fencer) to score.getValue(Fencer.entries.first { it != fencer })
            }
            PoolRow(
                name,
                won = fenced.count { (own, other) -> own > other },
                tied = fenced.count { (own, other) -> own == other },
                lost = fenced.count { (own, other) -> own < other },
                scored = fenced.sumOf { it.first },
                received = fenced.sumOf { it.second },
            )
        }.sortedWith(compareByDescending<PoolRow> { it.won }.thenByDescending { it.scored - it.received }.thenByDescending { it.scored })
}

// The settings of the pool's start on the first line, then the place of the bout on the scoreboard or "-", a line
// "name <name>" per fencer in the order entered, and a line "score <place> <red> <blue>" per recorded score.

internal fun Pool.toText(): String = (
    listOf(settings.toText(), "${onScoreboard ?: "-"}") +
        names.map { "name $it" } +
        scores.map { (place, score) -> "score $place ${score.getValue(Fencer.RED)} ${score.getValue(Fencer.BLUE)}" }
    ).joinToString("\n")

/** The pool [toText] wrote, or null for no pool: for no text, an ended pool's empty text, or text that is not such a pool, as one a later release saved may not be. */
internal fun poolFromText(text: String?): Pool? = if (text.isNullOrEmpty()) {
    null
} else {
    readOrNull {
        val lines = text.lines()
        val (nameLines, scoreLines) = lines.drop(2).partition { it.startsWith("name ") }
        val names = nameLines.map { it.removePrefix("name ") }
        require(poolNamesProblem(names) == null && names.all { cleanedName(it) == it })
        Pool(
            names,
            readSettings(lines[0]),
            scores = scoreLines.associate { line ->
                val (word, place, red, blue) = line.split(' ').also { require(it.size == 4) }
                require(word == "score")
                place.toInt() to mapOf(Fencer.RED to red.toInt(), Fencer.BLUE to blue.toInt())
            },
            onScoreboard = lines[1].takeIf { it != "-" }?.toInt(),
        ).also { pool -> require((pool.scores.keys + listOfNotNull(pool.onScoreboard)).all { it in pool.order.indices }) }
    }
}

/** [changed] with the ruleset, the bout length, the point cap, the doubles switch and simple mode of the pool's start. */
internal fun Pool.fixed(changed: Settings) = changed.copy(
    ruleset = settings.ruleset,
    boutLength = settings.boutLength,
    timerOn = settings.timerOn,
    pointCap = settings.pointCap,
    pointCapOn = settings.pointCapOn,
    doublesOn = settings.doublesOn,
    simpleModeOn = settings.simpleModeOn,
)
