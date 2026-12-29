package io.github.iirorantanen.hemascorepad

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
import io.github.iirorantanen.hemascorepad.bout.ASK_TOURNAMENT_TEXT
import io.github.iirorantanen.hemascorepad.bout.BoutReads
import io.github.iirorantanen.hemascorepad.bout.DIFFERENT_RELEASE_TEXT
import io.github.iirorantanen.hemascorepad.bout.DISCONNECTED
import io.github.iirorantanen.hemascorepad.bout.Fencer
import io.github.iirorantanen.hemascorepad.bout.JUDGES_FULL_LINE
import io.github.iirorantanen.hemascorepad.bout.JUDGES_FULL_TEXT
import io.github.iirorantanen.hemascorepad.bout.JUDGE_LINK_VERSION
import io.github.iirorantanen.hemascorepad.bout.JoinedTournament
import io.github.iirorantanen.hemascorepad.bout.LEAVE_TEXT
import io.github.iirorantanen.hemascorepad.bout.LINK_BOUT
import io.github.iirorantanen.hemascorepad.bout.LINK_CALL
import io.github.iirorantanen.hemascorepad.bout.LINK_JUDGE
import io.github.iirorantanen.hemascorepad.bout.LINK_ON_DECK
import io.github.iirorantanen.hemascorepad.bout.LINK_READ_ONLY
import io.github.iirorantanen.hemascorepad.bout.LINK_SERVICE
import io.github.iirorantanen.hemascorepad.bout.LINK_SPECTATOR
import io.github.iirorantanen.hemascorepad.bout.LINK_TOURNAMENT
import io.github.iirorantanen.hemascorepad.bout.MAX_JUDGES
import io.github.iirorantanen.hemascorepad.bout.PoolReads
import io.github.iirorantanen.hemascorepad.bout.RefereeAction
import io.github.iirorantanen.hemascorepad.bout.Role
import io.github.iirorantanen.hemascorepad.bout.SharedPoolReading
import io.github.iirorantanen.hemascorepad.bout.callText
import io.github.iirorantanen.hemascorepad.bout.fromAnotherTournament
import io.github.iirorantanen.hemascorepad.bout.hasPoolText
import io.github.iirorantanen.hemascorepad.bout.joinText
import io.github.iirorantanen.hemascorepad.bout.joinTournamentText
import io.github.iirorantanen.hemascorepad.bout.judgedBout
import io.github.iirorantanen.hemascorepad.bout.lookingText
import io.github.iirorantanen.hemascorepad.bout.notFoundText
import io.github.iirorantanen.hemascorepad.bout.refereeName
import io.github.iirorantanen.hemascorepad.bout.waitingCode
import java.util.UUID

// The service and its characteristics, each described where the bout module names it.
private val SERVICE = ParcelUuid.fromString(LINK_SERVICE)
private val BOUT = UUID.fromString(LINK_BOUT)
private val CALL = UUID.fromString(LINK_CALL)
private val JUDGE = UUID.fromString(LINK_JUDGE)
private val SPECTATOR = UUID.fromString(LINK_SPECTATOR)
private val ON_DECK = UUID.fromString(LINK_ON_DECK)
private val TOURNAMENT = UUID.fromString(LINK_TOURNAMENT)

/** The descriptor a client writes to receive notifications, Bluetooth's own. */
private val NOTIFICATIONS = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

/** How often the list of scoreboards on a TV drops those gone. Android gives no results to a scan started sixth within 30 seconds. */
private const val FRESHEN_MILLIS = 15_000L

/**
 * The scoreboard's side of the link over Android's Bluetooth LE: a GATT server and an advertiser. Every callback comes
 * back to the main thread before it tells the [ScoreboardLink], but a read, answered at once.
 */
// The screen asks for the permissions of each role before starting it, and a refusal starts none.
@SuppressLint("MissingPermission")
private class BluetoothPeripheral(private val context: Context) : Peripheral<BluetoothDevice> {
    private val bluetooth = context.getSystemService(BluetoothManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var link: ScoreboardLink<BluetoothDevice>? = null
    private var server: BluetoothGattServer? = null
    private var characteristic: BluetoothGattCharacteristic? = null

    override val canAdvertise: Boolean
        get() {
            val adapter = bluetooth?.adapter
            return adapter?.bluetoothLeAdvertiser != null && adapter.isMultipleAdvertisementSupported
        }

    override val bluetoothOn: Boolean get() = bluetooth?.adapter?.isEnabled == true

    override val notifiesOneDevice = true

    /** Opens the server a judge or spectator connects to. */
    override fun open(link: ScoreboardLink<BluetoothDevice>): Boolean {
        this.link = link
        val bluetooth = bluetooth ?: return false
        val boutCharacteristic = BluetoothGattCharacteristic(
            BOUT,
            BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ,
        ).apply { addDescriptor(BluetoothGattDescriptor(NOTIFICATIONS, BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE)) }
        characteristic = boutCharacteristic
        val call = BluetoothGattCharacteristic(CALL, BluetoothGattCharacteristic.PROPERTY_WRITE, BluetoothGattCharacteristic.PERMISSION_WRITE)
        val judge = BluetoothGattCharacteristic(JUDGE, BluetoothGattCharacteristic.PROPERTY_WRITE, BluetoothGattCharacteristic.PERMISSION_WRITE)
        val spectator = BluetoothGattCharacteristic(SPECTATOR, BluetoothGattCharacteristic.PROPERTY_WRITE, BluetoothGattCharacteristic.PERMISSION_WRITE)
        val tournament = BluetoothGattCharacteristic(
            TOURNAMENT,
            BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_WRITE,
            BluetoothGattCharacteristic.PERMISSION_READ or BluetoothGattCharacteristic.PERMISSION_WRITE,
        )
        val readable = LINK_READ_ONLY.map {
            BluetoothGattCharacteristic(UUID.fromString(it), BluetoothGattCharacteristic.PROPERTY_READ, BluetoothGattCharacteristic.PERMISSION_READ)
        }
        server = bluetooth.openGattServer(context, serverCallback)?.apply {
            addService(
                BluetoothGattService(SERVICE.uuid, BluetoothGattService.SERVICE_TYPE_PRIMARY).apply {
                    addCharacteristic(boutCharacteristic)
                    addCharacteristic(call)
                    addCharacteristic(judge)
                    addCharacteristic(spectator)
                    addCharacteristic(tournament)
                    readable.forEach(::addCharacteristic)
                },
            )
        }
        return server != null
    }

    override fun close() {
        val closing = server
        main.postDelayed({ closing?.close() }, 500)
        server = null
    }

    // The service data, in the scan response: Android scoreboards advertise as v1.9 does, so a v1.9 phone lists them.
    override fun advertise(serviceData: ByteArray, localName: String) {
        val advertiser = bluetooth?.adapter?.bluetoothLeAdvertiser ?: return
        advertiser.stopAdvertising(advertising)
        advertiser.startAdvertising(
            AdvertiseSettings.Builder().setConnectable(true).setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY).build(),
            AdvertiseData.Builder().addServiceUuid(SERVICE).build(),
            // In the scan response: with the service's 128-bit UUID the advertisement has no room left for it.
            AdvertiseData.Builder().addServiceData(SERVICE, serviceData).build(),
            advertising,
        )
    }

    override fun stopAdvertising() {
        bluetooth?.adapter?.bluetoothLeAdvertiser?.stopAdvertising(advertising)
    }

    @Suppress("DEPRECATION") // notifyCharacteristicChanged with the value needs API 33, and judges start at 26.
    override fun notify(device: BluetoothDevice, value: ByteArray): Boolean {
        val characteristic = characteristic ?: return false
        characteristic.value = value
        return server?.notifyCharacteristicChanged(device, characteristic, false) == true
    }

    // Cancelling the link leaves it up until it times out: the value tells the judge's device at once, and the link is
    // cancelled once that had time to go.
    override fun letGo(device: BluetoothDevice, value: ByteArray) {
        val server = server ?: return
        notify(device, value)
        main.postDelayed({ server.cancelConnection(device) }, 500)
    }

    override fun drop(device: BluetoothDevice) {
        server?.cancelConnection(device)
    }

    // Not asked of a peripheral that notifies one device alone.
    override fun notifyAll(value: ByteArray) = Unit

    override fun later(millis: Long, action: () -> Unit) {
        main.postDelayed(action, millis)
    }

    private val advertising = object : AdvertiseCallback() {
        override fun onStartFailure(errorCode: Int) {
            if (errorCode == ADVERTISE_FAILED_FEATURE_UNSUPPORTED) main.post { link?.cannotAdvertise() }
        }
    }

    private val serverCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_DISCONNECTED) main.post { link?.dropped(device) }
        }

        override fun onCharacteristicReadRequest(device: BluetoothDevice, requestId: Int, offset: Int, characteristic: BluetoothGattCharacteristic) {
            val value = link?.read(device, characteristic.uuid.toString()) ?: ByteArray(0)
            server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value.copyOfRange(offset.coerceAtMost(value.size), value.size))
        }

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
            main.post { link?.subscribed(device) }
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
            val respond = { if (responseNeeded) server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, 0, null) }
            // Answered once it is taken: a joined scoreboard then reads the part of the pool it asked for.
            val answeredAfter = characteristic.uuid == TOURNAMENT
            if (!answeredAfter || value == null) respond()
            val text = value?.decodeToString() ?: return
            main.post {
                link?.wrote(device, characteristic.uuid.toString(), text)
                if (answeredAfter) respond()
            }
        }

        override fun onNotificationSent(device: BluetoothDevice, status: Int) {
            main.post { link?.notified(device, status == BluetoothGatt.GATT_SUCCESS) }
        }
    }
}

/**
 * A GATT client of a scoreboard's link: it connects, writes [first] to the characteristic of its [role], then subscribes to
 * the bout, one request at a time, and from then on starts what it is asked to. With a [question] it writes that before, and
 * reads the answer there, which says whether it [goesOn]. It tells of each answer on the main thread, until it is closed.
 */
@SuppressLint("MissingPermission")
@Suppress("DEPRECATION") // The calls and callbacks with the value need API 33, and judges start at 26; Android calls these too.
private abstract class Client(private val role: UUID, private val first: String, private val main: Handler, private val question: String? = null) : BluetoothGattCallback() {
    private var gatt: BluetoothGatt? = null
    private var closed = false

    /** Whether the [question] was written, and [first], on the Bluetooth thread. */
    private var asked = false
    private var introduced = false

    /** Whether the [answer] to the [question] lets this device join, on the Bluetooth thread. With false, [refused] follows. */
    open fun goesOn(answer: String) = true

    open fun refused() = Unit

    /** The link dropped, or was not made. */
    abstract fun dropped()

    abstract fun subscribed()

    abstract fun notified(value: ByteArray)

    /** The read of [characteristic] came back with [value], or null where it failed. */
    abstract fun read(characteristic: UUID, value: ByteArray?)

    abstract fun wrote(succeeded: Boolean)

    fun connect(context: Context, device: BluetoothDevice) {
        gatt = device.connectGatt(context, false, this, BluetoothDevice.TRANSPORT_LE)
    }

    fun close() {
        closed = true
        gatt?.close()
    }

    private fun BluetoothGatt.find(characteristic: UUID) = getService(SERVICE.uuid)?.getCharacteristic(characteristic)

    /** Whether the scoreboard has [characteristic]. */
    fun found(characteristic: UUID) = gatt?.find(characteristic) != null

    /** Starts a read of [characteristic]. False where it did not start. */
    fun startRead(characteristic: UUID): Boolean = gatt?.let { gatt -> gatt.find(characteristic)?.let(gatt::readCharacteristic) } == true

    /** Starts a write of [text] to [characteristic]. False where it did not start. */
    fun startWrite(characteristic: UUID, text: String): Boolean = gatt?.write(characteristic, text) == true

    private fun BluetoothGatt.write(characteristic: UUID, text: String): Boolean {
        val written = find(characteristic) ?: return false
        written.value = text.encodeToByteArray()
        return writeCharacteristic(written)
    }

    private fun tell(what: () -> Unit) {
        main.post { if (!closed) what() }
    }

    override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
        if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
            // Room for the whole bout in one notification.
            gatt.requestMtu(517)
        } else {
            tell(::dropped)
        }
    }

    override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
        gatt.discoverServices()
    }

    override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
        if (!gatt.write(role, question ?: first)) gatt.disconnect()
    }

    override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
        if (introduced) return tell { wrote(status == BluetoothGatt.GATT_SUCCESS) }
        if (question != null && !asked) {
            asked = true
            if (status != BluetoothGatt.GATT_SUCCESS || !gatt.readCharacteristic(characteristic)) gatt.disconnect()
            return
        }
        introduced = true
        // The subscription makes this device a judge, a spectator or a joined scoreboard.
        val bout = gatt.find(BOUT)
        val descriptor = bout?.getDescriptor(NOTIFICATIONS)
        if (status != BluetoothGatt.GATT_SUCCESS || descriptor == null) return gatt.disconnect()
        gatt.setCharacteristicNotification(bout, true)
        descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        gatt.writeDescriptor(descriptor)
    }

    override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
        if (status == BluetoothGatt.GATT_SUCCESS) tell(::subscribed)
    }

    // The value is copied here, as the next notification or read sets it again.
    @Deprecated("Deprecated in Java")
    override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
        val value = characteristic.value.copyOf()
        tell { notified(value) }
    }

    @Deprecated("Deprecated in Java")
    override fun onCharacteristicRead(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
        val value = characteristic.value?.copyOf()?.takeIf { status == BluetoothGatt.GATT_SUCCESS }
        if (introduced) return tell { read(characteristic.uuid, value) }
        // The answer to the question.
        when {
            value == null -> gatt.disconnect()
            !goesOn(value.decodeToString()) -> tell(::refused)
            !gatt.write(role, first) -> gatt.disconnect()
        }
    }
}

/**
 * The Bluetooth LE link between a referee's scoreboard and up to [MAX_JUDGES] judges' devices (ADR 0011), the
 * spectators' devices beside them (ADR 0036), and the scoreboards that join its tournament (ADR 0050). Hosting: the
 * [ScoreboardLink] over a [BluetoothPeripheral]. Judging, following and joining a tournament: scanning, and a [Client] of
 * the scoreboard found. Nothing is stored, and only a scoreboard that joined a tournament connects again by itself (ADR 0052).
 * Every Bluetooth callback comes back to the main thread before it changes anything.
 */
// The screen asks for the permissions of each role before starting it, and a refusal starts none.
@SuppressLint("MissingPermission")
class JudgeLink private constructor(private val context: Context, private val onTv: Boolean, private val hosting: ScoreboardLink<BluetoothDevice>) :
    Link<BluetoothDevice>,
    Hosting<BluetoothDevice> by hosting {
    constructor(context: Context, onTv: Boolean) : this(context, onTv, ScoreboardLink(BluetoothPeripheral(context)))

    private val bluetooth = context.getSystemService(BluetoothManager::class.java)
    private val main = Handler(Looper.getMainLooper())

    /** The scoreboards found nearby while Judge a bout is open, by their address. */
    override var nearby by mutableStateOf(mapOf<String, NearbyScoreboard<BluetoothDevice>>())
        private set

    /** The scoreboard this device judges, or null for its own bout. */
    override var judging by mutableStateOf<Judging?>(null)
        private set

    /** The link to the scoreboard judged, up or being made. */
    private var follower: Follower? = null

    /** Looks for scoreboards with Judges, Spectators or Scoreboards can join on, until [stopScan]. */
    override fun scan() {
        listing = true
        startScan()
        if (onTv) main.postDelayed(freshen, FRESHEN_MILLIS)
    }

    override fun stopScan() {
        listing = false
        main.removeCallbacks(freshen)
        if (looking == null) endScan()
    }

    /** The addresses found since the list was last freshened. */
    private val seen = mutableSetOf<String>()

    // On a TV the list is what the app opens on, so it can stay open for hours: a scoreboard that went away leaves it, as does
    // the old address of one that changed its address, and the scan outlasts Android's limit (see [rescan]).
    private val freshen = object : Runnable {
        override fun run() {
            nearby = nearby.filterKeys(seen::contains)
            seen.clear()
            scanAgain()
            main.postDelayed(this, FRESHEN_MILLIS)
        }
    }

    /** Whether a list of scoreboards is open. It and what [look] looks for share one scan, which goes on while either looks. */
    private var listing = false

    private fun startScan() {
        nearby = emptyMap()
        scanAgain()
    }

    private fun scanAgain() {
        endScan()
        bluetooth?.adapter?.bluetoothLeScanner?.startScan(
            listOf(ScanFilter.Builder().setServiceUuid(SERVICE).build()),
            ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
            scanning,
        )
    }

    private fun endScan() {
        // Android refuses the call with Bluetooth off, where no scan runs.
        if (bluetooth?.adapter?.isEnabled == true) bluetooth.adapter.bluetoothLeScanner?.stopScan(scanning)
    }

    private val scanning = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val record = result.scanRecord
            val found = nearbyScoreboard(result.device, record?.getServiceData(SERVICE), record?.deviceName) ?: return
            main.post {
                nearby = nearby + (result.device.address to found)
                seen += result.device.address
                val looking = looking
                // Join again looks on while the scoreboard of that number has the switch off.
                if (looking == null || found.number != looking.number || found.sameRelease && !looking.on(found)) return@post
                stopLooking()
                if (found.sameRelease) looking.follow(found) else looking.away(DIFFERENT_RELEASE_TEXT)
            }
        }
    }

    /**
     * Joins [scoreboard] as its judge, sending [myName]. Switches Judges, Spectators and Scoreboards can join off here, as one
     * device either holds a bout or follows one, and drops the link of a tournament joined.
     */
    override fun join(scoreboard: NearbyScoreboard<BluetoothDevice>, myName: String) = judge(scoreboard, Judging(scoreboard.number, UUID.randomUUID().toString(), myName))

    /** Follows [scoreboard] as a spectator, or with [filming] as the phone that films it. Switches off and drops here what [join] does. */
    override fun spectate(scoreboard: NearbyScoreboard<BluetoothDevice>, filming: Boolean) =
        judge(scoreboard, Judging(scoreboard.number, UUID.randomUUID().toString(), spectating = true, filming = filming))

    private fun judge(scoreboard: NearbyScoreboard<BluetoothDevice>, judging: Judging) {
        stopScan()
        hosting.stop()
        dropTournament()
        this.judging = judging
        follow(scoreboard)
    }

    /** What Join again, or [seek], looks for: the scoreboard of [number] with a switch [on], then [follow]s it, or shows why it does not as [away]. */
    private class Looking(
        val number: Int,
        val on: (NearbyScoreboard<BluetoothDevice>) -> Boolean,
        val away: (String) -> Unit,
        val follow: (NearbyScoreboard<BluetoothDevice>) -> Unit,
    )

    private var looking: Looking? = null

    /** Whether the scoreboard Join again found was full, so that a link it drops before the bout arrives held no place for this judge. */
    private var full = false

    private val notFound = Runnable {
        val looked = looking
        stopLooking()
        looked?.let { it.away(notFoundText(it.number)) }
    }

    // Android stops giving a scan results after half an hour, gives none to one started sixth within 30 seconds, and has
    // none with Bluetooth off: a scan with no end starts again each minute, which outlasts all three.
    private val rescan = object : Runnable {
        override fun run() {
            scanAgain()
            main.postDelayed(this, 60_000)
        }
    }

    /** Looks for ten seconds, or with [noEnd] until found or [stopLooking]. */
    private fun look(looking: Looking, noEnd: Boolean = false) {
        this.looking = looking
        startScan()
        if (noEnd) main.postDelayed(rescan, 60_000) else main.postDelayed(notFound, 10_000)
    }

    private fun stopLooking() {
        looking = null
        main.removeCallbacks(notFound)
        main.removeCallbacks(rescan)
        if (!listing) endScan()
    }

    /**
     * Looks for the scoreboard of the number judged, and joins it with the same identifier: the scoreboard gives the judge
     * their number back while it holds their place. Gives up after ten seconds.
     */
    override fun joinAgain() {
        val judging = judging ?: return
        drop()
        this.judging = judging.copy(away = lookingText(judging.number), hits = emptyMap(), sent = false)
        full = false
        look(Looking(judging.number, on = { if (judging.spectating) it.spectators else it.judges }, away = { this.judging = this.judging?.copy(away = it) }, follow = ::follow))
    }

    private fun follow(scoreboard: NearbyScoreboard<BluetoothDevice>) {
        val judging = judging ?: return
        // Four judges leave room for spectators.
        full = scoreboard.full && !judging.spectating
        follower = Follower(judging).also { it.connect(context, scoreboard.device) }
    }

    /** Swaps the sides of the judge's display only, or of the filming phone's strip, which goes on following the referee's swaps. */
    override fun swap() {
        judging = judging?.let { if (it.filming) it.copy(flipped = !it.flipped) else it.copy(sidesSwapped = !(it.sidesSwapped ?: it.bout?.sidesSwapped ?: false)) }
    }

    /** Enters, changes or clears the judge's hit for [fencer], as the referee's zones do, until the call is sent or the link drops. */
    override fun enterHit(fencer: Fencer, hit: Int) {
        val judging = judging ?: return
        val bout = judging.shown ?: return
        if (!judging.sent && !judging.disconnected && bout.judgesCall) this.judging = judging.copy(hits = bout.handle(RefereeAction.EnterHit(fencer, hit)).state.hits)
    }

    /** Sends the judge's hits to the scoreboard as the call for the exchange in progress, once, after a read on its way. */
    override fun sendCall() {
        val judging = judging ?: return
        val bout = judging.shown ?: return
        val follower = follower?.takeIf { it.found(CALL) } ?: return
        if (judging.sent || !bout.judgesCall || !bout.hitsCanBeEntered) return
        this.judging = judging.copy(sent = true)
        follower.reads.call {
            // A call that did not go can be sent again.
            follower.startWrite(CALL, bout.callText()).also { if (!it && follower == this.follower) this.judging = this.judging?.copy(sent = false) }
        }
    }

    /**
     * Drops the link and shows [why], or else "Disconnected", as a dropped link does, or "Full: four judges" when Join
     * again found the scoreboard full and it let the judge go after the subscription and before the bout arrived.
     */
    private fun drop(why: String? = null) {
        val subscribed = follower?.subscribed == true
        follower?.close()
        follower = null
        judging = judging?.let { it.copy(away = why ?: if (full && subscribed && it.disconnected) JUDGES_FULL_LINE else DISCONNECTED, code = null, refereeName = null) }
        full = false
    }

    /** Drops the link and returns to this device's own bout, forgetting the identifier. A tournament joined is connected to again. */
    override fun leave() {
        stopLooking()
        drop()
        judging = null
        seek()
    }

    private var inForeground = true

    /**
     * Leaving the foreground drops each link, as [ScoreboardLink.leaveForeground] says for the scoreboard's side; a judge's or
     * spectator's device, and a scoreboard that joined a tournament, show "Disconnected".
     */
    override fun leaveForeground() {
        inForeground = false
        stopLooking()
        // Behind the TV's home screen or its screen saver the list looks for nothing.
        if (onTv && listing) {
            main.removeCallbacks(freshen)
            endScan()
        }
        hosting.leaveForeground()
        if (judging != null) drop()
        dropTournament()
    }

    /** Back in the foreground, the scoreboard hosts again as [ScoreboardLink.returnToForeground] says, and connects to a tournament joined again. */
    override fun returnToForeground() {
        inForeground = true
        if (onTv && listing) {
            main.removeCallbacks(freshen)
            freshen.run()
        }
        hosting.returnToForeground()
        seek()
    }

    /** The app closing: every switch goes off and every judge and joined scoreboard is cleared, a judge's or spectator's device leaves the scoreboard, and the link of a tournament joined drops. */
    override fun end() {
        inForeground = false
        hosting.stop()
        leave()
        dropTournament()
    }

    /** The link of this device as the [judging] judge's or spectator's: it first writes the identifier and My name as [joinText] writes them, or for a spectator the link version. */
    private inner class Follower(judging: Judging) : Client(if (judging.spectating) SPECTATOR else JUDGE, if (judging.spectating) "$JUDGE_LINK_VERSION" else joinText(judging.id, judging.myName), main) {
        val reads = BoutReads(
            webBluetooth = false,
            startRead = { startRead(BOUT) },
            startOnDeckRead = { judging.spectating && startRead(ON_DECK) },
            takeOnDeck = { this@JudgeLink.judging = this@JudgeLink.judging?.copy(onDeck = it) },
            // The strip shows no tournament.
            startTournamentRead = { judging.spectating && !judging.filming && startRead(UUID.fromString(it)) },
            takeTournament = { this@JudgeLink.judging = this@JudgeLink.judging?.copy(tournament = it) },
            take = ::take,
        )

        /** Whether the scoreboard took this device's subscription, after which only the scoreboard letting it go drops the link before the bout arrives. */
        var subscribed = false
            private set

        override fun dropped() = drop()

        override fun subscribed() {
            subscribed = true
            reads.subscribed()
        }

        override fun notified(value: ByteArray) = reads.notified(value)

        override fun read(characteristic: UUID, value: ByteArray?) = when (characteristic) {
            BOUT -> reads.read(value)
            ON_DECK -> reads.onDeckRead(value)
            else -> reads.tournamentRead(value)
        }

        override fun wrote(succeeded: Boolean) {
            // A call the scoreboard did not get can be sent again.
            if (!succeeded) this@JudgeLink.judging = this@JudgeLink.judging?.copy(sent = false)
            reads.wrote()
        }
    }

    // Joining a tournament (ADR 0050): a link of its own beside this device's own bout, whose Judges and Spectators stay as
    // they are.

    /** The tournament this device joined, or null. */
    override var joined by mutableStateOf<JoinedTournament?>(null)
        private set

    override var onPool: (String, Role) -> String? = { _, _ -> null }

    /** The pool this device has, as the host is told it, or null for none, and the whole of it as a shared pool. */
    private var pool: String? = null
    private var poolText: String? = null

    /** The pool that last arrived whole at the host of the tournament joined, or null for none. */
    private var sentText: String? = null

    /** My name as it was sent last, which [seek] sends again: a change goes with the next Join again. */
    private var sentName = ""

    /** The link to the scoreboard that hosts the tournament, up or being made. */
    private var joiner: Joiner? = null

    /** Asks to join the tournament [scoreboard] hosts as [role], sending [myName], and the pool open here where there is one. */
    override fun joinTournament(scoreboard: NearbyScoreboard<BluetoothDevice>, role: Role, myName: String) {
        stopScan()
        sentText = null
        val joining = JoinedTournament(scoreboard.number, UUID.randomUUID().toString(), role)
        joined = joining
        connect(joining, scoreboard, myName)
    }

    private fun connect(joining: JoinedTournament, scoreboard: NearbyScoreboard<BluetoothDevice>, myName: String, again: Boolean = false) {
        sentName = myName
        joiner = Joiner(joining, myName, again).also { it.connect(context, scoreboard.device) }
    }

    /**
     * Looks for the scoreboard that hosts the tournament joined, and joins it with the same identifier, and the role and
     * [myName] of now: with no acceptance while it holds this device's place. Gives up after ten seconds, and [seek] goes on.
     */
    override fun joinTournamentAgain(myName: String) {
        dropTournament()
        val joining = joined ?: return
        joined = joining.copy(away = lookingText(joining.number))
        val away = { why: String ->
            joined = joined?.copy(away = why)
            seek()
        }
        look(Looking(joining.number, on = { it.scoreboards }, away) { connect(joining, it, myName) })
    }

    /**
     * Connects to the tournament joined again by itself, for as long as it takes (ADR 0052): while the host holds this
     * device's place, as far as it told, the app is in the foreground, and this device judges, follows and films no bout.
     */
    private fun seek() {
        val joining = joined ?: return
        if (!joining.holding || !inForeground || judging != null || joiner != null || looking != null) return
        // Also after a Join again that found nothing: this goes on looking.
        joined = joining.copy(away = DISCONNECTED)
        // Of another release: Join again can still be tapped.
        val away = { why: String -> joined = joined?.copy(away = why, holding = false) }
        look(Looking(joining.number, on = { it.scoreboards }, away) { found -> joined?.let { connect(it, found, sentName, again = true) } }, noEnd = true)
    }

    private val seeking = Runnable(::seek)

    /** Drops the tournament's link, which was lost, and connects again: at once, or after a link that was never up with a pause, as Android gives a scan started too often no results. */
    private fun lostTournament() {
        val wasUp = joined?.accepted == true
        dropTournament()
        main.postDelayed(seeking, if (wasUp) 500 else 7_000)
    }

    /**
     * Takes what the host tells this device of its request and its pool. An empty text lets it go: Refuse, or the host left
     * the foreground, and then it holds the place of a scoreboard it accepted.
     */
    private fun told(text: String) {
        if (text.isEmpty()) return lostTournament()
        val told = joined?.told(text, hasPool = pool != null) ?: return
        joined = told
        told.away?.let(::dropTournament)
    }

    /**
     * Tells the host of the tournament joined which pool this device has, by its [key], or null for none, once that changes,
     * and sends it the [pool], the whole of it as a shared pool, at each change.
     * The [role] the pool is open under, null with none open, stays that of the next join and the next pool after End pool.
     */
    override fun holdPool(key: String?, pool: String?, role: Role?) {
        if (role != null) joined = joined?.copy(role = role)
        if (pool == poolText) return
        val changed = key != this.pool
        this.pool = key
        poolText = pool
        if (pool == null) sentText = null
        joined = joined?.poolChanged(sent = pool == sentText, another = changed)
        if (changed) joiner?.reads?.write(hasPoolText(key))
        joiner?.reads?.send(pool)
    }

    /** Drops the tournament's link and shows [why], with the place not held: only Join again connects. */
    private fun dropForGood(why: String = DISCONNECTED) {
        joined = joined?.copy(holding = false)
        dropTournament(why)
    }

    /** Drops the tournament's link and shows [why]. The pool stays as it is. */
    private fun dropTournament(why: String = DISCONNECTED) {
        val joined = joined ?: return
        main.removeCallbacks(seeking)
        // Only one Join again looks at a time: a judge's comes after the tournament's link is dropped. A list of scoreboards open looks on.
        if (looking != null && judging == null) stopLooking()
        joiner?.close()
        joiner = null
        this.joined = joined.disconnected(why)
    }

    /** Leaves the tournament, telling the host, which frees the place, where the link is up. The pool stays on this device. */
    override fun leaveTournament() {
        val leaving = joiner
        joiner = null
        dropTournament()
        joined = null
        // Closed once the write had time to go.
        leaving?.reads?.write(LEAVE_TEXT)
        leaving?.let { main.postDelayed(it::close, 1_000) }
    }

    /**
     * This device's link to the host of the tournament it joins as [joining] says, [again] by itself or not. With a pool it
     * first asks which tournament that is, and sends no name, role or pool to another. One that is leaving goes on until it
     * is closed, and changes nothing here.
     */
    private inner class Joiner(joining: JoinedTournament, myName: String, again: Boolean, private val asPool: String? = pool) : Client(TOURNAMENT, joinTournamentText(joining.id, joining.role, asPool, myName, again), main, question = asPool?.let { ASK_TOURNAMENT_TEXT }) {
        val reads = PoolReads(
            startRead = { startRead(BOUT) },
            startPartRead = { startRead(TOURNAMENT) },
            startWrite = { startWrite(TOURNAMENT, it) },
            take = { if (this == joiner) told(it) },
            takePool = { text ->
                if (this == joiner) {
                    val role = joined?.role ?: joining.role
                    val key = onPool(text, role)
                    // A pool that does not open here, as one a later release wrote, has not arrived, nor would it the next time.
                    if (key == null) dropForGood()
                }
            },
            sent = {
                if (this == joiner) {
                    sentText = it
                    joined = joined?.copy(scoresSent = it == poolText)
                }
            },
            fail = ::dropped,
        ).also { it.send(poolText) }

        override fun goesOn(answer: String) = asPool == null || !fromAnotherTournament(asPool, answer)

        override fun refused() {
            if (this == joiner) dropForGood(SharedPoolReading.FromAnotherTournament.line)
        }

        override fun dropped() {
            if (this == joiner) lostTournament()
        }

        override fun subscribed() = reads.subscribed()

        override fun notified(value: ByteArray) = reads.notified(value)

        override fun read(characteristic: UUID, value: ByteArray?) = if (characteristic == TOURNAMENT) reads.partRead(value) else reads.read(value)

        override fun wrote(succeeded: Boolean) = reads.wrote(succeeded)
    }

    /** Takes what the scoreboard sent on the bout characteristic, notified or read. */
    private fun take(value: ByteArray) {
        val text = value.decodeToString()
        // An empty bout is the scoreboard letting this device go: Judges or Spectators off, Remove or Refuse. A waiting judge let go
        // because every number is held finds the scoreboard full.
        if (value.isEmpty() || text == JUDGES_FULL_TEXT) return drop(JUDGES_FULL_LINE.takeIf { value.isNotEmpty() })
        // Waiting for the referee: no bout shows until the referee accepts.
        waitingCode(text)?.let { code ->
            judging = judging?.copy(bout = null, refereeName = null, away = null, hits = emptyMap(), sent = false, code = code)
            return
        }
        // A bout this release cannot read, cut short or of another version, leaves the last one showing.
        val bout = judgedBout(text) ?: return
        val judging = judging ?: return
        // The side arrangement starts as the referee's, and the judge's own after that; a spectator's stays the referee's.
        // The judge's hits and call last until the referee ends the exchange.
        val sameExchange = bout.exchange == judging.bout?.exchange
        this.judging = judging.copy(
            bout = bout,
            refereeName = refereeName(text),
            away = null,
            sidesSwapped = if (judging.spectating) null else judging.sidesSwapped ?: bout.sidesSwapped,
            hits = if (sameExchange) judging.hits else emptyMap(),
            sent = sameExchange && judging.sent,
            code = null,
            // Joined again: the last tournament can be old, and the bout shows until the scoreboard's has arrived whole.
            tournament = judging.tournament.takeUnless { judging.disconnected },
        )
    }
}
