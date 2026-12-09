package io.github.iirorantanen.hemascoreboard.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class SharedPoolTest {
    // In 3 pools: A Fencer 1, 6, 7, 12; B Fencer 2, 5, 8, 11; C Fencer 3, 4, 9, 10.
    private val names = (1..12).map { "Fencer $it" }

    private fun scoreboard(store: BoutStore = InMemoryBoutStore()) = Scoreboard(store) {}

    private fun Scoreboard.fence(place: Int, red: Int, blue: Int, pool: Int = 0, redWarnings: Int = 0) {
        openPoolBout(place, pool)
        repeat(red) { handle(RefereeAction.AwardPoint(Fencer.RED)) }
        repeat(blue) { handle(RefereeAction.AwardPoint(Fencer.BLUE)) }
        repeat(redWarnings) { handle(RefereeAction.RecordWarning(Fencer.RED)) }
        handle(RefereeAction.RecordDouble)
        recordScore()
    }

    /** A tournament of three pools under Nordic 3–2, 2 minutes and doubles on, with a bout of Pool B recorded. */
    private fun tournament(store: BoutStore = InMemoryBoutStore()) = scoreboard(store).apply {
        handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2)))
        handle(RefereeAction.ChangeSettings(Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, doublesOn = true)))
        startPool(names, pools = 3)
        fence(place = 0, red = 3, blue = 1, pool = 1)
    }

    @Test
    fun `Hand over on Pool B shares two lines naming the pool, the second starting with the version mark`() {
        val text = tournament().handOver(1)!!

        val lines = text.lines()
        assertEquals(2, lines.size)
        assertEquals("Pool B of a tournament, for HEMA Scorepad", lines[0])
        assertTrue(lines[1].startsWith("HSP1 "), lines[1])
    }

    @Test
    fun `only a pool of an open tournament is handed over, and only a handed-over pool is taken back`() {
        val single = scoreboard().apply { startPool(names.take(3)) }
        assertNull(single.handOver(0))
        assertNull(scoreboard().handOver(0))
        val scoreboard = tournament()
        assertNull(scoreboard.handOver(3))
        val before = scoreboard.tournament

        scoreboard.takeBack(0)
        scoreboard.takeBack(3)

        assertEquals(before, scoreboard.tournament)
        assertFalse(single.pool!!.handedOver)
    }

    @Test
    fun `a handed-over pool is with another scoreboard, its bouts do not open or record and no fencer of it is withdrawn`() {
        val scoreboard = tournament()
        scoreboard.withdraw("Fencer 11")
        scoreboard.openPoolBout(1, pool = 1)
        scoreboard.handle(RefereeAction.RecordDouble)
        val bout = scoreboard.bout

        scoreboard.handOver(1)

        val b = scoreboard.tournament!!.pools[1]
        assertTrue(b.handedOver)
        // The bout on the scoreboard stays as a plain bout with its names.
        assertNull(b.onScoreboard)
        assertEquals(bout, scoreboard.bout)
        assertFalse(scoreboard.canRecordScore)
        assertFalse(scoreboard.namesFixed)

        scoreboard.openPoolBout(2, pool = 1)
        scoreboard.withdraw("Fencer 2")
        scoreboard.returnToPool("Fencer 11")
        scoreboard.deleteRecordedScore(0, pool = 1)
        scoreboard.rename(b.names, b.names.reversed())
        assertEquals(b, scoreboard.tournament!!.pools[1])
        assertEquals(b.order[1], scoreboard.bout.names)
        // Handed over once, until taken back.
        assertNull(scoreboard.handOver(1))
    }

    @Test
    fun `Take back makes the pool run here again with the scores it had`() {
        val scoreboard = tournament()
        val before = scoreboard.tournament!!.pools[1]
        scoreboard.handOver(1)

        scoreboard.takeBack(1)

        // Its bout recorded last is no longer on the scoreboard.
        assertEquals(before.copy(onScoreboard = null), scoreboard.tournament!!.pools[1])
        scoreboard.openPoolBout(1, pool = 1)
        assertEquals(before.order[1], scoreboard.bout.names)
        assertEquals(1, scoreboard.tournament!!.pools[1].onScoreboard)
    }

    @Test
    fun `the other pools still run while Pool B is handed over, and Pool C can be handed over too`() {
        val scoreboard = tournament()
        scoreboard.handOver(1)

        scoreboard.fence(place = 0, red = 1, blue = 0, pool = 0)
        scoreboard.fence(place = 0, red = 0, blue = 2, pool = 2)
        scoreboard.openPoolBout(1, pool = 2)
        scoreboard.handle(RefereeAction.RecordDouble)
        val next = scoreboard.nextBout()

        val pools = scoreboard.tournament!!.pools
        assertEquals(listOf(true, true, true), pools.map { 0 in it.scores })
        assertEquals(pools[2].order[2], next.names)
        assertNotNull(scoreboard.handOver(2))
        assertEquals(listOf(false, true, true), scoreboard.tournament!!.pools.map { it.handedOver })
    }

    @Test
    fun `while Pool B is handed over the elimination names it and does not start, whether or not every pool bout is recorded`() {
        val scoreboard = tournament()
        scoreboard.handOver(1)
        assertEquals("Pool B is with another scoreboard", scoreboard.tournament!!.handedOverText)

        scoreboard.takeBack(1)
        scoreboard.tournament!!.pools.forEachIndexed { pool, it -> it.order.indices.forEach { place -> scoreboard.fence(place, red = 1, blue = 0, pool = pool) } }
        scoreboard.handOver(2)
        scoreboard.handOver(1)
        assertTrue(scoreboard.tournament!!.poolsRecorded)
        assertEquals("Pool B is with another scoreboard", scoreboard.tournament!!.handedOverText)

        scoreboard.startElimination(8)
        assertNull(scoreboard.tournament!!.elimination)

        scoreboard.takeBack(1)
        assertEquals("Pool C is with another scoreboard", scoreboard.tournament!!.handedOverText)
        scoreboard.takeBack(2)
        assertNull(scoreboard.tournament!!.handedOverText)
        scoreboard.startElimination(8)
        assertNotNull(scoreboard.tournament!!.elimination)
        assertNull(scoreboard.handOver(0))
    }

    @Test
    fun `Add shared pool names the pool, then opens it with its names, bout order and recorded scores`() {
        val handing = tournament()
        val text = handing.handOver(1)!!
        val b = handing.tournament!!.pools[1]
        val other = scoreboard()
        other.handle(RefereeAction.ChangeSettings(Settings()))

        val reading = readSharedPool(text)

        assertEquals("Pool B: 4 fencers, ${isolatedName("Nordic 3–2")}", reading.line)
        assertIs<SharedPoolReading.Adds>(reading)
        other.addSharedPool(text)
        val pool = other.pool!!
        assertEquals('B', pool.letter)
        assertEquals(b.names, pool.names)
        assertEquals(b.order, pool.order)
        assertEquals(b.scores, pool.scores)
        assertEquals(b.table, pool.table)
        assertFalse(pool.handedOver)
        assertNull(other.tournament)
        assertEquals("Fixed for the pool until it ends.", other.settingsNote)
        // It runs as a single pool does.
        other.fence(place = 1, red = 2, blue = 0)
        assertEquals(setOf(0, 1), other.pool!!.scores.keys)
    }

    @Test
    fun `the pool line alone reads as the whole text, also after a messenger changed its spaces`() {
        val text = tournament().handOver(1)!!
        val line = text.lines()[1]

        assertEquals(readSharedPool(text), readSharedPool(line))
        assertEquals(readSharedPool(text), readSharedPool("  ${line.replace(" ", "\t ")}\n"))
    }

    @Test
    fun `text that is no shared pool is refused, and a newer version mark asks for a newer release`() {
        val line = tournament().handOver(1)!!.lines()[1]
        val words = line.split(' ')

        listOf(
            "",
            "Pool B of a tournament, for HEMA Scorepad",
            "HSP",
            "HSPx B ABC123 abc",
            "HSP1 B ABC123",
            "HSP0 B ${words[2]} ${words[3]}",
            "HSP1 E ${words[2]} ${words[3]}",
            "HSP1 9 ${words[2]} ${words[3]}",
            "HSP1 B ${words[2]} ${words[3].drop(4)}",
            "HSP1 B ${words[2]} ${words[3]} more",
            Ruleset.NORDIC_3_2.sharedText(),
        ).forEach { assertEquals(SharedPoolReading.NotASharedPool, readSharedPool(it), it) }
        assertEquals("This is not a shared pool", SharedPoolReading.NotASharedPool.line)

        assertEquals(SharedPoolReading.NeedsNewerRelease, readSharedPool(line.replaceFirst("HSP1", "HSP2")))
        assertEquals("This pool needs a newer release of HEMA Scorepad", SharedPoolReading.NeedsNewerRelease.line)

        val other = scoreboard()
        other.addSharedPool(line.replaceFirst("HSP1", "HSP2"))
        assertNull(other.pool)
    }

    @Test
    fun `a shared pool runs under the tournament's settings, its custom ruleset a copy, and End pool brings back the referee's own`() {
        val custom = Ruleset("Club rules", hits = listOf(3, 2, 1))
        val handing = scoreboard()
        handing.handle(RefereeAction.SaveRuleset(custom))
        handing.handle(RefereeAction.ChangeSettings(handing.bout.nextSettings.copy(boutLength = 4.minutes, pointCap = 12, doublesOn = true, simpleModeOn = false)))
        handing.startPool(names.take(6), pools = 2)
        val text = handing.handOver(0)!!
        val other = scoreboard()
        val own = Settings(ruleset = Ruleset.NORDIC_3_2, boutLength = 2.minutes, pointCap = 7, pointCapOn = false, warningsOn = true, theme = Theme.LIGHT)
        other.handle(RefereeAction.ChangeSettings(own))
        other.handle(RefereeAction.ChangeSettings(own))

        other.addSharedPool(text)
        other.handle(RefereeAction.ChangeSettings(other.bout.nextSettings.copy(ruleset = Ruleset.POINTS_ONLY, pointCap = 3)))

        val settings = other.bout.nextSettings
        assertEquals(custom, settings.ruleset)
        assertEquals(4.minutes, settings.boutLength)
        assertEquals(12, settings.pointCap)
        assertTrue(settings.pointCapOn)
        assertTrue(settings.doublesOn)
        // The referee's own settings beside them stay.
        assertTrue(settings.warningsOn)
        assertEquals(Theme.LIGHT, settings.theme)
        assertEquals(emptyList(), other.bout.customRulesets)
        assertTrue(custom in other.bout.rulesets)

        other.endPool()

        assertNull(other.pool)
        assertEquals(own, other.bout.nextSettings)
    }

    @Test
    fun `End pool on a shared pool brings back the referee's own settings in another tab too`() {
        val text = tournament().handOver(1)!!
        val store = InMemoryBoutStore()
        val one = scoreboard(store)
        val own = Settings(ruleset = Ruleset.POINTS_ONLY, boutLength = 2.minutes, pointCap = 7)
        one.handle(RefereeAction.ChangeSettings(own))
        one.addSharedPool(text)
        val two = scoreboard(store)
        assertEquals(Ruleset.NORDIC_3_2, two.bout.nextSettings.ruleset)

        one.endPool()

        assertEquals(own, two.bout.nextSettings)
        assertEquals(own, one.bout.nextSettings)
        assertEquals(own, scoreboard(store).bout.nextSettings)
    }

    @Test
    fun `a pool handed over with warnings across bouts shows the same count, and a bout lost at the warning limit reads the same`() {
        val across = Ruleset("Across", warningLimitAcrossBoutsOn = true)
        val handing = scoreboard()
        handing.handle(RefereeAction.SaveRuleset(across))
        handing.handle(RefereeAction.ChangeSettings(handing.bout.nextSettings.copy(warningsOn = true, doublesOn = true, simpleModeOn = false)))
        handing.startPool(names.take(8), pools = 2)
        // Pool A: Fencer 1, 4, 5, 8; its order of 4 has Fencer 1 Red at places 0, 2 and 5.
        handing.fence(place = 0, red = 1, blue = 0, redWarnings = 1)
        handing.fence(place = 2, red = 1, blue = 0, redWarnings = 1)
        handing.fence(place = 5, red = 1, blue = 0, redWarnings = 1)
        val a = handing.tournament!!.pools[0]
        assertEquals(Fencer.RED, a.lostBy[5])

        val other = scoreboard()
        other.addSharedPool(handing.handOver(0)!!)

        val pool = other.pool!!
        assertEquals(a.table, pool.table)
        assertEquals(3, pool.table.first { it.name == "Fencer 1" }.warnings)
        assertEquals(a.order.indices.map(a::recordedText), pool.order.indices.map(pool::recordedText))
        assertEquals(a.lostBy, pool.lostBy)
        assertEquals(a.warnings, pool.warnings)
    }

    @Test
    fun `an added shared pool and a handed-over pool both come back at the next launch`() {
        val handingStore = InMemoryBoutStore()
        val handing = tournament(handingStore)
        val text = handing.handOver(1)!!
        val otherStore = InMemoryBoutStore()
        val other = scoreboard(otherStore)
        other.handle(RefereeAction.ChangeSettings(Settings(pointCap = 7)))
        other.addSharedPool(text)

        val handingAgain = scoreboard(handingStore)
        val otherAgain = scoreboard(otherStore)

        assertEquals(handing.tournament, handingAgain.tournament)
        assertTrue(handingAgain.tournament!!.pools[1].handedOver)
        assertEquals(other.pool, otherAgain.pool)
        assertEquals('B', otherAgain.pool!!.letter)
        assertEquals(Ruleset.NORDIC_3_2, otherAgain.bout.nextSettings.ruleset)
        otherAgain.endPool()
        assertEquals(Settings(pointCap = 7), otherAgain.bout.nextSettings)
    }

    @Test
    fun `two tabs share a hand-over, each reading the stored tournament first`() {
        val store = InMemoryBoutStore()
        val one = tournament(store)
        val two = scoreboard(store)
        two.openPoolBout(1, pool = 1)

        assertNotNull(one.handOver(1))
        assertNull(two.handOver(1))
        assertTrue(two.tournament!!.pools[1].handedOver)
        assertFalse(two.canRecordScore)
        two.takeBack(1)
        assertFalse(one.tournament!!.pools[1].handedOver)
    }

    @Test
    fun `Add shared pool adds nothing while a pool or tournament is open`() {
        val text = tournament().handOver(1)!!
        val other = scoreboard()
        other.startPool(listOf("Xavier", "Yrjö", "Zoe"))

        other.addSharedPool(text)

        assertEquals(listOf("Xavier", "Yrjö", "Zoe"), other.pool!!.names)
        assertNull(other.pool!!.letter)
    }

    @Test
    fun `a tournament stored by the build before the mark reads, and gets a mark when a pool of it is first handed over`() {
        val before = listOf(
            "tournament",
            "name Anna",
            "name Bertil",
            "name Cecilia",
            "name David",
            "name Eva",
            "name Frida",
            "pool",
            "180000000000 true 10 true POINTS_ONLY false false false false STANDARD false false false false false",
            "-",
            "name Anna",
            "name David",
            "name Eva",
            "score 0 3 1",
            "pool",
            "180000000000 true 10 true POINTS_ONLY false false false false STANDARD false false false false false",
            "-",
            "name Bertil",
            "name Cecilia",
            "name Frida",
        ).joinToString("\n")
        val store = InMemoryBoutStore(pool = before)
        val scoreboard = scoreboard(store)

        val tournament = scoreboard.tournament!!
        assertEquals(listOf(listOf("Anna", "David", "Eva"), listOf("Bertil", "Cecilia", "Frida")), tournament.pools.map { it.names })
        // Kept with no mark until a pool is handed over.
        scoreboard.fence(place = 0, red = 1, blue = 0, pool = 1)
        assertEquals("tournament", store.pool!!.lines()[0])
        // A first line that is no mark, as a later release may write, reads as no tournament.
        listOf("tournament a b", "tournament ").forEach { first ->
            assertNull(scoreboard(InMemoryBoutStore(pool = store.pool!!.replaceFirst("tournament", first))).tournament, first)
        }
        val text = scoreboard.handOver(0)!!

        val mark = store.pool!!.lines()[0].removePrefix("tournament ")
        assertEquals(6, mark.length)
        assertEquals(mark, text.lines()[1].split(' ')[2])
        assertEquals(mapOf(0 to mapOf(Fencer.RED to 3, Fencer.BLUE to 1)), (readSharedPool(text) as SharedPoolReading.Adds).pool.scores)
    }

    @Test
    fun `each tournament gets its own mark at Start tournament, handed over with each of its pools`() {
        val one = tournament()
        val two = tournament()

        val marks = listOf(one.handOver(0)!!, one.handOver(1)!!, two.handOver(0)!!).map { it.lines()[1].split(' ')[2] }

        assertEquals(marks[0], marks[1])
        assertTrue(marks[0] != marks[2])
    }
}
