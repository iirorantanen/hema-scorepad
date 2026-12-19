package io.github.iirorantanen.hemascoreboard.desktop

import io.github.iirorantanen.hemascoreboard.bout.BoutState
import io.github.iirorantanen.hemascoreboard.bout.ClickerKey
import io.github.iirorantanen.hemascoreboard.bout.Fencer
import io.github.iirorantanen.hemascoreboard.bout.RefereeAction
import io.github.iirorantanen.hemascoreboard.bout.Ruleset
import io.github.iirorantanen.hemascoreboard.bout.Settings
import io.github.iirorantanen.hemascoreboard.bout.TimerKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ClickerKeysTest {
    private val actions = mutableListOf<RefereeAction>()
    private var bout = BoutState(Settings(clickerOn = true))
    private var dialogOpen = false

    // A hold time of 500 ms, as the half's.
    private fun TestScope.keys() = ClickerKeys(backgroundScope, holdMillis = 500, { bout }, { dialogOpen }, actions::add)

    @Test
    fun `a press awards a point to the fencer on that side when the key is released`() = runTest {
        val keys = keys()
        assertTrue(keys.down(ClickerKey.LEFT, modified = false))
        advanceTimeBy(100)
        assertEquals(emptyList(), actions)
        assertTrue(keys.up(ClickerKey.LEFT))
        advanceTimeBy(1000)
        assertEquals(listOf<RefereeAction>(RefereeAction.AwardPoint(Fencer.RED)), actions)
    }

    @Test
    fun `a hold deducts one point with the key still down and its release awards nothing`() = runTest {
        val keys = keys()
        keys.down(ClickerKey.RIGHT, modified = false)
        advanceTimeBy(501)
        assertEquals(listOf<RefereeAction>(RefereeAction.DeductPoint(Fencer.BLUE)), actions)
        advanceTimeBy(3000)
        keys.up(ClickerKey.RIGHT)
        advanceTimeBy(1000)
        assertEquals(listOf<RefereeAction>(RefereeAction.DeductPoint(Fencer.BLUE)), actions)
    }

    @Test
    fun `a held key that repeats its press deducts once`() = runTest {
        val keys = keys()
        keys.down(ClickerKey.LEFT, modified = false)
        repeat(40) {
            advanceTimeBy(30)
            assertTrue(keys.down(ClickerKey.LEFT, modified = false))
        }
        keys.up(ClickerKey.LEFT)
        advanceTimeBy(1000)
        assertEquals(listOf<RefereeAction>(RefereeAction.DeductPoint(Fencer.RED)), actions)
    }

    @Test
    fun `a held key that repeats as a release and a press at once, as on Linux, deducts once`() = runTest {
        val keys = keys()
        keys.down(ClickerKey.LEFT, modified = false)
        advanceTimeBy(300)
        repeat(40) {
            keys.up(ClickerKey.LEFT)
            keys.down(ClickerKey.LEFT, modified = false)
            advanceTimeBy(30)
        }
        keys.up(ClickerKey.LEFT)
        advanceTimeBy(1000)
        assertEquals(listOf<RefereeAction>(RefereeAction.DeductPoint(Fencer.RED)), actions)
    }

    @Test
    fun `each key counts on its own`() = runTest {
        val keys = keys()
        keys.down(ClickerKey.LEFT, modified = false)
        advanceTimeBy(400)
        keys.down(ClickerKey.RIGHT, modified = false)
        advanceTimeBy(50)
        keys.up(ClickerKey.RIGHT)
        advanceTimeBy(100)
        keys.up(ClickerKey.LEFT)
        advanceTimeBy(1000)
        assertEquals(listOf(RefereeAction.AwardPoint(Fencer.BLUE), RefereeAction.DeductPoint(Fencer.RED)), actions)
    }

    @Test
    fun `while the keys do not score they keep their usual meaning`() = runTest {
        val keys = keys()
        assertFalse(keys.down(ClickerKey.LEFT, modified = true))
        assertFalse(keys.up(ClickerKey.LEFT))
        dialogOpen = true
        assertFalse(keys.down(ClickerKey.LEFT, modified = false))
        assertFalse(keys.down(TimerKey.ESCAPE, modified = false))
        dialogOpen = false
        bout = BoutState(Settings(clickerOn = true, ruleset = Ruleset.NORDIC_3_2))
        assertFalse(keys.down(ClickerKey.LEFT, modified = false))
        bout = BoutState(Settings(clickerOn = false))
        assertFalse(keys.down(ClickerKey.LEFT, modified = false))
        assertFalse(keys.down(TimerKey.F5, modified = false))
        advanceTimeBy(1000)
        assertEquals(emptyList(), actions)
    }

    @Test
    fun `a timer key starts and pauses the bout timer once when it goes down`() = runTest {
        val keys = keys()
        assertTrue(keys.down(TimerKey.F5, modified = false))
        assertEquals(listOf<RefereeAction>(RefereeAction.ToggleTimer), actions)
        // Its repeats, of either kind, and its release do nothing.
        advanceTimeBy(600)
        assertTrue(keys.down(TimerKey.F5, modified = false))
        assertTrue(keys.up(TimerKey.F5))
        assertTrue(keys.down(TimerKey.F5, modified = false))
        advanceTimeBy(30)
        assertTrue(keys.up(TimerKey.F5))
        advanceTimeBy(1000)
        assertEquals(listOf<RefereeAction>(RefereeAction.ToggleTimer), actions)
        // The next press acts again, under a ruleset with hits too.
        bout = BoutState(Settings(clickerOn = true, ruleset = Ruleset.NORDIC_3_2))
        assertTrue(keys.down(TimerKey.B, modified = false))
        assertEquals(2, actions.size)
        assertFalse(keys.down(TimerKey.FULL_STOP, modified = true))
    }

    @Test
    fun `Backspace held down undoes once, also where it repeats as a release and a press at once, as on Linux`() = runTest {
        val keys = keys()
        assertTrue(keys.down(TimerKey.BACKSPACE, modified = false))
        repeat(40) {
            advanceTimeBy(30)
            assertTrue(keys.up(TimerKey.BACKSPACE))
            assertTrue(keys.down(TimerKey.BACKSPACE, modified = false))
            assertTrue(keys.down(TimerKey.BACKSPACE, modified = false))
        }
        assertTrue(keys.up(TimerKey.BACKSPACE))
        advanceTimeBy(1000)
        assertEquals(listOf<RefereeAction>(RefereeAction.Undo), actions)
        // With a dialog open it keeps its usual meaning, so a text field deletes a character.
        dialogOpen = true
        assertFalse(keys.down(TimerKey.BACKSPACE, modified = false))
        assertEquals(1, actions.size)
    }

    @Test
    fun `a key down when another window takes the focus does nothing more`() = runTest {
        val keys = keys()
        keys.down(ClickerKey.LEFT, modified = false)
        advanceTimeBy(100)
        keys.clear()
        advanceTimeBy(1000)
        assertFalse(keys.up(ClickerKey.LEFT))
        advanceTimeBy(1000)
        assertEquals(emptyList(), actions)
    }

    @Test
    fun `a held key that closed a dialog does not go on to start the bout timer`() = runTest {
        val keys = keys()
        dialogOpen = true
        assertFalse(keys.down(TimerKey.ESCAPE, modified = false))
        // The dialog closes, and the key repeats, as presses and as a release and a press at once.
        dialogOpen = false
        advanceTimeBy(500)
        assertFalse(keys.down(TimerKey.ESCAPE, modified = false))
        assertFalse(keys.up(TimerKey.ESCAPE))
        assertFalse(keys.down(TimerKey.ESCAPE, modified = false))
        advanceTimeBy(30)
        assertFalse(keys.up(TimerKey.ESCAPE))
        advanceTimeBy(1000)
        assertEquals(emptyList(), actions)
        // Released, the key starts the bout timer at its next press.
        assertTrue(keys.down(TimerKey.ESCAPE, modified = false))
        assertEquals(listOf<RefereeAction>(RefereeAction.ToggleTimer), actions)
    }

    @Test
    fun `a scoring key pressed with Ctrl stays its usual self after Ctrl is released first`() = runTest {
        val keys = keys()
        assertFalse(keys.down(ClickerKey.LEFT, modified = true))
        advanceTimeBy(300)
        assertFalse(keys.down(ClickerKey.LEFT, modified = false))
        advanceTimeBy(1000)
        assertFalse(keys.up(ClickerKey.LEFT))
        advanceTimeBy(1000)
        assertEquals(emptyList(), actions)
    }
}
