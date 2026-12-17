package io.github.iirorantanen.hemascoreboard

import io.github.iirorantanen.hemascoreboard.bout.advertisedBytes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class NearbyScoreboardTest {
    @Test
    fun `a scan result with no service data is listed by its local name`() {
        val found = assertNotNull(nearbyScoreboard("mac", serviceData = null, name = "1234523"))
        assertEquals(listOf(1234, false, true, true, true), listOf(found.number, found.full, found.sameRelease, found.judges, found.spectators))

        val other = assertNotNull(nearbyScoreboard("mac", serviceData = null, name = "1234643"))
        assertEquals(listOf(false, true, true), listOf(other.sameRelease, other.judges, other.spectators))

        val full = assertNotNull(nearbyScoreboard("mac", serviceData = null, name = "1234541"))
        assertEquals(listOf(true, true, false), listOf(full.full, full.judges, full.spectators))
    }

    @Test
    fun `service data is read before the local name, and a result with neither is skipped`() {
        val found = assertNotNull(nearbyScoreboard("phone", advertisedBytes(1, 4821, judgesOn = false, spectatorsOn = true), name = "1234541"))
        assertEquals(listOf(4821, false, true, false, true), listOf(found.number, found.full, found.sameRelease, found.judges, found.spectators))

        assertNull(nearbyScoreboard("phone", serviceData = null, name = "Pixel 8"))
        assertNull(nearbyScoreboard("phone", serviceData = null, name = null))
    }
}
