package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private val pointsOnly = BoutState(Settings(warningsOn = true))
private val nordic = BoutState(Settings(ruleset = Ruleset.NORDIC_3_2, warningsOn = true))

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private fun warn(fencer: Fencer) = RefereeAction.RecordWarning(fencer)

class WarningTest {
    @Test
    fun `the warnings switch is off until the referee switches it on, and with it off a warning records nothing`() {
        assertFalse(Scoreboard(InMemoryBoutStore()) {}.bout.settings.warningsOn)

        assertEquals(BoutUpdate(BoutState(), emptyList()), BoutState().handle(warn(Fencer.RED)))
    }

    @Test
    fun `a warning raises that fencer's count and stands in the point log with the reading and an unchanged score, with no signal`() {
        val bout = pointsOnly.then(RefereeAction.ToggleTimer).elapse(5.seconds).state.then(RefereeAction.AwardPoint(Fencer.BLUE))

        val update = bout.handle(warn(Fencer.RED))

        assertEquals(1, update.state.warnings(Fencer.RED))
        assertEquals(0, update.state.warnings(Fencer.BLUE))
        assertEquals(0, update.state.score(Fencer.RED))
        assertEquals(1, update.state.score(Fencer.BLUE))
        assertEquals(LoggedPoint(Fencer.RED, 2.minutes + 55.seconds, 0, 1, points = 0, warning = true), update.state.log.last())
        assertEquals("Red warning", update.state.log.last().label())
        assertEquals(emptyList(), update.signals)
        assertTrue(update.state.timerRunning)
    }

    @Test
    fun `a warning leaves the hits entered and not confirmed`() {
        val bout = nordic.then(RefereeAction.EnterHit(Fencer.RED, 3))

        val warned = bout.handle(warn(Fencer.BLUE)).state

        assertEquals(mapOf(Fencer.RED to 3), warned.hits)
        assertEquals(1, warned.warnings(Fencer.BLUE))
        assertEquals("Blue warning", warned.log.single().label())
    }

    @Test
    fun `a warning can be recorded after the point cap has ended the bout`() {
        val ended = BoutState(Settings(pointCap = 1, warningsOn = true)).then(RefereeAction.AwardPoint(Fencer.RED))

        val update = ended.handle(warn(Fencer.RED))

        assertEquals(1, update.state.warnings(Fencer.RED))
        assertEquals(1, update.state.score(Fencer.RED))
        assertEquals(emptyList(), update.signals)
    }

    @Test
    fun `undo takes back the last warning and lowers that count, and undoing the only one leaves the bout not begun`() {
        val bout = pointsOnly.then(warn(Fencer.RED), warn(Fencer.BLUE))

        val once = bout.handle(RefereeAction.Undo)
        val twice = once.state.handle(RefereeAction.Undo)

        assertEquals(1, once.state.warnings(Fencer.RED))
        assertEquals(0, once.state.warnings(Fencer.BLUE))
        assertEquals(emptyList(), once.signals)
        assertEquals(0, twice.state.warnings(Fencer.RED))
        assertFalse(twice.state.begun)
    }

    @Test
    fun `a bout with only a warning has begun, New bout clears the counts and keeps its result, which holds them`() {
        val store = InMemoryBoutStore()
        val clock = object : kotlin.time.Clock {
            override fun now() = Instant.fromEpochMilliseconds(0)
        }
        val scoreboard = Scoreboard(store, clock) {}
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(warningsOn = true)))
        scoreboard.handle(warn(Fencer.RED))

        assertTrue(scoreboard.bout.begun)
        val next = scoreboard.handle(RefereeAction.NewBout)

        assertEquals(0, next.warnings(Fencer.RED))
        assertEquals(emptyList(), next.log)
        assertEquals(listOf(Result(emptyMap(), mapOf(Fencer.RED to 0, Fencer.BLUE to 0), null, Ruleset.POINTS_ONLY.label, Instant.fromEpochMilliseconds(0), warnings = mapOf(Fencer.RED to 1, Fencer.BLUE to 0))), scoreboard.results)
    }

    @Test
    fun `the warnings switch changed during a begun bout applies from the next new bout, and a ruleset choice leaves it`() {
        val begun = BoutState().then(RefereeAction.AwardPoint(Fencer.RED))

        val switched = begun.then(RefereeAction.ChangeSettings(begun.nextSettings.copy(warningsOn = true)))
        val rulesetChosen = switched.then(RefereeAction.ChangeSettings(switched.nextSettings.copy(ruleset = Ruleset.NORDIC_3_2)))
        val saved = rulesetChosen.then(RefereeAction.SaveRuleset(Ruleset("Counter", pointCap = 15)))
        val deleted = saved.then(RefereeAction.DeleteRuleset(saved.nextSettings.ruleset))
        val next = deleted.then(RefereeAction.NewBout)

        assertFalse(switched.settings.warningsOn)
        assertEquals(switched, switched.handle(warn(Fencer.RED)).state)
        assertTrue(deleted.nextSettings.warningsOn)
        assertTrue(next.settings.warningsOn)
        assertTrue(next.then(RefereeAction.NewBout).settings.warningsOn)
    }

    @Test
    fun `the shared text counts the warnings after the doubles and lists each warning`() {
        val bout = BoutState(Settings(doublesOn = true, warningsOn = true)).then(RefereeAction.ToggleTimer)
            .elapse(65.seconds).state.then(RefereeAction.AwardPoint(Fencer.RED), warn(Fencer.RED), RefereeAction.RecordDouble, warn(Fencer.BLUE))

        assertEquals(
            """
            HEMA Scorepad — Points only, 3:00, point cap 10
            Red 1 – Blue 0
            Doubles: 1
            Warnings: Red 1, Blue 1

            1:55  Red  ·  Red 1 – Blue 0
            1:55  Red warning  ·  Red 1 – Blue 0
            1:55  Double  ·  Red 1 – Blue 0
            1:55  Blue warning  ·  Red 1 – Blue 0
            """.trimIndent(),
            bout.shareText(),
        )
    }

    @Test
    fun `with warnings off the shared text has no warnings line`() {
        assertFalse(BoutState().shareText().contains("Warnings"))
    }

    @Test
    fun `the warnings and the warnings switch come back at the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(warningsOn = true)))
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        scoreboard.handle(warn(Fencer.BLUE))

        val back = Scoreboard(store) {}.bout

        assertTrue(back.settings.warningsOn)
        assertTrue(back.nextSettings.warningsOn)
        assertEquals(1, back.warnings(Fencer.BLUE))
        assertEquals(LoggedPoint(Fencer.BLUE, 3.minutes, 0, 1, points = 0, warning = true), back.log.last())
    }

    @Test
    fun `a bout stored by v1_8 is brought back with warnings off and no warnings`() {
        // Written by v1.8, with the sound switch, the theme and names, and with no warnings switch.
        val stored = "180000000000 true 10 true POINTS_ONLY false false true false STANDARD\n" +
            "180000000000 true 10 true POINTS_ONLY false false true false STANDARD\n" +
            "170000000000 false false\nRED 175000000000 1 0\nname RED Anna"

        val bout = Scoreboard(InMemoryBoutStore(stored)) {}.bout

        assertEquals(
            BoutState(
                settings = Settings(doublesOn = true),
                log = listOf(LoggedPoint(Fencer.RED, 2.minutes + 55.seconds, 1, 0)),
                timeRemaining = 2.minutes + 50.seconds,
                names = mapOf(Fencer.RED to "Anna"),
            ),
            bout,
        )
        assertFalse(bout.settings.warningsOn)
        assertEquals(0, bout.warnings(Fencer.RED))
    }

    @Test
    fun `settings with a custom ruleset come back with the warnings switch`() {
        val store = storeOutOfSimpleMode()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.SaveRuleset(Ruleset("Counter", pointCap = 15)))
        scoreboard.handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(warningsOn = true)))

        assertTrue(Scoreboard(store) {}.bout.settings.warningsOn)
    }
}
