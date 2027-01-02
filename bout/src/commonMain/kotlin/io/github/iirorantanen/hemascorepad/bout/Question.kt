package io.github.iirorantanen.hemascorepad.bout

/**
 * A question of the pool, which [Scoreboard.confirm] confirms: end the pool or the tournament, record the score, Next bout,
 * withdraw a fencer or return one, or start the elimination with a count going on, a double one where asked, or a single
 * one with or without a bronze match.
 */
sealed interface Question {
    data object End : Question

    data object RecordScore : Question

    data object NextBout : Question

    data class Withdraw(val name: String) : Question

    data class Return(val name: String) : Question

    /** [bronzeMatch] is the switch's value, which a [double] elimination leaves unread. */
    data class StartElimination(val count: Int, val double: Boolean = false, val bronzeMatch: Boolean = true) : Question
}

/** The words of a [Question]: its [title], the [body] under it or none, Cancel's screen reader name [cancel], and the confirm's [confirm] text and screen reader [confirmName]. */
data class QuestionText(val title: String, val body: String?, val cancel: String, val confirm: String, val confirmName: String)

/** An entry of the withdraw list: its [text], "Anna" or "Return Anna", and its screen reader [name], the confirm's name of the [question] it opens. */
data class WithdrawEntry(val text: String, val name: String, val question: Question)

private fun withdrawName(name: String) = "Withdraw $name"

private fun returnName(name: String) = "Return $name to the pool"

/** The pool of [name], open here and taking a withdrawal or a return: not with another scoreboard, and the elimination not started. */
private fun Scoreboard.changeablePoolOf(name: String): Pool? =
    pools.firstOrNull { name in it.names }?.takeIf { !it.handedOver && tournament?.elimination == null }

/**
 * The words of [question] for the scoreboard as it is now, or null while it no longer applies: End with no pool or
 * tournament open, Record score while [Scoreboard.canRecordScore] does not hold, Next bout with no
 * [Scoreboard.nextBoutAt], or with an elimination bout's while [Scoreboard.needsWinner], Withdraw for a fencer in no
 * open pool, already withdrawn or whose pool cannot withdraw one
 * ([Pool.canWithdraw]), Return for a fencer not withdrawn in an open pool, and Start elimination with no tournament, once
 * its elimination has started, while a pool bout that counts is not recorded ([Tournament.poolsRecorded]) or a pool is
 * with another scoreboard ([Tournament.handedOverText]), and for a count not in [Tournament.goingOnChoices]. End says
 * that some scores have not reached the tournament this scoreboard joined, with [scoresNotSent] and any score recorded.
 */
fun Scoreboard.text(question: Question, scoresNotSent: Boolean = false): QuestionText? = when (question) {
    Question.End -> pools.takeIf { it.isNotEmpty() }?.let {
        val open = tournament != null
        val body = if (open) {
            "This clears the pools, their scores and pool tables, the ranking and the elimination. The bout on the scoreboard stays."
        } else {
            "This clears the bout order, the scores and the pool table. The bout on the scoreboard stays." +
                "\nSome scores have not reached the tournament.".takeIf { scoresNotSent && pools.any { pool -> pool.scores.isNotEmpty() } }.orEmpty()
        }
        QuestionText("${endPoolName(open)}?", body, "Keep the ${poolWord(open)}", endPoolText(open), endPoolName(open))
    }
    Question.RecordScore -> if (canRecordScore) QuestionText("Record the score?", bout.recordText(), "Leave the score unrecorded", "Record", "Record the score") else null
    Question.NextBout -> nextBoutText()
    is Question.Withdraw -> question.name.let { name ->
        changeablePoolOf(name)?.takeIf { name !in it.withdrawn && it.canWithdraw }?.let { pool ->
            QuestionText("Withdraw $name?", pool.withdrawText(name), "Keep $name in the pool", "Withdraw", withdrawName(name))
        }
    }
    is Question.Return -> question.name.let { name ->
        changeablePoolOf(name)?.takeIf { name in it.withdrawn }?.let { QuestionText("Return $name to the pool?", null, "Keep $name withdrawn", "Return", returnName(name)) }
    }
    is Question.StartElimination -> question.count.takeIf { tournament?.canStartElimination(it) == true }?.let { count ->
        QuestionText(
            "Start the elimination?",
            "The top $count of the ranking go on.\n" + "Double elimination: a fencer goes out at their second lost bout.\n".takeIf { question.double }.orEmpty() +
                "No bronze match: the losers of the semifinals are both third.\n".takeUnless { question.double || question.bronzeMatch }.orEmpty() +
                "${eliminationSettings!!.boutLengthAndPointCapText()}\nPool scores can no longer be recorded.",
            "Do not start the elimination",
            "Start",
            START_ELIMINATION_NAME,
        )
    }
}

// The bout length and the point cap, or the hit points in its place, which are always on: "Bout length 3:00, point cap 10."
private fun Settings.boutLengthAndPointCapText(): String {
    val cap = if (inEffect.ruleset.hitPoints) "$HIT_POINTS_STEP_NAME $pointCap" else "$POINT_CAP_STEP_NAME ${if (pointCapOn) "$pointCap" else "off"}"
    return "$BOUT_LENGTH_NAME ${if (timerOn) boutLength.reading() else "off"}, $cap."
}

/** The control in the elimination that asks to start it. */
const val START_ELIMINATION = "Start elimination"

/** The same control, and the confirm of its question, as a screen reader names it. */
const val START_ELIMINATION_NAME = "Start the elimination"

/** Next bout, in the control bar and as the confirm of its question. */
const val NEXT_BOUT_TEXT = "Next bout"

/** Record score, in the control bar and under the bout on the scoreboard in the pool and the elimination. */
const val RECORD_SCORE_TEXT = "Record score"

private const val NEXT_BOUT_NAME = "Record the score and open the next bout"

// "Pool B, " where the [pool]th pool is another than the one of the bout on the scoreboard, else "".
private fun Scoreboard.otherPoolText(pool: Int) = if (pools[pool].onScoreboard == null) "Pool ${'A' + pool}, " else ""

// A bout's names plainly, Red first: "Anna – Bertil".
internal fun plainPair(names: Map<Fencer, String>) = Fencer.entries.joinToString(" – ") { names.getValue(it) }

// Next bout's question: "Next:" names the bout it opens plainly, Red first, after its pool's letter where it is in another
// pool, or after its elimination round.
private fun Scoreboard.nextBoutText(): QuestionText? {
    val (where, names) = when (val next = nextBoutAt) {
        null -> return null
        is NextBoutAt.InPool -> otherPoolText(next.pool) to pools[next.pool].order[next.place]
        is NextBoutAt.InElimination -> if (!canRecordScore) return null else eliminationRecorded!!.let { "${it.heading(next.place)}, " to it.bout(next.place)!! }
    }
    return QuestionText(
        "$NEXT_BOUT_NAME?",
        bout.recordText() + "\nNext: " + where + plainPair(names),
        "Leave the score unrecorded",
        NEXT_BOUT_TEXT,
        NEXT_BOUT_NAME,
    )
}

/**
 * The line below the bout timer naming the bout [Scoreboard.onDeck]: "On deck: Anna – Bertil", with its pool's letter
 * where it is in another pool, "On deck: Pool B, Anna – Bertil", or its round in the elimination, "On deck: Semifinals,
 * Anna – Ben", the round alone while its fencers are not known from the recorded scores, "On deck: Bronze match". Null
 * with nothing on deck.
 */
fun Scoreboard.onDeckText(): String? = "On deck: " + when (val at = onDeck) {
    null -> return null
    is NextBoutAt.InPool -> otherPoolText(at.pool) + plainPair(pools[at.pool].order[at.place])
    is NextBoutAt.InElimination -> tournament!!.elimination!!.let { it.heading(at.place) + it.bout(at.place)?.let { names -> ", " + plainPair(names) }.orEmpty() }
}

/**
 * Next bout's screen reader name in the control bar, with the bout it opens: "Record the score and open the next bout,
 * Anna against Bertil", with its pool's letter where it is in another pool, "…, Pool B, Anna against Bertil". For an
 * elimination bout, the bout at [Scoreboard.nextBoutAt] with its fencers as recording leaves them, with no
 * round; while [Scoreboard.needsWinner] it shows unavailable, with no pair: "Record the score and open the next bout".
 * Null while Next bout does not show.
 */
fun Scoreboard.nextBoutName(): String? {
    val next = when (val at = nextBoutAt) {
        null -> return null
        is NextBoutAt.InPool -> otherPoolText(at.pool) + pools[at.pool].pairText(at.place)
        is NextBoutAt.InElimination -> if (needsWinner) return NEXT_BOUT_NAME else eliminationRecorded!!.pairText(at.place)
    }
    return "$NEXT_BOUT_NAME, $next"
}

/** Record score's screen reader name in the control bar, with the bout on the scoreboard: "Record the score of Anna against Bertil"; null while it does not show. */
fun Scoreboard.recordScoreName(): String? {
    if (!recordScoreInControlBar) return null
    val pool = pools.firstOrNull { it.onScoreboard != null }
    val pair = if (pool != null) pool.pairText(pool.onScoreboard!!) else tournament!!.elimination!!.let { it.pairText(it.onScoreboard!!) }
    return recordScoreName(pair)
}

/** Record score's screen reader name, with the [pair] of the bout on the scoreboard: "Record the score of Anna against Bertil". */
fun recordScoreName(pair: String): String = "Record the score of $pair"

/**
 * The withdraw list of [pool], in the order the names were entered: a return for each withdrawn fencer, and a withdrawal
 * for each fencer still in while [Pool.canWithdraw].
 */
fun withdrawList(pool: Pool): List<WithdrawEntry> = pool.names.mapNotNull { name ->
    when {
        name in pool.withdrawn -> WithdrawEntry("Return $name", returnName(name), Question.Return(name))
        pool.canWithdraw -> WithdrawEntry(name, withdrawName(name), Question.Withdraw(name))
        else -> null
    }
}
