package io.github.iirorantanen.hemascoreboard.browser

import io.github.iirorantanen.hemascoreboard.bout.BoutState
import io.github.iirorantanen.hemascoreboard.bout.Fencer
import io.github.iirorantanen.hemascoreboard.bout.Ruleset
import io.github.iirorantanen.hemascoreboard.bout.STRIP_DISCONNECTED_TEXT
import io.github.iirorantanen.hemascoreboard.bout.Settings
import kotlin.js.Date
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the filming screen draws of the scoreboard followed. What the strip holds of a bout is the bout module's StripTest. */
class FilmTest {
    private val bout = BoutState(Settings(ruleset = Ruleset.NORDIC_3_2, timerOn = false))

    @Test
    fun theStripShowsTheBoutFollowedAndSwapFlipsIt() {
        val (strip, line) = stripShown(Following(7, bout), flipped = false)
        assertEquals(listOf(Fencer.RED, Fencer.BLUE), listOf(strip!!.left.fencer, strip.right.fencer))
        assertEquals(null, line)
        assertEquals(Fencer.BLUE, stripShown(Following(7, bout), flipped = true).first!!.left.fencer)
    }

    @Test
    fun theStripReadsScoreboardDisconnectedWhileTheScoreboardIsNotFollowed() {
        assertEquals(null to STRIP_DISCONNECTED_TEXT, stripShown(Following(7, bout, away = "Disconnected"), flipped = false))
    }

    @Test
    fun nothingIsDrawnBeforeTheFirstBoutArrives() {
        assertEquals(null to null, stripShown(Following(7), flipped = false))
    }

    @Test
    fun aVideoIsNamedForTheMomentFilmingStarted() {
        assertEquals("HEMA Scorepad 2026-12-10 14.05.33.mp4", videoName(Date(2026, 11, 10, 14, 5, 33, 0), "mp4"))
    }
}
