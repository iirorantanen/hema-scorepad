package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals

// The display's rotation as Android numbers it.
private const val PORTRAIT = 0
private const val TOP_END_AT_LEFT = 1
private const val TOP_END_AT_RIGHT = 3

class VolumeButtonTest {
    private val on = BoutState(Settings(volumeButtonsOn = true))
    private val swapped = on.handle(RefereeAction.SwapSides).state

    @Test
    fun `in portrait volume up stands for the half on the left side and volume down for the half on the right side`() {
        assertEquals(Fencer.RED, on.fencerFor(VolumeButton.UP, PORTRAIT))
        assertEquals(Fencer.BLUE, on.fencerFor(VolumeButton.DOWN, PORTRAIT))
    }

    @Test
    fun `in landscape the volume button nearer the left end of the display stands for the half on the left side`() {
        assertEquals(Fencer.RED, on.fencerFor(VolumeButton.UP, TOP_END_AT_LEFT))
        assertEquals(Fencer.BLUE, on.fencerFor(VolumeButton.DOWN, TOP_END_AT_LEFT))
        assertEquals(Fencer.BLUE, on.fencerFor(VolumeButton.UP, TOP_END_AT_RIGHT))
        assertEquals(Fencer.RED, on.fencerFor(VolumeButton.DOWN, TOP_END_AT_RIGHT))
    }

    @Test
    fun `after swap sides each volume button stands for the other fencer`() {
        assertEquals(Fencer.BLUE, swapped.fencerFor(VolumeButton.UP, PORTRAIT))
        assertEquals(Fencer.RED, swapped.fencerFor(VolumeButton.DOWN, PORTRAIT))
        assertEquals(Fencer.BLUE, swapped.fencerFor(VolumeButton.UP, TOP_END_AT_LEFT))
        assertEquals(Fencer.RED, swapped.fencerFor(VolumeButton.DOWN, TOP_END_AT_LEFT))
        assertEquals(Fencer.RED, swapped.fencerFor(VolumeButton.UP, TOP_END_AT_RIGHT))
        assertEquals(Fencer.BLUE, swapped.fencerFor(VolumeButton.DOWN, TOP_END_AT_RIGHT))
    }

    @Test
    fun `with the volume buttons switch off a volume button stands for no fencer`() {
        VolumeButton.entries.forEach { assertEquals(null, BoutState().fencerFor(it, PORTRAIT)) }
    }

    @Test
    fun `under Nordic 3-2 a volume button stands for no fencer, and a ruleset chosen during a bout waits until that bout is over or undone`() {
        val nordic = BoutState(Settings(ruleset = Ruleset.NORDIC_3_2, volumeButtonsOn = true))
        val chosenDuring = on.handle(RefereeAction.AwardPoint(Fencer.RED)).state
            .handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, volumeButtonsOn = true))).state

        VolumeButton.entries.forEach { assertEquals(null, nordic.fencerFor(it, PORTRAIT)) }
        assertEquals(Fencer.RED, chosenDuring.fencerFor(VolumeButton.UP, PORTRAIT))
        assertEquals(null, chosenDuring.handle(RefereeAction.NewBout).state.fencerFor(VolumeButton.UP, PORTRAIT))
        // Undo leaves the bout not begun, so the ruleset chosen during it applies.
        assertEquals(null, chosenDuring.handle(RefereeAction.Undo).state.fencerFor(VolumeButton.UP, PORTRAIT))
    }
}
