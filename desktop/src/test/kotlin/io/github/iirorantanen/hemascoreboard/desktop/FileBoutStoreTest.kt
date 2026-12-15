package io.github.iirorantanen.hemascoreboard.desktop

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FileBoutStoreTest {
    private val folder = Files.createTempDirectory("hema-scorepad-test").toFile().resolve("io.github.iirorantanen.hemascoreboard")

    @Test
    fun `a first launch finds nothing stored`() {
        val store = FileBoutStore(folder)
        assertNull(store.read())
        assertNull(store.readResults())
        assertNull(store.readPool())
        assertNull(store.readTableOrders())
    }

    @Test
    fun `each text comes back after the app is closed and opened again`() {
        FileBoutStore(folder).apply {
            write("the bout\nand its settings")
            writeResults("the results")
            writePool("the pool")
            writeTableOrders("the table orders")
        }
        val reopened = FileBoutStore(folder)
        assertEquals("the bout\nand its settings", reopened.read())
        assertEquals("the results", reopened.readResults())
        assertEquals("the pool", reopened.readPool())
        assertEquals("the table orders", reopened.readTableOrders())
    }

    @Test
    fun `a text written again replaces the one before`() {
        val store = FileBoutStore(folder)
        store.write("Red 1")
        store.write("Red 2")
        assertEquals("Red 2", FileBoutStore(folder).read())
    }

    @Test
    fun `the folder is the identity in the application data folder of each system`() {
        val env = mapOf("APPDATA" to "C:\\Users\\Anna\\AppData\\Roaming", "XDG_DATA_HOME" to "/data")
        assertEquals(File("C:\\Users\\Anna\\AppData\\Roaming", "io.github.iirorantanen.hemascoreboard"), dataFolder("Windows 11", env::get, "C:\\Users\\Anna"))
        assertEquals(File("/Users/anna/Library/Application Support/io.github.iirorantanen.hemascoreboard"), dataFolder("Mac OS X", env::get, "/Users/anna"))
        assertEquals(File("/data/io.github.iirorantanen.hemascoreboard"), dataFolder("Linux", env::get, "/home/anna"))
        assertEquals(File("/home/anna/.local/share/io.github.iirorantanen.hemascoreboard"), dataFolder("Linux", { null }, "/home/anna"))
    }
}
