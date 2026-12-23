package io.github.iirorantanen.hemascorepad.desktop

import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.awt.Frame
import java.awt.GraphicsEnvironment

// A window left alone this long has settled in its size, place and placement, which the system can change one after the other.
// shortcut: a window moved and then minimised or maximised sooner than this loses the move; keep the place of each change apart
// once a referee meets that.
private const val SETTLED_MILLIS = 200L

// macOS slides a window out of full screen, and a change of the window during the slide can be lost.
private const val MAC_LEAVES_FULL_SCREEN_MILLIS = 1_000L

// The screen Java holds the window full screen for, on Windows and Linux. It stays that one when the system moves the window to
// another, where Compose, which asks only the screen the window is on, no longer calls it full screen.
private val ComposeWindow.fullScreenDevice get() = GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.firstOrNull { it.fullScreenWindow == this }

// Compose also calls a window maximised that is so in its height alone, as one tiled to half a screen on Linux.
private val ComposeWindow.placementNow get() = when {
    placement == WindowPlacement.Fullscreen || fullScreenDevice != null -> WindowPlacement.Fullscreen
    extendedState and Frame.MAXIMIZED_BOTH == Frame.MAXIMIZED_BOTH -> WindowPlacement.Maximized
    else -> WindowPlacement.Floating
}

/**
 * Follows a window, from how it was [saved], and switches it between full screen and the window as it was before, maximised or
 * not, however full screen was entered: by F11 or by macOS's green window button. It gives [save] the window when that changed.
 * It asks the window itself: the size and place of a `WindowState` are the screen's while the window is maximised or full screen.
 */
class WindowFollower(saved: SavedWindow?, private val scope: CoroutineScope, private val mac: Boolean, private val save: (SavedWindow) -> Unit = {}) {
    private var last = saved
    private var window: ComposeWindow? = null
    private var leavingFullScreen = false

    /** Follows [window], whose changes [state] tells of, for as long as it is open, made [fullScreen] first. */
    suspend fun follow(window: ComposeWindow, state: WindowState, fullScreen: Boolean) {
        this.window = window
        // A window takes the full screen of the screen it is on, so a frame of its own first, once it shows there.
        if (fullScreen) {
            withFrameNanos { }
            window.placement = WindowPlacement.Fullscreen
        }
        snapshotFlow { listOf(state.placement, state.isMinimized, state.position, state.size) }.collectLatest {
            delay(SETTLED_MILLIS)
            record()
        }
    }

    /** Takes the window as it is now. One minimised stays as it was before, and one [switchFullScreen] takes out of full screen as it will be. */
    fun record() {
        val window = window ?: return
        if (window.isMinimized || leavingFullScreen) return
        val now = when (val placement = window.placementNow) {
            WindowPlacement.Floating -> SavedWindow(placement, placement, window.bounds)
            else -> {
                val before = last ?: SavedWindow(WindowPlacement.Floating, WindowPlacement.Floating, window.bounds)
                val underFullScreen = if (placement == WindowPlacement.Fullscreen) before.underFullScreen else placement
                before.copy(placement = placement, underFullScreen = underFullScreen).movedTo(window.graphicsConfiguration.bounds)
            }
        }
        if (now != last) save(now)
        last = now
    }

    fun switchFullScreen() {
        val window = window ?: return
        if (leavingFullScreen) return
        record()
        scope.launch {
            if (window.placementNow != WindowPlacement.Fullscreen) {
                window.placement = WindowPlacement.Fullscreen
                return@launch
            }
            val back = last?.let { it.copy(placement = it.underFullScreen) } ?: return@launch
            leavingFullScreen = true
            last = back
            save(back)
            // Compose leaves full screen only for a windowed window, and what that brings back can have the maximised size.
            window.fullScreenDevice?.fullScreenWindow = null
            window.placement = WindowPlacement.Floating
            if (mac) delay(MAC_LEAVES_FULL_SCREEN_MILLIS)
            if (back.placement == WindowPlacement.Maximized) {
                window.bounds = back.bounds
                window.placement = WindowPlacement.Maximized
            }
            leavingFullScreen = false
            record()
        }
    }
}
