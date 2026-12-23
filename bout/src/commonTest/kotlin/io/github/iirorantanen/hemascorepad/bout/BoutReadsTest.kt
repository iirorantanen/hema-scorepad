package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals

private val bout = BoutState(Settings()).judgeText()

/** A judge's or spectator's device on the link, as [BoutReads] runs it: the requests it starts and the values it takes. */
private class Device(webBluetooth: Boolean = false, spectating: Boolean = false) {
    var reads = 0
    var onDeckReads = 0
    val calls = mutableListOf<String>()
    val taken = mutableListOf<String>()
    val onDeck = mutableListOf<String?>()
    val reader = BoutReads(
        webBluetooth,
        startRead = {
            reads++
            true
        },
        startOnDeckRead = {
            if (spectating) onDeckReads++
            spectating
        },
        takeOnDeck = { onDeck += it },
        take = { taken += it.decodeToString() },
    )

    fun notified(text: String) = reader.notified(text.encodeToByteArray())

    fun read(text: String) = reader.read(text.encodeToByteArray())
}

class BoutReadsTest {
    @Test
    fun `a device reads the bout once it subscribed, and takes what it reads as a notification`() {
        val device = Device()
        device.reader.subscribed()
        assertEquals(1, device.reads)

        device.read(waitingText(37))

        assertEquals(listOf(waitingText(37)), device.taken)
    }

    @Test
    fun `a device reads the bout again when told to`() {
        val device = Device()
        device.reader.subscribed()
        device.read(waitingText(37))

        device.notified(READ_TEXT)
        device.read(bout)

        assertEquals(2, device.reads)
        assertEquals(listOf(waitingText(37), bout), device.taken)
    }

    @Test
    fun `an empty read changes nothing, and an empty notification lets the device go`() {
        val device = Device()
        device.reader.subscribed()
        device.read("")
        assertEquals(emptyList(), device.taken)

        device.notified("")

        assertEquals(listOf(""), device.taken)
    }

    @Test
    fun `a read a newer notification overtook changes nothing`() {
        val device = Device()
        device.reader.subscribed()

        device.notified(bout)
        device.read(waitingText(37))

        assertEquals(listOf(bout), device.taken)
    }

    @Test
    fun `told to read during a read, a device reads once more after it`() {
        val device = Device()
        device.reader.subscribed()

        device.notified(READ_TEXT)
        device.notified(READ_TEXT)
        assertEquals(1, device.reads)
        device.read(waitingText(37))
        assertEquals(2, device.reads)
        device.read(bout)

        assertEquals(2, device.reads)
        assertEquals(listOf(bout), device.taken)
    }

    @Test
    fun `a call made during a read is written once the read is back, and a read wanted during the call after it`() {
        val device = Device()
        device.reader.subscribed()

        device.reader.call { device.calls.add("call") }
        assertEquals(emptyList(), device.calls)
        device.read(bout)
        assertEquals(listOf("call"), device.calls)

        device.notified(READ_TEXT)
        assertEquals(1, device.reads)
        device.reader.wrote()

        assertEquals(2, device.reads)
    }

    @Test
    fun `a read that failed changes nothing, and the device reads again when told to`() {
        val device = Device()
        device.reader.subscribed()

        device.reader.read(null)
        device.notified(READ_TEXT)
        device.read(bout)

        assertEquals(2, device.reads)
        assertEquals(listOf(bout), device.taken)
    }

    @Test
    fun `a call whose write did not start leaves the next read to go`() {
        val device = Device()
        device.reader.subscribed()
        device.notified(READ_TEXT)
        device.reader.call { false }

        device.read(bout)

        assertEquals(2, device.reads)
    }

    @Test
    fun `a judge's code, and being let go as full, are taken as notified`() {
        val device = Device()

        device.notified(waitingText(37))
        device.notified(JUDGES_FULL_TEXT)

        assertEquals(listOf(waitingText(37), JUDGES_FULL_TEXT), device.taken)
        assertEquals(0, device.reads)
    }

    @Test
    fun `over Web Bluetooth each of the link's texts is taken as notified, with no read`() {
        val browser = Device(webBluetooth = true)
        val texts = listOf(bout, waitingText(37), JUDGES_FULL_TEXT, "")

        texts.forEach(browser::notified)

        assertEquals(texts, browser.taken)
        assertEquals(0, browser.reads)
    }

    @Test
    fun `over Web Bluetooth a notification cut short is read whole, and the Android app leaves it as it is`() {
        val browser = Device(webBluetooth = true)
        val android = Device()

        browser.notified(bout.take(20))
        browser.read(bout)
        android.notified(bout.take(20))

        assertEquals(listOf(bout), browser.taken)
        assertEquals(0, android.reads)
        assertEquals(listOf(bout.take(20)), android.taken)
    }

    @Test
    fun `where a read also comes as a notification, an empty read drops nothing and an empty notification still does`() {
        val device = Device(webBluetooth = true)
        device.reader.subscribed()

        // As Chrome gives a read: the notification just before the read is back.
        device.notified("")
        device.read("")
        assertEquals(emptyList(), device.taken)

        device.notified("")

        assertEquals(listOf(""), device.taken)
    }

    @Test
    fun `where a read also comes as a notification, a notification during the read is taken and the read is not`() {
        val device = Device(webBluetooth = true)
        device.reader.subscribed()

        device.notified(bout)
        assertEquals(emptyList(), device.taken)
        device.notified(waitingText(37))
        device.read(waitingText(37))

        assertEquals(listOf(bout), device.taken)
    }

    @Test
    fun `a spectator's device reads the On deck line after the bout, once subscribed and when told to read`() {
        val device = Device(spectating = true)
        device.reader.subscribed()
        assertEquals(0, device.onDeckReads)
        device.read(bout)
        assertEquals(1, device.onDeckReads)

        // Told again during the read of the line: the bout goes first, then the line, each one request at a time.
        device.notified(READ_TEXT)
        assertEquals(1, device.reads)
        device.reader.onDeckRead("On deck: Anna – Bertil".encodeToByteArray())
        assertEquals(2, device.reads)
        assertEquals(1, device.onDeckReads)
        device.read(bout)
        device.reader.onDeckRead(ByteArray(0))

        assertEquals(2, device.onDeckReads)
        assertEquals(listOf("On deck: Anna – Bertil", null), device.onDeck)
    }

    @Test
    fun `a bout notified during the read of the On deck line is taken, and a read of the line that failed leaves the last`() {
        val device = Device(webBluetooth = true, spectating = true)
        device.reader.subscribed()
        device.read(waitingText(37))

        device.notified(bout)
        device.reader.onDeckRead(null)

        assertEquals(listOf(waitingText(37), bout), device.taken)
        assertEquals(emptyList(), device.onDeck)
        device.notified(READ_TEXT)
        assertEquals(2, device.reads)
    }

    @Test
    fun `a device that reads no bout, as one the scoreboard let go, does not read the On deck line, and keeps the last`() {
        val device = Device(spectating = true)
        device.reader.subscribed()
        device.read(bout)
        device.reader.onDeckRead("On deck: Bronze match".encodeToByteArray())

        device.notified(READ_TEXT)
        device.read("")
        device.notified(READ_TEXT)
        device.reader.read(null)

        assertEquals(1, device.onDeckReads)
        assertEquals(listOf<String?>("On deck: Bronze match"), device.onDeck)
    }

    @Test
    fun `a device whose read of the On deck line does not start, as on a v1_9 scoreboard, follows the bout`() {
        val device = Device()
        device.reader.subscribed()
        device.read(bout)

        device.notified(READ_TEXT)
        device.read(bout)

        assertEquals(2, device.reads)
        assertEquals(listOf(bout, bout), device.taken)
    }
}
