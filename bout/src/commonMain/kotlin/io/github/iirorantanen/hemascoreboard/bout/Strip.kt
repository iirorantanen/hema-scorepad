package io.github.iirorantanen.hemascoreboard.bout

/** One fencer's end of the [Strip]: the [name] entered, or else the word Red or Blue, and the [score] as its half shows it. */
data class StripSide(val fencer: Fencer, val name: String, val score: String)

/** The strip a video shows the bout by (GLOSSARY.md): the fencer on the [left], the bout timer's reading while the bout has a length, and the fencer on the [right]. */
data class Strip(val left: StripSide, val timer: String?, val right: StripSide)

/** The strip of this bout, in its side arrangement, or [flipped] the other way round, as the filming phone's Swap leaves it. */
fun BoutState.strip(flipped: Boolean = false): Strip {
    val (left, right) = (if (sidesSwapped != flipped) Fencer.entries.reversed() else Fencer.entries).map { StripSide(it, names[it] ?: it.label, scoreText(score(it))) }
    return Strip(left, reading(timeRemaining).takeIf { settings.timerOn }, right)
}

/** What the strip reads in place of the names, the scores and the bout timer while the filming phone does not follow the scoreboard. */
const val STRIP_DISCONNECTED_TEXT = "Scoreboard disconnected"

/** The file name of a video begun at [moment], written as "2026-12-10 14.05.33", with the [extension] of its kind. */
fun videoFileName(moment: String, extension: String) = "HEMA Scorepad $moment.$extension"

/** The settings' control that finds a scoreboard to film, its name for a screen reader, and the line under it. */
const val FILM_A_BOUT = "Film a bout"
const val FILM_A_BOUT_NAME = "Find a scoreboard to film"
const val FILM_A_BOUT_LINE = "Films the bout with the score."

/** The filming screen's controls, each with its name for a screen reader. */
const val START_FILMING = "Start filming"
const val START_FILMING_NAME = "Start filming the bout"
const val STOP_FILMING = "Stop filming"
const val STOP_FILMING_NAME = "Stop filming and keep the video"
const val SWAP_STRIP_NAME = "Swap the strip's sides"

/** The filming screen's picture as a screen reader names it, and what shows at its top edge while a video runs. */
const val CAMERA_PICTURE_NAME = "The camera's picture"
const val FILMING_MARK = "● REC"
