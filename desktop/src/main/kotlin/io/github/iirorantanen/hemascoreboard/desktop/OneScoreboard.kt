package io.github.iirorantanen.hemascoreboard.desktop

import com.sun.jna.Library
import com.sun.jna.Native
import java.io.File
import java.io.IOException
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException
import java.nio.channels.ServerSocketChannel
import java.nio.channels.SocketChannel
import java.nio.file.Files
import java.nio.file.StandardOpenOption

@Suppress("FunctionName") // the name user32 gives it
private interface User32 : Library {
    fun AllowSetForegroundWindow(processId: Int): Boolean
}

// Any process may bring its window to the front.
private const val ASFW_ANY = -1

/**
 * One scoreboard over a data [folder]: the open one holds the file `open.lock` there, and a later launch over the same folder
 * finds it held, tells it to come forward through the socket `open.sock` there, and ends. The system lets go of the hold
 * when the process ends, after a crash or a kill too, so nothing stale blocks the next launch. Neither file is read, and a
 * socket of a folder's own computer asks for no permission and meets no firewall. The hold lasts while this object is
 * reachable: a collected channel closes, and lets go.
 */
class OneScoreboard(private val folder: File) {
    private val socket = File(folder, "open.sock").toPath()
    private var lock: FileLock? = null

    /** Holds the folder for this process and says so, or says that another scoreboard holds it, writing nothing then. */
    fun claim(): Boolean {
        folder.mkdirs()
        val channel = runCatching { FileChannel.open(File(folder, "open.lock").toPath(), StandardOpenOption.CREATE, StandardOpenOption.WRITE) }.getOrNull()
            // A folder that cannot hold the file holds no scoreboard either: this one opens, as before the check.
            ?: return true
        lock = try {
            channel.tryLock()
        } catch (_: OverlappingFileLockException) {
            // Held by this same process, where another process's hold gives null.
            null
        } catch (_: IOException) {
            // A folder whose files cannot be held, as on some network drives: this one opens, as before the check.
            return true
        }
        if (lock == null) channel.close()
        return lock != null
    }

    /** Lets go of the folder, as the end of the process does. */
    fun release() {
        lock?.channel()?.close()
        lock = null
    }

    /**
     * Has [onLaunch] run, on a thread of its own, at each later launch over the folder, for as long as the process lasts.
     * A socket that cannot be made leaves a later launch ending with nothing brought forward.
     * shortcut: a socket's path holds about 100 characters, so on macOS a user name of more than 20 leaves the window where it
     * is; move the socket to a shorter folder once a referee meets that.
     */
    fun listen(onLaunch: () -> Unit) {
        val server = runCatching {
            // Left by a scoreboard that ended: this one holds the folder now.
            Files.deleteIfExists(socket)
            ServerSocketChannel.open(StandardProtocolFamily.UNIX).bind(UnixDomainSocketAddress.of(socket))
        }.getOrNull() ?: return
        Thread { while (runCatching { server.accept().close() }.isSuccess) onLaunch() }.apply { isDaemon = true }.start()
    }

    /** Tells the open scoreboard of this launch, and returns at once, whether it answers or not. */
    fun knock() {
        // Windows brings a window of another process to the front only when the process in front lets it.
        if (System.getProperty("os.name").startsWith("Windows")) runCatching { Native.load("user32", User32::class.java).AllowSetForegroundWindow(ASFW_ANY) }
        runCatching { SocketChannel.open(UnixDomainSocketAddress.of(socket)).close() }
    }
}
