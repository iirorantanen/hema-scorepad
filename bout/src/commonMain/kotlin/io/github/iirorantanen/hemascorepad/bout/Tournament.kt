package io.github.iirorantanen.hemascorepad.bout

const val MOST_POOLS = 4

/** A fencer's row in the ranking: the letter of their [pool], A for Pool A, and their [row] of its pool table. */
data class RankingRow(val pool: Char, val row: PoolRow)

/** A fencer's row in the [Tournament.placings]: their [place], from 1, which two can share, and their [name]. */
data class Placing(val place: Int, val name: String) {
    /** The row as it shows: "1. Anna". */
    val text: String get() = placingText(place, name)

    /** The row as a screen reader reads it: "Place 1, Anna". */
    val said: String get() = "Place $place, $name"
}

/** The letters of the pools of a tournament: A for Pool A, up to that of the last of [MOST_POOLS]. */
internal val poolLetters = 'A' until 'A' + MOST_POOLS

/**
 * Two to four pools run together: the fencers are dealt into the [pools] at the start and ranked across them in the
 * [ranking]. Every bout of every pool is fenced under the settings of its start. A pool can be handed to another
 * scoreboard as a shared pool ([Pool.handedOver]).
 */
data class Tournament internal constructor(
    /** Pool A, Pool B, and so on. */
    val pools: List<Pool>,
    /** As entered, for the last step of the ranking's order. */
    internal val names: List<String>,
    /** The elimination, once started. */
    val elimination: Elimination? = null,
    /**
     * Made at Start tournament and handed over with each pool, so a pool handed back finds its tournament. Null for a
     * tournament kept by a build before the mark, until a pool of it is first handed over.
     */
    internal val mark: String? = null,
    /** The role at this scoreboard, or null for a tournament stored without one, as v1.9 stored it. */
    internal val role: Role? = null,
    /**
     * By its index, each pool [Pool.handedOver] that came back from a joined scoreboard over the link (ADR 0052), as it last
     * came, with its own names. The Scoreboard sets it. Not written out, so after a launch none has.
     */
    internal val cameBack: Map<Int, Pool> = emptyMap(),
) {
    /**
     * "Pool B is with another scoreboard", naming the first pool [Pool.handedOver] that has not come back over the link, or
     * null while there is none. The elimination does not start while there is one. A pool that came back holds it up only
     * while one of its bouts that count is not recorded ([poolsRecorded]).
     */
    val handedOverText: String?
        get() = pools.indices.firstOrNull { pools[it].handedOver && it !in cameBack }?.let(::handedOverText)

    /** "Pool B is with another scoreboard" for each pool [Pool.handedOver], in pool order. */
    internal val handedOverTexts: List<String>
        get() = pools.indices.filter { pools[it].handedOver }.map(::handedOverText)

    private fun handedOverText(index: Int) = "Pool ${'A' + index} is with another scoreboard"

    /**
     * "The names stay as they are: Anna is also in Pool A", while a name of the [index]th pool as it last came back over the
     * link is alike to one in another pool, so that the pool keeps its names here. Otherwise null.
     */
    fun namesStayText(index: Int): String? = cameBack[index]?.let { back -> handedBack(index, back).takeIf { it.namesStay }?.namesLine }

    /** The table order of every pool, the copy taken at Start tournament (ADR 0032). */
    val tableOrder: TableOrder get() = pools[0].tableOrder

    /**
     * A row per fencer, from the recorded scores each pool table counts, ordered by the [tableOrder] with each count per
     * bout fenced, as pools can differ in size by one: table points, then each of its keys, then the order the names were
     * entered. Under Wins that is bouts won, then points scored minus received, then points scored. A fencer with no bout
     * fenced counts 0 on each. "Head to head" counts a fencer's wins against the others still level per bout fenced against
     * them, 0 with none (ADR 0037). The rows whose bouts are not counted go last, as in the pool table.
     */
    val ranking: List<RankingRow>
        get() = tableOrder.sorted(
            pools.indices.flatMap { index -> pools[index].table.map { RankingRow('A' + index, it) } }.sortedBy { names.indexOf(it.row.name) },
            RankingRow::row,
            { perBout(it, fenced) },
        ) { ranked, level -> pools[ranked.pool - 'A'].headToHead(ranked.row.name, level.map { it.row.name }).let { (won, fenced) -> perBout(won, fenced) } }

    /** Whether every pool bout that [Pool.counts] has a recorded score, so the elimination can start. */
    val poolsRecorded: Boolean get() = pools.all { pool -> pool.order.indices.all { it in pool.scores || !pool.counts(it) } }

    /** The counts of [ELIMINATION_SIZES] no larger than the fencers not withdrawn. */
    val goingOnChoices: List<Int> get() = ranking.count { !it.row.withdrawn }.let { fencers -> ELIMINATION_SIZES.filter { it <= fencers } }

    /** Whether the elimination of the top [count] can start: none has, every pool bout is recorded, no pool is with another scoreboard but one that came back over the link, and [count] is offered. */
    internal fun canStartElimination(count: Int) = elimination == null && poolsRecorded && handedOverText == null && count in goingOnChoices

    /** The elimination of the top [count] of the ranking, leaving out withdrawn fencers, seeded in its order, a [double] one where asked, or a single one with or without a [bronzeMatch], under [settings]. */
    internal fun eliminationOf(count: Int, double: Boolean, bronzeMatch: Boolean, settings: Settings) =
        eliminationOf(ranking.filterNot { it.row.withdrawn }.map { it.row.name }.take(count), double, bronzeMatch, settings)

    /** The elimination of [seeds] under the pools' settings with the bout length and the point cap of [settings], carrying each fencer's count across the bouts of their pool. */
    internal fun eliminationOf(seeds: List<String>, double: Boolean, bronzeMatch: Boolean, settings: Settings) = Elimination(
        seeds,
        pools[0].settings.withBoutLengthAndPointCapOf(settings),
        pools.flatMap { it.table }.associate { it.name to it.warnings },
        double = double,
        bronzeMatch = bronzeMatch && !double,
    )

    /**
     * Every fencer of the tournament, once the final is decided: those of the elimination by the round each reached
     * (single: the final's winner and loser, the bronze match's winner and loser, then the fencers out in each earlier
     * round; without a bronze match the semifinals' losers, both third, in its place; double: the final's winner and loser, then the fencers out in each second-chance round), the latest round
     * first and each in seed order, then the fencers who did not go on, withdrawn fencers among them, in the order of the
     * ranking. Otherwise null.
     */
    val placings: List<Placing>?
        get() = elimination?.byRoundReached?.let { placed ->
            val sharedThird = !elimination.double && !elimination.bronzeMatch
            (placed + ranking.map { it.row.name }.filterNot(placed::contains)).mapIndexed { index, name ->
                Placing(if (index == 3 && sharedThird) 3 else index + 1, name)
            }
        }

    internal companion object {
        /**
         * [names] dealt into [count] pools in snake order of entry: for two pools 1 A, 2 B, 3 B, 4 A, 5 A, 6 B. Pool sizes
         * then differ by at most one, and each pool keeps its fencers in the order dealt. Each pool takes the one copy of
         * the [settings] and of the [tableOrder].
         */
        fun dealt(names: List<String>, count: Int, settings: Settings, tableOrder: TableOrder = TableOrder.WINS) = Tournament(
            List(count) { pool ->
                val dealt = names.filterIndexed { index, _ -> index % count == if (index / count % 2 == 0) pool else count - 1 - pool }
                Pool(dealt, settings, tableOrder = tableOrder)
            },
            names,
        )
    }
}

// "tournament" on the first line, with a space and the tournament's mark after it where it has one (ADR 0025), so a release that reads only a pool reads no pool, then a line "name <name>" per
// fencer in the order entered, then per pool a line "pool" and its pool text. Once the elimination has started, a line
// "elimination", the place of its bout on the scoreboard or "-", for a double elimination a line "format double", which
// an elimination stored without it, single, does not have, for a single one without a bronze match a line "format single
// no-bronze" in its place (ADR 0058), for one whose bout length, point cap or a switch of them is not
// the tournament's a line "settings" with the four, as the settings begin (ADR 0054), then a line "seed <name>" per seed from seed 1, and a line
// "score <place> <red> <blue>" per recorded score, with " red" or " blue" for a bout lost by that fencer at a warning
// limit, and last, for a bout with [Elimination.warnings], "warnings:<red>,<blue>", as a pool bout's (ADR 0022, ADR 0023).
// No line of a pool text is "pool" or "elimination". Last, for a tournament with a role, a line "role <its word>", once for
// all its pools (ADR 0048).

private const val TOURNAMENT_WORD = "tournament"
private const val POOL_WORD = "pool"
private const val ELIMINATION_WORD = "elimination"
private const val DOUBLE_LINE = "format double"
private const val WITHOUT_BRONZE_MATCH_LINE = "format single no-bronze"
private const val ELIMINATION_SETTINGS_WORD = "settings"

internal fun Tournament.toText(): String = (
    listOf(TOURNAMENT_WORD + mark?.let { " $it" }.orEmpty()) + names.map { "name $it" } +
        pools.flatMap { listOf(POOL_WORD, it.toText()) } +
        elimination?.let { elimination ->
            val own = elimination.settings.boutLengthAndPointCapWords().takeIf { it != pools[0].settings.boutLengthAndPointCapWords() }
            val format = if (elimination.double) DOUBLE_LINE else WITHOUT_BRONZE_MATCH_LINE.takeUnless { elimination.bronzeMatch }
            listOfNotNull(ELIMINATION_WORD, "${elimination.onScoreboard ?: "-"}", format, own?.let { "$ELIMINATION_SETTINGS_WORD $it" }) +
                elimination.seeds.map { "seed $it" } +
                elimination.scores.map { (place, score) -> scoreLine(place, score, elimination.lostBy[place]?.lostWord, elimination.warnings[place]) }
        }.orEmpty() +
        listOfNotNull(role?.line)
    ).joinToString("\n")

/** The tournament [toText] wrote, or null for no tournament: for no text, a pool's text, or text that is not such a tournament, as one a later release saved may not be. */
internal fun tournamentFromText(text: String?): Tournament? = if (text == null || !text.startsWith("$TOURNAMENT_WORD\n") && !text.startsWith("$TOURNAMENT_WORD ")) {
    null
} else {
    readOrNull {
        // Taken off first: it follows the last pool's text, or the elimination's.
        val roleLine = text.lines().last().takeIf { it.startsWith("$ROLE_WORD ") }
        val (head, eliminationText) = text.removeSuffix("\n$roleLine").split("\n$ELIMINATION_WORD\n").also { require(it.size <= 2) }.let { it[0] to it.getOrNull(1) }
        val parts = head.split("\n$POOL_WORD\n")
        val headLines = parts[0].lines()
        // The builds before the mark wrote the word alone.
        val mark = headLines[0].split(' ').also { require(it.size <= 2 && it.last().isNotEmpty()) }.getOrNull(1)
        val names = headLines.drop(1).map { line -> line.removePrefix("name ").also { require(line.startsWith("name ")) } }
        val pools = parts.drop(1).map { requireNotNull(poolFromText(it)) }
        require(pools.size in 2..MOST_POOLS && poolNamesProblem(names, pools.size) == null && names.all { cleanedName(it) == it })
        // As Start tournament dealt them, under the one copy of the settings and of the table order.
        val settings = pools[0].settings
        require(pools.map { it.names to it.settings } == Tournament.dealt(names, pools.size, settings).pools.map { it.names to settings })
        require(pools.all { it.tableOrder == pools[0].tableOrder })
        Tournament(pools, names, mark = mark, role = roleLine?.let(::readRole)).let { tournament -> tournament.copy(elimination = eliminationText?.let { tournament.eliminationFromText(it) }) }
    }
}

// Throws for text that is not an elimination of the tournament's names.
private fun Tournament.eliminationFromText(text: String): Elimination {
    val lines = text.lines()
    val format = lines.getOrNull(1).takeIf { it == DOUBLE_LINE || it == WITHOUT_BRONZE_MATCH_LINE }
    val afterFormat = lines.drop(if (format != null) 2 else 1)
    val settingsLines = afterFormat.takeWhile { it.startsWith("$ELIMINATION_SETTINGS_WORD ") }.also { require(it.size <= 1) }
    // Four words alone, which readSettings reads as those of v1.2.
    val own = settingsLines.map { line -> readSettings(line.removePrefix("$ELIMINATION_SETTINGS_WORD ").also { require(it.split(' ').size == 4) }) }
    val settings = own.firstOrNull() ?: pools[0].settings
    val (seedLines, scoreLines) = afterFormat.drop(own.size).partition { it.startsWith("seed ") }
    val seeds = seedLines.map { it.removePrefix("seed ") }
    require(seeds.size in ELIMINATION_SIZES && seeds.distinct() == seeds && names.containsAll(seeds))
    val recorded = scoreLines.map { readScoreLine(it, lostWords.keys).also { line -> require(line.doubles == null) } }.associateBy { it.place }
    return eliminationOf(seeds, double = format == DOUBLE_LINE, bronzeMatch = format != WITHOUT_BRONZE_MATCH_LINE, settings).copy(
        scores = recorded.mapValues { it.value.score },
        onScoreboard = lines[0].takeIf { it != "-" }?.toInt(),
        lostBy = recorded.mapNotNull { (place, line) -> lostWords[line.end]?.let { place to it } }.toMap(),
        warnings = recorded.mapNotNull { (place, line) -> line.warnings?.let { place to it } }.toMap(),
    ).also { elimination ->
        require((elimination.scores.keys + listOfNotNull(elimination.onScoreboard)).all { it in elimination.places })
        // Recorded only with its two fencers known and a winner: lost by one fencer, or a higher score.
        require(
            elimination.scores.all { (place, score) ->
                elimination.bout(place) != null && (place in elimination.lostBy || score.getValue(Fencer.RED) != score.getValue(Fencer.BLUE))
            },
        )
    }
}
