package io.github.iirorantanen.hemascorepad

import android.annotation.SuppressLint
import android.app.Presentation
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.SystemClock
import android.os.Vibrator
import android.view.KeyEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.iirorantanen.hemascorepad.bout.ClickerKey
import io.github.iirorantanen.hemascorepad.bout.Fencer
import io.github.iirorantanen.hemascorepad.bout.RefereeAction
import io.github.iirorantanen.hemascorepad.bout.TapKey
import io.github.iirorantanen.hemascorepad.bout.VolumeButton
import io.github.iirorantanen.hemascorepad.bout.actionFor
import io.github.iirorantanen.hemascorepad.bout.fencerFor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: ScoreboardViewModel by viewModels {
        viewModelFactory {
            initializer {
                ScoreboardViewModel(
                    BoutStorage(getPreferences(MODE_PRIVATE)),
                    AndroidEffects(applicationContext.getSystemService(Vibrator::class.java)),
                    JudgeLink(applicationContext, platform.onTv),
                    SystemClock::elapsedRealtimeNanos,
                )
            }
        }
    }

    private val spectatorWindowSwitch: SpectatorWindowSwitch by viewModels()

    private val platform by lazy { AndroidPlatform(this, spectatorWindowSwitch.on) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The referee watches the fencers, not the display: it must not dim or lock while the scoreboard is in front.
        if (!platform.onTv) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            val judging = viewModel.judges?.judging
            // A TV stays on only while it follows a bout: on the list its own screen saver may start.
            if (platform.onTv) LocalView.current.keepScreenOn = judging?.disconnected == false
            // A spectator's display has no Leave while connected, nor has Film a bout: Back leaves.
            BackHandler(enabled = judging?.spectating == true) { viewModel.judges?.leave() }
            ClearOfTheEdges { ScoreboardScreen(viewModel, platform) }
            SpectatorWindow(platform)
        }
    }

    /** The [content], on a TV on black and clear of the 5% of the picture at each edge that a TV can crop. */
    @Composable
    private fun ClearOfTheEdges(content: @Composable () -> Unit) {
        if (!platform.onTv) return content()
        val picture = LocalConfiguration.current
        Box(Modifier.fillMaxSize().background(Color.Black).padding((picture.screenWidthDp / 20f).dp, (picture.screenHeightDp / 20f).dp)) { content() }
    }

    /**
     * The spectator window (`GLOSSARY.md`): while its switch is on, the bout, or between a tournament's bouts the
     * tournament view, with no controls on the [platform]'s second screen, followed as displays connect and
     * disconnect. It takes no key and no focus, and a screen reader on the phone hears nothing of it. It closes with the
     * activity, so a rotation redraws it, and leaving the foreground leaves it showing.
     */
    @Composable
    private fun SpectatorWindow(platform: AndroidPlatform) {
        DisposableEffect(Unit) {
            val displays = getSystemService(DisplayManager::class.java)
            val findSecondScreen = { platform.secondScreen = displays.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).firstOrNull() }
            val listener = object : DisplayManager.DisplayListener {
                override fun onDisplayAdded(displayId: Int) = findSecondScreen()

                override fun onDisplayRemoved(displayId: Int) = findSecondScreen()

                override fun onDisplayChanged(displayId: Int) = Unit
            }
            findSecondScreen()
            displays.registerDisplayListener(listener, null)
            onDispose { displays.unregisterDisplayListener(listener) }
        }
        // On older Android a presentation cancels itself when its display changes size or density: it opens again at the new one.
        var cancelled by remember { mutableIntStateOf(0) }
        val display = platform.secondScreen.takeIf { platform.spectatorWindowSwitch.value } ?: return
        DisposableEffect(display.displayId, cancelled) {
            val activity = this@MainActivity
            val presentation = Presentation(activity, display)
            presentation.window?.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            presentation.setContentView(
                ComposeView(presentation.context).apply {
                    // An id of its own, so its saved state does not take the key of the phone's display.
                    id = View.generateViewId()
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    setViewTreeLifecycleOwner(activity)
                    setViewTreeSavedStateRegistryOwner(activity)
                    setContent { ScoreboardScreen(viewModel, platform, spectatorWindow = true) }
                },
            )
            presentation.setOnCancelListener { cancelled++ }
            presentation.show()
            onDispose { presentation.dismiss() }
        }
    }

    // The hold of each volume button or clicker key that is down, by its key code, waiting to deduct. A key mirrors its
    // half: a press awards on release, and a hold deducts when Android's long-press time is reached, the hold time of the half.
    private val holds = mutableMapOf<Int, Job>()

    private fun clickerKey(keyCode: Int) = when (keyCode) {
        KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_DPAD_LEFT -> ClickerKey.LEFT
        KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT -> ClickerKey.RIGHT
        else -> null
    }

    /**
     * The fencer the bout rules give the volume button or clicker key at the moment, or null while it does not score, as
     * while judging. A clicker key pressed with Ctrl, Alt, Meta or Shift keeps its usual meaning.
     */
    @Suppress("DEPRECATION") // Activity.getDisplay needs API 30.
    private fun fencer(event: KeyEvent): Fencer? {
        val bout = viewModel.bout
        val fencer = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> bout.fencerFor(VolumeButton.UP, windowManager.defaultDisplay.rotation)
            KeyEvent.KEYCODE_VOLUME_DOWN -> bout.fencerFor(VolumeButton.DOWN, windowManager.defaultDisplay.rotation)
            else -> clickerKey(event.keyCode)?.takeIf { event.hasNoModifiers() }?.let(bout::fencerFor)
        }
        return fencer.takeIf { viewModel.judges?.judging == null }
    }

    // The keys down that went on unhandled, by their key code, so that their release goes on unhandled too.
    private val passed = mutableSetOf<Int>()

    // The keys reach the bout before the views, so that while the clicker keys score Compose does not also move the focus.
    // Activity.dispatchKeyEvent is public; lint flags it only because androidx.core's ComponentActivity restricts its override.
    // On a TV no key reaches this device's own bout, which never shows there, whatever its saved settings say.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean = !platform.onTv && (tapKey(event.keyCode)?.let { tap(it, event) } ?: score(event)) || super.dispatchKeyEvent(event)

    private fun tapKey(keyCode: Int) = when (keyCode) {
        KeyEvent.KEYCODE_F5 -> TapKey.F5
        KeyEvent.KEYCODE_ESCAPE -> TapKey.ESCAPE
        KeyEvent.KEYCODE_B -> TapKey.B
        KeyEvent.KEYCODE_PERIOD -> TapKey.FULL_STOP
        KeyEvent.KEYCODE_DEL -> TapKey.BACKSPACE
        else -> null
    }

    /**
     * Acts on a tap key as a tap on its control does, once, when the key goes down, and says whether it took the key: while
     * the bout rules have it work and this device does not judge, its repeats and release too. Unhandled, Escape goes back.
     * Android keeps no event of these keys on leaving touch mode, as they move no focus.
     */
    private fun tap(key: TapKey, event: KeyEvent): Boolean {
        val action = viewModel.bout.actionFor(key, event.isCtrlPressed || event.isAltPressed || event.isMetaPressed)
        if (action == null || viewModel.judges?.judging != null) return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) viewModel.handle(action)
        return true
    }

    /**
     * Scores with a volume button or clicker key as with its half, and says whether it took the key. Unhandled, a volume
     * button changes the volume and a clicker key keeps its usual meaning. A key that scored when it went down goes on
     * scoring until it is released.
     */
    private fun score(event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        val fencer = fencer(event)
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (fencer == null && keyCode !in holds) {
                passed += keyCode
                return false
            }
            // Android repeats the event of a key held down. Only the first event starts the hold, so one hold is one
            // deduction. Leaving touch mode, Android keeps the first event of a clicker key from the app: its first
            // repeat then starts the hold, timed from when the key went down.
            if (event.repeatCount == 0 || keyCode !in holds) {
                holds[keyCode]?.cancel()
                holds[keyCode] = lifecycleScope.launch {
                    delay(ViewConfiguration.getLongPressTimeout() - (event.eventTime - event.downTime))
                    fencer(event)?.let { viewModel.handle(RefereeAction.DeductPoint(it)) }
                }
            }
            return true
        }
        if (event.action != KeyEvent.ACTION_UP) return false
        val hold = holds.remove(keyCode)
        if (passed.remove(keyCode) || hold == null && fencer == null) return false
        // A hold that is still waiting was a press, as was a clicker key whose events Android kept until its release. One
        // that has deducted awards nothing on release, and nor does the release Android makes up, cancelled, when a dialog
        // or another app comes in front with the key still down.
        if (hold?.isActive == true || hold == null && clickerKey(keyCode) != null) {
            hold?.cancel()
            if (!event.isCanceled) fencer?.let { viewModel.handle(RefereeAction.AwardPoint(it)) }
        }
        return true
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // A dialog or another app in front gets the key events from here on, the release included: a key down now does nothing.
        if (!hasFocus) {
            holds.values.forEach(Job::cancel)
            holds.clear()
            passed.clear()
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.judges?.returnToForeground()
        viewModel.returnToForeground()
    }

    override fun onStop() {
        super.onStop()
        // A rotation also stops the activity, and must not pause the bout timer.
        if (!isChangingConfigurations) viewModel.leaveForeground()
    }
}

/** The Spectator window switch, kept across a rotation and off at every launch: nothing about it is stored. */
class SpectatorWindowSwitch : ViewModel() {
    val on = mutableStateOf(false)
}
