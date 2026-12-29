package io.github.iirorantanen.hemascorepad.bout

// The words of the control bar, the bout timer, the new-bout question and the settings, here so both UIs use the same ones.

/** Undo's screen reader name in the control bar. */
const val UNDO_NAME = "Undo the most recent entry"

/** Log's screen reader name in the control bar. */
const val SHOW_POINT_LOG_NAME = "Show the point log"

/** Swap's screen reader name in the control bar. */
const val SWAP_NAME = "Swap sides"

/** New bout, in the control bar and as the confirm of the new-bout question. */
const val NEW_BOUT_TEXT = "New bout"

/** New bout's screen reader name in the control bar. */
const val NEW_BOUT_NAME = "Start a new bout"

/** The settings control's screen reader name in the control bar. */
const val OPEN_SETTINGS_NAME = "Open the settings"

/** The step that takes 5 seconds off a paused bout timer, as a screen reader names it. */
const val TIMER_DOWN_NAME = "Take 5 seconds off the bout timer"

/** The step that adds 5 seconds to a paused bout timer, as a screen reader names it. */
const val TIMER_UP_NAME = "Add 5 seconds to the bout timer"

/** The bout timer as a screen reader names it, with its reading: "Bout timer 2:59". */
val BoutState.timerName: String get() = "Bout timer ${reading(timeRemaining)}"

/** The line below the bout timer's reading under an exchange limit, "Exchanges 3 of 8", or null where the limit is off. */
val BoutState.exchangeCountText: String? get() =
    if (settings.ruleset.exchangeLimitOn) "Exchanges $exchangesStanding of ${settings.ruleset.exchangeLimit}" else null

/** The line directly below the bout timer's reading in an extra time, "Extra time", or "Extra time 2" in the second, or null before one. */
val BoutState.extraTimeText: String? get() = if (extraTimes > 0) extraTimeText(extraTimes) else null

/** The [number]th extra time: "Extra time", or from the second on "Extra time 2". */
internal fun extraTimeText(number: Int): String = if (number == 1) "Extra time" else "Extra time $number"

/** The control under [needsWinnerText] that starts an extra time, as it reads and as a screen reader names it. */
const val START_EXTRA_TIME = "Start extra time"

/** The question before New bout clears the bout. */
val NEW_BOUT_QUESTION = QuestionText(
    "Start a new bout?",
    "This clears the score, the point log, the bout timer and the fencers' names.",
    "Keep the current bout",
    NEW_BOUT_TEXT,
    "Clear the current bout",
)

/** The line the new-bout question adds once the bout has begun. */
const val RESULT_KEPT_NOTE = "The result is kept in Results."

/** The switch of simple mode, at the top of the settings. */
const val SIMPLE_MODE_NAME = "Simple mode"

/** The note under the simple mode switch. */
const val SIMPLE_MODE_NOTE = "Off shows every setting."

/** [this] fencer's name field in the settings, as a screen reader names it: "Red's name". */
val Fencer.nameFieldName: String get() = "$label's name"

/** The note under the ruleset choice. */
const val RULESET_NOTE = "A ruleset sets its own bout length and point cap."

/** The bout length's row, in the settings and the ruleset editor. */
const val BOUT_LENGTH_NAME = "Bout length"

/** The bout length as its step controls name it: "Lower the bout length by 30 s". */
const val BOUT_LENGTH_STEP_NAME = "bout length"

/** The switch of the count-up bout timer. */
const val COUNT_UP_NAME = "Count up"

/** The note under the count-up switch. */
const val COUNT_UP_NOTE = "The bout timer counts up from 0:00, runs on past the bout length through the last exchange, and pauses when that exchange is entered."

/** The point cap's row, in the settings and the ruleset editor. */
const val POINT_CAP_NAME = "Point cap"

/** The point cap as its step controls name it: "Lower the point cap by 1". */
const val POINT_CAP_STEP_NAME = "point cap"

/** The hit points' row, in the point cap's place under a ruleset with hit points. */
const val HIT_POINTS_NAME = "Hit points"

/** The hit points as their step controls name them: "Lower the hit points by 1". */
const val HIT_POINTS_STEP_NAME = "hit points"

/** The switch that pauses the bout timer at each entry; in the Android app also what a tap on a running bout timer does. */
const val PAUSE_TIMER_NAME = "Pause the bout timer"

/** The note under the pause switch. */
const val PAUSE_TIMER_NOTE = "Each point, hit, deduction, double and warning pauses the bout timer."

/** The switch that opens and closes the spectator window. */
const val SPECTATOR_WINDOW_NAME = "Spectator window"

/** The title of the spectator window on a computer, beside the main window titled [name]. */
fun spectatorWindowTitle(name: String): String = "$name – $SPECTATOR_WINDOW_NAME"

/** The note under the Spectator window switch on a computer, in the desktop app and the browser version. */
const val SPECTATOR_WINDOW_NOTE = "Shows the bout, with no controls, in a window of its own for a second screen. Between a tournament's bouts it shows the tournament."

/** What About shows in place of the release number on a test build. */
const val TEST_BUILD_TEXT = "Test build"

/** The line under the release in About. */
const val MADE_BY_TEXT = "Made by Iiro Rantanen"

/** A link About shows, under [MADE_BY_TEXT]: the [text] it shows, the [address] a tap opens, and what a screen reader calls it in [openName]. */
enum class AboutLink(val text: String, val address: String, val openName: String) {
    GITHUB(REPOSITORY, "https://$REPOSITORY", "Open the GitHub repository"),
    EMAIL(EMAIL_ADDRESS, "mailto:$EMAIL_ADDRESS", "Write an email to $EMAIL_ADDRESS"),
}

private const val REPOSITORY = "github.com/iirorantanen/hema-scorepad"
private const val EMAIL_ADDRESS = "hema-scorepad@proton.me"

/** A step control of a setting, as a screen reader names it: "Lower the bout length by 30 s", or [up] "Raise the point cap by 1". */
fun stepControlName(name: String, step: String, up: Boolean): String = "${if (up) "Raise" else "Lower"} the $name by $step"

/** A text About opens, by its [title], and what a screen reader calls it in [showName] and [closeName]. */
enum class AboutText(val title: String, private val what: String) {
    LICENCES("Licences", "licences"),
    PRIVACY("Privacy", "privacy text"),
    MANUAL("Manual", "manual"),
    ;

    /** The control that opens the text, as a screen reader names it: "Show the privacy text". */
    val showName: String get() = "Show the $what"

    /** The text's Close, as a screen reader names it: "Close the privacy text". */
    val closeName: String get() = "Close the $what"
}
