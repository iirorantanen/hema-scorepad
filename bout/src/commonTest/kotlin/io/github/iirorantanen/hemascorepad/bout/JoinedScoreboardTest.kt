package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The scoreboards that join a tournament, each device by a name in capitals and its identifier by the same in small letters. */
class JoinedScoreboardTest {
    // In 2 pools of 8, each name as long as a name can be.
    private val names = (10..25).map { "語".repeat(LONGEST_NAME - 2) + it }

    private fun scoreboard() = Scoreboard(InMemoryBoutStore()) {}

    private fun host(names: List<String> = this.names) = scoreboard().apply { startPool(names, pools = 2) }

    private fun Scoreboard.recordAll(pool: Int) = tournament!!.pools[pool].order.indices.forEach { place ->
        openPoolBout(place, pool)
        repeat(3) { handle(RefereeAction.AwardPoint(Fencer.RED)) }
        handle(RefereeAction.RecordWarning(Fencer.BLUE))
        recordScore()
    }

    private fun join(id: String, name: String? = null, role: Role = Role.TABLE, pool: String? = null) =
        assertIs<TournamentRequest.Join>(readTournamentRequest(joinTournamentText(id, role, pool, name.orEmpty())))

    private fun JoinedScoreboards<String>.joined(device: String, name: String? = null, role: Role = Role.TABLE, pool: String? = null): JoinedScoreboards<String> {
        val asked = assertNotNull(ask(join(device.lowercase(), name, role, pool), device))
        return asked.list.waiting.singleOrNull { it.device == device }?.let { asked.accept(it.code) } ?: asked
    }

    /** What [device] reads of the pool waiting for it, part by part as a joined scoreboard asks, or null while none waits. */
    private fun JoinedScoreboards<String>.arriving(device: String): String? {
        val (transfer, parts) = readPoolWaits(told(device).orEmpty()) ?: return null
        return (1..parts).joinToString("") { part(device, TournamentRequest.Part(transfer, it))!!.substringAfter('\n') }
    }

    @Test
    fun `a scoreboard asks to join with its name and role, and with no name with its role`() {
        val joined = assertNotNull(JoinedScoreboards<String>().ask(join("a", "Anna"), "A")?.ask(join("b", role = Role.REFEREE), "B"))
        val (anna, other) = joined.list.waiting

        assertEquals("Asking to join: Anna, Table (${anna.code})", joined.asking(anna))
        assertEquals("Asking to join: Referee (${other.code})", joined.asking(other))
        assertEquals("Anna, Table, code ${anna.code}", joined.askingName(anna))
        assertEquals(waitingText(anna.code), joined.told("A"))
        assertNull(joined.told("C"))
    }

    @Test
    fun `a scoreboard that ends its pool while it asks to join can be given one once accepted`() {
        val asked = JoinedScoreboards<String>().ask(join("a", pool = "B K7M2QX"), "A")!!
        val code = asked.list.waiting.single().code

        assertEquals(emptyList(), asked.accept(code).free)
        assertEquals(listOf(1), asked.has("A", null).accept(code).free)
    }

    @Test
    fun `a scoreboard refused or gone before it was accepted asks no more`() {
        val asked = JoinedScoreboards<String>().joined("A").ask(join("b"), "B")!!
        assertEquals(listOf("A", "B"), asked.devices)
        assertEquals(asked, asked.has("C", "B K7M2QX"))

        listOf(asked.refuse(asked.list.waiting.single().code), asked.leave("B")).forEach {
            assertEquals(listOf("A"), it.devices)
            assertNull(it.told("B"))
        }
    }

    @Test
    fun `joined scoreboards show by name and role, with the place where there is no name or two read alike`() {
        val joined = JoinedScoreboards<String>().joined("A", "Anna").joined("B").joined("C", "Bea").joined("D", "Anna")
        val tournament = host().tournament!!

        assertEquals(listOf("Anna, Table 1", "Table 2", "Bea, Table", "Anna, Table 4"), (1..4).map(joined::shownAs))
        assertEquals("Bea, Table gone", joined.drop("C").listedAs(3, tournament))
        assertEquals("Anna, Table", joined.remove(4).shownAs(1))
    }

    @Test
    fun `four scoreboards hold a place, gone or not, and a fifth finds the tournament full until one is removed`() {
        val four = JoinedScoreboards<String>().joined("A").joined("B").joined("C").joined("D").drop("B")

        assertNull(four.ask(join("e"), "E"))
        assertEquals(1, four.remove(2).ask(join("e"), "E")?.list?.waiting?.size)
        assertEquals(1, four.leave("C").ask(join("e"), "E")?.list?.waiting?.size)
    }

    @Test
    fun `a scoreboard back in its place needs no acceptance and shows the name and the role it now has`() {
        val back = JoinedScoreboards<String>().joined("A", "Anna").drop("A").ask(join("a", "Ann", Role.REFEREE), "A")

        assertEquals("Ann, Referee", back?.shownAs(1))
        assertEquals(JOINED_TEXT, back?.told("A"))
    }

    @Test
    fun `a pool of eight fencers with the longest names and every bout recorded arrives whole, at the scoreboard it is given to`() {
        val host = host()
        host.recordAll(pool = 1)
        host.withdraw(host.tournament!!.pools[1].names[2])
        val before = host.tournament!!.pools[1]
        val joined = JoinedScoreboards<String>().joined("A", "Anna").joined("B").give(1, 1, host.handOver(1)!!)
        val other = scoreboard()

        val text = assertNotNull(joined.arriving("A"))
        assertTrue(readPoolWaits(joined.told("A")!!)!!.second > 1)
        other.addSharedPool(text, Role.TABLE)

        val pool = other.pool!!
        assertEquals(listOf(before.names, before.scores, before.warnings, before.withdrawn), listOf(pool.names, pool.scores, pool.warnings, pool.withdrawn))
        assertEquals(before.settings.ruleset, pool.settings.ruleset)
        assertEquals(Role.TABLE, other.role)
        // No other scoreboard reads a part of it, joined or not.
        assertEquals(JOINED_TEXT, joined.told("B"))
        listOf("B", "C").forEach { assertNull(joined.part(it, TournamentRequest.Part(1, 1))) }
    }

    @Test
    fun `every part of a pool fits one Bluetooth value`() {
        val host = host()
        host.recordAll(pool = 0)
        val joined = JoinedScoreboards<String>().joined("A").give(1, 0, host.handOver(0)!!)
        val (transfer, parts) = readPoolWaits(joined.told("A")!!)!!

        assertTrue((1..parts).all { joined.part("A", TournamentRequest.Part(transfer, it))!!.encodeToByteArray().size <= 512 })
        assertNull(joined.part("A", TournamentRequest.Part(transfer, parts + 1)))
        assertNull(joined.part("A", TournamentRequest.Part(transfer, 0)))
        assertNull(joined.part("A", TournamentRequest.Part(transfer + 1, 1)))
    }

    @Test
    fun `a pool shows with the scoreboard it is given to, which has one pool at a time`() {
        val host = host()
        val joining = scoreboard()
        val given = JoinedScoreboards<String>().joined("A", "Anna").joined("B").give(1, 1, host.handOver(1)!!)

        assertEquals("With Anna, Table", given.handedOverText(1))
        assertNull(given.handedOverText(0))
        assertEquals(listOf(2), given.free)
        assertEquals(emptyList(), given.drop("B").free)
        assertEquals("Anna, Table", given.listedAs(1, host.tournament!!))
        assertEquals(given, given.give(1, 0, "another"))

        joining.addSharedPool(given.arriving("A")!!, Role.TABLE)
        val arrived = given.has("A", joining.sharedPoolKey)

        assertEquals("Anna, Table · Pool B", arrived.listedAs(1, host.tournament!!))
        assertEquals("Anna, Table · Pool B gone", arrived.drop("A").listedAs(1, host.tournament!!))
        assertEquals(JOINED_TEXT, arrived.told("A"))
        // Arrived, so its link going down changes nothing of the pool.
        assertEquals("With Anna, Table", arrived.drop("A").handedOverText(1))
        assertEquals(listOf(2), arrived.free)

        joining.endPool()
        val ended = arrived.has("A", joining.sharedPoolKey)

        assertEquals(listOf(1, 2), ended.free)
        assertNull(ended.handedOverText(1))
    }

    @Test
    fun `a pool cut off on its way has not arrived, and is sent again when that scoreboard joins again without a pool`() {
        val host = host()
        val given = JoinedScoreboards<String>().joined("A", "Anna").give(1, 1, host.handOver(1)!!)

        val cut = given.drop("A")
        assertEquals("With Anna, Table · Not arrived", cut.handedOverText(1))

        val again = cut.joined("A", "Anna")
        assertEquals("With Anna, Table", again.handedOverText(1))
        assertEquals(given.told("A"), again.told("A"))

        // It arrived, and the link dropped before the host was told so.
        val key = scoreboard().apply { addSharedPool(given.arriving("A")!!, Role.TABLE) }.sharedPoolKey
        val arrived = cut.joined("A", "Anna", pool = key)
        assertEquals(JOINED_TEXT, arrived.told("A"))
        assertEquals("With Anna, Table", arrived.drop("A").handedOverText(1))
        // Ended while the link was down: not sent again.
        assertEquals(JOINED_TEXT, arrived.drop("A").joined("A", "Anna").told("A"))
    }

    @Test
    fun `Take back ends a pool that has not arrived, and so does freeing the place`() {
        val host = host()
        val given = JoinedScoreboards<String>().joined("A", "Anna").give(1, 1, host.handOver(1)!!)
        assertEquals(given, given.following(host.tournament!!))
        // Nor is it given in another tournament, one with fewer pools here.
        val three = scoreboard().apply { startPool((1..9).map { "Fencer $it" }, pools = 3) }
        assertNull(JoinedScoreboards<String>().joined("A").give(1, 2, three.handOver(2)!!).following(host.tournament!!).handedOverText(2))
        assertNull(given.remove(1).handedOverText(1))
        assertNull(given.leave("A").handedOverText(1))

        host.takeBack(1)
        val taken = given.following(host.tournament!!)

        assertNull(taken.handedOverText(1))
        assertEquals(JOINED_TEXT, taken.told("A"))
        assertEquals(listOf(1), taken.free)
    }

    @Test
    fun `a tournament can be joined until its elimination starts`() {
        val host = host((1..6).map { "Fencer $it" })
        assertTrue(host.tournament!!.canBeJoined)
        host.recordAll(pool = 0)
        host.recordAll(pool = 1)

        host.startElimination(4)

        assertFalse(host.tournament!!.canBeJoined)
    }

    @Test
    fun `only the requests of this link version read, with a role offered for a pool and the name cleaned`() {
        assertEquals(TournamentRequest.Has(null), readTournamentRequest(hasPoolText(null)))
        assertEquals(TournamentRequest.Has("B K7M2QX"), readTournamentRequest(hasPoolText("B K7M2QX")))
        assertEquals(TournamentRequest.Leave, readTournamentRequest(LEAVE_TEXT))
        assertEquals(TournamentRequest.Part(3, 2), readTournamentRequest(askPartText(3, 2)))
        assertEquals("Anna", join("a", "\u202EAnna").name)
        listOf("", "5", "5 other", "6 leave", "5 part x 1", joinTournamentText("", Role.TABLE, null, ""), joinTournamentText("a", Role.TOURNAMENT_MANAGER, null, ""), joinText("a", "Anna")).forEach { assertNull(readTournamentRequest(it), it) }
    }

    @Test
    fun `a scoreboard is accepted once it is told so, or that a pool waits`() {
        listOf(JOINED_TEXT, poolWaitsText(3, 2)).forEach { assertTrue(acceptedInTournament(it), it) }
        listOf(waitingText(37), JUDGES_FULL_TEXT, "6 pool 3 2", "5 none 3 2", "5 pool 3 0").forEach { assertFalse(acceptedInTournament(it), it) }
    }

    @Test
    fun `only a shared pool added here is named to the host`() {
        val single = scoreboard()
        assertNull(single.sharedPoolKey)

        single.startPool(listOf("Ada", "Bo", "Cleo"))

        assertNull(single.sharedPoolKey)
    }

    @Test
    fun `the advertisement tells of Scoreboards can join beside Judges and Spectators, which read as before`() {
        val bytes = advertisedBytes(1, 4821, judgesOn = true, spectatorsOn = false, scoreboardsOn = true)

        assertEquals(Advertised(5, 1, 4821, judgesOn = true, spectatorsOn = false, scoreboardsOn = true), readAdvertised(bytes))
        assertEquals("4821517", advertisedName(1, 4821, judgesOn = true, spectatorsOn = true, scoreboardsOn = true))
        assertEquals(true, readAdvertisedName("4821504")?.scoreboardsOn)
        assertEquals(false, readAdvertisedName("4821503")?.scoreboardsOn)
    }

    @Test
    fun `the line of the joined scoreboard says what it waits for`() {
        assertEquals("Joining scoreboard 4821", joinedTournamentText(4821, null, null, accepted = false, hasPool = false))
        assertEquals("Waiting for the tournament · Code 37", joinedTournamentText(4821, null, 37, accepted = false, hasPool = false))
        assertEquals("Joined scoreboard 4821, waiting for a pool", joinedTournamentText(4821, null, null, accepted = true, hasPool = false))
        assertEquals("Joined scoreboard 4821", joinedTournamentText(4821, null, null, accepted = true, hasPool = true))
        assertEquals("Disconnected", joinedTournamentText(4821, "Disconnected", null, accepted = true, hasPool = true))
    }
}

/** A joined scoreboard's requests, one at a time, answered by a host that keeps them in [asked]. */
class PoolReadsTest {
    private val asked = mutableListOf<String>()
    private val told = mutableListOf<String>()
    private val pools = mutableListOf<String>()
    private var failed = 0
    private val reads = PoolReads(
        startRead = { asked.add("read") },
        startPartRead = { asked.add("read part") },
        startWrite = { asked.add(it) },
        take = { told += it },
        takePool = { pools += it },
        fail = { failed++ },
    )

    private fun read(text: String) = reads.read(text.encodeToByteArray())

    private fun notified(text: String) = reads.notified(text.encodeToByteArray())

    /** Answers the part asked for last with [text]. */
    private fun part(text: String) {
        reads.wrote(true)
        reads.partRead(text.encodeToByteArray())
    }

    @Test
    fun `a pool told of is asked for part by part and given once it is whole`() {
        reads.subscribed()
        read(poolWaitsText(3, 2))
        part("3 1\nfirst ")
        assertEquals(emptyList(), pools)
        part("3 2\nsecond")

        assertEquals(listOf("first second"), pools)
        assertEquals(listOf("read", "5 part 3 1", "read part", "5 part 3 2", "read part"), asked)
        // Told of it again before the host knows it arrived.
        notified(poolWaitsText(3, 2))
        assertEquals(5, asked.size)
    }

    @Test
    fun `a pool taken back on its way is not given, and the next one is asked for from its first part`() {
        reads.subscribed()
        read(poolWaitsText(3, 2))
        part("3 1\nfirst ")
        reads.wrote(true)
        notified(JOINED_TEXT)
        reads.partRead("3 2\nsecond".encodeToByteArray())
        assertEquals(emptyList(), pools)

        notified(poolWaitsText(4, 1))
        part("3 2\nsecond")
        part("4 1\nwhole")

        assertEquals(listOf("whole"), pools)
        assertEquals(0, failed)
    }

    @Test
    fun `what the scoreboard writes before it subscribed waits, and goes before a read`() {
        reads.write(hasPoolText(null))
        assertEquals(emptyList(), asked)

        reads.subscribed()

        assertEquals(listOf(hasPoolText(null)), asked)
        reads.wrote(true)
        assertEquals(listOf(hasPoolText(null), "read"), asked)
    }

    @Test
    fun `a read a notification overtook changes nothing, and nor does an empty one`() {
        reads.subscribed()
        notified(JOINED_TEXT)
        read(waitingText(37))
        notified(READ_TEXT)
        read("")

        assertEquals(listOf(JOINED_TEXT), told)
        assertEquals(listOf("read", "read"), asked)
    }

    @Test
    fun `a request that fails gives up, and gives no pool`() {
        reads.subscribed()
        reads.read(null)
        reads.wrote(false)
        reads.partRead(null)
        assertEquals(3, failed)

        PoolReads({ false }, { false }, { false }, { }, { pools += it }, { failed++ }).subscribed()
        assertEquals(4, failed)
        assertEquals(emptyList(), pools)
    }

    @Test
    fun `a pool told of again on its way goes on from the part it is at`() {
        reads.subscribed()
        read(poolWaitsText(3, 2))
        part("3 1\nfirst ")
        notified(poolWaitsText(3, 2))
        part("3 2\nsecond")

        assertEquals(listOf("first second"), pools)
    }

    @Test
    fun `a part the host does not have is asked for ten times at most`() {
        reads.subscribed()
        read(poolWaitsText(3, 2))
        repeat(10) { part("") }

        assertEquals(1, failed)
        assertEquals(emptyList(), pools)
    }
}
