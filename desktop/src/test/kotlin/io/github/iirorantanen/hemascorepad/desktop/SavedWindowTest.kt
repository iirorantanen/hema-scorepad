package io.github.iirorantanen.hemascorepad.desktop

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import java.awt.Rectangle
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SavedWindowTest {
    private val folder = Files.createTempDirectory("hema-scorepad-test").toFile().resolve("io.github.iirorantanen.hemascorepad")
    private val laptop = Rectangle(0, 0, 1366, 768)
    private val television = Rectangle(1366, -200, 1920, 1080)

    /** The window with [bounds] in each of the three placements, full screen both over a windowed and over a maximised one. */
    private fun eachPlacement(bounds: Rectangle) = listOf(
        SavedWindow(WindowPlacement.Floating, WindowPlacement.Floating, bounds),
        SavedWindow(WindowPlacement.Maximized, WindowPlacement.Maximized, bounds),
        SavedWindow(WindowPlacement.Fullscreen, WindowPlacement.Floating, bounds),
        SavedWindow(WindowPlacement.Fullscreen, WindowPlacement.Maximized, bounds),
    )

    @Test
    fun `the window of each placement comes back after the app is closed and opened again`() {
        for (window in eachPlacement(Rectangle(1500, -150, 900, 700))) {
            writeWindow(folder, window)
            assertEquals(window, readWindow(folder, listOf(laptop, television)))
        }
    }

    @Test
    fun `the saved line is the two placements, the place and the size, and more after them is not read`() {
        val window = SavedWindow(WindowPlacement.Fullscreen, WindowPlacement.Maximized, Rectangle(1500, -150, 900, 700))
        writeWindow(folder, window)
        val file = folder.resolve("window.txt")
        assertEquals("fullscreen maximised 1500 -150 900 700", file.readText())
        file.writeText("fullscreen maximised 1500 -150 900 700 later\n")
        assertEquals(window, readWindow(folder, listOf(television)))
    }

    @Test
    fun `with no text, an empty one or an unreadable one the window opens as at the first launch`() {
        assertNull(readWindow(folder, listOf(laptop)))
        folder.mkdirs()
        for (text in listOf(
            "",
            "\n",
            "\u0000\u0001",
            "windowed windowed 10 10 800",
            "windowed windowed 10 10 800 six",
            "windowed windowed 10 10 0 600",
            "windowed windowed 10 10 800 -600",
            "windowed windowed 10 10 99999999999 600",
            "minimised windowed 10 10 800 600",
            "fullscreen fullscreen 10 10 800 600",
        )) {
            folder.resolve("window.txt").writeText(text)
            assertNull(readWindow(folder, listOf(laptop)), text)
        }
    }

    @Test
    fun `a saved place is used while the middle of the top edge is on a connected screen`() {
        // Whole on the second screen, off its right edge, off its bottom edge, and off the left edge of the first.
        for (place in listOf(Rectangle(1500, -150, 900, 700), Rectangle(2800, 0, 900, 700), Rectangle(1500, 800, 900, 700), Rectangle(-449, 0, 900, 700))) {
            for (window in eachPlacement(place)) {
                writeWindow(folder, window)
                assertEquals(window, readWindow(folder, listOf(laptop, television)))
            }
        }
    }

    @Test
    fun `a saved place is not used while the middle of the top edge is on no screen`() {
        // On the second screen, now gone, and with the title bar above or most of it left of the first.
        for (place in listOf(Rectangle(1500, -150, 900, 700), Rectangle(100, -1, 900, 700), Rectangle(-451, 0, 900, 700))) {
            for (window in eachPlacement(place)) {
                writeWindow(folder, window)
                assertNull(readWindow(folder, listOf(laptop)))
            }
        }
    }

    @Test
    fun `a window maximised or full screen on another screen than its windowed place is saved on that screen`() {
        for (window in eachPlacement(Rectangle(100, 50, 900, 700))) {
            assertEquals(window, window.movedTo(laptop))
            assertEquals(window.copy(bounds = Rectangle(1876, -10, 900, 700)), window.movedTo(television))
        }
        // Taller than the screen, the title bar stays on it.
        val tall = SavedWindow(WindowPlacement.Maximized, WindowPlacement.Maximized, Rectangle(1500, -150, 900, 1000))
        assertEquals(Rectangle(233, 0, 900, 1000), tall.movedTo(laptop).bounds)
    }

    @Test
    fun `the window opens at the saved place and size, windowed first where it was full screen`() {
        val (windowed, maximised, fullScreen) = eachPlacement(Rectangle(1500, -150, 900, 700)).map { it.toWindowState() }
        for (state in listOf(windowed, maximised, fullScreen)) {
            assertEquals(WindowPosition(1500.dp, (-150).dp), state.position)
            assertEquals(DpSize(900.dp, 700.dp), state.size)
            assertEquals(false, state.isMinimized)
        }
        assertEquals(listOf(WindowPlacement.Floating, WindowPlacement.Maximized, WindowPlacement.Floating), listOf(windowed, maximised, fullScreen).map { it.placement })
    }
}
