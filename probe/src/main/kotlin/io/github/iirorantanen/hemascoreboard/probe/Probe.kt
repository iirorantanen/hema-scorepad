package io.github.iirorantanen.hemascoreboard.probe

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Instrumentation
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.os.Bundle
import android.os.ParcelUuid
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/** What the advertiser advertises and the scanner looks for, so neither finds another device's advertising. */
private val SERVICE = ParcelUuid.fromString("6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d01")
private const val TIMEOUT_SECONDS = 60L

/**
 * The Bluetooth LE check between two emulators (docs/agents/emulator.md). `am instrument -w -e role advertise` advertises
 * and waits for a connection; `-e role scan` finds the advertiser and connects to it. Each prints what happened, one line
 * per step, and ends with `connected` or with what it waited for. `-e role full` advertises a scoreboard four judges filled.
 */
// `scripts/emulator.sh ble` grants the permissions at install, so the calls check none.
@SuppressLint("MissingPermission")
class Probe : Instrumentation() {
    private var role: String? = null
    private val connected = CountDownLatch(1)
    private var server: BluetoothGattServer? = null
    private var gatt: BluetoothGatt? = null

    override fun onCreate(arguments: Bundle) {
        super.onCreate(arguments)
        role = arguments.getString("role")
        start()
    }

    override fun onStart() {
        val bluetooth = context.getSystemService(BluetoothManager::class.java)
        when (role) {
            "advertise" -> advertise(bluetooth)
            "scan" -> scan(bluetooth)
            "full" -> return full(bluetooth, named = false)
            "named" -> return full(bluetooth, named = true)
            else -> return end("the role is neither advertise, scan, full nor named", ok = false)
        }
        val ok = connected.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        gatt?.close()
        server?.close()
        end(if (ok) "connected" else "no connection in $TIMEOUT_SECONDS seconds", ok)
    }

    private fun advertise(bluetooth: BluetoothManager) {
        // The server is what a connection reaches, and what reports it on this side.
        server = bluetooth.openGattServer(
            context,
            object : BluetoothGattServerCallback() {
                // Ends when the scanner lets go, as closing the server at once could drop the link before the scanner sees it.
                override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) = when (newState) {
                    BluetoothProfile.STATE_CONNECTED -> report("connected from ${device.address}")
                    BluetoothProfile.STATE_DISCONNECTED -> connected.countDown()
                    else -> Unit
                }
            },
        )
        checkNotNull(bluetooth.adapter.bluetoothLeAdvertiser) { "Bluetooth is off" }.startAdvertising(
            AdvertiseSettings.Builder().setConnectable(true).build(),
            AdvertiseData.Builder().addServiceUuid(SERVICE).build(),
            object : AdvertiseCallback() {
                override fun onStartSuccess(settingsInEffect: AdvertiseSettings) = report("advertising")

                override fun onStartFailure(errorCode: Int) = report("advertising failed: error $errorCode")
            },
        )
    }

    /**
     * Advertises for [TIMEOUT_SECONDS] what the app's scoreboard 4444 with four judges advertises, so a judge's device in
     * Judge a bout lists it as full. Its fields are the app's JudgeLink's: link version 5, the count of judges, the number, and Judges on.
     * [named], it carries them in its local name "4444541" in place of service data, as the desktop app on macOS and Linux is to (ADR 0042), in the form `advertisedName` in the bout module writes.
     */
    private fun full(bluetooth: BluetoothManager, named: Boolean) {
        val link = ParcelUuid.fromString("6d1c9a0e-3b1f-4f5e-9a51-1e0b7c2f8d46")
        val advertiser = checkNotNull(bluetooth.adapter.bluetoothLeAdvertiser) { "Bluetooth is off" }
        val callback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings) = report("advertising scoreboard 4444 with 4 judges")

            override fun onStartFailure(errorCode: Int) = report("advertising failed: error $errorCode")
        }
        if (named) bluetooth.adapter.name = "4444541"
        advertiser.startAdvertising(
            AdvertiseSettings.Builder().setConnectable(true).build(),
            AdvertiseData.Builder().addServiceUuid(link).build(),
            if (named) {
                AdvertiseData.Builder().setIncludeDeviceName(true).build()
            } else {
                AdvertiseData.Builder().addServiceData(link, byteArrayOf(5, 4, (4444 shr 8).toByte(), 4444.toByte(), 1)).build()
            },
            callback,
        )
        Thread.sleep(TimeUnit.SECONDS.toMillis(TIMEOUT_SECONDS))
        advertiser.stopAdvertising(callback)
        end("advertised for $TIMEOUT_SECONDS seconds", ok = true)
    }

    private fun scan(bluetooth: BluetoothManager) {
        val scanner = checkNotNull(bluetooth.adapter.bluetoothLeScanner) { "Bluetooth is off" }
        val found = AtomicBoolean(false)
        scanner.startScan(
            listOf(ScanFilter.Builder().setServiceUuid(SERVICE).build()),
            ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
            object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    if (found.getAndSet(true)) return
                    scanner.stopScan(this)
                    report("found ${result.device.address}")
                    result.device.connectGatt(context, false, connection, BluetoothDevice.TRANSPORT_LE)
                }

                override fun onScanFailed(errorCode: Int) = report("scan failed: error $errorCode")
            },
        )
        report("scanning")
    }

    private val connection = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                this@Probe.gatt = gatt // before the count down, which onStart waits on to close it
                report("connected to ${gatt.device.address}")
                connected.countDown()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                report("disconnected: status $status")
            }
        }
    }

    private fun report(line: String) = sendStatus(0, Bundle().apply { putString(REPORT_KEY_STREAMRESULT, "$role: $line\n") })

    private fun end(line: String, ok: Boolean) = finish(
        if (ok) Activity.RESULT_OK else Activity.RESULT_CANCELED,
        Bundle().apply { putString(REPORT_KEY_STREAMRESULT, "$role: $line\n") },
    )
}
