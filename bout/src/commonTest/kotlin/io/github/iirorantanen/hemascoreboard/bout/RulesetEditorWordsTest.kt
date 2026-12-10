package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals

// The double limit at 3, the exchange limit at 10, the warning costs Free, 1 point, 1 point and 1 point, both warning limits at 3 and the last exchange at 10 seconds.
private val sample = Ruleset("Sample")

class RulesetEditorWordsTest {
    @Test
    fun `the ruleset editor names its double, limit and warning rows from the ruleset`() {
        assertEquals("A double gives", sample.doublePointsName)
        assertEquals(listOf("Give one point fewer for a double", "Give one point more for a double"), listOf(false, true).map(sample::doublePointsStepName))
        assertEquals("Bout ends after 3 doubles", sample.doubleLimitDescription)
        assertEquals("Bout ends after 10 exchanges", sample.exchangeLimitDescription)
        assertEquals(
            listOf("1st warning, Free", "2nd warning, 1 point", "3rd warning, 1 point", "Each after, 1 point"),
            WARNING_COST_NAMES.indices.map(sample::warningCostDescription),
        )
        assertEquals("Warning limit, 3 warnings", sample.warningLimitDescription)
        assertEquals(listOf("At the limit, Loses the bout", "At the limit, Disqualified"), listOf(false, true).map(::warningLimitChoiceDescription))
        assertEquals("Warning limit across bouts, 3 warnings", sample.warningLimitAcrossBoutsDescription)
        assertEquals("Last exchange, 10 seconds left", sample.lastExchangeDescription)
    }

    @Test
    fun `a limit at 1 is named in the singular`() {
        val one = sample.copy(doubleLimit = 1, exchangeLimit = 1, warningLimit = 1, warningLimitAcrossBouts = 1)
        assertEquals("Bout ends after 1 double", one.doubleLimitDescription)
        assertEquals("Bout ends after 1 exchange", one.exchangeLimitDescription)
        assertEquals("Warning limit, 1 warning", one.warningLimitDescription)
        assertEquals("Warning limit across bouts, 1 warning", one.warningLimitAcrossBoutsDescription)
    }

    @Test
    fun `under hit points the double row takes hit points`() {
        val health = sample.copy(hits = listOf(3, 2), hitPoints = true)
        assertEquals("A double takes", health.doublePointsName)
        assertEquals(listOf("Take one hit point fewer for a double", "Take one hit point more for a double"), listOf(false, true).map(health::doublePointsStepName))
    }
}
