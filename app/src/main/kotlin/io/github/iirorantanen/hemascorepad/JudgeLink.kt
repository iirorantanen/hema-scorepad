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
import io.github.iirorantanen.hemascorepad.bout.BoutReads
import io.github.iirorantanen.hemascorepad.bout.DIFFERENT_RELEASE_TEXT
import io.github.iirorantanen.hemascorepad.bout.Fencer
import io.github.iirorantanen.hemascorepad.bout.JUDGES_FULL_LINE
import io.github.iirorantanen.hemascorepad.bout.JUDGES_FULL_TEXT
import io.github.iirorantanen.hemascorepad.bout.JUDGE_LINK_VERSION
import io.github.iirorantanen.hemascorepad.bout.LINK_BOUT
import io.github.iirorantanen.hemascorepad.bout.LINK_CALL
import io.github.iirorantanen.hemascorepad.bout.LINK_JUDGE
import io.github.iirorantanen.hemascorepad.bout.LINK_ON_DECK
import io.github.iirorantanen.hemascorepad.bout.LINK_ROLES
import io.github.iirorantanen.hemascorepad.bout.LINK_SERVICE
import io.github.iirorantanen.hemascorepad.bout.LINK_SPECTATOR
import io.github.iirorantanen.hemascorepad.bout.MAX_JUDGES
import io.github.iirorantanen.hemascorepad.bout.RefereeAction
import io.github.iirorantanen.hemascorepad.bout.advertisedBytes
import io.github.iirorantanen.hemascorepad.bout.callText
import io.github.iirorantanen.hemascorepad.bout.joinText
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

/** What the scoreboard advertises, as [advertisedBytes] writes it, for any device to read: a browser cannot read a scan response. */
private val ADVERTISED = UUID.fromString(LINK_ROLES)

/** The descriptor a client writes to receive notifications, Bluetooth's own. */
private val NOTIFICATIONS = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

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
        val advertised = BluetoothGattCharacteristic(ADVERTISED, BluetoothGattCharacteristic.PROPERTY_READ, BluetoothGattCharacteristic.PERMISSION_READ)
        val onDeck = BluetoothGattCharacteristic(ON_DECK, BluetoothGattCharacteristic.PROPERTY_READ, BluetoothGattCharacteristic.PERMISSION_READ)
        server = bluetooth.openGattServer(context, serverCallback)?.apply {
            addService(
                BluetoothGattService(SERVICE.uuid, BluetoothGattService.SERVICE_TYPE_PRIMARY).apply {
                    addCharacteristic(boutCharacteristic)
                    addCharacteristic(call)
                    addCharacteristic(judge)
                    addCharacteristic(spectator)
                    addCharacteristic(advertised)
                    addCharacteristic(onDeck)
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
            if (responseNeeded) server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, 0, null)
            val text = value?.decodeToString() ?: return
            main.post { link?.wrote(device, characteristic.uuid.toString(), text) }
        }

        override fun onNotificationSent(device: BluetoothDevice, status: Int) {
            main.post { link?.notified(device, status == BluetoothGatt.GATT_SUCCESS) }
        }
    }
}

/**
 * The Bluetooth LE link between a referee's scoreboard and up to [MAX_JUDGES] judges' devices (ADR 0011), and the
 * spectators' devices beside them (ADR 0036). Hosting: the [ScoreboardLink] over a [BluetoothPeripheral]. Judging and
 * following: scanning, and a GATT client that follows the bout. Nothing is stored, and nothing reconnects by itself.
 * Every Bluetooth callback comes back to the main thread before it changes anything.
 */
// The screen asks for the permissions of each role before starting it, and a refusal starts none.
@SuppressLint("MissingPermission")
class JudgeLink private constructor(private val context: Context, private val hosting: ScoreboardLink<BluetoothDevice>) :
    Link<BluetoothDevice>,
    Hosting<BluetoothDevice> by hosting {
    constructor(context: Context) : this(context, ScoreboardLink(BluetoothPeripheral(context)))

    private val bluetooth = context.getSystemService(BluetoothManager::class.java)
    private val main = Handler(Looper.getMainLooper())

    /** The scoreboards found nearby while Judge a bout is open, by their address. */
    override var nearby by mutableStateOf(mapOf<String, NearbyScoreboard<BluetoothDevice>>())
        private set

    /** The scoreboard this device judges, or null for its own bout. */
    override var judging by mutableStateOf<Judging?>(null)
        private set

    private var gatt: BluetoothGatt? = null

    /** The requests of the link up or being made, one at a time, on the main thread. */
    private var reads: BoutReads? = null

    /** Looks for scoreboards with Judges or Spectators on, until [stopScan]. */
    override fun scan() {
        nearby = emptyMap()
        bluetooth?.adapter?.bluetoothLeScanner?.startScan(
            listOf(ScanFilter.Builder().setServiceUuid(SERVICE).build()),
            ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
            scanning,
        )
    }

    override fun stopScan() {
        // Android refuses the call with Bluetooth off, where no scan runs.
        if (bluetooth?.adapter?.isEnabled == true) bluetooth.adapter.bluetoothLeScanner?.stopScan(scanning)
    }

    private val scanning = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val record = result.scanRecord
            val found = nearbyScoreboard(result.device, record?.getServiceData(SERVICE), record?.deviceName) ?: return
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
    override fun join(scoreboard: NearbyScoreboard<BluetoothDevice>, myName: String) {
        stopScan()
        hosting.stop()
        judging = Judging(scoreboard.number, UUID.randomUUID().toString(), myName)
        follow(scoreboard)
    }

    /** Follows [scoreboard] as a spectator, or with [filming] as the phone that films it. Switches Judges and Spectators off here, as [join] does. */
    override fun spectate(scoreboard: NearbyScoreboard<BluetoothDevice>, filming: Boolean) {
        stopScan()
        hosting.stop()
        judging = Judging(scoreboard.number, UUID.randomUUID().toString(), spectating = true, filming = filming)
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
    override fun joinAgain() {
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

    private fun follow(scoreboard: NearbyScoreboard<BluetoothDevice>) {
        val judging = judging ?: return
        // Four judges leave room for spectators.
        full = scoreboard.full && !judging.spectating
        subscribed = false
        spectating = judging.spectating
        joining = if (judging.spectating) "$JUDGE_LINK_VERSION" else joinText(judging.id, judging.myName)
        val gatt = scoreboard.device.connectGatt(context, false, client, BluetoothDevice.TRANSPORT_LE)
        this.gatt = gatt
        fun startRead(characteristic: UUID) = gatt.getService(SERVICE.uuid)?.getCharacteristic(characteristic)?.let(gatt::readCharacteristic) == true
        reads = BoutReads(
            webBluetooth = false,
            startRead = { startRead(BOUT) },
            startOnDeckRead = { judging.spectating && startRead(ON_DECK) },
            takeOnDeck = { this.judging = this.judging?.copy(onDeck = it) },
            take = ::take,
        )
    }

    /** The identifier and My name of [judging] as [joinText] writes them, or for a spectator the link version, for the Bluetooth thread. */
    @Volatile private var joining = ""

    /** Whether this device follows as a spectator, for the Bluetooth thread. */
    @Volatile private var spectating = false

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
    @Suppress("DEPRECATION") // writeCharacteristic with the value needs API 33, and judges start at 26.
    override fun sendCall() {
        val judging = judging ?: return
        val bout = judging.shown ?: return
        val gatt = gatt ?: return
        val call = gatt.getService(SERVICE.uuid)?.getCharacteristic(CALL) ?: return
        if (judging.sent || !bout.judgesCall || !bout.hitsCanBeEntered) return
        this.judging = judging.copy(sent = true)
        reads?.call {
            call.value = bout.callText().encodeToByteArray()
            // A call that did not go can be sent again.
            gatt.writeCharacteristic(call).also { if (!it && gatt == this.gatt) this.judging = this.judging?.copy(sent = false) }
        }
    }

    /**
     * Drops the link and shows [why], or else "Disconnected", as a dropped link does, or "Full: four judges" when Join
     * again found the scoreboard full and it let the judge go after the subscription and before the bout arrived.
     */
    private fun drop(why: String? = null) {
        gatt?.close()
        gatt = null
        reads = null
        judging = judging?.let { it.copy(away = why ?: if (full && subscribed && it.disconnected) JUDGES_FULL_LINE else "Disconnected", code = null, refereeName = null) }
        full = false
    }

    /** Drops the link and returns to this device's own bout, forgetting the identifier. */
    override fun leave() {
        stopLooking()
        drop()
        judging = null
    }

    /**
     * Leaving the foreground drops each link: Judges and Spectators stay on with their number, and the judges show as gone,
     * but the scoreboard is not advertised; a judge's or spectator's device shows "Disconnected".
     */
    override fun leaveForeground() {
        stopLooking()
        hosting.leaveForeground()
        if (judging != null) drop()
    }

    override fun returnToForeground() = hosting.returnToForeground()

    /** The app closing: Judges and Spectators switch off and every judge is cleared, and a judge's or spectator's device leaves the scoreboard. */
    override fun end() {
        hosting.stop()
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
            main.post {
                if (gatt != this@JudgeLink.gatt) return@post
                // A call the scoreboard did not get can be sent again.
                if (status != BluetoothGatt.GATT_SUCCESS) judging = judging?.copy(sent = false)
                reads?.wrote()
            }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) return
            subscribed = true
            main.post { if (gatt == this@JudgeLink.gatt) reads?.subscribed() }
        }

        // The callbacks with the value need API 33; Android calls these too. The value is copied here, as the next
        // notification or read sets it again.
        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            val value = characteristic.value.copyOf()
            main.post { if (gatt == this@JudgeLink.gatt) reads?.notified(value) }
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicRead(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            @Suppress("DEPRECATION")
            val value = characteristic.value?.copyOf()?.takeIf { status == BluetoothGatt.GATT_SUCCESS }
            val onDeck = characteristic.uuid == ON_DECK
            main.post { if (gatt == this@JudgeLink.gatt) if (onDeck) reads?.onDeckRead(value) else reads?.read(value) }
        }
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
        )
    }
}
