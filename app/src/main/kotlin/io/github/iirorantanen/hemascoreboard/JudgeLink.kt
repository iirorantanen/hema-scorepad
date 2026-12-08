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
import io.github.iirorantanen.hemascoreboard.bout.Fencer
import io.github.iirorantanen.hemascoreboard.bout.JUDGE_LINK_VERSION
import io.github.iirorantanen.hemascoreboard.bout.MAX_JUDGES
import io.github.iirorantanen.hemascoreboard.bout.RefereeAction
import io.github.iirorantanen.hemascoreboard.bout.callText
import io.github.iirorantanen.hemascoreboard.bout.join
import io.github.iirorantanen.hemascoreboard.bout.judgeText
import io.github.iirorantanen.hemascoreboard.bout.judgedBout
import io.github.iirorantanen.hemascoreboard.bout.leave
import java.util.UUID
import kotlin.random.Random

/** What a scoreboard with Judges on advertises, and a judge's device scans for. Every release keeps it, so "Different release" can show. */
private val SERVICE = ParcelUuid.fromString("6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d46")

/** The bout as [judgeText] writes it: read, and notified at each change. */
private val BOUT = UUID.fromString("6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d47")

/** A judge's call as [callText] writes it: written by the judge's device. */
private val CALL = UUID.fromString("6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d48")

/** The descriptor a client writes to receive notifications, Bluetooth's own. */
private val NOTIFICATIONS = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

const val CANNOT_HOST = "This phone cannot host judges"

/** A scoreboard with Judges on, as a judge's device finds it nearby. */
class NearbyScoreboard(val device: BluetoothDevice, val number: Int, val full: Boolean, val sameRelease: Boolean)

/**
 * The scoreboard a judge's device follows: its [number], its bout once one arrived, the judge's own side arrangement, the
 * hits the judge entered for the exchange in progress, and whether the judge sent them as the call.
 */
data class Judging(
    val number: Int,
    val bout: BoutState? = null,
    val sidesSwapped: Boolean? = null,
    val disconnected: Boolean = false,
    val hits: Map<Fencer, Int> = emptyMap(),
    val sent: Boolean = false,
) {
    /** The bout as the judge's display shows it, with the judge's hits, or null before the first arrived. */
    val shown: BoutState? get() = bout?.copy(sidesSwapped = sidesSwapped ?: bout.sidesSwapped, hits = hits)
}

/**
 * The Bluetooth LE link between a referee's scoreboard and up to [MAX_JUDGES] judges' devices (ADR 0011). Hosting: a GATT
 * server whose one characteristic holds the bout and another takes each judge's call, and advertising with the link
 * version, the count of judges connected and the scoreboard's number. Judging: scanning, and a GATT client that follows the bout. Nothing is stored, and nothing reconnects by itself.
 * Every Bluetooth callback comes back to the main thread before it changes anything.
 */
// The screen asks for the permissions of each role before starting it, and a refusal starts none.
@SuppressLint("MissingPermission")
class JudgeLink(private val context: Context) {
    private val bluetooth = context.getSystemService(BluetoothManager::class.java)
    private val main = Handler(Looper.getMainLooper())

    /** The scoreboard's number while Judges is on, or null. */
    var number by mutableStateOf<Int?>(null)
        private set

    /** The judges connected to this scoreboard, by number, in number order. */
    var connected by mutableStateOf(mapOf<Int, BluetoothDevice>())
        private set

    /** Takes the judges connected, by number, at each change, in order with [onCall]. */
    var onJudges: (Set<Int>) -> Unit = {}

    /** Takes the call a connected judge sent, by the judge's number, as text the bout module reads. */
    var onCall: (Int, String) -> Unit = { _, _ -> }

    private fun connect(judges: Map<Int, BluetoothDevice>) {
        connected = judges
        onJudges(judges.keys)
    }

    /** Why Judges could not be switched on, or null. */
    var hostProblem by mutableStateOf<String?>(null)
        private set

    /** The scoreboards found nearby while Judge a bout is open, by their address. */
    var nearby by mutableStateOf(mapOf<String, NearbyScoreboard>())
        private set

    /** The scoreboard this device judges, or null for its own bout. */
    var judging by mutableStateOf<Judging?>(null)
        private set

    private var server: BluetoothGattServer? = null
    private var characteristic: BluetoothGattCharacteristic? = null
    private var text = ByteArray(0)

    /** The bout as each judge's device last got it. */
    private val sent = mutableMapOf<BluetoothDevice, ByteArray>()

    /** The judges' devices with a notification on its way. */
    private val notifying = mutableSetOf<BluetoothDevice>()
    private var gatt: BluetoothGatt? = null

    /** Switches Judges on for [bout]: a new number, advertising, and the server a judge connects to. */
    fun host(bout: BoutState) {
        stopHosting()
        val adapter = bluetooth?.adapter
        if (adapter?.bluetoothLeAdvertiser == null || !adapter.isMultipleAdvertisementSupported) {
            hostProblem = CANNOT_HOST
            return
        }
        hostProblem = null
        text = bout.judgeText().encodeToByteArray()
        val boutCharacteristic = BluetoothGattCharacteristic(
            BOUT,
            BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ,
        ).apply { addDescriptor(BluetoothGattDescriptor(NOTIFICATIONS, BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE)) }
        characteristic = boutCharacteristic
        val call = BluetoothGattCharacteristic(CALL, BluetoothGattCharacteristic.PROPERTY_WRITE, BluetoothGattCharacteristic.PERMISSION_WRITE)
        server = bluetooth.openGattServer(context, serverCallback)?.apply {
            addService(
                BluetoothGattService(SERVICE.uuid, BluetoothGattService.SERVICE_TYPE_PRIMARY).apply {
                    addCharacteristic(boutCharacteristic)
                    addCharacteristic(call)
                },
            )
        }
        number = Random.nextInt(1000, 10000)
        advertise()
    }

    /** Switches Judges off, and disconnects the judges. */
    fun stopHosting() {
        if (number == null) return
        bluetooth?.adapter?.bluetoothLeAdvertiser?.stopAdvertising(advertising)
        // Closing the server leaves each judge's link up until it times out: an empty bout tells each judge at once, and
        // the server closes once it had time to go.
        val closing = server
        val devices = connected.values
        characteristic?.let { characteristic ->
            if (closing == null) return@let
            @Suppress("DEPRECATION")
            characteristic.value = ByteArray(0)
            @Suppress("DEPRECATION")
            devices.forEach { closing.notifyCharacteristicChanged(it, characteristic, false) }
        }
        main.postDelayed({
            devices.forEach { closing?.cancelConnection(it) }
            closing?.close()
        }, 500)
        server = null
        connect(emptyMap())
        sent.clear()
        notifying.clear()
        number = null
    }

    /** Sends the referee's [bout] to the judges when what a judge sees of it changed. */
    fun publish(bout: BoutState) {
        if (number == null) return
        text = bout.judgeText().encodeToByteArray()
        connected.values.forEach(::notifyJudge)
    }

    /** Advertises the link version, the count of judges connected, and the number, which a judge's device lists the scoreboard by. */
    private fun advertise() {
        val advertiser = bluetooth?.adapter?.bluetoothLeAdvertiser ?: return
        val number = number ?: return
        advertiser.stopAdvertising(advertising)
        advertiser.startAdvertising(
            AdvertiseSettings.Builder().setConnectable(true).setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY).build(),
            AdvertiseData.Builder().addServiceUuid(SERVICE).build(),
            // In the scan response: with the service's 128-bit UUID the advertisement has no room left for it.
            AdvertiseData.Builder().addServiceData(SERVICE, byteArrayOf(JUDGE_LINK_VERSION.toByte(), connected.size.toByte(), (number shr 8).toByte(), number.toByte())).build(),
            advertising,
        )
    }

    private val advertising = object : AdvertiseCallback() {
        override fun onStartFailure(errorCode: Int) {
            if (errorCode == ADVERTISE_FAILED_FEATURE_UNSUPPORTED) {
                main.post {
                    stopHosting()
                    hostProblem = CANNOT_HOST
                }
            }
        }
    }

    // One notification at a time to each judge: the next goes once the last is sent, with the bout as it is then.
    @Suppress("DEPRECATION") // notifyCharacteristicChanged with the value needs API 33, and judges start at 31.
    private fun notifyJudge(device: BluetoothDevice) {
        val characteristic = characteristic ?: return
        if (device in notifying || sent[device].contentEquals(text)) return
        characteristic.value = text
        if (server?.notifyCharacteristicChanged(device, characteristic, false) != true) return
        sent[device] = text
        notifying += device
    }

    /** The judge's number of [device], or null for a device that is no judge. */
    private fun numberOf(device: BluetoothDevice): Int? = connected.entries.firstOrNull { it.value == device }?.key

    private val serverCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                main.post {
                    if (numberOf(device) == null) return@post
                    connect(connected.leave(device))
                    sent -= device
                    notifying -= device
                    advertise()
                }
            }
        }

        override fun onCharacteristicReadRequest(device: BluetoothDevice, requestId: Int, offset: Int, characteristic: BluetoothGattCharacteristic) {
            val value = text
            server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value.copyOfRange(offset.coerceAtMost(value.size), value.size))
        }

        // A device is the judge once it subscribes to the bout, so a watch or headphones connected to the phone are no judge.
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
                if (numberOf(device) != null) return@post
                val judges = connected.join(device)
                // With every number taken the judge is let go, and finds the scoreboard full.
                if (judges == null) {
                    server?.cancelConnection(device)
                    return@post
                }
                connect(judges)
                advertise()
                notifyJudge(device)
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
            main.post { if (characteristic.uuid == CALL) numberOf(device)?.let { onCall(it, text) } }
        }

        override fun onNotificationSent(device: BluetoothDevice, status: Int) {
            main.post {
                notifying -= device
                // A bout that did not arrive goes again.
                if (status != BluetoothGatt.GATT_SUCCESS) sent -= device
                if (numberOf(device) != null) notifyJudge(device)
            }
        }
    }

    /** Looks for scoreboards with Judges on, until [stopScan]. */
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
            val data = result.scanRecord?.getServiceData(SERVICE)?.takeIf { it.size >= 4 } ?: return
            // The version comes first in every release; the rest is read as this release writes it.
            val found = NearbyScoreboard(
                result.device,
                number = (data[2].toInt() and 0xff shl 8) or (data[3].toInt() and 0xff),
                full = data[1] >= MAX_JUDGES,
                sameRelease = data[0].toInt() == JUDGE_LINK_VERSION,
            )
            main.post { nearby = nearby + (result.device.address to found) }
        }
    }

    /** Joins [scoreboard] as its judge. Switches Judges off here, as one device either holds a bout or follows one. */
    fun join(scoreboard: NearbyScoreboard) {
        stopScan()
        stopHosting()
        judging = Judging(scoreboard.number)
        gatt = scoreboard.device.connectGatt(context, false, client, BluetoothDevice.TRANSPORT_LE)
    }

    /** Swaps the sides of the judge's display only. */
    fun swap() {
        judging = judging?.let { it.copy(sidesSwapped = !(it.sidesSwapped ?: it.bout?.sidesSwapped ?: false)) }
    }

    /** Enters, changes or clears the judge's hit for [fencer], as the referee's zones do, until the call is sent or the link drops. */
    fun enterHit(fencer: Fencer, hit: Int) {
        val judging = judging ?: return
        val bout = judging.shown ?: return
        if (!judging.sent && !judging.disconnected && bout.judgesCall) this.judging = judging.copy(hits = bout.handle(RefereeAction.EnterHit(fencer, hit)).state.hits)
    }

    /** Sends the judge's hits to the scoreboard as the call for the exchange in progress, once. */
    @Suppress("DEPRECATION") // writeCharacteristic with the value needs API 33, and judges start at 31.
    fun sendCall() {
        val judging = judging ?: return
        val bout = judging.shown ?: return
        val call = gatt?.getService(SERVICE.uuid)?.getCharacteristic(CALL) ?: return
        if (judging.sent || !bout.judgesCall || !bout.hitsCanBeEntered) return
        call.value = bout.callText().encodeToByteArray()
        if (gatt?.writeCharacteristic(call) == true) this.judging = judging.copy(sent = true)
    }

    /** Drops the link and shows "Disconnected", as a dropped link does. */
    private fun drop() {
        gatt?.close()
        gatt = null
        judging = judging?.copy(disconnected = true)
    }

    /** Drops the link and returns to this device's own bout. */
    fun leave() {
        drop()
        judging = null
    }

    /** Leaving the foreground drops each link: Judges switches off, and a judge's device shows "Disconnected". */
    fun leaveForeground() {
        stopScan()
        stopHosting()
        if (judging != null) drop()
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

        @Suppress("DEPRECATION") // writeDescriptor with the value needs API 33, and judges start at 31.
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            val characteristic = gatt.getService(SERVICE.uuid)?.getCharacteristic(BOUT)
            val descriptor = characteristic?.getDescriptor(NOTIFICATIONS) ?: return gatt.disconnect()
            gatt.setCharacteristicNotification(characteristic, true)
            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            gatt.writeDescriptor(descriptor)
        }

        // A call the scoreboard did not get can be sent again.
        override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) main.post { if (gatt == this@JudgeLink.gatt) judging = judging?.copy(sent = false) }
        }

        // The callback with the value needs API 33; Android calls this one too.
        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            val value = characteristic.value
            // An empty bout is the scoreboard switching Judges off.
            if (value.isEmpty()) {
                main.post { if (gatt == this@JudgeLink.gatt) drop() }
                return
            }
            // A bout this release cannot read, cut short or of another version, leaves the last one showing.
            val bout = judgedBout(value.decodeToString()) ?: return
            main.post {
                val judging = judging
                if (gatt != this@JudgeLink.gatt || judging == null) return@post
                // The side arrangement starts as the referee's, and the judge's own after that. The judge's hits and call
                // last until the referee ends the exchange.
                val sameExchange = bout.exchange == judging.bout?.exchange
                this@JudgeLink.judging = judging.copy(
                    bout = bout,
                    sidesSwapped = judging.sidesSwapped ?: bout.sidesSwapped,
                    hits = if (sameExchange) judging.hits else emptyMap(),
                    sent = sameExchange && judging.sent,
                )
            }
        }
    }
}
