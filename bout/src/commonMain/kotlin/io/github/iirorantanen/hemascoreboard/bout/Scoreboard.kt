package io.github.iirorantanen.hemascoreboard.bout

import kotlin.time.Clock
import kotlin.time.Duration

/**
 * Where a device keeps the bout, and the settings with it, between launches, and the results apart from them, as texts
 * only the bout module reads. A results text that cannot be read then never costs the bout.
 */
interface BoutStore {
    /** The bout text last written, or null when nothing has been written. */
    fun read(): String?

    fun write(text: String)

    /** The results text last written, or null when nothing has been written. */
    fun readResults(): String?

    fun writeResults(text: String)
}

/**
 * What the referee operates: keeps the current bout, brings it back paused at the next launch, remembers the settings,
 * keeps the results and passes each signal on as the bout gives it. [clock] gives the date and time a result is kept.
 * Every change to the bout starts with a call here, so the returned bout is all a screen needs to draw.
 */
class Scoreboard(private val store: BoutStore, private val clock: Clock = Clock.System, private val giveSignal: (Signal) -> Unit) {
    var bout: BoutState = store.read()?.let { BoutState.fromText(it) ?: BoutState.newBoutFromText(it) } ?: BoutState()
        private set

    /**
     * The results kept, newest first. Read from the store each time, as is every change to them, so a browser tab
     * neither drops a result another tab kept nor brings back one it deleted.
     */
    val results: List<Result> get() = resultsFromText(store.readResults())

    fun handle(action: RefereeAction): BoutState {
        if (action == RefereeAction.NewBout && bout.begun) store.writeResults((listOf(bout.result(clock.now())) + results).take(MOST_RESULTS).toText())
        return keep(bout.handle(action))
    }

    /** Deletes [result], once. */
    fun deleteResult(result: Result) {
        val results = results.toMutableList()
        if (results.remove(result)) store.writeResults(results.toText())
    }

    fun deleteAllResults() = store.writeResults("")

    /** Time has passed. The Scoreboard never reads a clock; the caller says how much. */
    fun elapse(elapsed: Duration): BoutState = bout.elapse(elapsed).let { update ->
        // A running bout timer changes the bout every frame. Saving it once a second is enough:
        // a scoreboard that dies without leaving the foreground brings the bout back at most a second behind.
        val countingWithinASecond = update.state.timerRunning &&
            update.state.timeRemaining.inWholeSeconds == bout.timeRemaining.inWholeSeconds
        keep(update, save = !countingWithinASecond)
    }

    /** The scoreboard is no longer in front of the referee: the bout timer pauses, so the time away is not counted. */
    fun leaveForeground(): BoutState = if (bout.timerRunning) handle(RefereeAction.ToggleTimer) else bout

    private fun keep(update: BoutUpdate, save: Boolean = true): BoutState {
        // Saved as it changes, unless the caller holds the save back, so the next launch brings it back.
        if (save && update.state != bout) store.write(update.state.toText())
        bout = update.state
        update.signals.forEach(giveSignal)
        return bout
    }
}
