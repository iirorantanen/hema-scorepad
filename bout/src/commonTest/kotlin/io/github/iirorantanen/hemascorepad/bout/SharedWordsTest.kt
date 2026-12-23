package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals

// The texts both UIs show or speak that are built from a value or a condition (ADR 0026).
class SharedWordsTest {
    @Test
    fun `the bout timer and the point log are named from the bout`() {
        val bout = BoutState(Settings())
        assertEquals("Bout timer 3:00", bout.timerName)
        assertEquals("No points yet", bout.pointLogTitle)
        assertEquals("Point log", bout.handle(RefereeAction.AwardPoint(Fencer.RED)).state.pointLogTitle)
    }

    @Test
    fun `the point log's deduct controls and a half's deduction name the fencer and what a deduction takes`() {
        assertEquals(listOf("Deduct from Red", "Deduct from Blue"), Fencer.entries.map { it.deductText })
        assertEquals(listOf("Deduct a point from Red", "Deduct a point from Blue"), Fencer.entries.map { it.deductName })
        assertEquals("a point", Ruleset.NORDIC_3_2.deductedName)
        assertEquals("a hit point", Ruleset("Health", hits = listOf(3, 2), hitPoints = true).deductedName)
    }

    @Test
    fun `the settings name each fencer's field, each step control and each text About opens`() {
        assertEquals(listOf("Red's name", "Blue's name"), Fencer.entries.map { it.nameFieldName })
        assertEquals("Lower the bout length by 30 s", stepControlName(BOUT_LENGTH_STEP_NAME, BOUT_LENGTH_STEP_TEXT, up = false))
        assertEquals("Raise the point cap by 1", stepControlName(POINT_CAP_STEP_NAME, POINT_CAP_STEP_TEXT, up = true))
        assertEquals(listOf("Show the licences", "Show the privacy text", "Show the manual"), AboutText.entries.map { it.showName })
        assertEquals(listOf("Close the licences", "Close the privacy text", "Close the manual"), AboutText.entries.map { it.closeName })
    }

    @Test
    fun `the spectator window's title tells it apart from the referee's window`() {
        assertEquals("HEMA Scorepad – Spectator window", spectatorWindowTitle("HEMA Scorepad"))
    }

    @Test
    fun `About names its maker and shows the GitHub repository and the email address as links`() {
        assertEquals("Made by Iiro Rantanen", MADE_BY_TEXT)
        assertEquals(
            listOf(
                Triple("github.com/iirorantanen/hema-scorepad", "https://github.com/iirorantanen/hema-scorepad", "Open the GitHub repository"),
                Triple("hema-scorepad@proton.me", "mailto:hema-scorepad@proton.me", "Write an email to hema-scorepad@proton.me"),
            ),
            AboutLink.entries.map { Triple(it.text, it.address, it.openName) },
        )
    }

    @Test
    fun `the ruleset editor names a hit value's controls and a custom ruleset's Share and Delete`() {
        assertEquals(listOf("Lower the hit value 3", "Raise the hit value 3"), listOf(false, true).map { hitStepName(3, it) })
        assertEquals("Remove the hit value 2", removeHitName(2))
        val club = Ruleset("Club")
        assertEquals("Share the ruleset Club as text", club.shareDescription())
        assertEquals("Delete the ruleset Club", club.deleteDescription())
    }

    @Test
    fun `Add shared ruleset and Add shared pool name what they add`() {
        assertEquals(
            AddSharedText("Add shared ruleset", "The shared ruleset", "Paste the text of a shared ruleset", "Close without adding a ruleset", "Add the ruleset"),
            ADD_SHARED_RULESET,
        )
        assertEquals(
            AddSharedText("Add shared pool", "The shared pool", "Paste the text of a shared pool", "Close without adding a pool", "Add the pool"),
            ADD_SHARED_POOL,
        )
        assertEquals("Add a pool shared from another scoreboard", addSharedPoolName(tournament = false))
        assertEquals("Add a pool handed back from another scoreboard", addSharedPoolName(tournament = true))
    }

    @Test
    fun `the pool names its fields, its start and end, its hand-over controls and a bout that does not count`() {
        assertEquals("Fencer 4's name", fencerNameFieldName(3))
        assertEquals("Remove fencer 4", removeFencerName(3))
        assertEquals(listOf("Start pool", "Start tournament"), listOf(1, 2).map(::startPoolText))
        assertEquals(listOf("Start the pool", "Start the tournament"), listOf(1, 2).map(::startPoolName))
        assertEquals(listOf("End pool", "End tournament"), listOf(false, true).map(::endPoolText))
        assertEquals(listOf("End the pool", "End the tournament"), listOf(false, true).map(::endPoolName))
        assertEquals("Hand Pool B to another scoreboard", handOverName('B'))
        assertEquals("Take back Pool B from the other scoreboard", takeBackName('B'))
        assertEquals("Hand Pool B back to the scoreboard that started the tournament", handBackName('B'))
        assertEquals("Record the score of Anna against Bertil", recordScoreName("Anna against Bertil"))

        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        scoreboard.withdraw("Bertil")
        assertEquals("Anna against Bertil, not counted", scoreboard.pool!!.notCountedDescription(0))
    }

    @Test
    fun `the questions before a recorded score or a result is deleted name what they delete`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.startPool(listOf("Anna", "Bertil", "Cecilia"))
        scoreboard.openPoolBout(0)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.recordScore()
        assertEquals(
            QuestionText("Delete the recorded score?", "Anna 1 – Bertil 0", "Keep the score", "Delete", "Delete the recorded score"),
            scoreboard.pool!!.deleteScoreText(0),
        )
        assertEquals(QuestionText("Delete this result?", null, "Keep the result", "Delete", "Delete the result"), deleteResultsText(all = false))
        assertEquals(QuestionText("Delete all results?", null, "Keep the results", "Delete all", "Delete all results"), deleteResultsText(all = true))
    }
}
