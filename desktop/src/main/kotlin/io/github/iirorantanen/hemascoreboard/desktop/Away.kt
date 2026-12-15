package io.github.iirorantanen.hemascoreboard.desktop

import java.awt.Desktop
import java.awt.desktop.SystemSleepEvent
import java.awt.desktop.SystemSleepListener
import java.awt.desktop.UserSessionEvent
import java.awt.desktop.UserSessionListener
import javax.swing.SwingUtilities
import kotlin.concurrent.thread

/**
 * Tells [onAway], on the event thread, when the referee can no longer see the scoreboard (true) and can again (false):
 * the computer locked, and where the system says so beforehand, about to sleep. Returns whether the system says so; where
 * it does not, a sleep shows only afterwards (Main.kt). Windows and macOS tell Java, macOS of a switch to another user but
 * not of its lock screen. On Linux the session bus carries the screen saver's ActiveChanged signal, under the name of
 * each desktop's own screen saver.
 */
fun watchAway(onAway: (Boolean) -> Unit): Boolean {
    fun tell(away: Boolean) = SwingUtilities.invokeLater { onAway(away) }
    val desktop = if (Desktop.isDesktopSupported()) Desktop.getDesktop() else null
    val toldOfSleep = desktop?.isSupported(Desktop.Action.APP_EVENT_SYSTEM_SLEEP) == true
    if (toldOfSleep) {
        desktop.addAppEventListener(object : SystemSleepListener {
            override fun systemAboutToSleep(event: SystemSleepEvent) = tell(true)

            override fun systemAwoke(event: SystemSleepEvent) = tell(false)
        })
    }
    if (desktop?.isSupported(Desktop.Action.APP_EVENT_USER_SESSION) == true) {
        desktop.addAppEventListener(object : UserSessionListener {
            override fun userSessionDeactivated(event: UserSessionEvent) = tell(true)

            override fun userSessionActivated(event: UserSessionEvent) = tell(false)
        })
    } else if (System.getProperty("os.name") == "Linux") {
        // shortcut: reads dbus-monitor's lines, so a desktop whose screen saver sends no ActiveChanged, or a computer with no
        // dbus-monitor, leaves a locked computer's bout timer running; speak D-Bus directly once that is seen on a desktop.
        thread(isDaemon = true) {
            runCatching {
                val monitor = ProcessBuilder("dbus-monitor", "--session", "type='signal',member='ActiveChanged'").start()
                Runtime.getRuntime().addShutdownHook(Thread(monitor::destroy))
                monitor.inputStream.bufferedReader().forEachLine { line ->
                    when (line.trim()) {
                        "boolean true" -> tell(true)
                        "boolean false" -> tell(false)
                    }
                }
            }
        }
    }
    return toldOfSleep
}
