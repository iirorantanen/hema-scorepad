package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** A clock that reads [now] until the test moves it. */
private class TestClock(var now: Instant = Instant.parse("2026-12-07T18:30:00Z")) : Clock {
    override fun now() = now
}

class ResultTest {
    private val clock = TestClock()
    private fun scoreboard(store: BoutStore = InMemoryBoutStore()) = Scoreboard(store, clock) {}

    @Test
    fun `confirming New bout on a bout that has begun keeps its result`() {
        val scoreboard = scoreboard()
        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Anna"))
        scoreboard.handle(RefereeAction.SwapSides)
        repeat(3) { scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)) }
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))

        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(
            listOf(Result(mapOf(Fencer.RED to "Anna"), mapOf(Fencer.RED to 3, Fencer.BLUE to 1), doubles = null, ruleset = "Points only", kept = clock.now)),
            scoreboard.results,
        )
    }

    @Test
    fun `the count of doubles is kept only with the doubles switch on in the bout`() {
        val scoreboard = scoreboard()
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(doublesOn = true)))
        scoreboard.handle(RefereeAction.RecordDouble)
        scoreboard.handle(RefereeAction.RecordDouble)
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(doublesOn = false)))
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(listOf(null, 2), scoreboard.results.map { it.doubles })
    }

    @Test
    fun `a bout that has not begun keeps no result, nor one whose only entry was undone`() {
        val scoreboard = scoreboard()
        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Anna"))
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.Undo)
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(emptyList(), scoreboard.results)
    }

    @Test
    fun `a bout whose bout timer has run keeps a result with no points`() {
        val scoreboard = scoreboard()
        scoreboard.handle(RefereeAction.ToggleTimer)
        scoreboard.elapse(5.seconds)
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(listOf(mapOf(Fencer.RED to 0, Fencer.BLUE to 0)), scoreboard.results.map { it.scores })
    }

    @Test
    fun `a result keeps the name of a custom ruleset after it is renamed and deleted`() {
        val scoreboard = scoreboard(storeOutOfSimpleMode())
        val club = Ruleset("Club", listOf(3, 1), false, 2.minutes, true, 7, true)
        scoreboard.handle(RefereeAction.SaveRuleset(club))
        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        scoreboard.handle(RefereeAction.ConfirmExchange)
        scoreboard.handle(RefereeAction.NewBout)

        val saved = scoreboard.bout.customRulesets.single()
        scoreboard.handle(RefereeAction.SaveRuleset(saved.copy(label = "Renamed"), replacing = saved))
        scoreboard.handle(RefereeAction.DeleteRuleset(scoreboard.bout.customRulesets.single()))

        assertEquals(listOf("Club" to 3), scoreboard.results.map { it.ruleset to it.scores.getValue(Fencer.RED) })
    }

    @Test
    fun `results are listed newest first, and keeping the 201st drops the oldest`() {
        val scoreboard = scoreboard()
        val first = clock.now
        repeat(201) {
            clock.now += 1.minutes
            scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
            scoreboard.handle(RefereeAction.NewBout)
        }

        val results = scoreboard.results
        assertEquals(200, results.size)
        assertEquals(clock.now, results.first().kept)
        // The first bout's result is gone.
        assertEquals(first + 2.minutes, results.last().kept)
    }

    @Test
    fun `results are remembered at the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = scoreboard(store)
        scoreboard.handle(RefereeAction.NameFencer(Fencer.BLUE, "Bea Ö"))
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(scoreboard.results, scoreboard(store).results)
        assertEquals("Bea Ö", scoreboard(store).results.single().names[Fencer.BLUE])
    }

    @Test
    fun `a result list that cannot be read is no results, and the bout and the settings are still read`() {
        val bout = BoutState(Settings(pointCap = 5)).handle(RefereeAction.AwardPoint(Fencer.RED)).state
        listOf("a result of a later release", "1\t2", "x\t1\t2\t-\tPoints only\t\t").forEach { stored ->
            val scoreboard = scoreboard(InMemoryBoutStore(bout.toText(), stored))

            assertEquals(emptyList(), scoreboard.results, stored)
            assertEquals(bout, scoreboard.bout)
        }
    }

    @Test
    fun `a result line with words a later release added at its end is read, and keeping a result keeps it`() {
        val store = InMemoryBoutStore(results = "1796631577596\t2\t1\t-\tPoints only\tAnna\t\tlater word")
        val scoreboard = scoreboard(store)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(listOf(null, "Anna"), scoreboard.results.map { it.names[Fencer.RED] })
    }

    @Test
    fun `keeping or deleting a result leaves the stored bout text as it would be with no results`() {
        val kept = InMemoryBoutStore()
        // A store that forgets results: the bout text with no results.
        val forgetful = object : BoutStore by InMemoryBoutStore() {
            override fun writeResults(text: String) {}
        }
        listOf(kept, forgetful).forEach { store ->
            scoreboard(store).run {
                handle(RefereeAction.NameFencer(Fencer.RED, "Anna"))
                handle(RefereeAction.AwardPoint(Fencer.RED))
                handle(RefereeAction.NewBout)
                handle(RefereeAction.AwardPoint(Fencer.BLUE))
                results.firstOrNull()?.let(::deleteResult)
            }
        }

        assertEquals(forgetful.read(), kept.text)
    }

    @Test
    fun `deleting a result deletes that result only, and Delete all deletes every result`() {
        val scoreboard = scoreboard()
        repeat(3) { points ->
            repeat(points + 1) { scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)) }
            scoreboard.handle(RefereeAction.NewBout)
        }

        scoreboard.deleteResult(scoreboard.results[1])
        assertEquals(listOf(3, 1), scoreboard.results.map { it.scores[Fencer.RED] })

        scoreboard.deleteAllResults()
        assertEquals(emptyList(), scoreboard.results)
    }

    @Test
    fun `a result kept in one tab is not lost when another tab keeps or deletes a result`() {
        val store = InMemoryBoutStore()
        val tab = scoreboard(store)
        val otherTab = scoreboard(store)
        tab.handle(RefereeAction.AwardPoint(Fencer.RED))
        otherTab.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        tab.handle(RefereeAction.NewBout)
        otherTab.handle(RefereeAction.NewBout)
        assertEquals(2, tab.results.size)

        val red = tab.results.first { it.scores[Fencer.RED] == 1 }
        tab.deleteResult(red)
        // The question was open in both tabs: deleting it again deletes nothing more.
        otherTab.deleteResult(red)
        otherTab.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        otherTab.handle(RefereeAction.NewBout)

        assertEquals(listOf(1, 1), otherTab.results.map { it.scores[Fencer.BLUE] })
    }
}
