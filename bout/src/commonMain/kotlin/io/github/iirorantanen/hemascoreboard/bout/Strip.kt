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
