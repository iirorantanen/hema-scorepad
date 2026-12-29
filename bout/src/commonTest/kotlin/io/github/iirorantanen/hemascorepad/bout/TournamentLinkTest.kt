package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A spectator's device that reads from a scoreboard whose tournament the test changes, one request at a time as [BoutReads] starts them. */
private class SpectatorsDevice(var scoreboard: SentTournament, var begun: Boolean = false) {
    val taken = mutableListOf<FollowedTournament>()
    var boutReads = 0

    /** What a read of a characteristic of the tournament answers, which a test can spoil. */
    var answer: (String) -> ByteArray? = { scoreboard.read(it, begun) }

    /** What a read of the bout answers, null for one that fails. */
    var boutAnswer: ByteArray? = BoutState(Settings()).judgeText().encodeToByteArray()

    /** The request on its way: the characteristic it reads. */
    var asked: String? = null
        private set
    private val reader: BoutReads = BoutReads(
        webBluetooth = false,
        startRead = { start(LINK_BOUT) },
        startOnDeckRead = { start(LINK_ON_DECK) },
        startTournamentRead = ::start,
        takeTournament = { taken += it },
        take = {},
    )

    private fun start(characteristic: String): Boolean {
        assertNull(asked, "two requests at once")
        asked = characteristic
        return true
    }

    /** Lets the request on its way come back, and gives whether there was one. */
    fun step(): Boolean {
        val characteristic = asked ?: return false
        asked = null
        when (characteristic) {
            LINK_BOUT -> {
                boutReads++
                reader.read(boutAnswer)
            }
            LINK_ON_DECK -> reader.onDeckRead(ByteArray(0))
            else -> reader.tournamentRead(answer(characteristic))
        }
        return true
    }

    /** Lets every request come back, and gives how many there were. */
    fun settle(): Int = generateSequence { step().takeIf { it } }.take(1_000).count()

    /** Lets requests come back until the [index]th part is on its way. */
    fun settleUntilPart(index: Int) {
        while (asked != LINK_TOURNAMENT_PARTS[index]) assertTrue(step(), "the part was not read")
    }

    fun subscribe() = reader.subscribed()

    fun tell() = reader.notified(READ_TEXT.encodeToByteArray())

    val shown get() = taken.lastOrNull()?.tournament
}

/** What spectators' devices are sent of the open tournament (ADR 0051). */
class TournamentLinkTest {
    private fun Scoreboard.fence(red: Int, blue: Int) {
        repeat(red) { handle(RefereeAction.AwardPoint(Fencer.RED)) }
        repeat(blue) { handle(RefereeAction.AwardPoint(Fencer.BLUE)) }
        recordScore()
    }

    private fun Scoreboard.fenceEveryPoolBout(red: Int, blue: Int) = pools.forEachIndexed { pool, it ->
        it.order.indices.forEach { place ->
            openPoolBout(place, pool)
            fence(red, blue)
        }
    }

    /** A tournament of [count] names, each 24 characters of three bytes, in [pools], with no bout fenced and the role Table. */
    private fun tournament(count: Int = 32, pools: Int = 4) =
        Scoreboard(InMemoryBoutStore()) {}.apply { startPool((1..count).map { "語".repeat(LONGEST_NAME - 1) + ('一' + it) }, pools, Role.TABLE) }

    private val Scoreboard.sent get() = SentTournament(tournament, onDeckText())

    private val Tournament.tables get() = pools.map { it.table }

    @Test
    fun `the largest tournament arrives whole, with the placings of its double elimination`() {
        val scoreboard = tournament()
        scoreboard.fenceEveryPoolBout(4, 3)
        scoreboard.handle(RefereeAction.NewBout)
        scoreboard.startElimination(16, double = true)
        while (scoreboard.tournament!!.placings == null) {
            val elimination = scoreboard.tournament!!.elimination!!
            scoreboard.openEliminationBout(elimination.places.first { it !in elimination.scores && elimination.opens(it) })
            scoreboard.fence(4, 3)
        }
        scoreboard.handle(RefereeAction.NewBout)
        val device = SpectatorsDevice(scoreboard.sent)

        device.subscribe()
        device.settle()

        val open = scoreboard.tournament!!
        val shown = assertNotNull(device.shown)
        assertEquals(32, shown.placings!!.size)
        assertEquals(open.placings, shown.placings)
        assertEquals(open.tables, shown.tables)
        assertEquals(open.elimination!!.scores, shown.elimination!!.scores)
        // An attribute of a GATT service holds 512 bytes. Room is left for warnings, doubles and a custom table order.
        val parts = LINK_TOURNAMENT_PARTS.map { scoreboard.sent.read(it, begun = false).size }
        assertTrue(parts.max() <= 512)
        assertTrue(parts.count { it > 0 } <= 24, "$parts")
    }

    @Test
    fun `the view's lines name the bout on the scoreboard and the bout on deck, in the pools and in the elimination`() {
        val scoreboard = tournament(8, 2)
        fun lines() = SpectatorsDevice(scoreboard.sent).run {
            subscribe()
            settle()
            taken.last().lines
        }
        assertEquals(emptyList(), lines())
        scoreboard.openPoolBout(0, 1)
        assertEquals(listOf(scoreboard.onScoreboardText(), scoreboard.onDeckText()), lines())

        scoreboard.fenceEveryPoolBout(1, 0)
        scoreboard.startElimination(4, double = false)
        assertEquals(emptyList(), lines())
        scoreboard.openEliminationBout(0)
        assertEquals(listOf(scoreboard.onScoreboardText(), scoreboard.onDeckText()), lines())
        assertTrue(lines().first().startsWith("On the scoreboard: Semifinals, "))
    }

    @Test
    fun `a tournament that changes while its parts are on their way never shows as a mix, and the bout is read meanwhile`() {
        val scoreboard = tournament()
        val device = SpectatorsDevice(scoreboard.sent)
        val first = scoreboard.tournament!!.tables
        device.subscribe()
        device.settle()

        scoreboard.openPoolBout(0, 0)
        scoreboard.fence(2, 1)
        device.scoreboard = scoreboard.sent
        device.tell()
        device.settleUntilPart(3)
        scoreboard.openPoolBout(0, 3)
        scoreboard.fence(5, 0)
        device.scoreboard = scoreboard.sent
        // Before the device is told of the second change: the parts of the two states come to nothing, and it reads again.
        device.settle()
        assertEquals(setOf(first, scoreboard.tournament!!.tables), device.taken.mapNotNull { it.tournament?.tables }.toSet())
        assertEquals(scoreboard.tournament!!.tables, device.shown!!.tables)

        val second = scoreboard.tournament!!.tables
        scoreboard.openPoolBout(1, 3)
        scoreboard.fence(5, 0)
        device.scoreboard = scoreboard.sent
        device.tell()
        device.settleUntilPart(2)
        val boutReads = device.boutReads
        device.tell()
        // The part on its way, then the bout before the next part.
        device.step()
        assertEquals(LINK_BOUT, device.asked)
        device.step()
        assertEquals(boutReads + 1, device.boutReads)
        // The same tournament goes on from the part it was at.
        device.settleUntilPart(3)
        device.settle()

        assertEquals(setOf(first, second, scoreboard.tournament!!.tables), device.taken.mapNotNull { it.tournament?.tables }.toSet())
        assertEquals(scoreboard.tournament!!.tables, device.shown!!.tables)
    }

    @Test
    fun `a tournament already held is not read again`() {
        val device = SpectatorsDevice(tournament().sent)
        device.subscribe()
        device.settle()

        device.tell()

        // The bout, the "On deck" line, and which tournament it is.
        assertEquals(3, device.settle())
        assertNotNull(device.shown)
    }

    @Test
    fun `a tournament cut short leaves the bout showing until it arrives whole`() {
        val device = SpectatorsDevice(tournament().sent)
        val whole = device.answer
        device.answer = { characteristic -> whole(characteristic)!!.let { if (characteristic == LINK_TOURNAMENT_PARTS[2]) it.copyOf(100) else it } }
        device.subscribe()
        device.settle()
        assertNull(device.shown)
        assertFalse(BoutState().showsTournamentView(device.taken.last()))

        device.answer = whole
        device.tell()
        device.settle()
        assertTrue(BoutState().showsTournamentView(device.taken.last()))
    }

    @Test
    fun `a read that failed is tried once more, with no word from the scoreboard`() {
        listOf(LINK_TOURNAMENT_HEAD, LINK_TOURNAMENT_PARTS[1]).forEach { failing ->
            val device = SpectatorsDevice(tournament().sent)
            val whole = device.answer
            var failures = 1
            device.answer = { characteristic -> if (characteristic == failing && failures-- > 0) null else whole(characteristic) }
            device.subscribe()
            device.settle()
            assertNotNull(device.shown)

            // One that keeps failing is let be until the scoreboard next says to read.
            device.scoreboard = tournament(8, 2).sent
            failures = Int.MAX_VALUE
            device.tell()
            assertTrue(device.settle() < 100)
            assertEquals(4, device.shown!!.pools.size)
        }
    }

    @Test
    fun `a read of the bout that failed does not keep a change of the tournament off the display`() {
        val device = SpectatorsDevice(tournament().sent)
        device.subscribe()
        device.settle()

        device.scoreboard = tournament(8, 2).sent
        device.boutAnswer = null
        device.tell()
        device.settle()

        assertEquals(2, device.shown!!.pools.size)
    }

    @Test
    fun `a tournament of an unknown form leaves the bout showing, also after one that was read`() {
        val scoreboard = tournament()
        val device = SpectatorsDevice(scoreboard.sent)
        device.subscribe()
        device.settle()
        assertNotNull(device.shown)

        listOf("a later form", "\n" + scoreboard.tournament!!.toText() + "\na later line").forEach {
            device.scoreboard = SentTournament(it)
            device.tell()
            device.settle()
            assertNull(device.shown)
            assertFalse(BoutState().showsTournamentView(device.taken.last()))
        }
    }

    @Test
    fun `a scoreboard with no tournament to read, as v1_9's, leaves the bout showing`() {
        val device = SpectatorsDevice(tournament().sent)
        device.answer = { null }
        device.subscribe()

        // The bout, the "On deck" line, and the head twice.
        assertEquals(4, device.settle())
        assertEquals(emptyList(), device.taken)
        assertFalse(BoutState().showsTournamentView(null as FollowedTournament?))
    }

    @Test
    fun `End tournament takes the view off, and a device let go keeps the last`() {
        val device = SpectatorsDevice(tournament().sent)
        device.subscribe()
        device.settle()

        // What the scoreboard answers a device that is no longer a spectator's.
        val open = device.answer
        device.answer = { ByteArray(0) }
        device.tell()
        device.settle()
        assertNotNull(device.shown)

        device.answer = open
        device.scoreboard = SentTournament(null, null)
        device.tell()
        device.settle()
        assertEquals(FollowedTournament(begun = false), device.taken.last())
    }

    @Test
    fun `the view gives way once the bout has begun, also where the bout alone does not tell, and comes back`() {
        val scoreboard = tournament()
        val device = SpectatorsDevice(scoreboard.sent)
        fun shows(): Boolean {
            device.begun = scoreboard.bout.begun
            device.tell()
            device.settle()
            return judgedBout(scoreboard.bout.judgeText())!!.showsTournamentView(device.taken.last())
        }
        assertTrue(shows())

        // A point deducted again: 0–0 in the bout sent, as one not begun.
        scoreboard.handle(RefereeAction.AwardPoint(Fencer.RED))
        scoreboard.handle(RefereeAction.DeductPoint(Fencer.RED))
        assertFalse(judgedBout(scoreboard.bout.judgeText())!!.begun)
        assertFalse(shows())

        repeat(2) { scoreboard.handle(RefereeAction.Undo) }
        assertTrue(shows())
        // The bout sent tells first that the bout timer runs.
        scoreboard.handle(RefereeAction.ToggleTimer)
        assertFalse(judgedBout(scoreboard.bout.judgeText())!!.showsTournamentView(device.taken.last()))
    }

    @Test
    fun `nothing sent holds the role chosen for the tournament, nor its mark`() {
        val scoreboard = tournament()
        scoreboard.handOver(1)
        val sent = (listOf(LINK_TOURNAMENT_HEAD) + LINK_TOURNAMENT_PARTS).fold(ByteArray(0)) { all, it -> all + scoreboard.sent.read(it, begun = false) }.decodeToString()

        assertTrue("role table" in scoreboard.tournament!!.toText())
        assertTrue(scoreboard.tournament!!.mark!! in scoreboard.tournament!!.toText())
        assertTrue("handed over" in sent)
        assertFalse("role" in sent)
        assertFalse(scoreboard.tournament!!.mark!! in sent)
    }

    @Test
    fun `what is sent is the same with a bout length and a point cap of the elimination's own as without`() {
        fun sent(changed: Settings.() -> Settings) = Scoreboard(InMemoryBoutStore()) {}.run {
            startPool((1..6).map { "Fencer $it" }, pools = 2)
            fenceEveryPoolBout(4, 3)
            handle(RefereeAction.NewBout)
            chooseEliminationSettings(eliminationSettings!!.changed())
            startElimination(4)
            sent
        }

        val own = sent { copy(boutLength = boutLength * 2, pointCap = 15) }

        assertEquals(sent { this }.head(begun = false), own.head(begun = false))
        assertNotNull(SpectatorsDevice(own).apply { subscribe() }.apply { settle() }.shown)
    }

    @Test
    fun `the bout's text stays five lines, no device reads the new texts as a bout or a code, and the link version is 5`() {
        val scoreboard = tournament()
        scoreboard.openPoolBout(0, 0)

        assertEquals(5, scoreboard.bout.judgeText().lines().size)
        assertNotNull(judgedBout(scoreboard.bout.judgeText()))
        // The bout's characteristic gains no text but this one, which v1.9 passes over too.
        (listOf(READ_TEXT) + listOf(true, false).map(scoreboard.sent::head)).forEach {
            assertNull(judgedBout(it))
            assertNull(waitingCode(it))
        }
        assertEquals(5, JUDGE_LINK_VERSION)
    }
}
