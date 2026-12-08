package io.github.iirorantanen.hemascoreboard.bout

// The words of the pool and of Results, here so both UIs use the same ones.

/** The bout at [place] in the bout order, as its accessible names give it: "Anna against Bertil". */
fun Pool.pairText(place: Int): String = order[place].let { "${it.getValue(Fencer.RED)} against ${it.getValue(Fencer.BLUE)}" }

/** The recorded score of the bout at [place]: "4–2", or "4–2, lost by both" for a bout [Pool.lostByBoth]; null when none is recorded. */
fun Pool.recordedText(place: Int): String? = scores[place]?.let { score ->
    Fencer.entries.joinToString("–") { "${score.getValue(it)}" } + if (place in lostByBoth) ", lost by both" else ""
}

/** The line under the bout on the scoreboard in the bout order: "On the scoreboard: 1–0". */
fun BoutState.onScoreboardText(): String = "On the scoreboard: " + Fencer.entries.joinToString("–") { "${score(it)}" }

/**
 * The body of the "Record the score?" question for a pool bout, which has both names: "Anna 1 – Bertil 0", and a line
 * more when the bout ended at the double limit.
 */
fun BoutState.recordText(): String =
    Fencer.entries.joinToString(" – ") { "${names.getValue(it)} ${score(it)}" } + if (reachedDoubleLimit) DOUBLE_LIMIT_NOTE else ""

/**
 * The body of the "Delete the recorded score?" question for the bout at [place], as [recordText] words it from the
 * recorded score: "Anna 1 – Bertil 0", with a line more for each withdrawn fencer whose bouts would then stop counting.
 */
fun Pool.deleteText(place: Int): String = scores.getValue(place).let { score ->
    Fencer.entries.joinToString(" – ") { "${order[place].getValue(it)} ${score.getValue(it)}" } +
        (if (place in lostByBoth) DOUBLE_LIMIT_NOTE else "") +
        order[place].values.filter { it in withdrawn }.joinToString("") { "\nNone of $it's bouts will count." }
}

/** [fencer]'s name in the result, or their colour when none was entered: "Anna", "Blue". */
fun Result.nameText(fencer: Fencer): String = names[fencer] ?: fencer.label

/** [fencer]'s score in the result: "3", or "3 hit points left" for a result with hit points. */
fun Result.scoreText(fencer: Fencer): String = "${scores.getValue(fencer)}" + if (hitPoints) " hit points left" else ""

/** "Doubles: 2", or null for a result that kept no count of doubles. */
fun Result.doublesText(): String? = doubles?.let(::doublesLine)

/** Each fencer's count of warnings, Red first: "Warnings: Red 0, Blue 1", or null for a result that kept none. */
fun Result.warningsText(): String? = warnings?.let { counts -> warningsLine(counts::getValue) }

internal fun doublesLine(doubles: Int) = "Doubles: $doubles"

internal fun warningsLine(count: (Fencer) -> Int) = "Warnings: ${Fencer.entries.joinToString(", ") { "${it.label} ${count(it)}" }}"
