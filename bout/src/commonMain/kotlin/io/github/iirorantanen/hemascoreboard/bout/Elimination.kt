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
    /** The recorded score of each bout, by its place. */
    val scores: Map<Int, Map<Fencer, Int>> = emptyMap(),
    /** The place of the bout on the scoreboard, or null when the scoreboard holds none of the elimination's. */
    val onScoreboard: Int? = null,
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

    /** The bout at [place] by its fencers on Red and Blue, or null while either is not yet known. */
    fun bout(place: Int): Map<Fencer, String>? = entrants(place).takeIf { null !in it.values }?.mapValues { it.value!! }

    // A recorded score is never equal, as Record score needs a winner, and its bout's two fencers are known.
    private fun side(place: Int, won: Boolean): String? = scores[place]?.let { score ->
        val redWon = score.getValue(Fencer.RED) > score.getValue(Fencer.BLUE)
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

    /** The final's winner and loser, then the bronze match's, once both have a recorded score; otherwise null. */
    internal val podium: List<String>?
        get() = if (final in scores && bronze in scores) listOfNotNull(winner(final), loser(final), winner(bronze), loser(bronze)) else null
}

/** [name] with their seed: "Anna (1)", or "–" for a fencer not yet known. */
fun Elimination.seededText(name: String?): String = if (name == null) "–" else "$name (${seeds.indexOf(name) + 1})"

/** The bout at [place], as its accessible names give it: "Anna against Bertil", or "Semifinals, not yet decided" while a fencer is not yet known. */
fun Elimination.pairText(place: Int): String {
    val bout = bout(place)
    // The heading of each place's round, by place.
    val heading = rounds.flatMap { round -> round.places.map { round.heading } }[place]
    return if (bout == null) "$heading, not yet decided" else "${bout.getValue(Fencer.RED)} against ${bout.getValue(Fencer.BLUE)}"
}

/** The recorded score of the bout at [place]: "4–2", or null when none is recorded. */
fun Elimination.recordedText(place: Int): String? = scores[place]?.let { score -> Fencer.entries.joinToString("–") { "${score.getValue(it)}" } }
