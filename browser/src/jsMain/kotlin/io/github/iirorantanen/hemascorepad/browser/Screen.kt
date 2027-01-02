package io.github.iirorantanen.hemascorepad.browser

import io.github.iirorantanen.hemascorepad.bout.ADD_FENCER
import io.github.iirorantanen.hemascorepad.bout.ADD_HIT_VALUE
import io.github.iirorantanen.hemascorepad.bout.ADD_SHARED_POOL
import io.github.iirorantanen.hemascorepad.bout.ADD_SHARED_RULESET
import io.github.iirorantanen.hemascorepad.bout.ADD_SHARED_RULESET_NAME
import io.github.iirorantanen.hemascorepad.bout.ADD_SHARED_TABLE_ORDER
import io.github.iirorantanen.hemascorepad.bout.ADD_SHARED_TABLE_ORDER_NAME
import io.github.iirorantanen.hemascorepad.bout.AboutLink
import io.github.iirorantanen.hemascorepad.bout.AboutText
import io.github.iirorantanen.hemascorepad.bout.BELOW_ZERO_NAME
import io.github.iirorantanen.hemascorepad.bout.BOUTS_NOT_COUNTED
import io.github.iirorantanen.hemascorepad.bout.BOUT_LENGTH_NAME
import io.github.iirorantanen.hemascorepad.bout.BOUT_LENGTH_STEP_NAME
import io.github.iirorantanen.hemascorepad.bout.BOUT_LENGTH_STEP_TEXT
import io.github.iirorantanen.hemascorepad.bout.BRONZE_MATCH
import io.github.iirorantanen.hemascorepad.bout.BRONZE_MATCH_AT_FIRST
import io.github.iirorantanen.hemascorepad.bout.BoutState
import io.github.iirorantanen.hemascorepad.bout.CAMERA_PICTURE_NAME
import io.github.iirorantanen.hemascorepad.bout.CANCEL_RULESET
import io.github.iirorantanen.hemascorepad.bout.CANCEL_TABLE_ORDER
import io.github.iirorantanen.hemascorepad.bout.CHANGE_ROLE_NAME
import io.github.iirorantanen.hemascorepad.bout.CLICKER_LINE
import io.github.iirorantanen.hemascorepad.bout.CLOSE_POOL_NAME
import io.github.iirorantanen.hemascorepad.bout.CLOSE_RESULTS_NAME
import io.github.iirorantanen.hemascorepad.bout.CLOSE_TOURNAMENT_VIEW_NAME
import io.github.iirorantanen.hemascorepad.bout.CONFIRM_THE_EXCHANGE
import io.github.iirorantanen.hemascorepad.bout.COUNT_UP_NAME
import io.github.iirorantanen.hemascorepad.bout.COUNT_UP_NOTE
import io.github.iirorantanen.hemascorepad.bout.ClickerKey
import io.github.iirorantanen.hemascorepad.bout.DELETE_ALL_RESULTS
import io.github.iirorantanen.hemascorepad.bout.DELETE_ALL_RESULTS_NAME
import io.github.iirorantanen.hemascorepad.bout.DELETE_RULESET
import io.github.iirorantanen.hemascorepad.bout.DELETE_TABLE_ORDER
import io.github.iirorantanen.hemascorepad.bout.DOUBLES_COUNT_NOTE
import io.github.iirorantanen.hemascorepad.bout.DOUBLE_LIMIT_NAME
import io.github.iirorantanen.hemascorepad.bout.DOUBLE_LIMIT_STEP_NAME
import io.github.iirorantanen.hemascorepad.bout.DOUBLE_POINTS
import io.github.iirorantanen.hemascorepad.bout.EACH_HIT_COUNTS_NAME
import io.github.iirorantanen.hemascorepad.bout.EDIT_NAMES
import io.github.iirorantanen.hemascorepad.bout.EDIT_NAMES_NAME
import io.github.iirorantanen.hemascorepad.bout.EDIT_RULESET
import io.github.iirorantanen.hemascorepad.bout.EDIT_TABLE_ORDER
import io.github.iirorantanen.hemascorepad.bout.EXCHANGE_LIMITS
import io.github.iirorantanen.hemascorepad.bout.EXCHANGE_LIMIT_NAME
import io.github.iirorantanen.hemascorepad.bout.EXCHANGE_LIMIT_STEP_NAME
import io.github.iirorantanen.hemascorepad.bout.EXPORT_REPORT
import io.github.iirorantanen.hemascorepad.bout.Elimination
import io.github.iirorantanen.hemascorepad.bout.FEWEST_IN_POOL
import io.github.iirorantanen.hemascorepad.bout.FILMING_MARK
import io.github.iirorantanen.hemascorepad.bout.FILM_A_BOUT
import io.github.iirorantanen.hemascorepad.bout.FILM_A_BOUT_LINE
import io.github.iirorantanen.hemascorepad.bout.FILM_A_BOUT_NAME
import io.github.iirorantanen.hemascorepad.bout.FOLLOW_A_BOUT
import io.github.iirorantanen.hemascorepad.bout.FOLLOW_A_BOUT_NAME
import io.github.iirorantanen.hemascorepad.bout.FORMAT_CHOICES
import io.github.iirorantanen.hemascorepad.bout.FORMAT_LABEL
import io.github.iirorantanen.hemascorepad.bout.Fencer
import io.github.iirorantanen.hemascorepad.bout.GOING_ON_LABEL
import io.github.iirorantanen.hemascorepad.bout.HANDED_OVER_NOTE
import io.github.iirorantanen.hemascorepad.bout.HAND_BACK
import io.github.iirorantanen.hemascorepad.bout.HAND_OVER
import io.github.iirorantanen.hemascorepad.bout.HIGHER_MINUS_LOWER_NAME
import io.github.iirorantanen.hemascorepad.bout.HIT_POINTS_NAME
import io.github.iirorantanen.hemascorepad.bout.HIT_POINTS_STEP_NAME
import io.github.iirorantanen.hemascorepad.bout.HIT_POINTS_WAY_NAME
import io.github.iirorantanen.hemascorepad.bout.HIT_VALUES
import io.github.iirorantanen.hemascorepad.bout.JOIN_AGAIN
import io.github.iirorantanen.hemascorepad.bout.JOIN_A_TOURNAMENT
import io.github.iirorantanen.hemascorepad.bout.JOIN_A_TOURNAMENT_NAME
import io.github.iirorantanen.hemascorepad.bout.JUDGE_A_BOUT
import io.github.iirorantanen.hemascorepad.bout.JUDGE_A_BOUT_NAME
import io.github.iirorantanen.hemascorepad.bout.KEEP_NAMES
import io.github.iirorantanen.hemascorepad.bout.KEEP_ROLE
import io.github.iirorantanen.hemascorepad.bout.KEEP_RULESET
import io.github.iirorantanen.hemascorepad.bout.KEEP_TABLE_ORDER
import io.github.iirorantanen.hemascorepad.bout.LAST_EXCHANGE_EARLIER_NAME
import io.github.iirorantanen.hemascorepad.bout.LAST_EXCHANGE_LATER_NAME
import io.github.iirorantanen.hemascorepad.bout.LAST_EXCHANGE_NAME
import io.github.iirorantanen.hemascorepad.bout.LAST_EXCHANGE_TIMES
import io.github.iirorantanen.hemascorepad.bout.LEAVE_NAME
import io.github.iirorantanen.hemascorepad.bout.LEAVE_TOURNAMENT_NAME
import io.github.iirorantanen.hemascorepad.bout.LONGEST_MY_NAME
import io.github.iirorantanen.hemascorepad.bout.LONGEST_NAME
import io.github.iirorantanen.hemascorepad.bout.LOSING_SCORES
import io.github.iirorantanen.hemascorepad.bout.LOSING_SCORE_NAME
import io.github.iirorantanen.hemascorepad.bout.LOSING_SCORE_STEP_NAME
import io.github.iirorantanen.hemascorepad.bout.LOWER_LOSES_NAME
import io.github.iirorantanen.hemascorepad.bout.MADE_BY_TEXT
import io.github.iirorantanen.hemascorepad.bout.MOST_HITS
import io.github.iirorantanen.hemascorepad.bout.MOST_IN_POOL
import io.github.iirorantanen.hemascorepad.bout.MOST_POOLS
import io.github.iirorantanen.hemascorepad.bout.MY_NAME
import io.github.iirorantanen.hemascorepad.bout.NEW_BOUT_NAME
import io.github.iirorantanen.hemascorepad.bout.NEW_BOUT_QUESTION
import io.github.iirorantanen.hemascorepad.bout.NEW_BOUT_TEXT
import io.github.iirorantanen.hemascorepad.bout.NEW_RULESET
import io.github.iirorantanen.hemascorepad.bout.NEW_TABLE_ORDER
import io.github.iirorantanen.hemascorepad.bout.NEXT_BOUT_TEXT
import io.github.iirorantanen.hemascorepad.bout.NO_RESULTS
import io.github.iirorantanen.hemascorepad.bout.ONE_STEP_TEXT
import io.github.iirorantanen.hemascorepad.bout.OPEN_POOL_NAME
import io.github.iirorantanen.hemascorepad.bout.OPEN_SETTINGS_NAME
import io.github.iirorantanen.hemascorepad.bout.OPEN_TOURNAMENT_VIEW_NAME
import io.github.iirorantanen.hemascorepad.bout.PASTE_NAMES
import io.github.iirorantanen.hemascorepad.bout.PASTE_NAMES_NAME
import io.github.iirorantanen.hemascorepad.bout.PAUSE_TIMER_NAME
import io.github.iirorantanen.hemascorepad.bout.PAUSE_TIMER_NOTE
import io.github.iirorantanen.hemascorepad.bout.PLACINGS_HEADING
import io.github.iirorantanen.hemascorepad.bout.POINT_CAP_NAME
import io.github.iirorantanen.hemascorepad.bout.POINT_CAP_STEP_NAME
import io.github.iirorantanen.hemascorepad.bout.POINT_CAP_STEP_TEXT
import io.github.iirorantanen.hemascorepad.bout.POINT_LOG_COPIED
import io.github.iirorantanen.hemascorepad.bout.POOL_TABLE_HEADING
import io.github.iirorantanen.hemascorepad.bout.Pool
import io.github.iirorantanen.hemascorepad.bout.PoolRow
import io.github.iirorantanen.hemascorepad.bout.Question
import io.github.iirorantanen.hemascorepad.bout.QuestionText
import io.github.iirorantanen.hemascorepad.bout.RECORD_SCORE_TEXT
import io.github.iirorantanen.hemascorepad.bout.RESULTS_COPIED
import io.github.iirorantanen.hemascorepad.bout.RESULT_KEPT_NOTE
import io.github.iirorantanen.hemascorepad.bout.RULESET_NAME_FIELD
import io.github.iirorantanen.hemascorepad.bout.RULESET_NOTE
import io.github.iirorantanen.hemascorepad.bout.RefereeAction
import io.github.iirorantanen.hemascorepad.bout.Result
import io.github.iirorantanen.hemascorepad.bout.Role
import io.github.iirorantanen.hemascorepad.bout.Ruleset
import io.github.iirorantanen.hemascorepad.bout.SAVE_NAMES
import io.github.iirorantanen.hemascorepad.bout.SAVE_RULESET
import io.github.iirorantanen.hemascorepad.bout.SAVE_TABLE_ORDER
import io.github.iirorantanen.hemascorepad.bout.SEND_THE_CALL
import io.github.iirorantanen.hemascorepad.bout.SENT
import io.github.iirorantanen.hemascorepad.bout.SHARED_POOL_COPIED
import io.github.iirorantanen.hemascorepad.bout.SHARED_RULESET_COPIED
import io.github.iirorantanen.hemascorepad.bout.SHARED_TABLE_ORDER_COPIED
import io.github.iirorantanen.hemascorepad.bout.SHARE_POINT_LOG_NAME
import io.github.iirorantanen.hemascorepad.bout.SHARE_RESULTS_NAME
import io.github.iirorantanen.hemascorepad.bout.SHOW_POINT_LOG_NAME
import io.github.iirorantanen.hemascorepad.bout.SHOW_RESULTS_NAME
import io.github.iirorantanen.hemascorepad.bout.SIMPLE_MODE_NAME
import io.github.iirorantanen.hemascorepad.bout.SIMPLE_MODE_NOTE
import io.github.iirorantanen.hemascorepad.bout.SPECTATOR_WINDOW_NAME
import io.github.iirorantanen.hemascorepad.bout.SPECTATOR_WINDOW_NOTE
import io.github.iirorantanen.hemascorepad.bout.START_ELIMINATION
import io.github.iirorantanen.hemascorepad.bout.START_ELIMINATION_NAME
import io.github.iirorantanen.hemascorepad.bout.START_EXTRA_TIME
import io.github.iirorantanen.hemascorepad.bout.START_FILMING
import io.github.iirorantanen.hemascorepad.bout.START_FILMING_NAME
import io.github.iirorantanen.hemascorepad.bout.START_TIMER
import io.github.iirorantanen.hemascorepad.bout.STOP_FILMING
import io.github.iirorantanen.hemascorepad.bout.STOP_FILMING_NAME
import io.github.iirorantanen.hemascorepad.bout.STOP_TIMER_LABEL
import io.github.iirorantanen.hemascorepad.bout.STOP_TIMER_NAME
import io.github.iirorantanen.hemascorepad.bout.SWAP_NAME
import io.github.iirorantanen.hemascorepad.bout.SWAP_STRIP_NAME
import io.github.iirorantanen.hemascorepad.bout.Scoreboard
import io.github.iirorantanen.hemascorepad.bout.Settings
import io.github.iirorantanen.hemascorepad.bout.SharedPoolReading
import io.github.iirorantanen.hemascorepad.bout.SharedRulesetReading
import io.github.iirorantanen.hemascorepad.bout.SharedTableOrderReading
import io.github.iirorantanen.hemascorepad.bout.TABLE_ORDER_NAME
import io.github.iirorantanen.hemascorepad.bout.TABLE_ORDER_NAME_FIELD
import io.github.iirorantanen.hemascorepad.bout.TABLE_POINTS
import io.github.iirorantanen.hemascorepad.bout.TAKE_BACK
import io.github.iirorantanen.hemascorepad.bout.TEST_BUILD_TEXT
import io.github.iirorantanen.hemascorepad.bout.THEN_BY_KEYS
import io.github.iirorantanen.hemascorepad.bout.THEN_BY_NAME
import io.github.iirorantanen.hemascorepad.bout.TIMER_DOWN_NAME
import io.github.iirorantanen.hemascorepad.bout.TIMER_TITLE
import io.github.iirorantanen.hemascorepad.bout.TIMER_UP_NAME
import io.github.iirorantanen.hemascorepad.bout.TOURNAMENT_VIEW
import io.github.iirorantanen.hemascorepad.bout.TableKey
import io.github.iirorantanen.hemascorepad.bout.TableOrder
import io.github.iirorantanen.hemascorepad.bout.TableOutcome
import io.github.iirorantanen.hemascorepad.bout.TapKey
import io.github.iirorantanen.hemascorepad.bout.Theme
import io.github.iirorantanen.hemascorepad.bout.Tournament
import io.github.iirorantanen.hemascorepad.bout.UNDO_NAME
import io.github.iirorantanen.hemascorepad.bout.WARNINGS_COUNT_NOTE
import io.github.iirorantanen.hemascorepad.bout.WARNING_COST_NAME
import io.github.iirorantanen.hemascorepad.bout.WARNING_COST_NAMES
import io.github.iirorantanen.hemascorepad.bout.WARNING_COST_STEP_NAMES
import io.github.iirorantanen.hemascorepad.bout.WARNING_LIMITS
import io.github.iirorantanen.hemascorepad.bout.WARNING_LIMIT_ACROSS_BOUTS_NAME
import io.github.iirorantanen.hemascorepad.bout.WARNING_LIMIT_ACROSS_BOUTS_STEP_NAME
import io.github.iirorantanen.hemascorepad.bout.WARNING_LIMIT_CHOICE_NAME
import io.github.iirorantanen.hemascorepad.bout.WARNING_LIMIT_NAME
import io.github.iirorantanen.hemascorepad.bout.WARNING_LIMIT_STEP_NAME
import io.github.iirorantanen.hemascorepad.bout.WITHDRAW_FENCER
import io.github.iirorantanen.hemascorepad.bout.WITHDRAW_FENCER_NAME
import io.github.iirorantanen.hemascorepad.bout.WITHDRAW_NO_ONE
import io.github.iirorantanen.hemascorepad.bout.Way
import io.github.iirorantanen.hemascorepad.bout.YOUR_ROLE
import io.github.iirorantanen.hemascorepad.bout.actionFor
import io.github.iirorantanen.hemascorepad.bout.addHit
import io.github.iirorantanen.hemascorepad.bout.addProblem
import io.github.iirorantanen.hemascorepad.bout.addSharedPoolName
import io.github.iirorantanen.hemascorepad.bout.boutText
import io.github.iirorantanen.hemascorepad.bout.canAdd
import io.github.iirorantanen.hemascorepad.bout.countTexts
import io.github.iirorantanen.hemascorepad.bout.deductName
import io.github.iirorantanen.hemascorepad.bout.deductText
import io.github.iirorantanen.hemascorepad.bout.deductedName
import io.github.iirorantanen.hemascorepad.bout.deleteDescription
import io.github.iirorantanen.hemascorepad.bout.deleteResultsText
import io.github.iirorantanen.hemascorepad.bout.deleteScoreText
import io.github.iirorantanen.hemascorepad.bout.doubleLimitDescription
import io.github.iirorantanen.hemascorepad.bout.doubleLimitText
import io.github.iirorantanen.hemascorepad.bout.doublePointsName
import io.github.iirorantanen.hemascorepad.bout.doublePointsStepName
import io.github.iirorantanen.hemascorepad.bout.doublePointsText
import io.github.iirorantanen.hemascorepad.bout.doublesText
import io.github.iirorantanen.hemascorepad.bout.editDescription
import io.github.iirorantanen.hemascorepad.bout.endPoolName
import io.github.iirorantanen.hemascorepad.bout.endPoolText
import io.github.iirorantanen.hemascorepad.bout.enteringHits
import io.github.iirorantanen.hemascorepad.bout.enteringPoints
import io.github.iirorantanen.hemascorepad.bout.entryText
import io.github.iirorantanen.hemascorepad.bout.exchangeCountText
import io.github.iirorantanen.hemascorepad.bout.exchangeLimitDescription
import io.github.iirorantanen.hemascorepad.bout.exchangeLimitText
import io.github.iirorantanen.hemascorepad.bout.exportReportName
import io.github.iirorantanen.hemascorepad.bout.extraTimeAbove
import io.github.iirorantanen.hemascorepad.bout.extraTimeText
import io.github.iirorantanen.hemascorepad.bout.fencerFor
import io.github.iirorantanen.hemascorepad.bout.fencerNameFieldName
import io.github.iirorantanen.hemascorepad.bout.formatText
import io.github.iirorantanen.hemascorepad.bout.handBackName
import io.github.iirorantanen.hemascorepad.bout.handOverName
import io.github.iirorantanen.hemascorepad.bout.hitStepName
import io.github.iirorantanen.hemascorepad.bout.hitsText
import io.github.iirorantanen.hemascorepad.bout.joinAgainName
import io.github.iirorantanen.hemascorepad.bout.joinScoreboardName
import io.github.iirorantanen.hemascorepad.bout.joinedText
import io.github.iirorantanen.hemascorepad.bout.joinedTournamentText
import io.github.iirorantanen.hemascorepad.bout.label
import io.github.iirorantanen.hemascorepad.bout.lastExchangeDescription
import io.github.iirorantanen.hemascorepad.bout.lastExchangeText
import io.github.iirorantanen.hemascorepad.bout.losingScoreDescription
import io.github.iirorantanen.hemascorepad.bout.losingScoreText
import io.github.iirorantanen.hemascorepad.bout.nameFieldName
import io.github.iirorantanen.hemascorepad.bout.nameText
import io.github.iirorantanen.hemascorepad.bout.needsWinnerText
import io.github.iirorantanen.hemascorepad.bout.newDescription
import io.github.iirorantanen.hemascorepad.bout.nextBoutName
import io.github.iirorantanen.hemascorepad.bout.noVibrationNote
import io.github.iirorantanen.hemascorepad.bout.notCountedDescription
import io.github.iirorantanen.hemascorepad.bout.notCountedText
import io.github.iirorantanen.hemascorepad.bout.noteText
import io.github.iirorantanen.hemascorepad.bout.onDeckText
import io.github.iirorantanen.hemascorepad.bout.onScoreboardText
import io.github.iirorantanen.hemascorepad.bout.pairText
import io.github.iirorantanen.hemascorepad.bout.passedReading
import io.github.iirorantanen.hemascorepad.bout.picture
import io.github.iirorantanen.hemascorepad.bout.pictureHeight
import io.github.iirorantanen.hemascorepad.bout.pointLogTitle
import io.github.iirorantanen.hemascorepad.bout.points
import io.github.iirorantanen.hemascorepad.bout.readPastedNames
import io.github.iirorantanen.hemascorepad.bout.readSharedRuleset
import io.github.iirorantanen.hemascorepad.bout.reading
import io.github.iirorantanen.hemascorepad.bout.recordScoreName
import io.github.iirorantanen.hemascorepad.bout.recordedCountText
import io.github.iirorantanen.hemascorepad.bout.recordedText
import io.github.iirorantanen.hemascorepad.bout.removeFencerName
import io.github.iirorantanen.hemascorepad.bout.removeHitName
import io.github.iirorantanen.hemascorepad.bout.renameProblem
import io.github.iirorantanen.hemascorepad.bout.reportFileName
import io.github.iirorantanen.hemascorepad.bout.reportText
import io.github.iirorantanen.hemascorepad.bout.roleProblem
import io.github.iirorantanen.hemascorepad.bout.rolesFor
import io.github.iirorantanen.hemascorepad.bout.rowName
import io.github.iirorantanen.hemascorepad.bout.scoreText
import io.github.iirorantanen.hemascorepad.bout.scoresSentText
import io.github.iirorantanen.hemascorepad.bout.seededText
import io.github.iirorantanen.hemascorepad.bout.shareDescription
import io.github.iirorantanen.hemascorepad.bout.shareText
import io.github.iirorantanen.hemascorepad.bout.sharedPoolKey
import io.github.iirorantanen.hemascorepad.bout.sharedText
import io.github.iirorantanen.hemascorepad.bout.showsTablePoints
import io.github.iirorantanen.hemascorepad.bout.showsTournamentView
import io.github.iirorantanen.hemascorepad.bout.startPoolName
import io.github.iirorantanen.hemascorepad.bout.startPoolText
import io.github.iirorantanen.hemascorepad.bout.startProblem
import io.github.iirorantanen.hemascorepad.bout.startTimerAvailable
import io.github.iirorantanen.hemascorepad.bout.stepControlName
import io.github.iirorantanen.hemascorepad.bout.stepHit
import io.github.iirorantanen.hemascorepad.bout.stepName
import io.github.iirorantanen.hemascorepad.bout.stepped
import io.github.iirorantanen.hemascorepad.bout.steppedPoints
import io.github.iirorantanen.hemascorepad.bout.steppedWarningCost
import io.github.iirorantanen.hemascorepad.bout.tablePointsText
import io.github.iirorantanen.hemascorepad.bout.takeBackName
import io.github.iirorantanen.hemascorepad.bout.text
import io.github.iirorantanen.hemascorepad.bout.timerName
import io.github.iirorantanen.hemascorepad.bout.waitText
import io.github.iirorantanen.hemascorepad.bout.warningCostDescription
import io.github.iirorantanen.hemascorepad.bout.warningCostText
import io.github.iirorantanen.hemascorepad.bout.warningLimitAcrossBoutsDescription
import io.github.iirorantanen.hemascorepad.bout.warningLimitAcrossBoutsText
import io.github.iirorantanen.hemascorepad.bout.warningLimitChoiceText
import io.github.iirorantanen.hemascorepad.bout.warningLimitDescription
import io.github.iirorantanen.hemascorepad.bout.warningLimitText
import io.github.iirorantanen.hemascorepad.bout.warningsText
import io.github.iirorantanen.hemascorepad.bout.way
import io.github.iirorantanen.hemascorepad.bout.whereOffered
import io.github.iirorantanen.hemascorepad.bout.withBelowZero
import io.github.iirorantanen.hemascorepad.bout.withThenBy
import io.github.iirorantanen.hemascorepad.bout.withWay
import io.github.iirorantanen.hemascorepad.bout.withdrawList
import io.github.iirorantanen.hemascorepad.bout.yourRoleText
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.dom.appendElement
import kotlinx.dom.clear
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLDialogElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLTextAreaElement
import org.w3c.dom.asList
import org.w3c.dom.events.KeyboardEvent
import org.w3c.dom.pointerevents.PointerEvent
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag
import kotlin.js.Date
import kotlin.js.json
import kotlin.math.abs
import kotlin.math.pow
import kotlin.time.Duration.Companion.milliseconds

/** The browser's ResizeObserver, which Kotlin's DOM declarations lack. */
private external class ResizeObserver(callback: () -> Unit) {
    fun observe(target: HTMLElement)
}

/** The id of the fencer's half in index.html, and the class that gives the fencer's colour. */
private val Fencer.id get() = name.lowercase()

/** The warning control on the fencer's half. */
private fun warningControl(fencer: Fencer, page: Document = document) = element("${fencer.id}-warning", page)

/** The zones of the fencer's half, in its part below the score. */
private fun zonesOf(fencer: Fencer, page: Document = document) = element("${fencer.id}-zones", page).firstElementChild.unsafeCast<HTMLElement>()

/**
 * Has a screen reader say [text], in the live region of index.html. The same words as the last differ by a no-break space
 * at the end, so the region changes and they are said again.
 */
fun announce(text: String) {
    val region = element("announcement")
    region.textContent = if (region.textContent == text) "$text " else text
}

/** The class of the body in index.html that gives the theme's colours. */
private val Theme.className get() = name.lowercase().replace('_', '-')

/** The element of [page]. One of the spectator window is no HTMLElement to a cast in this window's code, so its type goes unchecked. */
private fun element(id: String, page: Document = document) = page.getElementById(id)!!.unsafeCast<HTMLElement>()

/** The field in the settings where the referee enters the fencer's name. */
private fun nameField(fencer: Fencer) = element("${fencer.id}-name") as HTMLInputElement

private val myNameField get() = element("my-name") as HTMLInputElement

// Android's default long-press time, so a hold feels the same in both versions.
private const val HOLD_MS = 400

/** Calls [onTap] for a tap on [element], and [onHold] instead for a touch or main mouse button held for [HOLD_MS]. */
private fun onTapAndHold(element: HTMLElement, onTap: () -> Unit, onHold: () -> Unit) {
    var holdTimer = 0
    var held = false
    element.addEventListener("pointerdown", {
        // A second finger starts the hold over, so two quick taps never leave a timer running.
        window.clearTimeout(holdTimer)
        held = false
        if ((it as PointerEvent).button == 0.toShort()) {
            holdTimer = window.setTimeout({
                held = true
                onHold()
            }, HOLD_MS)
        }
    })
    // Lifting, the mouse leaving or the browser taking the touch ends the hold before it fires.
    listOf("pointerup", "pointerleave", "pointercancel").forEach {
        element.addEventListener(it, { window.clearTimeout(holdTimer) })
    }
    // The click that ends a hold is not also a tap. A question the hold opened can take that click, so a keyboard's click
    // (detail 0) after it is still a tap.
    element.onclick = {
        if (held && it.detail != 0) held = false else onTap()
        held = false
    }
}

/**
 * Has the clicker keys score as the bout rules say: a key mirrors its half, a press awarding on release and a hold
 * deducting at [HOLD_MS]. While they score the scoreboard takes them, so the page does not scroll and the focus does not
 * move. With a dialog open, a key pressed with Ctrl, Alt, Meta or Shift, or while the page shows another scoreboard
 * ([linked]: judging, following or filming), a key keeps its usual meaning.
 */
private fun onClickerKeys(scoreboard: Scoreboard, linked: () -> Boolean, handle: (RefereeAction) -> Unit) {
    fun fencer(event: KeyboardEvent): Fencer? {
        val key = when (event.key) {
            "PageUp", "ArrowLeft" -> ClickerKey.LEFT
            "PageDown", "ArrowRight" -> ClickerKey.RIGHT
            else -> return null
        }
        if (event.ctrlKey || event.altKey || event.metaKey || event.shiftKey || document.querySelector("dialog[open]") != null || linked()) return null
        return scoreboard.bout.fencerFor(key)
    }
    // The hold of each key that is down, by its key, waiting to deduct, or null once it has.
    val holds = mutableMapOf<String, Int?>()
    document.addEventListener("keydown", { event ->
        event as KeyboardEvent
        // A key that scored when it went down keeps its usual meaning only once it is released.
        if (fencer(event) == null && event.key !in holds) return@addEventListener
        event.preventDefault()
        // A key held down repeats its keydown. Only the first starts the hold, so one hold is one deduction.
        if (!event.repeat) {
            holds[event.key]?.let(window::clearTimeout)
            holds[event.key] = window.setTimeout({
                holds[event.key] = null
                fencer(event)?.let { handle(RefereeAction.DeductPoint(it)) }
            }, HOLD_MS)
        }
    })
    document.addEventListener("keyup", { event ->
        event as KeyboardEvent
        val fencer = fencer(event)
        if (event.key !in holds && fencer == null) return@addEventListener
        event.preventDefault()
        // A hold still waiting was a press. One that has deducted awards nothing on release.
        holds.remove(event.key)?.let { hold ->
            window.clearTimeout(hold)
            fencer?.let { handle(RefereeAction.AwardPoint(it)) }
        }
    })
    // Another window in front gets the release: a key down now does nothing.
    window.addEventListener("blur", {
        holds.values.filterNotNull().forEach(window::clearTimeout)
        holds.clear()
    })
}

/**
 * Has a tap key act as a tap on its control does, once, when the key goes down, while the bout rules have it work. The
 * scoreboard then takes the key and its repeats, so F5 does not reload the page. With a dialog open, or while the page
 * shows another scoreboard ([linked]), a key keeps its usual meaning: F5 reloads.
 */
private fun onTapKeys(scoreboard: Scoreboard, linked: () -> Boolean, handle: (RefereeAction) -> Unit) {
    document.addEventListener("keydown", { event ->
        event as KeyboardEvent
        // By the key's place, as a clicker sends it, so Shift and the keyboard layout do not change which key it is.
        val key = when (event.code) {
            "F5" -> TapKey.F5
            "Escape" -> TapKey.ESCAPE
            "KeyB" -> TapKey.B
            "Period" -> TapKey.FULL_STOP
            "Backspace" -> TapKey.BACKSPACE
            else -> null
        }
        if (key == null || document.querySelector("dialog[open]") != null || linked()) return@addEventListener
        val action = scoreboard.bout.actionFor(key, event.ctrlKey || event.altKey || event.metaKey) ?: return@addEventListener
        event.preventDefault()
        // A key held down repeats its keydown. Only the first acts.
        if (!event.repeat) handle(action)
    })
}

/** A dialog in index.html. A tap outside closes it. */
private fun dialog(id: String) = (element(id) as HTMLDialogElement).also { dialog ->
    // The dialog's content fills it, so a tap that lands on the dialog itself is a tap outside.
    dialog.onclick = { if (it.target == dialog) dialog.close() }
}

/**
 * Fills the elements index.html leaves empty with the fixed texts the Android app also shows or speaks, which come from
 * the bout module (ADR 0026). A text that depends on the bout is filled where it is drawn.
 */
private fun fillTexts() {
    fun text(id: String, text: String) {
        element(id).textContent = text
    }
    fun name(id: String, name: String) = element(id).setAttribute("aria-label", name)
    // The bout timer, the control bar and the point log.
    name("timer-down", TIMER_DOWN_NAME)
    name("timer-up", TIMER_UP_NAME)
    text("last-exchange", LAST_EXCHANGE_NAME)
    name("undo", UNDO_NAME)
    name("log", SHOW_POINT_LOG_NAME)
    name("swap", SWAP_NAME)
    text("new-bout", NEW_BOUT_TEXT)
    name("new-bout", NEW_BOUT_NAME)
    text("next-bout", NEXT_BOUT_TEXT)
    text("record-score", RECORD_SCORE_TEXT)
    name("settings", OPEN_SETTINGS_NAME)
    Fencer.entries.forEach { fencer ->
        text("deduct-${fencer.id}", fencer.deductText)
        name("deduct-${fencer.id}", fencer.deductName)
    }
    text("join-again", JOIN_AGAIN)
    name("leave", LEAVE_NAME)
    text("my-name-label", MY_NAME)
    text("judge-a-bout", JUDGE_A_BOUT)
    name("judge-a-bout", JUDGE_A_BOUT_NAME)
    name("share-point-log", SHARE_POINT_LOG_NAME)
    text("new-bout-title", NEW_BOUT_QUESTION.title)
    text("new-bout-text", NEW_BOUT_QUESTION.body.orEmpty())
    text("result-note", RESULT_KEPT_NOTE)
    name("keep-bout", NEW_BOUT_QUESTION.cancel)
    text("confirm-new-bout", NEW_BOUT_QUESTION.confirm)
    name("confirm-new-bout", NEW_BOUT_QUESTION.confirmName)
    // The settings.
    text("simple-mode-name", SIMPLE_MODE_NAME)
    text("simple-mode-note", SIMPLE_MODE_NOTE)
    Fencer.entries.forEach { name("${it.id}-name", it.nameFieldName) }
    text("ruleset-note", RULESET_NOTE)
    text("new-ruleset", NEW_RULESET)
    text("add-shared-ruleset", ADD_SHARED_RULESET.title)
    name("add-shared-ruleset", ADD_SHARED_RULESET_NAME)
    text("count-up-name", COUNT_UP_NAME)
    text("count-up-note", COUNT_UP_NOTE)
    name("results", SHOW_RESULTS_NAME)
    name("pool", OPEN_POOL_NAME)
    text("pause-name", PAUSE_TIMER_NAME)
    text("pause-note", PAUSE_TIMER_NOTE)
    text("spectator-window-name", SPECTATOR_WINDOW_NAME)
    text("spectator-window-note", SPECTATOR_WINDOW_NOTE)
    // The release build has written its number here.
    if (element("release").textContent.isNullOrEmpty()) text("release", TEST_BUILD_TEXT)
    text("made-by", MADE_BY_TEXT)
    listOf("github-link" to AboutLink.GITHUB, "email-link" to AboutLink.EMAIL).forEach { (id, link) ->
        text(id, link.text)
        name(id, link.openName)
        element(id).setAttribute("href", link.address)
    }
    listOf("licences" to AboutText.LICENCES, "privacy" to AboutText.PRIVACY, "manual" to AboutText.MANUAL).forEach { (id, about) ->
        name(id, about.showName)
        name("close-$id", about.closeName)
    }
    // The settings, the ruleset editor and the elimination before it starts.
    listOf("", "ruleset-", "elimination-").forEach { prefix ->
        text("${prefix}bout-length-name", BOUT_LENGTH_NAME)
        text("${prefix}point-cap-name", POINT_CAP_NAME)
        text("${prefix}point-cap-hit-points", HIT_POINTS_NAME)
    }
    // The ruleset editor, Add shared ruleset and the question before a custom ruleset is deleted.
    name("ruleset-name", RULESET_NAME_FIELD)
    text("add-hit", ADD_HIT_VALUE)
    text("higher-minus-lower-name", HIGHER_MINUS_LOWER_NAME)
    text("each-hit-counts-name", EACH_HIT_COUNTS_NAME)
    text("hit-points-name", HIT_POINTS_WAY_NAME)
    text("ruleset-below-zero-name", BELOW_ZERO_NAME)
    name("cancel-ruleset", CANCEL_RULESET)
    name("save-ruleset", SAVE_RULESET)
    name("keep-ruleset", KEEP_RULESET)
    name("confirm-delete-ruleset", DELETE_RULESET)
    listOf("ruleset" to ADD_SHARED_RULESET, "pool" to ADD_SHARED_POOL, "table-order" to ADD_SHARED_TABLE_ORDER).forEach { (what, words) ->
        text("shared-$what-title", words.title)
        name("shared-$what-text", words.field)
        name("cancel-shared-$what", words.cancel)
        name("confirm-shared-$what", words.add)
    }
    // Results.
    text("no-results", NO_RESULTS)
    text("delete-all-results", DELETE_ALL_RESULTS)
    name("delete-all-results", DELETE_ALL_RESULTS_NAME)
    name("share-results", SHARE_RESULTS_NAME)
    name("close-results", CLOSE_RESULTS_NAME)
    // The pool, the roles, Edit names and the withdraw list.
    listOf("pool-role-label", "shared-pool-role-label", "join-tournament-role-label").forEach { text(it, YOUR_ROLE) }
    name("change-role", CHANGE_ROLE_NAME)
    name("keep-role", KEEP_ROLE)
    text("add-fencer", ADD_FENCER)
    text("paste-names", PASTE_NAMES.title)
    name("paste-names", PASTE_NAMES_NAME)
    text("paste-names-title", PASTE_NAMES.title)
    name("paste-names-text", PASTE_NAMES.field)
    name("cancel-paste-names", PASTE_NAMES.cancel)
    text("confirm-paste-names", PASTE_NAMES.confirm)
    name("confirm-paste-names", PASTE_NAMES.add)
    text("pool-handed-over", HANDED_OVER_NOTE)
    text("pool-table-heading", POOL_TABLE_HEADING)
    text("start-elimination", START_ELIMINATION)
    name("start-elimination", START_ELIMINATION_NAME)
    text("edit-names", EDIT_NAMES)
    name("edit-names", EDIT_NAMES_NAME)
    text("withdraw-fencer", WITHDRAW_FENCER)
    name("withdraw-fencer", WITHDRAW_FENCER_NAME)
    text("hand-over", HAND_OVER)
    text("take-back", TAKE_BACK)
    text("hand-back", HAND_BACK)
    text("add-shared-table-order", ADD_SHARED_TABLE_ORDER.title)
    name("add-shared-table-order", ADD_SHARED_TABLE_ORDER_NAME)
    text("add-shared-pool", ADD_SHARED_POOL.title)
    text("join-a-tournament", JOIN_A_TOURNAMENT)
    name("join-a-tournament", JOIN_A_TOURNAMENT_NAME)
    text("join-tournament-title", JOIN_A_TOURNAMENT)
    text("join-tournament-again", JOIN_AGAIN)
    name("leave-tournament", LEAVE_TOURNAMENT_NAME)
    text("open-tournament-view", TOURNAMENT_VIEW)
    name("open-tournament-view", OPEN_TOURNAMENT_VIEW_NAME)
    text("tournament-title", TOURNAMENT_VIEW)
    name("close-tournament-view", CLOSE_TOURNAMENT_VIEW_NAME)
    text("export-report", EXPORT_REPORT)
    name("close-pool", CLOSE_POOL_NAME)
    text("edit-names-title", EDIT_NAMES)
    name("keep-names", KEEP_NAMES)
    name("save-names", SAVE_NAMES)
    text("withdraw-title", WITHDRAW_FENCER)
    name("withdraw-no-one", WITHDRAW_NO_ONE)
    text("film-a-bout", FILM_A_BOUT)
    name("film-a-bout", FILM_A_BOUT_NAME)
    text("film-a-bout-line", FILM_A_BOUT_LINE)
    name("film-picture", CAMERA_PICTURE_NAME)
    text("filming-mark", FILMING_MARK)
    name("film-swap", SWAP_STRIP_NAME)
    text("film-join-again", JOIN_AGAIN)
}

/**
 * Draws the bout the Scoreboard holds on the page in index.html, turns taps into referee actions, and passes on
 * elapsed time and the page becoming hidden. Holds no scoring rules. While the page judges a scoreboard, it draws that
 * scoreboard's bout instead, with no settings, where only the zones, Confirm and Swap take a tap, and its own bout waits untouched. While it
 * follows a scoreboard as a spectator, it draws that scoreboard's bout, where nothing of the bout takes a tap, and between a
 * tournament's bouts the tournament view.
 */
fun showScreen(scoreboard: Scoreboard) {
    fillTexts()
    lateinit var link: JudgeLink
    // Draws this browser's own bout, or the scoreboard it judges or follows, and the settings' lines of both. Set once all is wired.
    var redraw = {}
    lateinit var joined: JoinedScoreboard
    // Judging, following and filming drop the link of the tournament joined, which connects again once they end.
    val spectator = Spectator(onLink = { joined.pause() }) { redraw() }
    // The camera of Film a bout while the filming screen shows, and whether its Swap has flipped the strip.
    var film: Film? = null
    var flipped = false
    // This browser's own bout, never the one it judges or follows.
    val spectatorWindow = SpectatorWindow({
        draw(scoreboard.bout, scoreboard, page = it)
        drawTournamentWindow(scoreboard, it)
    }) { drawSetting("spectator-window", false) }
    // A reload loses only what a bout that has not begun leaves unstored: hits entered and an open dialog. The pool or
    // tournament is stored. A reload while judging or following would drop the link mid-bout, one with a tournament joined
    // would cost a new pick and a new acceptance, and one with the spectator window open would close it.
    val switchRelease = switchReleaseWhen {
        link.judging == null && spectator.following == null && joined.tournament == null && !spectatorWindow.isOpen && !scoreboard.bout.begun && scoreboard.bout.hits.isEmpty() && document.querySelector("dialog[open]") == null
    }

    // Has the tournament joined have the pool as it is now. In simple mode, which hides Pool, the page leaves one it has no pool of.
    fun holdPool() {
        joined.holdPool(scoreboard.sharedPoolKey, scoreboard.handBack(), scoreboard.role)
        if (scoreboard.bout.nextSettings.simpleModeOn && scoreboard.pools.isEmpty()) joined.leave()
    }

    // Draws this browser's own bout, here and in the spectator window, which simple mode closes.
    fun drawOwn() {
        draw(scoreboard.bout, scoreboard)
        // Simple mode hides the switch.
        if (scoreboard.bout.nextSettings.simpleModeOn) spectatorWindow.close()
        spectatorWindow.drawBout()
        holdPool()
    }
    fun handle(action: RefereeAction) {
        // While following a scoreboard, no tap, click, hold or key changes anything.
        if (spectator.following != null) return
        // The judged bout is the referee's: the zones and Confirm make the judge's call, Swap swaps only the judge's
        // display, and nothing else changes anything: no deduction, and no point from the clicker's keys.
        if (link.judging != null) {
            when {
                action == RefereeAction.SwapSides -> link.swap()
                action is RefereeAction.EnterHit -> link.enterHit(action.fencer, action.hit)
                action == RefereeAction.ConfirmExchange -> link.sendCall()
            }
            return
        }
        scoreboard.handle(action)
        drawOwn()
        switchRelease()
    }
    val settings = dialog("settings-dialog")
    link = JudgeLink({ scoreboard.bout.nextSettings.myName }, onLink = { joined.pause() }) {
        if (link.judging != null) settings.close()
        redraw()
    }
    // Draws Pool, once it is wired below.
    var drawPool = {}
    joined = JoinedScoreboard(
        { scoreboard.bout.nextSettings.myName },
        free = { document.asDynamic().visibilityState != "hidden" && !link.busy && !spectator.busy },
        onPool = { text, role ->
            scoreboard.addSharedPool(text, role)
            drawPool()
            // Tells the host which pool this page now has.
            drawOwn()
            scoreboard.sharedPoolKey
        },
        // A scoreboard picked under Follow a bout or Film a bout lets its link go, and Follow or Film makes it again.
        onLink = { spectator.release() },
    ) { redraw() }
    // My name shows with Judge a bout: it goes nowhere but the scoreboard judged and the one whose tournament this page joins.
    element("judge-a-bout-row").hidden = webBluetooth == null
    myNameField.maxLength = LONGEST_MY_NAME
    myNameField.oninput = { handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(myName = myNameField.value))) }
    // A scoreboard picked under Follow a bout is forgotten: closing the settings would drop its link, the judge's with it.
    element("judge-a-bout").onclick = {
        spectator.forget()
        link.choose()
    }
    element("join-again").onclick = { if (spectator.following != null) spectator.joinAgain() else link.joinAgain() }
    // A spectator's Leave goes back, as following added a history entry.
    element("leave").onclick = { if (spectator.following != null) spectator.goBack() else link.leave() }
    Fencer.entries.forEach { fencer ->
        val half = element(fencer.id)
        // Under a ruleset with hits the bout rules award nothing for a tap on the score: the zones enter hits.
        onTapAndHold(
            half.firstElementChild as HTMLElement,
            onTap = { handle(RefereeAction.AwardPoint(fencer)) },
            onHold = { handle(RefereeAction.DeductPoint(fencer)) },
        )
        warningControl(fencer).onclick = { handle(RefereeAction.RecordWarning(fencer)) }
        // A zone for every hit value a ruleset can have, highest first; draw shows those of the bout's ruleset.
        HIT_VALUES.reversed().forEach { hit ->
            val zone = zonesOf(fencer).appendElement("button") { textContent = hit.toString() } as HTMLElement
            onTapAndHold(
                zone,
                onTap = { handle(RefereeAction.EnterHit(fencer, hit)) },
                // On a judge's page a hold is a tap, as on a judge's phone: a judge makes no deduction.
                onHold = { handle(if (link.judging != null) RefereeAction.EnterHit(fencer, hit) else RefereeAction.DeductPoint(fencer)) },
            )
        }
    }
    element("confirm-exchange").onclick = { handle(RefereeAction.ConfirmExchange) }
    element("double").onclick = { handle(RefereeAction.RecordDouble) }
    element("timer").onclick = { handle(RefereeAction.ToggleTimer) }
    // Part of the bout timer's tap target for a pointer; the keyboard and a screen reader start it from the bout timer.
    listOf("extra-time", "exchange-count").forEach { element(it).onclick = { if (scoreboard.bout.settings.timerOn) element("timer").click() } }
    listOf("timer-down" to false, "timer-up" to true).forEach { (id, add) ->
        element(id).onclick = {
            handle(RefereeAction.CorrectTimer(add))
            // The new reading is said after a step, and "Last exchange" with it, as the Android app's live regions say them.
            val bout = scoreboard.bout
            announce(bout.timerName + if (bout.inLastExchange) ", last exchange" else "")
        }
    }
    element("undo").onclick = { handle(RefereeAction.Undo) }
    val pointLog = dialog("point-log")
    element("log").onclick = {
        drawPointLog(scoreboard.bout)
        pointLog.showModal()
    }
    // The point log stays open and shows the new entry, so the focus stays on the control. The entry pushes the
    // control down, and in a long point log scrolling it back into sight shows the entry just above it too.
    Fencer.entries.forEach { fencer ->
        val deduct = element("deduct-${fencer.id}")
        deduct.onclick = {
            handle(RefereeAction.DeductPoint(fencer))
            drawPointLog(scoreboard.bout)
            deduct.scrollIntoView(json("block" to "nearest"))
        }
    }
    val timerDialog = element("timer-dialog") as HTMLDialogElement
    // Escape leaves it open, as a tap outside does: only Stop timer closes it. Chromium lets a page refuse a second Escape
    // only after a tap, so a close while the timer runs opens it again.
    timerDialog.oncancel = { it.preventDefault() }
    timerDialog.addEventListener("close", { if (scoreboard.timer != null) timerDialog.showModal() })
    val timerPassed = element("timer-passed")
    element("timer-dialog-title").textContent = TIMER_TITLE
    val startTimer = element("start-timer")
    startTimer.textContent = START_TIMER
    startTimer.onclick = {
        scoreboard.startTimer()
        scoreboard.timer?.let { passed ->
            pointLog.close()
            timerPassed.textContent = passed.passedReading()
            timerDialog.showModal()
        }
    }
    val stopTimer = element("stop-timer")
    stopTimer.textContent = STOP_TIMER_LABEL
    stopTimer.setAttribute("aria-label", STOP_TIMER_NAME)
    stopTimer.onclick = {
        scoreboard.stopTimer()
        timerDialog.close()
    }
    val pointLogCopied = element("point-log-copied")
    element("share-point-log").onclick = {
        val text = scoreboard.bout.shareText()
        val navigator = window.navigator.asDynamic()
        // The promise rejects when the referee closes the share sheet without sharing, or the browser refuses the copy: nothing to do then.
        if (navigator.share != undefined) {
            navigator.share(json("text" to text)).catch { }
        } else {
            // Emptied first so a screen reader says the line again on a second copy. Set only if the log still holds
            // what was copied, as a deduction can come before the copy finishes.
            pointLogCopied.textContent = ""
            navigator.clipboard.writeText(text).then {
                if (pointLog.open && scoreboard.bout.shareText() == text) pointLogCopied.textContent = POINT_LOG_COPIED
            }.catch { }
        }
    }
    pointLog.addEventListener("close", { pointLogCopied.textContent = "" })
    element("swap").onclick = { handle(RefereeAction.SwapSides) }
    // Asks before a new bout clears the current one. Cancel, a tap outside and back send no referee action.
    val confirmation = dialog("new-bout-confirmation")
    // The place in a pool's order of the bout the new-bout question opens, and the pool's place, or null for the
    // elimination's bout at that place; or null for New bout.
    var opening: Pair<Int, Int?>? = null
    element("new-bout").onclick = {
        opening = null
        confirmation.showModal()
    }
    // The bout opened, or its extra time, shows on the scoreboard.
    fun showBout() {
        drawOwn()
        listOf("pool-dialog", "settings-dialog").forEach { (element(it) as HTMLDialogElement).close() }
        switchRelease()
    }
    fun openPoolBout(place: Int, pool: Int?) {
        if (pool == null) scoreboard.openEliminationBout(place) else scoreboard.openPoolBout(place, pool)
        showBout()
    }
    element("confirm-new-bout").onclick = {
        val bout = opening
        if (bout == null) handle(RefereeAction.NewBout) else openPoolBout(bout.first, bout.second)
    }
    val pool = showPool(
        scoreboard,
        joined,
        onOpen = { place, pool ->
            if (scoreboard.bout.begun) {
                opening = place to pool
                confirmation.showModal()
            } else {
                openPoolBout(place, pool)
            }
        },
        onStartExtraTime = {
            scoreboard.startExtraTime()
            showBout()
        },
        onChange = {
            drawOwn()
            switchRelease()
        },
    )
    drawPool = pool.draw
    element("settings").onclick = { settings.showModal() }
    val licences = dialog("licences-dialog")
    element("licences").onclick = { licences.showModal() }
    val privacy = dialog("privacy-dialog")
    element("privacy").onclick = { privacy.showModal() }
    val manual = dialog("manual-dialog")
    element("manual").onclick = { manual.showModal() }
    showResults(scoreboard)
    // The pool's question also asks Next bout from the control bar, with the settings closed.
    listOf(pointLog, timerDialog, confirmation, settings, element("pool-question")).forEach { it.addEventListener("close", { switchRelease() }) }
    // The bout rules set the bout length and point cap to the defaults of a different ruleset.
    // A switch and a choice change on their change event, which arrow keys in a choice give as well as a tap.
    fun change(id: String, changed: Settings.() -> Settings) {
        val control = element(id)
        val onChange: (dynamic) -> Unit = { handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.changed())) }
        if (control is HTMLInputElement) control.onchange = onChange else control.onclick = onChange
    }
    // draw puts a choice per ruleset in the ruleset choice, numbered by its place among the rulesets.
    element("rulesets").onchange = { event ->
        (event.target as HTMLElement).getAttribute("data-index")?.toInt()?.let { index ->
            handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.copy(ruleset = scoreboard.bout.rulesets[index])))
        }
    }
    showRulesetEditor(scoreboard, ::handle)
    showSharedRulesets(scoreboard, ::handle)
    wireBoutLengthAndPointCap("") { changed -> handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.changed())) }
    change("count-up-switch") { copy(countUpOn = !countUpOn) }
    change("flash-switch") { copy(flashOn = !flashOn) }
    change("sound-switch") { copy(soundOn = !soundOn) }
    element("no-vibration-note").textContent = noVibrationNote("browser")
    element("no-vibration-note").hidden = canVibrate
    change("clicker-switch") { copy(clickerOn = !clickerOn) }
    element("clicker-line").textContent = CLICKER_LINE
    change("pause-switch") { copy(pauseOn = !pauseOn) }
    change("doubles-switch") { copy(doublesOn = !doublesOn) }
    change("warnings-switch") { copy(warningsOn = !warningsOn) }
    change("simple-mode-switch") { copy(simpleModeOn = !simpleModeOn) }
    // Off whenever the page loads: a browser can bring a switch back as it was before a reload.
    drawSetting("spectator-window", false)
    val spectatorWindowBlocked = element("spectator-window-blocked")
    element("spectator-window-switch").onchange = {
        spectatorWindowBlocked.textContent = ""
        if (spectatorWindow.isOpen) {
            spectatorWindow.close()
        } else if (!spectatorWindow.open()) {
            drawSetting("spectator-window", false)
            spectatorWindowBlocked.textContent = "The browser blocked the window. Allow pop-ups for this page."
        }
    }
    settings.addEventListener("close", { spectatorWindowBlocked.textContent = "" })
    // Follow a bout, only where the browser has Web Bluetooth. Follow shows the scoreboard joined in place of this browser's bout.
    element("follow").hidden = !hasBluetooth
    element("follow-a-bout").apply {
        textContent = FOLLOW_A_BOUT
        setAttribute("aria-label", FOLLOW_A_BOUT_NAME)
        onclick = { spectator.choose() }
    }
    element("choose-again").onclick = { spectator.choose() }
    element("follow-scoreboard").onclick = {
        spectator.follow()
        settings.close()
    }
    // The settings closed without Follow keep no link to the scoreboard picked, and a tournament joined connects again.
    settings.addEventListener("close", {
        spectator.release()
        joined.seek()
    })
    // Film a bout, only where the browser can follow and record: as Follow a bout, where Film first asks for the camera and
    // the microphone, then follows the scoreboard on the filming screen in main's place.
    element("film").hidden = !canFilm
    element("film-a-bout").onclick = { spectator.choose(filming = true) }
    element("film-choose-again").onclick = { spectator.choose(filming = true) }
    var asking = false
    element("film-scoreboard").onclick = {
        if (!asking) {
            asking = true
            val opening = Film(element("film-picture") as HTMLCanvasElement) { redraw() }
            opening.open(
                onOpen = onOpen@{
                    asking = false
                    // The scoreboard picked was dropped while the browser asked, as by Choose again or Follow a bout: the camera goes unused.
                    if (spectator.number == null || !spectator.filming) return@onOpen opening.close()
                    film = opening
                    spectator.follow()
                    settings.close()
                    element("start-filming").focus()
                },
                onRefuse = {
                    asking = false
                    spectator.refuse(it)
                },
            )
        }
    }
    element("start-filming").onclick = { film?.run { if (filming) stop() else start() } }
    element("film-swap").onclick = {
        flipped = !flipped
        redraw()
    }
    element("film-join-again").onclick = { spectator.joinAgain() }
    element("film-leave").onclick = { spectator.goBack() }
    val followedView = FollowedView()
    // The tournament view takes the size that fits the window.
    window.addEventListener("resize", { followedView.draw(spectator.following) })
    redraw = {
        val judging = link.judging
        val following = spectator.following
        // Back, and Leave, end the filming: the video is downloaded, and the camera and the microphone let go.
        if (following == null) {
            film?.let {
                film = null
                flipped = false
                it.close()
            }
        }
        drawFilming(film, following, flipped)
        // Until the scoreboard's bout arrives no bout shows: a placeholder of 0–0 with no bout timer fills the parts the halves hide.
        val placeholder = BoutState(Settings(ruleset = Ruleset.NORDIC_3_2, timerOn = false))
        when {
            judging != null -> draw(judging.shown ?: placeholder, scoreboard, judging)
            following != null -> draw(following.bout ?: placeholder, scoreboard, following = following)
            else -> {
                drawOwn()
                switchRelease()
            }
        }
        followedView.draw(following)
        element("judge-a-bout-problem").textContent = link.problem.orEmpty()
        // The steps show under the control that opened Chrome's chooser: Follow a bout, or Film a bout.
        val number = spectator.number
        listOf(Triple("follow", "Follow", "choose-again"), Triple("film", "Film", "film-choose-again")).forEach { (row, verb, chooseAgain) ->
            val shown = spectator.filming == (row == "film")
            element("$row-line").textContent = spectator.line.takeIf { shown }.orEmpty()
            element("$row-scoreboard").apply {
                hidden = !shown || number == null
                if (number != null) setAttribute("aria-label", joinScoreboardName(verb, number))
            }
            element(chooseAgain).hidden = !shown || !spectator.chosen
        }
        pool.drawJoined()
        joined.seek()
    }
    Fencer.entries.forEach { fencer ->
        val field = nameField(fencer)
        field.maxLength = LONGEST_NAME
        field.oninput = { handle(RefereeAction.NameFencer(fencer, field.value)) }
    }
    // A long press opens no browser menu, except in a name field and the field of Add shared ruleset, where it pastes.
    // A switch or a choice is an input too.
    document.addEventListener("contextmenu", {
        if ((it.target as? HTMLInputElement)?.type != "text" && it.target !is HTMLTextAreaElement) it.preventDefault()
    })
    // Judging, following or filming, the keys are the browser's, as the Android app's are: F5 reloads, the arrows scroll.
    val linked = { link.judging != null || spectator.following != null }
    onClickerKeys(scoreboard, linked, ::handle)
    onTapKeys(scoreboard, linked, ::handle)
    // A hidden page is no longer in front of the referee: another tab or app is, the browser is minimised or the phone is locked.
    // A hidden page also gets no frames, so the bout timer has to be paused here for the time away not to count.
    // A judge's or spectator's page drops its link instead, and its own bout waits untouched. A video ends and is downloaded.
    // The link of a tournament joined drops too, and connects again once the page shows, with the pool as another tab may have changed it.
    document.addEventListener("visibilitychange", {
        if (document.asDynamic().visibilityState != "hidden") {
            holdPool()
            joined.seek()
        } else {
            film?.stop()
            joined.pause()
            pool.drawJoined()
            link.hide()
            when {
                spectator.following != null -> spectator.pageHidden()
                link.judging == null -> {
                    val ran = scoreboard.bout.timerRunning
                    scoreboard.leaveForeground()
                    drawOwn()
                    // Counting up, the pause in the last exchange brings Start extra time to an open Pool.
                    if (ran && scoreboard.canStartExtraTime) pool.draw()
                }
            }
        }
    })
    // A drag scrolls only where the display is taller than the screen, so elsewhere a touch that moves still taps.
    // The 1px allows for rounding at a page zoom where the display just fits.
    val main = document.querySelector("main") as HTMLElement
    val page = document.documentElement as HTMLElement
    ResizeObserver { main.classList.toggle("scrolls", page.scrollHeight > page.clientHeight + 1) }.run {
        observe(main)
        observe(page)
    }
    drawOwn()
    // The timer's count up.
    fun drawTimerPassed() {
        scoreboard.timer?.let { timerPassed.textContent = it.passedReading() }
    }
    // Frame times are the clock: each frame tells the Scoreboard how long the last one took.
    var last = window.performance.now()
    // When the page was hidden while the timer ran, or null. A hidden page gets no frames, and the frames' clock can stop
    // while the device sleeps, so the time away counts on the timer by the wall clock.
    var awayFrom: Double? = null
    document.addEventListener("visibilitychange", {
        if (document.asDynamic().visibilityState == "hidden") {
            awayFrom = Date.now().takeIf { scoreboard.timer != null }
        } else {
            awayFrom?.let {
                scoreboard.elapse((Date.now() - it).milliseconds)
                drawTimerPassed()
            }
            awayFrom = null
            last = window.performance.now()
        }
    })
    fun frame(now: Double) {
        val timing = scoreboard.timer != null
        // While judging or following, the page's own bout timer waits, and the time does not count.
        if (awayFrom == null && link.judging == null && spectator.following == null && (scoreboard.bout.timerRunning || timing)) {
            val ran = scoreboard.bout.timerRunning
            val bout = scoreboard.elapse((now - last).milliseconds)
            // A bout timer that runs out while Pool is open brings Start extra time.
            if (ran && !bout.timerRunning && scoreboard.canStartExtraTime) pool.draw()
            drawTimer(bout)
            spectatorWindow.page?.let { drawTimer(bout, it) }
            drawTimerPassed()
        }
        if (spectatorWindow.closedByItself) {
            spectatorWindow.close()
            switchRelease()
        }
        last = now
        window.requestAnimationFrame(::frame)
    }
    window.requestAnimationFrame(::frame)
}

/**
 * The filming screen in main's place while [film] shows: the strip of the bout [following], [flipped] by its Swap, "● REC"
 * while a video runs, the line with Join again while the scoreboard is not followed, and Leave as well while no video runs.
 */
private fun drawFilming(film: Film?, following: Following?, flipped: Boolean) {
    (document.querySelector("main") as HTMLElement).hidden = film != null
    element("filming").hidden = film == null
    if (film == null || following == null) return
    val (strip, line) = stripShown(following, flipped)
    film.strip = strip
    film.line = line
    element("filming-mark").hidden = !film.filming
    element("film-joined").hidden = following.away == null
    element("film-joined-text").textContent = following.away.orEmpty()
    element("film-join-again").apply {
        hidden = !following.canJoinAgain
        setAttribute("aria-label", joinAgainName(following.number))
    }
    element("film-leave").hidden = film.filming
    element("start-filming").apply {
        textContent = if (film.filming) STOP_FILMING else START_FILMING
        setAttribute("aria-label", if (film.filming) STOP_FILMING_NAME else START_FILMING_NAME)
    }
}

/**
 * While the [scoreboard]'s settings are fixed, as for an open pool, the controls the bout rules then ignore are unavailable:
 * simple mode, those of the ruleset, the bout length, the point cap and doubles; and the names while they are fixed, as
 * for a pool or elimination bout on the scoreboard. The [judging] page draws the judged bout with the judge's zones and
 * Confirm, which make the judge's call, the line of the scoreboard judged, and Swap alone in the control bar. A spectator's page draws
 * the bout it is [following] the same way in the referee's side arrangement, with no control bar, and a line with Join
 * again and Leave only while it does not follow the scoreboard. The [page] of the spectator window draws the page's own
 * bout as a followed one, with "On deck".
 */
private fun draw(bout: BoutState, scoreboard: Scoreboard, judging: Judging? = null, following: Following? = null, page: Document = document) {
    fun element(id: String) = element(id, page)
    val spectating = following != null || page != document
    // A bout whose scores, Double and Warning controls take no tap: of a scoreboard judged or followed, or in the spectator window.
    val remote = judging != null || spectating
    // A spectator's display has no zones. A judge's zones take a tap only while the judge can still make the call.
    val hits = if (spectating) emptyList() else bout.settings.ruleset.hits
    val hitsCanBeEntered = if (judging == null) bout.hitsCanBeEntered else judging.calls && !judging.sent
    // Under hit points a deduction takes a hit point.
    val point = bout.settings.ruleset.deductedName
    element("controls").hidden = spectating
    Fencer.entries.forEach { fencer ->
        val score = scoreText(bout.score(fencer))
        val name = bout.names[fencer]
        val half = element(fencer.id)
        val scoreButton = half.firstElementChild!!
        // Only what the bout rules take is named; aria-disabled, not disabled, keeps a control with neither in the tab order.
        val deduct = "hold to deduct $point from ${fencer.label}".takeIf { !remote && bout.pointCanBeDeducted(fencer) }
        val award = "award a point".takeIf { !remote && bout.pointCanBeAwarded(fencer) }
        scoreButton.setAttribute("aria-label", listOfNotNull(name, "${fencer.label} $score", award, deduct).joinToString(", "))
        scoreButton.setAttribute("aria-disabled", (award == null && deduct == null).toString())
        scoreButton.firstElementChild!!.textContent = score
        // With no name, the word Red or Blue (#115); the aria-label above keeps a screen reader from reading it.
        scoreButton.lastElementChild!!.apply {
            textContent = name ?: fencer.label
            // A typed name's language is unknown; the colour word is in the page's English.
            if (name == null) removeAttribute("lang") else setAttribute("lang", "")
        }
        // The text as typed stays while the bout's name is it without the spaces at either end, which the bout drops.
        // A name changed elsewhere, as New bout clearing it, shows instead.
        // The fields keep the page's own names while it judges or follows.
        if (!remote) {
            val field = nameField(fencer)
            if (field.value.trim() != name.orEmpty()) field.value = name.orEmpty()
            field.disabled = scoreboard.namesFixed
        }
        warningControl(fencer, page).apply {
            val warnings = bout.warnings(fencer)
            hidden = !bout.settings.warningsOn
            textContent = "Warning $warnings"
            val count = "${fencer.label} warning $warnings"
            setAttribute("aria-label", if (remote) count else "$count, record a warning for ${fencer.label}")
            setAttribute("aria-disabled", remote.toString())
        }
        // The style sheet sizes the digits to fit the score's part of the half.
        half.style.setProperty("--digits", score.length.toString())
        // The spectator window has none.
        val zones = zonesOf(fencer, page)
        (0 until zones.children.length).map { zones.children.item(it) as HTMLElement }.forEach { zone ->
            val hit = zone.textContent!!.toInt()
            val lit = bout.hits[fencer] == hit
            zone.hidden = hit !in hits
            zone.setAttribute("aria-pressed", lit.toString())
            val action = (if (lit) "clear the hit" else "enter the hit").takeIf { hitsCanBeEntered }
            zone.setAttribute("aria-label", listOfNotNull("${fencer.label} hit $hit", action, deduct).joinToString(", "))
            zone.setAttribute("aria-disabled", (action == null && deduct == null).toString())
        }
    }
    // A judge's Confirm shows also with no hit entered, so a judge who saw nothing can say so. Once sent it reads Sent and takes no press.
    val confirm = element("confirm-exchange")
    val sent = judging?.sent == true
    confirm.hidden = if (judging == null) spectating || bout.hits.isEmpty() else !judging.calls
    confirm.textContent = if (sent) SENT else "Confirm"
    val confirmName = when {
        sent -> SENT
        judging != null -> SEND_THE_CALL
        else -> CONFIRM_THE_EXCHANGE
    }
    confirm.setAttribute("aria-label", "$confirmName: ${bout.hits.hitsText()}")
    confirm.setAttribute("aria-disabled", sent.toString())
    val double = element("double")
    double.hidden = !bout.settings.doublesOn
    double.textContent = "Double ${bout.doubles}"
    val doubleCanBeRecorded = !remote && bout.doubleCanBeRecorded
    double.setAttribute("aria-label", "Double ${bout.doubles}" + ", record a double".takeIf { doubleCanBeRecorded }.orEmpty())
    double.setAttribute("aria-disabled", (!doubleCanBeRecorded).toString())
    element("zone-row").apply {
        hidden = hits.isEmpty()
        // The style sheet gives each zone its least height on a short screen.
        style.setProperty("--zones", hits.size.toString())
    }
    val halves = element("halves")
    // While a judge waits for the referee, and before the bout arrives, no bout shows: the halves' space stays empty.
    halves.style.visibility = if (judging != null && judging.bout == null || following != null && following.bout == null) "hidden" else ""
    halves.classList.toggle("doubles", bout.settings.doublesOn)
    halves.classList.toggle("warnings", bout.settings.warningsOn)
    // Each part of the halves is in the page in the order of the side arrangement, so a screen reader and the Tab key meet
    // them left to right. Moved only when the sides swap: a moved control loses the focus.
    val (left, right) = if (bout.sidesSwapped) Fencer.BLUE to Fencer.RED else Fencer.RED to Fencer.BLUE
    if (element("score-row").firstElementChild!!.id != left.id) {
        listOf(element(left.id), element("${left.id}-zones")).forEach { it.parentElement!!.prepend(it) }
        element("double").apply {
            before(warningControl(left, page))
            after(warningControl(right, page))
        }
    }
    // Drawn whole, as the judged bout and the page's own can share a name and differ in the rest.
    element("timer").removeAttribute("aria-label")
    drawTimer(bout, page, remote)
    // Only the referee's own display tells an extra time.
    mapOf("extra-time" to bout.extraTimeText.takeIf { !remote }, "exchange-count" to bout.exchangeCountText).forEach { (id, line) ->
        element(id).apply {
            hidden = line == null
            textContent = line.orEmpty()
            classList.toggle("toggles-timer", !remote && bout.settings.timerOn)
        }
    }
    // Of the bout drawn: the page's own, or the one followed, as its scoreboard sent it. A judge's page shows none.
    val onDeck = if (following != null) following.onDeck else scoreboard.onDeckText().takeIf { judging == null }
    element("on-deck").apply {
        hidden = onDeck == null
        textContent = onDeck.orEmpty()
    }
    // A judge's line always shows. A spectator's shows only while the page does not follow the scoreboard, outlined as the Android app's.
    element("joined").apply {
        hidden = judging == null && following?.away == null
        classList.toggle("followed", following != null)
    }
    if (following != null) {
        element("joined-text").textContent = following.away.orEmpty()
        element("join-again").apply {
            hidden = !following.canJoinAgain
            setAttribute("aria-label", joinAgainName(following.number))
        }
    }
    if (judging != null) {
        element("joined-text").textContent = joinedText(judging.number, judging.away, judging.code, judging.refereeName)
        element("join-again").apply {
            hidden = judging.away == null || !judging.took
            setAttribute("aria-label", joinAgainName(judging.number))
        }
    }
    // A judge's page holds Swap alone, which swaps only its own display.
    listOf("undo", "log", "new-bout", "settings").forEach { element(it).hidden = remote }
    // Next bout, and Record score in its place, each with its screen reader name, dimmed while the elimination bout on the
    // scoreboard needs a winner.
    mapOf("next-bout" to scoreboard.nextBoutName(), "record-score" to scoreboard.recordScoreName()).forEach { (id, name) ->
        element(id).unsafeCast<HTMLButtonElement>().apply {
            hidden = name == null || remote
            disabled = scoreboard.needsWinner
            if (name != null) setAttribute("aria-label", name)
        }
    }
    // The style sheet gives each theme's colours by its class on the body: the page's own theme, whichever bout it draws.
    // shortcut: the settings offer no theme until Deluxe can be bought (#144), so a saved one is ignored; read scoreboard.bout.settings.theme with #77.
    Theme.entries.forEach { theme -> page.body!!.classList.toggle(theme.className, theme == Theme.STANDARD) }
    // The settings do not open while judging or following, and keep the page's own bout.
    if (remote) return
    val pool = scoreboard.pools.firstOrNull { it.onScoreboard != null }
    val fixed = scoreboard.settingsFixed
    val note = scoreboard.settingsNote
    element("bout-note").apply {
        hidden = note == null
        textContent = note.orEmpty()
    }
    element("result-note").hidden = !bout.begun
    val fixedControls = listOf("simple-mode-switch", "new-ruleset", "edit-ruleset", "bout-length-switch", "bout-length-down", "bout-length-up", "point-cap-switch", "point-cap-down", "point-cap-up", "doubles-switch")
    fixedControls.forEach { element(it).asDynamic().disabled = fixed }
    drawSetting("simple-mode", bout.nextSettings.simpleModeOn)
    // As the fencers' name fields: the text as typed stays while My name is it without the spaces the bout drops.
    if (myNameField.value.trim() != bout.nextSettings.myName) myNameField.value = bout.nextSettings.myName
    document.querySelectorAll("#settings-dialog .full").asList().forEach { (it as HTMLElement).hidden = bout.nextSettings.simpleModeOn }
    // Rebuilt only when the rulesets change, so a choice keeps the focus.
    val rulesets = element("rulesets")
    val labels = bout.rulesets.map { it.label }
    if ((0 until rulesets.children.length).map { rulesets.children.item(it)!!.textContent } != labels) {
        rulesets.clear()
        bout.rulesets.forEachIndexed { index, ruleset ->
            choice(rulesets, "ruleset", ruleset.label, typed = ruleset.label !in BUILT_IN_LABELS).setAttribute("data-index", index.toString())
        }
    }
    bout.rulesets.forEachIndexed { index, ruleset ->
        (rulesets.children.item(index)!!.firstElementChild as HTMLInputElement).apply {
            checked = ruleset == bout.nextSettings.ruleset
            disabled = fixed
        }
    }
    element("edit-ruleset").hidden = bout.nextSettings.ruleset !in bout.customRulesets
    element("share-ruleset").apply {
        hidden = bout.nextSettings.ruleset !in bout.customRulesets
        setAttribute("aria-label", bout.nextSettings.ruleset.shareDescription())
    }
    element("ruleset-copied").textContent = ""
    drawBoutLengthAndPointCap("", bout.nextSettings)
    drawSetting("count-up", bout.nextSettings.countUpOn)
    // Dimmed with the steps, as the point cap's name is by its disabled switch.
    element("point-cap-hit-points").style.color = if (fixed) "var(--disabled)" else ""
    drawSetting("flash", bout.nextSettings.flashOn)
    drawSetting("sound", bout.nextSettings.soundOn)
    drawSetting("clicker", bout.nextSettings.clickerOn)
    drawSetting("pause", bout.nextSettings.pauseOn)
    drawSetting("doubles", bout.nextSettings.doublesOn)
    drawSetting("warnings", bout.nextSettings.warningsOn)
}

/**
 * Marks the element as holding a name the referee typed: its direction comes from the name's own first letter, and its
 * language is unknown rather than the page's English. A dir attribute also keeps the name apart from the words around it.
 */
private fun Element.typedName() {
    setAttribute("dir", "auto")
    setAttribute("lang", "")
}

/**
 * Adds to [group] one choice of several, named [label], [typed] by the referee or not, and gives its radio button.
 * index.html styles it by the class "choice".
 */
private fun choice(group: HTMLElement, name: String, label: String, typed: Boolean = false): HTMLInputElement {
    val choice = group.appendElement("label") { className = "choice" }
    val input = choice.appendElement("input") {
        setAttribute("type", "radio")
        setAttribute("name", name)
    } as HTMLInputElement
    if (typed) {
        choice.appendElement("span") {
            typedName()
            textContent = label
        }
    } else {
        choice.append(label)
    }
    return input
}

/** One setting the referee has chosen, in the settings or the ruleset editor of index.html: its switch, and its [value] where it has steps. */
private fun drawSetting(id: String, on: Boolean, value: String? = null) {
    (element("$id-switch") as HTMLInputElement).checked = on
    if (value != null) {
        element("$id-value").textContent = value
        // Hidden while off, where a step would change a value the referee cannot see. The value is kept while off.
        element("$id-steps").hidden = !on
    }
}

/** The point cap of [id], or under a ruleset with [hitPoints] the hit points in its place: always on, so with no switch. */
private fun drawPointCap(id: String, hitPoints: Boolean, on: Boolean, value: Int) {
    drawSetting(id, on || hitPoints, value.toString())
    element("$id-row").hidden = hitPoints
    element("$id-hit-points").hidden = !hitPoints
    drawSteps(id, if (hitPoints) HIT_POINTS_STEP_NAME else POINT_CAP_STEP_NAME, POINT_CAP_STEP_TEXT)
}

/** The bout length and the point cap of [settings], in the rows whose ids start with [prefix]: none for the settings' own. */
private fun drawBoutLengthAndPointCap(prefix: String, settings: Settings) {
    drawSetting("${prefix}bout-length", settings.timerOn, settings.boutLength.reading())
    drawSteps("${prefix}bout-length", BOUT_LENGTH_STEP_NAME, BOUT_LENGTH_STEP_TEXT)
    // In simple mode the bout is under Points only, whatever the referee's own ruleset.
    drawPointCap("${prefix}point-cap", settings.inEffect.ruleset.hitPoints, settings.pointCapOn, settings.pointCap)
}

/** Has the steps and the switches of the rows [drawBoutLengthAndPointCap] draws [change] the settings shown there. */
private fun wireBoutLengthAndPointCap(prefix: String, change: (Settings.() -> Settings) -> Unit) {
    element("${prefix}bout-length-down").onclick = { change { stepped(boutLengthSteps = -1) } }
    element("${prefix}bout-length-up").onclick = { change { stepped(boutLengthSteps = 1) } }
    element("${prefix}bout-length-switch").onchange = { change { copy(timerOn = !timerOn) } }
    element("${prefix}point-cap-down").onclick = { change { stepped(pointCapSteps = -1) } }
    element("${prefix}point-cap-up").onclick = { change { stepped(pointCapSteps = 1) } }
    element("${prefix}point-cap-switch").onchange = { change { copy(pointCapOn = !pointCapOn) } }
}

/** The step controls of [id], which lower and raise the [name] by [step]. */
private fun drawSteps(id: String, name: String, step: String) {
    element("$id-down").apply {
        textContent = "−$step"
        setAttribute("aria-label", stepControlName(name, step, up = false))
    }
    element("$id-up").apply {
        textContent = "+$step"
        setAttribute("aria-label", stepControlName(name, step, up = true))
    }
}

/**
 * Wires the ruleset editor of index.html, which New ruleset and Edit open over the settings: a new ruleset starts as a
 * copy of the chosen one with no name. The editor holds its draft until Save, which [handle] passes to the bout.
 */
private fun showRulesetEditor(scoreboard: Scoreboard, handle: (RefereeAction) -> Unit) {
    val editor = dialog("ruleset-editor")
    val name = element("ruleset-name") as HTMLInputElement
    var draft = Ruleset.POINTS_ONLY
    var replacing: Ruleset? = null
    fun edit(changed: Ruleset) {
        draft = changed
        drawRulesetEditor(scoreboard.bout, draft, replacing)
    }
    // The row of each hit value, by its place, highest first: −, + and Remove. index.html has a row per value a ruleset can have.
    (0 until MOST_HITS).forEach { index ->
        val (lower, raise, remove) = element("hit-$index").children.let { row -> (1..3).map { row.item(it) as HTMLElement } }
        fun hit() = draft.hits[index]
        lower.onclick = { edit(draft.copy(hits = draft.hits.stepHit(hit(), up = false))) }
        raise.onclick = { edit(draft.copy(hits = draft.hits.stepHit(hit(), up = true))) }
        remove.onclick = { edit(draft.copy(hits = draft.hits - hit())) }
    }
    fun open(ruleset: Ruleset, editing: Ruleset?) {
        replacing = editing
        name.value = ruleset.label
        element("ruleset-editor-title").textContent = if (editing == null) NEW_RULESET else EDIT_RULESET
        edit(ruleset)
        editor.showModal()
    }
    element("new-ruleset").onclick = { open(scoreboard.bout.nextSettings.ruleset.copy(label = ""), null) }
    element("edit-ruleset").onclick = { open(scoreboard.bout.nextSettings.ruleset, scoreboard.bout.nextSettings.ruleset) }
    name.maxLength = LONGEST_NAME
    name.oninput = { edit(draft.copy(label = name.value)) }
    element("enter-points").onchange = { edit(draft.enteringPoints()) }
    element("enter-hits").onchange = { edit(draft.enteringHits()) }
    element("add-hit").onclick = { edit(draft.copy(hits = draft.hits.addHit())) }
    element("higher-minus-lower").onchange = { edit(draft.withWay(Way.HIGHER_MINUS_LOWER)) }
    element("each-hit-counts").onchange = { edit(draft.withWay(Way.EACH_HIT_COUNTS)) }
    element("hit-points").onchange = { edit(draft.withWay(Way.HIT_POINTS)) }
    element("lower-loses").onchange = { edit(draft.withWay(Way.LOWER_LOSES)) }
    element("double-points-down").onclick = { edit(draft.stepped(doublePointsSteps = -1)) }
    element("double-points-up").onclick = { edit(draft.stepped(doublePointsSteps = 1)) }
    element("ruleset-double-limit-down").onclick = { edit(draft.stepped(doubleLimitSteps = -1)) }
    element("ruleset-double-limit-up").onclick = { edit(draft.stepped(doubleLimitSteps = 1)) }
    element("ruleset-double-limit-switch").onchange = { edit(draft.copy(doubleLimitOn = !draft.doubleLimitOn)) }
    element("ruleset-exchange-limit-down").onclick = { edit(draft.stepped(exchangeLimitSteps = -1)) }
    element("ruleset-exchange-limit-up").onclick = { edit(draft.stepped(exchangeLimitSteps = 1)) }
    element("ruleset-exchange-limit-switch").onchange = { edit(draft.copy(exchangeLimitOn = !draft.exchangeLimitOn)) }
    WARNING_COST_NAMES.indices.forEach { warning ->
        val (lower, _, raise) = element("warning-cost-$warning").children.let { row -> (0..2).map { row.item(it) as HTMLElement } }
        lower.onclick = { edit(draft.steppedWarningCost(warning, -1)) }
        raise.onclick = { edit(draft.steppedWarningCost(warning, 1)) }
    }
    element("ruleset-warning-cost-switch").onchange = { edit(draft.copy(warningCostOn = !draft.warningCostOn)) }
    element("ruleset-warning-limit-down").onclick = { edit(draft.stepped(warningLimitSteps = -1)) }
    element("ruleset-warning-limit-up").onclick = { edit(draft.stepped(warningLimitSteps = 1)) }
    element("ruleset-warning-limit-switch").onchange = { edit(draft.copy(warningLimitOn = !draft.warningLimitOn)) }
    element("warning-limit-loses").onchange = { edit(draft.copy(warningLimitDisqualifies = false)) }
    element("warning-limit-disqualified").onchange = { edit(draft.copy(warningLimitDisqualifies = true)) }
    element("ruleset-warning-limit-across-bouts-down").onclick = { edit(draft.stepped(warningLimitAcrossBoutsSteps = -1)) }
    element("ruleset-warning-limit-across-bouts-up").onclick = { edit(draft.stepped(warningLimitAcrossBoutsSteps = 1)) }
    element("ruleset-warning-limit-across-bouts-switch").onchange = { edit(draft.copy(warningLimitAcrossBoutsOn = !draft.warningLimitAcrossBoutsOn)) }
    element("ruleset-bout-length-down").onclick = { edit(draft.stepped(boutLengthSteps = -1)) }
    element("ruleset-bout-length-up").onclick = { edit(draft.stepped(boutLengthSteps = 1)) }
    element("ruleset-bout-length-switch").onchange = { edit(draft.copy(timerOn = !draft.timerOn)) }
    element("ruleset-last-exchange-down").onclick = { edit(draft.stepped(lastExchangeSteps = -1)) }
    element("ruleset-last-exchange-up").onclick = { edit(draft.stepped(lastExchangeSteps = 1)) }
    element("ruleset-point-cap-down").onclick = { edit(draft.stepped(pointCapSteps = -1)) }
    element("ruleset-point-cap-up").onclick = { edit(draft.stepped(pointCapSteps = 1)) }
    element("ruleset-point-cap-switch").onchange = { edit(draft.copy(pointCapOn = !draft.pointCapOn)) }
    element("ruleset-below-zero-switch").onchange = { edit(draft.withBelowZero(!draft.belowZero)) }
    element("ruleset-losing-score-down").onclick = { edit(draft.stepped(losingScoreSteps = -1)) }
    element("ruleset-losing-score-up").onclick = { edit(draft.stepped(losingScoreSteps = 1)) }
    element("ruleset-losing-score-switch").onchange = { edit(draft.copy(losingScoreOn = !draft.losingScoreOn)) }
    // Save, in the editor's form, closes the editor after this.
    element("save-ruleset").onclick = { handle(RefereeAction.SaveRuleset(draft, replacing)) }
    val deleteConfirmation = dialog("delete-ruleset-confirmation")
    element("delete-ruleset").onclick = {
        // The title names the dialog, so the name is kept apart by its element, which adds no characters.
        element("delete-ruleset-title").apply {
            textContent = "Delete "
            appendElement("span") {
                typedName()
                textContent = replacing?.label
            }
            append("?")
        }
        deleteConfirmation.showModal()
    }
    element("confirm-delete-ruleset").onclick = {
        replacing?.let { handle(RefereeAction.DeleteRuleset(it)) }
        editor.close()
    }
}

/**
 * Wires Results of index.html, which opens over the settings. Each opening and each deletion reads the results the
 * Scoreboard keeps afresh, so a result another tab kept or deleted shows as it is.
 */
private fun showResults(scoreboard: Scoreboard) {
    val results = dialog("results-dialog")
    val confirmation = dialog("delete-result-confirmation")
    // The result the question asks about, or null for Delete all.
    var asked: Result? = null
    fun ask(result: Result?) {
        asked = result
        val words = deleteResultsText(all = result == null)
        element("delete-result-title").textContent = words.title
        element("keep-result").setAttribute("aria-label", words.cancel)
        element("confirm-delete-result").apply {
            textContent = words.confirm
            setAttribute("aria-label", words.confirmName)
        }
        confirmation.showModal()
    }
    element("results").onclick = {
        drawResults(scoreboard.results, ::ask)
        results.showModal()
    }
    element("delete-all-results").onclick = { ask(null) }
    val copied = element("results-copied")
    element("share-results").onclick = {
        val text = scoreboard.results.shareText(::keptAt)
        val navigator = window.navigator.asDynamic()
        // The promise rejects when the referee closes the share sheet without sharing, or the browser refuses the copy: nothing to do then.
        if (navigator.share != undefined) {
            navigator.share(json("text" to text)).catch { }
        } else {
            // Emptied first so a screen reader says the line again on a second copy. Set only if the results are still
            // what was copied, as a deletion can come before the copy finishes.
            copied.textContent = ""
            navigator.clipboard.writeText(text).then {
                if (results.open && scoreboard.results.shareText(::keptAt) == text) copied.textContent = RESULTS_COPIED
            }.catch { }
        }
    }
    results.addEventListener("close", { copied.textContent = "" })
    element("confirm-delete-result").onclick = {
        val result = asked
        if (result == null) scoreboard.deleteAllResults() else scoreboard.deleteResult(result)
        drawResults(scoreboard.results, ::ask)
    }
    // A deleted result, or Delete all once hidden, cannot take the focus back: the title of Results takes it.
    confirmation.addEventListener("close", {
        if (results.open && !results.contains(document.activeElement)) element("results-title").focus()
    })
}

/** The numbered field of the fencer at [index], with [name], named for a screen reader as at the start; [onInput] gets each change. */
private fun Element.appendNameField(idPrefix: String, index: Int, name: String, onInput: (String) -> Unit) {
    appendElement("label") {
        setAttribute("for", "$idPrefix-$index")
        textContent = "${index + 1}"
    }
    val field = appendElement("input") {
        id = "$idPrefix-$index"
        setAttribute("aria-label", fencerNameFieldName(index))
        setAttribute("autocomplete", "off")
        setAttribute("autocapitalize", "words")
        setAttribute("spellcheck", "false")
    } as HTMLInputElement
    field.maxLength = LONGEST_NAME
    field.value = name
    field.oninput = { onInput(field.value) }
}

/** The [texts] of the counts of a row of the pool table or the ranking, said once, in the name, when not counted. */
private fun Element.appendCounts(row: PoolRow, texts: List<String>) =
    texts.forEach {
        appendElement("td") {
            textContent = it
            if (!row.counted) setAttribute("aria-hidden", "true")
        }
    }

/** Fills [table], index.html's pool table or a copy of it, with the pool table of [pool]. */
private fun drawPoolTable(table: Element, pool: Pool) {
    val rows = table.querySelector("tbody")!!
    rows.clear()
    pool.table.forEach { row ->
        rows.appendElement("tr") {
            appendElement("th") {
                setAttribute("scope", "row")
                textContent = row.name
                row.noteText()?.let { note ->
                    setAttribute("aria-label", row.nameText() + if (row.counted) "" else ", $BOUTS_NOT_COUNTED")
                    appendElement("span") {
                        className = "note under-name"
                        textContent = note
                    }
                }
            }
            appendCounts(row, texts = pool.countTexts(row))
        }
    }
    table.querySelector(".table-points-head").unsafeCast<HTMLElement>().hidden = !pool.showsTablePoints
    table.querySelector(".doubles-head").unsafeCast<HTMLElement>().hidden = !pool.countsDoubles
}

/**
 * Draws the tournament view in [view], shown already as it is measured: the [lines] naming the bout on the scoreboard and the
 * one on deck, then the [tournament]'s pools' tables, or from Start elimination its rounds and its placings. It has no control.
 */
private fun drawTournamentView(view: HTMLElement, lines: List<String>, tournament: Tournament) {
    view.clear()
    lines.forEach { line -> view.appendElement("p") { textContent = line } }
    val elimination = tournament.elimination
    if (elimination == null) {
        view.appendElement("div") {
            className = "view-pools"
            tournament.pools.forEachIndexed { index, pool ->
                appendElement("section") {
                    appendElement("h2") { textContent = "Pool ${'A' + index}" }
                    appendElement("p") { textContent = pool.recordedCountText() }
                    if (pool.handedOver) appendElement("p") { textContent = HANDED_OVER_NOTE }
                    val table = ownerDocument!!.importNode(element("pool-table"), true).unsafeCast<Element>()
                    table.removeAttribute("id")
                    drawPoolTable(table, pool)
                    append(table)
                }
            }
        }
        return
    }
    view.appendElement("div") {
        className = "view-rounds"
        appendRounds(elimination)
    }
    tournament.placings?.let { placings ->
        view.appendElement("h2") { textContent = PLACINGS_HEADING }
        val list = view.appendElement("ol") {
            className = "view-placings"
            placings.forEach { placing -> appendElement("li") { appendRead(placing.said, "span").textContent = placing.text } }
        }.unsafeCast<HTMLElement>()
        // As many columns as the width holds of the longest placing, in em as the text size can change after this.
        val size = window.getComputedStyle(list).fontSize.removeSuffix("px").toDouble()
        val widest = list.children.asList().maxOf { it.getBoundingClientRect().width }
        list.style.setProperty("column-width", "${widest / size + 0.1}em")
    }
}

/** Appends [text], which a screen reader reads in place of what shows, and returns the element for what shows, a [shown]. */
private fun Element.appendRead(text: String, shown: String): Element {
    appendElement("span") {
        className = "read"
        textContent = text
    }
    return appendElement(shown) { setAttribute("aria-hidden", "true") }
}

/** The rounds of [elimination] as columns, where its picture has them, with a line from each bout to the one its winner goes on to, and the bout on the scoreboard outlined. */
private fun Element.appendRounds(elimination: Elimination) {
    val picture = elimination.picture
    val at = picture.flatMap { round -> round.bouts.map { it.place to (round.column to it.row) } }.toMap()
    val columns = picture.maxOf { it.column }

    // The style sheet's grid has a column for the lines between two rounds', so the round at column 1 stands in its third.
    fun template(round: String) = (0..columns).joinToString(" 1.35em ") { round }
    appendElement("div") {
        if (elimination.lostBy.isNotEmpty()) className = "score-below"
        setAttribute("style", "--rows: ${elimination.pictureHeight};--cut-columns: ${template("minmax(0, auto)")}; grid-template-columns: ${template("max-content")}")
        picture.forEach { round ->
            appendElement("section") {
                appendElement("h2") {
                    setAttribute("style", "grid-column: ${2 * round.column + 1}; --row: ${round.bouts.first().row}")
                    appendElement("span") { textContent = round.heading }
                }
                appendElement("ol") {
                    round.bouts.forEach { (place, row) ->
                        appendElement("li") {
                            if (place == elimination.onScoreboard) className = "on-scoreboard"
                            setAttribute("style", "grid-column: ${2 * round.column + 1}; --row: $row")
                            appendRead(elimination.boutText(place), "div").apply {
                                appendElement("div") {
                                    elimination.entrants(place).forEach { (fencer, name) ->
                                        appendElement("span") {
                                            if (name != null) className = fencer.id
                                            textContent = elimination.seededText(name, place)
                                        }
                                    }
                                }
                                elimination.recordedText(place)?.let { recorded -> appendElement("span") { textContent = recorded } }
                            }
                        }
                    }
                }
            }
        }
        at.forEach { (place, from) ->
            val (column, row) = at[elimination.winnerGoesTo(place)] ?: return@forEach
            appendElement("div") {
                className = if (row < from.second) "view-line out up" else "view-line out"
                setAttribute("style", "grid-column: ${2 * from.first + 2} / ${2 * column + 1}; --row: ${minOf(row, from.second)}; --rise: ${abs(row - from.second)}")
            }
            appendElement("div") {
                className = "view-line in"
                setAttribute("style", "grid-column: ${2 * column}; --row: $row")
            }
        }
    }
}

/** The lines at the top of the tournament view of this scoreboard's own tournament. */
private val Scoreboard.viewLines: List<String> get() = listOfNotNull(onScoreboardText(), onDeckText())

// The text sizes the tournament view is tried at where it can show whole, as the Android app's: the first a 15th of the
// shorter side of its room, each 5% below the one before, and the one from which on a name that does not fit is cut.
private const val LARGEST_VIEW_TEXT = 1 / 15.0
private const val VIEW_SIZES = 80
private const val CUTS_NAMES_FROM = 35

/**
 * Gives the tournament view drawn in [view] the largest text size at which all of it is in sight, and says whether there is
 * one. With a [least] size in pixels, none smaller is tried and no name is cut.
 */
private fun fitView(view: HTMLElement, least: Double? = null): Boolean {
    val largest = minOf(view.clientWidth, view.clientHeight) * LARGEST_VIEW_TEXT
    fun size(step: Int) = largest * 0.95.pow(step)
    fun fits(step: Int): Boolean {
        val cut = least == null && step >= CUTS_NAMES_FROM
        view.style.fontSize = "${maxOf(size(step), least ?: 0.0)}px"
        view.classList.toggle("cut", cut)
        return view.scrollHeight <= view.clientHeight && (cut || view.scrollWidth <= view.clientWidth)
    }
    // A smaller size never fits worse, so halving the steps finds the largest that fits.
    var low = 0
    var high = if (least == null) VIEW_SIZES else (0 until VIEW_SIZES).count { size(it) > least }
    while (low < high) {
        val step = (low + high) / 2
        if (fits(step)) high = step else low = step + 1
    }
    return fits(high)
}

/**
 * In the spectator window's [page], the tournament view in the bout's place while the bout rules have it show, all of it at
 * the largest text size that fits.
 */
private fun drawTournamentWindow(scoreboard: Scoreboard, page: Document) {
    val tournament = scoreboard.tournament?.takeIf(scoreboard.bout::showsTournamentView)
    page.querySelector("main")!!.unsafeCast<HTMLElement>().hidden = tournament != null
    val view = element("tournament-view", page)
    view.hidden = tournament == null
    if (tournament == null) return
    drawTournamentView(view, scoreboard.viewLines, tournament)
    fitView(view)
}

/**
 * The tournament view in the bout's place on a page that follows a scoreboard: all of it in sight where its text then is at
 * least as large as in the view that opens from the pool, and else at that size, with the page scrolling.
 */
private class FollowedView {
    /** What the view was last drawn of, or null while it does not show. Drawn only once this changes: drawing would stop a scroll under way. */
    private var drawn: List<Any?>? = null

    /** Draws the tournament of the scoreboard the page is [following], if its view shows, and leaves the view where it is scrolled. */
    fun draw(following: Following?) {
        val followed = following?.takeIf { it.showsTournamentView }?.tournament
        val tournament = followed?.tournament
        // The style sheet hides the bout.
        document.querySelector("main")!!.classList.toggle("tournament", tournament != null)
        val view = element("followed-tournament")
        view.hidden = tournament == null
        // The line under the view takes room too. The root element's height, as the window's changes while a phone's address bar goes.
        val drawing = tournament?.let { listOf(followed, following?.away, window.innerWidth, document.documentElement!!.clientHeight) }
        if (drawing == drawn) return
        drawn = drawing
        if (tournament == null) return
        val top = window.scrollY
        val left = view.querySelector(".view-rounds")?.scrollLeft ?: 0.0
        view.style.fontSize = ""
        view.classList.add("whole")
        drawTournamentView(view, followed.lines, tournament)
        if (!fitView(view, least = window.getComputedStyle(document.body!!).fontSize.removeSuffix("px").toDouble())) {
            view.style.fontSize = ""
            view.classList.remove("whole")
        }
        window.scrollTo(0.0, top)
        view.querySelector(".view-rounds")?.scrollLeft = left
    }
}

/** What the pool's question dialog asks: a [Question] of the pool, or to delete the recorded score [DeleteScore.named] at [DeleteScore.place]. */
private sealed interface PoolAsked {
    data class Of(val question: Question) : PoolAsked

    data class DeleteScore(val place: Int, val pool: Int, val named: Map<Fencer, Int>?) : PoolAsked
}

/** What draws the pool dialog from outside [showPool]: all of it, and what it shows of the tournament joined alone, which leaves the focus and a hold in the bout order. */
private class PoolDrawing(val draw: () -> Unit, val drawJoined: () -> Unit)

/**
 * Wires the pool of index.html, which opens over the settings. [onOpen] opens the bout at a place in a pool's bout order,
 * or with no pool the elimination's bout at that place, [onStartExtraTime] starts an extra time, and [onChange] follows each start, record, rename, withdrawal,
 * return and end. The names entered, the count of pools, the role chosen, the count going on, the format and whether there is a bronze match stay while the page is open. With a tournament
 * open, a choice of Pool A, Pool B, …, Ranking and Elimination shows one of them. Join a tournament opens over it, and what it
 * shows of the tournament [joined] is drawn at each change with the [PoolDrawing] it gives.
 */
private fun showPool(scoreboard: Scoreboard, joined: JoinedScoreboard, onOpen: (place: Int, pool: Int?) -> Unit, onStartExtraTime: () -> Unit, onChange: () -> Unit): PoolDrawing {
    val pool = dialog("pool-dialog")
    val question = dialog("pool-question")
    val entered = MutableList(FEWEST_IN_POOL) { "" }
    var count = 1
    // The role chosen for a start and for Add shared pool, none at first.
    var role: Role? = null
    // The count going on chosen, 8 at first, or 4 where 8 is not offered.
    var goingOn = 8
    // The elimination's format, single at first.
    var double = FORMAT_CHOICES.first()
    // Whether a single elimination has a bronze match, on at first.
    var bronzeMatch = BRONZE_MATCH_AT_FIRST
    // The pool shown, the count of pools for the ranking, or one more for the elimination.
    var chosen = 0

    // The names of the single pool drawn, or null while the dialog shows none: another tab may have replaced it since.
    var drawnPool: List<String>? = null
    fun shown() = if (scoreboard.tournament == null) 0 else chosen.coerceIn(0, scoreboard.pools.size + 1)
    // What the question open asks, which its confirm does; and the pool drawn again, once draw is declared below.
    var asked: PoolAsked? = null
    var redraw = {}
    fun drawProblem() {
        val problem = startProblem(entered, count, role)
        element("pool-problem").apply {
            hidden = problem == null
            textContent = problem.orEmpty()
        }
        (element("start-pool") as HTMLButtonElement).disabled = problem != null
    }

    // The roles offered in [group] for a pool, or for a [tournament], the one chosen checked. Rebuilt only when the roles
    // offered change, so a choice keeps the focus.
    fun drawRoleChoice(group: HTMLElement, name: String, tournament: Boolean, onChoose: () -> Unit) {
        val roles = rolesFor(tournament)
        if (group.children.length != roles.size) {
            group.clear()
            roles.forEach { offered ->
                choice(group, name, offered.label).onchange = {
                    role = offered
                    onChoose()
                }
            }
        }
        roles.forEachIndexed { index, offered -> (group.children.item(index)!!.firstElementChild as HTMLInputElement).checked = offered == role }
    }

    // The table orders in [group], the chosen one, or the pool's, checked; each choice unavailable unless [enabled]. Rebuilt
    // only when the table orders change, so a choice keeps the focus.
    fun drawTableOrderChoice(group: HTMLElement, name: String, enabled: Boolean, onChoose: () -> Unit) {
        val orders = scoreboard.tableOrders
        if ((0 until group.children.length).map { group.children.item(it)!!.textContent } != orders.map { it.label }) {
            group.clear()
            orders.forEachIndexed { index, order ->
                // By its place, as an edit that keeps the name leaves the choice as it was.
                choice(group, name, order.label, typed = order != TableOrder.WINS).onchange = {
                    scoreboard.tableOrders.getOrNull(index)?.let(scoreboard::chooseTableOrder)
                    onChoose()
                }
            }
        }
        val chosen = scoreboard.tableOrder
        orders.forEachIndexed { index, order ->
            (group.children.item(index)!!.firstElementChild as HTMLInputElement).apply {
                checked = order == chosen
                disabled = !enabled
            }
        }
    }

    // The table order Share last copied, which the line under the controls is about.
    var copiedOrder: TableOrder? = null

    // The table order the controls show chosen, which Share sends: another tab can have chosen another one since.
    var drawnOrder = TableOrder.WINS

    // For every count of pools, the table order choice, Share and Edit while a custom one is chosen, New table order and Add
    // shared table order.
    fun drawTableOrderEntry() {
        element("table-order-label").textContent = TABLE_ORDER_NAME
        drawTableOrderChoice(element("table-orders"), "table-order", enabled = true) { drawTableOrderEntry() }
        val chosen = scoreboard.tableOrder
        drawnOrder = chosen
        if (chosen != copiedOrder) element("table-order-copied").textContent = ""
        element("share-table-order").apply {
            hidden = chosen !in scoreboard.customTableOrders
            setAttribute("aria-label", chosen.shareDescription())
        }
        element("edit-table-order").apply {
            hidden = chosen !in scoreboard.customTableOrders
            setAttribute("aria-label", chosen.editDescription())
        }
        element("new-table-order").apply {
            textContent = NEW_TABLE_ORDER
            setAttribute("aria-label", chosen.newDescription())
        }
    }
    fun drawNames() {
        val names = element("pool-names")
        names.clear()
        entered.forEachIndexed { index, name ->
            names.appendElement("p") {
                appendNameField("pool-name", index, name) {
                    entered[index] = it
                    drawProblem()
                }
                if (entered.size > FEWEST_IN_POOL) {
                    (appendElement("button") { textContent = "Remove" } as HTMLElement).apply {
                        setAttribute("aria-label", removeFencerName(index))
                        onclick = {
                            entered.removeAt(index)
                            drawNames()
                            element("pool-title").focus()
                        }
                    }
                }
            }
        }
        element("add-fencer").hidden = entered.size >= MOST_IN_POOL * count
        element("start-pool").apply {
            textContent = startPoolText(count)
            setAttribute("aria-label", startPoolName(count))
        }
        drawRoleChoice(element("pool-roles"), "pool-role", tournament = count > 1) { drawProblem() }
        drawProblem()
        drawTableOrderEntry()
    }
    (1..MOST_POOLS).forEach { pools ->
        choice(element("pool-count"), "pool-count", "$pools").apply {
            checked = pools == count
            onchange = {
                count = pools
                role = role.whereOffered(tournament = pools > 1)
                drawNames()
            }
        }
    }
    fun ask(words: QuestionText, asking: PoolAsked) {
        element("pool-question-title").textContent = words.title
        element("pool-question-text").apply {
            textContent = words.body.orEmpty()
            hidden = words.body == null
        }
        element("pool-question-cancel").setAttribute("aria-label", words.cancel)
        element("pool-question-confirm").apply {
            textContent = words.confirm
            setAttribute("aria-label", words.confirmName)
        }
        asked = asking
        question.showModal()
    }

    // A question of the pool, in the bout module's words. One about a change another tab has already made does not open:
    // drawn again, the control that asked may hide, and the pool's title, or New bout with the pool closed, takes the focus.
    fun ask(asking: Question) {
        val words = scoreboard.text(asking, scoresNotSent = joined.tournament?.scoresSent == false)
        if (words != null) return ask(words, PoolAsked.Of(asking))
        redraw()
        onChange()
        element(if (pool.open) "pool-title" else "new-bout").focus()
    }

    // The elimination of the [tournament]: why it cannot start yet, or Fencers going on, Format, for a single one Bronze match, its bout length and point cap and Start elimination, or once
    // started its rounds, each bout as a pool bout shows, and the placings under the final.
    fun drawElimination(tournament: Tournament, draw: () -> Unit) {
        val elimination = tournament.elimination
        val waiting = tournament.handedOverText ?: tournament.waitText()
        element("elimination-wait").apply {
            hidden = elimination != null || waiting == null
            textContent = waiting.orEmpty()
        }
        element("elimination-start").hidden = elimination != null || waiting != null
        element("going-on-label").textContent = GOING_ON_LABEL
        val choices = tournament.goingOnChoices
        val going = goingOn.takeIf { it in choices } ?: choices.firstOrNull() ?: 0
        val group = element("going-on")
        // Rebuilt only when the counts offered change, so a choice keeps the focus.
        if ((0 until group.children.length).map { group.children.item(it)!!.textContent } != choices.map { "$it" }) {
            group.clear()
            choices.forEach { count ->
                choice(group, "going-on", "$count").onchange = {
                    goingOn = count
                    draw()
                }
            }
        }
        choices.forEachIndexed { index, count -> (group.children.item(index)!!.firstElementChild as HTMLInputElement).checked = count == going }
        element("format-label").textContent = FORMAT_LABEL
        val formats = element("format")
        // Built once, so a choice keeps the focus.
        if (formats.children.length == 0) {
            FORMAT_CHOICES.forEach { format ->
                choice(formats, "format", formatText(format)).onchange = {
                    double = format
                    draw()
                }
            }
        }
        FORMAT_CHOICES.forEachIndexed { index, format -> (formats.children.item(index)!!.firstElementChild as HTMLInputElement).checked = format == double }
        element("bronze-match-row").hidden = double
        element("bronze-match-name").textContent = BRONZE_MATCH
        drawSetting("bronze-match", bronzeMatch)
        element("bronze-match-switch").onchange = {
            bronzeMatch = !bronzeMatch
            draw()
        }
        scoreboard.eliminationSettings?.let { drawBoutLengthAndPointCap("elimination-", it) }
        element("start-elimination").onclick = { ask(Question.StartElimination(going, double, bronzeMatch)) }
        val rounds = element("elimination-rounds")
        rounds.clear()
        if (elimination == null) return
        elimination.rounds.forEach { round ->
            rounds.appendElement("h2") { textContent = round.heading }
            rounds.appendElement("ol") {
                round.places.forEach { place ->
                    val against = elimination.pairText(place)
                    val recorded = elimination.recordedText(place)
                    val opens = elimination.opens(place)
                    val entrants = elimination.entrants(place)
                    appendElement("li") {
                        val button = appendElement("button") {
                            // A bout that does not open keeps its colours: it is not yet decided, or the next bout is recorded.
                            className = if (opens) "pool-bout" else "pool-bout fixed"
                            if (!opens) setAttribute("disabled", "")
                            setAttribute("aria-label", (if (opens) "Open the bout " else "") + elimination.boutText(place))
                            appendElement("span") {
                                Fencer.entries.forEachIndexed { index, fencer ->
                                    if (index > 0) append(" – ")
                                    val name = entrants[fencer]
                                    appendElement("span") {
                                        if (name != null) className = fencer.id
                                        textContent = elimination.seededText(name, place)
                                    }
                                }
                            }
                            appendElement("span") { textContent = recorded.orEmpty() }
                        } as HTMLElement
                        button.onclick = { onOpen(place, null) }
                        if (place == elimination.onScoreboard) {
                            val bout = scoreboard.bout
                            appendElement("p") {
                                appendElement("span") {
                                    className = "note"
                                    textContent = bout.onScoreboardText()
                                }
                                if (scoreboard.canRecordScore || scoreboard.needsWinnerText() != null) {
                                    (appendElement("button") { textContent = RECORD_SCORE_TEXT } as HTMLButtonElement).apply {
                                        setAttribute("aria-label", recordScoreName(against))
                                        disabled = !scoreboard.canRecordScore
                                        onclick = { ask(Question.RecordScore) }
                                    }
                                }
                            }
                            scoreboard.needsWinnerText()?.let { line ->
                                appendElement("p") {
                                    className = "note"
                                    textContent = line
                                }
                            }
                            if (scoreboard.canStartExtraTime) {
                                (appendElement("button") { textContent = START_EXTRA_TIME } as HTMLElement).onclick = { onStartExtraTime() }
                            }
                        }
                    }
                }
            }
        }
        tournament.placings?.let { placings ->
            rounds.appendElement("h2") { textContent = PLACINGS_HEADING }
            rounds.appendElement("table") {
                id = "placings"
                appendElement("tbody") {
                    placings.forEach { placing ->
                        appendElement("tr") {
                            appendElement("th") {
                                setAttribute("scope", "row")
                                setAttribute("aria-label", placing.said)
                                textContent = placing.text
                            }
                        }
                    }
                }
            }
        }
    }
    // Join a tournament, over the pool: what the scoreboard picked says of itself, and Join once it can be joined.
    val joinTournament = dialog("join-tournament-dialog")
    fun drawPicked() {
        val problem = roleProblem(role, tournament = false)
        element("join-tournament-role-problem").apply {
            hidden = problem == null
            textContent = problem.orEmpty()
        }
        element("join-tournament-line").textContent = joined.line.orEmpty()
        (element("choose-scoreboard") as HTMLButtonElement).apply {
            hidden = joined.chosen
            disabled = problem != null
        }
        element("choose-scoreboard-again").hidden = !joined.chosen
        (element("join-scoreboard") as HTMLButtonElement).apply {
            hidden = joined.number == null
            // The role can have gone since the pick, as with Tournament manager chosen for a start.
            disabled = problem != null
            joined.number?.let { setAttribute("aria-label", joinScoreboardName("Join", it)) }
        }
    }

    // What the pool shows of the tournament joined, whose pool comes from it: nothing starts here meanwhile.
    fun drawJoined() {
        val tournament = joined.tournament
        val none = scoreboard.pools.isEmpty()
        val letter = scoreboard.pool?.letter
        listOf("pool-entry", "start-pool").forEach { element(it).hidden = !none || tournament != null }
        if (none) element("add-shared-pool").hidden = tournament != null
        element("join-a-tournament").hidden = webBluetooth == null || tournament != null || !none && letter == null
        element("joined-tournament").hidden = tournament == null
        element("scores-sent").hidden = tournament == null || letter == null
        if (tournament != null) {
            element("joined-tournament-text").textContent = joinedTournamentText(tournament.number, tournament.away, tournament.code, tournament.accepted, hasPool = letter != null)
            element("join-tournament-again").apply {
                hidden = tournament.away == null
                setAttribute("aria-label", joinAgainName(tournament.number))
            }
            element("choose-tournament-again").hidden = tournament.away == null
            if (letter != null) element("scores-sent").textContent = scoresSentText(letter, tournament.scoresSent, tournament.noMore)
        }
        drawPicked()
    }
    fun draw() {
        val pools = scoreboard.pools
        val tournament = scoreboard.tournament
        val elimination = tournament?.elimination
        drawnPool = if (tournament == null) pools.singleOrNull()?.names else null
        val shown = shown()
        val open = pools.getOrNull(shown)
        val showsElimination = tournament != null && shown == pools.size + 1
        // Beside End tournament it takes a pool handed back, until the elimination starts.
        element("add-shared-pool").apply {
            hidden = pools.isNotEmpty() && (tournament == null || elimination != null || showsElimination)
            setAttribute("aria-label", addSharedPoolName(tournament != null))
        }
        drawJoined()
        element("pool-title").textContent = open?.letter?.let { "Pool $it" } ?: "Pool"
        element("your-role").hidden = pools.isEmpty()
        element("your-role-text").textContent = yourRoleText(scoreboard.role)
        val handedOver = open?.handedOver == true
        element("pool-handed-over").hidden = !handedOver
        // A pool of the tournament is handed over beside Withdraw a fencer, and taken back in its place.
        val letter = 'A' + shown
        element("hand-over").apply {
            hidden = open == null || tournament == null || elimination != null || handedOver
            setAttribute("aria-label", handOverName(letter))
        }
        element("take-back").apply {
            hidden = !handedOver || elimination != null
            setAttribute("aria-label", takeBackName(letter))
        }
        // A shared pool added here is handed back, before Export report.
        element("hand-back").apply {
            hidden = open?.letter == null
            setAttribute("aria-label", open?.letter?.let(::handBackName).orEmpty())
        }
        element("open-tournament-view").hidden = tournament == null
        element("export-report").apply {
            hidden = pools.isEmpty()
            setAttribute("aria-label", exportReportName(tournament != null))
        }
        element("end-pool").apply {
            hidden = pools.isEmpty()
            textContent = endPoolText(tournament != null)
            setAttribute("aria-label", endPoolName(tournament != null))
        }
        element("pool-open").hidden = open == null
        // A fencer is renamed or withdrawn in the pool shown, until the elimination starts, unless it is with another scoreboard.
        listOf("edit-names", "withdraw-fencer").forEach { element(it).hidden = open == null || elimination != null || handedOver }
        element("ranking").hidden = tournament == null || shown != pools.size
        element("elimination").hidden = !showsElimination
        val choices = element("pool-choice")
        choices.hidden = tournament == null
        // Rebuilt only when the count of pools changes, so a choice keeps the focus.
        if (tournament != null && choices.children.length != pools.size + 2) {
            choices.clear()
            (pools.indices.map { "Pool ${'A' + it}" } + "Ranking" + "Elimination").forEachIndexed { index, label ->
                choice(choices, "pool-choice", label).onchange = {
                    chosen = index
                    draw()
                }
            }
        }
        (0 until choices.children.length).forEach { (choices.children.item(it)!!.firstElementChild as HTMLInputElement).checked = it == shown }
        if (pools.isEmpty()) return drawNames()
        if (showsElimination) return drawElimination(tournament!!) { draw() }
        if (open == null) {
            val ranking = element("ranking-table").querySelector("tbody") as HTMLElement
            ranking.clear()
            element("ranking-table-points-head").hidden = tournament?.showsTablePoints != true
            tournament?.ranking?.forEachIndexed { index, ranked ->
                val row = ranked.row
                ranking.appendElement("tr") {
                    appendElement("th") {
                        setAttribute("scope", "row")
                        val note = ranked.noteText()
                        setAttribute("aria-label", "Place ${index + 1}, ${row.name}, $note" + if (row.counted) "" else ", $BOUTS_NOT_COUNTED")
                        textContent = "${index + 1}. ${row.name}"
                        appendElement("span") {
                            className = "note under-name"
                            textContent = note
                        }
                    }
                    appendCounts(row, texts = tournament.countTexts(row))
                }
            }
            return
        }
        val bouts = element("pool-bouts")
        bouts.clear()
        open.order.forEachIndexed { place, names ->
            val against = open.pairText(place)
            val notCounted = open.notCountedText(place)
            val counts = notCounted == null
            val recorded = notCounted ?: open.recordedText(place)
            // Once the elimination has started, or while the pool is with another scoreboard, no pool bout opens.
            val opens = counts && elimination == null && !handedOver
            // A recorded bout that opens has its score deleted after a question, on a hold or the Delete key, as a result does.
            val deletes = opens && place in open.scores
            bouts.appendElement("li") {
                val button = appendElement("button") {
                    // A bout that does not count is dimmed and does not open; one fixed by the elimination keeps its colours.
                    className = if (counts && !opens) "pool-bout fixed" else "pool-bout"
                    if (!opens) setAttribute("disabled", "")
                    if (deletes) setAttribute("aria-keyshortcuts", "Delete")
                    setAttribute(
                        "aria-label",
                        if (counts) {
                            (if (opens) "Open the bout " else "") + against + recorded?.let { ", recorded $it" }.orEmpty() +
                                if (deletes) ", hold to delete the recorded score" else ""
                        } else {
                            open.notCountedDescription(place)
                        },
                    )
                    appendElement("span") {
                        // Each name in its fencer's colour, Red first.
                        Fencer.entries.forEachIndexed { index, fencer ->
                            if (index > 0) append(" – ")
                            appendElement("span") {
                                className = fencer.id
                                textContent = names[fencer]
                            }
                        }
                    }
                    appendElement("span") { textContent = recorded.orEmpty() }
                } as HTMLElement
                // Asked from the stored pool, and Delete deletes only the score the question named, so a score another
                // tab recorded since stays.
                val askDelete = {
                    val stored = scoreboard.pools.getOrNull(shown)?.takeIf { deletes && place in it.scores && it.counts(place) }
                    if (stored != null) {
                        ask(stored.deleteScoreText(place), PoolAsked.DeleteScore(place, shown, stored.scores[place]))
                    }
                }
                // A hold never also opens the bout.
                onTapAndHold(button, onTap = { onOpen(place, shown) }, onHold = askDelete)
                button.onkeydown = { if (it.key == "Delete") askDelete() }
                if (place == open.onScoreboard) {
                    val bout = scoreboard.bout
                    appendElement("p") {
                        appendElement("span") {
                            className = "note"
                            textContent = bout.onScoreboardText()
                        }
                        if (scoreboard.canRecordScore) {
                            (appendElement("button") { textContent = RECORD_SCORE_TEXT } as HTMLElement).apply {
                                setAttribute("aria-label", recordScoreName(against))
                                onclick = { ask(Question.RecordScore) }
                            }
                        }
                    }
                }
            }
        }
        drawPoolTable(element("pool-table"), open)
        // The pool's table order, fixed until the pool or tournament ends.
        element("pool-table-order-label").textContent = TABLE_ORDER_NAME
        drawTableOrderChoice(element("pool-table-orders"), "pool-table-order", enabled = false) {}
    }
    redraw = { draw() }
    // Each reads the tournament as stored now: with one another tab ended, nothing is chosen and draw shows no elimination.
    wireBoutLengthAndPointCap("elimination-") { changed ->
        scoreboard.eliminationSettings?.let { scoreboard.chooseEliminationSettings(it.changed()) }
        draw()
    }
    showTableOrderEditor(scoreboard) {
        draw()
        onChange()
    }
    element("share-table-order").onclick = {
        val order = drawnOrder
        shareOrCopy(order.sharedText()) {
            // Another table order can be chosen, or the pool closed, before the copy finishes.
            if (pool.open && drawnOrder == order) {
                copiedOrder = order
                element("table-order-copied").textContent = SHARED_TABLE_ORDER_COPIED
            }
        }
    }
    pool.addEventListener("close", { element("table-order-copied").textContent = "" })
    val sharedTableOrder = dialog("shared-table-order-dialog")
    val tableOrderField = element("shared-table-order-text") as HTMLTextAreaElement
    fun drawTableOrderReading() {
        val reading = scoreboard.sharedTableOrderReading(tableOrderField.value)
        element("shared-table-order-line").textContent = if (tableOrderField.value.isBlank()) ADD_SHARED_TABLE_ORDER.prompt else reading.line
        (element("confirm-shared-table-order") as HTMLButtonElement).disabled = reading !is SharedTableOrderReading.Adds
    }
    tableOrderField.oninput = { drawTableOrderReading() }
    element("add-shared-table-order").onclick = {
        tableOrderField.value = ""
        drawTableOrderReading()
        sharedTableOrder.showModal()
    }
    // Add, in the dialog's form, closes the dialog after this.
    element("confirm-shared-table-order").onclick = {
        scoreboard.addSharedTableOrder(tableOrderField.value)
        draw()
        onChange()
    }
    val editNames = dialog("edit-names-dialog")
    // The pool's names as the referee changes them, and the pool shown when Edit names opened, with its names then.
    val editing = mutableListOf<String>()
    var editingPool = 0
    var editingFrom = emptyList<String>()
    fun drawEditProblem() {
        val problem = renameProblem(scoreboard.pools, editingPool, editing)
        element("edit-names-problem").apply {
            hidden = problem == null
            textContent = problem.orEmpty()
        }
        (element("save-names") as HTMLButtonElement).disabled = problem != null
    }
    element("edit-names").onclick = {
        editingPool = shown()
        scoreboard.pools.getOrNull(editingPool)?.let { open ->
            editingFrom = open.names
            editing.clear()
            editing.addAll(open.names)
            val list = element("edit-names-list")
            list.clear()
            editing.forEachIndexed { index, name ->
                list.appendElement("p") {
                    appendNameField("edit-name", index, name) {
                        editing[index] = it
                        drawEditProblem()
                    }
                }
            }
            drawEditProblem()
            editNames.showModal()
        }
    }
    // The Scoreboard reads the stored pool first: a pool another tab ended, or whose names it changed, stores nothing,
    // and draw shows the pool as stored.
    element("save-names").onclick = {
        scoreboard.rename(editingFrom, editing.toList())
        editNames.close()
        draw()
        onChange()
        element("pool-title").focus()
    }
    // The roles Change opens, of the pool or tournament as stored now. One another tab ended has no role to change, and
    // Change, which has the focus, goes with it.
    val roleDialog = dialog("role-dialog")
    fun drawRole() {
        draw()
        onChange()
        if (scoreboard.pools.isEmpty()) element("pool-title").focus()
    }
    element("change-role").onclick = {
        if (scoreboard.pools.isEmpty()) {
            drawRole()
        } else {
            element("role-title").textContent = yourRoleText(scoreboard.role)
            val list = element("role-list")
            list.clear()
            rolesFor(tournament = scoreboard.tournament != null).forEach { offered ->
                list.appendElement("div") {
                    (appendElement("button") { textContent = offered.label } as HTMLElement).onclick = {
                        scoreboard.changeRole(offered)
                        roleDialog.close()
                        drawRole()
                    }
                }
            }
            roleDialog.showModal()
        }
    }
    val withdrawList = dialog("withdraw-dialog")
    // The withdraw list of the pool shown, as the bout module gives it. Its question reads the stored pool again, as
    // another tab may have recorded a bout of the fencer's since the list opened.
    element("withdraw-fencer").onclick = {
        scoreboard.pools.getOrNull(shown())?.let { open ->
            val list = element("withdraw-list")
            list.clear()
            withdrawList(open).forEach { entry ->
                list.appendElement("div") {
                    (appendElement("button") { textContent = entry.text } as HTMLElement).apply {
                        setAttribute("aria-label", entry.name)
                        onclick = {
                            withdrawList.close()
                            ask(entry.question)
                        }
                    }
                }
            }
            withdrawList.showModal()
        }
    }
    element("pool").onclick = {
        val pools = scoreboard.pools
        chosen = if (scoreboard.tournament?.elimination?.onScoreboard != null) pools.size + 1 else pools.indexOfFirst { it.onScoreboard != null }.coerceAtLeast(0)
        draw()
        pool.showModal()
    }
    // A control that hides itself cannot keep the focus: the title of the pool takes it.
    element("add-fencer").onclick = {
        entered.add("")
        drawNames()
        if (entered.size >= MOST_IN_POOL * count) element("pool-title").focus()
    }
    val pasteNames = dialog("paste-names-dialog")
    val namesField = element("paste-names-text") as HTMLTextAreaElement
    fun drawPasted() {
        val pasted = readPastedNames(namesField.value)
        element("paste-names-line").textContent = pasted.lineText(entered)
        (element("confirm-paste-names") as HTMLButtonElement).disabled = !pasted.canUse
    }
    namesField.oninput = { drawPasted() }
    element("paste-names").onclick = {
        namesField.value = ""
        drawPasted()
        pasteNames.showModal()
    }
    element("confirm-paste-names").onclick = {
        entered.clear()
        entered.addAll(readPastedNames(namesField.value).fields)
        pasteNames.close()
        draw()
        element("pool-title").focus()
    }
    element("start-pool").onclick = {
        // The Scoreboard starts nothing while a pool is open, as one another tab started: draw then shows that pool.
        scoreboard.startPool(entered, count, role)
        chosen = 0
        draw()
        onChange()
        element("pool-title").focus()
    }
    element("end-pool").onclick = { ask(Question.End) }
    // The tournament view of the tournament as stored now. One another tab ended has none, and its control goes with it.
    val tournamentView = dialog("tournament-dialog")
    element("open-tournament-view").onclick = {
        val open = scoreboard.tournament
        if (open == null) {
            draw()
            onChange()
            element("pool-title").focus()
        } else {
            tournamentView.showModal()
            drawTournamentView(element("tournament-view"), scoreboard.viewLines, open)
        }
    }
    // Downloads the Pool report or the Tournament report, sending nothing anywhere. The pool or tournament is read from the
    // store at the click, so a score another tab recorded is in it; where another tab ended it, or a single pool is
    // no longer the one drawn, nothing downloads and the dialog shows what is stored.
    element("export-report").onclick = {
        val now = Date()
        val date = "${now.getFullYear()}-${"${now.getMonth() + 1}".padStart(2, '0')}-${"${now.getDate()}".padStart(2, '0')}"
        val tournament = scoreboard.tournament
        val single = scoreboard.pool
        val report = tournament?.reportText(date) ?: single?.reportText(date)
        if (report == null || single?.names != drawnPool) {
            draw()
        } else {
            download(Blob(arrayOf(report), BlobPropertyBag("text/plain")), reportFileName(date, tournament != null))
        }
    }
    // Hand over and Hand back go to the browser's share sheet or, where it has none, are copied, as Share does for a
    // ruleset. The Scoreboard reads the stored tournament first, so a pool another tab handed over is not handed over again.
    val copied = element("pool-copied")
    fun share(text: String?) {
        if (text != null) shareOrCopy(text) { copied.textContent = SHARED_POOL_COPIED }
    }
    element("hand-over").onclick = {
        share(scoreboard.handOver(shown()))
        draw()
        onChange()
        element("pool-title").focus()
    }
    element("hand-back").onclick = { share(scoreboard.handBack()) }
    element("take-back").onclick = {
        scoreboard.takeBack(shown())
        copied.textContent = ""
        draw()
        onChange()
        element("pool-title").focus()
    }
    pool.addEventListener("close", { copied.textContent = "" })
    val sharedPool = dialog("shared-pool-dialog")
    val sharedField = element("shared-pool-text") as HTMLTextAreaElement
    fun drawReading() {
        val reading = scoreboard.sharedPoolReading(sharedField.value)
        element("shared-pool-line").textContent = if (sharedField.value.isBlank()) ADD_SHARED_POOL.prompt else reading.line
        val waitsFor = addProblem(reading, role)
        element("shared-pool-role").hidden = scoreboard.tournament != null
        element("shared-pool-role-problem").apply {
            hidden = waitsFor == null
            textContent = waitsFor.orEmpty()
        }
        (element("confirm-shared-pool") as HTMLButtonElement).disabled = !reading.canAdd || waitsFor != null
    }
    sharedField.oninput = { drawReading() }
    element("add-shared-pool").onclick = {
        sharedField.value = ""
        drawRoleChoice(element("shared-pool-roles"), "shared-pool-role", tournament = false) { drawReading() }
        drawReading()
        sharedPool.showModal()
    }
    // Add, in the dialog's form, closes the dialog after this. The Scoreboard adds nothing over a pool another tab started.
    element("confirm-shared-pool").onclick = {
        // The pool shown is the one added, or the one handed back.
        chosen = (scoreboard.sharedPoolReading(sharedField.value) as? SharedPoolReading.HandedBack)?.index ?: 0
        scoreboard.addSharedPool(sharedField.value, role)
        draw()
        onChange()
    }
    sharedPool.addEventListener("close", {
        // The role chosen there is the one for a start too.
        draw()
        if (pool.open) element("pool-title").focus()
    })
    // Opens Join a tournament with the role of the tournament joined, or of the open pool, chosen already.
    fun openJoinTournament() {
        role = joined.tournament?.role ?: if (scoreboard.pools.isEmpty()) role.whereOffered(tournament = false) else scoreboard.role
        drawRoleChoice(element("join-tournament-roles"), "join-tournament-role", tournament = false) { drawPicked() }
        drawPicked()
        if (!joinTournament.open) joinTournament.showModal()
    }
    element("join-a-tournament").onclick = { openJoinTournament() }
    listOf("choose-scoreboard", "choose-scoreboard-again").forEach { element(it).onclick = { joined.choose() } }
    // Join, in the dialog's form, closes the dialog after this. An open pool takes the role chosen.
    element("join-scoreboard").onclick = {
        role?.let {
            if (scoreboard.pools.isNotEmpty() && scoreboard.role != it) scoreboard.changeRole(it)
            joined.join(it)
        }
        draw()
        onChange()
    }
    joinTournament.addEventListener("close", {
        joined.closed()
        // The role chosen there is the one for a start too.
        draw()
        if (pool.open) element("pool-title").focus()
    })
    element("join-tournament-again").onclick = { joined.joinAgain() }
    element("choose-tournament-again").onclick = { joined.choose(onChosen = ::openJoinTournament) }
    // The controls of the tournament joined go with it.
    element("leave-tournament").onclick = {
        joined.leave()
        draw()
        element("pool-title").focus()
    }
    // Next bout in the control bar asks here too, with the pool closed. Once another tab recorded the bouts left, Next bout hides.
    element("next-bout").onclick = { ask(Question.NextBout) }
    element("record-score").onclick = { ask(Question.RecordScore) }
    // Confirm, in the question's form, closes the question after this. Delete deletes only the score the question named.
    element("pool-question-confirm").onclick = {
        when (val open = asked) {
            is PoolAsked.Of -> scoreboard.confirm(open.question)
            is PoolAsked.DeleteScore -> if (scoreboard.pools.getOrNull(open.pool)?.scores?.get(open.place) == open.named) scoreboard.deleteRecordedScore(open.place, open.pool)
            null -> {}
        }
        draw()
        onChange()
    }
    // The fencer the question last asked whether to withdraw after Record or Next bout, until it closes.
    var withdrawalShown: String? = null
    // A control the change hid, as End pool, cannot take the focus back: the title of the pool takes it.
    // Next bout hides once the bout it opened is on the scoreboard, and the focus stays in the closed question: New bout, beside it, takes it.
    question.addEventListener("close", {
        // Cancel, Escape and a tap outside leave the fencer in, as Withdraw has already answered.
        val shown = withdrawalShown
        withdrawalShown = null
        if (shown != null && scoreboard.withdrawalAsked == shown) {
            scoreboard.answerWithdrawal(withdraw = false)
            draw()
            onChange()
        }
        // After Record or Next bout stored a bout the warning limit disqualified a fencer in, and after each answer.
        // Its confirm answers it, as the Scoreboard confirms the withdrawal it asked.
        val withdrawing = scoreboard.withdrawalAsked
        val words = withdrawing?.let { scoreboard.text(Question.Withdraw(it)) }
        if (withdrawing != null && words != null) {
            withdrawalShown = withdrawing
            ask(words, PoolAsked.Of(Question.Withdraw(withdrawing)))
            return@addEventListener
        }
        if (pool.open && !pool.contains(document.activeElement)) element("pool-title").focus()
        if (!pool.open && question.contains(document.activeElement)) element("new-bout").focus()
    })
    return PoolDrawing({ if (pool.open) draw() }, ::drawJoined)
}

/**
 * Wires the table order editor of index.html, which New table order and Edit open over the pool: a new table order starts
 * as a copy of the chosen one with no name. The editor holds its draft until Save. [onChange] follows each save and deletion.
 */
private fun showTableOrderEditor(scoreboard: Scoreboard, onChange: () -> Unit) {
    val editor = dialog("table-order-editor")
    val name = element("table-order-name") as HTMLInputElement
    var draft = TableOrder.WINS
    var replacing: TableOrder? = null
    fun draw() {
        TableOutcome.entries.forEachIndexed { index, outcome ->
            val (lower, value, raise) = element("table-points-$index").children.let { row -> (0..2).map { row.item(it) as HTMLElement } }
            val points = draft.points(outcome)
            element("table-points-$index-label").textContent = outcome.rowName
            value.textContent = tablePointsText(points)
            lower.setAttribute("aria-label", outcome.stepName(up = false))
            raise.setAttribute("aria-label", outcome.stepName(up = true))
            (lower as HTMLButtonElement).disabled = points == TABLE_POINTS.first
            (raise as HTMLButtonElement).disabled = points == TABLE_POINTS.last
        }
        draft.thenBy.forEachIndexed { index, chosen ->
            val group = element("then-by-$index")
            // After the row's number.
            TableKey.entries.forEachIndexed { at, key -> (group.children.item(at + 1)!!.firstElementChild as HTMLInputElement).checked = key == chosen }
        }
        val problem = scoreboard.tableOrderNameProblem(draft.label, replacing)
        element("table-order-problem").apply {
            hidden = problem == null
            textContent = problem.orEmpty()
        }
        (element("save-table-order") as HTMLButtonElement).disabled = problem != null
        element("delete-table-order").apply {
            hidden = replacing == null
            setAttribute("aria-label", replacing?.deleteDescription().orEmpty())
        }
    }
    fun edit(changed: TableOrder) {
        draft = changed
        draw()
    }
    TableOutcome.entries.forEachIndexed { index, outcome ->
        val (lower, _, raise) = element("table-points-$index").children.let { row -> (0..2).map { row.item(it) as HTMLElement } }
        lower.onclick = { edit(draft.steppedPoints(outcome, -1)) }
        raise.onclick = { edit(draft.steppedPoints(outcome, 1)) }
    }
    element("then-by-label").textContent = THEN_BY_NAME
    (0 until THEN_BY_KEYS).forEach { index ->
        val group = element("then-by-$index")
        group.setAttribute("aria-label", "$THEN_BY_NAME ${index + 1}")
        TableKey.entries.forEach { key -> choice(group, "then-by-$index", key.label).onchange = { edit(draft.withThenBy(index, key)) } }
    }
    name.maxLength = LONGEST_NAME
    name.setAttribute("aria-label", TABLE_ORDER_NAME_FIELD)
    name.oninput = { edit(draft.copy(label = name.value)) }
    fun open(order: TableOrder, editing: TableOrder?) {
        replacing = editing
        name.value = order.label
        element("table-order-editor-title").textContent = if (editing == null) NEW_TABLE_ORDER else EDIT_TABLE_ORDER
        edit(order)
        editor.showModal()
    }
    element("new-table-order").onclick = { open(scoreboard.tableOrder.copy(label = ""), null) }
    element("edit-table-order").onclick = { open(scoreboard.tableOrder, scoreboard.tableOrder) }
    element("cancel-table-order").setAttribute("aria-label", CANCEL_TABLE_ORDER)
    element("save-table-order").setAttribute("aria-label", SAVE_TABLE_ORDER)
    // Save, in the editor's form, closes the editor after this.
    element("save-table-order").onclick = {
        scoreboard.saveTableOrder(draft, replacing)
        onChange()
    }
    val deleteConfirmation = dialog("delete-table-order-confirmation")
    element("keep-table-order").setAttribute("aria-label", KEEP_TABLE_ORDER)
    element("confirm-delete-table-order").setAttribute("aria-label", DELETE_TABLE_ORDER)
    element("delete-table-order").onclick = {
        // The title names the dialog, so the name is kept apart by its element, which adds no characters.
        element("delete-table-order-title").apply {
            textContent = "Delete "
            appendElement("span") {
                typedName()
                textContent = replacing?.label
            }
            append("?")
        }
        deleteConfirmation.showModal()
    }
    element("confirm-delete-table-order").onclick = {
        replacing?.let(scoreboard::deleteTableOrder)
        editor.close()
        onChange()
    }
}

// The scoreboard's own ruleset names, English like its other words; a custom ruleset cannot take one.
private val BUILT_IN_LABELS = setOf(Ruleset.POINTS_ONLY.label, Ruleset.NORDIC_3_2.label)

/** When [result] was kept, in the browser's own date and time format. */
private fun keptAt(result: Result): String = Date(result.kept.toEpochMilliseconds().toDouble()).asDynamic()
    .toLocaleString(undefined, json("dateStyle" to "short", "timeStyle" to "short")) as String

/** Each result, newest first, in Results of index.html. Touch and hold, or the Delete key on a focused result, calls [onAsk]. */
private fun drawResults(results: List<Result>, onAsk: (Result) -> Unit) {
    element("no-results").hidden = results.isNotEmpty()
    element("delete-all-results").hidden = results.isEmpty()
    val navigator = window.navigator.asDynamic()
    element("share-results").hidden = results.isEmpty() || (navigator.share == undefined && navigator.clipboard == undefined)
    // The results changed, so what was copied is no longer what Results shows.
    element("results-copied").textContent = ""
    val list = element("result-list")
    list.clear()
    results.forEach { result ->
        val keptAt = keptAt(result)
        val item = list.appendElement("li") {
            setAttribute("tabindex", "0")
            setAttribute("aria-keyshortcuts", "Delete")
            appendElement("div") {
                className = "note"
                append("$keptAt  ")
                appendElement("span") {
                    textContent = result.ruleset
                    if (result.ruleset !in BUILT_IN_LABELS) typedName()
                }
                result.fenced?.let { append(" · $it") }
            }
            // Red first, whatever the side arrangement.
            Fencer.entries.forEach { fencer ->
                appendElement("div") {
                    className = fencer.id
                    appendElement("span") {
                        textContent = result.nameText(fencer)
                        if (fencer in result.names) typedName()
                    }
                    appendElement("span") { textContent = result.scoreText(fencer) }
                }
            }
            result.doublesText()?.let { appendElement("div") { textContent = it } }
            result.warningsText()?.let { appendElement("div") { textContent = it } }
        } as HTMLElement
        onTapAndHold(item, onTap = {}, onHold = { onAsk(result) })
        item.onkeydown = { if (it.key == "Delete") onAsk(result) }
    }
}

/** Hands [text] to the browser's share sheet or, where it has none, copies it and then calls [onCopied]. */
private fun shareOrCopy(text: String, onCopied: () -> Unit) {
    val navigator = window.navigator.asDynamic()
    // The promise rejects when the referee closes the share sheet without sharing, or the browser refuses the copy: nothing to do then.
    if (navigator.share != undefined) {
        navigator.share(json("text" to text)).catch { }
    } else {
        navigator.clipboard.writeText(text).then { onCopied() }.catch { }
    }
}

/**
 * Wires Share, which hands the chosen custom ruleset to the browser's share sheet or, where it has none, copies it and
 * says so, and Add shared ruleset, which opens over the settings and passes the pasted text to [handle] on Add.
 */
private fun showSharedRulesets(scoreboard: Scoreboard, handle: (RefereeAction) -> Unit) {
    val copied = element("ruleset-copied")
    element("share-ruleset").onclick = {
        shareOrCopy(scoreboard.bout.nextSettings.ruleset.sharedText()) { copied.textContent = SHARED_RULESET_COPIED }
    }
    element("settings-dialog").addEventListener("close", { copied.textContent = "" })
    val sharedRuleset = dialog("shared-ruleset-dialog")
    val field = element("shared-ruleset-text") as HTMLTextAreaElement
    fun drawReading() {
        val reading = scoreboard.bout.readSharedRuleset(field.value)
        element("shared-ruleset-line").textContent = if (field.value.isBlank()) ADD_SHARED_RULESET.prompt else reading.line
        (element("confirm-shared-ruleset") as HTMLButtonElement).disabled = reading !is SharedRulesetReading.Adds
    }
    field.oninput = { drawReading() }
    element("add-shared-ruleset").onclick = {
        field.value = ""
        drawReading()
        sharedRuleset.showModal()
    }
    // Add, in the dialog's form, closes the dialog after this.
    element("confirm-shared-ruleset").onclick = { handle(RefereeAction.AddSharedRuleset(field.value)) }
}

/** The ruleset editor showing [draft], an edit of [replacing] or a new ruleset. */
private fun drawRulesetEditor(bout: BoutState, draft: Ruleset, replacing: Ruleset?) {
    val hits = draft.hits
    (element("enter-points") as HTMLInputElement).checked = hits.isEmpty()
    (element("enter-hits") as HTMLInputElement).checked = hits.isNotEmpty()
    (0 until MOST_HITS).forEach { index ->
        val row = element("hit-$index")
        val hit = hits.getOrNull(index)
        row.hidden = hit == null
        if (hit != null) {
            val (value, lower, raise, remove) = (0..3).map { row.children.item(it) as HTMLElement }
            value.textContent = "Hit $hit"
            lower.setAttribute("aria-label", hitStepName(hit, up = false))
            raise.setAttribute("aria-label", hitStepName(hit, up = true))
            remove.setAttribute("aria-label", removeHitName(hit))
            remove.hidden = hits.size < 2
        }
    }
    element("add-hit").hidden = hits.isEmpty() || hits.size >= MOST_HITS
    element("ways").hidden = hits.isEmpty()
    (element("higher-minus-lower") as HTMLInputElement).checked = draft.way == Way.HIGHER_MINUS_LOWER
    (element("each-hit-counts") as HTMLInputElement).checked = draft.way == Way.EACH_HIT_COUNTS
    (element("hit-points") as HTMLInputElement).checked = draft.way == Way.HIT_POINTS
    (element("lower-loses") as HTMLInputElement).checked = draft.way == Way.LOWER_LOSES
    element("lower-loses-name").textContent = LOWER_LOSES_NAME
    element("double-points-label").textContent = draft.doublePointsName
    element("double-points-down").setAttribute("aria-label", draft.doublePointsStepName(more = false))
    element("double-points-up").setAttribute("aria-label", draft.doublePointsStepName(more = true))
    element("double-points-value").textContent = draft.doublePointsText
    element("ruleset-double-limit-name").textContent = DOUBLE_LIMIT_NAME
    drawSetting("ruleset-double-limit", draft.doubleLimitOn, draft.doubleLimitText)
    drawSteps("ruleset-double-limit", DOUBLE_LIMIT_STEP_NAME, ONE_STEP_TEXT)
    element("ruleset-doubles-note").textContent = DOUBLES_COUNT_NOTE
    element("ruleset-exchange-limit").hidden = hits.isEmpty()
    element("ruleset-exchange-limit-name").textContent = EXCHANGE_LIMIT_NAME
    drawSetting("ruleset-exchange-limit", draft.exchangeLimitOn, draft.exchangeLimitText)
    drawSteps("ruleset-exchange-limit", EXCHANGE_LIMIT_STEP_NAME, ONE_STEP_TEXT)
    // Both switches read "Bout ends after", so a screen reader names each with its value.
    element("ruleset-double-limit-switch").setAttribute("aria-label", draft.doubleLimitDescription)
    element("ruleset-exchange-limit-switch").setAttribute("aria-label", draft.exchangeLimitDescription)
    (element("ruleset-exchange-limit-down") as HTMLButtonElement).disabled = draft.exchangeLimit == EXCHANGE_LIMITS.first
    (element("ruleset-exchange-limit-up") as HTMLButtonElement).disabled = draft.exchangeLimit == EXCHANGE_LIMITS.last
    element("ruleset-warning-cost-name").textContent = WARNING_COST_NAME
    drawSetting("ruleset-warning-cost", draft.warningCostOn)
    // Hidden while off, as a setting's steps are. The costs are kept while off.
    element("ruleset-warning-cost-steps").hidden = !draft.warningCostOn
    WARNING_COST_NAMES.forEachIndexed { warning, name ->
        val row = element("warning-cost-$warning")
        val (lower, value, raise) = (0..2).map { row.children.item(it) as HTMLElement }
        (row.previousElementSibling as HTMLElement).textContent = name
        row.setAttribute("aria-label", draft.warningCostDescription(warning))
        value.textContent = draft.warningCostText(warning)
        lower.textContent = "−$ONE_STEP_TEXT"
        lower.setAttribute("aria-label", stepControlName(WARNING_COST_STEP_NAMES[warning], ONE_STEP_TEXT, up = false))
        raise.textContent = "+$ONE_STEP_TEXT"
        raise.setAttribute("aria-label", stepControlName(WARNING_COST_STEP_NAMES[warning], ONE_STEP_TEXT, up = true))
        (lower as HTMLButtonElement).disabled = draft.warningCosts[warning] == DOUBLE_POINTS.first
        (raise as HTMLButtonElement).disabled = draft.warningCosts[warning] == DOUBLE_POINTS.last
    }
    element("ruleset-warning-limit-name").textContent = WARNING_LIMIT_NAME
    drawSetting("ruleset-warning-limit", draft.warningLimitOn, draft.warningLimitText)
    drawSteps("ruleset-warning-limit", WARNING_LIMIT_STEP_NAME, ONE_STEP_TEXT)
    element("ruleset-warning-limit-switch").setAttribute("aria-label", draft.warningLimitDescription)
    (element("ruleset-warning-limit-down") as HTMLButtonElement).disabled = draft.warningLimit == WARNING_LIMITS.first
    (element("ruleset-warning-limit-up") as HTMLButtonElement).disabled = draft.warningLimit == WARNING_LIMITS.last
    // Hidden while off, as the steps are. The choice is kept while off.
    element("ruleset-warning-limit-choice").hidden = !draft.warningLimitOn
    // Each choice is named through its group, so with its own text alone.
    element("warning-limit-choice-label").textContent = WARNING_LIMIT_CHOICE_NAME
    element("warning-limit-loses-name").textContent = warningLimitChoiceText(disqualifies = false)
    element("warning-limit-disqualified-name").textContent = warningLimitChoiceText(disqualifies = true)
    (element("warning-limit-loses") as HTMLInputElement).checked = !draft.warningLimitDisqualifies
    (element("warning-limit-disqualified") as HTMLInputElement).checked = draft.warningLimitDisqualifies
    element("ruleset-warning-limit-across-bouts-name").textContent = WARNING_LIMIT_ACROSS_BOUTS_NAME
    drawSetting("ruleset-warning-limit-across-bouts", draft.warningLimitAcrossBoutsOn, draft.warningLimitAcrossBoutsText)
    drawSteps("ruleset-warning-limit-across-bouts", WARNING_LIMIT_ACROSS_BOUTS_STEP_NAME, ONE_STEP_TEXT)
    element("ruleset-warning-limit-across-bouts-switch").setAttribute("aria-label", draft.warningLimitAcrossBoutsDescription)
    (element("ruleset-warning-limit-across-bouts-down") as HTMLButtonElement).disabled = draft.warningLimitAcrossBouts == WARNING_LIMITS.first
    (element("ruleset-warning-limit-across-bouts-up") as HTMLButtonElement).disabled = draft.warningLimitAcrossBouts == WARNING_LIMITS.last
    element("ruleset-warnings-note").textContent = WARNINGS_COUNT_NOTE
    drawSetting("ruleset-bout-length", draft.timerOn, draft.boutLength.reading())
    drawSteps("ruleset-bout-length", BOUT_LENGTH_STEP_NAME, BOUT_LENGTH_STEP_TEXT)
    // Shown whatever the bout length's switch, as the ruleset keeps the time either way.
    element("ruleset-last-exchange-name").textContent = LAST_EXCHANGE_NAME
    element("ruleset-last-exchange-down").setAttribute("aria-label", LAST_EXCHANGE_LATER_NAME)
    element("ruleset-last-exchange-up").setAttribute("aria-label", LAST_EXCHANGE_EARLIER_NAME)
    element("ruleset-last-exchange").setAttribute("aria-label", draft.lastExchangeDescription)
    element("ruleset-last-exchange-value").textContent = draft.lastExchangeText
    (element("ruleset-last-exchange-down") as HTMLButtonElement).disabled = draft.lastExchange == LAST_EXCHANGE_TIMES.first()
    (element("ruleset-last-exchange-up") as HTMLButtonElement).disabled = draft.lastExchange == LAST_EXCHANGE_TIMES.last()
    drawPointCap("ruleset-point-cap", draft.hitPoints, draft.pointCapOn, draft.pointCap)
    drawSetting("ruleset-below-zero", draft.belowZero)
    element("ruleset-below-zero-row").hidden = draft.hitPoints
    // Only scores that go below 0 can reach a losing score.
    element("ruleset-losing-score").hidden = !draft.belowZero
    element("ruleset-losing-score-name").textContent = LOSING_SCORE_NAME
    drawSetting("ruleset-losing-score", draft.losingScoreOn, draft.losingScoreText)
    drawSteps("ruleset-losing-score", LOSING_SCORE_STEP_NAME, "1")
    element("ruleset-losing-score-switch").setAttribute("aria-label", draft.losingScoreDescription)
    (element("ruleset-losing-score-down") as HTMLButtonElement).disabled = draft.losingScore == LOSING_SCORES.first
    (element("ruleset-losing-score-up") as HTMLButtonElement).disabled = draft.losingScore == LOSING_SCORES.last
    val problem = bout.rulesetNameProblem(draft.label, replacing)
    element("ruleset-problem").apply {
        hidden = problem == null
        textContent = problem.orEmpty()
    }
    (element("save-ruleset") as HTMLButtonElement).disabled = problem != null
    element("delete-ruleset").apply {
        hidden = replacing == null
        setAttribute("aria-label", replacing?.deleteDescription().orEmpty())
    }
}

/**
 * The bout timer of [bout] on [page], which as the bout of a scoreboard the page judges or follows, or in the spectator
 * window ([remote]), starts, pauses and corrects nothing.
 */
private fun drawTimer(bout: BoutState, page: Document = document, remote: Boolean = page != document) {
    fun element(id: String) = element(id, page)
    val timer = element("timer")
    element("bout-timer").hidden = !bout.settings.timerOn
    // Before the name check below: +5 from a paused 2:59.5, which reads 3:00, to the bout length leaves the name as it was.
    for ((id, add) in listOf("timer-down" to false, "timer-up" to true)) {
        val step = element(id).unsafeCast<HTMLButtonElement>()
        step.hidden = remote || !bout.timerCorrectionOffered
        step.disabled = !bout.timerCanBeCorrected(add)
    }
    // In the point log, which opens only on the page's own bout.
    if (!remote) (element("start-timer") as HTMLButtonElement).disabled = !bout.startTimerAvailable
    val reading = bout.reading(bout.timeRemaining)
    val canBeStarted = !remote && bout.timerCanBeStarted
    val name = bout.timerName + (if (bout.inLastExchange) ", last exchange" else "") +
        when {
            remote -> ""
            bout.timerRunning -> ", pause"
            canBeStarted -> ", start"
            else -> ""
        }
    // The accessible name says everything the bout timer shows. A running bout timer is drawn every frame,
    // and only a changed name touches the page.
    if (timer.getAttribute("aria-label") == name) return
    timer.setAttribute("aria-label", name)
    // aria-disabled, not disabled, so the bout timer stays focusable and its reading can still be read.
    timer.setAttribute("aria-disabled", (remote || !bout.timerRunning && !canBeStarted).toString())
    timer.classList.toggle("running", bout.timerRunning)
    val lastExchange = element("last-exchange")
    // Written only when "Last exchange" shows or goes, so a screen reader says it once, as the Android app's live region
    // does, also when a step's announcement of the reading came in between. The spectator window announces nothing.
    if (page == document && lastExchange.hidden == bout.inLastExchange) element("announcement").textContent = if (bout.inLastExchange) lastExchange.textContent else ""
    lastExchange.hidden = !bout.inLastExchange
    timer.lastElementChild!!.textContent = reading
}

/** Every entry still standing, oldest first. */
private fun drawPointLog(bout: BoutState) {
    element("point-log-title").textContent = bout.pointLogTitle
    // Where the browser has no share sheet, Share copies the text instead; with neither, there is no way to share.
    val navigator = window.navigator.asDynamic()
    element("share-point-log").hidden = bout.log.isEmpty() || (navigator.share == undefined && navigator.clipboard == undefined)
    // Drawn again after the entries change, so the line never stands under entries the copied text did not have.
    element("point-log-copied").textContent = ""
    val points = element("points")
    points.clear()
    bout.log.forEachIndexed { place, point ->
        bout.extraTimeAbove(place)?.let { line -> points.appendElement("li") { textContent = line } }
        // Two short texts rather than one line, which would wrap on a narrow phone.
        points.appendElement("li") {
            appendElement("span") {
                className = point.fencer?.id ?: ""
                textContent = bout.entryText(point)
            }
            appendElement("span") { textContent = point.scoreText() }
        }
    }
}
