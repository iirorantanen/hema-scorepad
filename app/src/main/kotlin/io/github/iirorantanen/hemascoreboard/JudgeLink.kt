package io.github.iirorantanen.hemascoreboard

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.iirorantanen.hemascoreboard.bout.BoutState
import io.github.iirorantanen.hemascoreboard.bout.DIFFERENT_RELEASE_TEXT
import io.github.iirorantanen.hemascoreboard.bout.Fencer
import io.github.iirorantanen.hemascoreboard.bout.JUDGES_FULL_LINE
import io.github.iirorantanen.hemascoreboard.bout.JUDGES_FULL_TEXT
import io.github.iirorantanen.hemascoreboard.bout.JUDGE_LINK_VERSION
import io.github.iirorantanen.hemascoreboard.bout.JudgeList
import io.github.iirorantanen.hemascoreboard.bout.MAX_JUDGES
import io.github.iirorantanen.hemascoreboard.bout.RefereeAction
import io.github.iirorantanen.hemascoreboard.bout.Ruleset
import io.github.iirorantanen.hemascoreboard.bout.WaitingJudge
import io.github.iirorantanen.hemascoreboard.bout.advertisedBytes
import io.github.iirorantanen.hemascoreboard.bout.callText
import io.github.iirorantanen.hemascoreboard.bout.connected
import io.github.iirorantanen.hemascoreboard.bout.joinText
import io.github.iirorantanen.hemascoreboard.bout.judgeText
import io.github.iirorantanen.hemascoreboard.bout.judgedBout
import io.github.iirorantanen.hemascoreboard.bout.lookingText
import io.github.iirorantanen.hemascoreboard.bout.notFoundText
import io.github.iirorantanen.hemascoreboard.bout.readAdvertised
import io.github.iirorantanen.hemascoreboard.bout.readJoin
import io.github.iirorantanen.hemascoreboard.bout.refereeName
import io.github.iirorantanen.hemascoreboard.bout.waitingCode
import io.github.iirorantanen.hemascoreboard.bout.waitingText
import java.util.UUID
import kotlin.random.Random

/** What a scoreboard with Judges or Spectators on advertises, and a judge's or spectator's device scans for. Every release keeps it, so "Different release" can show. */
private val SERVICE = ParcelUuid.fromString("6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d46")

/** The bout as [judgeText] writes it, to an accepted judge and to a spectator: read, and notified at each change. A waiting judge is notified [waitingText] instead. */
private val BOUT = UUID.fromString("6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d47")

/** A judge's call as [callText] writes it: written by the judge's device. */
private val CALL = UUID.fromString("6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d48")

/** The identifier a judge's device writes before it subscribes to [BOUT], so the scoreboard knows a judge who joins again, with My name as [joinText] writes them. */
private val JUDGE = UUID.fromString("6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d49")

/** What a spectator's device writes, the link version, before it subscribes to [BOUT]: it then follows with no place and no call. */
private val SPECTATOR = UUID.fromString("6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d4a")

/** What the scoreboard advertises, as [advertisedBytes] writes it, for any device to read: a browser cannot read a scan response. */
private val ADVERTISED = UUID.fromString("6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d4b")

/** The descriptor a client writes to receive notifications, Bluetooth's own. */
private val NOTIFICATIONS = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

const val CANNOT_HOST = "This phone cannot host judges"
const val CANNOT_HOST_SPECTATORS = "This phone cannot host spectators"

/**
 * A scoreboard with Judges or Spectators on, as a judge's or spectator's device finds it nearby, with which of the two is
 * on. One of another release shows in both lists, as what it has on cannot be read.
 */
class NearbyScoreboard(val device: BluetoothDevice, val number: Int, val full: Boolean, val sameRelease: Boolean, val judges: Boolean, val spectators: Boolean)

/**
 * The scoreboard a judge's device follows: its [number], the identifier this device joins it with, held in memory only
 * until Leave, its bout once one arrived, the judge's own side arrangement, the line that shows in place of "Judging
 * scoreboard <number>" while the device does not follow it, the hits the judge entered for the exchange in progress,
 * whether the judge sent them as the call, the [code] the scoreboard gave while the judge waits for the referee, and
 * My name as it was on joining, which the settings, closed while joined, cannot change. The [refereeName] came with the
 * bout, held in memory only, until the link drops. A [spectating] device follows the bout in the referee's side arrangement,
 * and enters nothing. A [filming] one is a spectator's device under Film a bout (ADR 0038), whose Swap leaves the strip
 * [flipped] against the referee's side arrangement.
 */
data class Judging(
    val number: Int,
    val myName: String = "",
    val spectating: Boolean = false,
    val filming: Boolean = false,
    val flipped: Boolean = false,
    val id: String = UUID.randomUUID().toString(),
    val bout: BoutState? = null,
    val refereeName: String? = null,
    val sidesSwapped: Boolean? = null,
    val away: String? = null,
    val hits: Map<Fencer, Int> = emptyMap(),
    val sent: Boolean = false,
    val code: Int? = null,
) {
    val disconnected: Boolean get() = away != null

    /** The bout as the judge's display shows it, with the judge's hits, or null before the first arrived. */
    val shown: BoutState? get() = bout?.copy(sidesSwapped = sidesSwapped ?: bout.sidesSwapped, hits = hits)
}

/**
 * The Bluetooth LE link between a referee's scoreboard and up to [MAX_JUDGES] judges' devices (ADR 0011), and the
 * spectators' devices beside them (ADR 0036). Hosting: a GATT server whose one characteristic holds the bout and another
 * takes each judge's call, and advertising with the link version, the count of judges holding a place, the scoreboard's
 * number and which of Judges and Spectators is on, which a third characteristic also holds for a browser to read (ADR 0039). Judging and following: scanning, and a GATT client that follows the bout. Nothing is stored, and nothing reconnects by itself.
 * Every Bluetooth callback comes back to the main thread before it changes anything.
 */
// The screen asks for the permissions of each role before starting it, and a refusal starts none.
@SuppressLint("MissingPermission")
class JudgeLink(private val context: Context) {
    private val bluetooth = context.getSystemService(BluetoothManager::class.java)
    private val main = Handler(Looper.getMainLooper())

    /** The scoreboard's number while Judges or Spectators is on, or null: one number for both. */
    var number by mutableStateOf<Int?>(null)
        private set

    /** The number drawn the first time Judges or Spectators was switched on, in memory only: Join again finds the scoreboard after a switch goes off and on. */
    private var kept: Int? = null

    var judgesOn by mutableStateOf(false)
        private set

    var spectatorsOn by mutableStateOf(false)
        private set

    /** The spectators' devices connected. */
    var spectators by mutableStateOf(setOf<BluetoothDevice>())
        private set

    /** The devices that wrote [SPECTATOR] and have not yet subscribed, until their link drops. */
    private val watching = mutableSetOf<BluetoothDevice>()

    /** The judges holding a place on this scoreboard, connected or gone, and the judges asking to join it. */
    var judges by mutableStateOf(JudgeList<BluetoothDevice>())
        private set

    /** Takes the judges connected, by number, at each change, in order with [onCall]. */
    var onJudges: (Set<Int>) -> Unit = {}

    /** Takes the call a connected judge sent, by the judge's number, as text the bout module reads. */
    var onCall: (Int, String) -> Unit = { _, _ -> }

    private fun place(judges: JudgeList<BluetoothDevice>) {
        this.judges = judges
        onJudges(judges.places.connected)
    }

    private val connected get() = judges.places.values.mapNotNull { it.device }

    /** The identifier and the name each device wrote, until its link drops. */
    private val ids = mutableMapOf<BluetoothDevice, Pair<String, String?>>()

    /** Whether Judges or Spectators could not be switched on, as this phone cannot advertise over Bluetooth LE. */
    var cannotHost by mutableStateOf(false)
        private set

    /** The scoreboards found nearby while Judge a bout is open, by their address. */
    var nearby by mutableStateOf(mapOf<String, NearbyScoreboard>())
        private set

    /** The scoreboard this device judges, or null for its own bout. */
    var judging by mutableStateOf<Judging?>(null)
        private set

    private var server: BluetoothGattServer? = null
    private var characteristic: BluetoothGattCharacteristic? = null

    /** What [advertise] last advertised, which a read of [ADVERTISED] answers with. */
    private var advertised = ByteArray(0)

    /** The bout as a spectator's device is sent it, and as a judge's is, with the referee's My name. */
    private var text = ByteArray(0)
    private var textForJudges = ByteArray(0)

    private fun write(bout: BoutState) {
        text = bout.judgeText().encodeToByteArray()
        textForJudges = bout.judgeText(bout.nextSettings.myName).encodeToByteArray()
    }

    /** The ruleset chosen when the bout was last sent to the judges. */
    private var chosen: Ruleset? = null

    /** The bout as each judge's device last got it. */
    private val sent = mutableMapOf<BluetoothDevice, ByteArray>()

    /** The judges' devices with a notification on its way. */
    private val notifying = mutableSetOf<BluetoothDevice>()
    private var gatt: BluetoothGatt? = null

    /** Switches Judges on for [bout], under the scoreboard's kept number, drawn the first time. */
    fun host(bout: BoutState) {
        if (judgesOn || !start(bout)) return
        judgesOn = true
        advertise()
    }

    /** Switches Spectators on for [bout], under the scoreboard's kept number, drawn the first time. */
    fun hostSpectators(bout: BoutState) {
        if (spectatorsOn || !start(bout)) return
        spectatorsOn = true
        advertise()
    }

    /** Opens the server for [bout] under the kept number, drawn the first time, unless Judges or Spectators already holds one. False where this phone cannot advertise. */
    private fun start(bout: BoutState): Boolean {
        if (number != null) return true
        val adapter = bluetooth?.adapter
        if (adapter?.bluetoothLeAdvertiser == null || !adapter.isMultipleAdvertisementSupported) {
            cannotHost = true
            return false
        }
        cannotHost = false
        chosen = bout.nextSettings.inEffect.ruleset
        write(bout)
        number = kept ?: Random.nextInt(1000, 10000).also { kept = it }
        open()
        return true
    }

    /** Opens the server a judge or spectator connects to. */
    private fun open() {
        val bluetooth = bluetooth ?: return
        val boutCharacteristic = BluetoothGattCharacteristic(
            BOUT,
            BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ,
        ).apply { addDescriptor(BluetoothGattDescriptor(NOTIFICATIONS, BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE)) }
        characteristic = boutCharacteristic
        val call = BluetoothGattCharacteristic(CALL, BluetoothGattCharacteristic.PROPERTY_WRITE, BluetoothGattCharacteristic.PERMISSION_WRITE)
        val judge = BluetoothGattCharacteristic(JUDGE, BluetoothGattCharacteristic.PROPERTY_WRITE, BluetoothGattCharacteristic.PERMISSION_WRITE)
        val spectator = BluetoothGattCharacteristic(SPECTATOR, BluetoothGattCharacteristic.PROPERTY_WRITE, BluetoothGattCharacteristic.PERMISSION_WRITE)
        val advertised = BluetoothGattCharacteristic(ADVERTISED, BluetoothGattCharacteristic.PROPERTY_READ, BluetoothGattCharacteristic.PERMISSION_READ)
        server = bluetooth.openGattServer(context, serverCallback)?.apply {
            addService(
                BluetoothGattService(SERVICE.uuid, BluetoothGattService.SERVICE_TYPE_PRIMARY).apply {
                    addCharacteristic(boutCharacteristic)
                    addCharacteristic(call)
                    addCharacteristic(judge)
                    addCharacteristic(spectator)
                    addCharacteristic(advertised)
                },
            )
        }
    }

    /** Switches Judges off, disconnects the judges and clears every judge, gone or not. Spectators stays as it is. */
    fun stopHosting() {
        if (!judgesOn) return
        judgesOn = false
        if (!spectatorsOn) return stopServer()
        (connected + judges.waiting.map { it.device }).forEach { letGo(it) }
        place(JudgeList())
        advertise()
    }

    /** Switches Spectators off and disconnects every spectator. Judges stays as it is. */
    fun stopSpectators() {
        if (!spectatorsOn) return
        spectatorsOn = false
        if (!judgesOn) return stopServer()
        spectators.forEach { letGo(it) }
        spectators = emptySet()
        advertise()
    }

    /** Switches Judges and Spectators off, closes the server and clears every judge, gone or not. */
    private fun stopServer() {
        if (number == null) return
        close()
        place(JudgeList())
        judgesOn = false
        spectatorsOn = false
        number = null
    }

    /**
     * Stops advertising and disconnects every judge, who shows as gone, holding their number and place, and every
     * spectator. A waiting judge is let go.
     */
    private fun close() {
        bluetooth?.adapter?.bluetoothLeAdvertiser?.stopAdvertising(advertising)
        val closing = server
        (connected + judges.waiting.map { it.device } + spectators).forEach { letGo(it) }
        main.postDelayed({ closing?.close() }, 500)
        server = null
        ids.clear()
        watching.clear()
        spectators = emptySet()
        place(JudgeList(judges.places.mapValues { it.value.copy(device = null) }))
    }

    /**
     * Drops the link of [device]. Cancelling it leaves the link up until it times out: an empty bout, or [why], tells the
     * judge's device at once, and the link is cancelled once that had time to go.
     */
    @Suppress("DEPRECATION") // notifyCharacteristicChanged with the value needs API 33, and judges start at 26.
    private fun letGo(device: BluetoothDevice, why: String = "") {
        val server = server ?: return
        characteristic?.let {
            it.value = why.encodeToByteArray()
            server.notifyCharacteristicChanged(device, it, false)
        }
        main.postDelayed({ server.cancelConnection(device) }, 500)
        sent -= device
        notifying -= device
    }

    /** Frees the place of the judge of [number], and drops their link if they are connected. Nothing in the bout changes. */
    fun remove(number: Int) {
        judges.places[number]?.device?.let { letGo(it) }
        place(judges.remove(number))
        advertise()
    }

    // Accept and Refuse take the waiting judge the referee saw, not the code alone: a code freed can go to another phone.

    /** Gives [judge], while still waiting, the lowest free number and sends them the bout. With every number then held, every other waiting judge is let go as full. */
    fun accept(judge: WaitingJudge<BluetoothDevice>) {
        if (judge !in judges.waiting) return
        val accepted = judges.accept(judge.code)
        (judges.waiting - judge - accepted.waiting.toSet()).forEach { letGo(it.device, JUDGES_FULL_TEXT) }
        place(accepted)
        advertise()
        sendBout(judge.device)
    }

    /** Lets [judge], while still waiting, go, holding no place. Nothing in the bout changes. */
    fun refuse(judge: WaitingJudge<BluetoothDevice>) {
        if (judge !in judges.waiting) return
        letGo(judge.device)
        place(judges.refuse(judge.code))
    }

    /** Sends the referee's [bout] to the judges and spectators when what they see of it changed. */
    fun publish(bout: BoutState) {
        if (number == null) return
        // Choosing another ruleset ends every request to join: the judge's device shows "Disconnected".
        val ruleset = bout.nextSettings.inEffect.ruleset
        if (ruleset != chosen && judges.waiting.isNotEmpty()) {
            judges.waiting.forEach { letGo(it.device) }
            place(judges.copy(waiting = emptyList()))
        }
        chosen = ruleset
        write(bout)
        (connected + spectators).forEach(::sendBout)
    }

    /**
     * Advertises the link version, the count of judges holding a place, gone ones included, the number, which a judge's or
     * spectator's device lists the scoreboard by, and which of Judges and Spectators is on. A read of [ADVERTISED] answers
     * the same from then on.
     */
    private fun advertise() {
        val number = number ?: return
        if (server == null) return
        advertised = advertisedBytes(judges.places.size, number, judgesOn, spectatorsOn)
        val advertiser = bluetooth?.adapter?.bluetoothLeAdvertiser ?: return
        advertiser.stopAdvertising(advertising)
        advertiser.startAdvertising(
            AdvertiseSettings.Builder().setConnectable(true).setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY).build(),
            AdvertiseData.Builder().addServiceUuid(SERVICE).build(),
            // In the scan response: with the service's 128-bit UUID the advertisement has no room left for it.
            AdvertiseData.Builder().addServiceData(SERVICE, advertised).build(),
            advertising,
        )
    }

    private val advertising = object : AdvertiseCallback() {
        override fun onStartFailure(errorCode: Int) {
            if (errorCode == ADVERTISE_FAILED_FEATURE_UNSUPPORTED) {
                main.post {
                    stopServer()
                    cannotHost = true
                }
            }
        }
    }

    // One notification at a time to each judge or spectator: the next goes once the last is sent, with the bout as it is then.
    @Suppress("DEPRECATION") // notifyCharacteristicChanged with the value needs API 33, and judges start at 26.
    private fun sendBout(device: BluetoothDevice) {
        val characteristic = characteristic ?: return
        val text = textFor(device) ?: return
        if (device in notifying || sent[device].contentEquals(text)) return
        characteristic.value = text
        if (server?.notifyCharacteristicChanged(device, characteristic, false) != true) return
        sent[device] = text
        notifying += device
    }

    /** The judge's number of [device], or null for a device that is no judge. */
    private fun numberOf(device: BluetoothDevice): Int? = judges.places.entries.firstOrNull { it.value.device == device }?.key

    /** The bout [device] is sent: with the referee's name for a judge holding a place, without for a spectator, or null for any other device. */
    private fun boutFor(device: BluetoothDevice): ByteArray? = when {
        numberOf(device) != null -> textForJudges
        device in spectators -> text
        else -> null
    }

    /** Whether [device] is sent the bout: a judge holding a place, or a spectator. */
    private fun follows(device: BluetoothDevice): Boolean = boutFor(device) != null

    /** What [device] is sent: the bout for a judge or spectator, the code for a waiting judge, and nothing for any other device. */
    private fun textFor(device: BluetoothDevice): ByteArray? =
        boutFor(device) ?: judges.waiting.firstOrNull { it.device == device }?.let { waitingText(it.code).encodeToByteArray() }

    private val serverCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                main.post {
                    ids -= device
                    watching -= device
                    sent -= device
                    notifying -= device
                    if (device in spectators) spectators -= device
                    val dropped = judges.drop(device)
                    if (dropped != judges) place(dropped)
                }
            }
        }

        override fun onCharacteristicReadRequest(device: BluetoothDevice, requestId: Int, offset: Int, characteristic: BluetoothGattCharacteristic) {
            // What the scoreboard advertises reads the same for every device. A device the referee has not accepted, and no
            // spectator, reads no bout.
            val value = if (characteristic.uuid == ADVERTISED) advertised else boutFor(device) ?: ByteArray(0)
            server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value.copyOfRange(offset.coerceAtMost(value.size), value.size))
        }

        // A device is the judge once it has written its identifier and subscribes to the bout, and the spectator once it has
        // written to SPECTATOR and subscribes, so a watch or headphones connected to the phone are neither.
        override fun onDescriptorWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            descriptor: BluetoothGattDescriptor,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?,
        ) {
            if (responseNeeded) server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, 0, null)
            main.post {
                // A request that reached the server closed on leaving the foreground joins nothing.
                if (server == null) return@post
                // A spectator holds no place, and needs no acceptance. One subscribing again, over a new link before the old
                // one is known to be gone, is sent the bout again.
                if (device in watching) {
                    watching -= device
                    if (spectatorsOn) {
                        spectators += device
                        sent -= device
                        notifying -= device
                        sendBout(device)
                    } else {
                        server?.cancelConnection(device)
                    }
                    return@post
                }
                if (follows(device)) return@post
                val joining = ids[device] ?: return@post
                // A scoreboard with Spectators on alone takes no judge.
                if (!judgesOn) {
                    server?.cancelConnection(device)
                    return@post
                }
                // Back in a place held with no acceptance, or else waiting for the referee. With every number held the
                // judge is let go, and finds the scoreboard full.
                val asked = judges.ask(joining.first, device, joining.second)
                if (asked == null) {
                    server?.cancelConnection(device)
                    return@post
                }
                place(asked)
                advertise()
                sendBout(device)
            }
        }

        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            characteristic: BluetoothGattCharacteristic,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?,
        ) {
            if (responseNeeded) server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, 0, null)
            val text = value?.decodeToString() ?: return
            main.post {
                when (characteristic.uuid) {
                    CALL -> numberOf(device)?.let { onCall(it, text) }
                    JUDGE -> if (server != null) ids[device] = readJoin(text)
                    SPECTATOR -> if (server != null) watching += device
                }
            }
        }

        override fun onNotificationSent(device: BluetoothDevice, status: Int) {
            main.post {
                notifying -= device
                // A bout that did not arrive goes again.
                if (status != BluetoothGatt.GATT_SUCCESS) sent -= device
                sendBout(device)
            }
        }
    }

    /** Looks for scoreboards with Judges or Spectators on, until [stopScan]. */
    fun scan() {
        nearby = emptyMap()
        bluetooth?.adapter?.bluetoothLeScanner?.startScan(
            listOf(ScanFilter.Builder().setServiceUuid(SERVICE).build()),
            ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
            scanning,
        )
    }

    fun stopScan() {
        // Android refuses the call with Bluetooth off, where no scan runs.
        if (bluetooth?.adapter?.isEnabled == true) bluetooth.adapter.bluetoothLeScanner?.stopScan(scanning)
    }

    private val scanning = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val data = readAdvertised(result.scanRecord?.getServiceData(SERVICE) ?: return) ?: return
            // The version comes first in every release; the rest is read as this release writes it.
            val sameRelease = data.version == JUDGE_LINK_VERSION
            // A scoreboard of another release shows in both lists, as Different release.
            val found = NearbyScoreboard(
                result.device,
                number = data.number,
                full = data.judges >= MAX_JUDGES,
                sameRelease = sameRelease,
                judges = !sameRelease || data.judgesOn,
                spectators = !sameRelease || data.spectatorsOn,
            )
            main.post {
                nearby = nearby + (result.device.address to found)
                val judging = judging
                if (!rejoining || judging == null || found.number != judging.number) return@post
                // Join again looks on while the scoreboard of that number has the role off.
                if (found.sameRelease && !(if (judging.spectating) found.spectators else found.judges)) return@post
                stopLooking()
                if (found.sameRelease) follow(found) else this@JudgeLink.judging = judging.copy(away = DIFFERENT_RELEASE_TEXT)
            }
        }
    }

    /** Joins [scoreboard] as its judge, sending [myName]. Switches Judges and Spectators off here, as one device either holds a bout or follows one. */
    fun join(scoreboard: NearbyScoreboard, myName: String) {
        stopScan()
        stopServer()
        judging = Judging(scoreboard.number, myName)
        follow(scoreboard)
    }

    /** Follows [scoreboard] as a spectator, or with [filming] as the phone that films it. Switches Judges and Spectators off here, as [join] does. */
    fun spectate(scoreboard: NearbyScoreboard, filming: Boolean = false) {
        stopScan()
        stopServer()
        judging = Judging(scoreboard.number, spectating = true, filming = filming)
        follow(scoreboard)
    }

    /** Whether Join again is looking for the scoreboard of the number judged. */
    private var rejoining = false

    /** Whether the scoreboard Join again found was full, so that a link it drops before the bout arrives held no place for this judge. */
    private var full = false

    private val notFound = Runnable {
        stopLooking()
        judging = judging?.let { it.copy(away = notFoundText(it.number)) }
    }

    private fun stopLooking() {
        rejoining = false
        main.removeCallbacks(notFound)
        stopScan()
    }

    /**
     * Looks for the scoreboard of the number judged, and joins it with the same identifier: the scoreboard gives the judge
     * their number back while it holds their place. Gives up after ten seconds.
     */
    fun joinAgain() {
        val judging = judging ?: return
        drop()
        this.judging = judging.copy(away = lookingText(judging.number), hits = emptyMap(), sent = false)
        full = false
        rejoining = true
        scan()
        main.postDelayed(notFound, 10_000)
    }

    /** Whether the scoreboard took this device's subscription, after which only the scoreboard letting it go drops the link before the bout arrives. */
    @Volatile private var subscribed = false

    private fun follow(scoreboard: NearbyScoreboard) {
        val judging = judging ?: return
        // Four judges leave room for spectators.
        full = scoreboard.full && !judging.spectating
        subscribed = false
        spectating = judging.spectating
        joining = if (judging.spectating) "$JUDGE_LINK_VERSION" else joinText(judging.id, judging.myName)
        gatt = scoreboard.device.connectGatt(context, false, client, BluetoothDevice.TRANSPORT_LE)
    }

    /** The identifier and My name of [judging] as [joinText] writes them, or for a spectator the link version, for the Bluetooth thread. */
    @Volatile private var joining = ""

    /** Whether this device follows as a spectator, for the Bluetooth thread. */
    @Volatile private var spectating = false

    /** Swaps the sides of the judge's display only, or of the filming phone's strip, which goes on following the referee's swaps. */
    fun swap() {
        judging = judging?.let { if (it.filming) it.copy(flipped = !it.flipped) else it.copy(sidesSwapped = !(it.sidesSwapped ?: it.bout?.sidesSwapped ?: false)) }
    }

    /** Enters, changes or clears the judge's hit for [fencer], as the referee's zones do, until the call is sent or the link drops. */
    fun enterHit(fencer: Fencer, hit: Int) {
        val judging = judging ?: return
        val bout = judging.shown ?: return
        if (!judging.sent && !judging.disconnected && bout.judgesCall) this.judging = judging.copy(hits = bout.handle(RefereeAction.EnterHit(fencer, hit)).state.hits)
    }

    /** Sends the judge's hits to the scoreboard as the call for the exchange in progress, once. */
    @Suppress("DEPRECATION") // writeCharacteristic with the value needs API 33, and judges start at 26.
    fun sendCall() {
        val judging = judging ?: return
        val bout = judging.shown ?: return
        val call = gatt?.getService(SERVICE.uuid)?.getCharacteristic(CALL) ?: return
        if (judging.sent || !bout.judgesCall || !bout.hitsCanBeEntered) return
        call.value = bout.callText().encodeToByteArray()
        if (gatt?.writeCharacteristic(call) == true) this.judging = judging.copy(sent = true)
    }

    /**
     * Drops the link and shows [why], or else "Disconnected", as a dropped link does, or "Full: four judges" when Join
     * again found the scoreboard full and it let the judge go after the subscription and before the bout arrived.
     */
    private fun drop(why: String? = null) {
        gatt?.close()
        gatt = null
        judging = judging?.let { it.copy(away = why ?: if (full && subscribed && it.disconnected) JUDGES_FULL_LINE else "Disconnected", code = null, refereeName = null) }
        full = false
    }

    /** Drops the link and returns to this device's own bout, forgetting the identifier. */
    fun leave() {
        stopLooking()
        drop()
        judging = null
    }

    /**
     * Leaving the foreground drops each link: Judges and Spectators stay on with their number, and the judges show as gone,
     * but the scoreboard is not advertised; a judge's or spectator's device shows "Disconnected".
     */
    fun leaveForeground() {
        stopLooking()
        if (server != null) close()
        if (judging != null) drop()
    }

    /**
     * Back in the foreground, a scoreboard with Judges or Spectators on is advertised again under the same number. With
     * Bluetooth switched off while away, both switch off instead, rather than show on with nobody able to join.
     */
    fun returnToForeground() {
        if (number == null || server != null) return
        open()
        if (server == null || bluetooth?.adapter?.isEnabled != true) stopServer() else advertise()
    }

    /** The app closing: Judges and Spectators switch off and every judge is cleared, and a judge's or spectator's device leaves the scoreboard. */
    fun end() {
        stopServer()
        leave()
    }

    private val client = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                // Room for the whole bout in one notification.
                gatt.requestMtu(517)
            } else {
                main.post { if (gatt == this@JudgeLink.gatt) drop() }
            }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            gatt.discoverServices()
        }

        // The identifier, or a spectator's write, first, then the subscription that makes this device a judge or a
        // spectator: one request at a time.
        @Suppress("DEPRECATION") // writeCharacteristic with the value needs API 33, and judges start at 26.
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            val role = gatt.getService(SERVICE.uuid)?.getCharacteristic(if (spectating) SPECTATOR else JUDGE) ?: return gatt.disconnect()
            role.value = joining.encodeToByteArray()
            if (!gatt.writeCharacteristic(role)) gatt.disconnect()
        }

        @Suppress("DEPRECATION") // writeDescriptor with the value needs API 33, and judges start at 26.
        override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            if (characteristic.uuid == JUDGE || characteristic.uuid == SPECTATOR) {
                val bout = gatt.getService(SERVICE.uuid)?.getCharacteristic(BOUT)
                val descriptor = bout?.getDescriptor(NOTIFICATIONS)
                if (status != BluetoothGatt.GATT_SUCCESS || descriptor == null) return gatt.disconnect()
                gatt.setCharacteristicNotification(bout, true)
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                gatt.writeDescriptor(descriptor)
                return
            }
            // A call the scoreboard did not get can be sent again.
            if (status != BluetoothGatt.GATT_SUCCESS) main.post { if (gatt == this@JudgeLink.gatt) judging = judging?.copy(sent = false) }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) subscribed = true
        }

        // The callback with the value needs API 33; Android calls this one too.
        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            val value = characteristic.value
            val text = value.decodeToString()
            // An empty bout is the scoreboard letting this device go: Judges or Spectators off, Remove or Refuse. A waiting judge let go
            // because every number is held finds the scoreboard full.
            if (value.isEmpty() || text == JUDGES_FULL_TEXT) {
                main.post { if (gatt == this@JudgeLink.gatt) drop(JUDGES_FULL_LINE.takeIf { value.isNotEmpty() }) }
                return
            }
            // Waiting for the referee: no bout shows until the referee accepts.
            waitingCode(text)?.let { code ->
                main.post {
                    if (gatt == this@JudgeLink.gatt) judging = judging?.copy(bout = null, refereeName = null, away = null, hits = emptyMap(), sent = false, code = code)
                }
                return
            }
            // A bout this release cannot read, cut short or of another version, leaves the last one showing.
            val bout = judgedBout(text) ?: return
            main.post {
                val judging = judging
                if (gatt != this@JudgeLink.gatt || judging == null) return@post
                // The side arrangement starts as the referee's, and the judge's own after that; a spectator's stays the
                // referee's. The judge's hits and call last until the referee ends the exchange.
                val sameExchange = bout.exchange == judging.bout?.exchange
                this@JudgeLink.judging = judging.copy(
                    bout = bout,
                    refereeName = refereeName(text),
                    away = null,
                    sidesSwapped = if (judging.spectating) null else judging.sidesSwapped ?: bout.sidesSwapped,
                    hits = if (sameExchange) judging.hits else emptyMap(),
                    sent = sameExchange && judging.sent,
                    code = null,
                )
            }
        }
    }
}
