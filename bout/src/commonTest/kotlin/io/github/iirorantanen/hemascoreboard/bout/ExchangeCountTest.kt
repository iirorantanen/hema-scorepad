package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val eightExchanges = Ruleset("Eight exchanges", hits = listOf(3, 2), exchangeLimit = 8, exchangeLimitOn = true, pointCapOn = false)

/** A bout not begun under [ruleset], saved and chosen, with the doubles and warnings switches on. */
private fun under(ruleset: Ruleset): BoutState =
    BoutState(Settings(doublesOn = true, warningsOn = true)).handle(RefereeAction.SaveRuleset(ruleset)).state

private fun BoutState.then(vararg actions: RefereeAction): BoutState = actions.fold(this) { bout, action -> bout.handle(action).state }

private fun BoutState.exchanges(times: Int) =
    then(*Array(times) { listOf(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange) }.flatMap { it }.toTypedArray())

class ExchangeCountTest {
    @Test
    fun `a new bout under an exchange limit of 8 shows Exchanges 0 of 8`() {
        assertEquals("Exchanges 0 of 8", under(eightExchanges).exchangeCountText)
    }

    @Test
    fun `two confirmed exchanges and a double show 3 of 8, and an undo 2 of 8`() {
        val bout = under(eightExchanges).exchanges(2).then(RefereeAction.RecordDouble)

        assertEquals("Exchanges 3 of 8", bout.exchangeCountText)
        assertEquals("Exchanges 2 of 8", bout.then(RefereeAction.Undo).exchangeCountText)
    }

    @Test
    fun `a warning, a deduction and hits entered then undone leave the count`() {
        val bout = under(eightExchanges).exchanges(1)
            .then(RefereeAction.RecordWarning(Fencer.RED), RefereeAction.DeductPoint(Fencer.BLUE), RefereeAction.EnterHit(Fencer.BLUE, 2), RefereeAction.Undo)

        assertEquals("Exchanges 1 of 8", bout.exchangeCountText)
    }

    @Test
    fun `the exchange that reaches the limit shows 8 of 8, and a deduction after it leaves it so`() {
        val ended = under(eightExchanges).exchanges(8)

        assertEquals("Exchanges 8 of 8", ended.exchangeCountText)
        assertEquals("Exchanges 8 of 8", ended.then(RefereeAction.DeductPoint(Fencer.RED)).exchangeCountText)
    }

    @Test
    fun `New bout and a pool bout opened with Next bout start the count at 0`() {
        assertEquals("Exchanges 0 of 8", under(eightExchanges).exchanges(3).then(RefereeAction.NewBout).exchangeCountText)

        val scoreboard = Scoreboard(InMemoryBoutStore()) {}.apply {
            handle(RefereeAction.SaveRuleset(eightExchanges))
            handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(ruleset = eightExchanges, simpleModeOn = false)))
            startPool(listOf("Anna", "Bertil", "Cecilia"))
            openPoolBout(0)
            handle(RefereeAction.EnterHit(Fencer.RED, 3))
            handle(RefereeAction.ConfirmExchange)
        }
        assertEquals("Exchanges 1 of 8", scoreboard.bout.exchangeCountText)
        assertEquals("Exchanges 0 of 8", scoreboard.nextBout().exchangeCountText)
    }

    @Test
    fun `a bout brought back shows the count it had`() {
        val bout = under(eightExchanges).exchanges(2).then(RefereeAction.RecordDouble)

        assertEquals("Exchanges 3 of 8", BoutState.fromText(bout.toText())?.exchangeCountText)
    }

    @Test
    fun `no count shows under Points only, Nordic 3–2, a custom ruleset with Points or one with its limit off`() {
        listOf(BoutState(), under(Ruleset.NORDIC_3_2), under(eightExchanges.enteringPoints()), under(eightExchanges.copy(exchangeLimitOn = false)))
            .forEach { assertNull(it.exchangeCountText, it.settings.ruleset.toString()) }
    }

    @Test
    fun `an edit of the limit shows at once before the bout has begun, and from New bout once it has`() {
        val edited = eightExchanges.copy(exchangeLimit = 5)

        assertEquals("Exchanges 0 of 5", under(eightExchanges).then(RefereeAction.SaveRuleset(edited, eightExchanges)).exchangeCountText)
        val begun = under(eightExchanges).exchanges(1).then(RefereeAction.SaveRuleset(edited, eightExchanges))
        assertEquals("Exchanges 1 of 8", begun.exchangeCountText)
        assertEquals("Exchanges 0 of 5", begun.then(RefereeAction.NewBout).exchangeCountText)
    }

    @Test
    fun `a judge's device shows the referee's count, and follows a confirm, a double, an undo and New bout`() {
        fun judged(bout: BoutState) = judgedBout(bout.judgeText())?.exchangeCountText
        val bout = under(eightExchanges).exchanges(2).then(RefereeAction.RecordDouble)

        assertEquals("Exchanges 3 of 8", judged(bout))
        assertEquals("Exchanges 2 of 8", judged(bout.then(RefereeAction.Undo)))
        assertEquals("Exchanges 0 of 8", judged(bout.then(RefereeAction.NewBout)))
        assertNull(judged(BoutState()))
        // With the limit off the word is 0, so the text grows by no more than the limit allows.
        assertEquals("0", under(eightExchanges.copy(exchangeLimitOn = false)).exchanges(2).judgeText().lines().first().substringAfterLast(' '))
    }

    @Test
    fun `a judge's text without the count is no bout`() {
        val text = under(eightExchanges).exchanges(1).judgeText()
        val first = text.lines().first()

        assertNull(judgedBout(text.replaceFirst(first, first.substringBeforeLast(' '))))
    }
}
