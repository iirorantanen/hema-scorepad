package io.github.iirorantanen.hemascorepad.browser

import io.github.iirorantanen.hemascorepad.bout.Advertised
import io.github.iirorantanen.hemascorepad.bout.BoutReads
import io.github.iirorantanen.hemascorepad.bout.BoutState
import io.github.iirorantanen.hemascorepad.bout.DIFFERENT_RELEASE_TEXT
import io.github.iirorantanen.hemascorepad.bout.DISCONNECTED
import io.github.iirorantanen.hemascorepad.bout.FollowedTournament
import io.github.iirorantanen.hemascorepad.bout.JUDGE_LINK_VERSION
import io.github.iirorantanen.hemascorepad.bout.LINK_BOUT
import io.github.iirorantanen.hemascorepad.bout.LINK_ON_DECK
import io.github.iirorantanen.hemascorepad.bout.LINK_ROLES
import io.github.iirorantanen.hemascorepad.bout.LINK_SERVICE
import io.github.iirorantanen.hemascorepad.bout.LINK_SPECTATOR
import io.github.iirorantanen.hemascorepad.bout.judgedBout
import io.github.iirorantanen.hemascorepad.bout.lookingText
import io.github.iirorantanen.hemascorepad.bout.notFoundText
import io.github.iirorantanen.hemascorepad.bout.readSameRelease
import io.github.iirorantanen.hemascorepad.bout.scoreboardText
import io.github.iirorantanen.hemascorepad.bout.showsTournamentView
import kotlinx.browser.window
import org.khronos.webgl.Int8Array
import kotlin.js.json

/** Web Bluetooth, or undefined in a browser without it: Safari, Firefox, and Chrome on Linux without its flag. */
private val bluetooth: dynamic get() = window.navigator.asDynamic().bluetooth

/** Whether this browser has Web Bluetooth, so Follow a bout shows in the settings. */
val hasBluetooth: Boolean get() = bluetooth != undefined

/** The bytes of a value Web Bluetooth read or was notified: a ByteArray is an Int8Array in Kotlin/JS. */
private fun bytesOf(view: dynamic): ByteArray = Int8Array(view.buffer, view.byteOffset, view.byteLength).unsafeCast<ByteArray>()

/** What [device] says of itself once connected: null for another release, with no roles to read or other bytes. Rejects when the link fails. */
internal fun readRoles(device: dynamic): dynamic = device.gatt.connect().then { server: dynamic -> server.getPrimaryService(LINK_SERVICE) }.then { service: dynamic ->
    service.getCharacteristic(LINK_ROLES).then({ roles: dynamic ->
        roles.readValue().then { value: dynamic -> readSameRelease(bytesOf(value)) }
    }, { error: dynamic ->
        // A release before the roles were readable has the service without them.
        if (error.name == "NotFoundError") null else throw error.unsafeCast<Throwable>()
    })
}

/**
 * The scoreboard followed: its [number], its bout once one arrived, the line that shows while this browser does not
 * follow it, with Join again unless [canJoinAgain] is false, its "On deck" line, or null for none, and its open [tournament],
 * or null before any was read, and under Film a bout.
 */
data class Following(val number: Int, val bout: BoutState? = null, val away: String? = null, val canJoinAgain: Boolean = true, val onDeck: String? = null, val tournament: FollowedTournament? = null) {
    /** Whether the page shows the tournament view in place of the bout. */
    val showsTournamentView: Boolean get() = bout?.showsTournamentView(tournament) == true
}

/**
 * The browser version following a referee's scoreboard in the Android app as a spectator, over Web Bluetooth (ADR 0040).
 * The scoreboard is chosen in Chrome's chooser, which cannot tell scoreboards apart, so its number shows once connected.
 * Following adds a history entry, so Back leaves. Nothing is stored, and nothing reconnects by itself. [onLink] comes before
 * the link to a scoreboard is made, and each change calls [onChange].
 */
class Spectator(private val onLink: () -> Unit = {}, private val onChange: () -> Unit) {
    /** The line under Follow a bout in the settings, or null for none. */
    var line: String? = null
        private set

    /** The number of the scoreboard chosen, connected and with Spectators on, while Follow shows. */
    var number: Int? = null
        private set

    /** The device chosen in Chrome's chooser, until Leave or Choose again: Join again connects to it. */
    private var device: dynamic = null

    val chosen: Boolean get() = device != null

    /** The scoreboard this browser follows, or null for its own bout. */
    var following: Following? = null
        private set

    /** Counts each connection started and dropped: a reply to an earlier one changes nothing. */
    private var attempt = 0

    /** Whether the connection of the current [attempt] has subscribed to the bout. */
    private var linked = false

    /** Whether a link is up or being made, the step before Follow's included. Another part of the page can link to the same device while none is. */
    private var hasLink = false

    /** Whether this page follows a scoreboard, or holds the link of the step before Follow. */
    val busy: Boolean get() = following != null || hasLink

    init {
        // Back, or Leave, which goes back, leaves the scoreboard and takes the entry following added with it.
        window.addEventListener("popstate", { if (following != null) leave() })
    }

    /** Whether the scoreboard is chosen under Film a bout, whose steps show Film in Follow's place, rather than under Follow a bout. */
    var filming = false
        private set

    /**
     * Drops any link, then opens Chrome's chooser of the devices that offer the scoreboard's service, and reads the one
     * picked. Closing the chooser with no pick leaves the line and Follow as they were: Follow connects again. Under Film a
     * bout ([filming]) the steps show under it.
     */
    fun choose(filming: Boolean = false) {
        drop()
        if (filming != this.filming) {
            device = null
            line = null
            number = null
            this.filming = filming
        }
        // Also with the steps as they were: the link dropped leaves a tournament joined free to connect again.
        onChange()
        bluetooth.requestDevice(json("filters" to arrayOf(json("services" to arrayOf(LINK_SERVICE))))).then({ picked: dynamic ->
            onLink()
            hasLink = true
            device = picked
            line = null
            number = null
            picked.addEventListener("gattserverdisconnected", { dropped(picked) })
            val tried = ++attempt
            onChange()
            readRoles(picked).then({ roles: Advertised? ->
                if (tried != attempt) return@then
                line = when {
                    roles == null -> DIFFERENT_RELEASE_TEXT
                    !roles.spectatorsOn -> "${scoreboardText(roles.number)} has Spectators off"
                    else -> scoreboardText(roles.number)
                }
                if (roles?.spectatorsOn == true) number = roles.number else drop()
                onChange()
            }, {
                if (tried != attempt) return@then
                drop()
                line = DISCONNECTED
                onChange()
            })
        }, { error: dynamic ->
            // Closing the chooser with no pick rejects too, and changes nothing.
            bluetooth.getAvailability().then { available: Boolean ->
                if (!available || error.name != "NotFoundError") {
                    line = NO_BLUETOOTH
                    onChange()
                }
            }
        })
    }

    /** Follows the scoreboard chosen, with a history entry for Back to take. */
    fun follow() {
        val number = number ?: return
        window.history.pushState(json("following" to number), "")
        following = Following(number)
        join(again = false)
    }

    /** Connects again to the device chosen, and follows it if it is the scoreboard of the number, with Spectators on. */
    fun joinAgain() {
        val following = following ?: return
        this.following = following.copy(away = lookingText(following.number), canJoinAgain = false)
        join(again = true)
    }

    /** Whether Leave has gone back and its popstate has not yet come: a second tap would go back past the scoreboard. */
    private var leaving = false

    /** Leaves the scoreboard: the history entry goes, and the popstate it gives calls [leave]. */
    fun goBack() {
        if (leaving) return
        leaving = true
        window.history.back()
    }

    /**
     * The page hidden: as the Android spectator leaving the foreground, the link drops. Not following, the link of the step
     * before Follow drops too, as it does when the settings close: it would hold one of the referee's few connections.
     */
    fun pageHidden() {
        val following = following ?: return release()
        drop()
        this.following = following.copy(away = DISCONNECTED, canJoinAgain = true)
        onChange()
    }

    /** Drops the link of the step before Follow, which Follow makes again. The line and Follow stay. */
    fun release() {
        if (following == null) drop()
    }

    /** Forgets a scoreboard picked and not followed, with its link, line and Follow: the page judges one instead. */
    fun forget() {
        if (following == null && device != null) leave()
    }

    /** The camera or the microphone refused before Film: the scoreboard picked is forgotten with its link, and [why] shows. */
    fun refuse(why: String) {
        leave()
        line = why
        onChange()
    }

    /** Back to this browser's own bout: the link drops and no scoreboard is remembered. */
    private fun leave() {
        leaving = false
        drop()
        device = null
        line = null
        number = null
        following = null
        onChange()
    }

    private fun drop() {
        attempt++
        linked = false
        if (hasLink) device?.gatt?.disconnect()
        hasLink = false
    }

    /** A link up and following dropped: the scoreboard let this browser go, Spectators went off or the referee left the foreground. */
    private fun dropped(device: dynamic) {
        if (device != this.device || !linked) return
        val following = following ?: return
        linked = false
        attempt++
        this.following = following.copy(away = DISCONNECTED, canJoinAgain = true)
        onChange()
    }

    /**
     * Connects to the device chosen, checks it is the scoreboard followed with Spectators on, writes the link version to
     * [LINK_SPECTATOR] and subscribes to the bout. Join again ([again]) tries again each second where the connection fails,
     * and gives up after ten seconds, as the Android app's looks for ten seconds.
     */
    private fun join(again: Boolean) {
        val device = device ?: return
        val number = following?.number ?: return
        // The link of the step before Follow is used where it is up: gatt.connect() answers at once while connected.
        if (!hasLink) onLink()
        hasLink = true
        val tried = ++attempt
        linked = false
        onChange()
        fun away(why: String, canJoinAgain: Boolean = true) {
            if (tried != attempt) return
            drop()
            following = following?.copy(away = why, canJoinAgain = canJoinAgain)
            onChange()
        }
        val failed = if (again) notFoundText(number) else DISCONNECTED
        window.setTimeout({ if (!linked) away(failed) }, 10_000)
        fun connect() {
            val retry = { _: dynamic -> if (again) window.setTimeout({ if (tried == attempt && !linked) connect() }, 1_000) else away(failed) }
            readRoles(device).then({ roles: Advertised? ->
                when {
                    tried != attempt -> null
                    roles == null -> away(DIFFERENT_RELEASE_TEXT, canJoinAgain = false)
                    roles.number != number || !roles.spectatorsOn -> away(notFoundText(number))
                    else -> subscribe(device, tried).catch(retry)
                }
            }, retry)
        }
        connect()
    }

    private fun subscribe(device: dynamic, tried: Int): dynamic = device.gatt.getPrimaryService(LINK_SERVICE).then { service: dynamic ->
        service.getCharacteristic(LINK_SPECTATOR).then { spectator: dynamic ->
            spectator.writeValue("$JUDGE_LINK_VERSION".encodeToByteArray())
        }.then { service.getCharacteristic(LINK_BOUT) }
    }.then { bout: dynamic ->
        // A v1.9 scoreboard has neither the "On deck" line's characteristic nor the tournament's, and the read fails.
        fun read(characteristic: String, came: (ByteArray?) -> Unit) {
            device.gatt.getPrimaryService(LINK_SERVICE).then { service: dynamic -> service.getCharacteristic(characteristic) }.then { found: dynamic -> found.readValue() }
                .then({ read: dynamic -> if (tried == attempt) came(bytesOf(read)) }, { if (tried == attempt) came(null) })
        }
        val reads = BoutReads(webBluetooth = true, startRead = {
            bout.readValue().then({ read: dynamic -> if (tried == attempt) this.reads?.read(bytesOf(read)) }, { if (tried == attempt) this.reads?.read(null) })
            true
        }, startOnDeckRead = {
            read(LINK_ON_DECK) { this.reads?.onDeckRead(it) }
            true
        }, takeOnDeck = {
            following = following?.copy(onDeck = it)
            onChange()
        }, startTournamentRead = { characteristic ->
            // A filming page shows no tournament.
            if (!filming) read(characteristic) { this.reads?.tournamentRead(it) }
            !filming
        }, takeTournament = {
            following = following?.copy(tournament = it)
            onChange()
        }) { if (tried == attempt) received(it) }
        if (tried == attempt) this.reads = reads
        bout.addEventListener("characteristicvaluechanged", { event: dynamic -> if (tried == attempt) reads.notified(bytesOf(event.target.value)) })
        bout.startNotifications()
    }.then {
        if (tried == attempt) {
            linked = true
            reads?.subscribed()
        }
    }

    /** The requests of the link of the current [attempt], one at a time (ADR 0043). */
    private var reads: BoutReads? = null

    /** What the scoreboard sent on the bout characteristic, notified or read. One this release cannot read leaves the last showing. */
    private fun received(value: ByteArray) {
        // An empty bout is the scoreboard letting this browser go: Spectators off.
        if (value.isEmpty()) return dropped(device)
        judgedBout(value.decodeToString())?.let(::show)
    }

    private fun show(bout: BoutState) {
        // Joined again: the last tournament can be old, and the bout shows until the scoreboard's has arrived whole.
        following = following?.let { it.copy(bout = bout, away = null, tournament = it.tournament.takeIf { _ -> it.away == null }) }
        onChange()
    }
}
