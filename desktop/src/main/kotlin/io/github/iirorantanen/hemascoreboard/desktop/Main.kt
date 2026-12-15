package io.github.iirorantanen.hemascoreboard.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.viewModelScope
import io.github.iirorantanen.hemascoreboard.ScoreboardScreen
import io.github.iirorantanen.hemascoreboard.ScoreboardViewModel
import io.github.iirorantanen.hemascoreboard.bout.ClickerKey
import io.github.iirorantanen.hemascoreboard.bout.TimerKey
import kotlinx.coroutines.delay

// The hold time of a half on a computer, Compose's long-press time there, which a hold of a scoring key mirrors.
private const val HOLD_MILLIS = 500L

// A gap this long between two looks at the clock, a second apart, means the computer slept between them.
private const val SLEPT_MILLIS = 5_000L

/** Gives the key to the Clicker when it is one of its keys, and says whether the scoreboard took it. */
private fun ClickerKeys.take(event: KeyEvent): Boolean {
    val key: Any = when (event.key) {
        Key.PageUp, Key.DirectionLeft -> ClickerKey.LEFT
        Key.PageDown, Key.DirectionRight -> ClickerKey.RIGHT
        Key.F5 -> TimerKey.F5
        Key.Escape -> TimerKey.ESCAPE
        Key.B -> TimerKey.B
        Key.Period -> TimerKey.FULL_STOP
        else -> return false
    }
    val modified = event.isCtrlPressed || event.isAltPressed || event.isMetaPressed
    return when {
        event.type == KeyEventType.KeyUp -> up(key)
        event.type != KeyEventType.KeyDown -> false
        key is ClickerKey -> down(key, modified || event.isShiftPressed)
        else -> down(key as TimerKey, modified)
    }
}

/**
 * The desktop app: the scoreboard in a resizable window, whose shape gives portrait or landscape. It forwards the frames,
 * the keys and what a computer has for leaving the foreground: the window minimised, the computer locked or asleep.
 */
fun main() {
    val store = FileBoutStore(dataFolder(System.getProperty("os.name"), System::getenv, System.getProperty("user.home")))
    // When the computer fell asleep, while the view model is told of it afterwards.
    var asleepSince: Long? = null
    // The wall clock, which goes on while the computer sleeps.
    val viewModel = ScoreboardViewModel(store, DesktopEffects(), null) { (asleepSince ?: System.currentTimeMillis()) * 1_000_000 }
    val platform = DesktopPlatform()
    val keys = ClickerKeys(viewModel.viewModelScope, HOLD_MILLIS, { viewModel.bout }, { platform.dialogsOpen > 0 }, viewModel::handle)
    application {
        val state = rememberWindowState()
        // The name comes from the build, which names the installers with it (desktop/build.gradle.kts).
        val icon = remember { BitmapPainter(checkNotNull(DesktopPlatform::class.java.getResource("/icon.png")) { "The build wrote no icon.png" }.readBytes().decodeToImageBitmap()) }
        // Locked, or about to sleep where the system says so beforehand.
        var locked by remember { mutableStateOf(false) }
        val toldOfSleep = remember { watchAway { locked = it } }
        Window(onCloseRequest = ::exitApplication, state = state, title = System.getProperty("scoreboard.name").orEmpty(), icon = icon, onPreviewKeyEvent = keys::take) {
            // Minimised or locked, the referee cannot see the scoreboard: the bout timer pauses, as when the Android app leaves
            // the foreground. Another window in front changes nothing, as a referee may keep one beside the scoreboard.
            val away = state.isMinimized || locked
            LaunchedEffect(away) { if (away) viewModel.leaveForeground() else viewModel.returnToForeground() }
            // Where the system does not say so beforehand, a sleep shows only afterwards, as a jump of the clock: the bout timer
            // pauses then, and an injury break counts the sleep. Already away, the scoreboard has left the foreground.
            // shortcut: a clock set forward by five seconds or more reads as a sleep and pauses the bout timer; ask the system
            // for its sleeps once a referee meets that.
            if (!toldOfSleep) {
                LaunchedEffect(Unit) {
                    var seen = System.currentTimeMillis()
                    while (true) {
                        delay(1000)
                        val now = System.currentTimeMillis()
                        if (now - seen > SLEPT_MILLIS && !(state.isMinimized || locked)) {
                            asleepSince = seen
                            viewModel.leaveForeground()
                            asleepSince = null
                            viewModel.returnToForeground()
                        }
                        seen = now
                    }
                }
            }
            val awake = remember { Awake(window) }
            LaunchedEffect(state.isMinimized) {
                // A frame first, so the window is on the display.
                withFrameNanos { }
                awake.keep(!state.isMinimized)
            }
            // Another window in front gets the release of a key that is down.
            val focused = LocalWindowInfo.current.isWindowFocused
            LaunchedEffect(focused) { if (!focused) keys.clear() }
            ScoreboardScreen(viewModel, platform)
        }
    }
}
