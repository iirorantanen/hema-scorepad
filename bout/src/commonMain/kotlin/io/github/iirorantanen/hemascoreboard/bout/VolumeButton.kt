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

/**
 * A key of a clicker, page turner or keyboard, named by the side of the display whose half it stands for: Page Up and the
 * left arrow key are LEFT, Page Down and the right arrow key RIGHT.
 */
enum class ClickerKey { LEFT, RIGHT }

/** Whether the clicker keys score at the moment: with the clicker switch on, and not under a ruleset with hits. */
val BoutState.clickerScores: Boolean get() = settings.clickerOn && settings.ruleset.hits.isEmpty()

/**
 * The fencer whose half the clicker key stands for at the moment, or null while the clicker keys do not score. A clicker
 * is not attached to the device, so the key goes by the side of the display, whatever the rotation.
 */
fun BoutState.fencerFor(key: ClickerKey): Fencer? {
    if (!clickerScores) return null
    return if ((key == ClickerKey.LEFT) != sidesSwapped) Fencer.RED else Fencer.BLUE
}

/**
 * A key of a clicker or keyboard that acts as a tap on a control does, once, when it goes down, under every ruleset, named
 * as on the keyboard: F5, Escape, B and the full stop are the timer keys, which tap the bout timer, and Backspace taps
 * Undo. Space is none.
 */
enum class TapKey { F5, ESCAPE, B, FULL_STOP, BACKSPACE }

/**
 * What a press of the key does at the moment, or null while it keeps its usual meaning: with the clicker switch on, under
 * every ruleset and with or without Shift held, the tap on the bout timer, or for Backspace the undo. Pressed with Ctrl,
 * Alt or Meta held ([ctrlAltOrMeta]) it keeps its usual meaning. A press acts once, when the key goes down, and while this
 * gives an action the scoreboard takes the key, also where the action does nothing.
 */
fun BoutState.actionFor(key: TapKey, ctrlAltOrMeta: Boolean): RefereeAction? = when (key) {
    TapKey.F5, TapKey.ESCAPE, TapKey.B, TapKey.FULL_STOP -> RefereeAction.ToggleTimer
    TapKey.BACKSPACE -> RefereeAction.Undo
}.takeIf { settings.clickerOn && !ctrlAltOrMeta }

/** The Clicker switch's line in the settings. */
const val CLICKER_LINE = "Page Up and Page Down, or the arrow keys, score under a ruleset without hits. F5, Escape, B or the full stop starts and pauses the bout timer. Backspace undoes."
