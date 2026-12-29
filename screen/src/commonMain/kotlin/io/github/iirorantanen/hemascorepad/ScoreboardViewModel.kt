package io.github.iirorantanen.hemascorepad

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.iirorantanen.hemascorepad.bout.BoutStore
import io.github.iirorantanen.hemascorepad.bout.Question
import io.github.iirorantanen.hemascorepad.bout.QuestionText
import io.github.iirorantanen.hemascorepad.bout.RefereeAction
import io.github.iirorantanen.hemascorepad.bout.Result
import io.github.iirorantanen.hemascorepad.bout.Role
import io.github.iirorantanen.hemascorepad.bout.Scoreboard
import io.github.iirorantanen.hemascorepad.bout.Settings
import io.github.iirorantanen.hemascorepad.bout.Signal
import io.github.iirorantanen.hemascorepad.bout.SignalQueue
import io.github.iirorantanen.hemascorepad.bout.TableOrder
import io.github.iirorantanen.hemascorepad.bout.needsWinnerText
import io.github.iirorantanen.hemascorepad.bout.nextBoutName
import io.github.iirorantanen.hemascorepad.bout.onDeckText
import io.github.iirorantanen.hemascorepad.bout.onScoreboardText
import io.github.iirorantanen.hemascorepad.bout.recordScoreName
import io.github.iirorantanen.hemascorepad.bout.sharedPoolKey
import io.github.iirorantanen.hemascorepad.bout.text
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.nanoseconds

/**
 * Holds the Scoreboard, the signal player and the link to judges, so the bout, the signals still waiting to play and the link survive rotation.
 * On Android this outlives the activity: the [effects] and the link must come from the application context, and the store must not hold the activity.
 * [judges] is null in a version with no link, as the desktop app. [clock] reads, in nanoseconds, a clock that also counts while the device sleeps.
 */
class ScoreboardViewModel(store: BoutStore, effects: DeviceEffects, val judges: Link<*>?, private val clock: () -> Long) : ViewModel() {
    // Queued, so signals given close together play one after another. The wake starts the player when a signal plays at once.
    private val signals = SignalQueue()
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private val scoreboard = Scoreboard(store, announce = { announcement = if (announcement == it) "$it " else it }) {
        if (signals.give(it)) wake.trySend(Unit)
    }

    /**
     * The last announcement, for the Screen's live region. The same words twice in a row differ by a trailing no-break
     * space, so the live region changes and a screen reader says them again.
     */
    var announcement by mutableStateOf("")
        private set

    /** The bout the Scoreboard holds, as Compose state so the Screen redraws when it changes. */
    var bout by mutableStateOf(scoreboard.bout)
        private set

    /** The results the Scoreboard keeps, newest first, as Compose state so Results redraws when they change. */
    var results by mutableStateOf(scoreboard.results)
        private set

    /** The pools the Scoreboard holds, as Compose state so the pool redraws when it changes. */
    var pools by mutableStateOf(scoreboard.pools)
        private set

    /** The tournament the Scoreboard holds, or null, as Compose state so its ranking redraws when it changes. */
    var tournament by mutableStateOf(scoreboard.tournament)
        private set

    /** Whether Record score is offered, as Compose state. Only a referee action changes it, and each one redraws the pools. */
    var canRecordScore by mutableStateOf(scoreboard.canRecordScore)
        private set

    /** The line saying the elimination bout on the scoreboard needs a winner before Record score, or null, as Compose state. */
    var needsWinnerText by mutableStateOf(scoreboard.needsWinnerText())
        private set

    /** Whether Start extra time is offered, as Compose state. */
    var canStartExtraTime by mutableStateOf(scoreboard.canStartExtraTime)
        private set

    /** Whether the fencers' names are fixed, as for a pool or elimination bout on the scoreboard, as Compose state. */
    var namesFixed by mutableStateOf(scoreboard.namesFixed)
        private set

    /** Whether a pool or tournament fixes the settings of its start, as Compose state. */
    var settingsFixed by mutableStateOf(scoreboard.settingsFixed)
        private set

    /** The note under the Bout heading of the settings, or null, as Compose state. */
    var settingsNote by mutableStateOf(scoreboard.settingsNote)
        private set

    /** The fencer Record or Next bout asks whether to withdraw, or null, as Compose state. */
    var withdrawalAsked by mutableStateOf(scoreboard.withdrawalAsked)
        private set

    /** Next bout's screen reader name, or null while Next bout does not show, as Compose state. */
    var nextBoutName by mutableStateOf(scoreboard.nextBoutName())
        private set

    /** Record score's screen reader name in the control bar, or null while it does not show there, as Compose state. */
    var recordScoreName by mutableStateOf(scoreboard.recordScoreName())
        private set

    /** The line naming the bout on deck below the bout timer, or null with nothing on deck, as Compose state. */
    var onDeckText by mutableStateOf(scoreboard.onDeckText())
        private set

    /** The tournament view's line naming the tournament's bout on the scoreboard, or null with none, as Compose state. */
    var onScoreboardText by mutableStateOf(scoreboard.onScoreboardText())
        private set

    /** The table orders the referee can choose, as Compose state. */
    var tableOrders by mutableStateOf(scoreboard.tableOrders)
        private set

    /** The table order of the pool or tournament open, or the one chosen for the next, as Compose state. */
    var tableOrder by mutableStateOf(scoreboard.tableOrder)
        private set

    /** The custom table orders the referee saved, as Compose state. */
    var customTableOrders by mutableStateOf(scoreboard.customTableOrders)
        private set

    /** The role chosen for the pool or tournament open, or null, as Compose state. */
    var role by mutableStateOf(scoreboard.role)
        private set

    /** The settings the elimination is fenced under, chosen until it starts, or null with no tournament open, as Compose state. */
    var eliminationSettings by mutableStateOf(scoreboard.eliminationSettings)
        private set

    private fun drawPools() {
        role = scoreboard.role
        eliminationSettings = scoreboard.eliminationSettings
        tableOrders = scoreboard.tableOrders
        tableOrder = scoreboard.tableOrder
        customTableOrders = scoreboard.customTableOrders
        nextBoutName = scoreboard.nextBoutName()
        recordScoreName = scoreboard.recordScoreName()
        onDeckText = scoreboard.onDeckText()
        onScoreboardText = scoreboard.onScoreboardText()
        pools = scoreboard.pools
        tournament = scoreboard.tournament
        canRecordScore = scoreboard.canRecordScore
        needsWinnerText = scoreboard.needsWinnerText()
        canStartExtraTime = scoreboard.canStartExtraTime
        namesFixed = scoreboard.namesFixed
        settingsFixed = scoreboard.settingsFixed
        settingsNote = scoreboard.settingsNote
        withdrawalAsked = scoreboard.withdrawalAsked
    }

    /** The signal whose flash shows on the display at the moment, or null. */
    var flash by mutableStateOf<Signal?>(null)
        private set

    init {
        viewModelScope.launch { play(signals, wake, effects, { bout.settings.flashOn }, { bout.settings.soundOn }) { flash = it } }
        // Judges only under a ruleset with hits: choosing one without, or simple mode, switches Judges off at once, also during
        // a bout. Simple mode switches Spectators off too.
        if (judges != null) {
            viewModelScope.launch {
                // The "On deck" line and the tournament can change with the bout unchanged, as when a recorded score is deleted.
                snapshotFlow { Triple(bout, onDeckText, tournament) }.collect { (bout, onDeck, tournament) ->
                    if (!bout.judgesCanConnect) judges.stopHosting()
                    if (!bout.spectatorsCanConnect) judges.stopSpectators()
                    judges.publish(bout, onDeck, tournament)
                }
            }
            // The tournament this scoreboard hosts for others, and the pool it has of one it joined. In simple mode, which hides
            // Pool, it leaves a tournament it has no pool of.
            viewModelScope.launch {
                snapshotFlow { Triple(pools, tournament, bout.nextSettings.simpleModeOn) }.collect { (pools, tournament, simpleModeOn) ->
                    judges.follow(tournament)
                    judges.holdPool(scoreboard.sharedPoolKey, scoreboard.handBack(), scoreboard.role)
                    if (simpleModeOn && pools.isEmpty()) judges.leaveTournament()
                }
            }
            judges.onPool = { text, role ->
                addSharedPool(text, role)
                scoreboard.sharedPoolKey
            }
            // No bout, signal or question of this scoreboard changes with a pool that comes back.
            judges.onReturned = { pool, text ->
                scoreboard.takeReturned(pool, text)
                drawPools()
            }
            judges.onEnded = ::takeBack
            judges.onJudges = { handle(RefereeAction.ConnectJudges(it)) }
            judges.onCall = { judge, text -> handle(RefereeAction.SendCall(judge, text)) }
        }
    }

    /** The time passed on the timer, or null while it is not running, as Compose state. */
    var timer by mutableStateOf(scoreboard.timer)
        private set

    fun startTimer() {
        scoreboard.startTimer()
        timer = scoreboard.timer
    }

    fun stopTimer() {
        scoreboard.stopTimer()
        timer = null
        if (!bout.timerRunning) stopFrames()
    }

    fun handle(action: RefereeAction) {
        bout = scoreboard.handle(action)
        if (!bout.timerRunning && timer == null) stopFrames()
        if (action == RefereeAction.NewBout) results = scoreboard.results
        drawPools()
    }

    fun startPool(names: List<String>, pools: Int, role: Role?) {
        scoreboard.startPool(names, pools, role)
        drawPools()
    }

    fun changeRole(role: Role) {
        scoreboard.changeRole(role)
        drawPools()
    }

    fun chooseEliminationSettings(settings: Settings) {
        scoreboard.chooseEliminationSettings(settings)
        drawPools()
    }

    fun chooseTableOrder(order: TableOrder) {
        scoreboard.chooseTableOrder(order)
        drawPools()
    }

    fun saveTableOrder(order: TableOrder, replacing: TableOrder?) {
        scoreboard.saveTableOrder(order, replacing)
        drawPools()
    }

    fun deleteTableOrder(order: TableOrder) {
        scoreboard.deleteTableOrder(order)
        drawPools()
    }

    fun tableOrderNameProblem(name: String, editing: TableOrder?): String? = scoreboard.tableOrderNameProblem(name, editing)

    fun sharedTableOrderReading(text: String) = scoreboard.sharedTableOrderReading(text)

    fun addSharedTableOrder(text: String) {
        scoreboard.addSharedTableOrder(text)
        drawPools()
    }

    fun openPoolBout(place: Int, pool: Int) {
        bout = scoreboard.openPoolBout(place, pool)
        results = scoreboard.results
        drawPools()
    }

    fun openEliminationBout(place: Int) {
        bout = scoreboard.openEliminationBout(place)
        results = scoreboard.results
        drawPools()
    }

    fun startExtraTime() {
        bout = scoreboard.startExtraTime()
        drawPools()
    }

    /** The words of [question], or null while it no longer applies. */
    fun questionText(question: Question): QuestionText? = scoreboard.text(question, scoresNotSent = judges?.joined?.scoresSent == false)

    fun confirm(question: Question) {
        // Next bout opens a bout and keeps a result, and End of a shared pool brings back the referee's own settings.
        bout = scoreboard.confirm(question)
        results = scoreboard.results
        drawPools()
    }

    fun deleteRecordedScore(place: Int, pool: Int) {
        scoreboard.deleteRecordedScore(place, pool)
        drawPools()
    }

    fun answerWithdrawal(withdraw: Boolean) {
        bout = scoreboard.answerWithdrawal(withdraw)
        results = scoreboard.results
        drawPools()
    }

    fun handOver(pool: Int): String? = scoreboard.handOver(pool).also { drawPools() }

    /** Hands the [pool]th pool over to the joined scoreboard of [number], while it can be given one. */
    fun handOverTo(pool: Int, number: Int) {
        if (judges != null && number in judges.scoreboards.free) handOver(pool)?.let { judges.give(number, pool, it) }
    }

    fun takeBack(pool: Int) {
        scoreboard.takeBack(pool)
        drawPools()
    }

    fun handBack(): String? = scoreboard.handBack()

    fun sharedPoolReading(text: String) = scoreboard.sharedPoolReading(text)

    fun addSharedPool(text: String, role: Role?) {
        scoreboard.addSharedPool(text, role)
        // The bout takes the shared pool's settings.
        bout = scoreboard.bout
        drawPools()
    }

    fun rename(from: List<String>, names: List<String>) {
        scoreboard.rename(from, names)
        bout = scoreboard.bout
        drawPools()
    }

    fun deleteResult(result: Result) {
        scoreboard.deleteResult(result)
        results = scoreboard.results
    }

    fun deleteAllResults() {
        scoreboard.deleteAllResults()
        results = scoreboard.results
    }

    fun leaveForeground() {
        bout = scoreboard.leaveForeground()
        // A timer stopped before it counted leaves the bout not begun, which changes the note under Bout and hides Next bout.
        drawPools()
        judges?.leaveForeground()
        stopFrames()
        if (timer != null) awayFrom = clock()
    }

    // When the scoreboard left the foreground while the timer ran, or null. On the clock that counts deep sleep too,
    // since no frame counts while away and the time away counts on the timer.
    private var awayFrom: Long? = null

    /** The scoreboard is in front again: the time away counts on the timer. */
    fun returnToForeground() {
        awayFrom?.let {
            bout = scoreboard.elapse((clock() - it).nanoseconds)
            timer = scoreboard.timer
        }
        awayFrom = null
    }

    // The time of the last frame of the bout timer or the timer, kept here so that the time a rotation takes to
    // recreate the activity is counted. Null while neither runs, so a paused stretch is never counted.
    private var lastFrame: Long? = null

    /** Tells the Scoreboard how long has passed since the last frame the bout timer or the timer ran in. Frame times come from a monotonic clock. */
    fun frame(nanos: Long) {
        // Away while the timer runs, the time is counted on coming back: Android sends no frame then, and a computer does.
        if (awayFrom != null) return
        lastFrame?.let {
            val ran = bout.timerRunning
            bout = scoreboard.elapse((nanos - it).nanoseconds)
            timer = scoreboard.timer
            // A bout timer that runs out while Pool is open brings Start extra time.
            if (ran && !bout.timerRunning) canStartExtraTime = scoreboard.canStartExtraTime
        }
        lastFrame = nanos.takeIf { bout.timerRunning || timer != null }
    }

    fun stopFrames() {
        lastFrame = null
    }

    override fun onCleared() {
        judges?.end()
    }
}

/**
 * Draws the Scoreboard the [viewModel] holds, in the version of the scoreboard that is the [platform], and tells the view
 * model of each frame while the bout timer or the timer runs. The [spectatorWindow] tells it of none, so no
 * frame counts twice.
 */
@Composable
fun ScoreboardScreen(viewModel: ScoreboardViewModel, platform: Platform, spectatorWindow: Boolean = false) {
    val bout = viewModel.bout
    // While judging, this device's own bout waits untouched, its bout timer with it. The timer counts on frames too.
    val running = (bout.timerRunning || viewModel.timer != null) && viewModel.judges?.judging == null
    if (!spectatorWindow) {
        LaunchedEffect(running) {
            if (!running) {
                viewModel.stopFrames()
                return@LaunchedEffect
            }
            // Frame times are the clock: each frame tells the Scoreboard how long the last one took. On Android a rotation
            // cancels this loop without stopping the frames, so the new activity's first frame counts the rotation.
            while (true) viewModel.frame(withFrameNanos { it })
        }
    }
    Screen(
        bout,
        viewModel.flash,
        viewModel.announcement,
        viewModel::handle,
        KeptResults(viewModel.results, viewModel::deleteResult, viewModel::deleteAllResults),
        PoolControl(viewModel.pools, viewModel.tournament, viewModel.canRecordScore, viewModel::startPool, viewModel::openPoolBout, viewModel::deleteRecordedScore, viewModel.nextBoutName, viewModel.recordScoreName, viewModel.onDeckText, viewModel.onScoreboardText, viewModel::questionText, viewModel::confirm, viewModel::rename, viewModel.needsWinnerText, viewModel.canStartExtraTime, viewModel::startExtraTime, viewModel::openEliminationBout, viewModel.namesFixed, viewModel.settingsFixed, viewModel.settingsNote, viewModel.withdrawalAsked, viewModel::answerWithdrawal, viewModel::handOver, viewModel::handOverTo, viewModel::takeBack, viewModel::addSharedPool, viewModel::sharedPoolReading, viewModel::handBack, viewModel.tableOrders, viewModel.tableOrder, viewModel.customTableOrders, viewModel::chooseTableOrder, viewModel::saveTableOrder, viewModel::deleteTableOrder, viewModel::tableOrderNameProblem, viewModel::sharedTableOrderReading, viewModel::addSharedTableOrder, viewModel.role, viewModel::changeRole, viewModel.eliminationSettings, viewModel::chooseEliminationSettings),
        viewModel.judges,
        TimerControl(viewModel.timer, viewModel::startTimer, viewModel::stopTimer),
        platform,
        spectatorWindow,
    )
}
