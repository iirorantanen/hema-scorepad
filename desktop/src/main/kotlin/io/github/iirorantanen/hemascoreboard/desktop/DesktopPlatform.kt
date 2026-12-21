package io.github.iirorantanen.hemascoreboard.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import io.github.iirorantanen.hemascoreboard.BLUETOOTH_OFF
import io.github.iirorantanen.hemascoreboard.Peripheral
import io.github.iirorantanen.hemascoreboard.Platform
import io.github.iirorantanen.hemascoreboard.bout.AboutText
import io.github.iirorantanen.hemascoreboard.bout.TEST_BUILD_TEXT
import io.github.iirorantanen.hemascoreboard.file
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.text.DateFormat
import java.time.LocalDate
import java.util.Date

/**
 * The desktop app as the Screen's [Platform]: a computer, which has no vibration, no volume buttons the app can take and no
 * share sheet. With a [peripheral], on Linux, it hosts judges and spectators and asks nothing of the computer for it.
 */
class DesktopPlatform(private val peripheral: Peripheral<*>? = null) : Platform {
    override val vibrates = false
    override val volumeButtons = false
    override val canFollow = false
    override val deviceName = "computer"

    // Off at every launch: nothing about it is stored.
    override val spectatorWindowSwitch = mutableStateOf(false)
    override val spectatorWindowNote = "Shows the bout, with no controls, in a window of its own for a second screen."

    // No permission to ask for, and the app never switches Bluetooth on.
    @Composable
    override fun rememberHosting(cannotHost: String, onProblem: (String) -> Unit, onReady: () -> Unit): () -> Unit = {
        when {
            peripheral?.canAdvertise != true -> onProblem(cannotHost)
            !peripheral.bluetoothOn -> onProblem(BLUETOOTH_OFF)
            else -> onReady()
        }
    }

    // The release number in an installed app, which the installer's launcher starts (desktop/build.gradle.kts). Run from the build, a test build.
    override val release: String = if (System.getProperty("jpackage.app-path") != null) "Release " + System.getProperty("scoreboard.release") else TEST_BUILD_TEXT

    /** The text as the resource desktop/build.gradle.kts writes. */
    override fun text(text: AboutText): String = checkNotNull(javaClass.getResource("/" + text.file)) { "The build wrote no ${text.file}" }.readText()

    // The computer's own date and time formats.
    override fun keptAt(epochMilliseconds: Long): String = Date(epochMilliseconds).let {
        "${DateFormat.getDateInstance(DateFormat.SHORT).format(it)} ${DateFormat.getTimeInstance(DateFormat.SHORT).format(it)}"
    }

    override fun today(): String = LocalDate.now().toString()

    /** Copies [text]: a computer has no share sheet. */
    override fun share(text: String): Boolean = runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) }.isSuccess

    @Composable
    override fun rememberSaveReport(report: () -> String?, onSaved: (failed: Boolean) -> Unit): (name: String) -> Unit = { name ->
        // The system's save dialog, which waits here until the referee has chosen. A cancel leaves no file name.
        val dialog = FileDialog(null as Frame?, "", FileDialog.SAVE).apply {
            file = name
            isVisible = true
        }
        val text = report()
        val chosen = dialog.file
        // A cancel also takes away the line of an earlier write that failed.
        onSaved(chosen != null && text != null && runCatching { File(dialog.directory, chosen).writeText(text) }.isFailure)
    }

    /** The count of dialogs open: the Clicker's keys keep their usual meaning while one is. */
    var dialogsOpen = 0
        private set

    @Composable
    override fun DialogKeys(volumeButtonsScore: Boolean) {
        DisposableEffect(Unit) {
            dialogsOpen++
            onDispose { dialogsOpen-- }
        }
    }
}
