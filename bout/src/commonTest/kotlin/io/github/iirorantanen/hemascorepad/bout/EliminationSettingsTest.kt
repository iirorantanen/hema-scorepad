package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val threeDoubles = Ruleset("Three doubles", doubleLimit = 3, doubleLimitOn = true)

/** The bout length and the point cap of the elimination's own (ADR 0054). */
class EliminationSettingsTest {
    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    private fun Scoreboard.change(changed: Settings.() -> Settings) = handle(RefereeAction.ChangeSettings(bout.nextSettings.changed()))

    private fun Scoreboard.choose(changed: Settings.() -> Settings) = chooseEliminationSettings(eliminationSettings!!.changed())

    /** A scoreboard with a tournament of 8 fencers in two pools under 2:00 and a point cap of 5, unless [before] changes them, every pool bout won 1–0 on Red. */
    private fun tournament(
        store: BoutStore = InMemoryBoutStore(),
        enter: Scoreboard.() -> Unit = { award(Fencer.RED, 1) },
        before: Scoreboard.() -> Unit = {},
    ) = Scoreboard(store) {}.apply {
        change { copy(simpleModeOn = false) }
        change { copy(boutLength = 2.minutes, pointCap = 5) }
        before()
        startPool((1..8).map { "Fencer $it" }, pools = 2)
        fencePools(enter)
    }

    private fun Scoreboard.fencePools(enter: Scoreboard.() -> Unit = { award(Fencer.RED, 1) }) {
        tournament!!.pools.forEachIndexed { pool, it ->
            it.order.indices.forEach { place ->
                openPoolBout(place, pool)
                enter()
                confirm(Question.RecordScore)
            }
        }
        assertTrue(tournament!!.poolsRecorded)
        handle(RefereeAction.NewBout)
    }

    private val Scoreboard.elimination get() = tournament!!.elimination!!

    @Test
    fun `every elimination bout is fenced under the values chosen, and the rest stays as at Start tournament`() {
        listOf(false, true).forEach { double ->
            val scoreboard = tournament {
                change { copy(ruleset = threeDoubles) }
                change { copy(boutLength = 2.minutes, pointCap = 5, doublesOn = true) }
            }
            scoreboard.choose { copy(boutLength = 4.minutes, pointCap = 7) }
            scoreboard.confirm(Question.StartElimination(4, double))

            scoreboard.openEliminationBout(0)

            assertEquals(4.minutes, scoreboard.bout.settings.boutLength)
            assertEquals(4.minutes, scoreboard.bout.timeRemaining)
            assertEquals(7, scoreboard.bout.settings.pointCap)
            assertEquals(threeDoubles, scoreboard.bout.settings.ruleset)
            assertTrue(scoreboard.bout.settings.doublesOn)
            assertFalse(scoreboard.bout.nextSettings.simpleModeOn)
        }
    }

    @Test
    fun `Start elimination's question names both values just before the line on the pool scores, with Single and with Double`() {
        val scoreboard = tournament()
        fun body(double: Boolean = false) = scoreboard.text(Question.StartElimination(4, double))?.body

        assertEquals("The top 4 of the ranking go on.\nBout length 2:00, point cap 5.\nPool scores can no longer be recorded.", body())
        scoreboard.choose { copy(boutLength = 3.minutes, pointCap = 10) }
        assertEquals("The top 4 of the ranking go on.\nBout length 3:00, point cap 10.\nPool scores can no longer be recorded.", body())
        assertEquals(
            "The top 4 of the ranking go on.\nDouble elimination: a fencer goes out at their second lost bout.\nBout length 3:00, point cap 10.\nPool scores can no longer be recorded.",
            body(double = true),
        )
        scoreboard.choose { copy(timerOn = false) }
        assertEquals("Bout length off, point cap 10.", body()?.lines()?.get(1))
        scoreboard.choose { copy(timerOn = true, pointCapOn = false) }
        assertEquals("Bout length 3:00, point cap off.", body()?.lines()?.get(1))
    }

    @Test
    fun `under hit points the question names the hit points, also with the point cap's switch off, and in simple mode the point cap`() {
        fun line(scoreboard: Scoreboard) = scoreboard.text(Question.StartElimination(4))?.body?.lines()?.get(1)
        val hitPoints = Ruleset("Hit points", hits = listOf(1), hitPoints = true)

        val scoreboard = tournament(enter = { handle(RefereeAction.EnterHit(Fencer.RED, 1)).also { handle(RefereeAction.ConfirmExchange) } }) { change { copy(ruleset = hitPoints) } }
        scoreboard.choose { copy(boutLength = 3.minutes, pointCap = 10, pointCapOn = false) }
        assertEquals("Bout length 3:00, hit points 10.", line(scoreboard))

        // In simple mode every bout is under Points only, whatever the referee's own ruleset.
        val simple = tournament { change { copy(ruleset = hitPoints) }.also { change { copy(simpleModeOn = true) } } }
        simple.choose { copy(boutLength = 3.minutes, pointCap = 10, pointCapOn = true) }
        assertEquals("Bout length 3:00, point cap 10.", line(simple))
    }

    /** The stored text from its line "elimination" on, up to the first seed. */
    private fun InMemoryBoutStore.eliminationHead() = pool!!.substringAfter("\nelimination\n").substringBefore("\nseed ")

    @Test
    fun `the values are stored with the elimination, in a single and in a double one, with and without a role, and come back at the next launch`() {
        listOf(false to "-\nsettings 240000000000 true 7 true", true to "-\nformat double\nsettings 240000000000 true 7 true").forEach { (double, stored) ->
            val store = InMemoryBoutStore()
            val scoreboard = tournament(store)
            scoreboard.choose { copy(boutLength = 4.minutes, pointCap = 7) }
            scoreboard.confirm(Question.StartElimination(4, double))

            assertEquals(stored, store.eliminationHead())
            assertTrue(store.pool!!.endsWith("\nrole referee"))
            // As a tournament started on v1.9 is stored, without a role.
            val withoutRole = InMemoryBoutStore(store.text, store.results, store.pool!!.removeSuffix("\nrole referee"))
            listOf(store, withoutRole).forEach {
                val nextLaunch = Scoreboard(it) {}
                assertEquals(scoreboard.elimination, nextLaunch.elimination)
                assertEquals(4.minutes to 7, nextLaunch.eliminationSettings!!.let { settings -> settings.boutLength to settings.pointCap })
                nextLaunch.openEliminationBout(1)
                assertEquals(4.minutes to 7, nextLaunch.bout.settings.let { settings -> settings.boutLength to settings.pointCap })
            }
        }
    }

    @Test
    fun `the values are stored when only a switch differs, and not when they are the tournament's`() {
        fun stored(changed: Settings.() -> Settings): String {
            val store = InMemoryBoutStore()
            tournament(store).apply { choose(changed) }.confirm(Question.StartElimination(4))
            return store.eliminationHead()
        }

        assertEquals("-\nsettings 120000000000 false 5 true", stored { copy(timerOn = false) })
        assertEquals("-\nsettings 120000000000 true 5 false", stored { copy(pointCapOn = false) })
        assertEquals("-", stored { copy(boutLength = 4.minutes).copy(boutLength = 2.minutes) })
    }

    @Test
    fun `an elimination stored by v1_9, without the values, is under the tournament's`() {
        val settings = "120000000000 true 5 true POINTS_ONLY false false false false STANDARD false false false false false"
        val stored = "tournament K7PQ2M\nname Anna\nname Bertil\nname Cecilia\nname David\nname Eva\nname Frida" +
            "\npool\n$settings\n-\nname Anna\nname David\nname Eva\nscore 0 3 1\nscore 1 0 2\nscore 2 4 0" +
            "\npool\n$settings\n-\nname Bertil\nname Cecilia\nname Frida\nscore 0 1 3\nscore 1 2 0\nscore 2 5 4" +
            "\nelimination\n-\nseed Anna\nseed Cecilia\nseed Eva\nseed Bertil"

        val scoreboard = Scoreboard(InMemoryBoutStore(pool = stored)) {}
        scoreboard.openEliminationBout(0)

        assertEquals(listOf("Anna", "Bertil"), scoreboard.bout.names.values.toList())
        assertEquals(2.minutes to 5, scoreboard.bout.settings.let { it.boutLength to it.pointCap })
    }

    @Test
    fun `stored values that cannot be read make no tournament, and the bout stays`() {
        val store = InMemoryBoutStore()
        val scoreboard = tournament(store)
        scoreboard.choose { copy(boutLength = 4.minutes, pointCap = 7) }
        scoreboard.confirm(Question.StartElimination(4))
        val line = "settings 240000000000 true 7 true"
        assertTrue("\n$line\n" in store.pool!!)

        listOf(
            "settings 240000000000 true 7",
            "settings",
            "$line true",
            "$line POINTS_ONLY",
            "settings 29000000000 true 7 true",
            "settings 240000000000 true 0 true",
            "settings 240000000000 yes 7 true",
            "settings long true 7 true",
            "$line\n$line",
        ).forEach { unreadable ->
            val nextLaunch = Scoreboard(InMemoryBoutStore(store.text, store.results, store.pool!!.replace(line, unreadable))) {}
            assertNull(nextLaunch.tournament, unreadable)
            assertEquals(scoreboard.bout.nextSettings, nextLaunch.bout.nextSettings)
        }
        // Lines a stored elimination has in one order: the format, the values, the seeds.
        val afterSeeds = store.pool!!.replace("\n$line", "").replace("\nrole ", "\n$line\nrole ")
        assertNull(Scoreboard(InMemoryBoutStore(store.text, store.results, afterSeeds)) {}.tournament)
    }

    @Test
    fun `an elimination bout ends at the elimination's point cap, not at the tournament's, and undo opens it again`() {
        val scoreboard = tournament()
        scoreboard.choose { copy(pointCap = 7) }
        scoreboard.confirm(Question.StartElimination(4))
        scoreboard.openEliminationBout(0)

        // The point past the point cap does not count.
        scoreboard.award(Fencer.RED, 8)
        assertEquals(7, scoreboard.bout.score(Fencer.RED))
        scoreboard.handle(RefereeAction.Undo)
        assertEquals(6, scoreboard.bout.score(Fencer.RED))
        scoreboard.award(Fencer.BLUE, 1)
        assertEquals(1, scoreboard.bout.score(Fencer.BLUE))
    }

    @Test
    fun `at Start elimination a bout that has not begun takes the values, one that has begun keeps its own, and a plain bout after it has them`() {
        fun started(before: Scoreboard.() -> Unit) = tournament().apply {
            before()
            choose { copy(boutLength = 4.minutes, pointCap = 7) }
            assertEquals(2.minutes, bout.settings.boutLength)
            confirm(Question.StartElimination(4))
        }

        val notBegun = started { openPoolBout(0) }
        assertEquals(4.minutes, notBegun.bout.timeRemaining)
        assertEquals(7, notBegun.bout.settings.pointCap)

        val begun = started { award(Fencer.RED, 1) }
        assertEquals(2.minutes, begun.bout.settings.boutLength)
        assertEquals(5, begun.bout.settings.pointCap)

        // Undone to its start, the bout has not begun.
        begun.handle(RefereeAction.Undo)
        assertEquals(4.minutes, begun.bout.timeRemaining)
        assertEquals(7, begun.bout.settings.pointCap)

        begun.award(Fencer.RED, 1)
        begun.handle(RefereeAction.NewBout)
        assertEquals(4.minutes, begun.bout.timeRemaining)
        assertEquals(7, begun.bout.settings.pointCap)
    }

    @Test
    fun `during the elimination the settings show its values and do not change them, and after End tournament they stay and can be changed`() {
        val store = InMemoryBoutStore()
        val scoreboard = tournament(store)
        scoreboard.choose { copy(boutLength = 4.minutes, pointCap = 7) }
        scoreboard.confirm(Question.StartElimination(4))
        fun Scoreboard.shown() = bout.nextSettings.let { it.boutLength to it.pointCap }

        scoreboard.change { copy(boutLength = 1.minutes, timerOn = false, pointCap = 3, pointCapOn = false) }
        scoreboard.choose { copy(boutLength = 1.minutes, pointCap = 3) }
        assertEquals(4.minutes to 7, scoreboard.shown())
        assertTrue(scoreboard.bout.nextSettings.timerOn && scoreboard.bout.nextSettings.pointCapOn)
        assertEquals("Fixed for the tournament until it ends.", scoreboard.settingsNote)
        assertEquals(4.minutes to 7, scoreboard.eliminationSettings!!.let { it.boutLength to it.pointCap })

        scoreboard.confirm(Question.End)
        assertEquals(4.minutes to 7, scoreboard.shown())
        assertEquals(4.minutes to 7, Scoreboard(store) {}.shown())
        scoreboard.change { copy(boutLength = 1.minutes, pointCap = 3) }
        assertEquals(1.minutes to 3, scoreboard.shown())
    }

    @Test
    fun `the pools' settings and scores, the ranking and the seeds are the same with and without values of the elimination's own`() {
        fun started(changed: Settings.() -> Settings) = tournament().apply {
            choose(changed)
            confirm(Question.StartElimination(4))
            openEliminationBout(0)
        }.tournament!!
        val own = started { copy(boutLength = 4.minutes, pointCap = 7) }
        val same = started { this }

        assertEquals(same.pools, own.pools)
        assertEquals(same.ranking, own.ranking)
        assertEquals(same.elimination!!.seeds, own.elimination!!.seeds)
    }

    @Test
    fun `values chosen and not yet started change nothing else, are gone at the next launch, and the next tournament starts from its own`() {
        val store = InMemoryBoutStore()
        val scoreboard = tournament(store)
        val stored = store.pool
        val bout = scoreboard.bout
        scoreboard.choose { copy(boutLength = 4.minutes, pointCap = 7) }
        assertEquals(4.minutes to 7, scoreboard.eliminationSettings!!.let { it.boutLength to it.pointCap })
        assertEquals(stored, store.pool)
        assertEquals(bout, scoreboard.bout)
        assertEquals(2.minutes to 5, Scoreboard(store) {}.eliminationSettings!!.let { it.boutLength to it.pointCap })

        // Ended and started in another tab: the choice in this one was for the tournament before.
        Scoreboard(store) {}.apply { confirm(Question.End) }.apply {
            assertNull(eliminationSettings)
            startPool((1..8).map { "Fencer $it" }, pools = 2)
            fencePools()
        }
        assertEquals(2.minutes to 5, scoreboard.eliminationSettings!!.let { it.boutLength to it.pointCap })
    }

    @Test
    fun `a bout length below 30 seconds and a point cap below 1 are raised to those, and with no tournament open nothing is chosen`() {
        val scoreboard = tournament()
        scoreboard.choose { copy(boutLength = 10.seconds, pointCap = 0) }
        assertEquals(30.seconds to 1, scoreboard.eliminationSettings!!.let { it.boutLength to it.pointCap })

        val none = Scoreboard(InMemoryBoutStore()) {}
        none.chooseEliminationSettings(Settings(pointCap = 7))
        assertNull(none.eliminationSettings)
    }

    @Test
    fun `every tab takes the values of the elimination one tab started, and Start elimination in another tab changes none`() {
        val store = InMemoryBoutStore()
        val one = tournament(store)
        val other = Scoreboard(store) {}
        other.choose { copy(boutLength = 1.minutes, pointCap = 3) }
        one.choose { copy(boutLength = 4.minutes, pointCap = 7) }
        one.confirm(Question.StartElimination(4))

        other.confirm(Question.StartElimination(8))

        assertEquals(4, other.elimination.seeds.size)
        assertEquals(4.minutes to 7, other.bout.nextSettings.let { it.boutLength to it.pointCap })
        assertEquals(4.minutes to 7, other.eliminationSettings!!.let { it.boutLength to it.pointCap })
    }
}
