package io.github.iirorantanen.hemascorepad.bout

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

/** Where a fencer of a bout comes from: a seed, by its index, or the winner or the loser of the bout at a place. */
private sealed interface From {
    data class Seed(val index: Int) : From

    data class Bout(val place: Int, val won: Boolean) : From
}

/** A round as planned: its [heading], its bouts' fencers, Red's first, and [shown] 0 for the unbeaten rounds, 1 for the second chance and 2 for the final of a double elimination. */
private class Planned(val heading: String, val bouts: List<Pair<From, From>>, val shown: Int = 0)

private val roundHeadings = mapOf(8 to "Last 16", 4 to "Quarterfinals", 2 to "Semifinals")

private const val SECOND_CHANCE = "Second chance"

internal const val SECOND_CHANCE_FINAL = "$SECOND_CHANCE final"

/** The bronze match's heading, and the name of the switch for it under [FORMAT_LABEL]. */
const val BRONZE_MATCH = "Bronze match"

/**
 * The rounds of [seeds] fencers in the order of their places. Single: the rounds up to the semifinals, each half the one
 * before, with a [bronzeMatch] that bout, and the final. Double: each unbeaten round, then the second-chance rounds it feeds, up to the
 * unbeaten final and the second-chance final, then the final and its second bout. Every bout's fencers come from
 * earlier places.
 */
private fun planned(seeds: Int, double: Boolean, bronzeMatch: Boolean): List<Planned> {
    val rounds = mutableListOf<Planned>()
    fun add(heading: String, bouts: List<Pair<From, From>>, shown: Int = 0): List<Int> {
        val start = rounds.sumOf { it.bouts.size }
        rounds += Planned(heading, bouts, shown)
        return (start until start + bouts.size).toList()
    }
    fun won(places: List<Int>) = places.map { From.Bout(it, won = true) }
    fun lost(places: List<Int>) = places.map { From.Bout(it, won = false) }
    fun pairs(from: List<From>) = from.chunked(2) { it[0] to it[1] }
    val first = firstRounds.getValue(seeds).split(' ').map { bout -> bout.split('-').map { From.Seed(it.toInt() - 1) }.let { it[0] to it[1] } }
    var unbeaten = add(roundHeadings.getValue(seeds / 2), first)
    var secondChance = emptyList<Int>()
    while (true) {
        if (double) {
            val number = rounds.count { it.shown == 1 } + 1
            // The first round's losers meet in neighbouring pairs; each later group dropping down meets the second
            // chance's winners in reverse order, so a fencer meets one from the other half.
            secondChance = if (secondChance.isEmpty()) {
                add("$SECOND_CHANCE $number", pairs(lost(unbeaten)), shown = 1)
            } else {
                add(if (unbeaten.size == 1) SECOND_CHANCE_FINAL else "$SECOND_CHANCE $number", lost(unbeaten).zip(won(secondChance).reversed()), shown = 1)
                    .let { if (it.size > 1) add("$SECOND_CHANCE ${number + 1}", pairs(won(it)), shown = 1) else it }
            }
        }
        if (unbeaten.size == if (double) 1 else 2) break
        unbeaten = add(roundHeadings[unbeaten.size / 2] ?: "Unbeaten final", pairs(won(unbeaten)))
    }
    if (double) {
        val final = won(unbeaten).single() to won(secondChance).single()
        add("Final", listOf(final), shown = 2)
        add("Final, second bout", listOf(final), shown = 2)
    } else {
        if (bronzeMatch) add(BRONZE_MATCH, pairs(lost(unbeaten)))
        add("Final", pairs(won(unbeaten)))
    }
    return rounds
}

/**
 * The bouts after a tournament's pools: the [seeds] fence in rounds up to the final. In a single elimination the winner
 * of each bout goes on, and the semifinals' losers fence a bronze match, unless it was switched off. In a [double] one a fencer goes out at their
 * second lost bout: the losers of the unbeaten rounds fence on in the second chance, and the final, between the unbeaten
 * final's winner and the second-chance final's, has a second bout where the fencer from the second chance wins the
 * first. A bout's place counts from the first round's first bout, in the order of [planned].
 */
data class Elimination internal constructor(
    /** Seed 1 first: the top of the ranking. */
    val seeds: List<String>,
    /** The settings of the tournament's start, with the bout length and the point cap of the elimination's own (ADR 0054). */
    internal val settings: Settings,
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
    /** Whether a fencer goes out only at their second lost bout. */
    val double: Boolean = false,
    /** Whether the semifinals' losers fence a bronze match: in a single elimination unless it was switched off (ADR 0058), never in a [double] one. */
    internal val bronzeMatch: Boolean = !double,
) {
    /** The ruleset of the tournament's start. */
    internal val ruleset: Ruleset get() = settings.ruleset
    private val planned = planned(seeds.size, double, bronzeMatch)
    private val sources = planned.flatMap { it.bouts }

    /** The places of every bout, in the order Next bout takes them, the final's second bout among them also while it is not needed. */
    internal val places: IntRange = sources.indices

    // The final's first bout, in a double elimination followed by its second, the last place; and the bronze match, or null for none.
    private val final = if (double) places.last - 1 else places.last
    private val bronze = (places.last - 1).takeIf { bronzeMatch }

    // Each bout's fencers, worked out once: a fencer comes from the bouts before theirs.
    private val worked = places.map { place -> lazy { entrantsOf(place) } }

    private fun fencer(from: From): String? = when (from) {
        is From.Seed -> seeds[from.index]
        is From.Bout -> side(from.place, from.won)
    }

    /** In a double elimination, whether the final's second bout is needed: the fencer from the second chance won the first. */
    private val secondFinalNeeded: Boolean get() = winner(final).let { it != null && it != fencer(sources[final].first) }

    private fun entrantsOf(place: Int): Map<Fencer, String?> {
        val two = if (double && place == final + 1 && !secondFinalNeeded) listOf(null, null) else sources[place].toList().map(::fencer)
        val ordered = if (null in two) two else two.sortedBy(seeds::indexOf)
        return mapOf(Fencer.RED to ordered[0], Fencer.BLUE to ordered[1])
    }

    /**
     * The rounds the count of seeds has, in the order shown. Single: "Last 16", "Quarterfinals", "Semifinals", "Bronze
     * match" where there is one, "Final". Double: the unbeaten rounds up to "Unbeaten final", "Second chance 1", … "Second chance final",
     * "Final", and "Final, second bout" while it is needed.
     */
    val rounds: List<Round> = planned.indices
        // The final's second bout, a double elimination's last round, only while it is needed.
        .filter { index -> !double || index < planned.lastIndex || secondFinalNeeded }
        .sortedBy { planned[it].shown }
        .map { index -> Round(planned[index].heading, planned.take(index).sumOf { it.bouts.size }.let { it until it + planned[index].bouts.size }) }

    /**
     * The fencers of the bout at [place] on Red and Blue, the higher seed on Red, each null while not yet known. While one
     * is not yet known, the other is on the side of the bout it comes from, the first on Red.
     */
    fun entrants(place: Int): Map<Fencer, String?> = worked[place].value

    /** The heading of the round of the bout at [place]. */
    internal fun heading(place: Int): String = planned.flatMap { round -> round.bouts.map { round.heading } }[place]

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

    /** The places of the bouts the fencers of the bout at [place] go on to: the final's second bout after its first. */
    private fun next(place: Int): List<Int> = places.filter { other ->
        sources[other].toList().any { it is From.Bout && it.place == place } || double && place == final && other == final + 1
    }

    /**
     * The place of the bout the winner of the one at [place] goes on to, or null where none follows: the bronze match, and
     * the final, except a double elimination's while its second bout is needed.
     */
    fun winnerGoesTo(place: Int): Int? = if (double && place == final) {
        (final + 1).takeIf { secondFinalNeeded }
    } else {
        places.firstOrNull { From.Bout(place, won = true) in sources[it].toList() }
    }

    /**
     * The bout that follows the one at [place]: the first other bout, in [places] order, with no recorded score whose
     * fencers are known once that one is recorded, whoever wins it. The final's second bout only while it is needed, as the
     * recorded scores stand.
     */
    internal fun following(place: Int): Int? = places.firstOrNull { other ->
        other != place &&
            other !in scores &&
            if (double && other == final + 1) secondFinalNeeded else sources[other].toList().all { it !is From.Bout || it.place == place || it.place in scores }
    }

    /** Whether the bout at [place] opens and records: its two fencers are known and the bouts they go on to have no recorded score. */
    fun opens(place: Int): Boolean = bout(place) != null && next(place).none { it in scores }

    /**
     * The seeds by the round each reached, once the final is decided; otherwise null. Every earlier bout then has a
     * recorded score. Single: the final's winner and loser, the bronze match's, then the losers of each round before the
     * semifinals, the latest round first and each in seed order, once the final and the bronze match have a recorded
     * score; without a bronze match, the final's two, then the losers of each round before it, the semifinals' first, once
     * the final has a recorded score. Double: the winner and loser of the final's last bout, then the losers of each second-chance round, the
     * latest round first and each in seed order, once that bout has a recorded score.
     */
    internal val byRoundReached: List<String>?
        get() = if (double) {
            val last = if (secondFinalNeeded) final + 1 else final
            if (last in scores) {
                listOfNotNull(winner(last), loser(last)) + rounds.filter { it.heading.startsWith(SECOND_CHANCE) }.reversed().flatMap { round ->
                    round.places.mapNotNull(::loser).sortedBy(seeds::indexOf)
                }
            } else {
                null
            }
        } else {
            val last = listOfNotNull(final, bronze)
            if (last.all { it in scores }) {
                // The bronze match places the semifinals' losers, so their round counts here only without one.
                val earlier = rounds.dropLast(if (bronzeMatch) 3 else 1)
                last.flatMap { listOfNotNull(winner(it), loser(it)) } +
                    earlier.reversed().flatMap { round -> round.places.mapNotNull(::loser).sortedBy(seeds::indexOf) }
            } else {
                null
            }
        }

    // [name]'s count from their pool and the warnings stored with their recorded bouts up to the one at [through], other
    // than the one at [except]. A fencer's bouts come in the order of their places.
    // A recorded bout's two fencers are known.
    private fun storedWarnings(name: String, except: Int?, through: Int = places.last): Int = poolWarnings.getValue(name) +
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

/** The label of the choice of the elimination's format. */
const val FORMAT_LABEL = "Format"

/** The choices of [FORMAT_LABEL], whether the elimination is double, in their order: single, chosen at first, then double. */
val FORMAT_CHOICES = listOf(false, true)

/** A choice of [FORMAT_LABEL]: "Single", or "Double" for a [double] elimination. */
fun formatText(double: Boolean): String = if (double) "Double" else "Single"

/** Whether the switch [BRONZE_MATCH] is on at first. */
const val BRONZE_MATCH_AT_FIRST = true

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

/** The bout at [place], as a screen reader reads it: its [pairText], its [warningsText] and its recorded score, "Anna against Bertil, recorded 4–2". */
fun Elimination.boutText(place: Int): String = pairText(place) + warningsText(place) + recordedText(place)?.let { ", recorded $it" }.orEmpty()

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
