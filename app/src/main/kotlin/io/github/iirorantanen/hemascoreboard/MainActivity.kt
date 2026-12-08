package io.github.iirorantanen.hemascoreboard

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
import io.github.iirorantanen.hemascoreboard.bout.Fencer
import io.github.iirorantanen.hemascoreboard.bout.RefereeAction
import io.github.iirorantanen.hemascoreboard.bout.VolumeButton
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
            // While judging, this device's own bout waits untouched, its bout timer with it.
            val running = bout.timerRunning && viewModel.judges.judging == null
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
                PoolControl(viewModel.pools, viewModel.tournament, viewModel.canRecordScore, viewModel::startPool, viewModel::openPoolBout, viewModel::recordScore, viewModel::deleteRecordedScore, viewModel::endPool, viewModel::nextBout, viewModel::withdraw, viewModel::returnToPool, viewModel::rename, viewModel.needsWinner, viewModel::startElimination, viewModel::openEliminationBout, viewModel.namesFixed),
                viewModel.judges,
            )
        }
    }

    // The hold of each volume button that is down, waiting to deduct. A button mirrors its half: a press awards on
    // release, and a hold deducts when Android's long-press time is reached, the hold time of the half.
    private val holds = mutableMapOf<VolumeButton, Job>()

    private fun volumeButton(keyCode: Int) = when (keyCode) {
        KeyEvent.KEYCODE_VOLUME_UP -> VolumeButton.UP
        KeyEvent.KEYCODE_VOLUME_DOWN -> VolumeButton.DOWN
        else -> null
    }

    /** The fencer the bout rules give the volume button at the moment, or null while the volume buttons do not score, as while judging. */
    @Suppress("DEPRECATION") // Activity.getDisplay needs API 30.
    private fun fencer(button: VolumeButton): Fencer? =
        viewModel.bout.fencerFor(button, windowManager.defaultDisplay.rotation).takeIf { viewModel.judges.judging == null }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val button = volumeButton(keyCode)
        // Unhandled, a volume button changes the volume. A button that scored when it went down changes none until it is released.
        if (button == null || (fencer(button) == null && button !in holds)) return super.onKeyDown(keyCode, event)
        // Android repeats the event of a button held down. Only the first event starts the hold, so one hold is one deduction.
        if (event.repeatCount == 0) {
            holds[button]?.cancel()
            holds[button] = lifecycleScope.launch {
                delay(ViewConfiguration.getLongPressTimeout().toLong())
                fencer(button)?.let { viewModel.handle(RefereeAction.DeductPoint(it)) }
            }
        }
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val button = volumeButton(keyCode)
        val fencer = button?.let(::fencer)
        val hold = holds.remove(button)
        if (hold == null && fencer == null) return super.onKeyUp(keyCode, event)
        // A hold that is still waiting was a press. One that has deducted awards nothing on release, and nor does
        // the release Android makes up when a dialog or another app comes in front with the button still down.
        if (hold?.isActive == true) {
            hold.cancel()
            if (!event.isCanceled) fencer?.let { viewModel.handle(RefereeAction.AwardPoint(it)) }
        }
        return true
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // A dialog or another app in front gets the key events from here on, the release included: a button down now does nothing.
        if (!hasFocus) {
            holds.values.forEach(Job::cancel)
            holds.clear()
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.judges.returnToForeground()
    }

    override fun onStop() {
        super.onStop()
        // A rotation also stops the activity, and must not pause the bout timer.
        if (!isChangingConfigurations) viewModel.leaveForeground()
    }
}
