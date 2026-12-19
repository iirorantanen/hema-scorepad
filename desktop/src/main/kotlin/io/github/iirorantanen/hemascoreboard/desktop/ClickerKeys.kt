package io.github.iirorantanen.hemascoreboard.desktop

import io.github.iirorantanen.hemascoreboard.bout.BoutState
import io.github.iirorantanen.hemascoreboard.bout.ClickerKey
import io.github.iirorantanen.hemascoreboard.bout.RefereeAction
import io.github.iirorantanen.hemascoreboard.bout.TimerKey
import io.github.iirorantanen.hemascoreboard.bout.actionFor
import io.github.iirorantanen.hemascoreboard.bout.fencerFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// How long a release waits for the press that makes it a repeat. On Linux a held key repeats as a release and a press at
// the same moment; a real release is followed by nothing.
internal const val REPEAT_MILLIS = 20L

/**
 * Has the Clicker's keys act on a computer as the bout rules say. A scoring key mirrors its half: a press awards on
 * release, and a hold deducts once when [holdMillis], the hold time of the half, is reached. A timer key, Backspace
 * included, acts once, when it goes down. Each function says whether the scoreboard took the key: while [dialogOpen],
 * or with a modifier held, a key keeps its usual meaning. A key that was taken when it went down is taken until it is
 * released.
 */
class ClickerKeys(
    private val scope: CoroutineScope,
    private val holdMillis: Long,
    private val bout: () -> BoutState,
    private val dialogOpen: () -> Boolean,
    private val handle: (RefereeAction) -> Unit,
) {
    // Each key the scoreboard took that is down, with its hold while that waits to deduct; each key down that it passed on;
    // and each release waiting to be seen as real.
    private val holds = mutableMapOf<Any, Job?>()
    private val passed = mutableSetOf<Any>()
    private val releases = mutableMapOf<Any, Job>()

    private fun fencer(key: ClickerKey) = bout().fencerFor(key).takeUnless { dialogOpen() }

    /**
     * For a press of a key that is already down, a repeat, whether the scoreboard took the key when it went down, or
     * null for a key that was up. A repeat changes nothing: a key passed on to close a dialog does not go on to score.
     */
    private fun repeatOf(key: Any): Boolean? {
        releases.remove(key)?.cancel()
        return if (key in holds) {
            true
        } else if (key in passed) {
            false
        } else {
            null
        }
    }

    private fun pass(key: Any): Boolean {
        passed += key
        return false
    }

    fun down(key: ClickerKey, modified: Boolean): Boolean {
        repeatOf(key)?.let { return it }
        if (modified || fencer(key) == null) return pass(key)
        holds[key] = scope.launch {
            delay(holdMillis)
            holds[key] = null
            fencer(key)?.let { handle(RefereeAction.DeductPoint(it)) }
        }
        return true
    }

    /** [modified] is whether Ctrl, Alt or Meta is held: Shift changes nothing. */
    fun down(key: TimerKey, modified: Boolean): Boolean {
        repeatOf(key)?.let { return it }
        val action = bout().actionFor(key, modified).takeUnless { dialogOpen() } ?: return pass(key)
        holds[key] = null
        handle(action)
        return true
    }

    fun up(key: Any): Boolean {
        val taken = key in holds
        if (!taken && key !in passed) return false
        releases[key] = scope.launch {
            delay(REPEAT_MILLIS)
            releases -= key
            passed -= key
            // A hold still waiting was a press. One that has deducted awards nothing on release, and nor does a timer key.
            holds.remove(key)?.let { hold ->
                hold.cancel()
                (key as? ClickerKey)?.let(::fencer)?.let { handle(RefereeAction.AwardPoint(it)) }
            }
        }
        return taken
    }

    /** Another window in front gets the release: a key down now does nothing. */
    fun clear() {
        (holds.values.filterNotNull() + releases.values).forEach(Job::cancel)
        holds.clear()
        passed.clear()
        releases.clear()
    }
}
