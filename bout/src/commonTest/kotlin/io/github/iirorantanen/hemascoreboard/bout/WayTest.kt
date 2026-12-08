package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val withHits = Ruleset(
    "Editor", hits = listOf(4, 1), pointCap = 9, pointCapOn = false, doublePoints = 2, doubleLimit = 4, doubleLimitOn = true,
    exchangeLimit = 5, exchangeLimitOn = true,
)

private fun Ruleset.checked() = also { assertTrue(it.valid, "$it is not a ruleset the bout keeps") }

class WayTest {
    @Test
    fun `Points on a ruleset with hit points drops the hits and the hit points, and Hits after it starts at 3 and 2 under higher hit minus lower`() {
        val points = withHits.withWay(Way.HIT_POINTS).enteringPoints().checked()
        assertEquals(emptyList(), points.hits)
        assertEquals(false, points.hitPoints)
        val hits = points.enteringHits().checked()
        assertEquals(listOf(3, 2), hits.hits)
        assertEquals(Way.HIGHER_MINUS_LOWER, hits.way)
    }

    @Test
    fun `Points then Hits on a ruleset where each fencer's hit counts starts at 3 and 2 with each fencer's hit counting again`() {
        val hits = withHits.withWay(Way.EACH_HIT_COUNTS).enteringPoints().checked().enteringHits().checked()
        assertEquals(listOf(3, 2), hits.hits)
        assertEquals(Way.EACH_HIT_COUNTS, hits.way)
    }

    @Test
    fun `Points turns the exchange limit off, as a ruleset without hits has none, and keeps the rest`() {
        val points = withHits.enteringPoints().checked()
        assertEquals(withHits.copy(hits = emptyList(), exchangeLimitOn = false), points)
    }

    @Test
    fun `Hits on a ruleset that has hits keeps them`() {
        assertEquals(withHits, withHits.enteringHits().checked())
    }

    @Test
    fun `each way chosen from each way is the ruleset's way, and the rest is unchanged`() {
        for (from in Way.entries) {
            for (to in Way.entries) {
                val chosen = withHits.withWay(from).withWay(to).checked()
                assertEquals(to, chosen.way)
                assertEquals(withHits, chosen.withWay(Way.HIGHER_MINUS_LOWER))
            }
        }
    }
}
