package io.github.iirorantanen.hemascoreboard

import android.annotation.SuppressLint
import android.os.Bundle
import android.os.Vibrator
import android.view.KeyEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.iirorantanen.hemascoreboard.bout.ClickerKey
import io.github.iirorantanen.hemascoreboard.bout.Fencer
import io.github.iirorantanen.hemascoreboard.bout.RefereeAction
import io.github.iirorantanen.hemascoreboard.bout.TimerKey
import io.github.iirorantanen.hemascoreboard.bout.VolumeButton
import io.github.iirorantanen.hemascoreboard.bout.actionFor
import io.github.iirorantanen.hemascoreboard.bout.fencerFor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: ScoreboardViewModel by viewModels {
        viewModelFactory {
            initializer {
                ScoreboardViewModel(
                    BoutStorage(getPreferences(MODE_PRIVATE)),
                    applicationContext.getSystemService(Vibrator::class.java),
                    JudgeLink(applicationContext),
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The referee watches the fencers, not the display: it must not dim or lock while the scoreboard is in front.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            val bout = viewModel.bout
            // While judging, this device's own bout waits untouched, its bout timer with it. An injury break counts on frames too.
            val running = (bout.timerRunning || viewModel.injuryBreak != null) && viewModel.judges.judging == null
            LaunchedEffect(running) {
                if (!running) {
                    viewModel.stopFrames()
                    return@LaunchedEffect
                }
                // Frame times are the clock: each frame tells the Scoreboard how long the last one took. A rotation
                // cancels this loop without stopping the frames, so the new activity's first frame counts the rotation.
                while (true) viewModel.frame(withFrameNanos { it })
            }
            Screen(
                bout,
                viewModel.flash,
                viewModel.announcement,
                viewModel::handle,
                KeptResults(viewModel.results, viewModel::deleteResult, viewModel::deleteAllResults),
                PoolControl(viewModel.pools, viewModel.tournament, viewModel.canRecordScore, viewModel::startPool, viewModel::openPoolBout, viewModel::deleteRecordedScore, viewModel.nextBoutName, viewModel.recordScoreName, viewModel.onDeckText, viewModel::questionText, viewModel::confirm, viewModel::rename, viewModel.needsWinnerText, viewModel::openEliminationBout, viewModel.namesFixed, viewModel.settingsFixed, viewModel.settingsNote, viewModel.withdrawalAsked, viewModel::answerWithdrawal, viewModel::handOver, viewModel::takeBack, viewModel::addSharedPool, viewModel::sharedPoolReading, viewModel::handBack, viewModel.tableOrders, viewModel.tableOrder, viewModel.customTableOrders, viewModel::chooseTableOrder, viewModel::saveTableOrder, viewModel::deleteTableOrder, viewModel::tableOrderNameProblem),
                viewModel.judges,
                InjuryBreak(viewModel.injuryBreak, viewModel::startInjuryBreak, viewModel::endInjuryBreak),
            )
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
        return fencer.takeIf { viewModel.judges.judging == null }
    }

    // The keys down that went on unhandled, by their key code, so that their release goes on unhandled too.
    private val passed = mutableSetOf<Int>()

    // The keys reach the bout before the views, so that while the clicker keys score Compose does not also move the focus.
    // Activity.dispatchKeyEvent is public; lint flags it only because androidx.core's ComponentActivity restricts its override.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean = (timerKey(event.keyCode)?.let { time(it, event) } ?: score(event)) || super.dispatchKeyEvent(event)

    private fun timerKey(keyCode: Int) = when (keyCode) {
        KeyEvent.KEYCODE_F5 -> TimerKey.F5
        KeyEvent.KEYCODE_ESCAPE -> TimerKey.ESCAPE
        KeyEvent.KEYCODE_B -> TimerKey.B
        KeyEvent.KEYCODE_PERIOD -> TimerKey.FULL_STOP
        else -> null
    }

    /**
     * Starts and pauses the bout timer with a timer key as a tap on it does, once, when the key goes down, and says whether
     * it took the key: while the bout rules have it work and this device does not judge, its repeats and release too.
     * Unhandled, Escape goes back. Android keeps no event of these keys on leaving touch mode, as they move no focus.
     */
    private fun time(key: TimerKey, event: KeyEvent): Boolean {
        val action = viewModel.bout.actionFor(key, event.isCtrlPressed || event.isAltPressed || event.isMetaPressed)
        if (action == null || viewModel.judges.judging != null) return false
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
        viewModel.judges.returnToForeground()
        viewModel.returnToForeground()
    }

    override fun onStop() {
        super.onStop()
        // A rotation also stops the activity, and must not pause the bout timer.
        if (!isChangingConfigurations) viewModel.leaveForeground()
    }
}
