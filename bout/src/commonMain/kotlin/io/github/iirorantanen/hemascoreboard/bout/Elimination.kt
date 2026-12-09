package io.github.iirorantanen.hemascoreboard.bout

/** The counts of fencers who can go on to the elimination. */
val ELIMINATION_SIZES = listOf(4, 8, 16)

/** The first round of each size by seed, the usual bracket: the winners of neighbouring bouts meet in the next round. */
private val firstRounds = mapOf(
    4 to "1-4 2-3",
    8 to "1-8 4-5 3-6 2-7",
    16 to "1-16 8-9 5-12 4-13 3-14 6-11 7-10 2-15",
)

/** A round of the elimination, by its [heading], and the places of its bouts. */
data class Round(val heading: String, val places: IntRange)

/**
 * The bouts after a tournament's pools: the [seeds] fence in rounds, the winner of each bout going on, up to the final,
 * with a bronze match between the semifinals' losers. A bout's place counts from the first round's first bout, round by
 * round, then the bronze match, then the final.
 */
data class Elimination internal constructor(
    /** Seed 1 first: the top of the ranking. */
    val seeds: List<String>,
    /** The ruleset of the tournament's start. */
    internal val ruleset: Ruleset,
    /** Each fencer's count across the bouts of their pool, by name, 0 where the ruleset has the warning limit across bouts off. Worked out from the pools. */
    internal val poolWarnings: Map<String, Int>,
    /** The recorded score of each bout, by its place. */
    val scores: Map<Int, Map<Fencer, Int>> = emptyMap(),
    /** The place of the bout on the scoreboard, or null when the scoreboard holds none of the elimination's. */
    val onScoreboard: Int? = null,
    /** The places of the bouts recorded after one fencer reached a warning limit, with that fencer: each is lost by them and won by the other. */
    val lostBy: Map<Int, Fencer> = emptyMap(),
    /** Each fencer's warnings in each recorded bout fenced with warnings on, by its place, where the ruleset has the warning limit across bouts on. */
    val warnings: Map<Int, Map<Fencer, Int>> = emptyMap(),
    /** The warnings standing in the point log of the bout [onScoreboard], by name, which the Scoreboard sets. Not written out. */
    internal val scoreboardWarnings: Map<String, Int> = emptyMap(),
) {
    private val bronze = seeds.size - 2
    private val final = seeds.size - 1

    // The rounds up to the semifinals, each half the one before, and where each starts.
    private val sizes = generateSequence(seeds.size / 2) { it / 2 }.takeWhile { it >= 2 }.toList()
    private val starts = sizes.runningFold(0, Int::plus)

    /** The rounds the count of seeds has, in order: "Last 16", "Quarterfinals", "Semifinals", "Bronze match", "Final". */
    val rounds: List<Round> = sizes.mapIndexed { index, size ->
        Round(mapOf(8 to "Last 16", 4 to "Quarterfinals", 2 to "Semifinals").getValue(size), starts[index] until starts[index + 1])
    } + Round("Bronze match", bronze..bronze) + Round("Final", final..final)

    /** The place of the first of the two bouts whose winners meet at [place], or whose losers do in the bronze match. */
    private fun feeder(place: Int): Int = if (place >= bronze) {
        starts[starts.size - 2]
    } else {
        val round = starts.indexOfLast { it <= place }
        starts[round - 1] + 2 * (place - starts[round])
    }

    /**
     * The fencers of the bout at [place] on Red and Blue, the higher seed on Red, each null while not yet known. While one
     * is not yet known, the other is on the side of the bout it comes from, the first on Red.
     */
    fun entrants(place: Int): Map<Fencer, String?> {
        val two = when {
            place < seeds.size / 2 -> firstRounds.getValue(seeds.size).split(' ')[place].split('-').map { seeds[it.toInt() - 1] }
            place == bronze -> feeder(place).let { listOf(loser(it), loser(it + 1)) }
            else -> feeder(place).let { listOf(winner(it), winner(it + 1)) }
        }
        val ordered = if (null in two) two else two.sortedBy(seeds::indexOf)
        return mapOf(Fencer.RED to ordered[0], Fencer.BLUE to ordered[1])
    }

    /** The heading of the round of the bout at [place], as [rounds] gives it. */
    internal fun heading(place: Int): String = rounds.flatMap { round -> round.places.map { round.heading } }[place]

    /** The bout at [place] by its fencers on Red and Blue, or null while either is not yet known. */
    fun bout(place: Int): Map<Fencer, String>? = entrants(place).takeIf { null !in it.values }?.mapValues { it.value!! }

    // A recorded score has a winner, as Record score needs one: the fencer not [lostBy], or else the higher score. Its
    // bout's two fencers are known.
    private fun side(place: Int, won: Boolean): String? = scores[place]?.let { score ->
        val redWon = lostBy[place]?.let { it == Fencer.BLUE } ?: (score.getValue(Fencer.RED) > score.getValue(Fencer.BLUE))
        bout(place)!!.getValue(if (redWon == won) Fencer.RED else Fencer.BLUE)
    }

    /** Who won the bout at [place], or null while it has no recorded score. */
    fun winner(place: Int): String? = side(place, won = true)

    /** Who lost the bout at [place], or null while it has no recorded score. */
    fun loser(place: Int): String? = side(place, won = false)

    /** The places of the bouts the fencers of the bout at [place] go on to. */
    private fun next(place: Int): List<Int> = when {
        place >= bronze -> emptyList()
        place >= starts[starts.size - 2] -> listOf(bronze, final)
        else -> starts.indexOfLast { it <= place }.let { round -> listOf(starts[round + 1] + (place - starts[round]) / 2) }
    }

    /** Whether the bout at [place] opens and records: its two fencers are known and the bouts they go on to have no recorded score. */
    fun opens(place: Int): Boolean = bout(place) != null && next(place).none { it in scores }

    /**
     * The seeds by the round each reached: the final's winner and loser, the bronze match's, then the losers of each round
     * before the semifinals, the latest round first and each in seed order, once the final and the bronze match have a
     * recorded score; otherwise null. Every earlier bout then has one too.
     */
    internal val byRoundReached: List<String>?
        get() = if (final in scores && bronze in scores) {
            listOfNotNull(winner(final), loser(final), winner(bronze), loser(bronze)) +
                rounds.dropLast(3).reversed().flatMap { round -> round.places.mapNotNull(::loser).sortedBy(seeds::indexOf) }
        } else {
            null
        }

    // [name]'s count from their pool and the warnings stored with their recorded bouts up to the one at [through], other
    // than the one at [except]. A fencer's bouts come in the order of their places.
    // A recorded bout's two fencers are known.
    private fun storedWarnings(name: String, except: Int?, through: Int = final): Int = poolWarnings.getValue(name) +
        warnings.filterKeys { it != except && it <= through }.entries.sumOf { (place, counts) ->
            bout(place)!!.entries.firstOrNull { it.value == name }?.let { counts.getValue(it.key) } ?: 0
        }

    /**
     * Each fencer of the bout at [place], whose two fencers are known, with their count across bouts apart from that bout,
     * where the ruleset has the warning limit across bouts on; else none.
     */
    internal fun otherBoutsWarnings(place: Int): Map<Fencer, Int> =
        if (ruleset.warningLimitAcrossBoutsOn) bout(place)!!.mapValues { storedWarnings(it.value, except = place) } else emptyMap()

    /**
     * [name]'s count across bouts so far, shown with their name in the bout at [place] while it has no recorded score,
     * under a ruleset with the warning limit across bouts on; else 0. A bout on the scoreboard counts the [scoreboardWarnings]
     * in place of its own stored ones.
     */
    internal fun shownCount(name: String, place: Int): Int =
        if (place in scores || !ruleset.warningLimitAcrossBoutsOn) 0 else storedWarnings(name, except = onScoreboard) + (scoreboardWarnings[name] ?: 0)

    /** Whether the bout at [place], lost by [name], was lost at the warning limit across bouts: their count through it reached it. */
    internal fun lostAcrossBouts(place: Int, name: String): Boolean =
        ruleset.warningLimitAcrossBoutsOn && storedWarnings(name, except = null, through = place) >= ruleset.warningLimitAcrossBouts
}

/** The label of the choice of the count going on. */
const val GOING_ON_LABEL = "Fencers going on"

/** The heading over [Tournament.placings]. */
const val PLACINGS_HEADING = "Placings"

/** Why the elimination cannot start yet: "The elimination starts once every pool bout is recorded.", or null once [Tournament.poolsRecorded]. */
fun Tournament.waitText(): String? = "The elimination starts once every pool bout is recorded.".takeUnless { poolsRecorded }

/** The line under Record score while [Scoreboard.needsWinner], or null. */
fun Scoreboard.needsWinnerText(): String? = "An elimination bout needs a winner".takeIf { needsWinner }

/** The row of [Tournament.placings] at [place], from 1: "1. Anna". */
fun placingText(place: Int, name: String): String = "$place. $name"

/**
 * [name] with their seed: "Anna (1)", or "–" for a fencer not yet known; in the bout at [place] without a recorded score,
 * with their count across bouts above 0 after it, "Anna (1), 2 warnings".
 */
fun Elimination.seededText(name: String?, place: Int): String = if (name == null) {
    "–"
} else {
    "$name (${seeds.indexOf(name) + 1})" + shownCount(name, place).takeIf { it > 0 }?.let { ", ${warningCountText(it)}" }.orEmpty()
}

/** The counts [seededText] shows in the bout at [place], for a screen reader after the bout's [pairText]: ", Anna, 2 warnings", or "" for none. */
fun Elimination.warningsText(place: Int): String =
    entrants(place).values.filterNotNull().joinToString("") { name -> shownCount(name, place).takeIf { it > 0 }?.let { ", $name, ${warningCountText(it)}" }.orEmpty() }

/** The bout at [place], as its accessible names give it: "Anna against Bertil", or "Semifinals, not yet decided" while a fencer is not yet known. */
fun Elimination.pairText(place: Int): String {
    val bout = bout(place)
    return if (bout == null) "${heading(place)}, not yet decided" else "${bout.getValue(Fencer.RED)} against ${bout.getValue(Fencer.BLUE)}"
}

/**
 * The recorded score of the bout at [place]: "4–2", and for a bout [Elimination.lostBy] one fencer "4–2, lost by Anna", or
 * "4–2, Anna disqualified" where the warning limit disqualifies or the bout was lost at the warning limit across bouts;
 * null when none is recorded.
 */
fun Elimination.recordedText(place: Int): String? = scores[place]?.let { score ->
    Fencer.entries.joinToString("–") { scoreText(score.getValue(it)) } + lostBy[place]?.let { fencer ->
        val name = bout(place)!!.getValue(fencer)
        if (ruleset.warningLimitDisqualifies || lostAcrossBouts(place, name)) ", $name disqualified" else ", lost by $name"
    }.orEmpty()
}
