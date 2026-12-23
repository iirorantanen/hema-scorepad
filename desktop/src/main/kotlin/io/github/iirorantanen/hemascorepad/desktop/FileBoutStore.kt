package io.github.iirorantanen.hemascorepad.desktop

import io.github.iirorantanen.hemascorepad.bout.BoutStore
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** The scoreboard's identity, the Android app's application ID (ADR 0003): the name of its folder on a computer. */
const val IDENTITY = "io.github.iirorantanen.hemascorepad"

/**
 * The folder the desktop app saves in: the one named [IDENTITY] in the user's application data folder, by the system's
 * name [os], its environment [env] and the user's [home] folder. `%APPDATA%` on Windows, `~/Library/Application Support`
 * on macOS, and elsewhere `$XDG_DATA_HOME`, or `~/.local/share` where that is unset.
 */
fun dataFolder(os: String, env: (String) -> String?, home: String): File = when {
    os.startsWith("Windows") -> File(env("APPDATA") ?: home, IDENTITY)
    os.startsWith("Mac") -> File(home, "Library/Application Support/$IDENTITY")
    else -> File(env("XDG_DATA_HOME")?.takeIf { it.isNotEmpty() } ?: "$home/.local/share", IDENTITY)
}

/** The text of the file [name] in [folder], or null where there is none or it cannot be read. */
internal fun readText(folder: File, name: String): String? = runCatching { File(folder, name).readText() }.getOrNull()

/**
 * Writes [text] as the file [name] in [folder]: beside the file and moved over it, so a write cut short leaves the text of the
 * write before. A write that fails, as on a full disk, is dropped: the app goes on, with the text kept as the last write that worked.
 */
internal fun writeText(folder: File, name: String, text: String) {
    runCatching {
        folder.mkdirs()
        val beside = File(folder, "$name.new")
        beside.writeText(text)
        Files.move(beside.toPath(), File(folder, name).toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }
}

/** The Scoreboard's bout text, results text, pool text and table orders text, each kept as a file in [folder]. */
class FileBoutStore(private val folder: File) : BoutStore {
    private fun read(name: String): String? = readText(folder, name)

    private fun write(name: String, text: String) = writeText(folder, name, text)

    override fun read(): String? = read("bout.txt")

    override fun write(text: String) = write("bout.txt", text)

    override fun readResults(): String? = read("results.txt")

    override fun writeResults(text: String) = write("results.txt", text)

    override fun readPool(): String? = read("pool.txt")

    override fun writePool(text: String) = write("pool.txt", text)

    override fun readTableOrders(): String? = read("table-orders.txt")

    override fun writeTableOrders(text: String) = write("table-orders.txt", text)
}
