package io.github.iirorantanen.hemascoreboard

import kotlin.test.Test
import kotlin.test.assertEquals

// Runs once per build type, so in both editions and both test builds.
class EditionTest {
    @Test
    fun theEditionValueNamesTheEditionOfTheApplicationId() {
        val play = BuildConfig.APPLICATION_ID.startsWith("io.github.iirorantanen.hemascoreboard.play")
        assertEquals(play, BuildConfig.PLAY_EDITION, BuildConfig.APPLICATION_ID)
    }
}
