package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val fourOne = Ruleset("Four one", hits = listOf(4, 1), boutLength = 2.minutes, pointCap = 7)
private val eachCounts = Ruleset("Each counts", hits = listOf(5, 3, 1), eachHitCounts = true, timerOn = false, pointCap = 5, pointCapOn = false)
private val counter = Ruleset("Counter 100% 😀", boutLength = 90.seconds, pointCap = 15)
private val longSword = Ruleset("Long${Typography.nbsp}sword", hits = listOf(4, 1))

/** First Strong Isolate and Pop Directional Isolate, which keep a name apart from the sentence it sits in. */
internal val FSI = Char(0x2068)
internal val PDI = Char(0x2069)

/** A bout with each ruleset saved as a custom ruleset, then Points only chosen again. */
private fun withRulesets(vararg rulesets: Ruleset): BoutState =
    rulesets.fold(BoutState()) { bout, ruleset -> bout.handle(RefereeAction.SaveRuleset(ruleset)).state }
        .let { it.handle(RefereeAction.ChangeSettings(it.nextSettings.copy(ruleset = Ruleset.POINTS_ONLY))).state }

class SharedRulesetTest {
    @Test
    fun `the shared text names the ruleset and HEMA Scorepad, then holds the ruleset on one line after the version mark`() {
        assertEquals(
            "Four one, a ruleset for HEMA Scorepad\nHSR1 4,1 false 120000000000 true 7 true Four%20one",
            fourOne.sharedText(),
        )
    }

    @Test
    fun `a shared ruleset reads back as an equal ruleset, from the whole text or the ruleset line alone`() {
        listOf(fourOne, eachCounts, counter).forEach { ruleset ->
            val text = ruleset.sharedText()
            assertEquals(SharedRulesetReading.Adds(ruleset), BoutState().readSharedRuleset(text))
            assertEquals(SharedRulesetReading.Adds(ruleset), BoutState().readSharedRuleset(text.lines().last()))
            assertEquals(SharedRulesetReading.Adds(ruleset), BoutState().readSharedRuleset("  $text \n"))
        }
    }

    @Test
    fun `the reading says the name and what the ruleset scores`() {
        assertEquals("${FSI}Four one$PDI: hits 4, 1, higher hit minus lower", BoutState().readSharedRuleset(fourOne.sharedText()).line)
        assertEquals("${FSI}Each counts$PDI: hits 5, 3, 1, each fencer's hit counts", BoutState().readSharedRuleset(eachCounts.sharedText()).line)
        assertEquals("${FSI}Counter 100% 😀$PDI: points entered directly", BoutState().readSharedRuleset(counter.sharedText()).line)
    }

    @Test
    fun `the reading keeps a right-to-left name apart from its English words, so they stay in order`() {
        val nordic = Ruleset("נורדי (2)", hits = listOf(3, 2))

        assertEquals("${FSI}נורדי (2)$PDI: hits 3, 2, higher hit minus lower", BoutState().readSharedRuleset(nordic.sharedText()).line)
        assertEquals("${FSI}נורדי (2)$PDI is already on the device", withRulesets(nordic).readSharedRuleset(nordic.sharedText()).line)
    }

    @Test
    fun `a direction control pasted into a name cannot end the name's isolate early`() {
        val broken = Ruleset("נורדי$PDI (2)${Char(0x202E)}", hits = listOf(3, 2))

        assertEquals("${FSI}נורדי (2)$PDI: hits 3, 2, higher hit minus lower", BoutState().readSharedRuleset(broken.sharedText()).line)
    }

    @Test
    fun `adding a shared ruleset lists it last and chooses nothing, before or during a bout`() {
        val notBegun = withRulesets(fourOne)
        val begun = notBegun.handle(RefereeAction.AwardPoint(Fencer.RED)).state

        listOf(notBegun, begun).forEach { bout ->
            val added = bout.handle(RefereeAction.AddSharedRuleset(eachCounts.sharedText())).state

            assertEquals(listOf(fourOne, eachCounts), added.customRulesets)
            assertEquals(bout.copy(customRulesets = listOf(fourOne, eachCounts)), added)
        }
    }

    @Test
    fun `a shared ruleset whose name is on the device with other rules is added under the name and the next free number`() {
        val bout = withRulesets(fourOne)
        val other = fourOne.copy(pointCap = 9)

        assertEquals(SharedRulesetReading.Adds(other.copy(label = "Four one 2")), bout.readSharedRuleset(other.sharedText()))
        val twice = bout.handle(RefereeAction.AddSharedRuleset(other.sharedText())).state
        assertEquals(listOf(fourOne, other.copy(label = "Four one 2")), twice.customRulesets)
        val third = fourOne.copy(pointCap = 8)
        assertEquals(SharedRulesetReading.Adds(third.copy(label = "Four one 3")), twice.readSharedRuleset(third.sharedText()))
        val pointsOnly = Ruleset.POINTS_ONLY.copy(pointCap = 5)
        assertEquals(SharedRulesetReading.Adds(pointsOnly.copy(label = "Points only 2")), bout.readSharedRuleset(pointsOnly.sharedText()))
    }

    @Test
    fun `the same shared ruleset pasted again after it was numbered adds nothing and says it is already on the device`() {
        val other = fourOne.copy(pointCap = 9)
        val bout = withRulesets(fourOne).handle(RefereeAction.AddSharedRuleset(other.sharedText())).state

        assertEquals(SharedRulesetReading.AlreadyOnDevice(other.copy(label = "Four one 2")), bout.readSharedRuleset(other.sharedText()))
        assertEquals("${FSI}Four one 2$PDI is already on the device", bout.readSharedRuleset(other.sharedText()).line)
        assertEquals(bout, bout.handle(RefereeAction.AddSharedRuleset(other.sharedText())).state)
    }

    @Test
    fun `a ruleset line whose spaces a messenger doubled or changed still reads`() {
        val mangled = fourOne.sharedText().replace(" 7 ", " 7 ").replace(" false ", "  false\t")
        assertEquals("HSR1 4,1  false\t120000000000 true 7 true Four%20one", mangled.lines().last())

        assertEquals(SharedRulesetReading.Adds(fourOne), BoutState().readSharedRuleset(mangled))
    }

    @Test
    fun `a name with a non-breaking space reads back whole`() {
        val text = longSword.sharedText()

        assertEquals(SharedRulesetReading.Adds(longSword), BoutState().readSharedRuleset(text))
        assertEquals("${FSI}Long${Typography.nbsp}sword$PDI: hits 4, 1, higher hit minus lower", BoutState().readSharedRuleset(text).line)
        val withDoubles = longSword.copy(doublePoints = 1)
        assertEquals(SharedRulesetReading.Adds(withDoubles), BoutState().readSharedRuleset(withDoubles.sharedText()))
    }

    @Test
    fun `a name with a non-breaking space is matched against the device by the whole name`() {
        assertEquals(SharedRulesetReading.Adds(longSword), withRulesets(longSword.copy(label = "Long")).readSharedRuleset(longSword.sharedText()))
        assertEquals(SharedRulesetReading.AlreadyOnDevice(longSword), withRulesets(longSword).readSharedRuleset(longSword.sharedText()))
        assertEquals(
            SharedRulesetReading.Adds(longSword.copy(label = "${longSword.label} 2")),
            withRulesets(longSword.copy(pointCap = 9)).readSharedRuleset(longSword.sharedText()),
        )
    }

    @Test
    fun `a name with a non-breaking space a messenger changed still reads whole`() {
        listOf(longSword, longSword.copy(doublePoints = 1)).forEach { ruleset ->
            val text = ruleset.sharedText()
            listOf(" ", "\t", "  ").forEach { space ->
                val mangled = text.replace(Typography.nbsp.toString(), space)
                assertEquals(SharedRulesetReading.Adds(ruleset), BoutState().readSharedRuleset(mangled), mangled)
                assertEquals(SharedRulesetReading.Adds(ruleset), BoutState().readSharedRuleset(mangled.replace(' ', Typography.nbsp)), mangled)
            }
        }
    }

    @Test
    fun `a name with a narrow non-breaking space reads back as an equal ruleset`() {
        val narrow = longSword.copy(label = "Long${Char(0x202F)}sword")

        assertEquals(SharedRulesetReading.Adds(narrow), BoutState().readSharedRuleset(narrow.sharedText()))
    }

    @Test
    fun `a ruleset line v1_8 wrote with a non-breaking space in its name reads with the whole name`() {
        val line = "HSR1 4,1 false 180000000000 true 10 true Long${Typography.nbsp}sword"

        assertEquals(SharedRulesetReading.Adds(longSword), BoutState().readSharedRuleset(line))
    }

    @Test
    fun `a name of 24 characters is cut to leave room for the number`() {
        val long = fourOne.copy(label = "A very long ruleset name")
        val bout = withRulesets(long)

        assertEquals(
            SharedRulesetReading.Adds(long.copy(label = "A very long ruleset na 2", pointCap = 9)),
            bout.readSharedRuleset(long.copy(pointCap = 9).sharedText()),
        )
    }

    @Test
    fun `a shared ruleset equal in name and rules to one on the device adds nothing and says it is already on the device`() {
        val bout = withRulesets(fourOne)

        assertEquals(SharedRulesetReading.AlreadyOnDevice(fourOne), bout.readSharedRuleset(fourOne.sharedText()))
        assertEquals("${FSI}Four one$PDI is already on the device", bout.readSharedRuleset(fourOne.sharedText()).line)
        assertEquals(bout, bout.handle(RefereeAction.AddSharedRuleset(fourOne.sharedText())).state)
        assertEquals(SharedRulesetReading.AlreadyOnDevice(Ruleset.NORDIC_3_2), bout.readSharedRuleset(Ruleset.NORDIC_3_2.sharedText()))
    }

    @Test
    fun `text that is no shared ruleset is refused, and adds nothing`() {
        val bout = withRulesets(fourOne)
        listOf(
            "",
            "Four one, a ruleset for HEMA Scorepad",
            "HSR1",
            "HSR1 4,1 false",
            "HSR0 4,1 false 120000000000 true 7 true Four%20one",
            "HSRx 4,1 false 120000000000 true 7 true Four%20one",
            // Hits and defaults the ruleset editor does not allow.
            "HSR1 10,1 false 120000000000 true 7 true Ten",
            "HSR1 4,1 false 1000000000 true 7 true Short",
            "HSR1 4,1 false 120000000000 true 0 true No%20cap",
            "HSR1 4,1 false 120000000000 true 7 true %20",
        ).forEach { text ->
            assertEquals(SharedRulesetReading.NotASharedRuleset, bout.readSharedRuleset(text), text)
            assertEquals(bout, bout.handle(RefereeAction.AddSharedRuleset(text)).state, text)
        }
        assertEquals("This is not a shared ruleset", bout.readSharedRuleset("").line)
    }

    @Test
    fun `a shared ruleset of a newer form is refused with a line saying a newer release is needed`() {
        val bout = withRulesets(fourOne)
        val text = "Eleven, a ruleset for HEMA Scorepad\nHSR11 something a newer release writes"

        assertEquals(SharedRulesetReading.NeedsNewerRelease, bout.readSharedRuleset(text))
        assertEquals("This ruleset needs a newer release of HEMA Scorepad", bout.readSharedRuleset(text).line)
        assertEquals(bout, bout.handle(RefereeAction.AddSharedRuleset(text)).state)
    }

    @Test
    fun `an added ruleset is kept at the next launch`() {
        val store = InMemoryBoutStore()
        Scoreboard(store) {}.handle(RefereeAction.AddSharedRuleset(fourOne.sharedText()))

        assertEquals(listOf(fourOne), Scoreboard(store) {}.bout.customRulesets)
    }
}
