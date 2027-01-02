package io.github.iirorantanen.hemascorepad.bout

/** The control in the pool that opens the tournament view, and the view's title. */
const val TOURNAMENT_VIEW = "Tournament view"

/** The same control, as a screen reader names it. */
const val OPEN_TOURNAMENT_VIEW_NAME = "Open the tournament view"

/** Close of the tournament view, as a screen reader names it. */
const val CLOSE_TOURNAMENT_VIEW_NAME = "Close the tournament view"

/** Whether the spectator window shows the open [tournament] in place of this bout, the one on the scoreboard: until the bout has begun. */
fun BoutState.showsTournamentView(tournament: Tournament?): Boolean = tournament != null && !begun

/** "7 of 10 bouts recorded", of the bouts that [Pool.counts]. */
fun Pool.recordedCountText(): String = order.indices.filter(::counts).let { counted -> "${counted.count { it in scores }} of ${counted.size} bouts recorded" }

/**
 * A bout in the picture of the elimination, by its [place]: the middle of it stands at [row], counted in heights of a bout
 * from the picture's top.
 */
data class PicturedBout(val place: Int, val row: Double)

/** A round in the picture of the elimination: its [heading], half a bout high, right above its topmost bout, and its [bouts] from the top, all in the [column], from 0. */
data class PicturedRound(val heading: String, val column: Int, val bouts: List<PicturedBout>)

/**
 * Where each bout of the elimination stands in the tournament view, in the order of [Elimination.rounds]: a bout in the
 * column after those its fencers won, midway between them, so no line from a bout to the one its winner goes on to crosses
 * another. The second chance stands below the unbeaten rounds, and the bronze match, where there is one,
 * under the final.
 */
val Elimination.picture: List<PicturedRound>
    get() {
        val rows = mutableMapOf<Int, Double>()
        val columns = mutableMapOf<Int, Int>()
        // The first bout stands under its round's heading.
        var free = 1.0
        fun stand(place: Int) {
            val won = places.filter { winnerGoesTo(it) == place }
            won.forEach { from ->
                // The headings of the second chance stand under the unbeaten rounds.
                if (heading(from) == SECOND_CHANCE_FINAL) free += 0.5
                stand(from)
            }
            rows[place] = if (won.isEmpty()) free++ else won.map(rows::getValue).average()
            columns[place] = won.maxOfOrNull(columns::getValue)?.plus(1) ?: 0
        }
        val last = rounds.last().places.last
        stand(last)
        if (bronzeMatch) {
            val bronze = last - 1
            rows[bronze] = rows.getValue(last) + BRONZE_MATCH_BELOW_FINAL
            columns[bronze] = columns.getValue(last)
        }
        return rounds.map { round ->
            PicturedRound(round.heading, columns.getValue(round.places.first), round.places.map { PicturedBout(it, rows.getValue(it)) }.sortedBy { it.row })
        }
    }

// How far the bronze match stands under the final, in heights of a bout.
private const val BRONZE_MATCH_BELOW_FINAL = 1.5

/**
 * The height of the [picture], in heights of a bout. A single elimination without a bronze match keeps the space for it,
 * so what stands below the picture does not move.
 */
val Elimination.pictureHeight: Double
    get() {
        val picture = picture
        val lowest = picture.flatMap { round -> round.bouts.map { it.row } }.max()
        return (if (double) lowest else maxOf(lowest, picture.last().bouts.last().row + BRONZE_MATCH_BELOW_FINAL)) + 0.5
    }
