package io.github.iirorantanen.hemascoreboard.desktop

import io.github.iirorantanen.hemascoreboard.ScoreboardLink
import io.github.iirorantanen.hemascoreboard.bout.BoutState
import io.github.iirorantanen.hemascoreboard.bout.LINK_SERVICE
import io.github.iirorantanen.hemascoreboard.bout.advertisedName
import io.github.iirorantanen.hemascoreboard.bout.readAdvertisedName
import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.exceptions.DBusException
import org.freedesktop.dbus.messages.ExportedObject
import org.freedesktop.dbus.types.Variant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BluezTest {
    @Test
    fun `the advertisement has the service and the local name, and no service data`() {
        val name = advertisedName(judges = 2, number = 1234, judgesOn = true, spectatorsOn = true)

        val properties = Advertisement("/advertisement", name).GetAll(ADVERTISEMENT)

        assertEquals(setOf("Type", "ServiceUUIDs", "LocalName"), properties.keys)
        assertEquals("peripheral", properties.getValue("Type").value)
        assertEquals(listOf(LINK_SERVICE), (properties.getValue("ServiceUUIDs").value as Array<*>).toList())
        assertEquals("1234523", properties.getValue("LocalName").value)
        assertEquals(1234, readAdvertisedName(name)?.number)
    }

    @Test
    fun `a characteristic is exported with the signatures BlueZ calls it with`() {
        val characteristic = object : Exported("/characteristic", "org.bluez.GattCharacteristic1"), GattCharacteristic1 {
            override val properties = emptyMap<String, Variant<*>>()

            override fun ReadValue(options: Map<String, Variant<*>>) = ByteArray(0)

            override fun WriteValue(value: ByteArray, options: Map<String, Variant<*>>) = Unit

            override fun StartNotify() = Unit

            override fun StopNotify() = Unit
        }

        val introspection = ExportedObject(characteristic, false).introspectiondata.replace(Regex("\\s+"), " ")

        assertTrue("""<method name="ReadValue" > <arg type="a{sv}" direction="in"/> <arg type="ay" direction="out"/>""" in introspection, introspection)
        assertTrue("""<method name="WriteValue" > <arg type="ay" direction="in"/> <arg type="a{sv}" direction="in"/>""" in introspection, introspection)
        assertTrue("org.freedesktop.DBus.Properties" in introspection)
    }

    @Test
    fun `the managers are called with the signatures BlueZ gives them`() {
        val managers = object : GattManager1, LEAdvertisingManager1 {
            override fun getObjectPath() = "/managers"

            override fun RegisterApplication(application: DBusPath, options: Map<String, Variant<*>>) = Unit

            override fun UnregisterApplication(application: DBusPath) = Unit

            override fun RegisterAdvertisement(advertisement: DBusPath, options: Map<String, Variant<*>>) = Unit

            override fun UnregisterAdvertisement(advertisement: DBusPath) = Unit
        }

        val introspection = ExportedObject(managers, false).introspectiondata.replace(Regex("\\s+"), " ")

        listOf("RegisterApplication", "RegisterAdvertisement").forEach {
            assertTrue("""<method name="$it" > <arg type="o" direction="in"/> <arg type="a{sv}" direction="in"/> </method>""" in introspection, introspection)
        }
    }

    @Test
    fun `a computer with no system bus or no BlueZ cannot host`() {
        val peripheral = BluezPeripheral { throw DBusException("No system bus") }
        val link = ScoreboardLink(peripheral)

        link.host(BoutState())

        assertFalse(peripheral.canAdvertise)
        assertFalse(peripheral.bluetoothOn)
        assertTrue(link.cannotHost)
        assertFalse(link.judgesOn)
        assertNull(link.number)
    }
}
