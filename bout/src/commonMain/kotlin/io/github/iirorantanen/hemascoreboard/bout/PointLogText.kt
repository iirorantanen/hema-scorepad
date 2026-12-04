package io.github.iirorantanen.hemascoreboard.bout

// The words of the point log, here so both UIs and the shared text use the same ones.

val Fencer.label: String get() = when (this) {
    Fencer.RED -> "Red"
    Fencer.BLUE -> "Blue"
}

val Ruleset.label: String get() = when (this) {
    Ruleset.POINTS_ONLY -> "Points only"
    Ruleset.NORDIC_3_2 -> "Nordic 3–2"
}

/** Each fencer's hit, as the point log and the confirm control name them: "Red 3, Blue no hit". */
fun Map<Fencer, Int>.hitsText(): String = Fencer.entries.joinToString(", ") { "${it.label} ${this[it] ?: "no hit"}" }

/** What an entry gave, without an exchange's hits: "Red", "Blue −1", "Blue +1", "No points" or "Double". */
fun LoggedPoint.label(): String = when {
    double -> "Double"
    fencer == null -> "No points"
    deduction -> "${fencer.label} −1"
    hits.isNotEmpty() -> "${fencer.label} +$points"
    else -> fencer.label
}

private fun scoreLine(red: Int, blue: Int) = "Red $red – Blue $blue"

/**
 * The bout as the text the referee shares from the point log: the settings it started with, the score, the count of
 * doubles with doubles on, then each entry still standing, oldest first. Hits not yet confirmed are left out.
 */
fun BoutState.shareText(): String {
    val header = listOfNotNull(
        "HEMA Scorepad — ${settings.ruleset.label}",
        settings.boutLength.reading().takeIf { settings.timerOn },
        "point cap ${settings.pointCap}".takeIf { settings.pointCapOn },
    ).joinToString(", ")
    val entries = log.map { entry ->
        val hits = if (entry.hits.isEmpty()) "" else " (${entry.hits.hitsText()})"
        val reading = if (settings.timerOn) "${entry.timeRemaining.reading()}  " else ""
        "$reading${entry.label()}$hits  ·  ${scoreLine(entry.red, entry.blue)}"
    }
    return (
        listOfNotNull(header, scoreLine(score(Fencer.RED), score(Fencer.BLUE)), "Doubles: $doubles".takeIf { settings.doublesOn }) +
            "" + entries
        ).joinToString("\n")
}
