package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals

class NoVibrationNoteTest {
    @Test
    fun `the note names the device that cannot vibrate and what gives the signals in its place`() {
        assertEquals(
            "This computer cannot vibrate. Switch on the flash to see each signal; the sound gives only the last exchange, the end of the bout and the end of an injury break.",
            noVibrationNote("computer"),
        )
    }
}
