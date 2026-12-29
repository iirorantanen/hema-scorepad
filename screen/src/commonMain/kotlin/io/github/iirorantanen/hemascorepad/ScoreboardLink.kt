package io.github.iirorantanen.hemascorepad

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.iirorantanen.hemascorepad.bout.BoutState
import io.github.iirorantanen.hemascorepad.bout.JUDGES_FULL_TEXT
import io.github.iirorantanen.hemascorepad.bout.JoinedScoreboards
import io.github.iirorantanen.hemascorepad.bout.JudgeList
import io.github.iirorantanen.hemascorepad.bout.LET_GO_TEXT
import io.github.iirorantanen.hemascorepad.bout.LINK_CALL
import io.github.iirorantanen.hemascorepad.bout.LINK_JUDGE
import io.github.iirorantanen.hemascorepad.bout.LINK_ON_DECK
import io.github.iirorantanen.hemascorepad.bout.LINK_ROLES
import io.github.iirorantanen.hemascorepad.bout.LINK_SPECTATOR
import io.github.iirorantanen.hemascorepad.bout.LINK_TOURNAMENT
import io.github.iirorantanen.hemascorepad.bout.LINK_TOURNAMENT_HEAD
import io.github.iirorantanen.hemascorepad.bout.LINK_TOURNAMENT_PARTS
import io.github.iirorantanen.hemascorepad.bout.MAX_JUDGES
import io.github.iirorantanen.hemascorepad.bout.OVER_TEXT
import io.github.iirorantanen.hemascorepad.bout.READ_TEXT
import io.github.iirorantanen.hemascorepad.bout.ReturnedParts
import io.github.iirorantanen.hemascorepad.bout.Ruleset
import io.github.iirorantanen.hemascorepad.bout.SentTournament
import io.github.iirorantanen.hemascorepad.bout.Tournament
import io.github.iirorantanen.hemascorepad.bout.TournamentRequest
import io.github.iirorantanen.hemascorepad.bout.WaitingJudge
import io.github.iirorantanen.hemascorepad.bout.advertisedBytes
import io.github.iirorantanen.hemascorepad.bout.advertisedName
import io.github.iirorantanen.hemascorepad.bout.canBeJoined
import io.github.iirorantanen.hemascorepad.bout.connected
import io.github.iirorantanen.hemascorepad.bout.judgeText
import io.github.iirorantanen.hemascorepad.bout.readJoin
import io.github.iirorantanen.hemascorepad.bout.readTournamentRequest
import io.github.iirorantanen.hemascorepad.bout.waitingText
import io.github.iirorantanen.hemascorepad.bout.whichText
import kotlin.random.Random

/**
 * What a system's Bluetooth LE does for the scoreboard's side of the judge link: advertise, serve the link's GATT service,
 * notify a device and drop one. It tells the [ScoreboardLink] given to [open] of each request a device makes, on the
 * thread that link runs on, but a read, which it answers at once with [ScoreboardLink.read]. [D] is a device of the link.
 */
interface Peripheral<D> {
    /** Whether this device can advertise over Bluetooth LE as a scoreboard. */
    val canAdvertise: Boolean

    /** Whether Bluetooth is on. */
    val bluetoothOn: Boolean

    /**
     * Whether a notification can go to one device alone, as on Android. Where it cannot, as with BlueZ, the link uses
     * [notifyAll], [drop] and [later] in place of [notify] and [letGo], and [ScoreboardLink.subscribed] and
     * [ScoreboardLink.notified] are not called (ADR 0044).
     */
    val notifiesOneDevice: Boolean

    /**
     * Opens the GATT service of the link with its characteristics, each described where the bout module names it, and
     * tells [link] of each device's requests from then on. False where it did not open.
     */
    fun open(link: ScoreboardLink<D>): Boolean

    /** Closes the GATT service, once the devices let go had time to be told. */
    fun close()

    /**
     * Advertises the service, connectable, in place of what it advertised before: with [serviceData] as its service data,
     * or where it cannot put that in a scan response, with [localName] as its local name and no service data (ADR 0042).
     */
    fun advertise(serviceData: ByteArray, localName: String)

    fun stopAdvertising()

    /** Notifies [device] of [value] on the bout characteristic. False where the notification did not start. */
    fun notify(device: D, value: ByteArray): Boolean

    /** Notifies every device subscribed to the bout characteristic of [value]. */
    fun notifyAll(value: ByteArray)

    /** Notifies [device] of [value] on the bout characteristic, and drops its link once that had time to go. */
    fun letGo(device: D, value: ByteArray)

    /** Drops the link of [device] at once. */
    fun drop(device: D)

    /** Does [action] after [millis], on the thread the link runs on, asked on that thread or on the one a read comes on. */
    fun later(millis: Long, action: () -> Unit)
}

/** How long a judge let go as full, on a peripheral that cannot notify one device alone, has to read why before its link drops. */
const val FULL_READ_MILLIS = 5_000L

/** How long after a judge let go as full read why its link drops, so the answer goes before the link does. */
private const val READ_SENT_MILLIS = 500L

/**
 * The scoreboard's side of the link between a referee's scoreboard and up to [MAX_JUDGES] judges' devices (ADR 0011), the
 * spectators' devices beside them (ADR 0036), and up to four scoreboards that join its tournament (ADR 0050), over a
 * system's [peripheral]: a GATT service whose one characteristic holds the bout and another takes each judge's call, and
 * advertising with the link version, the count of judges holding a place, the scoreboard's number and which of Judges,
 * Spectators and Scoreboards can join is on, which a third characteristic also holds for a browser to read (ADR 0039).
 * The pool of a joined scoreboard comes back over it (ADR 0052). Nothing is stored, and of the devices only a joined
 * scoreboard connects again by itself.
 */
class ScoreboardLink<D>(private val peripheral: Peripheral<D>) : Hosting<D> {
    /** The scoreboard's number while Judges, Spectators or Scoreboards can join is on, or null: one number for the three. */
    override var number by mutableStateOf<Int?>(null)
        private set

    /** The number drawn the first time one of the three was switched on, in memory only: Join again finds the scoreboard after a switch goes off and on. */
    private var kept: Int? = null

    override var judgesOn by mutableStateOf(false)
        private set

    override var spectatorsOn by mutableStateOf(false)
        private set

    override var scoreboardsOn by mutableStateOf(false)
        private set

    /** The scoreboards holding a place in the tournament, connected or gone, and those asking to join it, with the pool given to each. */
    override var scoreboards by mutableStateOf(JoinedScoreboards<D>())
        private set

    /** What each device that asks to join the tournament wrote, until it subscribes. */
    private val joining = mutableMapOf<D, TournamentRequest.Join>()

    /** What each scoreboard asked for last, a part of its own pool or which tournament this is, which it alone reads. Replaced whole, as a read comes on a thread of its own. */
    private var parts = mapOf<D, ByteArray>()

    /** What the joined scoreboards sent back of their pools, until each is whole. */
    private var returned = ReturnedParts<D>()

    /** Takes a pool that came back whole from the joined scoreboard that holds it: its index in the tournament, and the pool as a shared pool. */
    override var onReturned: (Int, String) -> Unit = { _, _ -> }

    /** Takes the index of a pool that the joined scoreboard that held it has ended. */
    override var onEnded: (Int) -> Unit = {}

    /** The tournament scoreboards join, as [follow] was last told it. */
    private var followed: Tournament? = null

    /** The spectators' devices connected. */
    override var spectators by mutableStateOf(setOf<D>())
        private set

    /** The devices that wrote [LINK_SPECTATOR] and have not yet subscribed, until their link drops. */
    private val watching = mutableSetOf<D>()

    /** The judges holding a place on this scoreboard, connected or gone, and the judges asking to join it. */
    override var judges by mutableStateOf(JudgeList<D>())
        private set

    /** Takes the judges connected, by number, at each change, in order with [onCall]. */
    override var onJudges: (Set<Int>) -> Unit = {}

    /** Takes the call a connected judge sent, by the judge's number, as text the bout module reads. */
    override var onCall: (Int, String) -> Unit = { _, _ -> }

    private fun place(judges: JudgeList<D>) {
        this.judges = judges
        onJudges(judges.places.connected)
    }

    private val connected get() = judges.places.values.mapNotNull { it.device }

    /** The identifier and the name each device wrote, until its link drops. */
    private val ids = mutableMapOf<D, Pair<String, String?>>()

    /** Whether Judges, Spectators or Scoreboards can join could not be switched on, as this device cannot advertise over Bluetooth LE. */
    override var cannotHost by mutableStateOf(false)
        private set

    /** Whether the GATT service is open: from switching on until leaving the foreground or switching off. */
    private var isOpen = false

    /** What [advertise] last advertised, which a read of [LINK_ROLES] answers with. */
    private var advertised = ByteArray(0)

    /** The bout as a spectator's device is sent it, and as a judge's is, with the referee's My name. */
    private var text = ByteArray(0)
    private var textForJudges = ByteArray(0)

    /** The "On deck" line, or empty for none, which a spectator's device alone reads, on [LINK_ON_DECK] (ADR 0049). */
    private var onDeck = ""

    /** The open tournament, or null, and what a spectator's device alone reads of it, with whether the bout has [begun] (ADR 0051). */
    private var tournament: Tournament? = null
    private var sentTournament = SentTournament(null, null)
    private var begun = false

    /** What a spectator's device reads apart from the bout, once told to: the "On deck" line, and the head of the tournament, which changes with every part of it. */
    private data class SpectatorReads(val onDeck: String, val tournamentHead: String)

    private val spectatorReads get() = SpectatorReads(onDeck, sentTournament.head(begun))

    private fun write(bout: BoutState) {
        begun = bout.begun
        text = bout.judgeText().encodeToByteArray()
        textForJudges = bout.judgeText(bout.nextSettings.myName).encodeToByteArray()
    }

    /** The ruleset chosen when the bout was last sent to the judges. */
    private var chosen: Ruleset? = null

    /** The bout as each judge's device last got it. */
    private val sent = mutableMapOf<D, ByteArray>()

    /** The "On deck" line and the tournament each spectator's device was last told to read. One that joins is told in any case: it can still show an old line. */
    private val sentSpectatorReads = mutableMapOf<D, SpectatorReads>()

    /** The judges' devices with a notification on its way. */
    private val notifying = mutableSetOf<D>()

    /** The text each device let go was told, until its link drops or it subscribes again. */
    private val lettingGo = mutableMapOf<D, ByteArray>()

    /** Switches Judges on for [bout], under the scoreboard's kept number, drawn the first time. */
    override fun host(bout: BoutState) {
        if (judgesOn || !start(bout)) return
        judgesOn = true
        advertise()
    }

    /** Switches Spectators on for [bout], under the scoreboard's kept number, drawn the first time. */
    override fun hostSpectators(bout: BoutState) {
        if (spectatorsOn || !start(bout)) return
        spectatorsOn = true
        advertise()
    }

    /** Has scoreboards join the open tournament, beside [bout], under the scoreboard's kept number, drawn the first time. */
    override fun hostScoreboards(bout: BoutState) {
        if (scoreboardsOn || !start(bout)) return
        scoreboardsOn = true
        advertise()
    }

    /** Opens the service for [bout] under the kept number, drawn the first time, unless one of the three switches already holds one. False where this device cannot advertise. */
    private fun start(bout: BoutState): Boolean {
        if (number != null) return true
        if (!peripheral.canAdvertise) {
            cannotHost = true
            return false
        }
        cannotHost = false
        chosen = bout.nextSettings.inEffect.ruleset
        write(bout)
        number = kept ?: Random.nextInt(1000, 10000).also { kept = it }
        isOpen = peripheral.open(this)
        return true
    }

    /** Switches Judges off, disconnects the judges and clears every judge, gone or not. Spectators and Scoreboards can join stay as they are. */
    override fun stopHosting() {
        if (!judgesOn) return
        judgesOn = false
        if (!spectatorsOn && !scoreboardsOn) return stop()
        (connected + judges.waiting.map { it.device }).forEach { letGo(it) }
        place(JudgeList())
        advertise()
    }

    /** Switches Spectators off and disconnects every spectator. Judges and Scoreboards can join stay as they are. */
    override fun stopSpectators() {
        if (!spectatorsOn) return
        spectatorsOn = false
        if (!judgesOn && !scoreboardsOn) return stop()
        spectators.forEach { letGo(it) }
        spectators = emptySet()
        advertise()
    }

    /** Switches Scoreboards can join off, disconnects the joined scoreboards and frees every place. Judges and Spectators stay as they are. */
    override fun stopScoreboards() = stopScoreboards(LET_GO_TEXT)

    // Each joined scoreboard is told [why]. Where it has to read that first, the service stays open that long.
    private fun stopScoreboards(why: String) {
        if (!scoreboardsOn) return
        scoreboardsOn = false
        scoreboards.devices.forEach { letGo(it, why) }
        scoreboards = JoinedScoreboards()
        returned = ReturnedParts()
        when {
            judgesOn || spectatorsOn -> advertise()
            peripheral.notifiesOneDevice || lettingGo.isEmpty() -> stop()
            else -> {
                peripheral.stopAdvertising()
                peripheral.later(FULL_READ_MILLIS) { if (!judgesOn && !spectatorsOn && !scoreboardsOn) stop() }
            }
        }
    }

    /** Switches Judges, Spectators and Scoreboards can join off, closes the service and clears every judge and joined scoreboard, gone or not. */
    fun stop() {
        if (number == null) return
        close()
        place(JudgeList())
        scoreboards = JoinedScoreboards()
        judgesOn = false
        spectatorsOn = false
        scoreboardsOn = false
        number = null
    }

    /**
     * Stops advertising and disconnects every judge and joined scoreboard, who show as gone, holding their number and
     * place, and every spectator. A waiting judge or scoreboard is let go.
     */
    private fun close() {
        peripheral.stopAdvertising()
        (connected + judges.waiting.map { it.device } + spectators + scoreboards.devices).forEach { letGo(it) }
        peripheral.close()
        isOpen = false
        ids.clear()
        watching.clear()
        joining.clear()
        parts = emptyMap()
        returned = ReturnedParts()
        spectators = emptySet()
        scoreboards = scoreboards.devices.fold(scoreboards) { joined, device -> joined.drop(device) }
        place(JudgeList(judges.places.mapValues { it.value.copy(device = null) }))
    }

    /**
     * Drops the link of [device], telling it with an empty bout, or [why], as dropping alone would leave it up until it times
     * out. Where a notification cannot go to one device alone, the link drops with nothing told, but [why], which [device]
     * reads first: its link drops once it has, or after [FULL_READ_MILLIS] with no read.
     */
    private fun letGo(device: D, why: String = "") {
        if (!isOpen) return
        sent -= device
        notifying -= device
        if (!peripheral.notifiesOneDevice && why.isEmpty()) return peripheral.drop(device)
        lettingGo[device] = why.encodeToByteArray()
        if (peripheral.notifiesOneDevice) return peripheral.letGo(device, checkNotNull(valueFor(device)))
        sendRead()
        peripheral.later(FULL_READ_MILLIS) { if (device in lettingGo) peripheral.drop(device) }
    }

    /** Frees the place of the judge of [number], and drops their link if they are connected. Nothing in the bout changes. */
    override fun remove(number: Int) {
        judges.places[number]?.device?.let { letGo(it) }
        place(judges.remove(number))
        advertise()
    }

    // Accept and Refuse take the waiting judge the referee saw, not the code alone: a code freed can go to another device.

    /** Gives [judge], while still waiting, the lowest free number and sends them the bout. With every number then held, every other waiting judge is let go as full. */
    override fun accept(judge: WaitingJudge<D>) {
        if (judge !in judges.waiting) return
        val accepted = judges.accept(judge.code)
        (judges.waiting - judge - accepted.waiting.toSet()).forEach { letGo(it.device, JUDGES_FULL_TEXT) }
        place(accepted)
        advertise()
        sendBout(judge.device)
    }

    /** Lets [judge], while still waiting, go, holding no place. Nothing in the bout changes. */
    override fun refuse(judge: WaitingJudge<D>) {
        if (judge !in judges.waiting) return
        letGo(judge.device)
        place(judges.refuse(judge.code))
    }

    // A joined scoreboard has a place, waits for the referee and is let go by the rules of a judge.

    /** Frees the place of the joined scoreboard of [number], and drops its link if it is connected. A pool given to it stays with it. */
    override fun removeScoreboard(number: Int) {
        scoreboards.list.places[number]?.device?.let { letGo(it, LET_GO_TEXT) }
        scoreboards = scoreboards.remove(number)
    }

    /** Gives [scoreboard], while still waiting, a place, and has the scores of a pool of the tournament it has come back. With four places then held, every other one waiting is let go as full. */
    override fun acceptScoreboard(scoreboard: WaitingJudge<D>) {
        val waiting = scoreboards.list.waiting
        if (scoreboard !in waiting) return
        scoreboards = scoreboards.accept(scoreboard.code, followed)
        (waiting - scoreboard - scoreboards.list.waiting.toSet()).forEach { letGo(it.device, JUDGES_FULL_TEXT) }
        sendBout(scoreboard.device)
    }

    /** Lets [scoreboard], while still waiting, go, holding no place. */
    override fun refuseScoreboard(scoreboard: WaitingJudge<D>) {
        if (scoreboard !in scoreboards.list.waiting) return
        letGo(scoreboard.device)
        scoreboards = scoreboards.refuse(scoreboard.code)
    }

    /** Gives the [pool]th pool of the tournament, as the shared pool [text], to the joined scoreboard of [number], which is told that it waits. */
    override fun give(number: Int, pool: Int, text: String) = tell(scoreboards.give(number, pool, text))

    /** Follows the open [tournament]: a pool no longer with another scoreboard is given and taken no more, and with none open, or once its elimination started, Scoreboards can join switches off. */
    override fun follow(tournament: Tournament?) {
        followed = tournament
        if (tournament?.canBeJoined == true) tell(scoreboards.following(tournament)) else stopScoreboards(OVER_TEXT)
    }

    /** Keeps [joined], and tells each scoreboard what changed for it. */
    private fun tell(joined: JoinedScoreboards<D>) {
        scoreboards = joined
        joined.devices.forEach(::sendBout)
    }

    /** Tells [onEnded] of each pool held in [before] that is held no more, once a scoreboard said which pool it has. */
    private fun endedSince(before: JoinedScoreboards<D>) = (before.held - scoreboards.held).forEach { onEnded(it) }

    /**
     * Sends the referee's [bout] to the judges and spectators when what they see of it changed, and has the spectators read the
     * [onDeck] line, null for none, the open [tournament], null for none, and whether the bout has begun, when one of those did.
     */
    override fun publish(bout: BoutState, onDeck: String?, tournament: Tournament?) {
        // Kept also with Spectators off, for when it is switched on. The bout timer publishes at every frame: the
        // tournament's text is written only when it can have changed.
        if (tournament != this.tournament || onDeck.orEmpty() != this.onDeck) sentTournament = SentTournament(tournament, onDeck)
        this.tournament = tournament
        this.onDeck = onDeck.orEmpty()
        if (number == null) return
        // Choosing another ruleset ends every request to join: the judge's device shows "Disconnected".
        val ruleset = bout.nextSettings.inEffect.ruleset
        if (ruleset != chosen && judges.waiting.isNotEmpty()) {
            judges.waiting.forEach { letGo(it.device) }
            place(judges.copy(waiting = emptyList()))
        }
        chosen = ruleset
        write(bout)
        (connected + spectators).forEach(::sendBout)
    }

    /**
     * Advertises the link version, the count of judges holding a place, gone ones included, the number, which a judge's or
     * spectator's device lists the scoreboard by, and which of Judges, Spectators and Scoreboards can join is on: as service
     * data, or as the local name. A read of [LINK_ROLES] answers the same from then on.
     */
    private fun advertise() {
        val number = number ?: return
        if (!isOpen) return
        advertised = advertisedBytes(judges.places.size, number, judgesOn, spectatorsOn, scoreboardsOn)
        peripheral.advertise(advertised, advertisedName(judges.places.size, number, judgesOn, spectatorsOn, scoreboardsOn))
    }

    /**
     * Where a notification cannot go to one device alone: [READ_TEXT] to every device subscribed, once what any judge,
     * spectator or device let go would be sent, or what a spectator reads apart from the bout, has changed. Each then reads its
     * own value (ADR 0044).
     */
    private fun sendRead() {
        val values = (connected + spectators + judges.waiting.map { it.device } + scoreboards.devices + lettingGo.keys).associateWith { checkNotNull(valueFor(it)) }
        val reads = spectatorReads
        if (values.all { (device, value) -> sent[device].contentEquals(value) } && spectators.all { sentSpectatorReads[it] == reads }) return
        sent.clear()
        sent += values
        sentSpectatorReads += spectators.associateWith { reads }
        peripheral.notifyAll(READ_TEXT.encodeToByteArray())
    }

    // One notification at a time to each judge or spectator: the next goes once the last is sent, with the bout as it is then.
    // A spectator's device is told to read the "On deck" line and the tournament, by READ_TEXT, once the bout is sent. A device let go is told once.
    private fun sendBout(device: D) {
        if (!peripheral.notifiesOneDevice) return sendRead()
        if (device in lettingGo) return
        val text = valueFor(device) ?: return
        if (device in notifying) return
        if (!sent[device].contentEquals(text)) {
            if (!peripheral.notify(device, text)) return
            sent[device] = text
        } else {
            val reads = spectatorReads
            if (device !in spectators || sentSpectatorReads[device] == reads) return
            if (!peripheral.notify(device, READ_TEXT.encodeToByteArray())) return
            sentSpectatorReads[device] = reads
        }
        notifying += device
    }

    /** The judge's number of [device], or null for a device that is no judge. */
    private fun numberOf(device: D): Int? = judges.places.entries.firstOrNull { it.value.device == device }?.key

    /** The bout [device] is sent: with the referee's name for a judge holding a place, without for a spectator, or null for any other device. */
    private fun boutFor(device: D): ByteArray? = when {
        numberOf(device) != null -> textForJudges
        device in spectators -> text
        else -> null
    }

    /** Whether [device] is sent the bout: a judge holding a place, or a spectator. */
    private fun follows(device: D): Boolean = boutFor(device) != null

    /**
     * The value [device] is sent on the bout characteristic, worked out here alone: for a device let go, the text it was let
     * go with, [JUDGES_FULL_TEXT] or empty; the bout for a judge or spectator; the code for a waiting judge; for a joined
     * scoreboard, what it is told of its request and its pool, and no bout; and nothing for any other device.
     */
    private fun valueFor(device: D): ByteArray? = lettingGo[device]
        ?: boutFor(device)
        ?: judges.waiting.firstOrNull { it.device == device }?.let { waitingText(it.code).encodeToByteArray() }
        ?: scoreboards.told(device)?.encodeToByteArray()

    /**
     * What a read of [characteristic] by [device] answers. What the scoreboard advertises reads the same for every device.
     * The "On deck" line reads for a spectator alone, and for one let go as it was last told to read it, until its link drops:
     * an empty line would take the last one off its display (ADR 0049). The tournament reads for a spectator alone (ADR 0051), on [LINK_TOURNAMENT_HEAD] and the [LINK_TOURNAMENT_PARTS]. The bout characteristic reads what [device] is notified on it, and nothing for a device it notifies nothing (ADR 0043).
     * A device let go with a reason, where a notification cannot go to one device alone, has its link dropped once it read it.
     * [LINK_TOURNAMENT] reads what a scoreboard asked for, a part of its own pool or which tournament this is, and nothing for any other device.
     */
    fun read(device: D, characteristic: String): ByteArray {
        if (characteristic == LINK_ROLES) return advertised
        if (characteristic == LINK_TOURNAMENT) return parts[device] ?: ByteArray(0)
        if (characteristic == LINK_ON_DECK) return (if (device in spectators) onDeck else sentSpectatorReads[device]?.onDeck.orEmpty()).encodeToByteArray()
        if (characteristic == LINK_TOURNAMENT_HEAD || characteristic in LINK_TOURNAMENT_PARTS) return if (device in spectators) sentTournament.read(characteristic, begun) else ByteArray(0)
        val value = valueFor(device) ?: return ByteArray(0)
        if (!peripheral.notifiesOneDevice && device in lettingGo) peripheral.later(READ_SENT_MILLIS) { if (device in lettingGo) peripheral.drop(device) }
        return value
    }

    /**
     * Takes [text], which [device] wrote to [characteristic]. A write to [LINK_TOURNAMENT] is answered once this returns, so
     * that the part it asks for is there to read.
     */
    fun wrote(device: D, characteristic: String, text: String) {
        when (characteristic) {
            LINK_CALL -> numberOf(device)?.let { onCall(it, text) }
            LINK_JUDGE -> if (isOpen) {
                noScoreboard(device)
                ids[device] = readJoin(text)
            }
            LINK_SPECTATOR -> if (isOpen) {
                noScoreboard(device)
                watching += device
            }
            LINK_TOURNAMENT -> if (!isOpen || !requested(device, readTournamentRequest(text))) return
            else -> return
        }
        // A peripheral that cannot notify one device alone does not say which device subscribed: the write places it.
        if (!peripheral.notifiesOneDevice && characteristic != LINK_CALL) subscribed(device)
    }

    /** Takes the [request] of a scoreboard on [device], null for none that reads. True where it asks to join, and subscribing is to follow. */
    private fun requested(device: D, request: TournamentRequest?): Boolean {
        when (request) {
            is TournamentRequest.Join -> {
                // The same device can have judged or followed the bout just before, over a link not yet known to be gone.
                watching -= device
                ids -= device
                spectators -= device
                val left = judges.drop(device)
                if (left != judges) place(left)
                joining[device] = request
            }
            is TournamentRequest.Has -> {
                val before = scoreboards
                tell(before.has(device, request.pool))
                endedSince(before)
            }
            is TournamentRequest.Part -> parts = scoreboards.part(device, request)?.let { parts + (device to it.encodeToByteArray()) } ?: (parts - device)
            is TournamentRequest.Scores -> scoreboards.takesFrom(device)?.let { pool -> returned.add(device, request)?.let { onReturned(pool, it) } }
            TournamentRequest.Which -> followed?.takeIf { scoreboardsOn }?.let { parts = parts + (device to it.whichText.encodeToByteArray()) }
            TournamentRequest.Leave -> {
                scoreboards = scoreboards.leave(device)
                sent -= device
            }
            null -> Unit
        }
        return request is TournamentRequest.Join
    }

    /** Takes [device] as no joined scoreboard's: it goes on as a judge's or spectator's, over a link not yet known to be gone. Its place is held. */
    private fun noScoreboard(device: D) {
        joining -= device
        parts = parts - device
        returned.drop(device)
        scoreboards = scoreboards.drop(device)
    }

    /**
     * Takes the scoreboard on [device], which subscribed, back in its place, or as waiting for the referee. With four places
     * held it is let go as full, and so is one that connects again by itself with no place held for it.
     */
    private fun joined(device: D, join: TournamentRequest.Join) {
        if (!scoreboardsOn) return peripheral.drop(device)
        val before = scoreboards
        if (!before.takesBack(join)) return letGo(device, LET_GO_TEXT)
        val asked = before.ask(join, device) ?: return letGo(device, JUDGES_FULL_TEXT)
        scoreboards = asked
        returned.drop(device)
        // Told again also where it was before, over a link not yet known to be gone.
        sent -= device
        notifying -= device
        sendBout(device)
        endedSince(before)
    }

    // A device is the judge once it has written its identifier and subscribes to the bout, and the spectator once it has
    // written to LINK_SPECTATOR and subscribes, so a watch or headphones connected to the phone are neither. Where the
    // peripheral cannot tell which device subscribed, its write alone makes it either.

    /** Takes [device] subscribing to the bout. */
    fun subscribed(device: D) {
        // A request that reached the service closed on leaving the foreground joins nothing.
        if (!isOpen) return
        lettingGo -= device
        joining.remove(device)?.let { return joined(device, it) }
        // A spectator holds no place, and needs no acceptance. One subscribing again, over a new link before the old one is
        // known to be gone, is sent the bout again.
        if (device in watching) {
            watching -= device
            if (spectatorsOn) {
                spectators += device
                sent -= device
                sentSpectatorReads -= device
                notifying -= device
                sendBout(device)
            } else {
                peripheral.drop(device)
            }
            return
        }
        if (follows(device)) return
        val joining = ids[device] ?: return
        // A scoreboard with Spectators on alone takes no judge.
        if (!judgesOn) {
            peripheral.drop(device)
            return
        }
        // Back in a place held with no acceptance, or else waiting for the referee. With every number held the judge is let
        // go, and finds the scoreboard full.
        val asked = judges.ask(joining.first, device, joining.second)
        if (asked == null) {
            peripheral.drop(device)
            return
        }
        place(asked)
        advertise()
        sendBout(device)
    }

    /** Takes the notification to [device] as sent, or as failed where not [delivered]: a bout that did not arrive goes again, and so does being told to read. */
    fun notified(device: D, delivered: Boolean) {
        notifying -= device
        if (!delivered) {
            sent -= device
            sentSpectatorReads -= device
        }
        sendBout(device)
    }

    /** Takes the link of [device] as dropped: a judge or joined scoreboard shows as gone, holding its place. */
    fun dropped(device: D) {
        noScoreboard(device)
        ids -= device
        watching -= device
        lettingGo -= device
        sent -= device
        sentSpectatorReads -= device
        notifying -= device
        if (device in spectators) spectators -= device
        val dropped = judges.drop(device)
        if (dropped != judges) place(dropped)
    }

    /** Takes advertising as failed because this device cannot advertise: Judges, Spectators and Scoreboards can join switch off. */
    fun cannotAdvertise() {
        stop()
        cannotHost = true
    }

    /**
     * Leaving the foreground drops each link: Judges, Spectators and Scoreboards can join stay on with their number, and the
     * judges and joined scoreboards show as gone, but the scoreboard is not advertised; each of their devices shows "Disconnected".
     */
    fun leaveForeground() {
        if (isOpen) close()
    }

    /**
     * Back in the foreground, a scoreboard with one of the three on is advertised again under the same number. With
     * Bluetooth switched off while away, they switch off instead, rather than show on with nobody able to join.
     */
    fun returnToForeground() {
        if (number == null || isOpen) return
        isOpen = peripheral.open(this)
        if (!isOpen || !peripheral.bluetoothOn) stop() else advertise()
    }
}
