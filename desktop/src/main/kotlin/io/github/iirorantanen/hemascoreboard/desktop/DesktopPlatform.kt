package io.github.iirorantanen.hemascoreboard.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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

/** The desktop app as the Screen's [Platform]: a computer, which has no vibration, no volume buttons the app can take and no share sheet. */
class DesktopPlatform : Platform {
    override val vibrates = false
    override val volumeButtons = false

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
