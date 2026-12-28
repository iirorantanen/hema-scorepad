@file:Suppress("ktlint:standard:function-naming", "FunctionName") // D-Bus names its methods in capitals.

package io.github.iirorantanen.hemascorepad.desktop

import io.github.iirorantanen.hemascorepad.Hosting
import io.github.iirorantanen.hemascorepad.JoinedTournament
import io.github.iirorantanen.hemascorepad.Judging
import io.github.iirorantanen.hemascorepad.Link
import io.github.iirorantanen.hemascorepad.NearbyScoreboard
import io.github.iirorantanen.hemascorepad.Peripheral
import io.github.iirorantanen.hemascorepad.ScoreboardLink
import io.github.iirorantanen.hemascorepad.bout.Fencer
import io.github.iirorantanen.hemascorepad.bout.LINK_BOUT
import io.github.iirorantanen.hemascorepad.bout.LINK_CALL
import io.github.iirorantanen.hemascorepad.bout.LINK_JUDGE
import io.github.iirorantanen.hemascorepad.bout.LINK_ON_DECK
import io.github.iirorantanen.hemascorepad.bout.LINK_ROLES
import io.github.iirorantanen.hemascorepad.bout.LINK_SERVICE
import io.github.iirorantanen.hemascorepad.bout.LINK_SPECTATOR
import io.github.iirorantanen.hemascorepad.bout.LINK_TOURNAMENT
import io.github.iirorantanen.hemascorepad.bout.Role
import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.errors.NotSupported
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.interfaces.ObjectManager
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.types.Variant
import javax.swing.SwingUtilities
import javax.swing.Timer

// BlueZ's D-Bus interfaces the scoreboard uses, as BlueZ's doc/org.bluez.*.rst describe them: those it calls on BlueZ, and
// those it exports for BlueZ to call.

private const val BLUEZ = "org.bluez"
private const val ADAPTER = "org.bluez.Adapter1"
private const val DEVICE = "org.bluez.Device1"
private const val GATT_MANAGER = "org.bluez.GattManager1"
private const val ADVERTISING_MANAGER = "org.bluez.LEAdvertisingManager1"
private const val SERVICE = "org.bluez.GattService1"
private const val CHARACTERISTIC = "org.bluez.GattCharacteristic1"
const val ADVERTISEMENT = "org.bluez.LEAdvertisement1"

@DBusInterfaceName(GATT_MANAGER)
@JvmSuppressWildcards
interface GattManager1 : DBusInterface {
    fun RegisterApplication(application: DBusPath, options: Map<String, Variant<*>>)

    fun UnregisterApplication(application: DBusPath)
}

@DBusInterfaceName(ADVERTISING_MANAGER)
@JvmSuppressWildcards
interface LEAdvertisingManager1 : DBusInterface {
    fun RegisterAdvertisement(advertisement: DBusPath, options: Map<String, Variant<*>>)

    fun UnregisterAdvertisement(advertisement: DBusPath)
}

@DBusInterfaceName(DEVICE)
interface Device1 : DBusInterface {
    fun Disconnect()
}

@DBusInterfaceName(SERVICE)
interface GattService1 : DBusInterface

@DBusInterfaceName(CHARACTERISTIC)
@JvmSuppressWildcards
interface GattCharacteristic1 : DBusInterface {
    fun ReadValue(options: Map<String, Variant<*>>): ByteArray

    fun WriteValue(value: ByteArray, options: Map<String, Variant<*>>)

    fun StartNotify()

    fun StopNotify()
}

@DBusInterfaceName(ADVERTISEMENT)
interface LEAdvertisement1 : DBusInterface {
    fun Release()
}

/** An object the scoreboard exports for BlueZ at [path], with the read-only [properties] of its one interface, [interfaceName]. */
abstract class Exported(private val path: String, private val interfaceName: String) : Properties {
    abstract val properties: Map<String, Variant<*>>

    override fun getObjectPath() = path

    override fun GetAll(interfaceName: String): Map<String, Variant<*>> = if (interfaceName == this.interfaceName) properties else emptyMap()

    @Suppress("UNCHECKED_CAST")
    override fun <A> Get(interfaceName: String, propertyName: String): A = GetAll(interfaceName)[propertyName]?.value as A

    override fun <A> Set(interfaceName: String, propertyName: String, value: A) = throw NotSupported("$propertyName cannot be set")
}

/**
 * What the scoreboard advertises at [path] (ADR 0044): connectable, with the link's service and [localName], which tells of
 * the scoreboard as [io.github.iirorantanen.hemascorepad.bout.advertisedName] writes it, and no service data, which BlueZ
 * cannot put in a scan response without its experimental mode.
 */
class Advertisement(path: String, private val localName: String) :
    Exported(path, ADVERTISEMENT),
    LEAdvertisement1 {
    override val properties get() = mapOf<String, Variant<*>>("Type" to Variant("peripheral"), "ServiceUUIDs" to Variant(arrayOf(LINK_SERVICE)), "LocalName" to Variant(localName))

    // BlueZ took the advertisement down itself: the next one is registered as usual.
    override fun Release() = Unit
}

/** The BlueZ object path of the device a read or write came from. */
private fun deviceOf(options: Map<String, Variant<*>>): String? = (options["device"]?.value as? DBusPath)?.path

/** The scoreboard's side of the judge link over BlueZ on the system D-Bus, where the bus and BlueZ are found by [connect] (ADR 0044). */
class BluezPeripheral(private val connect: () -> DBusConnection = { DBusConnectionBuilder.forSystemBus().build() }) : Peripheral<String> {
    // BlueZ sends a notification to every device subscribed, and does not say which device subscribed.
    override val notifiesOneDevice = false

    @Volatile private var link: ScoreboardLink<String>? = null

    private var bus: DBusConnection? = null

    /** The adapter the GATT application is registered on, from [open] until [close]. */
    private var adapter: String? = null

    private var advertising = false

    /** The system bus, connected the first time it is asked for, or null where there is none or D-Bus refuses the app. */
    private fun bus(): DBusConnection? = bus ?: runCatching {
        connect().also {
            // A device whose link dropped, whoever dropped it.
            it.addSigHandler(Properties.PropertiesChanged::class.java) { signal ->
                if (signal.interfaceName == DEVICE && signal.propertiesChanged["Connected"]?.value == false) {
                    SwingUtilities.invokeLater { link?.dropped(signal.path) }
                }
            }
        }
    }.getOrNull()?.also { bus = it }

    /**
     * The adapter BlueZ lists first, by its number (hci0, hci1, … hci10), that offers both a GATT server and advertising, with its properties,
     * or null where there is none, or no BlueZ.
     */
    private fun findAdapter(): Pair<String, Map<String, Variant<*>>>? = runCatching {
        bus()?.getRemoteObject(BLUEZ, "/", ObjectManager::class.java)?.GetManagedObjects().orEmpty().entries
            .sortedWith(compareBy({ it.key.path.length }, { it.key.path }))
            .firstOrNull { GATT_MANAGER in it.value && ADVERTISING_MANAGER in it.value }
            ?.let { it.key.path to it.value[ADAPTER].orEmpty() }
    }.getOrNull()

    override val canAdvertise get() = findAdapter() != null

    // Unpowered, or blocked by rfkill, which BlueZ shows as unpowered.
    override val bluetoothOn get() = findAdapter()?.second?.get("Powered")?.value == true

    private val characteristics = listOf(
        LINK_BOUT to arrayOf("read", "notify"),
        LINK_CALL to arrayOf("write"),
        LINK_JUDGE to arrayOf("write"),
        LINK_SPECTATOR to arrayOf("write"),
        LINK_ROLES to arrayOf("read"),
        LINK_ON_DECK to arrayOf("read"),
        LINK_TOURNAMENT to arrayOf("read", "write"),
    ).mapIndexed { index, (uuid, flags) -> Characteristic("$SERVICE_PATH/char$index", uuid, flags) }

    private val service = object : Exported(SERVICE_PATH, SERVICE), GattService1 {
        override val properties get() = mapOf<String, Variant<*>>("UUID" to Variant(LINK_SERVICE), "Primary" to Variant(true))
    }

    private val objects: List<Exported> = listOf(service) + characteristics

    /** The GATT application BlueZ reads the service and its characteristics from. */
    private val application = object : ObjectManager {
        override fun getObjectPath() = APPLICATION_PATH

        override fun GetManagedObjects() = objects.associate { DBusPath(it.objectPath) to it.interfaces() }
    }

    private fun Exported.interfaces(): Map<String, Map<String, Variant<*>>> = mapOf((if (this == service) SERVICE else CHARACTERISTIC) to properties)

    /** A characteristic of the link's service, [uuid], at [path], which BlueZ asks of each read and write by a device. */
    private inner class Characteristic(path: String, private val uuid: String, private val flags: Array<String>) :
        Exported(path, CHARACTERISTIC),
        GattCharacteristic1 {
        override val properties get() = mapOf<String, Variant<*>>("UUID" to Variant(uuid), "Service" to Variant(DBusPath(SERVICE_PATH)), "Flags" to Variant(flags))

        override fun ReadValue(options: Map<String, Variant<*>>): ByteArray {
            val device = deviceOf(options) ?: return ByteArray(0)
            val value = link?.read(device, uuid) ?: ByteArray(0)
            val offset = ((options["offset"]?.value as? Number)?.toInt() ?: 0).coerceIn(0, value.size)
            return value.copyOfRange(offset, value.size)
        }

        override fun WriteValue(value: ByteArray, options: Map<String, Variant<*>>) {
            val device = deviceOf(options) ?: return
            val take = { link?.wrote(device, uuid, value.decodeToString()) ?: Unit }
            // BlueZ answers the write once this returns: a joined scoreboard then reads the part of the pool it asked for.
            if (uuid == LINK_TOURNAMENT) SwingUtilities.invokeAndWait(take) else SwingUtilities.invokeLater(take)
        }

        // The link does not need to know: a write places a device, and a notification goes to every device subscribed.
        override fun StartNotify() = Unit

        override fun StopNotify() = Unit
    }

    /** Exports the GATT application and registers it with the adapter. False where BlueZ refuses it, and the computer cannot host. */
    override fun open(link: ScoreboardLink<String>): Boolean {
        this.link = link
        val bus = bus()
        val adapter = findAdapter()?.first
        val opened = bus != null &&
            adapter != null &&
            runCatching {
                bus.exportObject(application.objectPath, application)
                objects.forEach { bus.exportObject(it.objectPath, it) }
                bus.getRemoteObject(BLUEZ, adapter, GattManager1::class.java).RegisterApplication(DBusPath(APPLICATION_PATH), emptyMap())
            }.isSuccess
        if (!opened) {
            unexport()
            SwingUtilities.invokeLater { link.cannotAdvertise() }
            return false
        }
        this.adapter = adapter
        return true
    }

    override fun close() {
        val bus = bus ?: return
        val adapter = adapter ?: return
        runCatching { bus.getRemoteObject(BLUEZ, adapter, GattManager1::class.java).UnregisterApplication(DBusPath(APPLICATION_PATH)) }
        unexport()
        this.adapter = null
    }

    private fun unexport() {
        val bus = bus ?: return
        (listOf(application.objectPath) + objects.map { it.objectPath }).forEach { runCatching { bus.unExportObject(it) } }
    }

    /** Advertises the service and [localName], registered again so that BlueZ reads the name. The service data is for Android alone. */
    override fun advertise(serviceData: ByteArray, localName: String) {
        val bus = bus ?: return
        val adapter = adapter ?: return
        stopAdvertising()
        advertising = runCatching {
            bus.exportObject(ADVERTISEMENT_PATH, Advertisement(ADVERTISEMENT_PATH, localName))
            bus.getRemoteObject(BLUEZ, adapter, LEAdvertisingManager1::class.java).RegisterAdvertisement(DBusPath(ADVERTISEMENT_PATH), emptyMap())
        }.isSuccess
        if (!advertising) {
            runCatching { bus.unExportObject(ADVERTISEMENT_PATH) }
            SwingUtilities.invokeLater { link?.cannotAdvertise() }
        }
    }

    override fun stopAdvertising() {
        val bus = bus ?: return
        if (!advertising) return
        adapter?.let { runCatching { bus.getRemoteObject(BLUEZ, it, LEAdvertisingManager1::class.java).UnregisterAdvertisement(DBusPath(ADVERTISEMENT_PATH)) } }
        runCatching { bus.unExportObject(ADVERTISEMENT_PATH) }
        advertising = false
    }

    // BlueZ sends a change of the value to every device subscribed.
    override fun notifyAll(value: ByteArray) {
        val bus = bus ?: return
        runCatching { bus.sendMessage(Properties.PropertiesChanged(characteristics.first().objectPath, CHARACTERISTIC, mapOf("Value" to Variant(value)), emptyList())) }
    }

    // Not asked of a peripheral that cannot notify one device alone: the link reads its own value or is dropped.
    override fun notify(device: String, value: ByteArray) = false

    override fun letGo(device: String, value: ByteArray) = drop(device)

    // Without waiting for the reply: BlueZ takes a couple of seconds to drop a link.
    override fun drop(device: String) {
        val bus = bus ?: return
        runCatching { bus.callMethodAsync(bus.getRemoteObject(BLUEZ, device, Device1::class.java), "Disconnect") }
    }

    override fun later(millis: Long, action: () -> Unit) {
        Timer(millis.toInt()) { action() }.apply { isRepeats = false }.start()
    }

    private companion object {
        const val APPLICATION_PATH = "/io/github/iirorantanen/hemascorepad"
        const val SERVICE_PATH = "$APPLICATION_PATH/service0"
        const val ADVERTISEMENT_PATH = "$APPLICATION_PATH/advertisement0"
    }
}

/**
 * The desktop app's [Link] on Linux: the scoreboard's side alone, over BlueZ. It finds and follows no scoreboard, so Judge a
 * bout, Follow a bout, Film a bout and Join a tournament do not show (DesktopPlatform.canFollow).
 */
class HostingLink(private val hosting: ScoreboardLink<String>) :
    Link<String>,
    Hosting<String> by hosting {
    override val nearby = emptyMap<String, NearbyScoreboard<String>>()
    override val judging: Judging? = null

    override fun scan() = Unit

    override fun stopScan() = Unit

    override fun join(scoreboard: NearbyScoreboard<String>, myName: String) = Unit

    override fun spectate(scoreboard: NearbyScoreboard<String>, filming: Boolean) = Unit

    override fun joinAgain() = Unit

    override fun swap() = Unit

    override fun enterHit(fencer: Fencer, hit: Int) = Unit

    override fun sendCall() = Unit

    override fun leave() = Unit

    override val joined: JoinedTournament? = null
    override var onPool: (String, Role) -> String? = { _, _ -> null }

    override fun joinTournament(scoreboard: NearbyScoreboard<String>, role: Role, myName: String) = Unit

    override fun joinTournamentAgain(myName: String) = Unit

    override fun leaveTournament() = Unit

    override fun holdPool(key: String?, role: Role?) = Unit

    override fun leaveForeground() = hosting.leaveForeground()

    override fun returnToForeground() = hosting.returnToForeground()

    override fun end() = hosting.stop()
}
