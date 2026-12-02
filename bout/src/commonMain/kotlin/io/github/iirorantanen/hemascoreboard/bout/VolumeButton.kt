package io.github.iirorantanen.hemascoreboard.bout

/** One of the two volume buttons, named by what it does to the volume. */
enum class VolumeButton { UP, DOWN }

/** Whether the volume buttons score at the moment: with the volume buttons switch on, and not under a ruleset with hits. */
val BoutState.volumeButtonsScore: Boolean get() = settings.volumeButtonsOn && settings.ruleset.hits.isEmpty()

/**
 * The fencer whose half the volume button stands for at the moment, or null while the volume buttons do not score.
 * The button nearer the left end of the display stands for the half on the left side. In portrait, where one button
 * is above the other, volume up does.
 * [rotation] is the display's rotation as Android numbers it: 0 in the device's natural orientation, 1 with the
 * device's top end at the left of the display, 2 upside down and 3 with the top end at the right.
 */
fun BoutState.fencerFor(button: VolumeButton, rotation: Int): Fencer? {
    if (!volumeButtonsScore) return null
    // shortcut: assumes a phone, with volume up nearer the top end of the device in its natural orientation. A device
    // built otherwise can have left and right reversed in landscape; upgrade when the scoreboard can know where a
    // device's volume buttons are, or gets a setting for it.
    val onLeft = (button == VolumeButton.UP) != (rotation == 3)
    return if (onLeft != sidesSwapped) Fencer.RED else Fencer.BLUE
}
