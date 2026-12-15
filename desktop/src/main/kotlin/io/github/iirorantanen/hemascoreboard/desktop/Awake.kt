package io.github.iirorantanen.hemascoreboard.desktop

import com.sun.jna.Library
import com.sun.jna.Native
import java.awt.Window

@Suppress("FunctionName") // the name kernel32 gives it
private interface Kernel32 : Library {
    fun SetThreadExecutionState(flags: Int): Int
}

private const val ES_CONTINUOUS = 0x80000000.toInt()
private const val ES_DISPLAY_REQUIRED = 0x00000002

/**
 * Keeps the display of the computer awake, or lets it sleep again, for the scoreboard's [window]: the referee watches the
 * fencers, and the display must not dim or lock. Each system has its own way, and where that way is missing the display
 * sleeps after its usual time.
 */
class Awake(private val window: Window) {
    private val os = System.getProperty("os.name")
    private var caffeinate: Process? = null

    fun keep(awake: Boolean) {
        runCatching {
            when {
                // The state belongs to the calling thread and lasts as long as it: the event thread, which lives as long as the app.
                os.startsWith("Windows") -> Native.load("kernel32", Kernel32::class.java).SetThreadExecutionState(ES_CONTINUOUS or if (awake) ES_DISPLAY_REQUIRED else 0)
                // Until it is stopped, or the app ends.
                os.startsWith("Mac") -> {
                    caffeinate?.destroy()
                    caffeinate = if (awake) ProcessBuilder("caffeinate", "-d", "-w", ProcessHandle.current().pid().toString()).start() else null
                }
                // xdg-utils, which the .deb depends on, asks the desktop in the desktop's own way, until the window closes.
                else -> ProcessBuilder("xdg-screensaver", if (awake) "suspend" else "resume", "0x" + Native.getWindowID(window).toString(16)).start()
            }
        }
    }
}
