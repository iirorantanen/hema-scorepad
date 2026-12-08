package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

private val counter = Ruleset("Counter", timerOn = false, pointCap = 15)

class ThemeTest {
    @Test
    fun `the theme is Standard until the referee chooses another`() {
        assertEquals(Theme.STANDARD, BoutState().settings.theme)
        assertEquals(Theme.STANDARD, Scoreboard(InMemoryBoutStore()) {}.bout.settings.theme)
    }

    @Test
    fun `the theme chosen during a bout applies at once, and a ruleset choice and a new bout leave it`() {
        val during = BoutState().handle(RefereeAction.AwardPoint(Fencer.RED)).state
            .handle(RefereeAction.ChangeSettings(Settings(pointCap = 5))).state

        val chosen = during.handle(RefereeAction.ChangeSettings(during.nextSettings.copy(theme = Theme.LIGHT))).state
        val rulesetChosen = chosen.handle(RefereeAction.ChangeSettings(chosen.nextSettings.copy(ruleset = Ruleset.NORDIC_3_2))).state
        val next = rulesetChosen.handle(RefereeAction.NewBout).state

        assertEquals(Settings(theme = Theme.LIGHT), chosen.settings)
        assertEquals(Settings(pointCap = 5, theme = Theme.LIGHT), chosen.nextSettings)
        assertEquals(1, chosen.score(Fencer.RED))
        assertEquals(Theme.LIGHT, rulesetChosen.settings.theme)
        assertEquals(Settings(ruleset = Ruleset.NORDIC_3_2, theme = Theme.LIGHT), next.settings)
    }

    @Test
    fun `undo after a theme change during a bout leaves the theme`() {
        val chosen = BoutState().handle(RefereeAction.AwardPoint(Fencer.RED)).state
            .handle(RefereeAction.ChangeSettings(Settings(theme = Theme.FENCER_COLOURS))).state

        val undone = chosen.handle(RefereeAction.Undo).state

        assertEquals(Settings(theme = Theme.FENCER_COLOURS), undone.settings)
        assertEquals(0, undone.score(Fencer.RED))
    }

    @Test
    fun `saving and deleting a custom ruleset leave the theme`() {
        val themed = BoutState().handle(RefereeAction.ChangeSettings(Settings(theme = Theme.FENCER_COLOURS))).state

        val saved = themed.handle(RefereeAction.SaveRuleset(counter)).state
        val deleted = saved.handle(RefereeAction.DeleteRuleset(saved.settings.ruleset)).state

        assertEquals(Theme.FENCER_COLOURS, saved.settings.theme)
        assertEquals(Theme.FENCER_COLOURS, deleted.settings.theme)
        assertEquals(Ruleset.POINTS_ONLY, deleted.settings.ruleset)
    }

    @Test
    fun `the theme chosen during a bout comes back at the next launch, with a built-in and with a custom ruleset`() {
        for (ruleset in listOf(Ruleset.POINTS_ONLY, counter)) {
            val store = storeOutOfSimpleMode()
            val scoreboard = Scoreboard(store) {}
            scoreboard.handle(RefereeAction.SaveRuleset(counter))
            scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(ruleset = ruleset)))
            scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
            scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(theme = Theme.LIGHT)))

            val nextLaunch = Scoreboard(store) {}

            assertEquals(Theme.LIGHT, nextLaunch.bout.settings.theme)
            assertEquals(Theme.LIGHT, nextLaunch.bout.nextSettings.theme)
            assertEquals(ruleset, nextLaunch.bout.settings.ruleset)
            assertEquals(listOf(counter), nextLaunch.bout.customRulesets)
            assertEquals(1, nextLaunch.bout.score(Fencer.BLUE))
        }
    }

    @Test
    fun `settings stored by v1_6 come back as Standard, with every other setting as before`() {
        // Written by v1.6 and v1.7, with no sound switch and no theme.
        val stored = "120000000000 false 5 true NORDIC_3_2 true true true\n180000000000 true 10 false POINTS_ONLY false false true\n" +
            "120000000000 false false"

        val bout = Scoreboard(InMemoryBoutStore(stored)) {}.bout

        assertEquals(
            Settings(boutLength = 2.minutes, timerOn = false, pointCap = 5, ruleset = Ruleset.NORDIC_3_2, flashOn = true, volumeButtonsOn = true, doublesOn = true),
            bout.settings,
        )
        assertEquals(Settings(pointCapOn = false, doublesOn = true), bout.nextSettings)
        assertEquals(Theme.STANDARD, bout.settings.theme)
    }

    @Test
    fun `settings with a custom ruleset and no theme come back as Standard, with the custom ruleset`() {
        // As written before themes, after v1.7: the custom ruleset's words follow the sound switch, and no theme follows them.
        val stored = "180000000000 false 15 true CUSTOM true false false true - false 180000000000 false 15 true Counter\n" +
            "180000000000 false 15 true CUSTOM true false false true - false 180000000000 false 15 true Counter\n" +
            "180000000000 false false\nruleset - false 180000000000 false 15 true Counter"

        val bout = Scoreboard(InMemoryBoutStore(stored)) {}.bout

        assertEquals(Settings(timerOn = false, pointCap = 15, ruleset = counter, flashOn = true, soundOn = true), bout.settings)
        assertEquals(bout.settings, bout.nextSettings)
        assertEquals(listOf(counter), bout.customRulesets)
    }
}
