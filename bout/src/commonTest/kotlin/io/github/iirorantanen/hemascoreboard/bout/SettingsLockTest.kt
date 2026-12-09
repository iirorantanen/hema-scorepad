package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class SettingsLockTest {
    private val names = listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Filip")
    private val other = Ruleset("Other")
    private val kept = Ruleset("Kept")

    // A scoreboard with the custom rulesets [other] and [kept], [kept] chosen, and a pool or a tournament of 2 pools open from [pools] 1 or 2.
    private fun scoreboard(pools: Int = 0) = Scoreboard(InMemoryBoutStore()) {}.apply {
        handle(RefereeAction.SaveRuleset(other))
        handle(RefereeAction.SaveRuleset(kept))
        if (pools > 0) startPool(names, pools)
    }

    // Every setting changed from what [scoreboard] starts with.
    private val changed = Settings(
        boutLength = 2.minutes, timerOn = false, pointCap = 7, pointCapOn = false, ruleset = Ruleset.NORDIC_3_2,
        flashOn = true, volumeButtonsOn = true, doublesOn = true, soundOn = true, theme = Theme.LIGHT, warningsOn = true,
        simpleModeOn = false, pauseOn = true, countUpOn = true, clickerOn = true,
    )

    // [changed] with the settings a pool fixes as they were at its start.
    private val underPool = changed.copy(
        boutLength = Settings().boutLength,
        timerOn = true,
        pointCap = Settings().pointCap,
        pointCapOn = true,
        ruleset = kept,
        doublesOn = false,
        simpleModeOn = true,
    )

    private fun Scoreboard.changeEverything() {
        handle(RefereeAction.SaveRuleset(Ruleset("Mine")))
        handle(RefereeAction.SaveRuleset(other.copy(label = "Edited"), replacing = other))
        handle(RefereeAction.DeleteRuleset(kept))
        handle(RefereeAction.AddSharedRuleset(Ruleset("Shared").sharedText()))
        // Twice: a ruleset chosen anew brings its own bout length and point cap, and the second change sets them.
        repeat(2) { handle(RefereeAction.ChangeSettings(changed)) }
    }

    @Test
    fun `with no pool open no setting is fixed and custom rulesets can be saved, edited and deleted`() {
        val scoreboard = scoreboard()
        assertFalse(scoreboard.settingsFixed)

        scoreboard.changeEverything()

        assertEquals(changed, scoreboard.bout.nextSettings)
        assertEquals(listOf("Edited", "Mine", "Shared"), scoreboard.bout.customRulesets.map { it.label })
    }

    @Test
    fun `while a pool or a tournament is open simple mode, the ruleset, the bout length, the point cap, doubles and saving, editing or deleting a custom ruleset are fixed, and the rest is not`() {
        listOf(1, 2).forEach { pools ->
            val scoreboard = scoreboard(pools)
            assertTrue(scoreboard.settingsFixed, "$pools pools")

            scoreboard.changeEverything()

            // Count up, the warnings switch, the flash, the sound, the volume buttons, the clicker, the pause switch and the theme change; Add shared ruleset adds.
            assertEquals(underPool, scoreboard.bout.nextSettings, "$pools pools")
            assertEquals(listOf("Other", "Kept", "Shared"), scoreboard.bout.customRulesets.map { it.label }, "$pools pools")
        }
    }

    @Test
    fun `the note under the Bout heading says when a change applies`() {
        val plain = scoreboard()
        assertNull(plain.settingsNote)
        plain.handle(RefereeAction.AwardPoint(Fencer.RED))
        assertEquals("Applies from the next new bout.", plain.settingsNote)

        val pool = scoreboard(1)
        assertEquals("Fixed for the pool until it ends.", pool.settingsNote)
        pool.handle(RefereeAction.AwardPoint(Fencer.RED))
        assertEquals("Fixed for the pool until it ends.", pool.settingsNote)

        val tournament = scoreboard(2)
        assertEquals("Fixed for the tournament until it ends.", tournament.settingsNote)
        tournament.handle(RefereeAction.AwardPoint(Fencer.RED))
        assertEquals("Fixed for the tournament until it ends.", tournament.settingsNote)
    }

    @Test
    fun `the names can be changed with no pool and with a plain bout during a pool, and not with a pool bout on the scoreboard`() {
        assertFalse(scoreboard().namesFixed)
        assertFalse(scoreboard(1).namesFixed)
        assertTrue(scoreboard(1).apply { openPoolBout(0) }.namesFixed)
        assertTrue(scoreboard(2).apply { openPoolBout(0, pool = 1) }.namesFixed)

        val plainDuringPool = scoreboard(1)
        plainDuringPool.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
        assertEquals("Zed", plainDuringPool.bout.names[Fencer.RED])
        val poolBout = scoreboard(2).apply { openPoolBout(0, pool = 1) }
        val name = poolBout.bout.names[Fencer.RED]
        poolBout.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
        assertEquals(name, poolBout.bout.names[Fencer.RED])
    }
}
