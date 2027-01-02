package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val across = Ruleset("Across", warningLimitAcrossBoutsOn = true)

class WarningLimitInEliminationTest {
    // Two pools: A of Anna, David and Eva, B of Bertil, Cecilia and Frans. With every pool bout won 1–0 on Red, the seeds
    // are Anna, Bertil, Cecilia and David: Anna–David at place 0, Bertil–Cecilia at 1, the bronze match at 2, the final at 3.
    private val names = listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frans")

    private class Board(val scoreboard: Scoreboard, val signals: MutableList<Signal>, val announced: MutableList<String>, val store: InMemoryBoutStore)

    /**
     * A scoreboard whose tournament under [ruleset] has every pool bout recorded, won 1–0 on Red, Anna with [annaWarnings]
     * in her first pool bout, and the elimination of 4 started, a double one where [double]; warnings on unless [warningsOn] is false.
     */
    private fun elimination(
        ruleset: Ruleset = across,
        annaWarnings: Int = 2,
        warningsOn: Boolean = true,
        store: InMemoryBoutStore = InMemoryBoutStore(),
        double: Boolean = false,
    ): Board {
        val signals = mutableListOf<Signal>()
        val announced = mutableListOf<String>()
        val scoreboard = Scoreboard(store, announce = { announced += it }) { signals += it }.apply {
            handle(RefereeAction.SaveRuleset(ruleset))
            handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(warningsOn = true, doublesOn = true, simpleModeOn = false)))
            startPool(names, pools = 2)
            tournament!!.pools.forEachIndexed { pool, it ->
                it.order.indices.forEach { place ->
                    openPoolBout(place, pool)
                    award("Anna".takeIf { it in bout.names.values } ?: bout.names.getValue(Fencer.RED), 1)
                    if (pool == 0 && place == 0) repeat(annaWarnings) { warn("Anna") }
                    recordScore()
                    // Cancel on "Withdraw Anna?" keeps her in.
                    if (withdrawalAsked != null) answerWithdrawal(withdraw = false)
                }
            }
            handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(warningsOn = warningsOn)))
            handle(RefereeAction.NewBout)
            startElimination(4, double)
        }
        return Board(scoreboard, signals, announced, store)
    }

    private val Scoreboard.elimination get() = tournament!!.elimination!!

    private fun Scoreboard.side(name: String) = bout.names.entries.first { it.value == name }.key

    private fun Scoreboard.award(name: String, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(side(name))) }

    private fun Scoreboard.warn(name: String) = handle(RefereeAction.RecordWarning(side(name)))

    /** Opens the bout at [place], gives each name its points and warnings, and records it. */
    private fun Scoreboard.fence(place: Int, points: Map<String, Int> = emptyMap(), warnings: Map<String, Int> = emptyMap(), record: Boolean = true) {
        openEliminationBout(place)
        points.forEach { (name, count) -> award(name, count) }
        warnings.forEach { (name, count) -> repeat(count) { warn(name) } }
        if (record) recordScore()
    }

    @Test
    fun `Anna, with two warnings in her pool, has her first warning in her first elimination bout end it`() {
        val board = elimination()
        val scoreboard = board.scoreboard
        assertEquals(listOf("Anna", "Bertil", "Cecilia", "David"), scoreboard.elimination.seeds)
        scoreboard.openEliminationBout(0)
        scoreboard.handle(RefereeAction.ToggleTimer)
        board.signals.clear()

        scoreboard.warn("Anna")

        assertEquals(listOf(Signal.END_OF_BOUT), board.signals)
        assertFalse(scoreboard.bout.timerRunning)
        assertFalse(scoreboard.bout.timerCanBeStarted)
        assertTrue(board.announced.last().endsWith("Warning limit reached"), board.announced.last())
        // The Warning control counts the bout's own warnings.
        assertEquals(1, scoreboard.bout.warnings(Fencer.RED))
        assertTrue(scoreboard.bout.reachedWarningLimit(Fencer.RED))
        assertFalse(scoreboard.bout.reachedWarningLimit(Fencer.BLUE))
    }

    @Test
    fun `undoing the warning that ended the bout opens it again, with the bout timer paused, and it needs a winner again`() {
        val scoreboard = elimination().scoreboard
        scoreboard.fence(0, points = mapOf("Anna" to 2, "David" to 2), record = false)
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.warn("Anna")
        assertTrue(scoreboard.canRecordScore)

        scoreboard.handle(RefereeAction.Undo)

        assertFalse(scoreboard.bout.reachedWarningLimit(Fencer.RED))
        assertFalse(scoreboard.bout.timerRunning)
        assertTrue(scoreboard.bout.timerCanBeStarted)
        assertTrue(scoreboard.bout.pointCanBeAwarded(Fencer.RED))
        assertTrue(scoreboard.needsWinner)
        assertFalse(scoreboard.canRecordScore)
    }

    @Test
    fun `a bout lost by Anna at the limit across bouts with the higher score sends David on, and reads Anna disqualified`() {
        val scoreboard = elimination().scoreboard
        scoreboard.fence(0, points = mapOf("Anna" to 4, "David" to 2), warnings = mapOf("Anna" to 1), record = false)

        assertEquals("Anna 4 – David 2\nAnna disqualified: the warning limit across bouts was reached.", scoreboard.text(Question.RecordScore)?.body)
        assertTrue(scoreboard.canRecordScore)
        assertFalse(scoreboard.needsWinner)
        scoreboard.recordScore()

        val elimination = scoreboard.elimination
        assertEquals("David", elimination.winner(0))
        assertEquals("Anna", elimination.loser(0))
        assertEquals("4–2, Anna disqualified", elimination.recordedText(0))
        assertEquals("Anna against David, recorded 4–2, Anna disqualified", elimination.boutText(0))
        assertEquals("Final, not yet decided", elimination.boutText(3))
        // Recording in the elimination asks nothing more.
        assertNull(scoreboard.withdrawalAsked)
    }

    @Test
    fun `a bout lost by Anna at the limit across bouts at equal scores can be recorded, and David goes on`() {
        val scoreboard = elimination().scoreboard
        scoreboard.fence(0, points = mapOf("Anna" to 2, "David" to 2), warnings = mapOf("Anna" to 1), record = false)

        assertTrue(scoreboard.canRecordScore)
        assertFalse(scoreboard.needsWinner)
        scoreboard.recordScore()

        assertEquals("David", scoreboard.elimination.winner(0))
        assertEquals("2–2, Anna disqualified", scoreboard.elimination.recordedText(0))
    }

    @Test
    fun `warnings of recorded elimination bouts add to the count of later rounds, and recording again with fewer lowers it`() {
        val scoreboard = elimination(annaWarnings = 0).scoreboard
        scoreboard.fence(0, points = mapOf("Anna" to 1), warnings = mapOf("Anna" to 1))
        scoreboard.fence(1, points = mapOf("Bertil" to 1))

        assertEquals("Anna (1), 1 warning", scoreboard.elimination.seededText("Anna", 3))
        assertEquals(", Anna, 1 warning", scoreboard.elimination.warningsText(3))

        // Recorded again with two warnings, Anna's count reaches 2.
        scoreboard.fence(0, points = mapOf("Anna" to 1), warnings = mapOf("Anna" to 2))
        assertEquals("Anna (1), 2 warnings", scoreboard.elimination.seededText("Anna", 3))
        scoreboard.openEliminationBout(3)
        scoreboard.warn("Anna")
        assertTrue(scoreboard.bout.reachedWarningLimit(scoreboard.side("Anna")))

        // Recorded again with none, the count is 0 and shows no more.
        scoreboard.fence(0, points = mapOf("Anna" to 1))
        assertEquals("Anna (1)", scoreboard.elimination.seededText("Anna", 3))
        assertEquals("", scoreboard.elimination.warningsText(3))
        scoreboard.fence(3, warnings = mapOf("Anna" to 2), record = false)
        assertFalse(scoreboard.bout.reachedWarningLimit(scoreboard.side("Anna")))
    }

    @Test
    fun `a bout on the scoreboard counts the warnings standing in it in place of those it was recorded with`() {
        val scoreboard = elimination(annaWarnings = 0).scoreboard
        scoreboard.fence(0, points = mapOf("Anna" to 1), warnings = mapOf("Anna" to 2))
        scoreboard.fence(1, points = mapOf("Bertil" to 1))

        // Opened again, the bout leaves its stored warnings out, so Anna's next warnings do not end it before the third.
        scoreboard.openEliminationBout(0)
        scoreboard.award("Anna", 1)
        scoreboard.warn("Anna")
        assertEquals("Anna (1), 1 warning", scoreboard.elimination.seededText("Anna", 3))
        scoreboard.warn("Anna")
        assertFalse(scoreboard.bout.reachedWarningLimit(scoreboard.side("Anna")))
        scoreboard.warn("Anna")
        assertTrue(scoreboard.bout.reachedWarningLimit(scoreboard.side("Anna")))
    }

    @Test
    fun `a bout fenced with warnings off adds none`() {
        val scoreboard = elimination(annaWarnings = 0, warningsOn = false).scoreboard
        scoreboard.fence(0, points = mapOf("Anna" to 1), warnings = mapOf("Anna" to 2))

        assertEquals(emptyMap(), scoreboard.elimination.warnings)
        assertEquals("1–0", scoreboard.elimination.recordedText(0))
    }

    @Test
    fun `under the warning limit Disqualified a bout lost by Anna with the higher score sends David on, and reads Anna disqualified`() {
        val scoreboard = elimination(Ruleset("Two", warningLimit = 2, warningLimitOn = true, warningLimitDisqualifies = true), annaWarnings = 0).scoreboard
        scoreboard.fence(0, points = mapOf("Anna" to 4, "David" to 2), warnings = mapOf("Anna" to 2), record = false)
        assertEquals("Anna 4 – David 2\nAnna disqualified: the warning limit was reached.", scoreboard.text(Question.RecordScore)?.body)
        scoreboard.recordScore()

        assertEquals("David", scoreboard.elimination.winner(0))
        assertEquals("4–2, Anna disqualified", scoreboard.elimination.recordedText(0))
        assertNull(scoreboard.withdrawalAsked)
        // Under a ruleset without the limit across bouts no count shows.
        assertEquals("David (4)", scoreboard.elimination.seededText("David", 3))
    }

    @Test
    fun `under the warning limit Loses the bout a bout lost by Anna sends David on, and reads lost by Anna`() {
        val scoreboard = elimination(Ruleset("Two", warningLimit = 2, warningLimitOn = true), annaWarnings = 0).scoreboard
        scoreboard.fence(0, points = mapOf("Anna" to 2, "David" to 2), warnings = mapOf("Anna" to 2))
        // Cecilia, on Blue, loses with the higher score.
        scoreboard.fence(1, points = mapOf("Cecilia" to 3), warnings = mapOf("Cecilia" to 2))

        assertEquals("David", scoreboard.elimination.winner(0))
        assertEquals("2–2, lost by Anna", scoreboard.elimination.recordedText(0))
        assertEquals("Bertil", scoreboard.elimination.winner(1))
        assertEquals("Cecilia", scoreboard.elimination.loser(1))
        assertEquals("0–3, lost by Cecilia", scoreboard.elimination.recordedText(1))
    }

    @Test
    fun `an elimination bout whose pair another tab changed, or whose tournament it ended, carries no count`() {
        val store = InMemoryBoutStore()
        val one = elimination(store = store).scoreboard
        one.fence(0, points = mapOf("Anna" to 1))
        one.fence(1, points = mapOf("Bertil" to 1))
        one.openEliminationBout(3)
        assertEquals(mapOf(Fencer.RED to 2, Fencer.BLUE to 0), one.bout.otherBoutsWarnings)
        val two = Scoreboard(store) {}

        // The first semifinal recorded again for David: the final on the first tab is no longer Anna's.
        two.fence(0, points = mapOf("David" to 1))
        assertEquals(emptyMap(), one.bout.otherBoutsWarnings)

        two.endPool()
        assertEquals(emptyMap(), one.bout.otherBoutsWarnings)
    }

    @Test
    fun `under both limits a bout the warning limit within it ended reads lost by Anna, and one at the limit across bouts disqualified`() {
        val scoreboard = elimination(across.copy(warningLimitAcrossBouts = 4, warningLimit = 2, warningLimitOn = true), annaWarnings = 1).scoreboard
        scoreboard.fence(0, points = mapOf("Anna" to 1), warnings = mapOf("Anna" to 2))
        assertEquals("1–0, lost by Anna", scoreboard.elimination.recordedText(0))

        scoreboard.fence(1, points = mapOf("Bertil" to 1))
        scoreboard.fence(2, warnings = mapOf("Anna" to 1))
        assertEquals("0–0, Anna disqualified", scoreboard.elimination.recordedText(2))
    }

    @Test
    fun `a bout with both fencers at a warning limit, or at a warning limit and the double limit, cannot be recorded`() {
        // David, then Anna, at the warning limit with their first warning.
        val both = elimination(Ruleset("One", warningLimit = 1, warningLimitOn = true), annaWarnings = 0).scoreboard
        both.fence(0, points = mapOf("Anna" to 3), warnings = mapOf("David" to 1), record = false)
        assertTrue(both.canRecordScore)
        both.warn("Anna")
        assertTrue(both.needsWinner)
        assertFalse(both.canRecordScore)
        both.recordScore()
        assertEquals(emptyMap(), both.elimination.scores)

        val doubles = elimination(across.copy(doubleLimit = 1, doubleLimitOn = true)).scoreboard
        doubles.fence(0, points = mapOf("Anna" to 3), record = false)
        doubles.handle(RefereeAction.RecordDouble)
        doubles.warn("Anna")
        assertTrue(doubles.needsWinner)
        assertFalse(doubles.canRecordScore)
        doubles.recordScore()
        assertEquals(emptyMap(), doubles.elimination.scores)
    }

    @Test
    fun `a disqualified semifinalist stands in the bronze match, their first warning there ends it, and the placings follow the winners`() {
        val scoreboard = elimination().scoreboard
        scoreboard.fence(0, points = mapOf("Anna" to 4, "David" to 2), warnings = mapOf("Anna" to 1))
        scoreboard.fence(1, points = mapOf("Bertil" to 3, "Cecilia" to 1))

        assertEquals(mapOf(Fencer.RED to "Anna", Fencer.BLUE to "Cecilia"), scoreboard.elimination.bout(2))
        assertEquals("Anna (1), 3 warnings", scoreboard.elimination.seededText("Anna", 2))
        scoreboard.fence(2, points = mapOf("Anna" to 5), warnings = mapOf("Anna" to 1), record = false)
        assertTrue(scoreboard.bout.reachedWarningLimit(scoreboard.side("Anna")))
        scoreboard.recordScore()
        assertEquals("Cecilia", scoreboard.elimination.winner(2))
        scoreboard.fence(3, points = mapOf("Bertil" to 5, "David" to 1))

        assertEquals(listOf("Bertil", "David", "Cecilia", "Anna"), scoreboard.tournament!!.placings!!.take(4).map { it.name })
    }

    @Test
    fun `the final lost at a warning limit is won by the other fencer for the placings`() {
        val scoreboard = elimination(annaWarnings = 2).scoreboard
        scoreboard.fence(0, points = mapOf("Anna" to 1))
        scoreboard.fence(1, points = mapOf("Bertil" to 1))
        scoreboard.fence(2, points = mapOf("David" to 1))
        scoreboard.fence(3, points = mapOf("Anna" to 5, "Bertil" to 1), warnings = mapOf("Anna" to 1))

        assertEquals("5–1, Anna disqualified", scoreboard.elimination.recordedText(3))
        assertEquals(listOf("Bertil", "Anna", "David", "Cecilia"), scoreboard.tournament!!.placings!!.take(4).map { it.name })
        // The ranking and the placings show no counts.
        assertTrue(scoreboard.tournament!!.ranking.none { "warning" in it.noteText() })
    }

    @Test
    fun `a fencer kept in their pool after a disqualification is seeded, and their first warning in the elimination ends the bout`() {
        val board = elimination(annaWarnings = 3)
        val scoreboard = board.scoreboard
        // Anna's third warning ended her first pool bout, lost by her; she was kept in and is still seeded.
        assertTrue("Anna" in scoreboard.elimination.seeds)
        val place = (0..1).first { "Anna" in scoreboard.elimination.bout(it)!!.values }
        assertEquals("Anna (${scoreboard.elimination.seeds.indexOf("Anna") + 1}), 3 warnings", scoreboard.elimination.seededText("Anna", place))

        scoreboard.openEliminationBout(place)
        scoreboard.warn("Anna")

        assertTrue(scoreboard.bout.reachedWarningLimit(scoreboard.side("Anna")))
    }

    @Test
    fun `a count shows only on a bout without a recorded score, and only while above 0`() {
        val scoreboard = elimination().scoreboard
        assertEquals("Anna (1), 2 warnings", scoreboard.elimination.seededText("Anna", 0))
        assertEquals("David (4)", scoreboard.elimination.seededText("David", 0))
        assertEquals(", Anna, 2 warnings", scoreboard.elimination.warningsText(0))
        assertEquals("–", scoreboard.elimination.seededText(null, 3))

        scoreboard.fence(0, points = mapOf("Anna" to 1))

        assertEquals("Anna (1)", scoreboard.elimination.seededText("Anna", 0))
        assertEquals("", scoreboard.elimination.warningsText(0))
        assertEquals("Anna (1), 2 warnings", scoreboard.elimination.seededText("Anna", 3))
        // The final, with Bertil not yet known.
        assertEquals(", Anna, 2 warnings", scoreboard.elimination.warningsText(3))
    }

    @Test
    fun `with the limit across bouts off no count shows and the higher score goes on`() {
        val scoreboard = elimination(Ruleset("Plain"), annaWarnings = 2).scoreboard
        assertEquals("Anna (1)", scoreboard.elimination.seededText("Anna", 0))
        scoreboard.fence(0, points = mapOf("Anna" to 4, "David" to 2), warnings = mapOf("Anna" to 3))

        assertEquals("Anna", scoreboard.elimination.winner(0))
        assertEquals("4–2", scoreboard.elimination.recordedText(0))
        assertEquals(emptyMap(), scoreboard.elimination.warnings)
    }

    @Test
    fun `recorded bouts with their warnings and who lost them come back unchanged at the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = elimination(store = store).scoreboard
        scoreboard.fence(0, points = mapOf("Anna" to 4, "David" to 2), warnings = mapOf("Anna" to 1))
        scoreboard.fence(1, points = mapOf("Bertil" to 3), warnings = mapOf("Cecilia" to 1))
        val elimination = scoreboard.elimination

        assertTrue(store.pool!!.contains("\nscore 0 4 2 red warnings:1,0\nscore 1 3 0 warnings:0,1"), store.pool)
        val nextLaunch = Scoreboard(store) {}
        assertEquals(elimination, nextLaunch.elimination)
        assertEquals("4–2, Anna disqualified", nextLaunch.tournament!!.elimination!!.recordedText(0))

        // A lost bout recorded at equal scores reads back; one at equal scores lost by neither does not, nor a third word,
        // nor doubles, which only a pool bout stores.
        val stored = store.pool!!
        assertEquals("David", Scoreboard(InMemoryBoutStore(store.text, null, stored.replace("score 0 4 2 red", "score 0 2 2 red"))) {}.tournament!!.elimination!!.winner(0))
        listOf(
            stored.replace("score 0 4 2 red", "score 0 2 2"),
            stored.replace("score 0 4 2 red", "score 0 4 2 lost"),
            stored.replace("score 0 4 2 red", "score 0 4 2 red red"),
            stored.replace("warnings:1,0", "warnings:-1,0"),
            stored.replace("warnings:0,1", "warnings:0,1 doubles:1"),
        ).forEach { unreadable ->
            assertNull(Scoreboard(InMemoryBoutStore(store.text, null, unreadable)) {}.tournament, unreadable)
        }
    }

    @Test
    fun `in a double elimination a fencer's warnings count across every bout of theirs, the second chance's among them`() {
        val scoreboard = elimination(annaWarnings = 0, double = true).scoreboard
        // Semifinals at 0 and 1, Second chance 1 at 2, the unbeaten final at 3, the second-chance final at 4, the final at 5.
        scoreboard.fence(0, points = mapOf("David" to 1), warnings = mapOf("Anna" to 1))
        scoreboard.fence(1, points = mapOf("Bertil" to 1))
        scoreboard.fence(2, points = mapOf("Anna" to 1))
        scoreboard.fence(3, points = mapOf("Bertil" to 1))
        scoreboard.fence(4, points = mapOf("Anna" to 1), warnings = mapOf("Anna" to 1))

        assertEquals(mapOf(Fencer.RED to "Anna", Fencer.BLUE to "Bertil"), scoreboard.elimination.bout(5))
        assertEquals("Anna (1), 2 warnings", scoreboard.elimination.seededText("Anna", 5))
    }
}
