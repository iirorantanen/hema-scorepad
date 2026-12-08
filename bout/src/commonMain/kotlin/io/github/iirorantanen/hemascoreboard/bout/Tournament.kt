package io.github.iirorantanen.hemascoreboard.bout

const val MOST_POOLS = 4

/** A fencer's row in the ranking: the letter of their [pool], A for Pool A, and their [row] of its pool table. */
data class RankingRow(val pool: Char, val row: PoolRow)

/**
 * Two to four pools run together on one device: the fencers are dealt into the [pools] at the start and ranked across
 * them in the [ranking]. Every bout of every pool is fenced under the settings of its start.
 */
data class Tournament internal constructor(
    /** Pool A, Pool B, and so on. */
    val pools: List<Pool>,
    /** As entered, for the last step of the ranking's order. */
    private val names: List<String>,
) {
    /**
     * A row per fencer, from the recorded scores each pool table counts, ordered by bouts won per bout fenced, then
     * points scored minus received per bout fenced, then points scored per bout fenced, then the order the names were
     * entered, as pools can differ in size by one. A fencer with no bout fenced counts 0 on each. The rows whose bouts
     * are not counted go last, as in the pool table.
     */
    val ranking: List<RankingRow>
        get() = pools.indices.flatMap { index -> pools[index].table.map { RankingRow('A' + index, it) } }.sortedWith(
            compareBy<RankingRow> { !it.row.counted }
                .thenByDescending { it.row.perBout(it.row.won) }
                .thenByDescending { it.row.perBout(it.row.scored - it.row.received) }
                .thenByDescending { it.row.perBout(it.row.scored) }
                .thenBy { names.indexOf(it.row.name) },
        )

    internal companion object {
        /**
         * [names] dealt into [count] pools in snake order of entry: for two pools 1 A, 2 B, 3 B, 4 A, 5 A, 6 B. Pool sizes
         * then differ by at most one, and each pool keeps its fencers in the order dealt.
         */
        fun dealt(names: List<String>, count: Int, settings: Settings) = Tournament(
            List(count) { pool ->
                val dealt = names.filterIndexed { index, _ -> index % count == if (index / count % 2 == 0) pool else count - 1 - pool }
                Pool(dealt, settings)
            },
            names,
        )
    }
}

// Equal quotients of whole numbers are equal doubles, so a tie on a ratio stays a tie.
private fun PoolRow.perBout(count: Int): Double = (won + tied + lost).let { fenced -> if (fenced == 0) 0.0 else count.toDouble() / fenced }
