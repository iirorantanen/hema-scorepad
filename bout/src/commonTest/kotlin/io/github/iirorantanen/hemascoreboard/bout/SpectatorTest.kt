package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpectatorTest {
    @Test
    fun `spectators can connect under every ruleset, and not in simple mode`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        val settings = Settings(ruleset = Ruleset.POINTS_ONLY)

        scoreboard.handle(RefereeAction.ChangeSettings(settings))
        assertTrue(scoreboard.bout.spectatorsCanConnect)

        scoreboard.handle(RefereeAction.ChangeSettings(settings.copy(ruleset = Ruleset.NORDIC_3_2)))
        assertTrue(scoreboard.bout.spectatorsCanConnect)

        scoreboard.handle(RefereeAction.ChangeSettings(settings.copy(simpleModeOn = true)))
        assertFalse(scoreboard.bout.spectatorsCanConnect)
    }

    @Test
    fun `a spectator sees a bout under Points only with its names, score, doubles, warnings and bout timer`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.POINTS_ONLY, doublesOn = true, warningsOn = true)))
        listOf(
            RefereeAction.NameFencer(Fencer.RED, "Anna"),
            RefereeAction.AwardPoint(Fencer.RED),
            RefereeAction.AwardPoint(Fencer.RED),
            RefereeAction.AwardPoint(Fencer.BLUE),
            RefereeAction.RecordDouble,
            RefereeAction.RecordWarning(Fencer.BLUE),
            RefereeAction.SwapSides,
        ).forEach { scoreboard.handle(it) }

        val spectator = checkNotNull(judgedBout(scoreboard.bout.judgeText()))

        assertEquals(mapOf(Fencer.RED to "Anna"), spectator.names)
        assertEquals(scoreboard.bout.score(Fencer.RED), spectator.score(Fencer.RED))
        assertEquals(scoreboard.bout.score(Fencer.BLUE), spectator.score(Fencer.BLUE))
        assertEquals(1, spectator.doubles)
        assertEquals(1, spectator.warnings(Fencer.BLUE))
        assertEquals(scoreboard.bout.timeRemaining.reading(), spectator.timeRemaining.reading())
        assertTrue(spectator.sidesSwapped)
        assertEquals(scoreboard.bout.settings, spectator.settings)
    }

    @Test
    fun `a spectator's lines while not following name the scoreboard's number`() {
        assertEquals("Looking for scoreboard 4821", lookingText(4821))
        assertEquals("Scoreboard 4821 not found", notFoundText(4821))
        assertEquals("Join scoreboard 4821 again", joinAgainName(4821))
        assertEquals("Scoreboard 4821", scoreboardText(4821))
        assertEquals("Follow scoreboard 4821", joinScoreboardName("Follow", 4821))
    }

    @Test
    fun `a short value, or one of another link version, reads as a different release`() {
        val bytes = advertisedBytes(judges = 2, number = 4821, judgesOn = false, spectatorsOn = true)

        assertEquals(Advertised(JUDGE_LINK_VERSION, judges = 2, number = 4821, judgesOn = false, spectatorsOn = true), readSameRelease(bytes))
        assertNull(readSameRelease(bytes.copyOf(4)))
        assertNull(readSameRelease(ByteArray(0)))
        assertNull(readSameRelease(bytes.copyOf().also { it[0] = (JUDGE_LINK_VERSION + 1).toByte() }))
    }
}
