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

    private fun JoinedScoreboards<String>.joined(device: String, name: String? = null, role: Role = Role.TABLE, pool: String? = null, tournament: Tournament? = null): JoinedScoreboards<String> {
        val asked = assertNotNull(ask(join(device.lowercase(), name, role, pool), device))
        return asked.list.waiting.singleOrNull { it.device == device }?.let { asked.accept(it.code, tournament) } ?: asked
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
        val tournament = host().tournament!!

        assertEquals("Asking to join: Anna, Table (${anna.code})", joined.asking(anna, tournament))
        assertEquals("Asking to join: Referee (${other.code})", joined.asking(other, tournament))
        assertEquals("Anna, Table, code ${anna.code}", joined.askingName(anna, tournament))
        assertEquals(waitingText(anna.code), joined.told("A"))
        assertNull(joined.told("C"))
    }

    @Test
    fun `a scoreboard that ends its pool while it asks to join can be given one once accepted`() {
        val asked = JoinedScoreboards<String>().ask(join("a", pool = "B K7M2QX"), "A")!!
        val code = asked.list.waiting.single().code

        assertEquals(emptyList(), asked.accept(code, null).free)
        assertEquals(listOf(1), asked.has("A", null).accept(code, null).free)
    }

    /** Pool B of a tournament, handed over as text, and the scoreboard that runs it. */
    private class AsText(val host: Scoreboard) {
        val other = Scoreboard(InMemoryBoutStore()) {}.apply { addSharedPool(host.handOver(1)!!) }
        val key = other.sharedPoolKey!!
        val tournament get() = host.tournament!!
    }

    @Test
    fun `a scoreboard with a pool given as text names it as it asks, and once accepted its scores are taken`() {
        val b = AsText(host())
        val asked = JoinedScoreboards<String>().ask(join("a", "Anna", pool = b.key), "A")!!
        val anna = asked.list.waiting.single()

        assertEquals("Asking to join: Anna, Table · Pool B (${anna.code})", asked.asking(anna, b.tournament))
        assertEquals("Anna, Table, Pool B, code ${anna.code}", asked.askingName(anna, b.tournament))
        assertNull(asked.takesFrom("A"))

        val joined = asked.accept(anna.code, b.tournament)
        assertEquals(1, joined.takesFrom("A"))
        assertEquals(JOINED_TEXT, joined.told("A"))
        assertEquals("With Anna, Table", joined.handedOverText(1))
        assertEquals("With Anna, Table · Disconnected", joined.drop("A").handedOverText(1))
    }

    @Test
    fun `the first scoreboard accepted with a pool holds it, and a second one's scores are not taken, also once the first is gone`() {
        val b = AsText(host())
        val two = JoinedScoreboards<String>().joined("A", "Anna", pool = b.key, tournament = b.tournament).joined("B", "Bea", pool = b.key, tournament = b.tournament)

        assertEquals("With Anna, Table", two.handedOverText(1))
        assertNull(two.takesFrom("B"))
        assertEquals(NO_MORE_TEXT, two.told("B"))
        assertEquals(1, two.takesFrom("A"))
        // Connecting again is no new acceptance.
        val again = two.drop("A").drop("B").joined("B", "Bea", pool = b.key, tournament = b.tournament)
        assertEquals(NO_MORE_TEXT, again.told("B"))
        assertEquals("With Anna, Table · Disconnected", again.handedOverText(1))
    }

    @Test
    fun `a scoreboard whose app was closed asks again under another identifier, and holds its pool once accepted`() {
        val b = AsText(host())
        val gone = JoinedScoreboards<String>().joined("A", "Anna", pool = b.key, tournament = b.tournament).drop("A")

        val back = gone.joined("AGAIN", "Anna", pool = b.key, tournament = b.tournament)

        assertEquals(1, back.takesFrom("AGAIN"))
        assertEquals("With Anna, Table 2", back.handedOverText(1))
        // Also over the link of before, not yet known to be gone.
        val same = JoinedScoreboards<String>().joined("A", pool = b.key, tournament = b.tournament).ask(join("new", pool = b.key), "A")!!
        assertEquals(listOf("A"), same.devices)
    }

    @Test
    fun `a pool taken back is taken no more, also after that scoreboard connects again or the pool is handed over again`() {
        val b = AsText(host())
        val joined = JoinedScoreboards<String>().joined("A", "Anna", pool = b.key, tournament = b.tournament)
        b.host.takeBack(1)

        val taken = joined.following(b.tournament)
        assertEquals(NO_MORE_TEXT, taken.told("A"))
        assertNull(taken.takesFrom("A"))

        b.host.handOver(1)
        val again = taken.drop("A").joined("A", "Anna", pool = b.key, tournament = b.tournament)
        assertEquals(NO_MORE_TEXT, again.told("A"))
        assertEquals(emptyList(), again.free)
        // It ends the pool, and can be given another.
        assertEquals(JOINED_TEXT, again.has("A", null).told("A"))
        assertEquals(listOf(1), again.has("A", null).free)
    }

    @Test
    fun `a pool ended on the joined scoreboard is held no more, also where it ended while the link was down`() {
        val b = AsText(host())
        val joined = JoinedScoreboards<String>().joined("A", pool = b.key, tournament = b.tournament)

        assertEquals(setOf(1), joined.held)
        assertEquals(setOf(1), joined.has("A", b.key).held)
        assertEquals(emptySet(), joined.has("A", null).held)
        assertEquals(emptySet(), joined.drop("A").joined("A").held)
    }

    @Test
    fun `a scoreboard that connects again by itself is taken back only in the place it holds`() {
        val joined = JoinedScoreboards<String>().joined("A").drop("A")
        fun again(id: String) = assertIs<TournamentRequest.Join>(readTournamentRequest(joinTournamentText(id, Role.TABLE, null, "", again = true)))

        assertTrue(again("a").again)
        assertFalse(join("a").again)
        assertTrue(joined.takesBack(again("a")))
        assertFalse(joined.takesBack(again("b")))
        assertTrue(joined.takesBack(join("b")))
    }

    @Test
    fun `a scoreboard reads which tournament it asks to join, and whether its pool is from another`() {
        val b = AsText(host())

        assertEquals(TournamentRequest.Which, readTournamentRequest(ASK_TOURNAMENT_TEXT))
        assertFalse(fromAnotherTournament(b.key, b.tournament.whichText))
        assertTrue(fromAnotherTournament(b.key, host().apply { handOver(0) }.tournament!!.whichText))
        // A tournament kept by a build before the mark, with no pool handed over since.
        assertTrue(fromAnotherTournament(b.key, b.tournament.copy(mark = null).whichText))
        // A scoreboard that has no tournament open answers nothing: it lets the request go.
        assertFalse(fromAnotherTournament(b.key, ""))
        assertEquals("This pool is from another tournament", SharedPoolReading.FromAnotherTournament.line)
    }

    @Test
    fun `a scoreboard that asks again over the same link asks once, or keeps its place`() {
        val joined = JoinedScoreboards<String>().joined("A")
        assertEquals(joined, joined.ask(join("a"), "A"))

        val asked = joined.ask(join("b"), "B")!!
        assertEquals(listOf("b"), asked.ask(join("b"), "B")!!.list.waiting.map { it.id })
        assertEquals(listOf("opened again"), asked.ask(join("opened again"), "B")!!.list.waiting.map { it.id })
    }

    @Test
    fun `a scoreboard accepted with a pool leaves the pools of the others, and holds none that is not handed over or not of the tournament`() {
        val b = AsText(host())
        val a = Scoreboard(InMemoryBoutStore()) {}.apply { addSharedPool(b.host.handOver(0)!!) }
        val both = JoinedScoreboards<String>().joined("A", "Anna", pool = b.key, tournament = b.tournament).joined("B", "Bea", pool = a.sharedPoolKey, tournament = b.tournament)

        assertEquals(listOf("With Bea, Table", "With Anna, Table"), listOf(0, 1).map(both::handedOverText))
        assertEquals(both, both.accept(0, b.tournament))
        val asked = both.ask(join("c"), "C")!!
        assertEquals(asked, asked.accept(0, b.tournament))
        assertNull(both.joined("C", pool = "B another", tournament = b.tournament).takesFrom("C"))
        assertNull(both.joined("C", tournament = b.tournament).takesFrom("C"))
        b.host.takeBack(0)
        assertNull(JoinedScoreboards<String>().joined("C", pool = a.sharedPoolKey, tournament = b.tournament).takesFrom("C"))
    }

    @Test
    fun `the line of a joined scoreboard's pool says whether its scores were sent, or that no more are taken`() {
        assertEquals("Scores sent", scoresSentText('B', sent = true, noMore = false))
        assertEquals("Scores not sent yet", scoresSentText('B', sent = false, noMore = false))
        assertEquals("The tournament takes no more scores for Pool B", scoresSentText('B', sent = false, noMore = true))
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
        assertEquals("With Anna, Table · Disconnected", arrived.drop("A").handedOverText(1))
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
        assertEquals("With Anna, Table · Disconnected", arrived.drop("A").handedOverText(1))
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
        listOf("", "5", "5 other", "6 leave", "5 part x 1", "5 scores 1 1", "5 scores 1 3 2\nx", "5 scores 1 0 2\nx", joinTournamentText("", Role.TABLE, null, ""), joinTournamentText("a", Role.TOURNAMENT_MANAGER, null, ""), joinText("a", "Anna")).forEach { assertNull(readTournamentRequest(it), it) }
    }

    @Test
    fun `a scoreboard is accepted once it is told so, or that a pool waits`() {
        listOf(JOINED_TEXT, poolWaitsText(3, 2), NO_MORE_TEXT).forEach { assertTrue(acceptedInTournament(it), it) }
        listOf(waitingText(37), JUDGES_FULL_TEXT, LET_GO_TEXT, OVER_TEXT, "6 pool 3 2", "5 none 3 2", "5 pool 3 0").forEach { assertFalse(acceptedInTournament(it), it) }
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

    private val asking = JoinedTournament(4821, "a", Role.TABLE, away = "Looking for scoreboard 4821")

    @Test
    fun `a joined scoreboard waits under its code, and once accepted its place is held, also while its link is down`() {
        val waiting = asking.told(waitingText(37), hasPool = false)!!
        assertEquals(asking.copy(code = 37, away = null), waiting)
        assertFalse(waiting.disconnected().holding)

        val accepted = waiting.told(JOINED_TEXT, hasPool = false)!!
        assertEquals(asking.copy(accepted = true, holding = true, away = null), accepted)
        assertEquals(asking.copy(holding = true, away = "Disconnected"), accepted.disconnected())
        assertTrue(accepted.told(NO_MORE_TEXT, hasPool = true)!!.noMore)
        // Its place freed while it was away: it waits as at first.
        assertFalse(accepted.told(waitingText(38), hasPool = false)!!.holding)
    }

    @Test
    fun `a joined scoreboard the host lets go for good holds no place, and one let go to connect again is told nothing`() {
        val accepted = asking.told(JOINED_TEXT, hasPool = true)!!

        assertEquals(asking.copy(away = "Disconnected"), accepted.told(LET_GO_TEXT, hasPool = true))
        assertEquals(asking.copy(away = "Full: four scoreboards"), asking.told(JUDGES_FULL_TEXT, hasPool = false))
        assertEquals(asking.copy(away = "Disconnected", noMore = true), accepted.told(OVER_TEXT, hasPool = true))
        assertEquals(asking.copy(away = "Disconnected"), accepted.told(OVER_TEXT, hasPool = false))
        assertNull(accepted.told("", hasPool = true))
    }

    @Test
    fun `the tournament takes no more of a pool until another one is open`() {
        val noMore = asking.told(NO_MORE_TEXT, hasPool = true)!!

        assertTrue(noMore.poolChanged(sent = false, another = false).noMore)
        assertFalse(noMore.poolChanged(sent = false, another = true).noMore)
        assertFalse(asking.poolChanged(sent = false, another = false).noMore)
        assertTrue(asking.poolChanged(sent = true, another = false).scoresSent)
    }
}

/** A joined scoreboard's requests, one at a time, answered by a host that keeps them in [asked]. */
class PoolReadsTest {
    private val asked = mutableListOf<String>()
    private val told = mutableListOf<String>()
    private val pools = mutableListOf<String>()
    private val sent = mutableListOf<String>()
    private var failed = 0
    private val reads = reads()

    private fun reads(webBluetooth: Boolean = false) = PoolReads(
        startRead = { asked.add("read") },
        startPartRead = { asked.add("read part") },
        startWrite = { asked.add(it) },
        take = { told += it },
        takePool = { pools += it },
        sent = { sent += it },
        fail = { failed++ },
        webBluetooth = webBluetooth,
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
    fun `where a read also comes as a notification, an empty read changes nothing and an empty notification still does`() {
        val reads = reads(webBluetooth = true)
        fun notified(text: String) = reads.notified(text.encodeToByteArray())
        reads.subscribed()

        // As Chrome gives a read: the notification just before the read is back.
        notified("")
        reads.read(ByteArray(0))
        assertEquals(emptyList(), told)

        notified(READ_TEXT)
        // Told to read again, and of a newer value, while the read is on its way.
        notified(JOINED_TEXT)
        notified(READ_TEXT)
        notified(waitingText(37))
        reads.read(waitingText(37).encodeToByteArray())
        assertEquals(listOf(JOINED_TEXT), told)
        assertEquals(listOf("read", "read", "read"), asked)
        notified(JOINED_TEXT)
        reads.read(JOINED_TEXT.encodeToByteArray())
        assertEquals(listOf(JOINED_TEXT, JOINED_TEXT), told)

        notified("")
        assertEquals("", told.last())
    }

    @Test
    fun `a request that fails gives up, and gives no pool`() {
        reads.subscribed()
        reads.read(null)
        reads.wrote(false)
        reads.partRead(null)
        assertEquals(3, failed)

        PoolReads({ false }, { false }, { false }, { }, { pools += it }, { }, { failed++ }).subscribed()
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

    /** The parts of a pool the host was written, in order, as it reads them. */
    private fun written() = asked.map { readTournamentRequest(it) }.filterIsInstance<TournamentRequest.Scores>()

    /** What the host gathers of the parts written. */
    private fun gathered(parts: List<TournamentRequest.Scores> = written()) = ReturnedParts<String>().let { host -> parts.mapNotNull { host.add("A", it) } }

    @Test
    fun `a pool of eight fencers with the longest names and every bout recorded goes back whole, each part in one Bluetooth value`() {
        val host = Scoreboard(InMemoryBoutStore()) {}.apply { startPool((10..25).map { "語".repeat(LONGEST_NAME - 2) + it }, pools = 2) }
        val other = Scoreboard(InMemoryBoutStore()) {}.apply { addSharedPool(host.handOver(1)!!) }
        other.pool!!.order.indices.forEach {
            other.openPoolBout(it)
            repeat(3) { other.handle(RefereeAction.AwardPoint(Fencer.RED)) }
            other.recordScore()
        }
        val text = other.handBack()!!
        reads.subscribed()
        reads.send(text)
        read(JOINED_TEXT)
        while (sent.isEmpty()) reads.wrote(true)

        assertEquals(listOf(text), sent)
        assertEquals(listOf(text), gathered())
        assertTrue(written().size > 1)
        assertTrue(asked.all { it.encodeToByteArray().size <= 512 })
        host.takeReturned(1, gathered().single())
        assertEquals(other.pool!!.scores, host.tournament!!.pools[1].scores)
        assertEquals(28, host.tournament!!.pools[1].scores.size)
    }

    @Test
    fun `a pool changed while it is sent arrives as it was, then as it is, and never as a mix`() {
        val (before, after) = listOf("a", "b").map { it.repeat(1_000) }
        reads.subscribed()
        reads.send(before)
        read(JOINED_TEXT)
        reads.wrote(true)
        reads.send(after)
        repeat(5) { reads.wrote(true) }

        assertEquals(listOf(before, after), sent)
        assertEquals(listOf(before, after), gathered())
        // Nothing more goes while nothing changes.
        val requests = asked.size
        reads.send(after)
        assertEquals(requests, asked.size)
    }

    @Test
    fun `a pool cut off on its way back never counts, in part or with the parts of the next`() {
        reads.subscribed()
        reads.send("a".repeat(1_000))
        read(JOINED_TEXT)
        repeat(3) { reads.wrote(true) }
        val (first, second, third) = written()

        assertEquals(emptyList(), gathered(listOf(first, second)))
        assertEquals(emptyList(), gathered(listOf(first, third)))
        assertEquals(emptyList(), gathered(listOf(first, second, first, third)))
        assertEquals(emptyList(), gathered(listOf(first, second, third.copy(number = 9))))
        assertEquals(listOf("a".repeat(1_000)), gathered(listOf(first, second, first, second, third)))
        // Another scoreboard's parts do not mix in, and a link that dropped starts over.
        val host = ReturnedParts<String>()
        listOf("A" to first, "B" to first, "A" to second).forEach { (device, part) -> assertNull(host.add(device, part)) }
        host.drop("A")
        assertNull(host.add("A", third))
    }

    @Test
    fun `a pool ended and given again unchanged goes back again`() {
        reads.subscribed()
        reads.send("whole")
        read(JOINED_TEXT)
        reads.wrote(true)

        reads.send(null)
        reads.send("whole")
        reads.wrote(true)

        assertEquals(listOf("whole", "whole"), sent)
    }

    @Test
    fun `a pool goes back only while the host takes it, and after the host was told which pool it is`() {
        reads.subscribed()
        reads.send("scores")
        read(waitingText(37))
        assertEquals(listOf("read"), asked)
        notified(NO_MORE_TEXT)
        assertEquals(listOf("read"), asked)

        reads.send(null)
        notified(poolWaitsText(3, 1))
        part("3 1\nwhole")
        reads.write(hasPoolText("B K7M2QX"))
        reads.send("whole")
        reads.wrote(true)
        reads.wrote(true)

        assertEquals(listOf(hasPoolText("B K7M2QX"), "5 scores 1 1 1\nwhole"), asked.takeLast(2))
        assertEquals(listOf("whole"), sent)
    }

    /** The parts written of a pool that is [stopped] while its first part is on its way. */
    private fun writtenUntil(stopped: () -> Unit): Int {
        reads.subscribed()
        reads.send("a".repeat(1_000))
        read(JOINED_TEXT)
        stopped()
        reads.wrote(true)
        assertEquals(emptyList(), sent)
        return written().size
    }

    @Test
    fun `a pool ended on its way back is not sent on`() = assertEquals(1, writtenUntil { reads.send(null) })

    @Test
    fun `a pool the host takes no more on its way back is not sent on`() = assertEquals(1, writtenUntil { notified(NO_MORE_TEXT) })

    @Test
    fun `a part the host does not have is asked for ten times at most`() {
        reads.subscribed()
        read(poolWaitsText(3, 2))
        repeat(10) { part("") }

        assertEquals(1, failed)
        assertEquals(emptyList(), pools)
    }
}
