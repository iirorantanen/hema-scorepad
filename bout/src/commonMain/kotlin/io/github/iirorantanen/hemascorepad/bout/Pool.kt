package io.github.iirorantanen.hemascorepad.bout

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
 * Why a pool, or a tournament of more than one [pools], cannot start with [names] as entered, or null when it can: 3 to
 * 8 names per pool, each kept as a fencer's name is, none empty and no two alike, whatever their case.
 */
fun poolNamesProblem(names: List<String>, pools: Int = 1): String? {
    val kept = names.map { cleanedName(it) }
    val forPools = if (pools > 1) " for $pools pools" else ""
    return when {
        names.size < FEWEST_IN_POOL * pools -> "Enter at least ${FEWEST_IN_POOL * pools} names$forPools"
        names.size > MOST_IN_POOL * pools -> "At most ${MOST_IN_POOL * pools} names$forPools"
        null in kept -> "Fill in every name"
        kept.map { it!!.lowercase() }.distinct().size < kept.size -> "Two names are alike"
        else -> null
    }
}

/**
 * Why the [index]th of the open [pools] cannot take [names] in place of its own, by place, or null when it can: as
 * [poolNamesProblem] finds across every name of the pools, so a fencer's own name can change its case.
 */
fun renameProblem(pools: List<Pool>, index: Int, names: List<String>): String? =
    poolNamesProblem(pools.mapIndexed { at, pool -> if (at == index) names else pool.names }.flatten(), pools.size)

/**
 * A fencer's line in the pool table: bouts won, tied and lost, and points scored and received; whether the fencer is
 * [withdrawn], and whether their bouts are [counted], which they are not for a withdrawn fencer with a bout not recorded;
 * and under a ruleset with the warning limit across bouts on, the fencer's count of [warnings] across bouts, else 0;
 * and where the pool [Pool.countsDoubles], the [doubles] of the fencer's bouts counted, else 0.
 */
data class PoolRow(
    val name: String,
    val won: Int,
    val tied: Int,
    val lost: Int,
    val scored: Int,
    val received: Int,
    val withdrawn: Boolean = false,
    val counted: Boolean = true,
    val warnings: Int = 0,
    val doubles: Int = 0,
) {
    /** The bouts fenced, a bout lost by both among them, as it counts in [lost]. */
    val fenced: Int get() = won + tied + lost
}

/**
 * A group of 3 to 8 fencers in which each fences each of the others once, one bout at a time on this device. Its
 * [settings] are the copy taken at its start: every bout of the pool is fenced under their ruleset, bout length, point
 * cap and doubles switch. Its [tableOrder] is the copy taken at its start too.
 */
data class Pool internal constructor(
    /** As entered, each kept as a fencer's name is. */
    val names: List<String>,
    internal val settings: Settings,
    /** The recorded score of each bout, by its place in the [order]. */
    val scores: Map<Int, Map<Fencer, Int>> = emptyMap(),
    /** The places in the [order] of the bouts recorded after they ended at the double limit: each is lost by both fencers. */
    val lostByBoth: Set<Int> = emptySet(),
    /**
     * The places in the [order] of the bouts recorded after one fencer reached the warning limit, with that fencer: each is
     * lost by them and won by the other.
     */
    val lostBy: Map<Int, Fencer> = emptyMap(),
    /** The place in the [order] of the bout on the scoreboard, or null when the scoreboard holds none of the pool's. */
    val onScoreboard: Int? = null,
    /** The fencers the referee withdrew from the pool. */
    val withdrawn: Set<String> = emptySet(),
    /**
     * Each fencer's warnings in each recorded bout fenced with warnings on, by its place in the [order], where the ruleset
     * has the warning limit across bouts on.
     */
    val warnings: Map<Int, Map<Fencer, Int>> = emptyMap(),
    /** The warnings standing in the point log of the bout [onScoreboard], by name, which the Scoreboard sets. Not written out. */
    internal val scoreboardWarnings: Map<String, Int> = emptyMap(),
    /** Whether the pool, one of a tournament's, is with another scoreboard: handed over and not taken back. */
    val handedOver: Boolean = false,
    /** For a shared pool added on this scoreboard: its letter, the tournament's mark and the referee's own settings from before. */
    internal val shared: SharedFrom? = null,
    /** How the [table] is ordered: the same in every pool of a tournament. */
    val tableOrder: TableOrder = TableOrder.WINS,
    /** The doubles of each recorded bout, by its place in the [order], where the pool [countsDoubles]: one count per bout. */
    val doubles: Map<Int, Int> = emptyMap(),
    /** The role at this scoreboard, or null for a pool stored without one, as v1.9 stored it, and for a pool of a tournament, which has its own ([Tournament.role]). */
    internal val role: Role? = null,
) {
    /**
     * Whether the [table] counts each fencer's doubles: under a table order with "Fewest doubles" among its keys, in a pool
     * started with the doubles switch on and simple mode off.
     */
    val countsDoubles: Boolean get() = TableKey.FEWEST_DOUBLES in tableOrder.thenBy && settings.inEffect.doublesOn

    /** The letter of a shared pool added on this scoreboard, B for Pool B, or null for any other pool. */
    val letter: Char? get() = shared?.letter

    /** Each bout of the pool, the fencers' names on Red and Blue. */
    val order: List<Map<Fencer, String>> = boutOrders.getValue(names.size).split(' ').map { pair ->
        val (red, blue) = pair.split('-').map { names[it.toInt() - 1] }
        mapOf(Fencer.RED to red, Fencer.BLUE to blue)
    }

    /** The pool with [names] in place of its own, by place, its withdrawals following them. */
    internal fun renamed(names: List<String>): Pool = copy(names = names, withdrawn = withdrawn.map { names[this.names.indexOf(it)] }.toSet())

    /** Whether a fencer can be withdrawn: while more than two are still in, so the pool keeps a bout to fence. */
    internal val canWithdraw: Boolean get() = names.size - withdrawn.size > 2

    /** Whether every bout of [name]'s has a recorded score. */
    internal fun allRecorded(name: String): Boolean = order.indices.all { name !in order[it].values || it in scores }

    /**
     * Whether the bout at [place] counts in the pool table and opens: unless a fencer of it is withdrawn with a bout not
     * recorded, as the maintainer ruled on #158. Worked out from the recorded scores each time.
     */
    fun counts(place: Int): Boolean = order[place].values.all { it !in withdrawn || allRecorded(it) }

    // [name]'s side in the bout at [place], or null where they do not fence it.
    private fun sideOf(name: String, place: Int): Fencer? = Fencer.entries.firstOrNull { order[place][it] == name }

    // [name]'s warnings stored with the recorded bouts that count, other than the one at [except].
    private fun storedWarnings(name: String, except: Int?): Int =
        warnings.filterKeys { it != except && counts(it) }.entries.sumOf { (place, counts) -> sideOf(name, place)?.let(counts::getValue) ?: 0 }

    /**
     * Each fencer of the bout at [place]'s warnings stored with the pool's other recorded bouts that count, where the
     * ruleset has the warning limit across bouts on; else none.
     */
    internal fun otherBoutsWarnings(place: Int): Map<Fencer, Int> =
        if (settings.ruleset.warningLimitAcrossBoutsOn) order[place].mapValues { storedWarnings(it.value, except = place) } else emptyMap()

    /**
     * [name]'s count across bouts: their warnings stored with the recorded bouts that count, a bout on the scoreboard
     * leaving its own out, and the [scoreboardWarnings].
     */
    private fun countAcrossBouts(name: String): Int = storedWarnings(name, except = onScoreboard) + (scoreboardWarnings[name] ?: 0)

    /**
     * Whether the bout at [place], lost by one fencer, was lost at the warning limit across bouts: under a ruleset with it
     * on, where the warning limit within the bout did not end it, or where the fencer's count across bouts has reached it.
     */
    internal fun lostAcrossBouts(place: Int): Boolean {
        val ruleset = settings.ruleset
        val name = order[place].getValue(lostBy[place] ?: return false)
        val all = storedWarnings(name, except = null)
        // The fencer's warnings in this bout, as stored with it.
        val endedInBout = ruleset.warningLimitOn && all - storedWarnings(name, except = place) >= ruleset.warningLimit
        // shortcut: the pool stores no order of recording, so a bout the warning limit ended reads as at the limit across bouts
        // once the fencer's count reaches it in any bout; store the order if both limits on with "Loses the bout" makes that matter.
        return ruleset.warningLimitAcrossBoutsOn && (!endedInBout || all >= ruleset.warningLimitAcrossBouts)
    }

    /**
     * A row per fencer, from the recorded scores that [counts] only: a bout [lostByBoth] is lost by both fencers, a bout
     * [lostBy] one fencer is lost by them and won by the other, any other is won by the higher score, and equal scores are
     * a tie. Each such score counts in points scored and received, and each such bout's [doubles] in both its fencers'.
     * Ordered by the [tableOrder]: by table points, then each of its keys, then the order the names were entered; the
     * rows whose bouts are not counted go last, in the order entered.
     */
    val table: List<PoolRow>
        get() {
            val rows = names.map { name ->
                val fenced = fenced(name)
                PoolRow(
                    name,
                    won = fenced.count { it.outcome > 0 },
                    tied = fenced.count { it.outcome == 0 },
                    lost = fenced.count { it.outcome < 0 },
                    scored = fenced.sumOf { it.scored },
                    received = fenced.sumOf { it.received },
                    withdrawn = name in withdrawn,
                    counted = name !in withdrawn || allRecorded(name),
                    warnings = if (settings.ruleset.warningLimitAcrossBoutsOn) countAcrossBouts(name) else 0,
                    doubles = if (countsDoubles) doubles.filterKeys { counts(it) && name in order[it].values }.values.sum() else 0,
                )
            }
            return tableOrder.sorted(rows, { it }, { it.toDouble() }) { row, level -> headToHead(row.name, level.map { it.name }).first.toDouble() }
        }

    // A recorded bout that counts, for one of its fencers: the [other] fencer, the scores, and the outcome, below 0 lost, 0 tied, above 0 won.
    private class Fenced(val other: String, val scored: Int, val received: Int, val outcome: Int)

    // [name]'s recorded bouts that count, as the [table] counts them.
    private fun fenced(name: String): List<Fenced> = scores.filterKeys(::counts).mapNotNull { (place, score) ->
        val fencer = sideOf(name, place) ?: return@mapNotNull null
        val opponent = Fencer.entries.first { it != fencer }
        val outcome = when {
            place in lostByBoth -> -1
            place in lostBy -> if (lostBy[place] == fencer) -1 else 1
            else -> score.getValue(fencer).compareTo(score.getValue(opponent))
        }
        Fenced(order[place].getValue(opponent), score.getValue(fencer), score.getValue(opponent), outcome.coerceIn(-1, 1))
    }

    /** [name]'s head-to-head wins and bouts fenced against [level]: their recorded bouts that count against one of them, and those won. */
    internal fun headToHead(name: String, level: List<String>): Pair<Int, Int> =
        fenced(name).filter { it.other in level }.let { bouts -> bouts.count { it.outcome > 0 } to bouts.size }
}

// The settings of the pool's start on the first line, then the place of the bout on the scoreboard or "-", a line
// "name <name>" per fencer in the order entered, and a line "score <place> <red> <blue>" per recorded score, with
// " lost" at its end for a bout lost by both, or " red" or " blue" for a bout lost by that fencer at the warning limit, so
// a pool with none reads in a release that does not know the words (ADR 0022), and last, for a bout with [Pool.warnings],
// "warnings:<red>,<blue>", in a result's form (ADR 0017, ADR 0023), and after it, for a bout with [Pool.doubles],
// "doubles:<n>" (ADR 0033); then a line "withdrawn <name>" per fencer withdrawn, in
// the order entered, so a pool with none is stored as before. Last, a line "handed over" for a pool of a tournament with
// another scoreboard, and for a shared pool added here a line "shared <letter> <mark> <the referee's own settings>", so a
// pool with neither is stored as before (ADR 0025). Last, for a pool under a custom table order, a line "order <its words>",
// so a pool under Wins is stored as before (ADR 0030). Last, for a pool with a role, a line "role <its word>", which a pool
// of a tournament never has (ADR 0048).

private const val LOST_WORD = "lost"
private const val WITHDRAWN_WORD = "withdrawn"
private const val HANDED_OVER_LINE = "handed over"
private const val SHARED_WORD = "shared"
private const val ORDER_WORD = "order"

/** Where a shared pool added on this scoreboard came from: Pool [letter] of the tournament with the [mark]; and the referee's [own] settings from before Add, which End pool brings back. */
internal data class SharedFrom(val letter: Char, val mark: String, val own: Settings)

/** The word of a score line for a bout lost by [this] fencer at the warning limit: "red" or "blue". */
internal val Fencer.lostWord: String get() = name.lowercase()

/** The fencer each [lostWord] stands for. */
internal val lostWords = Fencer.entries.associateBy { it.lostWord }

/**
 * A score line: "score <place> <red> <blue>", then the word [end] where given, then the warnings word of [warnings] where
 * given, then "doubles:<n>" for [doubles] where given (ADR 0033).
 */
internal fun scoreLine(place: Int, score: Map<Fencer, Int>, end: String?, warnings: Map<Fencer, Int>?, doubles: Int? = null): String =
    "score $place ${score.getValue(Fencer.RED)} ${score.getValue(Fencer.BLUE)}" + end?.let { " $it" }.orEmpty() +
        warnings?.let { " ${warningsWord(it)}" }.orEmpty() + doubles?.let { " $DOUBLES_WORD$it" }.orEmpty()

private const val DOUBLES_WORD = "doubles:"

/** A recorded bout as [scoreLine] wrote it. */
internal class ScoreLine(val place: Int, val score: Map<Fencer, Int>, val end: String?, val warnings: Map<Fencer, Int>?, val doubles: Int?)

/** The score line [line], whose word after the score, if any, is one of [ends]; throws for any other line. */
internal fun readScoreLine(line: String, ends: Set<String>): ScoreLine {
    val withDoubles = line.split(' ')
    val doubles = withDoubles.last().takeIf { it.startsWith(DOUBLES_WORD) }?.let { it.removePrefix(DOUBLES_WORD).toInt() }
    require((doubles ?: 0) >= 0)
    val all = if (doubles == null) withDoubles else withDoubles.dropLast(1)
    val warnings = all.last().takeIf { it.startsWith(WARNINGS_WORD) }?.let(::warningCounts)
    require(warnings?.values.orEmpty().all { it >= 0 })
    val words = if (warnings == null) all else all.dropLast(1)
    require(words[0] == "score" && (words.size == 4 || words.size == 5 && words[4] in ends))
    return ScoreLine(words[1].toInt(), mapOf(Fencer.RED to words[2].toInt(), Fencer.BLUE to words[3].toInt()), words.getOrNull(4), warnings, doubles)
}

/** The line the questions that record a pool bout's score add under its names and scores when it has ended at the double limit. */
internal const val DOUBLE_LIMIT_NOTE = "\nLost by both: the double limit was reached."

internal fun Pool.toText(): String = (
    listOf(settings.toText(), "${onScoreboard ?: "-"}") +
        names.map { "name $it" } +
        scores.map { (place, score) ->
            scoreLine(place, score, if (place in lostByBoth) LOST_WORD else lostBy[place]?.lostWord, warnings[place], doubles[place])
        } +
        names.filter { it in withdrawn }.map { "$WITHDRAWN_WORD $it" } +
        listOfNotNull(
            HANDED_OVER_LINE.takeIf { handedOver },
            shared?.let { "$SHARED_WORD ${it.letter} ${it.mark} ${it.own.toText()}" },
            tableOrder.takeIf { it != TableOrder.WINS }?.let { "$ORDER_WORD ${it.toWords()}" },
            role?.line,
        )
    ).joinToString("\n")

/** The pool [toText] wrote, or null for no pool: for no text, an ended pool's empty text, or text that is not such a pool, as one a later release saved may not be. */
internal fun poolFromText(text: String?): Pool? = if (text.isNullOrEmpty()) {
    null
} else {
    readOrNull {
        val lines = text.lines()
        val (nameLines, otherLines) = lines.drop(2).partition { it.startsWith("name ") }
        val (withdrawnLines, afterWithdrawn) = otherLines.partition { it.startsWith("$WITHDRAWN_WORD ") }
        val (orderLines, afterOrder) = afterWithdrawn.partition { it.startsWith("$ORDER_WORD ") }
        val (sharedLines, afterShared) = afterOrder.partition { it.startsWith("$SHARED_WORD ") }
        val (roleLines, afterRole) = afterShared.partition { it.startsWith("$ROLE_WORD ") }
        val scoreLines = afterRole.filter { it != HANDED_OVER_LINE }
        val shared = sharedLines.lastOrNull()?.let { line ->
            val (_, letter, mark, own) = line.split(' ', limit = 4)
            SharedFrom(letter.single(), mark, readSettings(own))
        }
        val names = nameLines.map { it.removePrefix("name ") }
        require(poolNamesProblem(names) == null && names.all { cleanedName(it) == it })
        // By place, the last line of a place standing for its score, who lost it and its warnings alike.
        val recorded = scoreLines.map { readScoreLine(it, lostWords.keys + LOST_WORD) }.associateBy { it.place }
        Pool(
            names,
            readSettings(lines[0]),
            scores = recorded.mapValues { it.value.score },
            lostByBoth = recorded.filterValues { it.end == LOST_WORD }.keys,
            lostBy = recorded.mapNotNull { (place, line) -> lostWords[line.end]?.let { place to it } }.toMap(),
            onScoreboard = lines[1].takeIf { it != "-" }?.toInt(),
            withdrawn = withdrawnLines.map { it.removePrefix("$WITHDRAWN_WORD ") }.toSet(),
            warnings = recorded.mapNotNull { (place, line) -> line.warnings?.let { place to it } }.toMap(),
            handedOver = HANDED_OVER_LINE in afterShared,
            shared = shared,
            tableOrder = orderLines.map { readTableOrder(it.removePrefix("$ORDER_WORD ")) }.lastOrNull() ?: TableOrder.WINS,
            doubles = recorded.mapNotNull { (place, line) -> line.doubles?.let { place to it } }.toMap(),
            role = roleLines.map(::readRole).lastOrNull(),
        ).also { pool ->
            require((pool.scores.keys + listOfNotNull(pool.onScoreboard)).all { it in pool.order.indices })
            // Withdrawn while more than two were in, so at least two stay.
            require(pool.names.containsAll(pool.withdrawn) && pool.names.size - pool.withdrawn.size >= 2)
        }
    }
}

/** [changed] with these settings' ruleset, bout length, point cap, doubles switch and simple mode. */
internal fun Settings.fixed(changed: Settings) =
    changed.withBoutLengthAndPointCapOf(this).copy(ruleset = ruleset, doublesOn = doublesOn, simpleModeOn = simpleModeOn)

/** These settings with the bout length and the point cap of [other], and their switches. */
internal fun Settings.withBoutLengthAndPointCapOf(other: Settings) =
    copy(boutLength = other.boutLength, timerOn = other.timerOn, pointCap = other.pointCap, pointCapOn = other.pointCapOn)
