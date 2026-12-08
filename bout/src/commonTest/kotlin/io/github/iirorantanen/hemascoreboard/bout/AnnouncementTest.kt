package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals

private val eachCounts = Ruleset("Each counts", hits = listOf(3, 1), eachHitCounts = true)
private val health = Ruleset("Health", hits = listOf(3, 2), hitPoints = true, doublePoints = 2)
private val twoDoubles = Ruleset("Two doubles", doubleLimit = 2, doubleLimitOn = true, doublePoints = 1)

/** A scoreboard that keeps every announcement it makes, and every signal it gives. */
private class Heard(settings: Settings = Settings()) {
    val said = mutableListOf<String>()
    val signals = mutableListOf<Signal>()
    val scoreboard = Scoreboard(InMemoryBoutStore(), announce = { said += it }) { signals += it }

    init {
        settings.ruleset.takeIf { it !in Ruleset.builtIn.values }?.let { scoreboard.handle(RefereeAction.SaveRuleset(it)) }
        scoreboard.handle(RefereeAction.ChangeSettings(settings))
    }

    fun handle(vararg actions: RefereeAction) = actions.forEach { scoreboard.handle(it) }

    /** Enters each hit, as taps on the zones, then confirms the exchange. */
    fun exchange(vararg hits: Pair<Fencer, Int>) = handle(*hits.map { (fencer, hit) -> RefereeAction.EnterHit(fencer, hit) }.toTypedArray(), RefereeAction.ConfirmExchange)

    /** What was said from here on. */
    fun next(block: Heard.() -> Unit): List<String> {
        val from = said.size
        block()
        return said.drop(from)
    }
}

private val red = RefereeAction.AwardPoint(Fencer.RED)
private val blue = RefereeAction.AwardPoint(Fencer.BLUE)

class AnnouncementTest {
    @Test
    fun `a point says who gains it and the score`() {
        val heard = Heard().apply { handle(red, red, blue, blue) }

        assertEquals(listOf("Red gains a point. Red 3, Blue 2"), heard.next { handle(red) })
    }

    @Test
    fun `a deduction says who loses a point and the score, and a hold at 0 says nothing`() {
        val heard = Heard().apply { handle(red, red, blue, blue) }

        assertEquals(listOf("Blue loses a point. Red 2, Blue 1"), heard.next { handle(RefereeAction.DeductPoint(Fencer.BLUE)) })
        assertEquals(emptyList(), Heard().next { handle(RefereeAction.DeductPoint(Fencer.BLUE)) })
    }

    @Test
    fun `under Nordic 3-2 a confirmed exchange says what it gave and the score`() {
        val heard = Heard(Settings(ruleset = Ruleset.NORDIC_3_2)).apply {
            exchange(Fencer.RED to 2)
            exchange(Fencer.BLUE to 2)
        }

        assertEquals(listOf("Red gains 3 points. Red 5, Blue 2"), heard.next { exchange(Fencer.RED to 3) })
        heard.handle(RefereeAction.Undo)
        assertEquals(listOf("No points. Red 2, Blue 2"), heard.next { exchange(Fencer.RED to 3, Fencer.BLUE to 3) })
    }

    @Test
    fun `where each fencer's hit counts, an exchange says what each gained, and one point as 1 point`() {
        val heard = Heard(Settings(ruleset = eachCounts))

        assertEquals(listOf("Red gains 3 points, Blue gains 1 point. Red 3, Blue 1"), heard.next { exchange(Fencer.RED to 3, Fencer.BLUE to 1) })
        assertEquals(listOf("Red gains 1 point. Red 4, Blue 1"), heard.next { exchange(Fencer.RED to 1) })
    }

    @Test
    fun `a double says the new count of doubles, and a tap on Double after the point cap says nothing`() {
        val heard = Heard(Settings(doublesOn = true)).apply { handle(RefereeAction.RecordDouble) }

        assertEquals(listOf("Double. Doubles: 2"), heard.next { handle(RefereeAction.RecordDouble) })
        val capped = Heard(Settings(doublesOn = true, pointCap = 1)).apply { handle(red, blue) }
        assertEquals(emptyList(), capped.next { handle(RefereeAction.RecordDouble) })
    }

    @Test
    fun `a double that gives points says what each gained, the score and the count of doubles`() {
        val heard = Heard(Settings(doublesOn = true, ruleset = twoDoubles))

        assertEquals(listOf("Double, each gains 1 point. Red 1, Blue 1. Doubles: 1"), heard.next { handle(RefereeAction.RecordDouble) })
    }

    @Test
    fun `undo says what it took back and the new score or count of doubles, and with hits entered that it cleared them`() {
        val heard = Heard(Settings(doublesOn = true)).apply { handle(red, red, blue, blue, red) }

        assertEquals(listOf("Undone: Red gains a point. Red 2, Blue 2"), heard.next { handle(RefereeAction.Undo) })
        heard.handle(RefereeAction.RecordDouble, RefereeAction.RecordDouble)
        assertEquals(listOf("Undone: Double. Doubles: 1"), heard.next { handle(RefereeAction.Undo) })
        val warned = Heard(Settings(warningsOn = true)).apply { handle(red, RefereeAction.RecordWarning(Fencer.BLUE)) }
        assertEquals(listOf("Undone: Blue warning. Red 1, Blue 0"), warned.next { handle(RefereeAction.Undo) })
        val nordic = Heard(Settings(ruleset = Ruleset.NORDIC_3_2)).apply { handle(RefereeAction.EnterHit(Fencer.RED, 3)) }
        assertEquals(listOf("Hits cleared"), nordic.next { handle(RefereeAction.Undo) })
        assertEquals(emptyList(), nordic.next { handle(RefereeAction.Undo) })
    }

    @Test
    fun `the point that reaches the point cap says so after the score`() {
        val heard = Heard(Settings(pointCap = 3)).apply { handle(red, red, blue) }

        assertEquals(listOf("Red gains a point. Red 3, Blue 1. Point cap reached"), heard.next { handle(red) })
        assertEquals(listOf("Blue gains a point. Red 3, Blue 2"), heard.next { handle(blue) })
    }

    @Test
    fun `the double that reaches the double limit says so after the count`() {
        val heard = Heard(Settings(doublesOn = true, ruleset = twoDoubles)).apply { handle(RefereeAction.RecordDouble) }

        assertEquals(listOf("Double, each gains 1 point. Red 2, Blue 2. Doubles: 2. Double limit reached"), heard.next { handle(RefereeAction.RecordDouble) })
    }

    @Test
    fun `the exchange that reaches the exchange limit says so after the score`() {
        val heard = Heard(Settings(ruleset = Ruleset("Two exchanges", hits = listOf(3, 2), exchangeLimit = 2, exchangeLimitOn = true))).apply { exchange(Fencer.RED to 3) }

        assertEquals(listOf("Blue gains 2 points. Red 3, Blue 2. Exchange limit reached"), heard.next { exchange(Fencer.BLUE to 2) })
    }

    @Test
    fun `an exchange that takes the last hit point at the exchange limit says no hit points are left`() {
        val heard = Heard(Settings(pointCap = 6, ruleset = health.copy(exchangeLimit = 2, exchangeLimitOn = true))).apply { exchange(Fencer.RED to 3) }

        assertEquals(listOf("Blue loses 3 hit points. Red 6, Blue 0. No hit points left"), heard.next { exchange(Fencer.RED to 3) })
    }

    @Test
    fun `under hit points an exchange, a deduction and a double say the hit points lost, and the last one says none are left`() {
        val heard = Heard(Settings(doublesOn = true, ruleset = health, pointCap = 7))

        assertEquals(listOf("Blue loses 3 hit points, Red loses 2 hit points. Red 5, Blue 4"), heard.next { exchange(Fencer.RED to 3, Fencer.BLUE to 2) })
        assertEquals(listOf("Red loses a hit point. Red 4, Blue 4"), heard.next { handle(RefereeAction.DeductPoint(Fencer.RED)) })
        assertEquals(listOf("Double, each loses 2 hit points. Red 2, Blue 2. Doubles: 1"), heard.next { handle(RefereeAction.RecordDouble) })
        assertEquals(listOf("Red loses 2 hit points. Red 0, Blue 2. No hit points left"), heard.next { exchange(Fencer.BLUE to 2) })
    }

    @Test
    fun `with the fencers named and sides swapped, the announcement names them by colour, Red first`() {
        val heard = Heard().apply {
            handle(RefereeAction.NameFencer(Fencer.RED, "Ada"), RefereeAction.NameFencer(Fencer.BLUE, "Bea"), RefereeAction.SwapSides)
        }

        assertEquals(listOf("Blue gains a point. Red 0, Blue 1"), heard.next { handle(blue) })
    }

    @Test
    fun `two changes with the same words are both announced`() {
        val heard = Heard(Settings(ruleset = Ruleset.NORDIC_3_2))

        assertEquals(listOf("No points. Red 0, Blue 0", "No points. Red 0, Blue 0"), heard.next { repeat(2) { exchange(Fencer.RED to 3, Fencer.BLUE to 3) } })
    }

    @Test
    fun `entering a hit, a warning, the bout timer, Swap sides, the settings, New bout and the next launch say nothing`() {
        val store = InMemoryBoutStore()
        val said = mutableListOf<String>()
        val scoreboard = Scoreboard(store, announce = { said += it }) {}
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, warningsOn = true)))
        listOf(
            RefereeAction.EnterHit(Fencer.RED, 3),
            RefereeAction.EnterHit(Fencer.RED, 3),
            RefereeAction.RecordWarning(Fencer.RED),
            RefereeAction.ToggleTimer,
            RefereeAction.ToggleTimer,
            RefereeAction.SwapSides,
            RefereeAction.NewBout,
        ).forEach { scoreboard.handle(it) }
        Scoreboard(store, announce = { said += it }) {}

        assertEquals(emptyList(), said)
    }

    @Test
    fun `an announcement adds no signal`() {
        val heard = Heard().apply { handle(red) }

        assertEquals(listOf(Signal.RED_POINT), heard.signals)
        heard.handle(RefereeAction.Undo)
        assertEquals(listOf(Signal.RED_POINT), heard.signals)
    }
}
