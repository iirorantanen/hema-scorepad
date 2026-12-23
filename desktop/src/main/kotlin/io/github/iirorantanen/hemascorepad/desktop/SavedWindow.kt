package io.github.iirorantanen.hemascorepad.desktop

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import java.awt.Rectangle
import java.io.File

private const val WINDOW_FILE = "window.txt"

private val placementWords = mapOf(WindowPlacement.Floating to "windowed", WindowPlacement.Maximized to "maximised", WindowPlacement.Fullscreen to "fullscreen")

/**
 * The main window as it is saved (ADR 0047): its [placement], the placement [underFullScreen] that leaving full screen brings
 * back, which is [placement] itself where that is not full screen, and the [bounds] it has windowed.
 */
data class SavedWindow(val placement: WindowPlacement, val underFullScreen: WindowPlacement, val bounds: Rectangle) {
    /** Whether the middle of the top edge, by which a referee can move the window, lies on [screen]. */
    fun isOn(screen: Rectangle) = screen.contains(bounds.x + bounds.width / 2, bounds.y)

    /** The window with its bounds on [screen], in the middle of it where they were on another: the place tells the screen. */
    fun movedTo(screen: Rectangle) = if (isOn(screen)) {
        this
    } else {
        copy(bounds = Rectangle(screen.x + (screen.width - bounds.width) / 2, screen.y + ((screen.height - bounds.height) / 2).coerceAtLeast(0), bounds.width, bounds.height))
    }

    /** What the window opens as. One that was full screen opens windowed, to be made full screen once it shows on its screen. */
    fun toWindowState() = WindowState(
        placement = if (placement == WindowPlacement.Fullscreen) WindowPlacement.Floating else placement,
        position = WindowPosition(bounds.x.dp, bounds.y.dp),
        size = DpSize(bounds.width.dp, bounds.height.dp),
    )
}

/** Writes [window] in [folder] as one line: the two placements, then the place and the size. */
fun writeWindow(folder: File, window: SavedWindow) = with(window) {
    writeText(folder, WINDOW_FILE, "${placementWords[placement]} ${placementWords[underFullScreen]} ${bounds.x} ${bounds.y} ${bounds.width} ${bounds.height}")
}

/** The window saved in [folder], or null where there is none, it cannot be read or it is on none of the [screens]. */
fun readWindow(folder: File, screens: List<Rectangle>): SavedWindow? {
    val fields = readText(folder, WINDOW_FILE)?.trim()?.split(' ').orEmpty()
    // A later release can add to the end of the line.
    if (fields.size < 6) return null
    val (placement, underFullScreen) = fields.take(2).map { word -> placementWords.entries.find { it.value == word }?.key ?: return null }
    val (x, y, width, height) = fields.subList(2, 6).map { it.toIntOrNull() ?: return null }
    if (underFullScreen == WindowPlacement.Fullscreen || width <= 0 || height <= 0) return null
    return SavedWindow(placement, underFullScreen, Rectangle(x, y, width, height)).takeIf { screens.any(it::isOn) }
}
