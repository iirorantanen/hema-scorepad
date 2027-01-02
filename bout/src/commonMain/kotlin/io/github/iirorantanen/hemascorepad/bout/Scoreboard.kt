package io.github.iirorantanen.hemascorepad.bout

import kotlin.time.Clock
import kotlin.time.Duration

/**
 * Where a device keeps the bout, and the settings with it, between launches, and the results, the pool or tournament and
 * the table orders apart from them, as texts only the bout module reads. A results or pool text that cannot be read then never costs the
 * bout. The pool text holds a tournament in place of a pool while one is open.
 */
interface BoutStore {
    /** The bout text last written, or null when nothing has been written. */
    fun read(): String?

    fun write(text: String)

    /** The results text last written, or null when nothing has been written. */
    fun readResults(): String?

    fun writeResults(text: String)

    /** The pool or tournament text last written, or null when nothing has been written. */
    fun readPool(): String?

    fun writePool(text: String)

    /** The table orders text last written, or null when nothing has been written. */
    fun readTableOrders(): String?

    fun writeTableOrders(text: String)
}

/** Whether Start timer can be used ([Scoreboard.startTimer]): while the bout timer is not running. */
val BoutState.startTimerAvailable: Boolean get() = !timerRunning

/** The timer's control in the point log, as it reads and as a screen reader names it. */
const val START_TIMER = "Start timer"

/** The title of the timer's dialog, and its control that closes it. */
const val TIMER_TITLE = "Timer"
const val STOP_TIMER_LABEL = "Stop timer"
const val STOP_TIMER_NAME = "Stop the timer"

/** The bout Next bout opens ([Scoreboard.nextBoutAt]): a bout of a pool, or of the elimination. */
sealed interface NextBoutAt {
    /** The bout at [place] in the order of the [pool]th pool, Pool A first. */
    data class InPool(val pool: Int, val place: Int) : NextBoutAt

    /** The elimination's bout at [place]. */
    data class InElimination(val place: Int) : NextBoutAt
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
    // The pool or tournament text last written, for a store that keeps nothing, as a browser with site data blocked: it then lasts while the page does.
    private var poolText: String? = null

    private val stored: String? get() = store.readPool() ?: poolText

    // The last text read as a tournament and what it read as: an action reads the same text several times, and another tab's write changes the text.
    private var lastRead: Pair<String?, Tournament?>? = null

    private fun readTournament(text: String?): Tournament? =
        lastRead?.takeIf { it.first == text }?.second ?: tournamentFromText(text).also { lastRead = text to it }

    // The pool or tournament text whose settings the bout last took: the bout is read every frame, and the text changes seldom.
    private var poolMet: String? = null

    /**
     * The bout on the scoreboard. While a pool or tournament is open, its next settings are those [Settings.fixed] keeps, from
     * the first read after it starts, also in a browser tab other than the one that started it, and at launch. A pool or
     * elimination bout's [BoutState.otherBoutsWarnings] are worked out again each time the pool or tournament text changes.
     */
    // Only a scoreboard with nothing saved starts in simple mode: settings that do not read were a referee's own.
    var bout: BoutState = when (val text = store.read()) {
        null -> BoutState(nextSettings = Settings(simpleModeOn = true))
        else -> BoutState.fromText(text) ?: BoutState.newBoutFromText(text) ?: BoutState()
    }
        get() {
            val text = stored
            if (text != poolMet) {
                // The referee's own settings from before a shared pool, which its end brings back, in every tab.
                val ownBefore = poolFromText(poolMet)?.shared?.own
                poolMet = text
                val tournament = readTournament(text)
                val pools = if (tournament != null) tournament.pools else listOfNotNull(poolFromText(text))
                val fixedBy = if (pools.isEmpty()) ownBefore else settingsKept(pools, tournament?.elimination)
                val met = fixedBy?.let { field.underPool(it.fixed(field.nextSettings)) }
                // Saved, as every change is, so a reload after the pool ends still has the pool's settings.
                if (met != null && met != field) {
                    field = met
                    store.write(met.toText())
                }
                field = field.copy(otherBoutsWarnings = otherBoutsWarnings(pools, tournament?.elimination, field.names))
            }
            return field
        }
        private set

    // The settings whose [Settings.fixed] a pool or tournament open keeps: those of its start, or once the [elimination] has
    // started the elimination's.
    private fun settingsKept(pools: List<Pool>, elimination: Elimination?): Settings = if (elimination == null) pools[0].settings else elimination.settings

    // The warnings each fencer of this tab's pool bout on the scoreboard has stored with the other recorded bouts of its
    // pool that count, or of this tab's elimination bout with their pool and their other elimination bouts; none for a
    // plain bout, nor once another tab's change leaves the bout, whose [names] these are, no longer of the tournament.
    private fun otherBoutsWarnings(pools: List<Pool>, elimination: Elimination?, names: Map<Fencer, String>): Map<Fencer, Int> {
        eliminationOnScoreboard?.let { place ->
            if (elimination == null) return emptyMap()
            return elimination.places.firstOrNull { it == place && elimination.bout(it) == names && elimination.opens(it) }?.let(elimination::otherBoutsWarnings).orEmpty()
        }
        val (index, place) = onScoreboard ?: return emptyMap()
        val pool = pools.getOrNull(index)?.takeIf { place < it.order.size && it.counts(place) } ?: return emptyMap()
        return pool.otherBoutsWarnings(place)
    }

    /**
     * The results kept, newest first. Read from the store each time, as is every change to them, so a browser tab
     * neither drops a result another tab kept nor brings back one it deleted.
     */
    val results: List<Result> get() = resultsFromText(store.readResults())

    /**
     * The pool, by its index, Pool A for a pool alone, and the place in its order of the pool bout on this scoreboard, or
     * null; and the place of the elimination bout on it, or null. Each browser tab keeps its own, so a tab never records
     * its bout as the pair another tab opened. At launch, while the stored pool or tournament has a bout on the
     * scoreboard, it is the bout whose names the bout has: another tab may have stored it last.
     */
    private var onScoreboard: Pair<Int, Int>?
    private var eliminationOnScoreboard: Int?

    init {
        val text = store.readPool()
        val stored = tournamentFromText(text)
        val pools = if (stored != null) stored.pools else listOfNotNull(poolFromText(text))
        onScoreboard = pools.takeIf { it.any { pool -> pool.onScoreboard != null } }?.let {
            pools.indices.firstNotNullOfOrNull { index -> pools[index].order.indexOf(bout.names).takeIf { it >= 0 }?.let { index to it } }
        }
        // The stored place first: a double elimination can pair the same two again, as its final's second bout does.
        // shortcut: a tab reloaded on a bout another tab's recording left plain takes the stored place when its pair is the
        // same; store the place with the bout if tabs that fence rematches side by side come up.
        eliminationOnScoreboard = stored?.elimination?.takeIf { it.onScoreboard != null }?.let { elimination ->
            (listOfNotNull(elimination.onScoreboard) + elimination.places).firstOrNull { elimination.bout(it) == bout.names && elimination.opens(it) }
        }
        // The first read of the bout came before its pool or elimination bout was known.
        bout = bout.copy(otherBoutsWarnings = otherBoutsWarnings(pools, stored?.elimination, bout.names))
    }

    // [pools] with this scoreboard's bout on the scoreboard, while the bout still has that pair's names and has counted
    // since it opened, and none once the elimination has started, with the warnings standing in it.
    private fun own(pools: List<Pool>, eliminating: Boolean): List<Pool> {
        // A bout another tab's withdrawal left not counted, or whose pair another tab renamed, stays a plain bout from then
        // on, also after a return or a rename back.
        onScoreboard = onScoreboard?.takeIf { (index, place) -> pools.getOrNull(index)?.let { it.order.getOrNull(place) == bout.names && it.counts(place) && !it.handedOver } ?: true }
        return pools.mapIndexed { index, pool ->
            val own = onScoreboard?.takeIf { (at, place) -> !eliminating && at == index && pool.order.getOrNull(place) == bout.names }?.second
            val scoreboardWarnings = if (own != null && bout.settings.warningsOn) bout.names.entries.associate { (fencer, name) -> name to bout.warnings(fencer) } else emptyMap()
            // A copy works out the bout order again: most reads find the pool as this tab left it.
            if (own == pool.onScoreboard && scoreboardWarnings == pool.scoreboardWarnings) pool else pool.copy(onScoreboard = own, scoreboardWarnings = scoreboardWarnings)
        }
    }

    /**
     * The pool open, or null. Kept on the device until it ends, and read from the store each time, as is every change
     * to it, so a browser tab neither drops a score another tab recorded nor keeps a pool another tab ended. Its bout on
     * the scoreboard is this scoreboard's, while the bout still has that pair's names and has counted since it opened.
     */
    val pool: Pool? get() = poolFromText(stored)?.let { own(listOf(it), eliminating = false).single() }

    /**
     * The tournament open, or null. Kept on the device until it ends and read from the store each time, as the [pool] is,
     * in its place: one or the other is open. Its elimination bout on the scoreboard is this scoreboard's, while the bout
     * still has that bout's names.
     */
    val tournament: Tournament?
        get() = readTournament(stored)?.let { open ->
            open.copy(
                cameBack = open.pools.indices.filter { open.pools[it].handedOver }.mapNotNull { index -> cameBack[open.mark to index]?.let { index to it } }.toMap(),
                pools = own(open.pools, eliminating = open.elimination != null),
                elimination = open.elimination?.let { elimination ->
                    // A bout whose next round another tab recorded no longer records, as it no longer opens.
                    val own = elimination.places.firstOrNull { it == eliminationOnScoreboard && elimination.bout(it) == bout.names && elimination.opens(it) }
                    elimination.copy(
                        onScoreboard = own,
                        scoreboardWarnings = if (own != null && bout.settings.warningsOn) bout.names.entries.associate { (fencer, name) -> name to bout.warnings(fencer) } else emptyMap(),
                    )
                },
            )
        }

    // The pools that came back over the link since they were handed over, by the tournament's mark and their index, as [Tournament.cameBack] has them.
    private var cameBack = mapOf<Pair<String?, Int>, Pool>()

    private fun keepPool(pool: Pool?) = keepStored(pool?.toText().orEmpty(), listOfNotNull(pool), null)

    private fun keepTournament(tournament: Tournament) = tournament.toText().let { text ->
        lastRead = text to tournament
        keepStored(text, tournament.pools, tournament.elimination)
    }

    private fun keepStored(text: String, pools: List<Pool>, elimination: Elimination?) {
        onScoreboard = pools.indices.firstNotNullOfOrNull { index -> pools[index].onScoreboard?.let { index to it } }
        eliminationOnScoreboard = elimination?.onScoreboard
        poolText = text
        store.writePool(text)
    }

    /** The pools open: the tournament's, the pool alone, or none. */
    val pools: List<Pool>
        get() = when (val open = tournament) {
            null -> listOfNotNull(pool)
            else -> open.pools
        }

    private fun keepPools(pools: List<Pool>) {
        val tournament = tournament
        if (tournament != null) keepTournament(tournament.copy(pools = pools)) else keepPool(pools.singleOrNull())
    }

    private fun keepPools(pools: List<Pool>, index: Int, changed: Pool) = keepPools(pools.toMutableList().also { it[index] = changed })

    private val elimination: Elimination? get() = tournament?.elimination

    private fun keepElimination(elimination: Elimination) = keepTournament(tournament!!.copy(elimination = elimination))

    /** Whether a bout of a pool or of the elimination is on the scoreboard: its fencers' names come from there and do not change. */
    val namesFixed: Boolean get() = pools.any { it.onScoreboard != null } || elimination?.onScoreboard != null

    /**
     * Whether a pool or tournament is open, so its bouts keep the settings of its start ([Settings.fixed]): simple mode, the
     * ruleset, the bout length and the point cap with their switches, once the elimination has started its own, and
     * doubles; and no custom ruleset is saved, edited or deleted. The rest, Add shared ruleset among it, stays the
     * referee's to change.
     */
    val settingsFixed: Boolean get() = pools.isNotEmpty()

    /** The note under the Bout heading of the settings, on when a change to them applies, or null for none. */
    val settingsNote: String?
        get() = when {
            settingsFixed -> "Fixed for the ${if (pools.size > 1) "tournament" else "pool"} until it ends."
            bout.begun -> "Applies from the next new bout."
            else -> null
        }

    // Where the bout on the scoreboard is fenced, as [Result.fenced] names it, while the [pools] or the elimination still
    // count it as theirs, as Record score does; null for a plain bout. A shared pool alone names its letter, as its title does.
    private fun fenced(pools: List<Pool>): String? {
        elimination?.let { open -> open.onScoreboard?.let { return open.heading(it) } }
        val index = pools.indexOfFirst { it.onScoreboard != null }.takeIf { it >= 0 } ?: return null
        val letter = if (pools.size > 1) 'A' + index else pools[index].letter
        return if (letter == null) "Pool" else "Pool $letter"
    }

    fun handle(action: RefereeAction): BoutState {
        val pools = pools
        // While a pool is open its bouts keep the settings of its start, or of the elimination, and a pool or elimination bout's names come from it.
        val allowed = when {
            !settingsFixed -> action
            action is RefereeAction.ChangeSettings -> RefereeAction.ChangeSettings(settingsKept(pools, elimination).fixed(action.settings))
            action is RefereeAction.SaveRuleset || action is RefereeAction.DeleteRuleset -> return bout
            action is RefereeAction.NameFencer && namesFixed -> return bout
            else -> action
        }
        if (action == RefereeAction.NewBout) {
            if (bout.begun) store.writeResults((listOf(bout.result(clock.now(), fenced(pools))) + results).take(MOST_RESULTS).toText())
            if (pools.any { it.onScoreboard != null }) keepPools(pools.map { it.copy(onScoreboard = null) })
            // Only this tab's own bout is cleared, so another tab's stays marked for its next launch.
            elimination?.takeIf { it.onScoreboard != null }?.let { keepElimination(it.copy(onScoreboard = null)) }
        }
        val before = bout
        val update = before.handle(allowed)
        keep(update)
        before.announcement(allowed, update)?.let(announce)
        return bout
    }

    // The table orders text last written, for a store that keeps nothing, as [poolText] is.
    private var tableOrdersText: String? = null

    // Read from the store each time, as the results are, so a browser tab neither drops a table order another tab saved nor keeps one it deleted.
    private val kept: KeptTableOrders get() = keptTableOrders(store.readTableOrders() ?: tableOrdersText)

    private fun keepTableOrders(chosen: TableOrder, custom: List<TableOrder>) {
        val text = KeptTableOrders(chosen, custom, kept.unread).toText()
        tableOrdersText = text
        store.writeTableOrders(text)
    }

    /** The custom table orders the referee saved, in the order created. Kept on the device apart from the bout. */
    val customTableOrders: List<TableOrder> get() = kept.custom

    /**
     * The table order of the pool or tournament open, or with none the one chosen for the next, [TableOrder.WINS] until
     * another is chosen. Remembered between launches.
     */
    val tableOrder: TableOrder
        get() = when (val open = pools.firstOrNull()) {
            null -> kept.chosen
            else -> open.tableOrder
        }

    /**
     * The table orders the referee can choose: Wins, then the custom ones in the order created, the [tableOrder] in the place
     * of the one of its name, or last when none has it, as a pool's another browser tab started under one this tab does not hold.
     */
    val tableOrders: List<TableOrder>
        get() {
            val chosen = tableOrder
            val held = listOf(TableOrder.WINS) + customTableOrders
            return if (held.any { it.label == chosen.label }) held.map { if (it.label == chosen.label) chosen else it } else held + chosen
        }

    /**
     * Why [name] cannot be saved as the name of a custom table order, the one [editing] or a new one, or null when it can:
     * unique among the table orders, Wins included, once kept as a fencer's name is.
     */
    fun tableOrderNameProblem(name: String, editing: TableOrder?): String? {
        val kept = cleanedName(name) ?: return "Name the table order"
        return "A table order of this name exists".takeIf { (listOf(TableOrder.WINS) + customTableOrders).any { it != editing && it.label == kept } }
    }

    /** Chooses [order], Wins or a custom one, for the next pool, while no pool or tournament is open. */
    fun chooseTableOrder(order: TableOrder) {
        val kept = kept
        if (pools.isEmpty() && (order == TableOrder.WINS || order in kept.custom)) keepTableOrders(order, kept.custom)
    }

    /**
     * Saves a custom table order: a new one, or an edit of the custom table order [replacing], which keeps its place in the
     * order created. The name is kept as a fencer's name is. The saved one is chosen. A pool open keeps its own copy. Does
     * nothing when the name has a [tableOrderNameProblem], a value is not one the editor allows, or [replacing] is not a
     * custom table order.
     */
    fun saveTableOrder(order: TableOrder, replacing: TableOrder? = null) {
        val custom = customTableOrders
        val saved = order.copy(label = cleanedName(order.label) ?: return)
        if (tableOrderNameProblem(order.label, replacing) != null || !saved.valid || replacing != null && replacing !in custom) return
        keepTableOrders(saved, if (replacing == null) custom + saved else custom.map { if (it == replacing) saved else it })
    }

    /** Deletes a custom table order; Wins is chosen when it was the chosen one. A pool open keeps its own copy. Does nothing to Wins. */
    fun deleteTableOrder(order: TableOrder) {
        val kept = kept
        if (order in kept.custom) keepTableOrders(kept.chosen.takeIf { it != order } ?: TableOrder.WINS, kept.custom - order)
    }

    /**
     * What Add shared table order makes of [text], the whole shared text or its table order line alone. A table order whose
     * name is on the device with other values, Wins included, gets the name plus " 2", or the next free number.
     */
    fun sharedTableOrderReading(text: String): SharedTableOrderReading = readSharedTableOrder(text, listOf(TableOrder.WINS) + customTableOrders)

    /** Adds the shared table order in [text], as [sharedTableOrderReading] reads it, last among the custom ones. The chosen one stays chosen. */
    fun addSharedTableOrder(text: String) {
        val kept = kept
        (sharedTableOrderReading(text) as? SharedTableOrderReading.Adds)?.let { keepTableOrders(kept.chosen, kept.custom + it.order) }
    }

    /**
     * Starts a pool of [names] as entered, or with more than one [pools] a tournament of them dealt into the pools, when
     * none is open and [startProblem] finds no problem, with a copy of the settings for the next new bout. A pool, or each pool of a tournament, takes a copy of the chosen [tableOrder].
     */
    fun startPool(names: List<String>, pools: Int, role: Role?) {
        if (this.pools.isNotEmpty() || pools !in 1..MOST_POOLS || startProblem(names, pools, role) != null) return
        val kept = names.map { cleanedName(it)!! }
        val order = tableOrder
        if (pools == 1) {
            keepPool(Pool(kept, bout.nextSettings, tableOrder = order, role = role))
        } else {
            keepTournament(Tournament.dealt(kept, pools, bout.nextSettings, order).copy(mark = newMark(), role = role))
        }
    }

    /** The role chosen for the pool or tournament open, or null with none open or for one stored without a role. */
    val role: Role?
        get() = when (val open = tournament) {
            null -> pool?.role
            else -> open.role
        }

    /** Gives the pool or tournament open the [role], one of [rolesFor] it, until it ends, during the elimination too. Nothing else changes. */
    fun changeRole(role: Role) {
        val tournament = tournament
        if (roleProblem(role, tournament != null) != null) return
        if (tournament != null) keepTournament(tournament.copy(role = role)) else pool?.let { keepPool(it.copy(role = role)) }
    }

    /**
     * Hands the [pool]th pool of the open tournament to another scoreboard, while the elimination has not started and it
     * is not handed over already, and returns its shared pool text; or null. The tournament gets its mark here if it has
     * none. From then on the pool's bouts neither open nor record and no fencer of it is withdrawn, returned or renamed. A
     * bout of it on the scoreboard stays as a plain bout with its names, as New bout leaves one.
     */
    fun handOver(pool: Int): String? {
        val open = tournament?.takeIf { it.elimination == null } ?: return null
        if (open.pools.getOrNull(pool)?.handedOver != false) return null
        val marked = open.copy(mark = open.mark ?: newMark())
        cameBack = cameBack - (marked.mark to pool)
        keepTournament(marked.copy(pools = marked.pools.mapIndexed { index, it -> if (index == pool) it.copy(handedOver = true, onScoreboard = null) else it }))
        return marked.sharedPoolText(pool)
    }

    /** Ends the hand-over of the [pool]th pool of the open tournament: it runs here again as before. */
    fun takeBack(pool: Int) {
        val pools = pools
        val taking = pools.getOrNull(pool)?.takeIf { it.handedOver } ?: return
        keepPools(pools, pool, taking.copy(handedOver = false))
    }

    /**
     * On a scoreboard running a shared pool, its shared pool text with its names, recorded scores and withdrawals, to hand
     * back to the scoreboard that started the tournament; or null. Nothing changes here.
     */
    fun handBack(): String? = pool?.let { pool -> pool.shared?.let { pool.sharedText(it.letter, it.mark) } }

    /** What Add shared pool makes of [text]: with a tournament open, a pool of it handed back or a refusal; else as [readSharedPool] reads it. */
    fun sharedPoolReading(text: String): SharedPoolReading = when (val open = tournament) {
        null -> readSharedPool(text)
        else -> open.readHandedBackPool(text)
    }

    /**
     * Takes the shared pool in [text], as [sharedPoolReading] reads it. With no pool or tournament open, and
     * no [addProblem] with the [role], it runs as a single pool does, under the settings it came with, its ruleset a copy the
     * custom rulesets do not take; End pool brings back the referee's own ruleset, bout length, point cap and doubles switch. A pool of the open tournament handed back, until
     * the elimination starts, replaces that pool's recorded scores, their doubles where the pool [Pool.countsDoubles], its
     * withdrawals and its names by place, and ends its hand-over. A bout of it on the scoreboard takes the names, as
     * [rename] gives them, and stays the pool bout, unless the return withdraws one of its fencers, as [withdraw] leaves it.
     */
    fun addSharedPool(text: String, role: Role?) {
        when (val reading = sharedPoolReading(text)) {
            is SharedPoolReading.Adds -> if (pools.isEmpty() && addProblem(reading, role) == null) {
                val added = reading.pool
                val own = bout.nextSettings
                keepPool(added.copy(settings = added.settings.fixed(own).copy(simpleModeOn = own.simpleModeOn), shared = reading.from.copy(own = own), role = role))
            }
            is SharedPoolReading.HandedBack -> if (elimination == null) {
                val pools = pools
                keepRenamed(pools, reading.index, pools[reading.index].with(reading.pool).copy(handedOver = false))
                takeCameBack()
            }
            else -> {}
        }
    }

    // The pool with the names, the recorded scores and the withdrawals of [back], the same pool as another scoreboard has it.
    private fun Pool.with(back: Pool) = copy(
        names = back.names,
        scores = back.scores,
        lostByBoth = back.lostByBoth,
        lostBy = back.lostBy,
        warnings = back.warnings,
        // The other scoreboard's simple mode can differ: keep them only where this pool counts them.
        doubles = back.doubles.takeIf { countsDoubles }.orEmpty(),
        withdrawn = back.withdrawn,
        onScoreboard = onScoreboard?.takeIf { place -> back.order[place].values.none { it in back.withdrawn } },
    )

    /**
     * Takes the [index]th pool of the open tournament as the joined scoreboard that has it sent it over the link, the shared
     * pool [text] (ADR 0052): as [addSharedPool] takes one handed back, but the pool stays handed over. Nothing changes for a
     * pool that is not handed over, nor once the elimination has started, nor for a text that is not that pool.
     */
    fun takeReturned(index: Int, text: String) {
        val open = tournament ?: return
        if (open.pools.getOrNull(index)?.handedOver != true || (open.readHandedBackPool(text) as? SharedPoolReading.HandedBack)?.index != index) return
        cameBack = cameBack + ((open.mark to index) to (readSharedPool(text) as SharedPoolReading.Adds).pool)
        takeCameBack()
    }

    // Keeps each pool that came back over the link as it came, with its names once none is alike to one in another pool: a
    // name changed in one pool can let another take its own, so as often as there can be pools.
    private fun takeCameBack() = repeat(MOST_POOLS) {
        for (index in tournament?.cameBack.orEmpty().keys) {
            val open = tournament!!
            val pool = open.pools[index]
            val taken = pool.with(open.handedBack(index, open.cameBack.getValue(index)).pool)
            if (taken != pool) keepRenamed(open.pools, index, taken)
        }
    }

    /**
     * Replaces the bout on the scoreboard with the bout at [place] in the order of the [pool]th pool, as a confirmed New
     * bout does, with its fencers' names, while that bout [Pool.counts] and the elimination has not started.
     */
    fun openPoolBout(place: Int, pool: Int = 0): BoutState {
        val pools = pools
        val opening = pools.getOrNull(pool)?.takeIf { elimination == null && !it.handedOver } ?: return bout
        // Checked before the bout on the scoreboard is replaced.
        val opened = opening.order.getOrNull(place)?.takeIf { opening.counts(place) } ?: return bout
        handle(RefereeAction.NewBout)
        opened.forEach { (fencer, name) -> handle(RefereeAction.NameFencer(fencer, name)) }
        keepPools(pools.mapIndexed { index, it -> it.copy(onScoreboard = place.takeIf { index == pool }) })
        return bout
    }

    // The bout length and the point cap chosen for the elimination, with the mark of the tournament they were chosen in: the
    // next one, also where another tab started it, has its own. Never stored, and each browser tab keeps its own.
    // shortcut: a tournament with no mark, from a release before it, loses the choice when a pool is handed over after it.
    private var chosenForElimination: Pair<String?, Settings>? = null

    /**
     * The settings the elimination of the open tournament is fenced under, or null with no tournament open: those of the
     * tournament's start, with the bout length and the point cap [chooseEliminationSettings] chose until it starts, and those
     * it started with from then on.
     */
    val eliminationSettings: Settings?
        get() {
            val open = tournament ?: return null
            val chosen = chosenForElimination
            return if (open.elimination == null && chosen != null && chosen.first == open.mark) chosen.second else settingsKept(open.pools, open.elimination)
        }

    /**
     * Chooses the bout length and the point cap of [settings], with their switches, for the elimination of the open
     * tournament, neither below its lowest value. Nothing else changes before Start elimination, and nothing after it.
     */
    fun chooseEliminationSettings(settings: Settings) {
        val open = tournament ?: return
        chosenForElimination = open.mark to open.pools[0].settings.withBoutLengthAndPointCapOf(settings.stepped())
    }

    /**
     * Starts the elimination of the top [count] of the tournament's ranking, a [double] one where asked, or a single
     * one with or without a [bronzeMatch], under the [eliminationSettings], while [Tournament.canStartElimination]. From
     * then on the pools' bouts neither open nor record, no fencer is withdrawn or returned, and no pool is handed over.
     */
    internal fun startElimination(count: Int, double: Boolean = false, bronzeMatch: Boolean = true) {
        val open = tournament?.takeIf { it.canStartElimination(count) } ?: return
        // The pools as stored, so each fencer's pool count is their recorded bouts' alone.
        val pools = open.copy(pools = open.pools.map { it.copy(onScoreboard = null, scoreboardWarnings = emptyMap(), handedOver = false) })
        keepTournament(pools.copy(elimination = pools.eliminationOf(count, double, bronzeMatch, eliminationSettings!!)))
    }

    /**
     * Replaces the bout on the scoreboard with the elimination's bout at [place], as a confirmed New bout does, with its
     * fencers' names, while that bout [Elimination.opens].
     */
    fun openEliminationBout(place: Int): BoutState {
        val opened = (elimination?.takeIf { it.opens(place) } ?: return bout).bout(place)!!
        handle(RefereeAction.NewBout)
        opened.forEach { (fencer, name) -> handle(RefereeAction.NameFencer(fencer, name)) }
        keepElimination(elimination!!.copy(onScoreboard = place))
        return bout
    }

    // An elimination bout on the scoreboard that has begun, whose score has no winner: lost by both, at the double limit or
    // with both fencers at a warning limit, or equal where neither fencer alone lost it at a warning limit.
    private val eliminationTied: Boolean?
        get() = elimination?.onScoreboard?.takeIf { bout.begun }?.let {
            bout.lostByBoth || bout.lostAtWarningLimit == null && bout.score(Fencer.RED) == bout.score(Fencer.BLUE)
        }

    /**
     * Whether Record score is offered: a bout of a pool or of the elimination is on the scoreboard, and that bout has
     * begun; for an elimination bout, while it has a winner.
     */
    val canRecordScore: Boolean get() = bout.begun && pools.any { it.onScoreboard != null } || eliminationTied == false

    /** Whether the elimination bout on the scoreboard has begun and has no winner, so Record score and Next bout show unavailable. */
    val needsWinner: Boolean get() = eliminationTied == true

    /**
     * Whether Start extra time is offered: while the elimination bout on the scoreboard [needsWinner], its time has run
     * out and no limit has ended it.
     */
    val canStartExtraTime: Boolean get() = needsWinner && bout.extraTimeCanStart

    /** Starts an extra time, while [canStartExtraTime]: the bout timer shows 1:00, paused, without "Last exchange". Nothing else in the bout changes. */
    fun startExtraTime(): BoutState = if (canStartExtraTime) keep(BoutUpdate(bout.withExtraTime(), emptyList())) else bout

    // The warnings of the bout on the scoreboard to record with it, where the ruleset counts them across bouts and the bout
    // was fenced with warnings on; else none.
    private val warningsToRecord: Map<Fencer, Int>?
        get() = Fencer.entries.associateWith(bout::warnings).takeIf { bout.settings.warningsOn && pools.first().settings.ruleset.warningLimitAcrossBoutsOn }

    private fun <K, V> Map<K, V>.with(place: K, value: V?) = if (value != null) this + (place to value) else this - place

    /**
     * The elimination as recording its bout on the scoreboard leaves it, once that bout has begun, or null: its score,
     * whether it was lost by one fencer at a warning limit, and its warnings, in place of any recorded before. On equal
     * scores it has a winner all the same, which Record score never stores.
     */
    internal val eliminationRecorded: Elimination?
        get() {
            val open = elimination ?: return null
            val place = open.onScoreboard?.takeIf { bout.begun } ?: return null
            return open.copy(
                scores = open.scores + (place to Fencer.entries.associateWith(bout::score)),
                lostBy = open.lostBy.with(place, bout.lostAtWarningLimit),
                warnings = open.warnings.with(place, warningsToRecord),
            )
        }

    /**
     * Stores the score of the pool or elimination bout on the scoreboard, while [canRecordScore], whether it was lost by
     * one fencer at a warning limit, and for a pool bout whether it was lost by both, its warnings where the ruleset
     * counts them across bouts, and its doubles where the pool [Pool.countsDoubles], in place of any recorded before. Then, for a pool bout, asks whether to withdraw each
     * fencer the pool's warning limit under "Disqualified", or its warning limit across bouts, disqualified ([withdrawalAsked]).
     */
    internal fun recordScore() {
        if (!canRecordScore) return
        // Once the elimination has started, only its bout on the scoreboard can be recorded, and nothing more is asked.
        eliminationRecorded?.let { return keepElimination(it) }
        val lostBy = bout.lostAtWarningLimit
        val warnings = warningsToRecord
        val pools = pools
        val index = pools.indexOfFirst { it.onScoreboard != null }
        val pool = pools[index]
        val place = pool.onScoreboard!!
        keepPools(
            pools,
            index,
            pool.copy(
                scores = pool.scores + (place to Fencer.entries.associateWith(bout::score)),
                lostByBoth = if (bout.lostByBoth) pool.lostByBoth + place else pool.lostByBoth - place,
                lostBy = pool.lostBy.with(place, lostBy),
                warnings = pool.warnings.with(place, warnings),
                doubles = pool.doubles.with(place, bout.doubles.takeIf { pool.countsDoubles }),
            ),
        )
        toAsk = Fencer.entries.filter(bout::disqualified).map(bout.names::getValue)
        asked()
    }

    // The fencers Record or Next bout still asks whether to withdraw, in turn, and the pool whose next bout Next bout opens
    // once they are answered. Each browser tab asks its own.
    private var toAsk: List<String> = emptyList()
    private var openingNext: Int? = null

    /**
     * The fencer the scoreboard asks whether to withdraw, "Withdraw Anna?", after Record or Next bout stored a pool bout
     * that the warning limit disqualified them in; or null. [answerWithdrawal] answers.
     */
    val withdrawalAsked: String? get() = toAsk.firstOrNull()

    /** Answers [withdrawalAsked]: withdraws the fencer, or leaves them in. Next bout then asks the next or opens its bout. */
    fun answerWithdrawal(withdraw: Boolean): BoutState {
        val name = toAsk.firstOrNull() ?: return bout
        if (withdraw) withdraw(name)
        toAsk = toAsk.drop(1)
        return asked()
    }

    // Drops the fencers no longer to ask, as one already withdrawn or one of the last two in, then opens Next bout's bout
    // once none is left to ask.
    private fun asked(): BoutState {
        toAsk = toAsk.dropWhile { !askable(it) }
        val pool = openingNext?.takeIf { toAsk.isEmpty() } ?: return bout
        openingNext = null
        // Found again, once a withdrawal has left the bouts of the fencer not counting.
        val (index, next) = nextFrom(pool, null) ?: return bout
        return openPoolBout(next, index)
    }

    // Whether [name] is still in an open pool that can withdraw a fencer.
    private fun askable(name: String): Boolean {
        val pool = pools.firstOrNull { name in it.names } ?: return false
        return name !in pool.withdrawn && pool.canWithdraw
    }

    /**
     * Deletes the recorded score of the bout at [place] in the order of the [pool]th pool, which leaves that bout not
     * fenced, while that bout [Pool.counts] and the elimination has not started. The bout on the scoreboard stays as it
     * is, a pool bout still the pool bout.
     */
    fun deleteRecordedScore(place: Int, pool: Int = 0) {
        if (elimination != null) return
        val pools = pools
        val deleting = pools.getOrNull(pool)?.takeIf { place in it.scores && it.counts(place) && !it.handedOver } ?: return
        keepPools(
            pools,
            pool,
            deleting.copy(
                scores = deleting.scores - place,
                lostByBoth = deleting.lostByBoth - place,
                lostBy = deleting.lostBy - place,
                warnings = deleting.warnings - place,
                doubles = deleting.doubles - place,
            ),
        )
    }

    /**
     * The bout Next bout opens, or null when Next bout does not show. Once this scoreboard's pool bout on the scoreboard
     * has begun: the first bout of that pool, other than it, with no recorded score and that [Pool.counts]; with none, in
     * a tournament, the first such bout of the first other pool, from Pool A, that has one and is not with another
     * scoreboard. Once this scoreboard's elimination bout on the scoreboard has begun: the first bout of the elimination,
     * round by round, then the bronze match where there is one, then the final, or in a double elimination each unbeaten round and then the
     * second-chance rounds it feeds, then the second-chance final, the final and its second bout while it is needed
     * ([Elimination.places]), whose two fencers are known once that bout is recorded and
     * that has no recorded score. Who wins does not change which bout it is, so it is known also while [needsWinner], when
     * Next bout shows unavailable; only on a double elimination's final, whose second bout comes next while the fencer
     * from the second chance would win it, and on equal scores while that fencer is on Blue.
     */
    val nextBoutAt: NextBoutAt?
        get() {
            // With the live score recorded, the final's second bout follows as that score has it.
            eliminationRecorded?.let { after -> return after.following(after.onScoreboard!!)?.let(NextBoutAt::InElimination) }
            return onDeck.takeIf { bout.begun }
        }

    /**
     * The bout on deck, which the scoreboard names below the bout timer ([onDeckText]): the bout [nextBoutAt] gives for
     * the pool or elimination bout on the scoreboard, from the moment it is opened, by the recorded scores alone and not
     * the live score. So on a double elimination's final, the second bout only once the first is recorded won by the
     * fencer from the second chance. Null with no such bout on the scoreboard, or none following it.
     */
    val onDeck: NextBoutAt?
        get() {
            elimination?.let { open -> open.onScoreboard?.let { return open.following(it)?.let(NextBoutAt::InElimination) } }
            val index = pools.indexOfFirst { it.onScoreboard != null }.takeIf { it >= 0 } ?: return null
            return nextFrom(index, pools[index].onScoreboard)?.let { (pool, place) -> NextBoutAt.InPool(pool, place) }
        }

    /**
     * Whether the control bar shows Record score in Next bout's place: a pool or elimination bout on the scoreboard has
     * begun and Next bout does not show ([nextBoutAt]), also once that bout's score is recorded. On a begun pool or
     * elimination bout one of the two shows; for an elimination bout, unavailable while [needsWinner].
     */
    val recordScoreInControlBar: Boolean
        get() = nextBoutAt == null && (bout.begun && pools.any { it.onScoreboard != null } || eliminationRecorded != null)

    // The bout [nextBoutAt] describes, from the [from]th pool, passing over its bout at [except].
    private fun nextFrom(from: Int, except: Int?): Pair<Int, Int>? {
        fun Pool.first(skip: Int?) = if (handedOver) null else order.indices.firstOrNull { it != skip && it !in scores && counts(it) }
        val pools = pools
        // Another tab may have ended the pool while a withdrawal was asked: then nothing opens.
        val own = pools.getOrNull(from) ?: return null
        own.first(except)?.let { return from to it }
        return pools.indices.firstNotNullOfOrNull { index -> pools[index].takeIf { index != from }?.first(null)?.let { index to it } }
    }

    /**
     * Confirms [question], while it applies ([text] gives its words): ends the pool or the tournament, records the score,
     * does Next bout, withdraws a fencer or returns one, or starts the elimination. A withdrawal the scoreboard asked after
     * Record or Next bout ([withdrawalAsked]) is answered, so Next bout goes on. Nothing changes for a question that no longer applies.
     */
    fun confirm(question: Question): BoutState {
        text(question) ?: return bout
        when (question) {
            Question.End -> endPool()
            Question.RecordScore -> recordScore()
            Question.NextBout -> nextBout()
            is Question.Withdraw -> if (withdrawalAsked == question.name) answerWithdrawal(true) else withdraw(question.name)
            is Question.Return -> returnToPool(question.name)
            is Question.StartElimination -> startElimination(question.count, question.double, question.bronzeMatch)
        }
        return bout
    }

    /**
     * Next bout: records the score of the pool bout on the scoreboard, then opens the bout at [nextBoutAt], or does
     * nothing when there is none. Where recording asks whether to withdraw a fencer, it opens the first bout that still
     * counts once each is answered. For an elimination bout, while it has a winner, it records the score and opens the
     * bout at [nextBoutAt] as a tap on it in Elimination does.
     */
    internal fun nextBout(): BoutState {
        when (val next = nextBoutAt) {
            null -> return bout
            is NextBoutAt.InElimination -> {
                if (!canRecordScore) return bout
                recordScore()
                return openEliminationBout(next.place)
            }
            is NextBoutAt.InPool -> {}
        }
        val index = pools.indexOfFirst { it.onScoreboard != null }
        recordScore()
        openingNext = index
        return asked()
    }

    /**
     * Withdraws [name] from their pool, while [Pool.canWithdraw]. A pool bout of theirs on the scoreboard stays as a plain
     * bout, with its names and score, as New bout leaves one. Not once the elimination has started.
     */
    internal fun withdraw(name: String) {
        if (elimination != null) return
        val pools = pools
        val index = pools.indexOfFirst { name in it.names }
        val pool = pools.getOrNull(index)?.takeIf { !it.handedOver } ?: return
        if (name !in pool.withdrawn && pool.canWithdraw) {
            keepPools(pools, index, pool.copy(withdrawn = pool.withdrawn + name, onScoreboard = pool.onScoreboard?.takeIf { name !in pool.order[it].values }))
        }
    }

    /** Returns the withdrawn [name] to their pool: their bouts count and open as before the withdrawal. Not once the elimination has started. */
    internal fun returnToPool(name: String) {
        if (elimination != null) return
        val pools = pools
        val index = pools.indexOfFirst { name in it.withdrawn }
        val pool = pools.getOrNull(index)?.takeIf { !it.handedOver } ?: return
        keepPools(pools, index, pool.copy(withdrawn = pool.withdrawn - name))
    }

    /**
     * Gives the fencers of the pool whose names are [from] the [names] by place, while [renameProblem] finds none: the
     * bout order, the recorded scores and the withdrawals follow them. The pool bout on the scoreboard takes the new names
     * and stays the pool bout, with no signal. Nothing changes when no pool has [from] any more, as after another tab
     * ended it or renamed one of them, nor once the elimination has started.
     */
    fun rename(from: List<String>, names: List<String>) {
        if (elimination != null) return
        val pools = pools
        val pool = pools.indexOfFirst { it.names == from }
        val renaming = pools.getOrNull(pool)?.takeIf { !it.handedOver } ?: return
        if (names.size != from.size || renameProblem(pools, pool, names) != null) return
        keepRenamed(pools, pool, renaming.renamed(names.map { cleanedName(it)!! }))
        takeCameBack()
    }

    // Keeps [changed] in place of the [index]th of the [pools], with its names, by place, in the tournament's too and in the
    // pool's bout on the scoreboard, also where [changed] leaves that a plain bout.
    private fun keepRenamed(pools: List<Pool>, index: Int, changed: Pool) {
        val before = pools[index]
        val newName = before.names.zip(changed.names).toMap()
        val tournament = tournament
        if (tournament == null) {
            keepPool(changed)
        } else {
            keepTournament(tournament.copy(pools = pools.toMutableList().also { it[index] = changed }, names = tournament.names.map { newName[it] ?: it }))
        }
        before.onScoreboard?.let { keep(BoutUpdate(bout.copy(names = changed.order[it]), emptyList())) }
    }

    /**
     * Clears the tournament or the pool from the device. The bout on the scoreboard stays. A shared pool brings back the
     * referee's own ruleset, bout length, point cap and doubles switch from before Add, for the next new bout.
     */
    internal fun endPool() {
        // The bout meets the pool first, so its end brings back the referee's own settings from before a shared pool.
        bout
        keepPool(null)
    }

    /** Deletes [result], once. */
    fun deleteResult(result: Result) {
        val results = results.toMutableList()
        if (results.remove(result)) store.writeResults(results.toText())
    }

    fun deleteAllResults() = store.writeResults("")

    /**
     * The time passed on the timer, or null while it is not running. Kept apart from the bout and never stored, so it changes
     * nothing in the bout, and a next launch has none.
     */
    var timer: Duration? = null
        private set

    /** Starts the timer at 0:00, while [BoutState.startTimerAvailable] and it is not running. */
    fun startTimer() {
        if (bout.startTimerAvailable && timer == null) timer = Duration.ZERO
    }

    /** Stops the timer, keeping nothing of its reading, with no signal and no announcement. */
    fun stopTimer() {
        timer = null
    }

    /**
     * Time has passed. The Scoreboard never reads a clock; the caller says how much, also of the time out of the foreground
     * while the timer runs.
     */
    fun elapse(elapsed: Duration): BoutState {
        timer = timer?.plus(elapsed)
        val update = bout.elapse(elapsed)
        // A running bout timer changes the bout every frame. Saving it once a second is enough:
        // a scoreboard that dies without leaving the foreground brings the bout back at most a second behind.
        val countingWithinASecond = update.state.timerRunning &&
            update.state.timeRemaining.secondsUp == bout.timeRemaining.secondsUp
        return keep(update, save = !countingWithinASecond)
    }

    /**
     * The scoreboard is no longer in front of the referee: the bout timer pauses, so the time away is not counted. The timer
     * runs on.
     */
    fun leaveForeground(): BoutState = if (bout.timerRunning) handle(RefereeAction.ToggleTimer) else bout

    private fun keep(update: BoutUpdate, save: Boolean = true): BoutState {
        // Saved as it changes, unless the caller holds the save back, so the next launch brings it back.
        if (save && update.state != bout) store.write(update.state.toText())
        bout = update.state
        update.signals.forEach(giveSignal)
        return bout
    }
}
