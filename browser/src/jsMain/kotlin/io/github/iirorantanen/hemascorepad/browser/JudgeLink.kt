package io.github.iirorantanen.hemascorepad.browser

import io.github.iirorantanen.hemascorepad.bout.BoutReads
import io.github.iirorantanen.hemascorepad.bout.BoutState
import io.github.iirorantanen.hemascorepad.bout.DIFFERENT_RELEASE_TEXT
import io.github.iirorantanen.hemascorepad.bout.Fencer
import io.github.iirorantanen.hemascorepad.bout.JUDGES_FULL_LINE
import io.github.iirorantanen.hemascorepad.bout.JUDGES_FULL_TEXT
import io.github.iirorantanen.hemascorepad.bout.LINK_BOUT
import io.github.iirorantanen.hemascorepad.bout.LINK_CALL
import io.github.iirorantanen.hemascorepad.bout.LINK_JUDGE
import io.github.iirorantanen.hemascorepad.bout.LINK_ROLES
import io.github.iirorantanen.hemascorepad.bout.LINK_SERVICE
import io.github.iirorantanen.hemascorepad.bout.MAX_JUDGES
import io.github.iirorantanen.hemascorepad.bout.RefereeAction
import io.github.iirorantanen.hemascorepad.bout.callText
import io.github.iirorantanen.hemascorepad.bout.joinText
import io.github.iirorantanen.hemascorepad.bout.judgeProblem
import io.github.iirorantanen.hemascorepad.bout.judgedBout
import io.github.iirorantanen.hemascorepad.bout.lookingText
import io.github.iirorantanen.hemascorepad.bout.notFoundText
import io.github.iirorantanen.hemascorepad.bout.readAdvertised
import io.github.iirorantanen.hemascorepad.bout.refereeName
import io.github.iirorantanen.hemascorepad.bout.waitingCode
import kotlinx.browser.window
import org.khronos.webgl.DataView
import org.khronos.webgl.Int8Array
import org.w3c.dom.events.Event
import org.w3c.dom.events.EventTarget
import kotlin.js.Promise
import kotlin.js.json
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

// Web Bluetooth, as much of it as a judge's page uses. Chrome has it; Safari and Firefox do not.

external interface Bluetooth {
    fun getAvailability(): Promise<Boolean>

    fun requestDevice(options: dynamic): Promise<BluetoothDevice>
}

abstract external class BluetoothDevice : EventTarget {
    val gatt: BluetoothRemoteGATTServer
}

external interface BluetoothRemoteGATTServer {
    fun connect(): Promise<BluetoothRemoteGATTServer>

    fun disconnect()

    fun getPrimaryService(service: String): Promise<BluetoothRemoteGATTService>
}

external interface BluetoothRemoteGATTService {
    fun getCharacteristic(characteristic: String): Promise<BluetoothRemoteGATTCharacteristic>
}

abstract external class BluetoothRemoteGATTCharacteristic : EventTarget {
    val value: DataView?

    fun readValue(): Promise<DataView>

    fun writeValueWithResponse(value: ByteArray): Promise<Unit>

    fun startNotifications(): Promise<BluetoothRemoteGATTCharacteristic>
}

/** The browser's Web Bluetooth, or null in a browser without it: Judge a bout shows only with it. */
val webBluetooth: Bluetooth? get() = window.navigator.asDynamic().bluetooth.unsafeCast<Bluetooth?>()

// The scoreboard's service and characteristics, each described where the bout module names it.
private const val SERVICE = LINK_SERVICE
private const val BOUT = LINK_BOUT
private const val CALL = LINK_CALL
private const val JUDGE = LINK_JUDGE
private const val ADVERTISED = LINK_ROLES

const val NO_BLUETOOTH = "Bluetooth is off or missing"

internal val DataView.bytes: ByteArray get() = Int8Array(buffer, byteOffset, byteLength).unsafeCast<ByteArray>()

/** Calls [onDone] with what the promise gives, or [onFail] when it, or [onDone], fails. */
internal fun <T> Promise<T>.next(onFail: () -> Unit, onDone: (T) -> Unit) {
    then(onDone).catch { onFail() }
}

/** Opens the browser's chooser for a scoreboard, and gives [onPicked] the one picked. Closing it with no pick changes nothing. */
internal fun chooseScoreboard(onNoBluetooth: () -> Unit, onPicked: (BluetoothDevice) -> Unit) {
    val bluetooth = webBluetooth ?: return
    bluetooth.getAvailability().next(onNoBluetooth) { available ->
        if (!available) return@next onNoBluetooth()
        // The chooser closed with no pick rejects as cancelled; any other refusal is Chrome finding no Bluetooth to use.
        bluetooth.requestDevice(json("filters" to arrayOf(json("services" to arrayOf(SERVICE)))))
            .then(onPicked, { error -> if ("cancel" !in error.message.orEmpty()) onNoBluetooth() })
    }
}

/**
 * The scoreboard this page judges (ADR 0039): the [device] chosen in the browser's chooser, its [number] once read, the
 * identifier this page joins it with, held in memory only until Leave, the bout once one arrived, the judge's own side
 * arrangement, the line that shows in place of "Judging scoreboard <number>" while the page does not follow it, the hits
 * the judge entered for the exchange in progress, whether the judge sent them as the call, and the [code] the scoreboard
 * gave while the judge waits for the referee. The [refereeName] came with the bout, held in memory
 * only, until the link drops. Once the scoreboard [took] this judge, Join again shows while the page does not follow it.
 */
data class Judging(
    val device: BluetoothDevice,
    val id: String,
    val number: Int,
    val took: Boolean = false,
    val bout: BoutState? = null,
    val refereeName: String? = null,
    val sidesSwapped: Boolean? = null,
    val away: String? = null,
    val hits: Map<Fencer, Int> = emptyMap(),
    val sent: Boolean = false,
    val code: Int? = null,
) {
    /** The bout as the judge's display shows it, with the judge's hits, or null before the first arrived. */
    val shown: BoutState? get() = bout?.copy(sidesSwapped = sidesSwapped ?: bout.sidesSwapped, hits = hits)

    /** Whether the judge's zones and Confirm make a call: the bout arrived and takes hits, and the page follows it. */
    val calls: Boolean get() = bout != null && away == null && bout.judgesCall && bout.hitsCanBeEntered
}

/**
 * The Web Bluetooth link of a judge's page to a referee's scoreboard in the Android app (ADR 0039): the browser's chooser,
 * then a GATT client that reads what the scoreboard advertises, joins it with [myName] as it is at that join, follows the
 * bout and writes the judge's call. Nothing is stored, and nothing reconnects by itself. [onLink] comes before the link to a
 * scoreboard picked is made, and [onChange] follows each change of [judging] and [problem].
 */
class JudgeLink(private val myName: () -> String, private val onLink: () -> Unit = {}, private val onChange: () -> Unit) {
    /** The scoreboard this page judges, or null for its own bout. */
    var judging: Judging? = null
        private set

    /** The line under Judge a bout, or null for none. */
    var problem: String? = null
        private set

    // Each connection counts up, so the answers of one dropped or left come to nothing.
    private var attempt = 0

    /** Whether a link is up or being made, which a drop then ends. */
    private var linked = false

    /** Whether this page judges a scoreboard, or connects to one picked. */
    val busy: Boolean get() = judging != null || linked

    /** Whether Join again found the scoreboard with every number held, so that a link it drops before the bout arrives held no place for this judge. */
    private var full = false

    private var notFound = 0

    /** The requests of the link up, one at a time. */
    private var reads: BoutReads? = null

    /** The device of the link being made or up. */
    private var device: BluetoothDevice? = null

    /** The scoreboard's service once this judge joined it, which the call is written to, until the link drops. */
    private var service: BluetoothRemoteGATTService? = null

    private fun change(judging: Judging?) {
        this.judging = judging
        onChange()
    }

    /** Opens the browser's chooser for a scoreboard, and joins the one picked. Closing it with no pick changes nothing. */
    @OptIn(ExperimentalUuidApi::class)
    fun choose() = chooseScoreboard({
        problem = NO_BLUETOOTH
        onChange()
    }) { device ->
        onLink()
        linked = true
        problem = null
        onChange()
        // Only the device of the link being made or up: one left a moment ago can still report its drop.
        device.addEventListener("gattserverdisconnected", { if (device == this.device) dropped() })
        connect(device, Uuid.random().toString(), number = null)
    }

    /**
     * Connects to [device] and reads what it advertises. With [number] known this is Join again, which shows "Scoreboard
     * <number> not found" when the device answers with another number, or cannot be reached. A scoreboard that takes the
     * judge is joined with [id].
     */
    private fun connect(device: BluetoothDevice, id: String, number: Int?) {
        val attempt = ++attempt
        linked = true
        // A device picked while another was still connecting: the other's link would stay up.
        this.device?.takeIf { it != device }?.gatt?.disconnect()
        this.device = device
        val current = { attempt == this.attempt }
        val failed = { if (current()) dropped() }
        // Before the scoreboard said what it is, Join again has not found it.
        val unreached = { if (current()) if (number == null) dropped() else end(device, id, number, notFoundText(number)) }
        device.gatt.connect().next(unreached) { gatt ->
            gatt.getPrimaryService(SERVICE).next(unreached) { service ->
                service.getCharacteristic(ADVERTISED).then({ advertised ->
                    advertised.readValue().next(unreached) { view ->
                        if (!current()) return@next
                        window.clearTimeout(notFound)
                        val read = readAdvertised(view.bytes)
                        val problem = judgeProblem(view.bytes, rejoining = number != null)
                        when {
                            number != null && read != null && read.number != number -> end(device, id, number, notFoundText(number))
                            problem != null -> end(device, id, number ?: read?.number, problem)
                            else -> {
                                // Read, as judgeProblem finds no problem.
                                val scoreboard = checkNotNull(read)
                                // Joining again, the last bout shows until the scoreboard sends one.
                                change(judging?.copy(number = scoreboard.number, took = true, away = null) ?: Judging(device, id, scoreboard.number, took = true))
                                follow(service, id, current, failed, full = number != null && scoreboard.judges >= MAX_JUDGES)
                            }
                        }
                    }
                }, { error ->
                    // A release before the characteristic, whose scoreboard cannot say what it is. Any other error is the link.
                    if (error.asDynamic().name == "NotFoundError") {
                        if (current()) end(device, id, number, DIFFERENT_RELEASE_TEXT)
                    } else {
                        unreached()
                    }
                })
            }
        }
    }

    /**
     * Writes the identifier, with My name, then subscribes to the bout and reads it (ADR 0043). A scoreboard read as [full]
     * can let the judge go once subscribed.
     */
    private fun follow(service: BluetoothRemoteGATTService, id: String, current: () -> Boolean, failed: () -> Unit, full: Boolean) {
        service.getCharacteristic(JUDGE).next(failed) { judge ->
            judge.writeValueWithResponse(joinText(id, myName()).encodeToByteArray()).next(failed) {
                if (current()) this.service = service
                service.getCharacteristic(BOUT).next(failed) { bout ->
                    val reads = BoutReads(webBluetooth = true, startRead = {
                        bout.readValue().next({ if (current()) this.reads?.read(null) }) { view -> if (current()) this.reads?.read(view.bytes) }
                        true
                    }) { if (current()) received(it) }
                    if (current()) this.reads = reads
                    bout.addEventListener("characteristicvaluechanged", { event: Event ->
                        if (current()) reads.notified(event.target.unsafeCast<BluetoothRemoteGATTCharacteristic>().value?.bytes ?: ByteArray(0))
                    })
                    bout.startNotifications().next(failed) {
                        if (!current()) return@next
                        this.full = full
                        reads.subscribed()
                    }
                }
            }
        }
    }

    /**
     * What the scoreboard sent on the bout characteristic, notified or read: the bout, the code to wait under, or that it
     * let this judge go. One this release cannot read leaves the last showing.
     */
    private fun received(value: ByteArray) {
        val judging = judging ?: return
        val text = value.decodeToString()
        // An empty bout is the scoreboard letting this judge go: Judges off, Remove or Refuse. A waiting judge let go
        // because every number is held finds the scoreboard full.
        if (value.isEmpty() || text == JUDGES_FULL_TEXT) return drop(JUDGES_FULL_LINE.takeIf { value.isNotEmpty() })
        waitingCode(text)?.let { code ->
            full = false
            return change(judging.copy(bout = null, refereeName = null, away = null, hits = emptyMap(), sent = false, code = code))
        }
        val judged = judgedBout(text) ?: return
        full = false
        // The side arrangement starts as the referee's, and the judge's own after that. The judge's hits and call last
        // until the referee ends the exchange.
        val sameExchange = judged.exchange == judging.bout?.exchange
        change(
            judging.copy(
                bout = judged,
                refereeName = refereeName(text),
                away = null,
                sidesSwapped = judging.sidesSwapped ?: judged.sidesSwapped,
                hits = if (sameExchange) judging.hits else emptyMap(),
                sent = sameExchange && judging.sent,
                code = null,
            ),
        )
    }

    /**
     * Drops the link of a scoreboard that cannot take this judge, showing [why] with Leave, and with Join again once it
     * took them. A scoreboard of another release may not say its number, which then never shows.
     */
    private fun end(device: BluetoothDevice, id: String, number: Int?, why: String) {
        attempt++
        linked = false
        service = null
        reads = null
        window.clearTimeout(notFound)
        device.gatt.disconnect()
        change(judging?.copy(away = why, code = null, refereeName = null) ?: Judging(device, id, number ?: 0, away = why))
    }

    /** The link dropped, or never came up. */
    private fun dropped() {
        if (linked) drop()
    }

    /**
     * Drops the link and shows [why], or else "Disconnected", or "Full: four judges" when Join again found the scoreboard
     * full and it let the judge go before the bout arrived. Before the scoreboard said what it is, the line shows under
     * Judge a bout, and the page stays on its own bout.
     */
    private fun drop(why: String? = null) {
        attempt++
        linked = false
        service = null
        reads = null
        window.clearTimeout(notFound)
        device?.gatt?.disconnect()
        val judging = judging
        if (judging == null) {
            problem = "Disconnected"
            onChange()
        } else {
            change(judging.copy(away = why ?: if (full) JUDGES_FULL_LINE else "Disconnected", code = null, refereeName = null))
        }
        full = false
    }

    /** The page hidden: the link drops, and the display shows "Disconnected", as the Android judge's app leaving the foreground does. */
    fun hide() {
        if (linked) drop()
    }

    /** Reconnects to the scoreboard chosen with the same identifier, giving up after ten seconds. */
    fun joinAgain() {
        val judging = judging ?: return
        drop()
        change(judging.copy(away = lookingText(judging.number), hits = emptyMap(), sent = false, code = null, refereeName = null))
        connect(judging.device, judging.id, judging.number)
        notFound = window.setTimeout({ end(judging.device, judging.id, judging.number, notFoundText(judging.number)) }, 10_000)
    }

    /** Swaps the sides of the judge's display only. With no bout yet it does nothing: the display starts as the referee's. */
    fun swap() {
        val judging = judging ?: return
        val bout = judging.bout ?: return
        change(judging.copy(sidesSwapped = !(judging.sidesSwapped ?: bout.sidesSwapped)))
    }

    /** Enters, changes or clears the judge's hit for [fencer], as the referee's zones do, until the call is sent or the link drops. */
    fun enterHit(fencer: Fencer, hit: Int) {
        val judging = judging ?: return
        val bout = judging.shown ?: return
        if (judging.calls && !judging.sent) change(judging.copy(hits = bout.handle(RefereeAction.EnterHit(fencer, hit)).state.hits))
    }

    /**
     * Sends the judge's hits to the scoreboard as the call for the exchange in progress, once, after a read on its way. A
     * call whose write fails can be sent again.
     */
    fun sendCall() {
        val judging = judging ?: return
        val bout = judging.shown ?: return
        val service = service ?: return
        val reads = reads ?: return
        if (!judging.calls || judging.sent) return
        val attempt = attempt
        change(judging.copy(sent = true))
        val current = { attempt == this.attempt }
        // Only while the link and the exchange are those the call was for: a late failure leaves a later call sent.
        val failed: () -> Unit = {
            if (current()) reads.wrote()
            this.judging?.takeIf { current() && it.bout?.exchange == bout.exchange }?.let { change(it.copy(sent = false)) }
        }
        reads.call {
            service.getCharacteristic(CALL).next(failed) { call -> call.writeValueWithResponse(bout.callText().encodeToByteArray()).next(failed) { if (current()) reads.wrote() } }
            true
        }
    }

    /** Drops the link and returns to the page's own bout, forgetting the identifier and the scoreboard. */
    fun leave() {
        drop()
        change(null)
    }
}
