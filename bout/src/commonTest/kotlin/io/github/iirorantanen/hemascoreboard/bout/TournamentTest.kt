package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

class TournamentTest {
    private val names = listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida", "Gustav")
    private fun scoreboard(store: BoutStore = InMemoryBoutStore()) = Scoreboard(store) {}
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }
    private fun Scoreboard.fence(pool: Int, place: Int, red: Int, blue: Int) {
        openPoolBout(place, pool)
        award(Fencer.RED, red)
        award(Fencer.BLUE, blue)
        handle(RefereeAction.RecordDouble)
        recordScore()
    }

    @Test
    fun `with more than one pool the lines say how many names the count of pools takes`() {
        val five = names.take(5)
        val seventeen = (1..17).map { "Fencer $it" }
        assertEquals("Enter at least 6 names for 2 pools", poolNamesProblem(five, pools = 2))
        assertEquals("At most 16 names for 2 pools", poolNamesProblem(seventeen, pools = 2))
        assertEquals("Enter at least 9 names for 3 pools", poolNamesProblem(names, pools = 3))
        assertEquals("At most 24 names for 3 pools", poolNamesProblem((1..25).map { "Fencer $it" }, pools = 3))
        assertEquals("Enter at least 12 names for 4 pools", poolNamesProblem(seventeen.take(11), pools = 4))
        assertEquals("At most 32 names for 4 pools", poolNamesProblem((1..33).map { "Fencer $it" }, pools = 4))
        assertNull(poolNamesProblem(seventeen.take(16), pools = 2))
        assertNull(poolNamesProblem(seventeen.take(12), pools = 4))
        // With one pool, today's lines.
        assertEquals("Enter at least 3 names", poolNamesProblem(names.take(2), pools = 1))
    }

    @Test
    fun `names alike in different pools keep the tournament from starting`() {
        val alike = names.take(5) + " anna "
        assertEquals("Two names are alike", poolNamesProblem(alike, pools = 2))

        val scoreboard = scoreboard()
        scoreboard.startPool(alike, pools = 2)
        assertNull(scoreboard.tournament)
        assertEquals(emptyList(), scoreboard.pools)
    }

    @Test
    fun `10 names in 3 pools are dealt in snake order of entry`() {
        val scoreboard = scoreboard()
        scoreboard.startPool((1..10).map { "Fencer $it" }, pools = 3)

        assertEquals(
            listOf(listOf(1, 6, 7), listOf(2, 5, 8), listOf(3, 4, 9, 10)).map { pool -> pool.map { "Fencer $it" } },
            scoreboard.tournament!!.pools.map { it.names },
        )
    }

    @Test
    fun `for every count of names and pools allowed, every name is dealt once and pool sizes differ by at most one`() {
        (2..4).forEach { pools ->
            (FEWEST_IN_POOL * pools..MOST_IN_POOL * pools).forEach { count ->
                val entered = (1..count).map { "Fencer $it" }
                val scoreboard = scoreboard()
                scoreboard.startPool(entered, pools)

                val dealt = scoreboard.tournament!!.pools.map { it.names }
                assertEquals(pools, dealt.size, "$count names in $pools pools")
                assertEquals(entered.toSet(), dealt.flatten().toSet())
                assertEquals(count, dealt.flatten().size)
                val sizes = dealt.map { it.size }
                assertEquals(true, sizes.max() - sizes.min() <= 1, "$count names in $pools pools: $sizes")
            }
        }
    }

    @Test
    fun `each pool's bout order is that of a pool of its size, by its fencers in dealt order`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names, pools = 2)

        val (a, b) = scoreboard.tournament!!.pools
        assertEquals(listOf("Anna", "David", "Eva"), a.names)
        assertEquals(listOf("Bertil", "Cecilia", "Frida", "Gustav"), b.names)
        val single = scoreboard().apply { startPool(b.names) }.pool!!
        assertEquals(single.order, b.order)
    }

    @Test
    fun `any bout of any pool opens on the scoreboard, and its score is recorded in that pool only`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names, pools = 2)

        val bout = scoreboard.openPoolBout(4, pool = 1)
        assertEquals(mapOf(Fencer.RED to "Frida", Fencer.BLUE to "Gustav"), bout.names)
        scoreboard.award(Fencer.BLUE, 3)
        scoreboard.recordScore()

        val (a, b) = scoreboard.tournament!!.pools
        assertEquals(emptyMap(), a.scores)
        assertEquals(mapOf(4 to mapOf(Fencer.RED to 0, Fencer.BLUE to 3)), b.scores)
        assertEquals(4, b.onScoreboard)
        assertNull(a.onScoreboard)

        // A bout of the other pool replaces it, and the first pool's bout is no longer on the scoreboard.
        scoreboard.openPoolBout(0, pool = 0)
        scoreboard.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
        assertEquals("Anna", scoreboard.bout.names[Fencer.RED])
        assertEquals(listOf(0, null), scoreboard.tournament!!.pools.map { it.onScoreboard })
    }

    @Test
    fun `Next bout and withdrawing a fencer work in each pool as in a single pool`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names, pools = 2)
        scoreboard.openPoolBout(0, pool = 1)
        scoreboard.award(Fencer.RED, 2)

        val bout = scoreboard.nextBout()

        val b = scoreboard.tournament!!.pools[1]
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 2, Fencer.BLUE to 0)), b.scores)
        assertEquals(b.order[1], bout.names)

        scoreboard.withdraw("Eva")
        scoreboard.withdraw("Frida")
        assertEquals(listOf(setOf("Eva"), setOf("Frida")), scoreboard.tournament!!.pools.map { it.withdrawn })
        // Frida fences the bout on the scoreboard: it stays as a plain bout.
        assertNull(scoreboard.tournament!!.pools[1].onScoreboard)
        scoreboard.returnToPool("Eva")
        assertEquals(listOf(emptySet(), setOf("Frida")), scoreboard.tournament!!.pools.map { it.withdrawn })
    }

    @Test
    fun `the ranking orders by bouts won per bout fenced, then the difference per bout, then points scored per bout, then entry order`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names, pools = 2)
        // Pool A, of 3: Anna–David, David–Eva, Anna–Eva.
        scoreboard.fence(0, 0, 2, 1)
        scoreboard.fence(0, 1, 2, 3)
        // Pool B, of 4: Bertil–Gustav, Cecilia–Frida, Bertil–Frida, Cecilia–Gustav, Frida–Gustav, Bertil–Cecilia.
        scoreboard.fence(1, 0, 5, 1)
        scoreboard.fence(1, 2, 5, 1)
        scoreboard.fence(1, 5, 1, 5)

        assertEquals(
            listOf(
                // Each won their one bout: Cecilia by 4 points, Eva and Anna by 1, Eva scoring 3 points to Anna's 2.
                RankingRow('B', PoolRow("Cecilia", won = 1, tied = 0, lost = 0, scored = 5, received = 1)),
                RankingRow('A', PoolRow("Eva", won = 1, tied = 0, lost = 0, scored = 3, received = 2)),
                RankingRow('A', PoolRow("Anna", won = 1, tied = 0, lost = 0, scored = 2, received = 1)),
                // More bouts won than any above, but of 3 fenced.
                RankingRow('B', PoolRow("Bertil", won = 2, tied = 0, lost = 1, scored = 11, received = 7)),
                RankingRow('A', PoolRow("David", won = 0, tied = 0, lost = 2, scored = 3, received = 5)),
                // Alike on each count: in the order entered.
                RankingRow('B', PoolRow("Frida", won = 0, tied = 0, lost = 1, scored = 1, received = 5)),
                RankingRow('B', PoolRow("Gustav", won = 0, tied = 0, lost = 1, scored = 1, received = 5)),
            ),
            scoreboard.tournament!!.ranking,
        )
    }

    @Test
    fun `a fencer with no bout fenced counts 0 on each, and the ranking shows every fencer from the start`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names.take(6), pools = 2)
        assertEquals(names.take(6), scoreboard.tournament!!.ranking.map { it.row.name })

        // Pool A, of 3: Anna, David, Eva. Pool B: Bertil, Cecilia, Frida.
        scoreboard.fence(0, 0, 1, 0)

        assertEquals(listOf("Anna", "Bertil", "Cecilia", "Eva", "Frida", "David"), scoreboard.tournament!!.ranking.map { it.row.name })
    }

    @Test
    fun `while a tournament is open the ruleset, the bout length, the point cap and doubles keep the values of its start`() {
        val scoreboard = scoreboard()
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2)))
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, doublesOn = true)))
        scoreboard.startPool(names, pools = 2)

        scoreboard.handle(RefereeAction.ChangeSettings(Settings(pointCap = 5, flashOn = true)))
        scoreboard.handle(RefereeAction.SaveRuleset(Ruleset("Mine")))
        val bout = scoreboard.openPoolBout(0, pool = 1)

        assertEquals(Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, doublesOn = true, flashOn = true), bout.settings)
        assertEquals(emptyList(), bout.customRulesets)
    }

    @Test
    fun `ending the tournament clears it, unlocks the settings and leaves the bout on the scoreboard`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(names, pools = 2)
        scoreboard.openPoolBout(1, pool = 1)
        scoreboard.award(Fencer.BLUE, 1)

        scoreboard.endPool()
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(pointCap = 5)))
        scoreboard.handle(RefereeAction.NameFencer(Fencer.BLUE, "Zed"))

        assertNull(scoreboard.tournament)
        assertEquals(emptyList(), scoreboard.pools)
        assertEquals(1, scoreboard.bout.score(Fencer.BLUE))
        assertEquals(5, scoreboard.bout.nextSettings.pointCap)
        assertEquals("Zed", scoreboard.bout.names[Fencer.BLUE])
    }

    @Test
    fun `a tournament of three pools with recorded scores comes back unchanged at the next launch, its settings still fixed`() {
        val store = InMemoryBoutStore()
        val scoreboard = scoreboard(store)
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2)))
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, doublesOn = true)))
        scoreboard.startPool((1..10).map { "Fencer $it" }, pools = 3)
        scoreboard.fence(pool = 0, place = 0, red = 3, blue = 1)
        scoreboard.fence(pool = 2, place = 4, red = 0, blue = 2)
        scoreboard.withdraw("Fencer 2")
        scoreboard.handle(RefereeAction.NewBout)
        val tournament = scoreboard.tournament

        val nextLaunch = scoreboard(store)
        nextLaunch.handle(RefereeAction.ChangeSettings(Settings(pointCap = 5)))

        assertEquals(tournament, nextLaunch.tournament)
        assertEquals(tournament!!.ranking, nextLaunch.tournament!!.ranking)
        assertEquals(Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, doublesOn = true), nextLaunch.bout.nextSettings)
        assertNull(nextLaunch.pool)
    }

    @Test
    fun `a pool bout of the tournament on the scoreboard is still that bout at the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = scoreboard(store)
        scoreboard.startPool(names, pools = 2)
        scoreboard.openPoolBout(2, pool = 1)
        scoreboard.award(Fencer.BLUE, 2)

        val nextLaunch = scoreboard(store)
        nextLaunch.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
        nextLaunch.award(Fencer.RED, 1)
        nextLaunch.recordScore()

        val pool = nextLaunch.tournament!!.pools[1]
        assertEquals(2, pool.onScoreboard)
        assertEquals(pool.order[2], nextLaunch.bout.names)
        assertEquals(mapOf(2 to mapOf(Fencer.RED to 1, Fencer.BLUE to 2)), pool.scores)
    }

    @Test
    fun `an ended tournament is gone at the next launch`() {
        val store = InMemoryBoutStore()
        val scoreboard = scoreboard(store)
        scoreboard.startPool(names, pools = 2)
        scoreboard.fence(pool = 0, place = 0, red = 1, blue = 0)
        scoreboard.endPool()

        val nextLaunch = scoreboard(store)

        assertNull(nextLaunch.tournament)
        assertEquals(emptyList(), nextLaunch.pools)
    }

    @Test
    fun `a stored tournament that cannot be read is no tournament, and its bout on the scoreboard comes back as a plain bout with its names`() {
        val store = InMemoryBoutStore()
        val scoreboard = scoreboard(store)
        scoreboard.handle(RefereeAction.ChangeSettings(Settings(pointCap = 7)))
        scoreboard.startPool(names, pools = 2)
        scoreboard.fence(pool = 0, place = 0, red = 1, blue = 0)
        scoreboard.openPoolBout(1, pool = 0)
        scoreboard.award(Fencer.BLUE, 2)
        val bout = scoreboard.bout

        val stored = store.pool!!
        val lastPool = stored.substringAfterLast("\npool\n")
        listOf(
            "$stored\nfrom a later release",
            stored.replaceFirst("\npool\n", "\npool\nfrom a later release\n"),
            stored.replace("\npool\n", "\n"),
            stored.replaceFirst("name Anna", "nome Anna"),
            stored.replaceFirst("name Anna", "name David"),
            stored.replaceFirst("name Anna", "name Anna "),
            stored.replaceFirst("name Anna\nname Bertil", "name Bertil\nname Anna"),
            stored.substringBeforeLast("\npool\n"),
            stored + "\npool\n$lastPool".repeat(3),
            stored.substringBeforeLast("\npool\n") + "\npool\n${Settings(pointCap = 3).toText()}\n" + lastPool.substringAfter("\n"),
            "$stored\nelimination\n-\nelimination\n-",
            "tournament",
        ).forEach { unreadable ->
            val nextLaunch = scoreboard(InMemoryBoutStore(store.text, store.results, unreadable))

            assertNull(nextLaunch.tournament, unreadable)
            assertNull(nextLaunch.pool)
            assertEquals(bout.copy(exchange = 0), nextLaunch.bout)
            nextLaunch.handle(RefereeAction.ChangeSettings(Settings(pointCap = 3)))
            assertEquals(3, nextLaunch.bout.nextSettings.pointCap)
            nextLaunch.handle(RefereeAction.NameFencer(Fencer.RED, "Zed"))
            assertEquals("Zed", nextLaunch.bout.names[Fencer.RED])
        }
    }

    @Test
    fun `two tabs share the tournament, and each records the score of its own bout`() {
        val store = InMemoryBoutStore()
        val one = scoreboard(store)
        val other = scoreboard(store)
        one.startPool(names, pools = 2)
        other.startPool(names.take(6), pools = 2)
        assertEquals(one.tournament, other.tournament)

        one.openPoolBout(0, pool = 0)
        other.openPoolBout(0, pool = 1)
        one.award(Fencer.RED, 1)
        other.award(Fencer.BLUE, 2)
        one.recordScore()
        other.recordScore()

        assertEquals(mapOf(0 to mapOf(Fencer.RED to 1, Fencer.BLUE to 0)), one.tournament!!.pools[0].scores)
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 0, Fencer.BLUE to 2)), one.tournament!!.pools[1].scores)
        assertEquals(one.tournament!!.pools.map { it.scores }, other.tournament!!.pools.map { it.scores })

        other.endPool()
        assertNull(one.tournament)
    }

    @Test
    fun `a pool another tab started in place of the tournament holds none of the bouts on this scoreboard`() {
        val store = InMemoryBoutStore()
        val one = scoreboard(store)
        val two = scoreboard(store)
        one.startPool(names, pools = 2)
        one.openPoolBout(0, pool = 0)
        two.openPoolBout(0, pool = 1)
        listOf(one, two).forEach { it.award(Fencer.RED, 1) }

        val third = scoreboard(store)
        third.endPool()
        third.startPool(listOf("Xavier", "Yrjö", "Zoe"))

        listOf(one, two).forEach { tab ->
            tab.recordScore()
            assertNull(tab.pool!!.onScoreboard)
            assertEquals(emptyMap(), tab.pool!!.scores)
        }
    }

    @Test
    fun `a pool bout on the scoreboard is a plain bout once another tab starts the elimination`() {
        val store = InMemoryBoutStore()
        val one = scoreboard(store)
        one.startPool(names.take(6), pools = 2)
        one.tournament!!.pools.forEachIndexed { pool, it -> it.order.indices.forEach { place -> one.fence(pool, place, red = 1, blue = 0) } }
        one.openPoolBout(0, pool = 0)
        one.award(Fencer.BLUE, 3)

        scoreboard(store).startElimination(4)

        assertEquals(listOf(null, null), one.tournament!!.pools.map { it.onScoreboard })
        assertEquals(false, one.canRecordScore)
        assertEquals(false, one.namesFixed)
    }

    @Test
    fun `a pool stored by the release before the tournament was kept reads as that pool`() {
        val before = "180000000000 true 10 true POINTS_ONLY false false false false STANDARD false true false false\n-\nname Anna\nname Bertil\nname Cecilia\nscore 0 3 1"

        val pool = scoreboard(InMemoryBoutStore(pool = before)).pool!!

        assertEquals(listOf("Anna", "Bertil", "Cecilia"), pool.names)
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 3, Fencer.BLUE to 1)), pool.scores)
    }

    @Test
    fun `one pool or tournament at a time, and a tournament does not start over a pool another tab started`() {
        val store = InMemoryBoutStore()
        val one = scoreboard(store)
        val other = scoreboard(store)
        one.startPool(names.take(3))

        other.startPool(names, pools = 2)

        assertNull(other.tournament)
        assertEquals(listOf(names.take(3)), other.pools.map { it.names })

        val alone = scoreboard()
        alone.startPool(names, pools = 2)
        alone.startPool(names.take(3))
        alone.startPool(names.take(6), pools = 2)
        assertNull(alone.pool)
        assertEquals(names, alone.tournament!!.pools.flatMap { it.names }.sortedBy(names::indexOf))
    }

    @Test
    fun `a tournament has at most four pools, and no count of pools below one starts anything`() {
        val scoreboard = scoreboard()
        scoreboard.startPool((1..15).map { "Fencer $it" }, pools = 5)
        scoreboard.startPool(names, pools = 0)

        assertEquals(emptyList(), scoreboard.pools)
    }

    @Test
    fun `with one pool chosen, the pool starts and is stored as before`() {
        val store = InMemoryBoutStore()
        scoreboard(store).startPool(names.take(3), pools = 1)

        val nextLaunch = scoreboard(store)
        assertNull(nextLaunch.tournament)
        assertEquals(listOf(names.take(3)), nextLaunch.pools.map { it.names })
    }
}
