package io.github.iirorantanen.hemascoreboard.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.awt.awtEventOrNull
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
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.viewModelScope
import io.github.iirorantanen.hemascoreboard.ScoreboardLink
import io.github.iirorantanen.hemascoreboard.ScoreboardScreen
import io.github.iirorantanen.hemascoreboard.ScoreboardViewModel
import io.github.iirorantanen.hemascoreboard.bout.ClickerKey
import io.github.iirorantanen.hemascoreboard.bout.TimerKey
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import java.lang.ref.Reference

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
        Key.Backspace -> TimerKey.BACKSPACE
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
 * Has F11 alone, or Control-Command-F on macOS, [switch] the window between full screen and as it was, once per press, and
 * says whether the key was that one. It is not the Clicker's: it changes nothing in the bout, with a dialog open or not.
 */
private fun FullScreenKey.take(event: KeyEvent, mac: Boolean, switch: () -> Unit): Boolean {
    val ctrl = event.isCtrlPressed
    val meta = event.isMetaPressed
    val shiftOrAlt = event.isAltPressed || event.isShiftPressed
    val isKey = !shiftOrAlt && (event.key == Key.F11 && !ctrl && !meta || mac && event.key == Key.F && ctrl && meta)
    val at = event.awtEventOrNull?.`when` ?: System.currentTimeMillis()
    // A release counts whatever is held: on a Mac, Control and Command are often let go before F.
    if (event.type == KeyEventType.KeyUp && (event.key == Key.F11 || event.key == Key.F)) release(at)
    if (isKey && event.type == KeyEventType.KeyDown && press(at)) switch()
    return isKey
}

/**
 * The desktop app: the scoreboard in a resizable window, whose shape gives portrait or landscape. It forwards the frames,
 * the keys and what a computer has for leaving the foreground: the window minimised, the computer locked or asleep. A
 * second launch over the same data folder opens nothing and brings this window forward.
 */
fun main() {
    val folder = dataFolder(System.getProperty("os.name"), System::getenv, System.getProperty("user.home"))
    // Two windows over one folder would overwrite each other's bout and settings.
    val oneScoreboard = OneScoreboard(folder)
    if (!oneScoreboard.claim()) {
        oneScoreboard.knock()
        return
    }
    // Told by a second launch, the window comes back from minimised, as it was, and to the front.
    val launches = Channel<Unit>(Channel.CONFLATED)
    oneScoreboard.listen { launches.trySend(Unit) }
    val store = FileBoutStore(folder)
    // When the computer fell asleep, while the view model is told of it afterwards.
    var asleepSince: Long? = null
    // Judges and spectators on Linux alone, through BlueZ (ADR 0044).
    val peripheral = if (System.getProperty("os.name") == "Linux") BluezPeripheral() else null
    val link = peripheral?.let { HostingLink(ScoreboardLink(it)) }
    // The wall clock, which goes on while the computer sleeps.
    val viewModel = ScoreboardViewModel(store, DesktopEffects(), link) { (asleepSince ?: System.currentTimeMillis()) * 1_000_000 }
    val platform = DesktopPlatform(peripheral)
    val keys = ClickerKeys(viewModel.viewModelScope, HOLD_MILLIS, { viewModel.bout }, { platform.dialogsOpen > 0 }, viewModel::handle)
    val fullScreenKey = FullScreenKey()
    val mac = System.getProperty("os.name").startsWith("Mac")
    // Judges and spectators are advertised again under the same number, as the Android app's are.
    val returnToForeground = {
        link?.returnToForeground()
        viewModel.returnToForeground()
    }
    application {
        val state = rememberWindowState()
        // The last placement other than full screen, maximised or not, which leaving full screen brings back, however it was
        // entered: by F11 or by macOS's green window button.
        var windowed by remember { mutableStateOf(state.placement) }
        LaunchedEffect(state.placement) { if (state.placement != WindowPlacement.Fullscreen) windowed = state.placement }
        val switchFullScreen = { state.placement = if (state.placement == WindowPlacement.Fullscreen) windowed else WindowPlacement.Fullscreen }
        // The name comes from the build, which names the installers with it (desktop/build.gradle.kts).
        val icon = remember { BitmapPainter(checkNotNull(DesktopPlatform::class.java.getResource("/icon.png")) { "The build wrote no icon.png" }.readBytes().decodeToImageBitmap()) }
        // Locked, or about to sleep where the system says so beforehand.
        var locked by remember { mutableStateOf(false) }
        val toldOfSleep = remember { watchAway { locked = it } }
        // Closing drops the links of the judges and spectators, as closing the Android app does.
        Window(onCloseRequest = {
            link?.end()
            exitApplication()
        }, state = state, title = System.getProperty("scoreboard.name").orEmpty(), icon = icon, onPreviewKeyEvent = {
            fullScreenKey.take(it, mac, switchFullScreen) || keys.take(it)
        }) {
            // Minimised or locked, the referee cannot see the scoreboard: the bout timer pauses, as when the Android app leaves
            // the foreground. Another window in front changes nothing, as a referee may keep one beside the scoreboard.
            val away = state.isMinimized || locked
            LaunchedEffect(away) { if (away) viewModel.leaveForeground() else returnToForeground() }
            // Where the system does not say so beforehand, a sleep shows only afterwards, as a jump of the clock: the bout timer
            // pauses then, and the timer counts the sleep. Already away, the scoreboard has left the foreground.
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
                            returnToForeground()
                        }
                        seen = now
                    }
                }
            }
            LaunchedEffect(Unit) {
                while (true) {
                    launches.receive()
                    state.isMinimized = false
                    // A frame first, so the window is no longer minimised when it is raised.
                    withFrameNanos { }
                    window.toFront()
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
            LaunchedEffect(focused) {
                if (!focused) {
                    keys.clear()
                    fullScreenKey.clear()
                }
            }
            ScoreboardScreen(viewModel, platform)
        }
    }
    // The hold lasts until the app ends, which this line never comes before.
    Reference.reachabilityFence(oneScoreboard)
}
