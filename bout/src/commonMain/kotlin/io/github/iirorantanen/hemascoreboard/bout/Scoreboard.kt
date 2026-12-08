package io.github.iirorantanen.hemascoreboard.bout

import kotlin.time.Clock
import kotlin.time.Duration

/**
 * Where a device keeps the bout, and the settings with it, between launches, and the results and the pool apart from
 * them, as texts only the bout module reads. A results or pool text that cannot be read then never costs the bout.
 */
interface BoutStore {
    /** The bout text last written, or null when nothing has been written. */
    fun read(): String?

    fun write(text: String)

    /** The results text last written, or null when nothing has been written. */
    fun readResults(): String?

    fun writeResults(text: String)

    /** The pool text last written, or null when nothing has been written. */
    fun readPool(): String?

    fun writePool(text: String)
}

/**
 * What the referee operates: keeps the current bout, brings it back paused at the next launch, remembers the settings,
 * keeps the results and the pool, and passes each signal on as the bout gives it. [clock] gives the date and time a result is kept.
 * [announce] gets each announcement, also one in the words of the one before. Every change to the bout starts with a call
 * here, so the returned bout is all a screen needs to draw.
 */
class Scoreboard(
    private val store: BoutStore,
    private val clock: Clock = Clock.System,
    private val announce: (String) -> Unit = {},
    private val giveSignal: (Signal) -> Unit,
) {
    // Only a scoreboard with nothing saved starts in simple mode: settings that do not read were a referee's own.
    var bout: BoutState = when (val text = store.read()) {
        null -> BoutState(nextSettings = Settings(simpleModeOn = true))
        else -> BoutState.fromText(text) ?: BoutState.newBoutFromText(text) ?: BoutState()
    }
        private set

    /**
     * The results kept, newest first. Read from the store each time, as is every change to them, so a browser tab
     * neither drops a result another tab kept nor brings back one it deleted.
     */
    val results: List<Result> get() = resultsFromText(store.readResults())

    /**
     * The place in the pool's order of the pool bout on this scoreboard, or null. Each browser tab keeps its own, so a
     * tab never records its bout as the pair another tab opened. At launch, while the stored pool has a bout on the
     * scoreboard, it is the pair whose names the bout has: another tab may have stored the pool last.
     */
    private var onScoreboard: Int? = poolFromText(store.readPool())?.let { pool ->
        pool.onScoreboard?.let { pool.order.indexOf(bout.names) }?.takeIf { it >= 0 }
    }

    // The pool text last written, for a store that keeps nothing, as a browser with site data blocked: the pool then lasts while the page does.
    private var poolText: String? = null

    /**
     * The pool open, or null. Kept on the device until it ends, and read from the store each time, as is every change
     * to it, so a browser tab neither drops a score another tab recorded nor keeps a pool another tab ended. Its bout on
     * the scoreboard is this scoreboard's, while the bout still has that pair's names and has counted since it opened.
     */
    val pool: Pool?
        get() = poolFromText(store.readPool() ?: poolText)?.let { pool ->
            // A bout another tab's withdrawal left not counted stays a plain bout from then on, also after a return.
            onScoreboard = onScoreboard?.takeIf { pool.order.getOrNull(it) != bout.names || pool.counts(it) }
            pool.copy(onScoreboard = onScoreboard?.takeIf { pool.order.getOrNull(it) == bout.names })
        }

    private fun keepPool(pool: Pool?) {
        onScoreboard = pool?.onScoreboard
        val text = pool?.toText().orEmpty()
        poolText = text
        store.writePool(text)
    }

    fun handle(action: RefereeAction): BoutState {
        val pool = pool
        // While a pool is open its bouts keep the settings of its start, and a pool bout's names come from the pool.
        val allowed = when {
            pool == null -> action
            action is RefereeAction.ChangeSettings -> RefereeAction.ChangeSettings(pool.fixed(action.settings))
            action is RefereeAction.SaveRuleset || action is RefereeAction.DeleteRuleset -> return bout
            action is RefereeAction.NameFencer && pool.onScoreboard != null -> return bout
            else -> action
        }
        if (action == RefereeAction.NewBout) {
            if (bout.begun) store.writeResults((listOf(bout.result(clock.now())) + results).take(MOST_RESULTS).toText())
            if (pool?.onScoreboard != null) keepPool(pool.copy(onScoreboard = null))
        }
        val before = bout
        val update = before.handle(allowed)
        keep(update)
        before.announcement(allowed, update)?.let(announce)
        return bout
    }

    /** Starts a pool of [names] as entered, when no pool is open and [poolNamesProblem] finds none, with a copy of the settings for the next new bout. */
    fun startPool(names: List<String>) {
        if (pool == null && poolNamesProblem(names) == null) keepPool(Pool(names.map { cleanedName(it)!! }, bout.nextSettings))
    }

    /**
     * Replaces the bout on the scoreboard with the bout at [place] in the pool's order, as a confirmed New bout does, with
     * its fencers' names, while that bout [Pool.counts].
     */
    fun openPoolBout(place: Int): BoutState {
        val pool = pool ?: return bout
        // Checked before the bout on the scoreboard is replaced.
        val opened = pool.order.getOrNull(place)?.takeIf { pool.counts(place) } ?: return bout
        handle(RefereeAction.NewBout)
        opened.forEach { (fencer, name) -> handle(RefereeAction.NameFencer(fencer, name)) }
        keepPool(pool.copy(onScoreboard = place))
        return bout
    }

    /**
     * Stores the score of the pool bout on the scoreboard, once it has begun, and whether it ended at the double limit,
     * in place of any recorded before.
     */
    fun recordScore() {
        val pool = pool ?: return
        val place = pool.onScoreboard ?: return
        if (bout.begun) {
            keepPool(
                pool.copy(
                    scores = pool.scores + (place to Fencer.entries.associateWith(bout::score)),
                    lostByBoth = if (bout.reachedDoubleLimit) pool.lostByBoth + place else pool.lostByBoth - place,
                ),
            )
        }
    }

    /** Next bout: records the score of the pool bout on the scoreboard, then opens the pool's [Pool.nextBout], or does nothing when there is none. */
    fun nextBout(): BoutState {
        val next = pool?.nextBout(bout.begun) ?: return bout
        recordScore()
        return openPoolBout(next)
    }

    /**
     * Withdraws [name] from the pool, while [Pool.canWithdraw]. A pool bout of theirs on the scoreboard stays as a plain
     * bout, with its names and score, as New bout leaves one.
     */
    fun withdraw(name: String) {
        val pool = pool ?: return
        if (name in pool.names && name !in pool.withdrawn && pool.canWithdraw) {
            keepPool(pool.copy(withdrawn = pool.withdrawn + name, onScoreboard = pool.onScoreboard?.takeIf { name !in pool.order[it].values }))
        }
    }

    /** Returns the withdrawn [name] to the pool: their bouts count and open as before the withdrawal. */
    fun returnToPool(name: String) {
        val pool = pool ?: return
        if (name in pool.withdrawn) keepPool(pool.copy(withdrawn = pool.withdrawn - name))
    }

    /** Clears the pool from the device. The bout on the scoreboard stays. */
    fun endPool() = keepPool(null)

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
            update.state.timeRemaining.secondsUp == bout.timeRemaining.secondsUp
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
