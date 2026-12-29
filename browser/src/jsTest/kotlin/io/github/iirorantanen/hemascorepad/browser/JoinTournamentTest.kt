package io.github.iirorantanen.hemascorepad.browser

import io.github.iirorantanen.hemascorepad.bout.BoutStore
import io.github.iirorantanen.hemascorepad.bout.Fencer
import io.github.iirorantanen.hemascorepad.bout.JoinedScoreboards
import io.github.iirorantanen.hemascorepad.bout.LET_GO_TEXT
import io.github.iirorantanen.hemascorepad.bout.LINK_BOUT
import io.github.iirorantanen.hemascorepad.bout.LINK_ROLES
import io.github.iirorantanen.hemascorepad.bout.LINK_TOURNAMENT
import io.github.iirorantanen.hemascorepad.bout.Question
import io.github.iirorantanen.hemascorepad.bout.READ_TEXT
import io.github.iirorantanen.hemascorepad.bout.RefereeAction
import io.github.iirorantanen.hemascorepad.bout.ReturnedParts
import io.github.iirorantanen.hemascorepad.bout.Role
import io.github.iirorantanen.hemascorepad.bout.TournamentRequest
import io.github.iirorantanen.hemascorepad.bout.advertisedBytes
import io.github.iirorantanen.hemascorepad.bout.readTournamentRequest
import io.github.iirorantanen.hemascorepad.bout.sharedPoolKey
import io.github.iirorantanen.hemascorepad.bout.whichText
import kotlinx.browser.localStorage
import kotlinx.browser.window
import org.khronos.webgl.DataView
import org.khronos.webgl.Int8Array
import kotlin.js.Json
import kotlin.js.Promise
import kotlin.js.json
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import io.github.iirorantanen.hemascorepad.bout.Scoreboard as RefereesScoreboard

private fun view(bytes: ByteArray) = DataView(bytes.unsafeCast<Int8Array>().buffer)

private fun wait(millis: Int = 150) = Promise { resolve, _ -> window.setTimeout({ resolve(Unit) }, millis) }

/** The host of a tournament keeps its own store, apart from the page's. */
private class InMemoryStore : BoutStore {
    private var pool: String? = null

    override fun read(): String? = null

    override fun write(text: String) = Unit

    override fun readResults(): String? = null

    override fun writeResults(text: String) = Unit

    override fun readPool(): String? = pool

    override fun writePool(text: String) {
        pool = text
    }

    override fun readTableOrders(): String? = null

    override fun writeTableOrders(text: String) = Unit
}

/**
 * A stand-in for Web Bluetooth with the host of a tournament of two pools of eight, scoreboard [number], by the bout module's
 * rules for the host. Every write is in [written]. With [notifiesOneDevice] false, as on Linux, it tells every device to
 * read. As Chrome does, a read of the bout characteristic also comes as a notification, and a drop from either side is told.
 */
private class Host(var number: Int = 4821, private val notifiesOneDevice: Boolean = true, recorded: Boolean = false) {
    val scoreboard = RefereesScoreboard(InMemoryStore()) {}.apply {
        startPool((10..25).map { "n".repeat(22) + it }, 2, Role.TABLE)
        if (recorded) {
            tournament!!.pools[1].order.indices.forEach { place ->
                openPoolBout(place, 1)
                handle(RefereeAction.AwardPoint(Fencer.RED))
                confirm(Question.RecordScore)
            }
        }
    }
    var scoreboards = JoinedScoreboards<String>()
    val written = mutableListOf<String>()
    var takesOthers = true

    /** Whether a connection comes up at all. */
    var reachable = true

    /** The part of the pool given at whose request the link drops, once, or null for none. */
    var cutOffAt: Int? = null

    private val returned = ReturnedParts<String>()
    private var answer = ByteArray(0)
    private var told: String? = null
    private var listener: (dynamic) -> Unit = {}
    private var onDrop: () -> Unit = {}
    var connected = false
    private val bout = json()
    private val device: Json

    val requests get() = written.mapNotNull(::readTournamentRequest)
    private val value get() = scoreboards.told("A").orEmpty()

    fun notify(text: String) {
        bout["value"] = view(text.encodeToByteArray())
        listener(json("target" to bout))
    }

    fun tell() {
        if (value == told) return
        told = value
        notify(if (notifiesOneDevice) value else READ_TEXT)
    }

    fun accept() {
        scoreboards = scoreboards.accept(scoreboards.list.waiting.single().code, scoreboard.tournament)
        tell()
    }

    fun give() {
        scoreboards = scoreboards.give(scoreboards.free.single(), 1, scoreboard.handOver(1)!!)
        tell()
    }

    /** The link drops, from either side. */
    fun drop() {
        if (!connected) return
        connected = false
        told = null
        scoreboards = scoreboards.drop("A")
        onDrop()
    }

    private fun wrote(text: String) {
        written += text
        when (val request = readTournamentRequest(text)) {
            is TournamentRequest.Join -> if (scoreboards.takesBack(request)) scoreboards = scoreboards.ask(request, "A")!! else return notify(LET_GO_TEXT)
            is TournamentRequest.Has -> scoreboards = scoreboards.has("A", request.pool)
            is TournamentRequest.Part -> {
                if (request.part == cutOffAt) {
                    cutOffAt = null
                    return drop()
                }
                answer = scoreboards.part("A", request).orEmpty().encodeToByteArray()
            }
            is TournamentRequest.Scores -> scoreboards.takesFrom("A")?.let { pool -> returned.add("A", request)?.let { scoreboard.takeReturned(pool, it) } }
            TournamentRequest.Which -> answer = scoreboard.tournament!!.whichText.encodeToByteArray()
            TournamentRequest.Leave -> scoreboards = scoreboards.leave("A")
            null -> error("No request: $text")
        }
        // As the host's own link does, once the write was answered.
        window.setTimeout(::tell)
    }

    init {
        bout["addEventListener"] = { _: String, listener: (dynamic) -> Unit -> this.listener = listener }
        bout["startNotifications"] = { Promise.resolve(bout) }
        bout["readValue"] = {
            val read = view(value.encodeToByteArray())
            Promise { resolve, _ ->
                window.setTimeout({
                    bout["value"] = read
                    listener(json("target" to bout))
                    resolve(read)
                })
            }
        }
        val requests = json(
            "readValue" to { Promise.resolve(view(answer)) },
            // Chrome's promise of a write gives undefined.
            "writeValueWithResponse" to { value: ByteArray ->
                wrote(value.decodeToString())
                js("Promise.resolve()")
            },
        )
        val roles = json("readValue" to { Promise.resolve(view(advertisedBytes(0, number, judgesOn = false, spectatorsOn = true, scoreboardsOn = takesOthers))) })
        val service = json(
            "getCharacteristic" to { uuid: String ->
                when (uuid) {
                    LINK_BOUT -> Promise.resolve(bout)
                    LINK_TOURNAMENT -> Promise.resolve(requests)
                    LINK_ROLES -> Promise.resolve(roles)
                    else -> Promise.reject(Error("No characteristic"))
                }
            },
        )
        val server = json("disconnect" to ::drop, "getPrimaryService" to { _: String -> Promise.resolve(service) })
        server["connect"] = {
            connected = reachable
            if (reachable) Promise.resolve(server) else Promise.reject(Error("Not in range"))
        }
        device = json("gatt" to server, "addEventListener" to { _: String, listener: () -> Unit -> onDrop = listener })
        nearby()
    }

    /** The browser's chooser gives this scoreboard from now on, or the [pick] given. */
    fun nearby(pick: () -> dynamic = { Promise.resolve(device) }) {
        val bluetooth = json("getAvailability" to { Promise.resolve(true) }, "requestDevice" to { _: dynamic -> pick() })
        js("Object").defineProperty(window.navigator, "bluetooth", json("value" to bluetooth, "configurable" to true))
    }
}

/** A page that joins a tournament, as Pool drives it: the link and the page's own scoreboard, whose pool it holds. */
class JoinTournamentTest {
    private val own = RefereesScoreboard(BoutStorage) {}
    private var free = true
    private val page: JoinedScoreboard = JoinedScoreboard({ "Anna" }, { free && !judge.busy && !spectator.busy }, { text, role ->
        own.addSharedPool(text, role)
        hold()
        own.sharedPoolKey
    }, { spectator.release() }) { draw() }
    private val judge: JudgeLink = JudgeLink({ "" }, { page.pause() }) { draw() }
    private val spectator: Spectator = Spectator({ page.pause() }) { draw() }

    /** Each change draws the page, which then connects again where it can. */
    private fun draw() = page.seek()

    private fun hold() = page.holdPool(own.sharedPoolKey, own.handBack(), own.role)

    private fun record() {
        val place = own.pool!!.order.indices.first { it !in own.pool!!.scores }
        own.openPoolBout(place)
        own.handle(RefereeAction.AwardPoint(Fencer.BLUE))
        own.confirm(Question.RecordScore)
        hold()
    }

    /** The page joined [host], was accepted and given Pool B. */
    private fun joined(host: Host): Promise<Unit> {
        page.choose()
        return wait().then { page.join(Role.TABLE) }.then { wait() }.then { host.accept() }.then { wait() }.then { host.give() }.then { wait(400) }.then {}
    }

    @AfterTest
    fun noBluetooth() {
        page.pause()
        js("delete navigator.bluetooth")
        localStorage.clear()
    }

    @Test
    fun nothingIsWrittenBeforeJoinAndThenTheCodeShows(): Promise<Unit> {
        val host = Host()
        page.choose()
        return wait().then {
            assertEquals("Scoreboard 4821", page.line)
            assertEquals(4821, page.number)
            assertEquals(emptyList(), host.written)
            // The link of the step before Join drops, and Join connects again.
            page.pause()
            assertEquals(false, host.connected)
            assertEquals(4821, page.number)

            page.join(Role.REFEREE)
        }.then { wait() }.then {
            val asked = host.requests.single() as TournamentRequest.Join
            assertEquals(listOf<Any?>("Anna", Role.REFEREE, null, false), listOf(asked.name, asked.role, asked.pool, asked.again))
            assertEquals(host.scoreboards.list.waiting.single().code, page.tournament?.code)

            // Not accepted yet: the page does not connect again by itself.
            page.pause()
            page.seek()
            assertEquals("Disconnected", page.tournament?.away)
        }.then { wait(1200) }.then { assertEquals(false, host.connected) }
    }

    @Test
    fun aScoreboardWithNoTournamentOrOutOfReachCannotBeJoined(): Promise<Unit> {
        val host = Host().apply { takesOthers = false }
        page.choose()
        return wait().then {
            assertEquals("Scoreboard 4821 has no tournament to join", page.line)
            assertNull(page.number)
            host.reachable = false
            page.choose()
        }.then { wait() }.then {
            assertEquals("Disconnected", page.line)
            assertNull(page.number)
            assertEquals(emptyList(), host.written)
        }
    }

    private fun aPoolArrivesAndItsScoresComeBack(notifiesOneDevice: Boolean): Promise<Unit> {
        val host = Host(notifiesOneDevice = notifiesOneDevice, recorded = true)
        return joined(host).then {
            assertEquals(host.scoreboard.pools[1].names, own.pool?.names)
            assertEquals(host.scoreboard.pools[1].scores, own.pool?.scores)
            assertEquals(28, own.pool?.scores?.size)
            assertEquals(Role.TABLE, own.role)
            assertEquals(true, page.tournament?.scoresSent)

            own.deleteRecordedScore(3)
            own.confirm(Question.Withdraw(own.pool!!.names[0]))
            own.rename(own.pool!!.names, own.pool!!.names.map { it.replaceFirst("n", "m") })
            hold()
            assertEquals(false, page.tournament?.scoresSent)
        }.then { wait(400) }.then {
            assertEquals(true, page.tournament?.scoresSent)
            assertEquals(own.pool?.names, host.scoreboard.pools[1].names)
            assertEquals(own.pool?.scores, host.scoreboard.pools[1].scores)
            assertEquals(own.pool?.withdrawn, host.scoreboard.pools[1].withdrawn)
        }
    }

    @Test
    fun aFullPoolArrivesWholeAndGoesBackWhole() = aPoolArrivesAndItsScoresComeBack(notifiesOneDevice = true)

    @Test
    fun aFullPoolArrivesAndGoesBackWithAHostThatTellsEveryDeviceToRead() = aPoolArrivesAndItsScoresComeBack(notifiesOneDevice = false)

    @Test
    fun aPoolCutOffOnItsWayAddsNothingAndArrivesOnceConnectedAgain(): Promise<Unit> {
        val host = Host(recorded = true)
        page.choose()
        return wait().then { page.join(Role.TABLE) }.then { wait() }.then { host.accept() }.then { wait() }.then {
            host.cutOffAt = 3
            host.give()
        }.then { wait() }.then {
            assertNull(host.cutOffAt)
            assertNull(own.pool)
            assertEquals("Disconnected", page.tournament?.away)
        }.then { wait(1500) }.then { assertEquals(28, own.pool?.scores?.size) }
    }

    @Test
    fun onceAcceptedThePageConnectsAgainByItselfAndSendsWhatWasRecordedMeanwhile(): Promise<Unit> {
        val host = Host()
        return joined(host).then {
            // Hidden, or judging: the link drops, and the pool goes on.
            free = false
            page.pause()
            record()
            page.seek()
            assertEquals("Disconnected", page.tournament?.away)
        }.then { wait(1200) }.then {
            assertEquals(false, host.connected)
            free = true
            page.seek()
        }.then { wait(400) }.then {
            assertNull(page.tournament?.away)
            assertEquals(own.pool?.scores, host.scoreboard.pools[1].scores)

            // Out of reach for longer than Join again looks for.
            host.reachable = false
            host.drop()
            record()
        }.then { wait(1200) }.then {
            assertEquals("Disconnected", page.tournament?.away)
            host.reachable = true
        }.then { wait(1500) }.then {
            assertNull(page.tournament?.away)
            assertEquals(own.pool?.scores, host.scoreboard.pools[1].scores)
            assertEquals(1, host.requests.filterIsInstance<TournamentRequest.Join>().map { it.id }.distinct().size)
        }
    }

    @Test
    fun chooseAgainJoinsTheSameScoreboardInItsPlaceAndAnotherUnderANewIdentifier(): Promise<Unit> {
        val host = Host()
        lateinit var other: Host
        lateinit var id: String
        return joined(host).then {
            id = assertNotNull(page.tournament).id
            host.reachable = false
            host.drop()
            host.reachable = true
            page.choose()
        }.then { wait() }.then {
            assertEquals(4821, page.number)
            // Closed with no Join: the page goes on trying the tournament joined.
            page.closed()
            page.seek()
        }.then { wait(400) }.then {
            assertNull(page.number)
            assertEquals(true, page.tournament?.accepted)
            host.drop()
            page.choose()
        }.then { wait() }.then { page.join(Role.REFEREE) }.then { wait(400) }.then {
            assertEquals(true, page.tournament?.accepted)
            assertEquals(id, page.tournament?.id)

            own.confirm(Question.End)
            hold()
            host.drop()
            other = Host(number = 5555)
            page.choose()
        }.then { wait() }.then { page.join(Role.REFEREE) }.then { wait() }.then {
            assertEquals(5555, page.tournament?.number)
            assertNotNull(page.tournament?.code)
            assertEquals(false, id == other.scoreboards.list.waiting.single().id)
        }
    }

    @Test
    fun aPoolOfAnotherTournamentIsRefusedWithNothingSentAndAfterAReloadThePoolIsNamed(): Promise<Unit> {
        val host = Host()
        lateinit var other: Host
        own.addSharedPool(host.scoreboard.handOver(1)!!, Role.TABLE)
        record()
        page.choose()
        return wait().then { page.join(Role.TABLE) }.then { wait() }.then {
            assertEquals(own.sharedPoolKey, host.requests.filterIsInstance<TournamentRequest.Join>().single().pool)
            host.accept()
        }.then { wait(400) }.then {
            assertEquals(true, page.tournament?.scoresSent)
            assertEquals(own.pool?.scores, host.scoreboard.pools[1].scores)

            page.leave()
            assertNull(page.tournament)
        }.then { wait() }.then {
            assertEquals(TournamentRequest.Leave, host.requests.last())
            assertEquals(emptyMap(), host.scoreboards.list.places)
            other = Host(number = 5555)
            other.scoreboard.handOver(0)
            page.choose()
        }.then { wait() }.then { page.join(Role.TABLE) }.then { wait() }.then {
            assertEquals("This pool is from another tournament", page.tournament?.away)
            assertEquals(listOf<TournamentRequest>(TournamentRequest.Which), other.requests)
        }
    }

    @Test
    fun judgingOrFollowingKeepsTheTournamentsLinkDownUntilItEnds(): Promise<Unit> {
        val host = Host()
        fun joins() = host.requests.count { it is TournamentRequest.Join }
        return joined(host).then { judge.choose() }.then { wait(1300) }.then {
            assertEquals("Scoreboard 4821 has Judges off", judge.judging?.away)
            assertEquals("Disconnected", page.tournament?.away)
            assertEquals(1, joins())
            judge.leave()
        }.then { wait(400) }.then {
            assertNull(page.tournament?.away)
            assertEquals(2, joins())

            spectator.choose()
        }.then { wait(1300) }.then {
            assertEquals(4821, spectator.number)
            assertEquals("Disconnected", page.tournament?.away)
            assertEquals(2, joins())
            // The settings closed without Follow.
            spectator.release()
            page.seek()
        }.then { wait(400) }.then { assertNull(page.tournament?.away) }
    }

    @Test
    fun joiningTakesTheLinkOfAScoreboardPickedToFollowUntilFollowTakesItBack(): Promise<Unit> {
        val host = Host()
        spectator.choose()
        return wait().then { page.choose() }.then { wait() }.then { page.join(Role.TABLE) }.then { wait() }.then {
            // The settings closed without Follow.
            spectator.release()
            assertEquals(true, host.connected)
            assertNotNull(page.tournament?.code)

            host.accept()
        }.then { wait() }.then { spectator.choose() }.then { wait() }.then {
            assertEquals("Disconnected", page.tournament?.away)
            page.joinAgain()
        }.then { wait(400) }.then {
            assertEquals(true, page.tournament?.accepted)
            assertEquals(4821, spectator.number)
            spectator.follow()
            assertEquals("Disconnected", page.tournament?.away)
        }
    }

    @Test
    fun followsChooserClosedWithNoPickLetsThePageConnectAgain(): Promise<Unit> {
        val host = Host()
        return joined(host).then { spectator.choose() }.then { wait() }.then {
            assertEquals("Disconnected", page.tournament?.away)
            host.nearby { js("Promise.reject(new DOMException('', 'NotFoundError'))") }
            spectator.choose()
        }.then { wait(400) }.then { assertNull(page.tournament?.away) }
    }

    @Test
    fun chooseAgainWhileJoinAgainLooksReadsTheScoreboardPickedAndLeavesTheOther(): Promise<Unit> {
        val host = Host()
        return joined(host).then {
            host.reachable = false
            host.drop()
            page.joinAgain()
            assertEquals("Looking for scoreboard 4821", page.tournament?.away)
            Host(number = 5555)
            page.choose()
        }.then { wait() }.then {
            assertEquals(5555, page.number)
            host.reachable = true
        }.then { wait(1300) }.then {
            assertEquals(5555, page.number)
            assertEquals(false, host.connected)
        }
    }

    @Test
    fun aScoreboardRemovedDoesNotConnectAgainByItself(): Promise<Unit> {
        val host = Host()
        return joined(host).then { host.notify(LET_GO_TEXT) }.then { wait(1300) }.then {
            assertEquals("Disconnected", page.tournament?.away)
            assertEquals(false, host.connected)
        }
    }
}
