package io.github.iirorantanen.hemascorepad.browser

import io.github.iirorantanen.hemascorepad.bout.ASK_TOURNAMENT_TEXT
import io.github.iirorantanen.hemascorepad.bout.Advertised
import io.github.iirorantanen.hemascorepad.bout.DIFFERENT_RELEASE_TEXT
import io.github.iirorantanen.hemascorepad.bout.DISCONNECTED
import io.github.iirorantanen.hemascorepad.bout.JoinedTournament
import io.github.iirorantanen.hemascorepad.bout.LEAVE_TEXT
import io.github.iirorantanen.hemascorepad.bout.LINK_BOUT
import io.github.iirorantanen.hemascorepad.bout.LINK_SERVICE
import io.github.iirorantanen.hemascorepad.bout.LINK_TOURNAMENT
import io.github.iirorantanen.hemascorepad.bout.PoolReads
import io.github.iirorantanen.hemascorepad.bout.Role
import io.github.iirorantanen.hemascorepad.bout.SharedPoolReading
import io.github.iirorantanen.hemascorepad.bout.fromAnotherTournament
import io.github.iirorantanen.hemascorepad.bout.hasPoolText
import io.github.iirorantanen.hemascorepad.bout.joinTournamentText
import io.github.iirorantanen.hemascorepad.bout.lookingText
import io.github.iirorantanen.hemascorepad.bout.notFoundText
import io.github.iirorantanen.hemascorepad.bout.scoreboardText
import kotlinx.browser.window
import org.w3c.dom.events.Event
import kotlin.js.Date
import kotlin.js.Promise
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** How long an attempt to connect may take, and Join again may look. */
private const val LOOKING_MS = 10_000

/** The pause before the next attempt to connect. */
private const val RETRY_MS = 1_000

/** How long Leave's write has to go before the link drops. */
private const val LEAVING_MS = 1_000

/**
 * The browser version joining a tournament that a scoreboard in the Android app, or in the desktop app on Linux, hosts, over
 * Web Bluetooth (ADR 0055). The scoreboard is chosen in the browser's chooser, which cannot be relied on to show its number,
 * so Join is a step of its own once the number was read, and nothing but that read goes to it before. Once accepted, the page
 * connects again by itself while it is [free]: shown, and neither judging nor following a bout. Nothing is stored.
 *
 * [onPool] takes the shared pool the tournament gave this scoreboard, as text, with the role to open it under, and gives
 * [io.github.iirorantanen.hemascorepad.bout.sharedPoolKey] once added, or null where it was not. [onLink] comes before the
 * referee links to a scoreboard: one picked, Join and Join again. Each change calls [onChange].
 */
class JoinedScoreboard(
    private val myName: () -> String,
    private val free: () -> Boolean,
    private val onPool: (String, Role) -> String?,
    private val onLink: () -> Unit,
    private val onChange: () -> Unit,
) {
    /** The tournament this page joined, or null. */
    var tournament: JoinedTournament? = null
        private set

    /** The line of the scoreboard picked, or why none could be, or null for none. */
    var line: String? = null
        private set

    /** The number of the scoreboard picked, once read and with a tournament to join, which Join joins. */
    var number: Int? = null
        private set

    /** The scoreboard picked and not yet joined, and whether its link is up or being made. */
    private var picked: BluetoothDevice? = null
    private var reaching = false

    val chosen: Boolean get() = picked != null

    /** The device of the tournament joined, and the link to it, up or being made. */
    private var device: BluetoothDevice? = null
    private var link: Joiner? = null

    /** The link of a tournament left, until Leave's write had time to go. */
    private var leaving: Joiner? = null

    /** Counts the scoreboards picked and the links dropped: an answer to an earlier pick changes nothing. */
    private var attempt = 0

    /** The timer of the next attempt to connect, or null for none. */
    private var retry: Int? = null

    /** When Join again gives up. */
    private var lookingUntil = 0.0

    /** My name as it was sent last, which connecting again by itself sends too: a change goes with the next Join again. */
    private var sentName = ""

    /** The pool this page has, as the host is told it, or null for none, the whole of it as a shared pool, and the one that last arrived whole at the host. */
    private var pool: String? = null
    private var poolText: String? = null
    private var sentText: String? = null

    private fun change(tournament: JoinedTournament?) {
        if (tournament == this.tournament) return
        this.tournament = tournament
        onChange()
    }

    /** Opens the browser's chooser, and reads the scoreboard picked, then or where there is no Bluetooth with [onChosen] first. Closing it with no pick changes nothing. */
    fun choose(onChosen: () -> Unit = {}) = chooseScoreboard({
        forgetPicked()
        line = NO_BLUETOOTH
        onChosen()
        onChange()
    }) { device ->
        onLink()
        pause()
        forgetPicked()
        picked = device
        reaching = true
        // Only the device of the link that is up: one left a moment ago can still report its drop.
        device.addEventListener("gattserverdisconnected", { link?.takeIf { it.device == device && it.subscribed }?.failed() })
        val tried = attempt
        onChosen()
        onChange()
        readRoles(device).then({ roles: Advertised? ->
            if (tried != attempt) return@then
            line = when {
                roles == null -> DIFFERENT_RELEASE_TEXT
                !roles.scoreboardsOn -> "${scoreboardText(roles.number)} has no tournament to join"
                else -> scoreboardText(roles.number)
            }
            if (roles?.scoreboardsOn == true) number = roles.number else drop()
            onChange()
        }, {
            if (tried != attempt) return@then
            drop()
            line = DISCONNECTED
            onChange()
        })
    }

    private fun forgetPicked() {
        picked = null
        line = null
        number = null
    }

    /**
     * Join a tournament closed before Join: the link to the scoreboard picked drops, and its number stays with Join, which
     * connects again. With a tournament joined, the page goes on trying that one instead.
     */
    fun closed() {
        if (picked != null) drop()
        if (number == null || tournament != null) forgetPicked()
        onChange()
    }

    /** Asks to join the tournament of the scoreboard picked as [role], in the place it holds for this page where it does. */
    @OptIn(ExperimentalUuidApi::class)
    fun join(role: Role) {
        val device = picked ?: return
        val number = number ?: return
        onLink()
        forgetPicked()
        reaching = false
        this.device = device
        val held = tournament?.takeIf { it.number == number && it.holding }
        if (held == null) sentText = null
        tournament = held?.copy(role = role, away = null) ?: JoinedTournament(number, Uuid.random().toString(), role)
        sentName = myName()
        connect(Trying.JOIN)
        onChange()
    }

    /** Looks for the scoreboard of the tournament joined for ten seconds, and joins it with the same identifier and the role and name of now. */
    fun joinAgain() {
        val joining = tournament ?: return
        onLink()
        drop()
        lookingUntil = Date.now() + LOOKING_MS
        sentName = myName()
        connect(Trying.JOIN_AGAIN)
        change(joining.disconnected(lookingText(joining.number)))
    }

    /**
     * Connects to the tournament joined again by itself, for as long as it takes (ADR 0052), unless it is connected or trying:
     * while the host holds this page's place, as far as it told, the page is [free] and no other scoreboard is picked.
     */
    fun seek() {
        val joining = tournament ?: return
        if (!joining.holding || link != null || retry != null || picked != null || !free()) return
        connect(Trying.BY_ITSELF)
        change(joining.disconnected())
    }

    /**
     * Drops each link, as the page is hidden or links to a scoreboard to judge, follow or film. The tournament shows
     * "Disconnected", and the pool stays. The caller draws the change once the page is no longer [free]: drawn before that, it
     * would connect again at once.
     */
    fun pause() {
        if (reaching && number == null) line = DISCONNECTED
        if (link != null || retry != null) tournament = tournament?.disconnected()
        drop()
    }

    /** Leaves the tournament, telling the host, which frees the place, where the link is up. The pool stays on this page. */
    fun leave() {
        if (tournament == null) return
        val left = link?.takeIf { it.subscribed }
        // The link Leave is written over goes on past the drop.
        if (left != null) link = null
        drop()
        device = null
        leaving = left
        left?.run {
            reads.write(LEAVE_TEXT)
            window.setTimeout(::close, LEAVING_MS)
        }
        change(null)
    }

    /**
     * Tells the host of the tournament joined which pool this page has, by its [key], or null for none, once that changes, and
     * sends it the [pool], the whole of it as a shared pool, at each change. The [role] the pool is open under, null with none
     * open, stays that of the next join and the next pool after End pool.
     */
    fun holdPool(key: String?, pool: String?, role: Role?) {
        val before = tournament?.let { it.copy(role = role ?: it.role) }
        if (pool == poolText) return change(before)
        val changed = key != this.pool
        this.pool = key
        poolText = pool
        if (pool == null) sentText = null
        if (changed) link?.reads?.write(hasPoolText(key))
        link?.reads?.send(pool)
        change(before?.poolChanged(sent = pool == sentText, another = changed))
    }

    /** Drops each link, up or being made, and connects no more. */
    private fun drop() {
        attempt++
        retry?.let(window::clearTimeout)
        retry = null
        val dropping = listOfNotNull(link, leaving)
        link = null
        leaving = null
        dropping.forEach { it.close() }
        if (reaching) picked?.gatt?.disconnect()
        reaching = false
    }

    /** Who connects: Join, once, Join again, until [lookingUntil], or the page by itself, without an end. */
    private enum class Trying { JOIN, JOIN_AGAIN, BY_ITSELF }

    private fun connect(trying: Trying) {
        val device = device ?: return
        link = Joiner(device, trying).also { it.start() }
    }

    /** The link to the host was lost or not made, while [trying]: the next attempt follows after a pause where one is to, and the line says why this page is not connected. */
    private fun lost(trying: Trying) {
        drop()
        val joining = tournament ?: return
        val next = if (trying == Trying.JOIN_AGAIN && Date.now() < lookingUntil) Trying.JOIN_AGAIN else Trying.BY_ITSELF.takeIf { joining.holding && free() }
        if (next != null) {
            retry = window.setTimeout({
                retry = null
                connect(next)
            }, RETRY_MS)
        }
        if (next != Trying.JOIN_AGAIN) change(joining.disconnected(if (trying == Trying.JOIN_AGAIN && next == null) notFoundText(joining.number) else DISCONNECTED))
    }

    /** Drops the link for good, and shows [why]: only Join again and Choose again connect. */
    private fun dropForGood(why: String) {
        drop()
        change(tournament?.letGo(why))
    }

    /**
     * This page's link to the host of the tournament on [device]. It checks that the scoreboard is still the one joined, and with a
     * pool first asks which tournament it hosts, and sends no name, role or pool to another. One that is leaving goes on until it
     * is closed, and changes nothing here.
     */
    private inner class Joiner(val device: BluetoothDevice, private var trying: Trying) {
        private var closed = false

        /** Whether the host told this page anything over this link. */
        private var heard = false
        private lateinit var bout: BluetoothRemoteGATTCharacteristic
        private lateinit var requests: BluetoothRemoteGATTCharacteristic

        /** The pool this link starts with: a change since goes through [reads]. */
        private val asPool = pool

        var subscribed = false
            private set

        private val current get() = this == link

        val reads: PoolReads = PoolReads(
            startRead = { bout.readValue().answered({ reads.read(null) }) { reads.read(it.bytes) } },
            startPartRead = { requests.readValue().answered({ reads.partRead(null) }) { reads.partRead(it.bytes) } },
            startWrite = { text -> requests.writeValueWithResponse(text.encodeToByteArray()).answered({ reads.wrote(false) }) { reads.wrote(true) } },
            take = { if (current) told(it) },
            takePool = { text ->
                // A pool that does not open here, as one a later release wrote, has not arrived, nor would it the next time.
                val role = tournament?.role
                if (current && role != null && onPool(text, role) == null) dropForGood(DISCONNECTED)
            },
            sent = {
                if (current) {
                    sentText = it
                    change(tournament?.copy(scoresSent = it == poolText))
                }
            },
            fail = ::failed,
            webBluetooth = true,
        ).also { it.send(poolText) }

        /** Goes on with [onDone] once the request is back, or with [onFail] where it failed, unless the link is closed by then. */
        private fun <T> Promise<T>.answered(onFail: () -> Unit, onDone: (T) -> Unit): Boolean {
            then({ if (!closed) onDone(it) }, { if (!closed) onFail() })
            return true
        }

        fun close() {
            if (closed) return
            closed = true
            device.gatt.disconnect()
        }

        fun failed() {
            if (current) lost(trying)
        }

        /** Takes what the host tells this page of its request and its pool. An empty text lets it go: Refuse, or the host left the foreground, and then it holds the place of a scoreboard it accepted. */
        private fun told(text: String) {
            // Connected: what is lost from now on is looked for by itself, and not for Join again.
            trying = Trying.BY_ITSELF
            heard = true
            if (text.isEmpty()) return failed()
            val told = tournament?.told(text, hasPool = pool != null) ?: return
            if (told.away != null) drop()
            change(told)
        }

        fun start() {
            val joining = tournament ?: return
            val wait = if (trying == Trying.JOIN_AGAIN) lookingUntil - Date.now() else LOOKING_MS.toDouble()
            window.setTimeout({ if (!heard) failed() }, wait.toInt())
            readRoles(device).then({ roles: Advertised? ->
                when {
                    !current -> {}
                    roles == null -> dropForGood(DIFFERENT_RELEASE_TEXT)
                    // Its app was closed, or its tournament ended: another one is not joined unseen.
                    roles.number != joining.number || !roles.scoreboardsOn -> failed()
                    else -> ask()
                }
            }, { failed() })
        }

        private fun ask() = device.gatt.connect().next(::failed) { gatt ->
            gatt.getPrimaryService(LINK_SERVICE).next(::failed) { service ->
                service.getCharacteristic(LINK_TOURNAMENT).next(::failed) { found ->
                    requests = found
                    if (asPool == null) {
                        introduce(service)
                    } else {
                        write(ASK_TOURNAMENT_TEXT) {
                            found.readValue().next(::failed) { answer ->
                                when {
                                    !current -> {}
                                    fromAnotherTournament(asPool, answer.bytes.decodeToString()) -> dropForGood(SharedPoolReading.FromAnotherTournament.line)
                                    else -> introduce(service)
                                }
                            }
                        }
                    }
                }
            }
        }

        private fun write(text: String, onDone: () -> Unit) = requests.writeValueWithResponse(text.encodeToByteArray()).next(::failed) { if (current) onDone() }

        /** Writes who this page is, then subscribes to what the host tells it. */
        private fun introduce(service: BluetoothRemoteGATTService) {
            val joining = tournament ?: return
            write(joinTournamentText(joining.id, joining.role, asPool, sentName, again = trying == Trying.BY_ITSELF)) {
                service.getCharacteristic(LINK_BOUT).next(::failed) { found ->
                    if (!current) return@next
                    bout = found
                    found.addEventListener("characteristicvaluechanged", { event: Event ->
                        if (!closed) reads.notified(event.target.unsafeCast<BluetoothRemoteGATTCharacteristic>().value?.bytes ?: ByteArray(0))
                    })
                    found.startNotifications().next(::failed) {
                        if (!current) return@next
                        subscribed = true
                        reads.subscribed()
                    }
                }
            }
        }
    }
}
