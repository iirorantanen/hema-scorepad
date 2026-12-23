package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Starts a pool or a tournament for a test that is not about the role. */
internal fun Scoreboard.startPool(names: List<String>, pools: Int = 1) = startPool(names, pools, Role.REFEREE)

/** Adds a shared pool, or one handed back, for a test that is not about the role. */
internal fun Scoreboard.addSharedPool(text: String) = addSharedPool(text, Role.REFEREE)

class RoleTest {
    private val six = listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida")

    private fun scoreboard(store: BoutStore = InMemoryBoutStore()) = Scoreboard(store) {}

    @Test
    fun `a pool offers Referee and Table, and a tournament Tournament manager as well`() {
        assertEquals(listOf("Referee", "Table"), rolesFor(tournament = false).map { it.label })
        assertEquals(listOf("Referee", "Table", "Tournament manager"), rolesFor(tournament = true).map { it.label })
    }

    @Test
    fun `a pool and a tournament start only with a role offered for them, and show it`() {
        val scoreboard = scoreboard()
        scoreboard.startPool(six, 1, role = null)
        scoreboard.startPool(six, 1, Role.TOURNAMENT_MANAGER)
        scoreboard.startPool(six, 2, role = null)
        assertEquals(emptyList(), scoreboard.pools)
        assertNull(scoreboard.role)

        scoreboard.startPool(six, 1, Role.TABLE)
        assertNotNull(scoreboard.pool)
        assertEquals("Your role: Table", yourRoleText(scoreboard.role))

        val tournament = scoreboard()
        tournament.startPool(six, 2, Role.TOURNAMENT_MANAGER)
        assertNotNull(tournament.tournament)
        assertEquals("Your role: Tournament manager", yourRoleText(tournament.role))
    }

    @Test
    fun `the line that says why a start waits asks for a role until one offered is chosen`() {
        assertEquals("Choose your role", roleProblem(null, tournament = false))
        assertEquals("Choose your role", roleProblem(Role.TOURNAMENT_MANAGER, tournament = false))
        assertNull(roleProblem(Role.REFEREE, tournament = false))
        assertEquals("Choose your role", roleProblem(null, tournament = true))
        assertNull(roleProblem(Role.TOURNAMENT_MANAGER, tournament = true))
    }

    @Test
    fun `a chosen Tournament manager is no longer chosen where a pool is started, and the other roles stay chosen`() {
        assertNull(Role.TOURNAMENT_MANAGER.whereOffered(tournament = false))
        assertEquals(Role.TOURNAMENT_MANAGER, Role.TOURNAMENT_MANAGER.whereOffered(tournament = true))
        listOf(Role.REFEREE, Role.TABLE).forEach { assertEquals(it, it.whereOffered(tournament = false)) }
    }

    @Test
    fun `the role comes back at the next launch, in the elimination too, and is gone once the pool or tournament ends`() {
        listOf(1 to Role.REFEREE, 1 to Role.TABLE, 2 to Role.REFEREE, 2 to Role.TABLE, 2 to Role.TOURNAMENT_MANAGER).forEach { (pools, role) ->
            val store = InMemoryBoutStore()
            scoreboard(store).startPool(six, pools, role)
            assertEquals(role, scoreboard(store).role)
            if (pools > 1) {
                scoreboard(store).apply {
                    fencePools()
                    startElimination(4)
                    openEliminationBout(0)
                }
                assertNotNull(scoreboard(store).tournament!!.elimination)
                assertEquals(role, scoreboard(store).role)
            }
            scoreboard(store).endPool()
            assertNull(scoreboard(store).role)
        }
    }

    @Test
    fun `Change replaces the role of a pool and of a tournament, also during the elimination, and changes nothing else`() {
        val store = InMemoryBoutStore()
        val pool = scoreboard(store).apply { startPool(six, 1, Role.REFEREE) }
        val bouts = pool.pool!!.order
        pool.changeRole(Role.TABLE)
        assertEquals(Role.TABLE, scoreboard(store).role)
        assertEquals(bouts, pool.pool!!.order)
        // A pool has no Tournament manager.
        pool.changeRole(Role.TOURNAMENT_MANAGER)
        assertEquals(Role.TABLE, pool.role)

        val tournament = scoreboard().apply { startPool(six, 2, Role.TABLE) }
        tournament.changeRole(Role.TOURNAMENT_MANAGER)
        assertEquals(Role.TOURNAMENT_MANAGER, tournament.role)
        tournament.fencePools()
        tournament.startElimination(4)
        val seeds = tournament.tournament!!.elimination!!.seeds
        tournament.changeRole(Role.REFEREE)
        assertEquals(Role.REFEREE, tournament.role)
        assertEquals(seeds, tournament.tournament!!.elimination!!.seeds)
    }

    @Test
    fun `with no pool or tournament open there is no role to change`() {
        val scoreboard = scoreboard()
        scoreboard.changeRole(Role.TABLE)
        assertNull(scoreboard.role)
        assertEquals(emptyList(), scoreboard.pools)
    }

    // Written by v1.9, before roles.
    private val settingsOfV1x9 = "180000000000 true 10 true POINTS_ONLY false false false false STANDARD false true false false false"

    @Test
    fun `a pool stored by v1_9 opens with no role, and can be given one`() {
        val stored = "$settingsOfV1x9\n0\nname Anna\nname Bertil\nname Cecilia\nscore 0 3 1\nscore 1 0 2\nwithdrawn Anna"
        val store = InMemoryBoutStore(pool = stored)
        val scoreboard = scoreboard(store)
        assertEquals("Your role: not chosen", yourRoleText(scoreboard.role))
        assertEquals("3–1", scoreboard.pool!!.recordedText(0))
        assertEquals(setOf("Anna"), scoreboard.pool!!.withdrawn)

        scoreboard.changeRole(Role.TABLE)
        assertEquals("Your role: Table", yourRoleText(scoreboard(store).role))
        assertEquals("3–1", scoreboard(store).pool!!.recordedText(0))
    }

    @Test
    fun `a tournament stored by v1_9 opens with no role, and can be given one, before and during the elimination`() {
        val pools = "tournament K7PQ2M\nname Anna\nname Bertil\nname Cecilia\nname David\nname Eva\nname Frida" +
            "\npool\n$settingsOfV1x9\n-\nname Anna\nname David\nname Eva\nscore 0 3 1\nscore 1 0 2\nscore 2 4 0" +
            "\npool\n$settingsOfV1x9\n-\nname Bertil\nname Cecilia\nname Frida\nscore 0 1 3\nscore 1 2 0\nscore 2 5 4"
        val elimination = "\nelimination\n-\nseed Anna\nseed Cecilia\nseed Eva\nseed Bertil\nscore 0 2 1"
        listOf(pools, pools + elimination).forEach { stored ->
            val store = InMemoryBoutStore(pool = stored)
            val scoreboard = scoreboard(store)
            val before = scoreboard.tournament!!
            assertEquals("Your role: not chosen", yourRoleText(scoreboard.role))

            scoreboard.changeRole(Role.TOURNAMENT_MANAGER)
            assertEquals("Your role: Tournament manager", yourRoleText(scoreboard(store).role))
            val after = scoreboard(store).tournament!!
            assertEquals(before.ranking, after.ranking)
            assertEquals(before.elimination, after.elimination)
        }
    }

    @Test
    fun `a stored role this release does not know reads as no pool and no tournament`() {
        listOf(1, 2).forEach { pools ->
            val store = InMemoryBoutStore()
            scoreboard(store).startPool(six, pools, Role.TABLE)
            store.pool = store.pool!!.replace("role table", "role organiser")
            assertEquals(emptyList(), scoreboard(store).pools)
        }
    }

    @Test
    fun `a shared pool is added only with Referee or Table chosen, and one handed back leaves the tournament its role`() {
        val first = scoreboard().apply { startPool(six, 2, Role.TOURNAMENT_MANAGER) }
        val text = first.handOver(1)!!
        val other = scoreboard()
        other.addSharedPool(text, role = null)
        other.addSharedPool(text, Role.TOURNAMENT_MANAGER)
        assertNull(other.pool)
        assertEquals("Choose your role", addProblem(other.sharedPoolReading(text), Role.TOURNAMENT_MANAGER))
        assertNull(addProblem(other.sharedPoolReading(text), Role.TABLE))
        assertNull(addProblem(other.sharedPoolReading("no shared pool"), role = null))
        other.addSharedPool(text, Role.TABLE)
        assertEquals("Your role: Table", yourRoleText(other.role))

        assertNull(addProblem(first.sharedPoolReading(other.handBack()!!), role = null))
        first.addSharedPool(other.handBack()!!, role = null)
        assertEquals(false, first.pools[1].handedOver)
        assertEquals(Role.TOURNAMENT_MANAGER, first.role)
    }

    @Test
    fun `the role is in nothing the scoreboard shares, reports, keeps as a result or sends`() {
        // The pool and the tournament as v1.9 stored them, so every scoreboard has the one mark.
        val pool = "$settingsOfV1x9\n-\nname Anna\nname Bertil\nname Cecilia\nshared B K7PQ2M $settingsOfV1x9"
        val tournament = "tournament K7PQ2M\nname Anna\nname Bertil\nname Cecilia\nname David\nname Eva\nname Frida" +
            "\npool\n$settingsOfV1x9\n-\nname Anna\nname David\nname Eva\npool\n$settingsOfV1x9\n-\nname Bertil\nname Cecilia\nname Frida"

        fun leaving(stored: String, role: Role?): List<String?> {
            val store = InMemoryBoutStore(pool = stored)
            val scoreboard = scoreboard(store)
            role?.let(scoreboard::changeRole)
            assertEquals(role, scoreboard.role)
            scoreboard.openPoolBout(0)
            scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
            val sent = scoreboard.bout.judgeText("Anna")
            val log = scoreboard.bout.shareText()
            scoreboard.recordScore()
            scoreboard.handle(RefereeAction.NewBout)
            val results = scoreboard.results.shareText { "" }
            val report = scoreboard.tournament?.reportText("2026-12-23") ?: scoreboard.pool!!.reportText("2026-12-23")
            return listOf(sent, log, results, report, scoreboard.handBack(), scoreboard.handOver(1))
        }
        val shared = leaving(pool, role = null)
        assertNotNull(shared[4])
        rolesFor(tournament = false).forEach { assertEquals(shared, leaving(pool, it)) }
        val handedOver = leaving(tournament, role = null)
        assertNotNull(handedOver[5])
        rolesFor(tournament = true).forEach { assertEquals(handedOver, leaving(tournament, it)) }
    }

    private fun Scoreboard.fencePools() = pools.forEachIndexed { index, pool ->
        pool.order.indices.forEach { place ->
            openPoolBout(place, index)
            handle(RefereeAction.AwardPoint(Fencer.RED))
            recordScore()
        }
    }
}
