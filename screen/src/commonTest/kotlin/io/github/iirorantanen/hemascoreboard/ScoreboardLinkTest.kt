package io.github.iirorantanen.hemascoreboard

import io.github.iirorantanen.hemascoreboard.bout.BoutState
import io.github.iirorantanen.hemascoreboard.bout.Fencer
import io.github.iirorantanen.hemascoreboard.bout.JUDGES_FULL_TEXT
import io.github.iirorantanen.hemascoreboard.bout.LINK_BOUT
import io.github.iirorantanen.hemascoreboard.bout.LINK_CALL
import io.github.iirorantanen.hemascoreboard.bout.LINK_JUDGE
import io.github.iirorantanen.hemascoreboard.bout.LINK_ROLES
import io.github.iirorantanen.hemascoreboard.bout.LINK_SPECTATOR
import io.github.iirorantanen.hemascoreboard.bout.MAX_JUDGES
import io.github.iirorantanen.hemascoreboard.bout.RefereeAction
import io.github.iirorantanen.hemascoreboard.bout.Ruleset
import io.github.iirorantanen.hemascoreboard.bout.Settings
import io.github.iirorantanen.hemascoreboard.bout.advertisedBytes
import io.github.iirorantanen.hemascoreboard.bout.joinText
import io.github.iirorantanen.hemascoreboard.bout.judgeText
import io.github.iirorantanen.hemascoreboard.bout.waitingText
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A peripheral that records what the scoreboard's side of the link asks of it, with devices named by a string. */
private class FakePeripheral : Peripheral<String> {
    override var canAdvertise = true
    override var bluetoothOn = true
    var opened = false
    var advertising: ByteArray? = null

    /** Each notification, as the device and the text. */
    val notified = mutableListOf<Pair<String, String>>()

    /** Each device let go, with the text it was told. */
    val letGo = mutableListOf<Pair<String, String>>()
    val dropped = mutableListOf<String>()

    override fun open(link: ScoreboardLink<String>): Boolean {
        opened = true
        return true
    }

    override fun close() {
        opened = false
    }

    override fun advertise(serviceData: ByteArray) {
        advertising = serviceData
    }

    override fun stopAdvertising() {
        advertising = null
    }

    override fun notify(device: String, value: ByteArray): Boolean = notified.add(device to value.decodeToString())

    override fun letGo(device: String, value: ByteArray) {
        letGo += device to value.decodeToString()
    }

    override fun drop(device: String) {
        dropped += device
    }
}

private val bout = BoutState(Settings(myName = "Anna"))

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

        link.publish(started)
        link.publish(scored)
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

        link.publish(bout.copy(nextSettings = bout.nextSettings.copy(ruleset = Ruleset.NORDIC_3_2)))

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

    @Test
    fun `a device that cannot advertise cannot host`() {
        peripheral.canAdvertise = false

        link.host(bout)

        assertTrue(link.cannotHost)
        assertFalse(link.judgesOn)
        assertFalse(peripheral.opened)
    }
}
