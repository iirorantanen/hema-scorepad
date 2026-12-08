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
    fun `each fencer's count of warnings is kept, zeros too, only with the warnings switch on in the bout`() {
        val scoreboard = scoreboard()
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(warningsOn = true)))
        scoreboard.handle(RefereeAction.SwapSides)
        scoreboard.handle(RefereeAction.RecordWarning(Fencer.RED))
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(warningsOn = false)))
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        scoreboard.handle(RefereeAction.NewBout)

        assertEquals(
            listOf(null, mapOf(Fencer.RED to 0, Fencer.BLUE to 0), mapOf(Fencer.RED to 1, Fencer.BLUE to 0)),
            scoreboard.results.map { it.warnings },
        )
    }

    @Test
    fun `the counts of warnings are stored as one word at the end of the line, after hitpoints, and a bout with warnings off as before`() {
        val store = storeOutOfSimpleMode()
        val scoreboard = scoreboard(store)
        val health = Ruleset("Health", listOf(3, 2), hitPoints = true)
        listOf(Ruleset.POINTS_ONLY, health).forEach { ruleset ->
            if (ruleset == health) scoreboard.handle(RefereeAction.SaveRuleset(health))
            listOf(false, true).forEach { warningsOn ->
                scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(ruleset = ruleset, warningsOn = warningsOn)))
                if (warningsOn) scoreboard.handle(RefereeAction.RecordWarning(Fencer.RED))
                scoreboard.handle(RefereeAction.ToggleTimer)
                scoreboard.elapse(5.seconds)
                scoreboard.handle(RefereeAction.NewBout)
            }
        }

        val kept = "${clock.now.toEpochMilliseconds()}"
        val lines = store.readResults()!!.lines()
        val health18 = "$kept\t${scoreboard.results[0].scores[Fencer.RED]}\t${scoreboard.results[0].scores[Fencer.BLUE]}\t-\tHealth\t\t"
        val points18 = "$kept\t${scoreboard.results[2].scores[Fencer.RED]}\t${scoreboard.results[2].scores[Fencer.BLUE]}\t-\tPoints only\t\t"
        assertEquals(
            listOf("$health18\thitpoints\twarnings:1,0", "$health18\thitpoints", "$points18\twarnings:1,0", points18),
            lines,
        )
        // Release 1.8 reads a line of seven words or more and leaves every later word unread.
        assertEquals(listOf(true, true, true, true), lines.map { it.split('\t').size >= 7 })
        assertEquals(
            listOf(true to true, true to false, false to true, false to false),
            scoreboard(InMemoryBoutStore(results = lines.joinToString("\n"))).results.map { it.hitPoints to (it.warnings != null) },
        )
        assertEquals(scoreboard.results, scoreboard(store).results)
    }

    @Test
    fun `a result list an earlier release saved reads back with no counts of warnings`() {
        val scoreboard = scoreboard(
            InMemoryBoutStore(results = "1796631577596\t2\t1\t3\tPoints only\tAnna\tBea\n1796631577596\t10\t7\t-\tHealth\t\t\thitpoints"),
        )

        assertEquals(listOf(null, null), scoreboard.results.map { it.warnings })
        assertEquals(listOf(false, true), scoreboard.results.map { it.hitPoints })
    }

    @Test
    fun `a warnings word that cannot be read gives no counts, and its result and the others are still read`() {
        listOf("warnings:", "warnings:1", "warnings:1,x", "warnings:1,0,2").forEach { word ->
            val scoreboard = scoreboard(InMemoryBoutStore(results = "1\t1\t2\t-\tPoints only\t\t\t$word\n2\t3\t0\t-\tPoints only\t\t\twarnings:0,1"))

            assertEquals(listOf(null, mapOf(Fencer.RED to 0, Fencer.BLUE to 1)), scoreboard.results.map { it.warnings }, word)
            assertEquals(listOf(1, 3), scoreboard.results.map { it.scores[Fencer.RED] }, word)
        }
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
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(warningsOn = true)))
        repeat(3) { points ->
            repeat(points + 1) { scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED)) }
            scoreboard.handle(RefereeAction.NewBout)
        }

        scoreboard.deleteResult(scoreboard.results[1])
        assertEquals(listOf(3, 1), scoreboard.results.map { it.scores[Fencer.RED] })
        assertEquals(listOf(0, 0), scoreboard.results.map { it.warnings?.get(Fencer.RED) })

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
