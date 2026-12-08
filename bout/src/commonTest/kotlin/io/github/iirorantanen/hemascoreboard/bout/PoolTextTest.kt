package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class PoolTextTest {
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    @Test
    fun `the pool gives a bout's pair, its recorded score or none, the line of the bout on the scoreboard and the record question's body`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 4)
        scoreboard.award(Fencer.BLUE, 2)
        scoreboard.recordScore()
        scoreboard.openPoolBout(1)
        scoreboard.award(Fencer.RED, 1)

        val pool = scoreboard.pool!!
        assertEquals("Anna against Bertil", pool.pairText(0))
        assertEquals("Bertil against Cecilia", pool.pairText(1))
        assertEquals("4–2", pool.recordedText(0))
        assertNull(pool.recordedText(1))
        assertEquals("On the scoreboard: 1–0", scoreboard.bout.onScoreboardText())
        assertEquals("Bertil 1 – Cecilia 0", scoreboard.bout.recordText())
    }

    @Test
    fun `a bout ended at the double limit says lost by both in its recorded score and in the record question's body`() {
        val ruleset = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.handle(RefereeAction.SaveRuleset(ruleset))
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(ruleset = ruleset, doublesOn = true, simpleModeOn = false)))
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 4)
        scoreboard.award(Fencer.BLUE, 2)
        repeat(3) { scoreboard.handle(RefereeAction.RecordDouble) }

        assertEquals("Anna 4 – Bertil 2\nLost by both: the double limit was reached.", scoreboard.bout.recordText())
        scoreboard.recordScore()
        assertEquals("4–2, lost by both", scoreboard.pool!!.recordedText(0))
    }

    @Test
    fun `Record score is offered only for a pool bout on the scoreboard that has begun, and undo back to not begun withdraws it`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.award(Fencer.RED, 1)
        assertFalse(scoreboard.canRecordScore, "no pool open")

        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        assertFalse(scoreboard.canRecordScore, "no pool bout on the scoreboard")

        scoreboard.openPoolBout(0)
        assertFalse(scoreboard.canRecordScore, "not begun")

        scoreboard.award(Fencer.RED, 1)
        assertTrue(scoreboard.canRecordScore)

        scoreboard.handle(RefereeAction.Undo)
        assertFalse(scoreboard.canRecordScore, "undone to not begun")
        scoreboard.recordScore()
        assertNull(scoreboard.pool!!.recordedText(0))
    }

    @Test
    fun `a result gives each fencer's name or colour, each score with or without hit points left, and its doubles and warnings lines when kept`() {
        val scoreboard = Scoreboard(storeOutOfSimpleMode()) {}
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(doublesOn = true, warningsOn = true)))
        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Anna"))
        scoreboard.award(Fencer.RED, 3)
        repeat(2) { scoreboard.handle(RefereeAction.RecordDouble) }
        scoreboard.handle(RefereeAction.RecordWarning(Fencer.BLUE))
        scoreboard.handle(RefereeAction.NewBout)
        val health = Ruleset("Health", listOf(3, 2), hitPoints = true)
        scoreboard.handle(RefereeAction.SaveRuleset(health))
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(ruleset = health, pointCap = 3, doublesOn = false, warningsOn = false)))
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(5.seconds)
        scoreboard.handle(RefereeAction.NewBout)

        val (hitPoints, named) = scoreboard.results
        assertEquals(listOf("Anna", "Blue"), Fencer.entries.map(named::nameText))
        assertEquals(listOf("Red", "Blue"), Fencer.entries.map(hitPoints::nameText))
        assertEquals("3", named.scoreText(Fencer.RED))
        assertEquals("3 hit points left", hitPoints.scoreText(Fencer.RED))
        assertEquals("Doubles: 2", named.doublesText())
        assertNull(hitPoints.doublesText())
        assertEquals("Warnings: Red 0, Blue 1", named.warningsText())
        assertNull(hitPoints.warningsText())
    }
}
