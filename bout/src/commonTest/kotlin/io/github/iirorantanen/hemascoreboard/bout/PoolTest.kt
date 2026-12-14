package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

class PoolTest {
    private val names = listOf("Anna", "Bertil", "Cecilia", "David", "Eva")
    private fun scoreboard() = Scoreboard(InMemoryBoutStore()) {}
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    /** The places in the bout order where a fencer fences two bouts in a row. */
    private fun backToBack(order: List<Map<Fencer, String>>) = order.zipWithNext().count { (a, b) -> a.values.any { it in b.values } }

    @Test
    fun `for each size the bout order holds each pair once, with no fencer twice in a row from 5 fencers and two such places for 4`() {
        (FEWEST_IN_POOL..MOST_IN_POOL).forEach { size ->
            val scoreboard = scoreboard()
            val entered = (1..size).map { "Fencer $it" }
            scoreboard.startPool(entered)
            val order = assertNotNull(scoreboard.pool).order

            val pairs = order.map { it.values.toSet() }
            assertEquals(size * (size - 1) / 2, pairs.toSet().size, "pairs of $size")
            assertEquals(pairs.size, pairs.toSet().size, "a pair twice among $size")
            assertEquals(entered.toSet(), pairs.flatten().toSet())
            when (size) {
                3 -> assertEquals(2, backToBack(order))
                4 -> assertEquals(2, backToBack(order))
                else -> assertEquals(0, backToBack(order), "fencers in a row among $size")
            }
        }
    }

    @Test
    fun `a pool of 4 starts with the order referees know, the first named on Red`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(4))

        assertEquals(
            listOf("Anna" to "David", "Bertil" to "Cecilia", "Anna" to "Cecilia", "Bertil" to "David", "Cecilia" to "David", "Anna" to "Bertil"),
            scoreboard.pool!!.order.map { it.getValue(Fencer.RED) to it.getValue(Fencer.BLUE) },
        )
    }

    @Test
    fun `a pool cannot start with fewer than 3 or more than 8 names, an empty name, or two names alike`() {
        assertEquals("Enter at least 3 names", poolNamesProblem(names.take(2)))
        assertEquals("At most 8 names", poolNamesProblem((1..9).map { "Fencer $it" }))
        assertEquals("Fill in every name", poolNamesProblem(listOf("Anna", "  ", "Cecilia")))
        assertEquals("Two names are alike", poolNamesProblem(listOf("Anna", "Bertil", " anna ")))
        assertNull(poolNamesProblem(names.take(3)))

        val scoreboard = scoreboard()
        scoreboard.startPool(listOf("Anna", "Bertil", "Anna"))
        assertNull(scoreboard.pool)
    }

    @Test
    fun `a name in a pool is kept as a fencer's name is`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(listOf("  Anna  ", "B".repeat(30), "Cecilia"))

        assertEquals(listOf("Anna", "B".repeat(LONGEST_NAME), "Cecilia"), scoreboard.pool!!.names)
    }

    @Test
    fun `opening a bout puts its names on Red and Blue and keeps the replaced bout's result`() {
        val scoreboard = scoreboard()
        scoreboard.award(Fencer.RED, 2)
        scoreboard.startPool(names.take(3))

        val bout = scoreboard.openPoolBout(1)

        val opened = scoreboard.pool!!.order[1]
        assertEquals(opened, bout.names)
        assertEquals(0, bout.score(Fencer.RED))
        assertEquals(listOf(mapOf(Fencer.RED to 2, Fencer.BLUE to 0)), scoreboard.results.map { it.scores })
        assertEquals(1, scoreboard.pool!!.onScoreboard)
    }

    @Test
    fun `a score is recorded once the pool bout has begun, and recording the pair again replaces it`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)
        scoreboard.recordScore()
        assertEquals(emptyMap(), scoreboard.pool!!.scores)

        scoreboard.award(Fencer.RED, 3)
        scoreboard.award(Fencer.BLUE, 1)
        scoreboard.recordScore()
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 3, Fencer.BLUE to 1)), scoreboard.pool!!.scores)

        scoreboard.openPoolBout(2)
        scoreboard.award(Fencer.BLUE, 1)
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.BLUE, 4)
        scoreboard.recordScore()
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 0, Fencer.BLUE to 4)), scoreboard.pool!!.scores)
    }

    @Test
    fun `with no pool open, or no pool bout on the scoreboard, opening and recording do nothing`() {
        val scoreboard = scoreboard()
        scoreboard.award(Fencer.RED, 1)
        scoreboard.openPoolBout(0)
        scoreboard.recordScore()
        assertEquals(1, scoreboard.bout.score(Fencer.RED))
        assertNull(scoreboard.pool)

        scoreboard.startPool(names.take(3))
        scoreboard.recordScore()
        assertEquals(emptyMap(), scoreboard.pool!!.scores)

        scoreboard.openPoolBout(3)
        assertEquals(1, scoreboard.bout.score(Fencer.RED))
        assertEquals(emptyList(), scoreboard.results)
    }

    @Test
    fun `nothing is recorded once undo leaves the pool bout not begun`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 1)
        scoreboard.handle(RefereeAction.Undo)

        scoreboard.recordScore()

        assertEquals(emptyMap(), scoreboard.pool!!.scores)
    }

    @Test
    fun `the pool table counts recorded bouts only, ordered by wins, then points scored minus received, then points scored, then entry order`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(4))
        // The order of 4: Anna–David, Bertil–Cecilia, Anna–Cecilia, Bertil–David, Cecilia–David, Anna–Bertil.
        fun fence(place: Int, red: Int, blue: Int, record: Boolean = true) {
            scoreboard.openPoolBout(place)
            scoreboard.award(Fencer.RED, red)
            scoreboard.award(Fencer.BLUE, blue)
            scoreboard.handle(RefereeAction.RecordDouble)
            if (record) scoreboard.recordScore()
        }
        fence(0, 5, 2)
        fence(1, 3, 3)
        fence(2, 1, 4)
        fence(3, 2, 2)
        fence(4, 9, 0, record = false)

        assertEquals(
            listOf(
                PoolRow("Cecilia", won = 1, tied = 1, lost = 0, scored = 7, received = 4),
                PoolRow("Anna", won = 1, tied = 0, lost = 1, scored = 6, received = 6),
                PoolRow("Bertil", won = 0, tied = 2, lost = 0, scored = 5, received = 5),
                PoolRow("David", won = 0, tied = 1, lost = 1, scored = 4, received = 7),
            ),
            scoreboard.pool!!.table,
        )
    }

    @Test
    fun `while a pool is open the ruleset, the bout length, the point cap and doubles keep the values of its start, and the device settings change`() {
        val scoreboard = scoreboard()
        val kept = Ruleset("Kept")
        scoreboard.handle(RefereeAction.SaveRuleset(kept))
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2)))
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, doublesOn = true)))
        scoreboard.startPool(names.take(3))

        scoreboard.handle(RefereeAction.ChangeSettings(Settings(flashOn = true, soundOn = true)))
        scoreboard.handle(RefereeAction.SaveRuleset(Ruleset("Mine")))
        scoreboard.handle(RefereeAction.DeleteRuleset(kept))
        scoreboard.handle(RefereeAction.AddSharedRuleset(Ruleset("Shared").sharedText()))
        val bout = scoreboard.openPoolBout(0)

        assertEquals(Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, doublesOn = true, flashOn = true, soundOn = true), bout.settings)
        assertEquals(listOf("Kept", "Shared"), bout.customRulesets.map { it.label })
    }

    @Test
    fun `the names of a pool bout cannot be changed while it is on the scoreboard, and can after New bout`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)

        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
        assertEquals("Anna", scoreboard.bout.names[Fencer.RED])

        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
        assertEquals("Zed", scoreboard.bout.names[Fencer.RED])
    }

    @Test
    fun `New bout during a pool bout starts a plain bout and leaves the pool as it was`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 2)
        scoreboard.recordScore()
        scoreboard.award(Fencer.RED, 1)

        val bout = scoreboard.handle(RefereeAction.NewBout)

        assertEquals(emptyMap(), bout.names)
        assertNull(scoreboard.pool!!.onScoreboard)
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 2, Fencer.BLUE to 0)), scoreboard.pool!!.scores)
        assertEquals(listOf(mapOf(Fencer.RED to 3, Fencer.BLUE to 0)), scoreboard.results.map { it.scores })
    }

    @Test
    fun `ending the pool clears it, unlocks the settings and leaves the bout on the scoreboard`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.BLUE, 1)

        scoreboard.endPool()
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(pointCap = 5)))
        scoreboard.handle(RefereeAction.NameFencer(Fencer.BLUE, "Zed"))

        assertNull(scoreboard.pool)
        assertEquals(1, scoreboard.bout.score(Fencer.BLUE))
        assertEquals(5, scoreboard.bout.nextSettings.pointCap)
        assertEquals("Zed", scoreboard.bout.names[Fencer.BLUE])
    }

    @Test
    fun `one pool at a time`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(3))
        scoreboard.startPool(names.take(4))

        assertEquals(names.take(3), scoreboard.pool!!.names)
    }

    @Test
    fun `a pool with recorded scores comes back unchanged at the next launch, its settings still fixed`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2)))
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, doublesOn = true)))
        scoreboard.startPool(listOf("Anna", "Bertil Ölund", "Cecilia", "David"))
        scoreboard.openPoolBout(1)
        scoreboard.award(Fencer.RED, 3)
        scoreboard.recordScore()
        scoreboard.handle(RefereeAction.NewBout)
        val pool = scoreboard.pool

        val nextLaunch = Scoreboard(store) {}
        nextLaunch.handle(RefereeAction.ChangeSettings(Settings(pointCap = 5)))
        nextLaunch.handle(RefereeAction.NewBout)

        assertEquals(pool, nextLaunch.pool)
        assertEquals(pool!!.order, nextLaunch.pool!!.order)
        assertEquals(Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, doublesOn = true), nextLaunch.bout.nextSettings)
    }

    @Test
    fun `a pool bout on the scoreboard is still the pool bout at the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(2)
        scoreboard.award(Fencer.BLUE, 2)

        val nextLaunch = Scoreboard(store) {}
        nextLaunch.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
        nextLaunch.award(Fencer.RED, 1)
        nextLaunch.recordScore()

        assertEquals(2, nextLaunch.pool!!.onScoreboard)
        assertEquals(nextLaunch.pool!!.order[2], nextLaunch.bout.names)
        assertEquals(mapOf(2 to mapOf(Fencer.RED to 1, Fencer.BLUE to 2)), nextLaunch.pool!!.scores)
    }

    @Test
    fun `an ended pool is gone at the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)
        scoreboard.endPool()

        assertNull(Scoreboard(store) {}.pool)
    }

    @Test
    fun `stored pool text with a name the bout would not keep as written gives no pool at the next launch`() {
        val store = InMemoryBoutStore()
        Scoreboard(store) {}.startPool(names.take(3))
        val padded = store.pool!!.replace("name ${names[0]}", "name  ${names[0]}")

        assertNotNull(Scoreboard(InMemoryBoutStore(pool = store.pool)) {}.pool)
        assertNull(Scoreboard(InMemoryBoutStore(pool = padded)) {}.pool)
    }

    @Test
    fun `a stored pool that cannot be read is no pool, and the bout, the settings and the results come back as before`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.award(Fencer.RED, 1)
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(pointCap = 7)))
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.BLUE, 2)
        val bout = scoreboard.bout
        val results = scoreboard.results

        val stored = store.pool!!
        listOf(
            stored.replace("\n", "\nfrom a later release\n"),
            "$stored\nfrom a later release",
            "$stored\nscore 1 2",
            "$stored\nscore 3 1 0",
            stored.replaceFirst("\n0\n", "\n-1\n"),
            "not a pool",
            "",
        ).forEach { unreadable ->
            val nextLaunch = Scoreboard(InMemoryBoutStore(store.text, store.results, unreadable)) {}

            assertNull(nextLaunch.pool)
            // The count of exchanges ended is not written out.
            assertEquals(bout.copy(exchange = 0), nextLaunch.bout)
            assertEquals(results, nextLaunch.results)
            nextLaunch.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
            assertEquals("Zed", nextLaunch.bout.names[Fencer.RED])
        }
    }

    @Test
    fun `two tabs share the pool, and each records the score of its own bout`() {
        val store = InMemoryBoutStore()
        val one = Scoreboard(store) {}
        val other = Scoreboard(store) {}
        one.startPool(names.take(3))
        other.startPool(names.take(4))
        assertEquals(names.take(3), other.pool!!.names)

        one.openPoolBout(0)
        other.openPoolBout(1)
        one.award(Fencer.RED, 1)
        other.award(Fencer.BLUE, 2)
        one.recordScore()
        other.recordScore()

        val scores = mapOf(0 to mapOf(Fencer.RED to 1, Fencer.BLUE to 0), 1 to mapOf(Fencer.RED to 0, Fencer.BLUE to 2))
        assertEquals(scores, one.pool!!.scores)
        assertEquals(scores, other.pool!!.scores)

        other.endPool()
        assertNull(one.pool)

        // A new pool from the other tab: the bout on this scoreboard is none of its bouts.
        other.startPool(listOf("Xavier", "Yrjö", "Zoe"))
        one.award(Fencer.RED, 1)
        one.recordScore()
        assertNull(one.pool!!.onScoreboard)
        assertEquals(emptyMap(), one.pool!!.scores)
    }

    @Test
    fun `after two tabs, the bout stored last is still its pool bout at the next launch, whichever tab stored the pool last`() {
        val store = InMemoryBoutStore()
        val one = Scoreboard(store) {}
        val other = Scoreboard(store) {}
        one.startPool(names.take(3))
        one.openPoolBout(0)
        other.openPoolBout(2)
        other.award(Fencer.BLUE, 1)
        one.award(Fencer.RED, 1)
        one.recordScore()
        other.award(Fencer.BLUE, 1)

        val nextLaunch = Scoreboard(store) {}

        assertEquals(2, nextLaunch.pool!!.onScoreboard)
        assertEquals(nextLaunch.pool!!.order[2], nextLaunch.bout.names)

        // A third tab, on a plain bout, stores its bout last.
        val plain = Scoreboard(InMemoryBoutStore()) {}.also { it.award(Fencer.RED, 1) }
        store.text = plain.bout.toText()
        assertNull(Scoreboard(store) {}.pool!!.onScoreboard)
    }

    // The pool's settings, started in one tab, and the other tab's own, chosen before the pool started.
    private val poolSettings = Settings(boutLength = 2.minutes, pointCap = 7, doublesOn = true)
    private val ownSettings = Settings(ruleset = Ruleset.NORDIC_3_2, flashOn = true)

    private fun twoTabs(store: InMemoryBoutStore = InMemoryBoutStore()): Pair<Scoreboard, Scoreboard> {
        val one = Scoreboard(store) {}
        val other = Scoreboard(store) {}
        one.handle(RefereeAction.ChangeSettings(poolSettings))
        other.handle(RefereeAction.ChangeSettings(ownSettings))
        return one to other
    }

    @Test
    fun `in a second tab a pool bout is fenced under the pool's settings, and the tab's next settings show them`() {
        val (one, other) = twoTabs()
        one.startPool(names.take(3))

        // A bout not begun takes them at once, as a settings change does.
        assertEquals(poolSettings.copy(flashOn = true), other.bout.settings)
        val bout = other.openPoolBout(1)

        assertEquals(poolSettings.copy(flashOn = true), bout.settings)
        assertEquals(poolSettings.copy(flashOn = true), other.bout.nextSettings)
    }

    @Test
    fun `in a second tab a plain New bout while the pool is open is under the pool's settings`() {
        val (one, other) = twoTabs()
        one.startPool(names.take(3))

        other.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, pointCap = 3)))
        val bout = other.handle(RefereeAction.NewBout)

        assertEquals(poolSettings, bout.settings)
    }

    @Test
    fun `in a second tab a tournament's pool bout is fenced under the tournament's settings`() {
        val (one, other) = twoTabs()
        one.startPool(listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida"), pools = 2)

        assertEquals(poolSettings.copy(flashOn = true), other.openPoolBout(0, pool = 1).settings)
    }

    @Test
    fun `a bout the second tab had begun before the pool started keeps its settings until New bout, with the pool's as its next settings`() {
        val (one, other) = twoTabs()
        fun scoreThree() = listOf(RefereeAction.EnterHit(Fencer.RED, 3), RefereeAction.ConfirmExchange).forEach { other.handle(it) }
        scoreThree()
        val begun = other.bout.settings
        one.startPool(names.take(3))

        // A hit of 3 scores only under Nordic 3–2, the bout's own ruleset.
        scoreThree()
        assertEquals(begun, other.bout.settings)
        assertEquals(6, other.bout.score(Fencer.RED))
        assertEquals(poolSettings.copy(flashOn = true), other.bout.nextSettings)

        assertEquals(poolSettings.copy(flashOn = true), other.handle(RefereeAction.NewBout).settings)
    }

    @Test
    fun `at launch the next settings are the pool's, whichever tab stored its bout last, and when the stored bout cannot be read`() {
        val store = InMemoryBoutStore()
        val (one, _) = twoTabs(store)
        one.startPool(names.take(3))

        assertEquals(poolSettings.copy(flashOn = true), Scoreboard(store) {}.bout.nextSettings)
        assertEquals(poolSettings, Scoreboard(InMemoryBoutStore("not a bout", pool = store.pool)) {}.bout.nextSettings)

        // The tab that started the pool stores its bout last.
        one.handle(RefereeAction.SwapSides)
        assertEquals(poolSettings, Scoreboard(store) {}.bout.nextSettings)
    }

    @Test
    fun `a pool under a custom ruleset the second tab does not hold is chosen and listed there, not saved, and stays chosen after End pool`() {
        val store = InMemoryBoutStore()
        val one = Scoreboard(store) {}
        val other = Scoreboard(store) {}
        val custom = Ruleset("Club rules", hits = listOf(2, 1), pointCap = 6)
        one.handle(RefereeAction.SaveRuleset(custom))
        one.startPool(names.take(3))

        assertEquals(custom, other.bout.nextSettings.ruleset)
        assertEquals(custom, other.bout.rulesets.last())
        assertEquals(emptyList(), other.bout.customRulesets)
        assertEquals(null, other.bout.rulesetNameProblem("Club rules", null))

        other.endPool()
        // A reload of the other tab, which stored its bout when it met the pool.
        assertEquals(custom, Scoreboard(store) {}.bout.nextSettings.ruleset)
        other.handle(RefereeAction.ChangeSettings(other.bout.nextSettings.copy(flashOn = true)))
        assertEquals(custom, other.bout.nextSettings.ruleset)
        assertEquals(custom, other.bout.rulesets.last())
    }

    @Test
    fun `the pool's custom ruleset, shared, is added in a tab that does not hold it`() {
        val store = InMemoryBoutStore()
        val one = Scoreboard(store) {}
        val other = Scoreboard(store) {}
        val custom = Ruleset("Club rules", hits = listOf(2, 1), pointCap = 6)
        one.handle(RefereeAction.SaveRuleset(custom))
        one.startPool(names.take(3))

        other.handle(RefereeAction.AddSharedRuleset(custom.sharedText()))

        assertEquals(listOf(custom), other.bout.customRulesets)
        assertEquals(1, other.bout.rulesets.count { it == custom })
    }

    @Test
    fun `with a store that keeps nothing, the pool lasts while the scoreboard runs`() {
        val scoreboard = Scoreboard(object : BoutStore by InMemoryBoutStore() {
            override fun readPool(): String? = null
        }) {}
        scoreboard.startPool(names.take(3))
        scoreboard.openPoolBout(0)
        scoreboard.award(Fencer.RED, 1)
        scoreboard.recordScore()

        assertEquals(mapOf(0 to mapOf(Fencer.RED to 1, Fencer.BLUE to 0)), scoreboard.pool!!.scores)
    }

    @Test
    fun `with no pool started, no pool is stored`() {
        val store = InMemoryBoutStore()
        val scoreboard = Scoreboard(store) {}
        scoreboard.award(Fencer.RED, 1)
        scoreboard.handle(RefereeAction.NewBout)

        assertNull(store.pool)
    }
}
