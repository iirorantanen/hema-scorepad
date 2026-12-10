package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val fourOne = Ruleset("Four one", hits = listOf(4, 1), boutLength = 2.minutes, pointCap = 7)
private val eachCounts = Ruleset("Each counts", hits = listOf(3, 2), eachHitCounts = true, pointCap = 5)
private val counter = Ruleset("Counter", timerOn = false, pointCap = 15)

/** A bout with the ruleset saved as a new custom ruleset, which chooses it. */
private fun saved(ruleset: Ruleset, bout: BoutState = BoutState()) = bout.handle(RefereeAction.SaveRuleset(ruleset)).state

/** Enters each hit, as taps on the zones, then confirms the exchange. */
private fun BoutState.exchange(vararg hits: Pair<Fencer, Int>): BoutUpdate =
    hits.fold(this) { bout, (fencer, hit) -> bout.handle(RefereeAction.EnterHit(fencer, hit)).state }
        .handle(RefereeAction.ConfirmExchange)

class CustomRulesetTest {
    @Test
    fun `a new ruleset saved before the bout has begun is listed after the built-in ones, chosen, and its defaults apply at once`() {
        val bout = saved(fourOne)

        assertEquals(listOf(Ruleset.POINTS_ONLY, Ruleset.NORDIC_3_2, fourOne), bout.rulesets)
        assertEquals(Settings(boutLength = 2.minutes, pointCap = 7, ruleset = fourOne), bout.settings)
        assertEquals(bout.settings, bout.nextSettings)
        assertEquals(2.minutes, bout.timeRemaining)
    }

    @Test
    fun `a new ruleset saved during a bout is chosen from the next new bout`() {
        val begun = BoutState().handle(RefereeAction.AwardPoint(Fencer.RED)).state

        val bout = saved(fourOne, begun)

        assertEquals(Settings(), bout.settings)
        assertEquals(1, bout.score(Fencer.RED))
        assertEquals(Settings(boutLength = 2.minutes, pointCap = 7, ruleset = fourOne), bout.handle(RefereeAction.NewBout).state.settings)
    }

    @Test
    fun `custom rulesets stay in the order created`() {
        assertEquals(listOf(fourOne, eachCounts, counter), saved(counter, saved(eachCounts, saved(fourOne))).customRulesets)
    }

    @Test
    fun `a name is required and unique among all rulesets, the built-in ones included, and a name that cannot be saved saves nothing`() {
        val bout = saved(fourOne)

        assertEquals("Name the ruleset", bout.rulesetNameProblem("", editing = null))
        assertEquals("Name the ruleset", bout.rulesetNameProblem("   ", editing = null))
        assertEquals("A ruleset of this name exists", bout.rulesetNameProblem("Nordic 3–2", editing = null))
        assertEquals("A ruleset of this name exists", bout.rulesetNameProblem(" Four one ", editing = null))
        assertNull(bout.rulesetNameProblem("Four one", editing = fourOne))
        assertNull(bout.rulesetNameProblem("Five", editing = null))
        assertEquals(bout, bout.handle(RefereeAction.SaveRuleset(eachCounts.copy(label = "Points only"))).state)
        assertEquals(bout, bout.handle(RefereeAction.SaveRuleset(eachCounts.copy(label = " "))).state)
    }

    @Test
    fun `a name is saved without the spaces at either end and cut at 24 characters`() {
        val bout = saved(fourOne.copy(label = "  A very long ruleset name indeed "))

        assertEquals("A very long ruleset name", bout.customRulesets.single().label)
        assertEquals("A very long ruleset name", bout.settings.ruleset.label)
    }

    @Test
    fun `hit values are saved highest first, and more than three, a repeated one or one outside 1 to 9 saves nothing`() {
        assertEquals(listOf(9, 5, 1), saved(fourOne.copy(hits = listOf(1, 9, 5))).settings.ruleset.hits)
        listOf(listOf(4, 3, 2, 1), listOf(3, 3), listOf(10), listOf(0)).forEach { hits ->
            assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(fourOne.copy(hits = hits))).state)
        }
    }

    @Test
    fun `a bout length below 0_30 or a point cap below 1 saves nothing`() {
        assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(fourOne.copy(boutLength = 29.seconds))).state)
        assertEquals(BoutState(), BoutState().handle(RefereeAction.SaveRuleset(fourOne.copy(pointCap = 0))).state)
    }

    @Test
    fun `a stored custom ruleset that cannot be read is dropped, and the rest are kept`() {
        val text = BoutState(customRulesets = listOf(fourOne, counter)).toText().replace("Counter", "%20Counter")

        val bout = Scoreboard(InMemoryBoutStore(text)) {}.bout

        assertEquals(listOf(fourOne), bout.customRulesets)
        assertEquals(Settings(), bout.settings)
    }

    @Test
    fun `stepping a hit value skips a value another hit has and stops at 1 and 9`() {
        assertEquals(listOf(4, 2), listOf(3, 2).stepHit(3, up = true))
        assertEquals(listOf(3, 1), listOf(3, 2).stepHit(2, up = false))
        assertEquals(listOf(4, 3), listOf(3, 2).stepHit(2, up = true))
        assertEquals(listOf(4, 2), listOf(4, 3).stepHit(3, up = false))
        assertEquals(listOf(9, 8), listOf(9, 8).stepHit(8, up = true))
        assertEquals(listOf(9, 8), listOf(9, 8).stepHit(9, up = true))
        assertEquals(listOf(2, 1), listOf(2, 1).stepHit(1, up = false))
        assertEquals(listOf(2, 1), listOf(2, 1).stepHit(2, up = false))
    }

    @Test
    fun `an added hit value is the highest free one below the lowest, or else the lowest free one`() {
        assertEquals(listOf(3, 2, 1), listOf(3, 2).addHit())
        assertEquals(listOf(2, 1), listOf(1).addHit())
        assertEquals(listOf(3, 2, 1), listOf(2, 1).addHit())
    }

    @Test
    fun `the editor's bout length steps by 30 seconds down to 0_30, and its point cap by one down to 1`() {
        val ruleset = Ruleset("R", boutLength = 1.minutes, pointCap = 2)

        assertEquals(30.seconds, ruleset.stepped(boutLengthSteps = -1).boutLength)
        assertEquals(30.seconds, ruleset.stepped(boutLengthSteps = -2).boutLength)
        assertEquals(90.seconds, ruleset.stepped(boutLengthSteps = 1).boutLength)
        assertEquals(1, ruleset.stepped(pointCapSteps = -1).pointCap)
        assertEquals(1, ruleset.stepped(pointCapSteps = -2).pointCap)
        assertEquals(3, ruleset.stepped(pointCapSteps = 1).pointCap)
    }

    @Test
    fun `under higher hit minus lower, hits 4 and 1 give Red 3 for Red 4 against Blue 1, and nothing for equal hits`() {
        val bout = saved(fourOne)

        val update = bout.exchange(Fencer.RED to 4, Fencer.BLUE to 1)
        val equal = bout.exchange(Fencer.RED to 1, Fencer.BLUE to 1)

        assertEquals(3, update.state.score(Fencer.RED))
        assertEquals(0, update.state.score(Fencer.BLUE))
        assertEquals(listOf(Signal.RED_POINT), update.signals)
        assertEquals("Red +3", update.state.log.single().label())
        assertEquals(0, equal.state.score(Fencer.RED) + equal.state.score(Fencer.BLUE))
        assertEquals("No points", equal.state.log.single().label())
    }

    @Test
    fun `under each fencer's hit counts, 3 against 2 gives Red 3 and Blue 2, Red's signal then Blue's, and one entry that one undo takes back`() {
        val update = saved(eachCounts).exchange(Fencer.BLUE to 2, Fencer.RED to 3)

        assertEquals(3, update.state.score(Fencer.RED))
        assertEquals(2, update.state.score(Fencer.BLUE))
        assertEquals(listOf(Signal.RED_POINT, Signal.BLUE_POINT), update.signals)
        assertEquals("Red +3, Blue +2", update.state.log.single().label())
        val undone = update.state.handle(RefereeAction.Undo).state
        assertEquals(emptyList(), undone.log)
        assertEquals(0, undone.score(Fencer.RED) + undone.score(Fencer.BLUE))
    }

    @Test
    fun `under each fencer's hit counts, equal hits give both their hit, and one fencer's hit alone reads as today`() {
        val bout = saved(eachCounts)

        val equal = bout.exchange(Fencer.RED to 2, Fencer.BLUE to 2)
        val alone = bout.exchange(Fencer.BLUE to 3)

        assertEquals(listOf(2, 2), Fencer.entries.map { equal.state.score(it) })
        assertEquals("Red +2, Blue +2", equal.state.log.single().label())
        assertEquals(listOf(Signal.BLUE_POINT), alone.signals)
        assertEquals("Blue +3", alone.state.log.single().label())
    }

    @Test
    fun `under each way the bout ends when a score reaches or passes the point cap, both may pass it, and no hit is entered after`() {
        // A point cap of 5: 4 and then 4 against 1 takes Red past it, and a second 3 against 3 takes both past it.
        val higher = saved(fourOne.copy(pointCap = 5)).handle(RefereeAction.ToggleTimer).state
        val passed = higher.exchange(Fencer.RED to 4).state.exchange(Fencer.RED to 4, Fencer.BLUE to 1)
        val each = saved(eachCounts).handle(RefereeAction.ToggleTimer).state
        val bothPass = each.exchange(Fencer.RED to 3, Fencer.BLUE to 3).state.exchange(Fencer.RED to 3, Fencer.BLUE to 3)

        assertEquals(7, passed.state.score(Fencer.RED))
        assertEquals(listOf(Signal.RED_POINT, Signal.END_OF_BOUT), passed.signals)
        assertEquals(false, passed.state.timerRunning)
        assertEquals(listOf(6, 6), Fencer.entries.map { bothPass.state.score(it) })
        assertEquals(listOf(Signal.RED_POINT, Signal.BLUE_POINT, Signal.END_OF_BOUT), bothPass.signals)
        assertEquals(bothPass.state, bothPass.state.handle(RefereeAction.EnterHit(Fencer.RED, 2)).state)
    }

    @Test
    fun `a custom ruleset with points entered directly scores as Points only, the volume buttons included`() {
        val bout = saved(counter).handle(RefereeAction.ChangeSettings(saved(counter).nextSettings.copy(volumeButtonsOn = true))).state

        val update = bout.handle(RefereeAction.AwardPoint(Fencer.BLUE))

        assertEquals(1, update.state.score(Fencer.BLUE))
        assertEquals(listOf(Signal.BLUE_POINT), update.signals)
        assertEquals("Blue", update.state.log.single().label())
        assertEquals(Fencer.RED, bout.fencerFor(VolumeButton.UP, rotation = 0))
        assertEquals(bout, bout.handle(RefereeAction.EnterHit(Fencer.RED, 3)).state)
    }

    @Test
    fun `a custom ruleset with three hit values has three zones per half, highest first`() {
        val bout = saved(fourOne.copy(hits = listOf(2, 5, 8)))

        assertEquals(listOf(8, 5, 2), bout.settings.ruleset.hits)
        assertEquals(mapOf(Fencer.RED to 2), bout.handle(RefereeAction.EnterHit(Fencer.RED, 2)).state.hits)
    }

    @Test
    fun `custom rulesets and the chosen one are remembered after a relaunch, and the next new bout keeps them`() {
        val store = storeOutOfSimpleMode()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.SaveRuleset(fourOne.copy(label = "Two  spaces 100%")))
        scoreboard.handle(RefereeAction.SaveRuleset(counter))
        scoreboard.handle(RefereeAction.SaveRuleset(eachCounts))
        val saved = listOf(fourOne.copy(label = "Two  spaces 100%"), counter, eachCounts)

        val nextLaunch = Scoreboard(store) {}

        assertEquals(saved, nextLaunch.bout.customRulesets)
        assertEquals(eachCounts, nextLaunch.bout.settings.ruleset)
        // The count of exchanges, which a change of scoring moves on for the judges' devices, is not written out.
        assertEquals(scoreboard.bout.copy(exchange = 0), nextLaunch.bout)
        assertEquals(saved, nextLaunch.handle(RefereeAction.NewBout).customRulesets)
    }

    @Test
    fun `an edited ruleset keeps its place in the order created`() {
        val bout = saved(counter, saved(eachCounts, saved(fourOne)))
            .let { it.handle(RefereeAction.ChangeSettings(it.nextSettings.copy(ruleset = eachCounts))).state }
        val edited = eachCounts.copy(label = "Renamed")

        assertEquals(listOf(fourOne, edited, counter), bout.handle(RefereeAction.SaveRuleset(edited, replacing = eachCounts)).state.customRulesets)
    }

    @Test
    fun `editing the ruleset of a bout in progress changes nothing in that bout, and the edit is chosen from the next new bout`() {
        val begun = saved(fourOne).exchange(Fencer.RED to 4).state
        val edited = fourOne.copy(label = "Renamed", hits = listOf(5, 1), pointCap = 9)

        val bout = begun.handle(RefereeAction.SaveRuleset(edited, replacing = fourOne)).state

        assertEquals(begun.settings, bout.settings)
        assertEquals(begun.log, bout.log)
        assertEquals(listOf(edited), bout.customRulesets)
        assertEquals(Settings(boutLength = 2.minutes, pointCap = 9, ruleset = edited), bout.nextSettings)
        assertEquals(bout.nextSettings, bout.handle(RefereeAction.NewBout).state.settings)
    }

    @Test
    fun `saving an edit to the chosen ruleset counts as choosing it again, so its defaults apply at once before the bout has begun`() {
        val changed = saved(fourOne).let { it.handle(RefereeAction.ChangeSettings(it.nextSettings.copy(pointCap = 12))).state }

        val bout = changed.handle(RefereeAction.SaveRuleset(fourOne, replacing = fourOne)).state

        assertEquals(7, bout.settings.pointCap)
        assertEquals(listOf(fourOne), bout.customRulesets)
    }

    @Test
    fun `before the bout has begun, the hits entered stay across an edit that scores as before, and clear after one that does not`() {
        val entered = saved(fourOne).handle(RefereeAction.EnterHit(Fencer.RED, 4)).state

        val renamed = entered.handle(RefereeAction.SaveRuleset(fourOne.copy(label = "Renamed", pointCap = 9), replacing = fourOne)).state
        val rescored = entered.handle(RefereeAction.SaveRuleset(fourOne.copy(eachHitCounts = true), replacing = fourOne)).state

        assertEquals(mapOf(Fencer.RED to 4), renamed.hits)
        assertEquals(9, renamed.settings.pointCap)
        assertEquals(emptyMap(), rescored.hits)
    }

    @Test
    fun `a stored bout under a deleted and a renamed ruleset reads back with its name and point log whole`() {
        val store = storeOutOfSimpleMode()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.SaveRuleset(eachCounts))
        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        scoreboard.handle(RefereeAction.EnterHit(Fencer.BLUE, 2))
        scoreboard.handle(RefereeAction.ConfirmExchange)
        scoreboard.handle(RefereeAction.DeleteRuleset(eachCounts))

        val nextLaunch = Scoreboard(store) {}

        assertEquals(emptyList(), nextLaunch.bout.customRulesets)
        assertEquals("Each counts", nextLaunch.bout.settings.ruleset.label)
        assertEquals(listOf("Red +3, Blue +2"), nextLaunch.bout.log.map { it.label() })
        assertEquals(scoreboard.bout.log, nextLaunch.bout.log)
        assertEquals(listOf(3, 2), Fencer.entries.map { nextLaunch.bout.score(it) })
    }

    @Test
    fun `deleting the chosen ruleset during a bout keeps the bout and chooses Points only with its defaults for the next new bout`() {
        val begun = saved(fourOne).exchange(Fencer.RED to 4).state

        val bout = begun.handle(RefereeAction.DeleteRuleset(fourOne)).state

        assertEquals(begun.settings, bout.settings)
        assertEquals(begun.log, bout.log)
        assertEquals(emptyList(), bout.customRulesets)
        assertEquals(Settings(), bout.nextSettings)
    }

    @Test
    fun `deleting the chosen ruleset before the bout has begun chooses Points only with its defaults at once`() {
        val bout = saved(fourOne).handle(RefereeAction.DeleteRuleset(fourOne)).state

        assertEquals(Settings(), bout.settings)
        assertEquals(3.minutes, bout.timeRemaining)
    }

    @Test
    fun `deleting a ruleset not chosen keeps the chosen one`() {
        val bout = saved(eachCounts, saved(fourOne)).handle(RefereeAction.DeleteRuleset(fourOne)).state

        assertEquals(listOf(eachCounts), bout.customRulesets)
        assertEquals(eachCounts, bout.nextSettings.ruleset)
    }

    @Test
    fun `the built-in rulesets cannot be edited or deleted`() {
        val bout = saved(fourOne)

        assertEquals(bout, bout.handle(RefereeAction.SaveRuleset(fourOne.copy(label = "Mine"), replacing = Ruleset.NORDIC_3_2)).state)
        assertEquals(bout, bout.handle(RefereeAction.DeleteRuleset(Ruleset.POINTS_ONLY)).state)
        assertEquals(bout, bout.handle(RefereeAction.DeleteRuleset(Ruleset.NORDIC_3_2)).state)
    }

    @Test
    fun `the shared text names a custom ruleset in its first line and logs an exchange that gave both fencers points`() {
        val bout = saved(eachCounts).exchange(Fencer.RED to 3, Fencer.BLUE to 2).state

        assertEquals(
            """
            HEMA Scorepad — Each counts, 3:00, point cap 5
            Red 3 – Blue 2

            3:00  Red +3, Blue +2 (Red 3, Blue 2)  ·  Red 3 – Blue 2
            """.trimIndent(),
            bout.shareText(),
        )
    }
}
