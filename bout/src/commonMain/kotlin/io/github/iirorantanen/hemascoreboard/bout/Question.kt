package io.github.iirorantanen.hemascoreboard.bout

/**
 * A question of the pool, which [Scoreboard.confirm] confirms: end the pool or the tournament, record the score, Next bout,
 * withdraw a fencer or return one, or start the elimination with a count going on.
 */
sealed interface Question {
    data object End : Question

    data object RecordScore : Question

    data object NextBout : Question

    data class Withdraw(val name: String) : Question

    data class Return(val name: String) : Question

    data class StartElimination(val count: Int) : Question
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
 * [Scoreboard.nextBoutAt], Withdraw for a fencer in no open pool, already withdrawn or whose pool cannot withdraw one
 * ([Pool.canWithdraw]), Return for a fencer not withdrawn in an open pool, and Start elimination with no tournament, once
 * its elimination has started, while a pool bout that counts is not recorded ([Tournament.poolsRecorded]) or a pool is
 * with another scoreboard ([Tournament.handedOverText]), and for a count not in [Tournament.goingOnChoices].
 */
fun Scoreboard.text(question: Question): QuestionText? = when (question) {
    Question.End -> pools.takeIf { it.isNotEmpty() }?.let {
        val what = if (tournament != null) "tournament" else "pool"
        val body = if (tournament != null) {
            "This clears the pools, their scores and pool tables, the ranking and the elimination. The bout on the scoreboard stays."
        } else {
            "This clears the bout order, the scores and the pool table. The bout on the scoreboard stays."
        }
        QuestionText("End the $what?", body, "Keep the $what", "End $what", "End the $what")
    }
    Question.RecordScore -> if (canRecordScore) QuestionText("Record the score?", bout.recordText(), "Leave the score unrecorded", "Record", "Record the score") else null
    Question.NextBout -> nextBoutAt?.let { (pool, place) ->
        QuestionText(
            "Record the score and open the next bout?",
            // With the pool's letter where the bout is in another pool than the bout on the scoreboard.
            bout.recordText() + "\nNext: " + (if (pools[pool].onScoreboard == null) "Pool ${'A' + pool}, " else "") +
                Fencer.entries.joinToString(" – ") { pools[pool].order[place].getValue(it) },
            "Leave the score unrecorded",
            "Next bout",
            "Record the score and open the next bout",
        )
    }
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
            "The top $count of the ranking go on.\nPool scores can no longer be recorded.",
            "Do not start the elimination",
            "Start",
            "Start the elimination",
        )
    }
}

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
