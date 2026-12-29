package io.github.iirorantanen.hemascorepad

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import io.github.iirorantanen.hemascorepad.bout.AboutText

/**
 * What the Screen leaves to the version of the scoreboard it runs in, the Android app or the desktop app (ADR 0041): what
 * the device has, the texts the build writes, sharing, saving a file, and asking for what the link to judges needs.
 */
interface Platform {
    /** Whether the device can vibrate. Where it cannot, the Device section of the settings says so. */
    val vibrates: Boolean

    /** Whether the device has volume buttons the scoreboard can take: the settings then show their switch. */
    val volumeButtons: Boolean

    /** Whether Film a bout shows: only on a device with a rear camera. */
    val canFilm: Boolean get() = false

    /** Whether Judge a bout and Follow a bout show: where the device can follow a scoreboard, not only host one. */
    val canFollow: Boolean get() = true

    /** The Spectator window switch, which opens and closes the spectator window, where the version has one: the desktop app and the Android app. */
    val spectatorWindowSwitch: MutableState<Boolean>? get() = null

    /** The line under the Spectator window switch, which says where the spectator window shows. */
    val spectatorWindowNote: String get() = ""

    /** Whether the spectator window has no second screen to show on: with the switch on, a second line under it says so. */
    val noSecondScreen: Boolean get() = false

    /**
     * Whether this is the Android app's main edition on a TV (ADR 0056): it then opens on the list of Follow a bout in place of this device's
     * own bout, a remote moves a highlight between the controls, and nothing scores.
     */
    val onTv: Boolean get() = false

    /** What the device is called in a line about it: the phone, the computer or the TV. */
    val deviceName: String get() = "phone"

    /** The line under About: the release number, or what a test build names in its place. */
    val release: String

    /** The licence texts, the privacy text or the manual. */
    fun text(text: AboutText): String

    /** The moment a result was kept, in the device's own date and time formats. */
    fun keptAt(epochMilliseconds: Long): String

    /** Today as yyyy-mm-dd, the day of export of a Pool report or a Tournament report. */
    fun today(): String

    /** Sends [text] where the referee chooses, through the device's share sheet, and gives false. Where the device has none, copies it and gives true. */
    fun share(text: String): Boolean

    /**
     * Export report's save dialog. Returns what opens it with the suggested file name: the referee picks where the [report]
     * goes, and [onSaved] takes whether the write failed. A cancel saves nothing, and no write has failed.
     */
    @Composable
    fun rememberSaveReport(report: () -> String?, onSaved: (failed: Boolean) -> Unit): (name: String) -> Unit

    /** Sets what the system draws over the display for a theme that is [light]. Nothing, where the scoreboard has a window of its own. */
    @Composable
    fun SystemBars(light: Boolean) {}

    /** Inside each dialog: keeps the volume buttons from changing the volume while [volumeButtonsScore], where a dialog gets the keys. */
    @Composable
    fun DialogKeys(volumeButtonsScore: Boolean) {}

    /**
     * Asks for what hosting judges or spectators needs, then calls [onReady]. Returns what starts the asking. A refusal, or
     * a device that cannot host, calls [onProblem] with the line to show instead, [cannotHost] for the latter.
     */
    @Composable
    fun rememberHosting(cannotHost: String, onProblem: (String) -> Unit, onReady: () -> Unit): () -> Unit = onReady

    /** As [rememberHosting], for finding the scoreboards nearby, and with [filming] for filming one too. */
    @Composable
    fun rememberFinding(filming: Boolean, onProblem: (String) -> Unit, onReady: () -> Unit): () -> Unit = onReady

    /** Whether Location is switched on, where finding scoreboards needs it, followed while shown. True where it needs none. */
    @Composable
    fun locationOn(): Boolean = true

    /** Film a bout (ADR 0038), in place of this device's bout, where [canFilm]. */
    @Composable
    fun FilmABout(judging: Judging, judges: Link<*>) {}
}
