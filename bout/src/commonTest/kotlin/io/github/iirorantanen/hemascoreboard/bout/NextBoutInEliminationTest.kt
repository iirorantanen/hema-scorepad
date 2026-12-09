package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NextBoutInEliminationTest {
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    // A tournament of 10 in two pools, every pool bout won 1–0 on Red, with an elimination of 8 started: quarterfinals at
    // places 0 to 3, semifinals at 4 and 5, the bronze match at 6 and the final at 7.
    private fun elimination(before: Scoreboard.() -> Unit = {}) = Scoreboard(InMemoryBoutStore()) {}.apply {
        before()
        startPool((1..10).map { "Fencer $it" }, pools = 2)
        tournament!!.pools.forEachIndexed { pool, it ->
            it.order.indices.forEach { place ->
                openPoolBout(place, pool)
                award(Fencer.RED, 1)
                recordScore()
            }
        }
        handle(RefereeAction.NewBout)
        startElimination(8)
    }

    private val Scoreboard.elimination get() = tournament!!.elimination!!

    private fun Scoreboard.begin(place: Int, red: Int, blue: Int) {
        openEliminationBout(place)
        award(Fencer.RED, red)
        award(Fencer.BLUE, blue)
    }

    private fun Scoreboard.fence(place: Int, red: Int = 1, blue: Int = 0) {
        begin(place, red, blue)
        recordScore()
    }

    private val Scoreboard.nextLine get() = text(Question.NextBout)?.body?.lines()?.last()

    private fun Map<Fencer, String>.line() = "${getValue(Fencer.RED)} – ${getValue(Fencer.BLUE)}"

    @Test
    fun `on a begun quarterfinal Next bout records the score and opens the next quarterfinal, with no new-bout question`() {
        val scoreboard = elimination()
        val first = scoreboard.elimination.bout(0)!!
        val second = scoreboard.elimination.bout(1)!!
        scoreboard.begin(0, 3, 1)

        assertEquals(NextBoutAt.InElimination(1), scoreboard.nextBoutAt)
        assertFalse(scoreboard.recordScoreInControlBar)
        assertEquals("${first.getValue(Fencer.RED)} 3 – ${first.getValue(Fencer.BLUE)} 1\nNext: Quarterfinals, ${second.line()}", scoreboard.text(Question.NextBout)?.body)

        val bout = scoreboard.confirm(Question.NextBout)

        assertEquals(mapOf(Fencer.RED to 3, Fencer.BLUE to 1), scoreboard.elimination.scores[0])
        assertEquals(second, bout.names)
        assertFalse(bout.begun)
        assertEquals(1, scoreboard.elimination.onScoreboard)
        assertTrue(scoreboard.elimination.seeds.indexOf(second.getValue(Fencer.RED)) < scoreboard.elimination.seeds.indexOf(second.getValue(Fencer.BLUE)), "the higher seed on Red")
        assertEquals(first, scoreboard.results.first().names)
    }

    @Test
    fun `on the last quarterfinal Next bout opens the first semifinal, between the winners as they stand after recording again`() {
        val scoreboard = elimination()
        scoreboard.fence(0, red = 1, blue = 0)
        scoreboard.fence(2)
        scoreboard.fence(3)
        scoreboard.fence(1)
        val quarterfinal = scoreboard.elimination.bout(0)!!
        // Recorded again, Blue now wins the first quarterfinal.
        scoreboard.begin(0, 0, 2)

        assertEquals(NextBoutAt.InElimination(4), scoreboard.nextBoutAt)
        val semifinal = listOf(quarterfinal.getValue(Fencer.BLUE), scoreboard.elimination.winner(1)!!).sortedBy(scoreboard.elimination.seeds::indexOf)
        assertEquals("Next: Semifinals, ${semifinal[0]} – ${semifinal[1]}", scoreboard.nextLine)

        val bout = scoreboard.confirm(Question.NextBout)

        assertEquals(mapOf(Fencer.RED to semifinal[0], Fencer.BLUE to semifinal[1]), bout.names)
        assertEquals(4, scoreboard.elimination.onScoreboard)
    }

    @Test
    fun `the last semifinal goes on to the bronze match, the bronze match to the final, and a final recorded first to the bronze match`() {
        val scoreboard = elimination()
        (0..4).forEach { scoreboard.fence(it) }
        scoreboard.begin(5, 1, 0)
        assertEquals(NextBoutAt.InElimination(6), scoreboard.nextBoutAt)
        val line = scoreboard.nextLine

        val bronze = scoreboard.confirm(Question.NextBout).names
        assertEquals("Next: Bronze match, ${bronze.line()}", line)
        assertEquals(scoreboard.elimination.bout(6), bronze)
        assertEquals(6, scoreboard.elimination.onScoreboard)
        val final = scoreboard.elimination.bout(7)!!
        scoreboard.award(Fencer.RED, 1)
        assertEquals("Next: Final, ${final.line()}", scoreboard.nextLine)
        assertEquals(final, scoreboard.confirm(Question.NextBout).names)

        val finalFirst = elimination()
        (0..5).forEach { finalFirst.fence(it) }
        val afterFinal = finalFirst.elimination.bout(6)!!
        finalFirst.begin(7, 1, 0)
        assertEquals("Next: Bronze match, ${afterFinal.line()}", finalFirst.nextLine)
        assertEquals(afterFinal, finalFirst.confirm(Question.NextBout).names)
        assertEquals(mapOf(Fencer.RED to 1, Fencer.BLUE to 0), finalFirst.elimination.scores[7])
    }

    @Test
    fun `on equal scores Next bout shows but records and opens nothing, until a point, and after undo again`() {
        val scoreboard = elimination()
        scoreboard.begin(0, 2, 2)

        assertEquals(NextBoutAt.InElimination(1), scoreboard.nextBoutAt)
        assertTrue(scoreboard.needsWinner)
        assertNull(scoreboard.text(Question.NextBout))
        assertEquals("Record the score and open the next bout", scoreboard.nextBoutName())
        val bout = scoreboard.confirm(Question.NextBout)
        assertEquals(scoreboard.elimination.bout(0), bout.names)
        scoreboard.nextBout()
        assertEquals(0, scoreboard.elimination.onScoreboard)
        assertEquals(emptyMap(), scoreboard.elimination.scores)

        scoreboard.award(Fencer.RED, 1)
        val next = scoreboard.elimination.bout(1)!!
        assertEquals("Record the score and open the next bout, ${next.getValue(Fencer.RED)} against ${next.getValue(Fencer.BLUE)}", scoreboard.nextBoutName())

        scoreboard.handle(RefereeAction.Undo)
        assertEquals("Record the score and open the next bout", scoreboard.nextBoutName())
    }

    @Test
    fun `on a bout ended at the double limit Next bout shows but records and opens nothing`() {
        val threeDoubles = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)
        val scoreboard = elimination {
            handle(RefereeAction.SaveRuleset(threeDoubles))
            handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(ruleset = threeDoubles, doublesOn = true, simpleModeOn = false)))
        }
        scoreboard.begin(0, 3, 0)
        repeat(3) { scoreboard.handle(RefereeAction.RecordDouble) }

        assertEquals(NextBoutAt.InElimination(1), scoreboard.nextBoutAt)
        assertTrue(scoreboard.needsWinner)
        assertNull(scoreboard.text(Question.NextBout))
        scoreboard.confirm(Question.NextBout)
        assertEquals(emptyMap(), scoreboard.elimination.scores)
        assertEquals(0, scoreboard.elimination.onScoreboard)
    }

    @Test
    fun `on the last bout left with no recorded score Record score shows in Next bout's place, also on equal scores`() {
        val scoreboard = elimination()
        (0..6).forEach { scoreboard.fence(it) }
        scoreboard.openEliminationBout(7)
        assertFalse(scoreboard.recordScoreInControlBar, "not begun")

        scoreboard.award(Fencer.RED, 1)
        scoreboard.award(Fencer.BLUE, 1)
        assertNull(scoreboard.nextBoutAt)
        assertNull(scoreboard.nextBoutName())
        assertTrue(scoreboard.recordScoreInControlBar)
        assertTrue(scoreboard.needsWinner)

        scoreboard.award(Fencer.RED, 1)
        val final = scoreboard.elimination.bout(7)!!
        assertEquals("Record the score of ${final.getValue(Fencer.RED)} against ${final.getValue(Fencer.BLUE)}", scoreboard.recordScoreName())
        scoreboard.confirm(Question.RecordScore)
        assertEquals(mapOf(Fencer.RED to 2, Fencer.BLUE to 1), scoreboard.elimination.scores[7])
        assertTrue(scoreboard.recordScoreInControlBar, "also once recorded")
    }

    @Test
    fun `the bronze match fenced after the final gets Record score in Next bout's place`() {
        val scoreboard = elimination()
        (0..5).forEach { scoreboard.fence(it) }
        scoreboard.fence(7)
        scoreboard.begin(6, 1, 0)

        assertNull(scoreboard.nextBoutAt)
        assertTrue(scoreboard.recordScoreInControlBar)
    }

    @Test
    fun `neither shows on an elimination bout not begun, nor once New bout makes it a plain bout`() {
        val scoreboard = elimination()
        scoreboard.openEliminationBout(0)
        assertNull(scoreboard.nextBoutAt)
        assertNull(scoreboard.nextBoutName())
        assertFalse(scoreboard.recordScoreInControlBar)

        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.award(Fencer.RED, 1)
        assertNull(scoreboard.nextBoutAt)
        assertNull(scoreboard.nextBoutName())
        assertFalse(scoreboard.recordScoreInControlBar)
        assertNull(scoreboard.recordScoreName())
    }

    @Test
    fun `in the pools Next bout is named with the bout it opens and its pool's letter in another pool, and Record score with the bout on the scoreboard`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia", "David", "Erik", "Frida"), pools = 2)
        scoreboard.openPoolBout(0, 0)
        scoreboard.award(Fencer.RED, 1)
        val next = scoreboard.pools[0].order[1]
        assertEquals("Record the score and open the next bout, ${next.getValue(Fencer.RED)} against ${next.getValue(Fencer.BLUE)}", scoreboard.nextBoutName())
        assertEquals(NextBoutAt.InPool(0, 1), scoreboard.nextBoutAt)
        assertNull(scoreboard.recordScoreName())

        scoreboard.confirm(Question.NextBout)
        scoreboard.award(Fencer.RED, 1)
        scoreboard.confirm(Question.NextBout)
        scoreboard.award(Fencer.RED, 1)
        val inB = scoreboard.pools[1].order[0]
        assertEquals("Record the score and open the next bout, Pool B, ${inB.getValue(Fencer.RED)} against ${inB.getValue(Fencer.BLUE)}", scoreboard.nextBoutName())
        scoreboard.recordScore()

        (0..2).forEach { place ->
            scoreboard.openPoolBout(place, 1)
            scoreboard.award(Fencer.RED, 1)
            if (place < 2) scoreboard.recordScore()
        }
        val last = scoreboard.pools[1].order[2]
        assertNull(scoreboard.nextBoutName())
        assertEquals("Record the score of ${last.getValue(Fencer.RED)} against ${last.getValue(Fencer.BLUE)}", scoreboard.recordScoreName())
    }
}
