package io.github.iirorantanen.hemascorepad

import io.github.iirorantanen.hemascorepad.bout.BoutState
import io.github.iirorantanen.hemascorepad.bout.Fencer
import io.github.iirorantanen.hemascorepad.bout.FollowedTournament
import io.github.iirorantanen.hemascorepad.bout.JUDGE_LINK_VERSION
import io.github.iirorantanen.hemascorepad.bout.JoinedScoreboards
import io.github.iirorantanen.hemascorepad.bout.JudgeList
import io.github.iirorantanen.hemascorepad.bout.MAX_JUDGES
import io.github.iirorantanen.hemascorepad.bout.Role
import io.github.iirorantanen.hemascorepad.bout.Tournament
import io.github.iirorantanen.hemascorepad.bout.WaitingJudge
import io.github.iirorantanen.hemascorepad.bout.readAdvertised
import io.github.iirorantanen.hemascorepad.bout.readAdvertisedName
import io.github.iirorantanen.hemascorepad.bout.showsTournamentView

/** The line under Judges, under Spectators and under Scoreboards can join on a [device], the phone or the computer, that cannot host them. */
fun cannotHost(device: String) = "This $device cannot host judges"
fun cannotHostSpectators(device: String) = "This $device cannot host spectators"
fun cannotHostScoreboards(device: String) = "This $device cannot host scoreboards"

/** The line in place of what was switched on or opened, where Bluetooth is off. */
const val BLUETOOTH_OFF = "Bluetooth is off"

/**
 * A scoreboard with Judges, Spectators or Scoreboards can join on, as a device finds it nearby, with which of the three is
 * on, and whether four judges hold its places. One of another release shows in every list, as what it has on cannot be read.
 */
class NearbyScoreboard<D>(val device: D, val number: Int, val full: Boolean, val sameRelease: Boolean, val judges: Boolean, val spectators: Boolean, val scoreboards: Boolean)

/**
 * The scoreboard a scan result of [device] tells of: read from its [serviceData], whatever its name, or where it has none
 * from its local [name] (ADR 0042). Null when neither tells of one, and the result is skipped.
 */
fun <D> nearbyScoreboard(device: D, serviceData: ByteArray?, name: String?): NearbyScoreboard<D>? {
    val data = (if (serviceData != null) readAdvertised(serviceData) else name?.let(::readAdvertisedName)) ?: return null
    // The version comes first in every release; the rest is read as this release writes it.
    val sameRelease = data.version == JUDGE_LINK_VERSION
    // A scoreboard of another release shows in every list, as Different release.
    return NearbyScoreboard(
        device,
        number = data.number,
        full = data.judges >= MAX_JUDGES,
        sameRelease = sameRelease,
        judges = !sameRelease || data.judgesOn,
        spectators = !sameRelease || data.spectatorsOn,
        scoreboards = !sameRelease || data.scoreboardsOn,
    )
}

/**
 * The scoreboard a judge's device follows: its [number], the identifier this device joins it with, held in memory only
 * until Leave, its bout once one arrived, the judge's own side arrangement, the line that shows in place of "Judging
 * scoreboard <number>" while the device does not follow it, the hits the judge entered for the exchange in progress,
 * whether the judge sent them as the call, the [code] the scoreboard gave while the judge waits for the referee, and
 * My name as it was on joining, which the settings, closed while joined, cannot change. The [refereeName] came with the
 * bout, held in memory only, until the link drops. A [spectating] device follows the bout in the referee's side arrangement,
 * and enters nothing. A [filming] one is a spectator's device under Film a bout (ADR 0038), whose Swap leaves the strip
 * [flipped] against the referee's side arrangement. A spectating device alone gets [onDeck], the referee's "On deck" line,
 * or null for none, and one not filming the open [tournament], held in memory only, or null before any was read.
 */
data class Judging(
    val number: Int,
    val id: String,
    val myName: String = "",
    val spectating: Boolean = false,
    val filming: Boolean = false,
    val flipped: Boolean = false,
    val bout: BoutState? = null,
    val refereeName: String? = null,
    val sidesSwapped: Boolean? = null,
    val away: String? = null,
    val hits: Map<Fencer, Int> = emptyMap(),
    val sent: Boolean = false,
    val code: Int? = null,
    val onDeck: String? = null,
    val tournament: FollowedTournament? = null,
) {
    val disconnected: Boolean get() = away != null

    /** Whether the display shows the tournament view in place of the bout. */
    val showsTournamentView: Boolean get() = bout?.showsTournamentView(tournament) == true

    /** The bout as the judge's display shows it, with the judge's hits, or null before the first arrived. */
    val shown: BoutState? get() = bout?.copy(sidesSwapped = sidesSwapped ?: bout.sidesSwapped, hits = hits)
}

/**
 * The tournament this scoreboard joined (ADR 0050), by the [number] of the scoreboard that hosts it, held in memory only
 * until Leave: the identifier this device joins it with, the [role] chosen last, which a pool given to it opens under, the [code]
 * it waits under, whether the host [accepted] it, and the line that shows while it is not connected. While the host is
 * [holding] its place, as far as it told, this device connects again by itself (ADR 0052). Of the pool this device has:
 * whether everything recorded in it was [scoresSent] and arrived, and whether the tournament takes [noMore] of it.
 */
data class JoinedTournament(
    val number: Int,
    val id: String,
    val role: Role,
    val code: Int? = null,
    val accepted: Boolean = false,
    val away: String? = null,
    val holding: Boolean = false,
    val scoresSent: Boolean = false,
    val noMore: Boolean = false,
)

/** The scoreboard's side of the [Link], which [ScoreboardLink] fills in, where each member is described. [D] is a device of the link. */
interface Hosting<D> {
    val number: Int?
    val judgesOn: Boolean
    val spectatorsOn: Boolean
    val scoreboardsOn: Boolean
    val scoreboards: JoinedScoreboards<D>
    val spectators: Set<D>
    val judges: JudgeList<D>
    var onJudges: (Set<Int>) -> Unit
    var onCall: (Int, String) -> Unit
    var onReturned: (Int, String) -> Unit
    var onEnded: (Int) -> Unit
    val cannotHost: Boolean

    fun host(bout: BoutState)

    fun hostSpectators(bout: BoutState)

    fun stopHosting()

    fun stopSpectators()

    fun remove(number: Int)

    fun accept(judge: WaitingJudge<D>)

    fun refuse(judge: WaitingJudge<D>)

    fun publish(bout: BoutState, onDeck: String?, tournament: Tournament? = null)

    fun hostScoreboards(bout: BoutState)

    fun stopScoreboards()

    fun removeScoreboard(number: Int)

    fun acceptScoreboard(scoreboard: WaitingJudge<D>)

    fun refuseScoreboard(scoreboard: WaitingJudge<D>)

    fun give(number: Int, pool: Int, text: String)

    fun follow(tournament: Tournament?)
}

/**
 * The link between a referee's scoreboard and the judges' and spectators' devices, as the Screen and the view model use
 * it. The Android app fills it in over Bluetooth LE, where each member is described, and the desktop app on Linux its
 * scoreboard's side over BlueZ (ADR 0044).
 * [D] is a device of the link.
 */
interface Link<D> : Hosting<D> {
    val nearby: Map<String, NearbyScoreboard<D>>
    val judging: Judging?

    fun scan()

    fun stopScan()

    fun join(scoreboard: NearbyScoreboard<D>, myName: String)

    fun spectate(scoreboard: NearbyScoreboard<D>, filming: Boolean = false)

    fun joinAgain()

    fun swap()

    fun enterHit(fencer: Fencer, hit: Int)

    fun sendCall()

    fun leave()

    val joined: JoinedTournament?

    /** Takes the shared pool a tournament's host gave this scoreboard, as text, with the role to open it under, and gives [Scoreboard.sharedPoolKey] once added, or null where it was not. */
    var onPool: (String, Role) -> String?

    fun joinTournament(scoreboard: NearbyScoreboard<D>, role: Role, myName: String)

    fun joinTournamentAgain(myName: String)

    fun leaveTournament()

    fun holdPool(key: String?, pool: String?, role: Role?)

    fun leaveForeground()

    fun returnToForeground()

    fun end()
}
