package io.github.iirorantanen.hemascorepad.bout

// The words of the point log, here so both UIs and the shared text use the same ones.

val Fencer.label: String get() = when (this) {
    Fencer.RED -> "Red"
    Fencer.BLUE -> "Blue"
}

/** Each fencer's hit, as the point log and the confirm control name them: "Red 3, Blue no hit". */
fun Map<Fencer, Int>.hitsText(): String = Fencer.entries.joinToString(", ") { "${it.label} ${this[it] ?: "no hit"}" }

/**
 * What an entry gave, without an exchange's hits: "Red", "Blue −1", "Blue +1", "Red +3, Blue +2", "No points", "Double",
 * "Double +2 each", "Red warning" or, where it cost points, "Red warning −2", or under hit points what it took: "Blue −3, Red −2" or "Double −2 each".
 */
fun LoggedPoint.label(): String = when {
    double -> when {
        points == 0 -> "Double"
        hitPointsLost.isNotEmpty() -> "Double −$points each"
        else -> "Double +$points each"
    }
    // Blue's loss first, as Red's hit took it.
    hitPointsLost.isNotEmpty() -> Fencer.entries.reversed().filter { it in hitPointsLost }.joinToString(", ") { "${it.label} −${hitPointsLost[it]}" }
    eachHitCounts -> Fencer.entries.filter { it in hits }.joinToString(", ") { "${it.label} +${hits[it]}" }
    fencer == null -> "No points"
    warning -> if (points > 0) "${fencer.label} warning −$points" else "${fencer.label} warning"
    // An exchange where the lower hit loses the difference reads as a deduction of what it took.
    deduction -> "${fencer.label} −$points"
    hits.isNotEmpty() -> "${fencer.label} +$points"
    else -> fencer.label
}

/**
 * An exchange's calls, one line each, the referee's first, then each judge's by number: "Referee: Red 3, Blue no hit",
 * "Judge 1: Red 3, Blue 2". None for an exchange confirmed with no judge connected.
 */
fun LoggedPoint.callLines(): List<String> = calls.entries.sortedBy { it.key }.map { (who, hits) ->
    "${if (who == REFEREE) "Referee" else "Judge $who"}: ${hits.hitsText()}"
}

/** The title of the point log: "Point log", or "No points yet" while it has no entry. */
val BoutState.pointLogTitle: String get() = if (log.isEmpty()) "No points yet" else "Point log"

/** The point log's control that deducts a point from [this] fencer: "Deduct from Red". */
val Fencer.deductText: String get() = "Deduct from $label"

/** The same control, as a screen reader names it: "Deduct a point from Red". */
val Fencer.deductName: String get() = "Deduct a point from $label"

/** What a deduction takes under [this] ruleset, as a half's screen reader name says it: "a point", or under hit points "a hit point". */
val Ruleset.deductedName: String get() = if (hitPoints) "a hit point" else "a point"

/** Share's screen reader name in the point log. */
const val SHARE_POINT_LOG_NAME = "Share the point log as text"

/** The point log's line once Share copied its text, where the device has no share sheet. */
const val POINT_LOG_COPIED = "The point log is copied."

/** A score as every display shows it: "3", or below 0 with the minus sign U+2212 the point log's "−1" has: "−2". */
fun scoreText(score: Int): String = if (score < 0) "−${-score}" else "$score"

/** "Red 1 – Blue 0", with [space] everywhere but after the dash. */
private fun scoreLine(red: Int, blue: Int, space: Char = ' ') = "Red$space${scoreText(red)}$space– Blue$space${scoreText(blue)}"

/** The bout timer reading an entry starts with, and two spaces, or nothing with the bout timer off. */
private fun BoutState.entryReading(entry: LoggedPoint) = if (settings.timerOn) "${reading(entry)}  " else ""

/**
 * An entry as the point log shows it: the reading, the label, and for an exchange its hits and each of its calls on
 * lines of their own, so each line stays short. A label too long for one line, as "Red +3, Blue +2", or "Blue −3, Red −2",
 * breaks after the comma, never before a "+" or "−".
 */
fun BoutState.entryText(entry: LoggedPoint): String =
    entryReading(entry) + entry.label().replace(" +", " +").replace(" −", " −") +
        (if (entry.hits.isEmpty() && entry.calls.isEmpty()) "" else "\nHits: ${entry.hits.hitsText()}") +
        entry.callLines().joinToString("") { "\n$it" }

/** The line above the entry at [place] in the point log where it is the first made in an extra time, "Extra time" or "Extra time 2", or null. */
fun BoutState.extraTimeAbove(place: Int): String? {
    val extraTime = log[place].extraTime
    val before = if (place > 0) log[place - 1].extraTime else 0
    return if (extraTime > before) extraTimeText(extraTime) else null
}

/**
 * The score after an entry, as the point log shows it beside the entry: "Red 1 – Blue 0". The no-break spaces leave the
 * space after the dash as the only place it may break.
 */
fun LoggedPoint.scoreText(): String = scoreLine(red, blue, ' ')

/**
 * The score line of a shared text, Red first, with each fencer's [score]: a named fencer keeps the colour in brackets, as
 * plain text has none and the lines below name fencers by colour, "Anna (Red) 1 – Blue 0".
 */
internal fun Map<Fencer, String>.sharedScoreLine(score: (Fencer) -> String): String =
    Fencer.entries.joinToString(" – ") { fencer -> "${if (fencer in this) "${this[fencer]} (${fencer.label})" else fencer.label} ${score(fencer)}" }

/**
 * The bout as the text the referee shares from the point log: the settings it started with, the bout length with "counted up" after it in a count-up bout, the score with each name entered, the count of
 * doubles with doubles on, each fencer's count of warnings with warnings on, then each entry still standing, oldest first, with [extraTimeAbove] on a line of its own. Hits not yet confirmed are left out.
 */
fun BoutState.shareText(): String {
    val header = listOfNotNull(
        "HEMA Scorepad — ${settings.ruleset.label}",
        // A count-up bout's readings are elapsed, so one past the bout length reads as time past it.
        (settings.boutLength.reading() + if (settings.countUpOn) " counted up" else "").takeIf { settings.timerOn },
        if (settings.ruleset.hitPoints) "hit points ${settings.pointCap}" else "point cap ${settings.pointCap}".takeIf { settings.pointCapOn },
    ).joinToString(", ")
    val entries = log.mapIndexed { place, entry ->
        // An exchange combined to no hit has its brackets too, for its calls.
        val hits = if (entry.hits.isEmpty() && entry.calls.isEmpty()) "" else " (${(listOf(entry.hits.hitsText()) + entry.callLines()).joinToString("; ")})"
        listOfNotNull(extraTimeAbove(place), "${entryReading(entry)}${entry.label()}$hits  ·  ${scoreLine(entry.red, entry.blue)}").joinToString("\n")
    }
    return (
        listOfNotNull(
            header,
            names.sharedScoreLine { scoreText(score(it)) },
            doublesLine(doubles).takeIf { settings.doublesOn },
            warningsLine(::warnings).takeIf { settings.warningsOn },
        ) +
            "" + entries
        ).joinToString("\n")
}
