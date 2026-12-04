package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private fun name(fencer: Fencer, name: String) = RefereeAction.NameFencer(fencer, name)

class FencerNameTest {
    @Test
    fun `a bout starts with no names`() {
        assertEquals(emptyMap(), BoutState().names)
    }

    @Test
    fun `a name entered belongs to its fencer, with the spaces at either end dropped and those inside kept`() {
        val bout = BoutState().then(name(Fencer.RED, "  Anna  Maria "), name(Fencer.BLUE, "Bo"))

        assertEquals(mapOf(Fencer.RED to "Anna  Maria", Fencer.BLUE to "Bo"), bout.names)
    }

    @Test
    fun `a name of only spaces is no name, and clears the name entered before`() {
        val bout = BoutState().then(name(Fencer.RED, "Anna"), name(Fencer.RED, "   "), name(Fencer.BLUE, ""))

        assertEquals(emptyMap(), bout.names)
    }

    @Test
    fun `a name has at most 24 characters`() {
        val bout = BoutState().then(name(Fencer.RED, "x".repeat(LONGEST_NAME + 1)))

        assertEquals("x".repeat(24), bout.names[Fencer.RED])
    }

    @Test
    fun `a name cut at 24 characters keeps no half of a character written in two`() {
        val bout = BoutState().then(name(Fencer.RED, "x".repeat(23) + "🤺"), name(Fencer.BLUE, "x".repeat(22) + "🤺"))

        assertEquals("x".repeat(23), bout.names[Fencer.RED])
        assertEquals("x".repeat(22) + "🤺", bout.names[Fencer.BLUE])
    }

    @Test
    fun `a line break in a name becomes a space, so the name stays on one line`() {
        val bout = BoutState().then(name(Fencer.RED, "Anna\nMaria\tB"))

        assertEquals("Anna Maria B", bout.names[Fencer.RED])
    }

    @Test
    fun `a name entered mid-bout changes no score, point log or bout timer, and gives no signal`() {
        val bout = BoutState().then(RefereeAction.ToggleTimer).elapse(5.seconds).state.then(RefereeAction.AwardPoint(Fencer.BLUE))

        val update = bout.handle(name(Fencer.BLUE, "Bo"))

        assertEquals(bout.copy(names = mapOf(Fencer.BLUE to "Bo")), update.state)
        assertTrue(update.state.timerRunning)
        assertEquals(emptyList(), update.signals)
    }

    @Test
    fun `a name entered in a new bout leaves it not begun, so a settings change still applies to it and keeps the name`() {
        val named = BoutState().then(name(Fencer.RED, "Anna"))

        val changed = named.then(RefereeAction.ChangeSettings(Settings(boutLength = 2.minutes, ruleset = Ruleset.POINTS_ONLY)))

        assertFalse(named.begun)
        assertEquals(2.minutes, changed.timeRemaining)
        assertEquals(Settings(boutLength = 2.minutes), changed.settings)
        assertEquals(mapOf(Fencer.RED to "Anna"), changed.names)
    }

    @Test
    fun `swap sides keeps each name with its fencer`() {
        val bout = BoutState().then(name(Fencer.RED, "Anna"), name(Fencer.BLUE, "Bo"), RefereeAction.SwapSides)

        assertTrue(bout.sidesSwapped)
        assertEquals(mapOf(Fencer.RED to "Anna", Fencer.BLUE to "Bo"), bout.names)
    }

    @Test
    fun `undo leaves the names as they are, also when it takes the bout back to not begun`() {
        val bout = BoutState().then(
            name(Fencer.RED, "Anna"),
            RefereeAction.AwardPoint(Fencer.RED),
            RefereeAction.ChangeSettings(Settings(pointCap = 5)),
            name(Fencer.BLUE, "Bo"),
        )

        val undone = bout.then(RefereeAction.Undo)

        assertEquals(0, undone.score(Fencer.RED))
        assertEquals(Settings(pointCap = 5), undone.settings)
        assertEquals(mapOf(Fencer.RED to "Anna", Fencer.BLUE to "Bo"), undone.names)
    }

    @Test
    fun `new bout clears both names`() {
        val bout = BoutState().then(name(Fencer.RED, "Anna"), name(Fencer.BLUE, "Bo"), RefereeAction.AwardPoint(Fencer.RED))

        val next = bout.then(RefereeAction.NewBout)

        assertEquals(emptyMap(), next.names)
        assertEquals(0, next.score(Fencer.RED))
    }
}
