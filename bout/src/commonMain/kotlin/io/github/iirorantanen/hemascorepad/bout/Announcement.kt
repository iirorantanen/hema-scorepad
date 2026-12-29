package io.github.iirorantanen.hemascorepad.bout

// The words of an announcement, here so both versions tell a screen reader the same thing. Fencers by colour, Red first.

/** What [entry] did: "Red gains a point", "Blue loses a point", "Red gains 3 points, Blue gains 1 point", "No points", "Double". */
private fun BoutState.said(entry: LoggedPoint): String {
    val unit = if (settings.ruleset.hitPoints) "hit point" else "point"
    fun points(count: Int) = if (count == 1) "1 $unit" else "$count ${unit}s"
    val fencer = entry.fencer
    return when {
        entry.double -> when {
            entry.points == 0 -> "Double"
            entry.hitPointsLost.isNotEmpty() -> "Double, each loses ${points(entry.points)}"
            else -> "Double, each gains ${points(entry.points)}"
        }
        // Blue's loss first, as the point log has it.
        entry.hitPointsLost.isNotEmpty() -> Fencer.entries.reversed().filter { it in entry.hitPointsLost }.joinToString(", ") { "${it.label} loses ${points(entry.hitPointsLost.getValue(it))}" }
        entry.eachHitCounts -> Fencer.entries.filter { it in entry.hits }.joinToString(", ") { "${it.label} gains ${points(entry.hits.getValue(it))}" }
        fencer == null -> "No points"
        entry.warning -> when (entry.points) {
            0 -> "${fencer.label} warning"
            1 -> "${fencer.label} warning, loses a $unit"
            else -> "${fencer.label} warning, loses ${points(entry.points)}"
        }
        // An exchange where the lower hit loses the difference says the count, as an exchange does.
        entry.deduction -> if (entry.hits.isEmpty()) "${fencer.label} loses a $unit" else "${fencer.label} loses ${points(entry.points)}"
        entry.hits.isNotEmpty() -> "${fencer.label} gains ${points(entry.points)}"
        else -> "${fencer.label} gains a point"
    }
}

/** The score after [entry], or for a double the count of doubles, after the score where it gave points. */
private fun BoutState.tally(entry: LoggedPoint): String {
    val score = Fencer.entries.joinToString(", ") { "${it.label} ${scoreText(score(it))}" }
    return when {
        !entry.double -> score
        entry.points == 0 -> "Doubles: $doubles"
        else -> "$score. Doubles: $doubles"
    }
}

/**
 * What a screen reader is told after [action] took this bout to [update], or null for nothing: a point, a deduction, an
 * exchange, a double or a warning that cost points, then the score, and what ended the bout; or what undo took back, then the score.
 */
internal fun BoutState.announcement(action: RefereeAction, update: BoutUpdate): String? {
    val after = update.state
    return when (action) {
        is RefereeAction.AwardPoint, is RefereeAction.DeductPoint, RefereeAction.ConfirmExchange, RefereeAction.RecordDouble, is RefereeAction.RecordWarning -> {
            // A tap or hold that changes nothing adds no entry.
            if (after.log.size == log.size) return null
            val entry = after.log.last()
            val ends = Signal.END_OF_BOUT in update.signals
            // A warning that takes nothing is not announced, unless it ends the bout.
            if (entry.warning && entry.points == 0 && !ends) return null
            val ended = when {
                !ends -> null
                // Also where the same warning took the last hit point.
                entry.warning && after.reachedWarningLimit(entry.fencer!!) -> "Warning limit reached"
                // A warning that reaches its limit and the losing score at once is said as the warning limit, above. An exchange
                // where the lower hit loses the difference that reaches the exchange limit and the losing score at once is said
                // as the losing score, as the point cap is said as itself at the exchange limit.
                after.reachedLosingScore -> "Losing score reached"
                after.reachedDoubleLimit -> "Double limit reached"
                // The point cap, or a fencer's last hit point, reached at the exchange limit is said as itself.
                after.reachedExchangeLimit && !after.reachedPointCap -> "Exchange limit reached"
                after.decidedInExtraTime && !after.reachedPointCap -> "Decided in extra time"
                settings.ruleset.hitPoints -> "No hit points left"
                else -> "Point cap reached"
            }
            listOfNotNull(after.said(entry), after.tally(entry), ended).joinToString(". ")
        }
        RefereeAction.Undo -> if (hits.isNotEmpty()) "Hits cleared" else log.lastOrNull()?.let { "Undone: ${said(it)}. ${after.tally(it)}" }
        else -> null
    }
}
