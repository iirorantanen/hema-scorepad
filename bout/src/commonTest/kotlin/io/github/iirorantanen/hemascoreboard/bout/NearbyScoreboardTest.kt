package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NearbyScoreboardTest {
    @Test
    fun `the five bytes a scoreboard advertises read back as its number, link version, count of judges and roles`() {
        val bytes = advertisedBytes(judges = 3, number = 4821, judgesOn = true, spectatorsOn = false)

        assertEquals(Advertised(version = JUDGE_LINK_VERSION, judges = 3, number = 4821, judgesOn = true, spectatorsOn = false), readAdvertised(bytes))
        assertNull(judgeProblem(bytes, rejoining = false))
    }

    @Test
    fun `a short value or another link version is a different release`() {
        assertEquals(DIFFERENT_RELEASE_TEXT, judgeProblem(byteArrayOf(), rejoining = false))
        assertEquals(DIFFERENT_RELEASE_TEXT, judgeProblem(byteArrayOf(JUDGE_LINK_VERSION.toByte(), 0, 18), rejoining = false))
        assertEquals(DIFFERENT_RELEASE_TEXT, judgeProblem(advertisedBytes(1, 4821, judgesOn = true, spectatorsOn = true).copyOf(4), rejoining = false))
        val other = advertisedBytes(judges = 0, number = 4821, judgesOn = true, spectatorsOn = true).also { it[0] = (JUDGE_LINK_VERSION + 1).toByte() }
        assertEquals(DIFFERENT_RELEASE_TEXT, judgeProblem(other, rejoining = true))
    }

    @Test
    fun `a scoreboard with Judges off, or four judges holding a place on a first join, takes no judge`() {
        assertEquals("Scoreboard 4821 has Judges off", judgeProblem(advertisedBytes(0, 4821, judgesOn = false, spectatorsOn = true), rejoining = false))
        val full = advertisedBytes(MAX_JUDGES, 4821, judgesOn = true, spectatorsOn = false)
        assertEquals(JUDGES_FULL_LINE, judgeProblem(full, rejoining = false))
        // Joining again, the scoreboard may still hold this judge's place.
        assertNull(judgeProblem(full, rejoining = true))
    }

    @Test
    fun `a number above 255 keeps its bytes unsigned`() {
        assertEquals(9999, readAdvertised(advertisedBytes(judges = 4, number = 9999, judgesOn = true, spectatorsOn = true))?.number)
    }

    @Test
    fun `four bytes, with no roles byte, read as neither Judges nor Spectators on`() {
        val read = checkNotNull(readAdvertised(advertisedBytes(judges = 1, number = 1234, judgesOn = true, spectatorsOn = true).copyOf(4)))

        assertEquals(1234, read.number)
        assertEquals(false, read.judgesOn)
        assertEquals(false, read.spectatorsOn)
    }

    @Test
    fun `the local name a scoreboard advertises reads back as its number, link version, count of judges and roles`() {
        assertEquals("1234523", advertisedName(judges = 2, number = 1234, judgesOn = true, spectatorsOn = true))
        assertEquals(Advertised(version = 5, judges = 2, number = 1234, judgesOn = true, spectatorsOn = true), readAdvertisedName("1234523"))
        for ((judgesOn, spectatorsOn) in listOf(false to false, true to false, false to true, true to true)) {
            val name = advertisedName(judges = 3, number = 4821, judgesOn, spectatorsOn)
            assertEquals(Advertised(JUDGE_LINK_VERSION, judges = 3, number = 4821, judgesOn, spectatorsOn), readAdvertisedName(name))
        }
    }

    @Test
    fun `the digits between the number and the last two of a local name are the link version`() {
        assertEquals(Advertised(version = 10, judges = 2, number = 1234, judgesOn = true, spectatorsOn = true), readAdvertisedName("12341023"))
    }

    @Test
    fun `a local name that is not seven or more decimal digits, or whose version does not fit an Int, tells of no scoreboard`() {
        for (name in listOf("", "123452", "1234a23", "1234 523", "Pixel 8", "１２３４５２３", "1234999999999923")) assertNull(readAdvertisedName(name), name)
    }

    @Test
    fun `the joined line says why the judge does not follow, the code to wait under, or the scoreboard and its referee`() {
        assertEquals("Judging scoreboard 4821", joinedText(4821, away = null, code = null, refereeName = null))
        assertEquals("Judging scoreboard 4821, refereed by Anna", joinedText(4821, away = null, code = null, refereeName = "Anna"))
        assertEquals("Waiting for the referee · Code 37", joinedText(4821, away = null, code = 37, refereeName = null))
        assertEquals("Looking for scoreboard 4821", joinedText(4821, away = lookingText(4821), code = null, refereeName = "Anna"))
        assertEquals("Scoreboard 4821 not found", joinedText(4821, away = notFoundText(4821), code = null, refereeName = null))
        assertEquals("Join scoreboard 4821 again", joinAgainName(4821))
    }
}
