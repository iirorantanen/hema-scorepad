package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

private fun Scoreboard.change(changed: Settings.() -> Settings) = handle(RefereeAction.ChangeSettings(bout.nextSettings.changed()))

/** My name, the name of the phone's own a judge's device sends the scoreboard it judges. */
class MyNameTest {
    @Test
    fun `My name is empty on a new install`() {
        assertEquals("", Scoreboard(InMemoryBoutStore()) {}.bout.nextSettings.myName)
    }

    @Test
    fun `My name drops spaces at either end, a name of only spaces is no name, and a name is at most 16 characters`() {
        val scoreboard = Scoreboard(InMemoryBoutStore()) {}

        assertEquals("Anna", scoreboard.change { copy(myName = "  Anna ") }.nextSettings.myName)
        assertEquals("", scoreboard.change { copy(myName = "   ") }.nextSettings.myName)
        assertEquals("Annabella Marian", scoreboard.change { copy(myName = "Annabella Mariana Smith") }.nextSettings.myName)
    }

    @Test
    fun `My name comes back at the next launch`() {
        val store = InMemoryBoutStore()
        Scoreboard(store) {}.change { copy(myName = "Anna Virtanen") }

        assertEquals("Anna Virtanen", Scoreboard(store) {}.bout.nextSettings.myName)
    }

    @Test
    fun `My name stays through simple mode switched on and off, a new bout and a bout under way`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.change { copy(myName = "Anna", simpleModeOn = true) }
        scoreboard.change { copy(simpleModeOn = false) }
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.BLUE))

        assertEquals("Anna", scoreboard.bout.nextSettings.myName)
        assertEquals("Anna", Scoreboard(store) {}.bout.nextSettings.myName)
    }

    @Test
    fun `My name can be changed while a pool is open`() {
        val scoreboard = Scoreboard(InMemoryBoutStore(BoutState().toText())) {}
        scoreboard.startPool(listOf("Bea", "Cat", "Dan"))

        assertEquals("Anna", scoreboard.change { copy(myName = "Anna") }.nextSettings.myName)
    }

    @Test
    fun `My name goes nowhere in the bout a spectator's device is sent, the stored pool or the kept results`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.change { copy(myName = "Anna", simpleModeOn = false, ruleset = Ruleset.NORDIC_3_2) }

        assertFalse("Anna" in scoreboard.bout.judgeText())

        scoreboard.handle(RefereeAction.EnterHit(Fencer.RED, 3))
        scoreboard.handle(RefereeAction.ConfirmExchange)
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.startPool(listOf("Bea", "Cat", "Dan"))

        assertFalse("Anna" in store.results.orEmpty())
        assertFalse("Anna" in store.pool.orEmpty())
        assertEquals(1, scoreboard.results.size)
    }
}
