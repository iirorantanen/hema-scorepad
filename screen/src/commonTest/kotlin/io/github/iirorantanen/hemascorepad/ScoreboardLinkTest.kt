package io.github.iirorantanen.hemascorepad

import io.github.iirorantanen.hemascorepad.bout.ASK_TOURNAMENT_TEXT
import io.github.iirorantanen.hemascorepad.bout.BoutState
import io.github.iirorantanen.hemascorepad.bout.BoutStore
import io.github.iirorantanen.hemascorepad.bout.Fencer
import io.github.iirorantanen.hemascorepad.bout.JOINED_TEXT
import io.github.iirorantanen.hemascorepad.bout.JUDGES_FULL_TEXT
import io.github.iirorantanen.hemascorepad.bout.LEAVE_TEXT
import io.github.iirorantanen.hemascorepad.bout.LET_GO_TEXT
import io.github.iirorantanen.hemascorepad.bout.LINK_BOUT
import io.github.iirorantanen.hemascorepad.bout.LINK_CALL
import io.github.iirorantanen.hemascorepad.bout.LINK_JUDGE
import io.github.iirorantanen.hemascorepad.bout.LINK_ON_DECK
import io.github.iirorantanen.hemascorepad.bout.LINK_ROLES
import io.github.iirorantanen.hemascorepad.bout.LINK_SPECTATOR
import io.github.iirorantanen.hemascorepad.bout.LINK_TOURNAMENT
import io.github.iirorantanen.hemascorepad.bout.LINK_TOURNAMENT_HEAD
import io.github.iirorantanen.hemascorepad.bout.LINK_TOURNAMENT_PARTS
import io.github.iirorantanen.hemascorepad.bout.LONGEST_NAME
import io.github.iirorantanen.hemascorepad.bout.MAX_JUDGES
import io.github.iirorantanen.hemascorepad.bout.NO_MORE_TEXT
import io.github.iirorantanen.hemascorepad.bout.OVER_TEXT
import io.github.iirorantanen.hemascorepad.bout.PoolReads
import io.github.iirorantanen.hemascorepad.bout.READ_TEXT
import io.github.iirorantanen.hemascorepad.bout.RefereeAction
import io.github.iirorantanen.hemascorepad.bout.Role
import io.github.iirorantanen.hemascorepad.bout.Ruleset
import io.github.iirorantanen.hemascorepad.bout.Scoreboard
import io.github.iirorantanen.hemascorepad.bout.SentTournament
import io.github.iirorantanen.hemascorepad.bout.Settings
import io.github.iirorantanen.hemascorepad.bout.Tournament
import io.github.iirorantanen.hemascorepad.bout.advertisedBytes
import io.github.iirorantanen.hemascorepad.bout.advertisedName
import io.github.iirorantanen.hemascorepad.bout.fromAnotherTournament
import io.github.iirorantanen.hemascorepad.bout.hasPoolText
import io.github.iirorantanen.hemascorepad.bout.joinText
import io.github.iirorantanen.hemascorepad.bout.joinTournamentText
import io.github.iirorantanen.hemascorepad.bout.judgeText
import io.github.iirorantanen.hemascorepad.bout.sharedPoolKey
import io.github.iirorantanen.hemascorepad.bout.waitingText
import io.github.iirorantanen.hemascorepad.bout.whichText
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A peripheral that records what the scoreboard's side of the link asks of it, with devices named by a string. One that
 * cannot [notifiesOneDevice] stands for BlueZ's.
 */
private class FakePeripheral(override val notifiesOneDevice: Boolean = true) : Peripheral<String> {
    override var canAdvertise = true
    override var bluetoothOn = true
    var opened = false
    var advertising: ByteArray? = null
    var localName: String? = null

    /** Each notification, as the device and the text. */
    val notified = mutableListOf<Pair<String, String>>()

    /** Each notification to every device subscribed. */
    val notifiedAll = mutableListOf<String>()

    /** Each device let go, with the text it was told. */
    val letGo = mutableListOf<Pair<String, String>>()
    val dropped = mutableListOf<String>()

    /** What is to be done later, with after how long, until [pass] does it. */
    val pending = mutableListOf<Pair<Long, () -> Unit>>()

    /** Does what was asked to be done [millis] or sooner after it was asked. */
    fun doWithin(millis: Long) {
        val due = pending.filter { it.first <= millis }
        pending -= due.toSet()
        due.forEach { it.second() }
    }

    override fun open(link: ScoreboardLink<String>): Boolean {
        opened = true
        return true
    }

    override fun close() {
        opened = false
    }

    override fun advertise(serviceData: ByteArray, localName: String) {
        advertising = serviceData
        this.localName = localName
    }

    override fun stopAdvertising() {
        advertising = null
        localName = null
    }

    override fun notify(device: String, value: ByteArray): Boolean = notified.add(device to value.decodeToString())

    override fun notifyAll(value: ByteArray) {
        notifiedAll += value.decodeToString()
    }

    override fun letGo(device: String, value: ByteArray) {
        letGo += device to value.decodeToString()
    }

    override fun drop(device: String) {
        dropped += device
    }

    override fun later(millis: Long, action: () -> Unit) {
        pending += millis to action
    }
}

private val bout = BoutState(Settings(myName = "Anna"))

/** Keeps the pool text alone. */
private class PoolStore : BoutStore {
    private var pool: String? = null

    override fun read(): String? = null

    override fun write(text: String) = Unit

    override fun readResults(): String? = null

    override fun writeResults(text: String) = Unit

    override fun readPool() = pool

    override fun writePool(text: String) {
        pool = text
    }

    override fun readTableOrders(): String? = null

    override fun writeTableOrders(text: String) = Unit
}

private fun scoreboard() = Scoreboard(PoolStore()) {}

/** A scoreboard with a tournament of two pools open. */
private fun tournament() = scoreboard().apply { startPool((1..16).map { "Fencer $it" }, pools = 2, Role.REFEREE) }

/** A tournament of 8 fencers in two pools, and the same with Pool B handed over. */
private val tournaments = Scoreboard(PoolStore()) {}.run {
    startPool((1..8).map { "Fencer $it" }, pools = 2, Role.TABLE)
    val started = tournament
    handOver(1)
    started to tournament
}
private val started = tournaments.first
private val handedOver = tournaments.second

private val tournamentReads = listOf(LINK_TOURNAMENT_HEAD) + LINK_TOURNAMENT_PARTS

/** What [device] reads of the tournament. */
private fun ScoreboardLink<String>.readTournament(device: String) = tournamentReads.map { read(device, it).decodeToString() }

/** What a spectator's device is to read of [tournament], as the bout module writes it. */
private fun textsOf(tournament: Tournament?, begun: Boolean = false) = SentTournament(tournament, null).let { sent -> tournamentReads.map { sent.read(it, begun).decodeToString() } }

class ScoreboardLinkTest {
    private val peripheral = FakePeripheral()
    private val link = ScoreboardLink(peripheral)

    /** [device] joins as a judge with [id] and the name Bea, waiting for the referee. */
    private fun ask(device: String, id: String = device) {
        link.wrote(device, LINK_JUDGE, joinText(id, "Bea"))
        link.subscribed(device)
    }

    /** [device] joins as a judge and the referee accepts them, their notifications all sent. */
    private fun accept(device: String) {
        ask(device)
        link.accept(link.judges.waiting.single { it.device == device })
        link.notified(device, true)
        link.notified(device, true)
    }

    private fun spectate(device: String) {
        link.wrote(device, LINK_SPECTATOR, "5")
        link.subscribed(device)
    }

    @Test
    fun `the scoreboard advertises the judges holding a place, its number and the roles on, and reads the same`() {
        link.host(bout)
        link.hostSpectators(bout)
        accept("judge")
        val number = link.number!!

        // Link version 5, one judge, the number in two bytes, and both roles: as every Android scoreboard of this version advertises.
        val expected = byteArrayOf(5, 1, (number shr 8).toByte(), number.toByte(), 3)
        assertContentEquals(expected, peripheral.advertising)
        assertContentEquals(expected, link.read("anyone", LINK_ROLES))
        assertTrue(number in 1000..9999)
    }

    @Test
    fun `a judge is sent the bout with the referee's name and a spectator without`() {
        link.host(bout)
        link.hostSpectators(bout)
        accept("judge")
        spectate("spectator")

        assertEquals("judge" to bout.judgeText("Anna"), peripheral.notified.last { it.first == "judge" })
        assertEquals("spectator" to bout.judgeText(), peripheral.notified.last { it.first == "spectator" })
        assertEquals(bout.judgeText("Anna"), link.read("judge", LINK_BOUT).decodeToString())
        assertEquals(bout.judgeText(), link.read("spectator", LINK_BOUT).decodeToString())
        assertEquals("", link.read("stranger", LINK_BOUT).decodeToString())
    }

    @Test
    fun `a waiting judge is sent their code and reads it`() {
        link.host(bout)
        ask("judge")

        val waiting = link.judges.waiting.single()
        assertEquals("Bea", waiting.name)
        assertEquals(listOf("judge" to waitingText(waiting.code)), peripheral.notified)
        assertEquals(waitingText(waiting.code), link.read("judge", LINK_BOUT).decodeToString())
    }

    @Test
    fun `a read of the bout answers each device the same as it is notified`() {
        link.host(bout)
        link.hostSpectators(bout)
        (1 until MAX_JUDGES).forEach { accept("judge $it") }
        spectate("spectator")
        ask("last")
        ask("other")
        link.wrote("written", LINK_JUDGE, joinText("written", "Bea"))
        val read = { device: String -> link.read(device, LINK_BOUT).decodeToString() }

        assertEquals(bout.judgeText("Anna"), read("judge 1"))
        assertEquals(bout.judgeText(), read("spectator"))
        assertEquals(waitingText(link.judges.waiting.single { it.device == "other" }.code), read("other"))
        assertEquals("", read("connected"))
        assertEquals("", read("written"))
        listOf("judge 1", "spectator", "other").forEach { assertEquals(peripheral.notified.last { n -> n.first == it }.second, read(it)) }

        link.accept(link.judges.waiting.first { it.device == "last" })

        assertEquals(JUDGES_FULL_TEXT, read("other"))
        assertEquals(peripheral.letGo.single { it.first == "other" }.second, read("other"))

        link.dropped("other")

        assertEquals("", read("other"))
    }

    @Test
    fun `a judge's call reaches the scoreboard by the judge's number`() {
        val calls = mutableListOf<Pair<Int, String>>()
        link.onCall = { number, text -> calls += number to text }
        link.host(bout)
        accept("first")
        accept("second")

        link.wrote("second", LINK_CALL, "call")
        link.wrote("stranger", LINK_CALL, "call")

        assertEquals(listOf(2 to "call"), calls)
    }

    @Test
    fun `a device is sent one notification at a time, the next with the bout as it is then`() {
        link.hostSpectators(bout)
        spectate("spectator")
        val started = bout.handle(RefereeAction.ToggleTimer).state
        val scored = started.handle(RefereeAction.AwardPoint(Fencer.RED)).state

        link.publish(started, null)
        link.publish(scored, null)
        assertEquals(listOf("spectator" to bout.judgeText()), peripheral.notified)

        link.notified("spectator", true)
        assertEquals("spectator" to scored.judgeText(), peripheral.notified.last())
        assertEquals(2, peripheral.notified.size)
    }

    @Test
    fun `a notification that failed goes again`() {
        link.hostSpectators(bout)
        spectate("spectator")

        link.notified("spectator", false)

        assertEquals(List(2) { "spectator" to bout.judgeText() }, peripheral.notified)
    }

    private fun readOnDeck(device: String) = link.read(device, LINK_ON_DECK).decodeToString()

    @Test
    fun `a spectator is told to read the On deck line when it changes and the bout does not, and when it goes`() {
        link.hostSpectators(bout)
        spectate("spectator")
        link.notified("spectator", true)
        // Told on joining also with no line, as a device that joins again can still show an old one.
        assertEquals("spectator" to READ_TEXT, peripheral.notified.last())
        assertEquals("", readOnDeck("spectator"))
        link.notified("spectator", true)
        peripheral.notified.clear()

        link.publish(bout, "On deck: Anna – Bertil")
        assertEquals(listOf("spectator" to READ_TEXT), peripheral.notified)
        assertEquals("On deck: Anna – Bertil", readOnDeck("spectator"))
        link.notified("spectator", true)
        link.publish(bout, "On deck: Anna – Bertil")
        assertEquals(1, peripheral.notified.size)

        link.publish(bout, null)
        assertEquals(List(2) { "spectator" to READ_TEXT }, peripheral.notified)
        assertEquals("", readOnDeck("spectator"))
    }

    @Test
    fun `a spectator who joins is sent the bout, then told to read the On deck line`() {
        link.publish(bout, "On deck: Bronze match")
        link.hostSpectators(bout)
        spectate("spectator")
        link.notified("spectator", true)
        link.notified("spectator", true)

        assertEquals(listOf("spectator" to bout.judgeText(), "spectator" to READ_TEXT), peripheral.notified)
        assertEquals("On deck: Bronze match", readOnDeck("spectator"))

        link.dropped("spectator")
        assertEquals("", readOnDeck("spectator"))
        spectate("spectator")
        link.notified("spectator", true)

        assertEquals("spectator" to READ_TEXT, peripheral.notified.last())
        assertEquals("On deck: Bronze match", readOnDeck("spectator"))
    }

    @Test
    fun `being told that the On deck line went goes again where it failed`() {
        link.publish(bout, "On deck: Bronze match")
        link.hostSpectators(bout)
        spectate("spectator")
        repeat(2) { link.notified("spectator", true) }
        peripheral.notified.clear()

        link.publish(bout, null)
        link.notified("spectator", false)
        link.notified("spectator", true)

        assertEquals(listOf(READ_TEXT, bout.judgeText(), READ_TEXT), peripheral.notified.map { it.second })
    }

    @Test
    fun `a judge, waiting or holding a place, is never sent the On deck line`() {
        link.host(bout)
        link.hostSpectators(bout)
        accept("judge")
        ask("waiting")
        link.notified("waiting", true)
        peripheral.notified.clear()

        link.publish(bout, "On deck: Anna – Bertil")

        assertTrue(peripheral.notified.isEmpty())
        listOf("judge", "waiting", "stranger").forEach { assertEquals("", readOnDeck(it)) }
    }

    @Test
    fun `a spectator is told to read the tournament when it changes and the bout does not, and when it ends`() {
        link.hostSpectators(bout)
        spectate("spectator")
        repeat(2) { link.notified("spectator", true) }
        peripheral.notified.clear()

        listOf(started, handedOver, null).forEachIndexed { index, tournament ->
            link.publish(bout, null, tournament)
            assertEquals(List(index + 1) { "spectator" to READ_TEXT }, peripheral.notified)
            assertEquals(textsOf(tournament), link.readTournament("spectator"))
            link.notified("spectator", true)
            link.publish(bout, null, tournament)
            assertEquals(index + 1, peripheral.notified.size)
        }
    }

    @Test
    fun `a spectator is sent a bout that begins first, then told to read that it has begun`() {
        link.hostSpectators(bout)
        spectate("spectator")
        link.publish(bout, null, started)
        repeat(2) { link.notified("spectator", true) }
        peripheral.notified.clear()
        // A point deducted again: 0–0 as before it, with the exchange count alone changed.
        val begun = bout.handle(RefereeAction.AwardPoint(Fencer.RED)).state.handle(RefereeAction.DeductPoint(Fencer.RED)).state

        link.publish(begun, null, started)
        repeat(2) { link.notified("spectator", true) }

        assertEquals("spectator" to READ_TEXT, peripheral.notified.last())
        assertEquals(textsOf(started, begun = true), link.readTournament("spectator"))
    }

    @Test
    fun `a spectator who joins, or joins again, is told to read and gets the tournament as it is then`() {
        link.publish(bout, null, started)
        link.hostSpectators(bout)
        spectate("spectator")
        link.notified("spectator", true)
        assertEquals("spectator" to READ_TEXT, peripheral.notified.last())
        assertEquals(textsOf(started), link.readTournament("spectator"))

        link.dropped("spectator")
        assertTrue(link.readTournament("spectator").all { it.isEmpty() })
        link.publish(bout, null, handedOver)
        spectate("spectator")
        link.notified("spectator", true)

        assertEquals("spectator" to READ_TEXT, peripheral.notified.last())
        assertEquals(textsOf(handedOver), link.readTournament("spectator"))
    }

    @Test
    fun `a judge, waiting or holding a place, is never sent the tournament`() {
        link.host(bout)
        link.hostSpectators(bout)
        accept("judge")
        ask("waiting")
        link.notified("waiting", true)
        peripheral.notified.clear()

        link.publish(bout, null, started)

        assertTrue(peripheral.notified.isEmpty())
        listOf("judge", "waiting", "stranger").forEach { device -> assertTrue(link.readTournament(device).all { it.isEmpty() }) }
    }

    @Test
    fun `the longest On deck line arrives whole`() {
        val name = "語".repeat(LONGEST_NAME)
        val longest = "On deck: Second chance final, $name – $name"
        link.hostSpectators(bout)
        spectate("spectator")

        link.publish(bout, longest)

        assertEquals(longest, readOnDeck("spectator"))
        // An attribute of a GATT service holds 512 bytes.
        assertTrue(link.read("spectator", LINK_ON_DECK).size <= 512)
    }

    @Test
    fun `the waiting judges are let go as full when the last place is taken`() {
        link.host(bout)
        (1 until MAX_JUDGES).forEach { accept("judge $it") }
        ask("last")
        ask("other")

        link.accept(link.judges.waiting.first { it.device == "last" })

        assertEquals(listOf("other" to JUDGES_FULL_TEXT), peripheral.letGo)
        assertTrue(link.judges.waiting.isEmpty())
        assertEquals(MAX_JUDGES, link.judges.places.size)
    }

    @Test
    fun `a device let go is told once, and asking again is sent a code`() {
        link.host(bout)
        ask("judge")
        link.notified("judge", true)

        link.refuse(link.judges.waiting.single())
        link.notified("judge", false)
        link.notified("judge", true)

        assertEquals(listOf("judge" to ""), peripheral.letGo)
        assertEquals(1, peripheral.notified.size)

        ask("judge")

        assertEquals("judge" to waitingText(link.judges.waiting.single().code), peripheral.notified.last())
    }

    @Test
    fun `waiting judges are let go when the ruleset changes`() {
        link.host(bout)
        accept("judge")
        ask("waiting")

        link.publish(bout.copy(nextSettings = bout.nextSettings.copy(ruleset = Ruleset.NORDIC_3_2)), null)

        assertEquals(listOf("waiting" to ""), peripheral.letGo)
        assertTrue(link.judges.waiting.isEmpty())
        assertEquals(setOf(1), link.judges.places.keys)
    }

    @Test
    fun `leaving the foreground drops every link and the judges show as gone holding their place`() {
        val connected = mutableListOf<Set<Int>>()
        link.onJudges = { connected += it }
        link.host(bout)
        link.hostSpectators(bout)
        accept("judge")
        spectate("spectator")
        ask("waiting")
        val number = link.number

        link.leaveForeground()

        assertEquals(setOf("judge", "spectator", "waiting"), peripheral.letGo.map { it.first }.toSet())
        assertNull(peripheral.advertising)
        assertFalse(peripheral.opened)
        assertNull(link.judges.places.getValue(1).device)
        assertTrue(link.spectators.isEmpty())
        assertEquals(emptySet(), connected.last())
        assertEquals(number, link.number)
        assertTrue(link.judgesOn && link.spectatorsOn)

        link.returnToForeground()

        assertContentEquals(advertisedBytes(1, number!!, judgesOn = true, spectatorsOn = true), peripheral.advertising)
        assertTrue(peripheral.opened)
    }

    @Test
    fun `back in the foreground with Bluetooth off, Judges and Spectators switch off`() {
        link.host(bout)
        link.hostSpectators(bout)
        link.leaveForeground()
        peripheral.bluetoothOn = false

        link.returnToForeground()

        assertFalse(link.judgesOn)
        assertFalse(link.spectatorsOn)
        assertNull(link.number)
        assertFalse(peripheral.opened)
        assertNull(peripheral.advertising)
    }

    @Test
    fun `advertising failing as unsupported ends hosting and the scoreboard cannot host`() {
        link.host(bout)

        link.cannotAdvertise()

        assertTrue(link.cannotHost)
        assertFalse(link.judgesOn)
        assertNull(link.number)
        assertFalse(peripheral.opened)
    }

    /** [device] joins the tournament as the Table, waiting for the referee, or back in the place it holds. */
    private fun joinTournament(device: String, pool: String? = null) {
        link.wrote(device, LINK_TOURNAMENT, joinTournamentText(device, Role.TABLE, pool, "Cecilia"))
        link.subscribed(device)
    }

    private fun acceptScoreboard(device: String) {
        joinTournament(device)
        link.acceptScoreboard(link.scoreboards.list.waiting.single { it.device == device })
        repeat(2) { link.notified(device, true) }
    }

    private fun told(device: String) = peripheral.notified.last { it.first == device }.second

    @Test
    fun `the three switches share the number, and each switches off alone`() {
        link.host(bout)
        link.hostSpectators(bout)
        link.hostScoreboards(bout)
        accept("judge")
        spectate("spectator")
        acceptScoreboard("scoreboard")
        val number = link.number!!
        assertContentEquals(advertisedBytes(1, number, judgesOn = true, spectatorsOn = true, scoreboardsOn = true), peripheral.advertising)

        link.stopScoreboards()

        assertEquals(listOf("scoreboard" to LET_GO_TEXT), peripheral.letGo)
        assertTrue(link.scoreboards.list.places.isEmpty())
        assertEquals(setOf("spectator"), link.spectators)
        assertContentEquals(advertisedBytes(1, number, judgesOn = true, spectatorsOn = true), peripheral.advertising)

        link.hostScoreboards(bout)
        acceptScoreboard("scoreboard")
        link.stopHosting()
        link.stopSpectators()

        assertEquals(number, link.number)
        assertEquals("scoreboard", link.scoreboards.list.places.getValue(1).device)
        link.stopScoreboards()
        assertNull(link.number)
        assertFalse(peripheral.opened)
    }

    @Test
    fun `a scoreboard that joins the tournament waits under a code, and once accepted is sent no bout`() {
        link.hostScoreboards(bout)
        joinTournament("scoreboard")
        val waiting = link.scoreboards.list.waiting.single()
        assertEquals(waitingText(waiting.code), told("scoreboard"))
        link.notified("scoreboard", true)

        link.acceptScoreboard(waiting)
        link.publish(bout.handle(RefereeAction.AwardPoint(Fencer.RED)).state, "On deck: Anna – Bertil")

        assertEquals(listOf(waitingText(waiting.code), JOINED_TEXT), peripheral.notified.map { it.second })
        assertEquals("", readOnDeck("scoreboard"))
        assertTrue(link.judges.places.isEmpty() && link.spectators.isEmpty())
    }

    @Test
    fun `a scoreboard asking while Scoreboards can join is off is dropped`() {
        link.host(bout)

        joinTournament("scoreboard")

        assertEquals(listOf("scoreboard"), peripheral.dropped)
        assertTrue(link.scoreboards.devices.isEmpty())
    }

    @Test
    fun `a fifth scoreboard is let go as full, and has a place to ask for once one is removed`() {
        link.hostScoreboards(bout)
        (1..4).forEach { acceptScoreboard("$it") }

        joinTournament("fifth")

        assertEquals(listOf("fifth" to JUDGES_FULL_TEXT), peripheral.letGo)
        link.removeScoreboard(2)
        assertEquals("2" to LET_GO_TEXT, peripheral.letGo.last())
        joinTournament("fifth")
        assertEquals("fifth", link.scoreboards.list.waiting.single().device)
    }

    @Test
    fun `a scoreboard keeps its place while the host is away, and is back in it with no acceptance`() {
        link.hostScoreboards(bout)
        acceptScoreboard("scoreboard")

        link.leaveForeground()
        assertNull(link.scoreboards.list.places.getValue(1).device)
        link.returnToForeground()
        assertTrue(link.scoreboardsOn)
        joinTournament("scoreboard")

        assertEquals("scoreboard", link.scoreboards.list.places.getValue(1).device)
        assertEquals(JOINED_TEXT, told("scoreboard"))

        link.wrote("scoreboard", LINK_TOURNAMENT, LEAVE_TEXT)
        assertTrue(link.scoreboards.list.places.isEmpty())
    }

    @Test
    fun `a device that goes on to judge or to follow over the same link is no longer connected as a joined scoreboard`() {
        link.host(bout)
        link.hostScoreboards(bout)
        acceptScoreboard("device")

        ask("device")

        assertNull(link.scoreboards.list.places.getValue(1).device)
        assertEquals(waitingText(link.judges.waiting.single().code), told("device"))

        joinTournament("device")

        assertTrue(link.judges.waiting.isEmpty())
        assertEquals("device", link.scoreboards.list.places.getValue(1).device)
    }

    /** [host]'s Pool B, handed over as text to a scoreboard that joined with it as [device] and was accepted, and what comes back and ends here. */
    private inner class Returning(val device: String, val host: Scoreboard = tournament()) {
        val other = scoreboard().apply { addSharedPool(host.handOver(1)!!, Role.TABLE) }
        val returned = mutableListOf<Pair<Int, String>>()
        val ended = mutableListOf<Int>()

        init {
            link.onReturned = { index, text -> returned += index to text }
            link.onEnded = { ended += it }
            link.hostScoreboards(bout)
            link.follow(host.tournament)
            joinTournament(device, other.sharedPoolKey)
            link.acceptScoreboard(link.scoreboards.list.waiting.single())
        }

        /** Writes the pool as [from], in two parts. */
        fun send(from: String = device, number: Int = 1) = other.handBack()!!.let {
            link.wrote(from, LINK_TOURNAMENT, "5 scores $number 1 2\n${it.take(400)}")
            link.wrote(from, LINK_TOURNAMENT, "5 scores $number 2 2\n${it.drop(400)}")
        }
    }

    @Test
    fun `a pool comes back from the scoreboard that holds it, whole, and from no other device`() {
        val b = Returning("a")
        joinTournament("b", b.other.sharedPoolKey)
        link.acceptScoreboard(link.scoreboards.list.waiting.single())
        repeat(3) { link.notified("b", true) }
        assertEquals(NO_MORE_TEXT, told("b"))

        listOf("b", "stranger").forEach { b.send(from = it) }
        link.wrote("a", LINK_TOURNAMENT, "5 scores 1 1 2\nhalf")
        assertTrue(b.returned.isEmpty())
        link.dropped("a")
        joinTournament("a", b.other.sharedPoolKey)
        link.wrote("a", LINK_TOURNAMENT, "5 scores 1 2 2\nhalf")
        assertTrue(b.returned.isEmpty())

        b.send()
        assertEquals(listOf(1 to b.other.handBack()!!), b.returned)
    }

    @Test
    fun `a pool taken back or ended there is taken no more, and one ended there is told of`() {
        val b = Returning("a")
        b.host.takeBack(1)
        link.follow(b.host.tournament)
        repeat(3) { link.notified("a", true) }
        assertEquals(NO_MORE_TEXT, told("a"))
        b.send()
        assertTrue(b.returned.isEmpty())
        link.wrote("a", LINK_TOURNAMENT, hasPoolText(null))
        assertTrue(b.ended.isEmpty())

        val second = Returning("c")
        link.wrote("c", LINK_TOURNAMENT, hasPoolText(null))
        assertEquals(listOf(1), second.ended)
    }

    @Test
    fun `a pool ended while the link was down is told of once that scoreboard is back`() {
        val b = Returning("a")
        link.dropped("a")
        assertTrue(b.ended.isEmpty())

        joinTournament("a")

        assertEquals(listOf(1), b.ended)
    }

    @Test
    fun `a scoreboard that connects again by itself is back in its place, and let go once it holds none`() {
        link.hostScoreboards(bout)
        acceptScoreboard("a")
        fun again() {
            link.dropped("a")
            link.wrote("a", LINK_TOURNAMENT, joinTournamentText("a", Role.TABLE, null, "Cecilia", again = true))
            link.subscribed("a")
        }

        again()
        assertEquals("a", link.scoreboards.list.places.getValue(1).device)
        link.removeScoreboard(1)
        again()

        assertTrue(link.scoreboards.devices.isEmpty())
        assertEquals(List(2) { "a" to LET_GO_TEXT }, peripheral.letGo)
    }

    @Test
    fun `a scoreboard that asks which tournament this is reads its mark, and shows no request`() {
        val host = tournament()
        val key = scoreboard().apply { addSharedPool(host.handOver(1)!!, Role.TABLE) }.sharedPoolKey!!
        link.hostScoreboards(bout)
        link.follow(host.tournament)

        link.wrote("a", LINK_TOURNAMENT, ASK_TOURNAMENT_TEXT)

        val answer = link.read("a", LINK_TOURNAMENT).decodeToString()
        assertEquals(host.tournament!!.whichText, answer)
        assertFalse(fromAnotherTournament(key, answer))
        assertEquals("", link.read("b", LINK_TOURNAMENT).decodeToString())
        assertTrue(link.scoreboards.devices.isEmpty())
    }

    @Test
    fun `the hosting of scoreboards ends with the tournament and tells them so`() {
        val b = Returning("a")

        link.follow(null)

        assertEquals(listOf("a" to OVER_TEXT), peripheral.letGo)
        assertNull(link.number)
        b.send()
        assertTrue(b.returned.isEmpty())
    }

    @Test
    fun `the hosting of scoreboards ends with the tournament and leaves the judges`() {
        val scoreboard = tournament()
        link.host(bout)
        link.hostScoreboards(bout)
        link.follow(scoreboard.tournament)
        assertTrue(link.scoreboardsOn)

        link.follow(null)

        assertFalse(link.scoreboardsOn)
        assertTrue(link.judgesOn)
    }

    @Test
    fun `a device that cannot advertise cannot host`() {
        peripheral.canAdvertise = false

        link.host(bout)

        assertTrue(link.cannotHost)
        assertFalse(link.judgesOn)
        assertFalse(peripheral.opened)
    }
}

/** The scoreboard's side of the link over a peripheral that cannot notify one device alone, as BlueZ's (ADR 0044). */
class ScoreboardLinkReadTest {
    private val peripheral = FakePeripheral(notifiesOneDevice = false)
    private val link = ScoreboardLink(peripheral)

    /** [device] writes its identifier with the name Bea. The peripheral does not tell of its subscription. */
    private fun ask(device: String) = link.wrote(device, LINK_JUDGE, joinText(device, "Bea"))

    private fun accept(device: String) {
        ask(device)
        link.accept(link.judges.waiting.single { it.device == device })
    }

    private fun spectate(device: String) = link.wrote(device, LINK_SPECTATOR, "5")

    private fun readBout(device: String) = link.read(device, LINK_BOUT).decodeToString()

    @Test
    fun `a device is placed at its write`() {
        link.host(bout)
        link.hostSpectators(bout)

        ask("judge")
        spectate("spectator")

        assertEquals("judge", link.judges.waiting.single().device)
        assertEquals(setOf("spectator"), link.spectators)
    }

    @Test
    fun `a change notifies every device to read, and nothing else`() {
        link.host(bout)
        link.hostSpectators(bout)
        accept("judge")
        spectate("spectator")
        peripheral.notifiedAll.clear()
        val scored = bout.handle(RefereeAction.AwardPoint(Fencer.RED)).state

        link.publish(scored, null)
        link.publish(scored, null)

        assertEquals(listOf(READ_TEXT), peripheral.notifiedAll)
        assertTrue(peripheral.notified.isEmpty())
        assertTrue(peripheral.letGo.isEmpty())
    }

    @Test
    fun `each device reads its own value`() {
        link.host(bout)
        link.hostSpectators(bout)
        accept("judge")
        spectate("spectator")
        ask("waiting")

        assertEquals(bout.judgeText("Anna"), readBout("judge"))
        assertEquals(bout.judgeText(), readBout("spectator"))
        assertEquals(waitingText(link.judges.waiting.single().code), readBout("waiting"))
        assertEquals("", readBout("only subscribed"))
        assertEquals(setOf(READ_TEXT), peripheral.notifiedAll.toSet())
    }

    @Test
    fun `a change of the On deck line alone tells every device to read, and a spectator alone reads it`() {
        link.host(bout)
        link.hostSpectators(bout)
        accept("judge")
        ask("waiting")
        spectate("spectator")
        peripheral.notifiedAll.clear()
        val readOnDeck = { device: String -> link.read(device, LINK_ON_DECK).decodeToString() }

        link.publish(bout, "On deck: Anna – Bertil")
        link.publish(bout, "On deck: Anna – Bertil")

        assertEquals(listOf(READ_TEXT), peripheral.notifiedAll)
        assertEquals("On deck: Anna – Bertil", readOnDeck("spectator"))
        listOf("judge", "waiting", "stranger").forEach { assertEquals("", readOnDeck(it)) }

        link.publish(bout, null)

        assertEquals(List(2) { READ_TEXT }, peripheral.notifiedAll)
        assertEquals("", readOnDeck("spectator"))
        assertTrue(peripheral.notified.isEmpty())
    }

    @Test
    fun `a spectator let go between its reads of the bout and of the On deck line reads the last line, until its link drops`() {
        link.host(bout)
        link.hostSpectators(bout)
        spectate("spectator")
        link.publish(bout, "On deck: Anna – Bertil")
        val readOnDeck = { link.read("spectator", LINK_ON_DECK).decodeToString() }

        link.stopSpectators()
        link.publish(bout, "On deck: Cecilia – David")

        assertEquals("On deck: Anna – Bertil", readOnDeck())

        link.dropped("spectator")

        assertEquals("", readOnDeck())
    }

    @Test
    fun `a change of the tournament alone tells every device to read, and a spectator alone reads it, also on joining again`() {
        link.host(bout)
        link.hostSpectators(bout)
        accept("judge")
        ask("waiting")
        spectate("spectator")
        peripheral.notifiedAll.clear()

        repeat(2) { link.publish(bout, null, started) }

        assertEquals(listOf(READ_TEXT), peripheral.notifiedAll)
        assertEquals(textsOf(started), link.readTournament("spectator"))
        listOf("judge", "waiting", "stranger").forEach { device -> assertTrue(link.readTournament(device).all { it.isEmpty() }) }

        link.dropped("spectator")
        link.publish(bout, null, handedOver)
        spectate("spectator")

        assertEquals(READ_TEXT, peripheral.notifiedAll.last())
        assertEquals(textsOf(handedOver), link.readTournament("spectator"))
        assertTrue(peripheral.notified.isEmpty())
    }

    @Test
    fun `with no spectator, a change of the On deck line tells no device`() {
        link.host(bout)
        accept("judge")
        peripheral.notifiedAll.clear()

        link.publish(bout, "On deck: Anna – Bertil")

        assertTrue(peripheral.notifiedAll.isEmpty())
    }

    @Test
    fun `refuse, remove, a ruleset change and switching off each drop a link and tell nothing`() {
        link.host(bout)
        link.hostSpectators(bout)
        accept("removed")
        accept("judge")
        ask("refused")
        ask("waiting")
        spectate("spectator")

        link.refuse(link.judges.waiting.first { it.device == "refused" })
        link.remove(1)
        link.publish(bout.copy(nextSettings = bout.nextSettings.copy(ruleset = Ruleset.NORDIC_3_2)), null)
        link.stopSpectators()
        link.stopHosting()

        assertEquals(listOf("refused", "removed", "waiting", "spectator", "judge"), peripheral.dropped)
        assertEquals(setOf(READ_TEXT), peripheral.notifiedAll.toSet())
        assertTrue(peripheral.letGo.isEmpty())
        assertTrue(peripheral.notified.isEmpty())
    }

    @Test
    fun `a judge let go as full reads why, and their link drops after that read`() {
        link.host(bout)
        (1 until MAX_JUDGES).forEach { accept("judge $it") }
        ask("last")
        ask("other")
        peripheral.notifiedAll.clear()

        link.accept(link.judges.waiting.first { it.device == "last" })

        assertEquals(READ_TEXT, peripheral.notifiedAll.first())
        assertEquals(JUDGES_FULL_TEXT, readBout("other"))
        assertTrue(peripheral.dropped.isEmpty())

        peripheral.doWithin(1_000)

        assertEquals(listOf("other"), peripheral.dropped)
    }

    @Test
    fun `a judge let go as full who does not read has their link dropped after five seconds`() {
        link.host(bout)
        (1 until MAX_JUDGES).forEach { accept("judge $it") }
        ask("last")
        ask("other")

        link.accept(link.judges.waiting.first { it.device == "last" })
        peripheral.doWithin(FULL_READ_MILLIS - 1)

        assertTrue(peripheral.dropped.isEmpty())

        peripheral.doWithin(FULL_READ_MILLIS)

        assertEquals(listOf("other"), peripheral.dropped)
    }

    @Test
    fun `a link dropped leaves a judge gone holding their place, and a spectator out of the count`() {
        link.host(bout)
        link.hostSpectators(bout)
        accept("judge")
        spectate("spectator")

        link.dropped("judge")
        link.dropped("spectator")

        assertNull(link.judges.places.getValue(1).device)
        assertTrue(link.spectators.isEmpty())
        assertEquals("", readBout("judge"))
    }

    /** [device] joins the tournament and the referee accepts it. */
    private fun joinTournament(device: String) {
        link.wrote(device, LINK_TOURNAMENT, joinTournamentText(device, Role.TABLE, null, device))
        link.acceptScoreboard(link.scoreboards.list.waiting.single { it.device == device })
    }

    /** What [device] gathers of a pool as a joined scoreboard does, told to read by [READ_TEXT] alone. */
    private fun poolAt(device: String): String? {
        var pool: String? = null
        lateinit var reads: PoolReads
        val answers = mutableListOf<() -> Unit>()
        reads = PoolReads(
            startRead = { answers.add { reads.read(link.read(device, LINK_BOUT)) } },
            startPartRead = { answers.add { reads.partRead(link.read(device, LINK_TOURNAMENT)) } },
            startWrite = { text ->
                answers.add {
                    link.wrote(device, LINK_TOURNAMENT, text)
                    reads.wrote(true)
                }
            },
            take = {},
            takePool = { pool = it },
            sent = {},
            fail = {},
        )
        reads.subscribed()
        while (answers.isNotEmpty()) answers.removeAt(0)()
        return pool
    }

    @Test
    fun `a pool reaches the scoreboard it is given to and no other device, though every device is told to read`() {
        val scoreboard = tournament()
        link.host(bout)
        link.hostSpectators(bout)
        link.hostScoreboards(bout)
        accept("judge")
        spectate("spectator")
        joinTournament("given")
        joinTournament("other")
        peripheral.notifiedAll.clear()
        val text = scoreboard.handOver(1)!!

        link.give(1, 1, text)

        assertEquals(listOf(READ_TEXT), peripheral.notifiedAll)
        assertEquals(text, poolAt("given"))
        listOf("other", "judge", "spectator", "stranger").forEach { device ->
            assertNull(poolAt(device), device)
            // Nor by asking for the parts it was not told of.
            link.wrote(device, LINK_TOURNAMENT, "5 part 1 1")
            assertEquals("", link.read(device, LINK_TOURNAMENT).decodeToString(), device)
        }
        assertEquals(JOINED_TEXT, readBout("other"))
        assertEquals(bout.judgeText("Anna"), readBout("judge"))
        assertEquals(bout.judgeText(), readBout("spectator"))
        assertTrue(peripheral.notified.isEmpty())

        // Taken back, no part of it reads any more.
        scoreboard.takeBack(1)
        link.follow(scoreboard.tournament)
        link.wrote("given", LINK_TOURNAMENT, "5 part 1 1")
        assertEquals("", link.read("given", LINK_TOURNAMENT).decodeToString())
        assertEquals(JOINED_TEXT, readBout("given"))
    }

    @Test
    fun `beside each other, a spectator reads the tournament and a joined scoreboard its pool, neither what is the other's`() {
        val scoreboard = tournament()
        link.hostSpectators(bout)
        link.hostScoreboards(bout)
        spectate("spectator")
        joinTournament("joined")
        val text = scoreboard.handOver(1)!!
        link.give(1, 1, text)
        link.publish(bout, null, scoreboard.tournament)

        assertEquals(text, poolAt("joined"))
        assertEquals(textsOf(scoreboard.tournament), link.readTournament("spectator"))
        assertNull(poolAt("spectator"))
        assertTrue(link.readTournament("joined").all { it.isEmpty() })
    }

    @Test
    fun `a pool that comes back goes to this scoreboard alone, and no other device reads any of it`() {
        val host = tournament()
        val other = scoreboard().apply { addSharedPool(host.handOver(1)!!, Role.TABLE) }
        val returned = mutableListOf<String>()
        link.onReturned = { _, text -> returned += text }
        link.host(bout)
        link.hostSpectators(bout)
        link.hostScoreboards(bout)
        link.follow(host.tournament)
        accept("judge")
        spectate("spectator")
        joinTournament("other")
        link.wrote("holder", LINK_TOURNAMENT, joinTournamentText("holder", Role.TABLE, other.sharedPoolKey, "Anna"))
        link.acceptScoreboard(link.scoreboards.list.waiting.single())
        peripheral.notifiedAll.clear()

        link.wrote("holder", LINK_TOURNAMENT, "5 scores 1 1 1\n${other.handBack()!!}")

        assertEquals(listOf(other.handBack()!!), returned)
        assertTrue(peripheral.notifiedAll.isEmpty() && peripheral.notified.isEmpty())
        listOf("judge", "spectator", "other", "holder", "stranger").forEach { assertEquals("", link.read(it, LINK_TOURNAMENT).decodeToString(), it) }
        assertEquals(listOf(JOINED_TEXT, JOINED_TEXT), listOf("other", "holder").map(::readBout))
        assertEquals(bout.judgeText("Anna"), readBout("judge"))
        assertEquals(bout.judgeText(), readBout("spectator"))
    }

    @Test
    fun `a joined scoreboard reads that the tournament is over before the service closes`() {
        val host = tournament()
        link.hostScoreboards(bout)
        link.follow(host.tournament)
        joinTournament("a")

        link.follow(null)

        assertFalse(link.scoreboardsOn)
        assertNull(peripheral.advertising)
        assertEquals(OVER_TEXT, readBout("a"))
        assertTrue(peripheral.opened)

        peripheral.doWithin(FULL_READ_MILLIS)

        assertEquals("a", peripheral.dropped.first())
        assertFalse(peripheral.opened)
        assertNull(link.number)
    }

    @Test
    fun `a switch switched on again before the service closes keeps it open`() {
        link.hostScoreboards(bout)
        joinTournament("a")
        link.stopScoreboards()

        link.host(bout)
        peripheral.doWithin(FULL_READ_MILLIS)

        assertTrue(link.judgesOn && peripheral.opened)
        assertEquals(advertisedName(0, link.number!!, judgesOn = true, spectatorsOn = false), peripheral.localName)
    }

    @Test
    fun `the local name tells of the number, the judges and the roles, and changes when a judge is accepted`() {
        link.host(bout)
        val number = link.number!!

        assertEquals(advertisedName(0, number, judgesOn = true, spectatorsOn = false), peripheral.localName)

        accept("judge")

        assertEquals(advertisedName(1, number, judgesOn = true, spectatorsOn = false), peripheral.localName)
    }
}
