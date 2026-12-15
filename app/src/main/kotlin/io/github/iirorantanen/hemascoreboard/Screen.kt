package io.github.iirorantanen.hemascoreboard

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.provider.DocumentsContract
import android.text.format.DateFormat
import android.view.KeyEvent
import android.view.WindowInsetsController
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.iirorantanen.hemascoreboard.bout.ADD_FENCER
import io.github.iirorantanen.hemascoreboard.bout.ADD_HIT_VALUE
import io.github.iirorantanen.hemascoreboard.bout.ADD_SHARED_POOL
import io.github.iirorantanen.hemascoreboard.bout.ADD_SHARED_RULESET
import io.github.iirorantanen.hemascoreboard.bout.ADD_SHARED_RULESET_NAME
import io.github.iirorantanen.hemascoreboard.bout.AboutText
import io.github.iirorantanen.hemascoreboard.bout.AddSharedText
import io.github.iirorantanen.hemascoreboard.bout.BELOW_ZERO_NAME
import io.github.iirorantanen.hemascoreboard.bout.BOUTS_NOT_COUNTED
import io.github.iirorantanen.hemascoreboard.bout.BOUT_LENGTH_NAME
import io.github.iirorantanen.hemascoreboard.bout.BOUT_LENGTH_STEP_NAME
import io.github.iirorantanen.hemascoreboard.bout.BOUT_LENGTH_STEP_TEXT
import io.github.iirorantanen.hemascoreboard.bout.BoutState
import io.github.iirorantanen.hemascoreboard.bout.CAMERA_PICTURE_NAME
import io.github.iirorantanen.hemascoreboard.bout.CANCEL_RULESET
import io.github.iirorantanen.hemascoreboard.bout.CANCEL_TABLE_ORDER
import io.github.iirorantanen.hemascoreboard.bout.CLICKER_LINE
import io.github.iirorantanen.hemascoreboard.bout.CLOSE_POOL_NAME
import io.github.iirorantanen.hemascoreboard.bout.CLOSE_RESULTS_NAME
import io.github.iirorantanen.hemascoreboard.bout.CONFIRM_THE_EXCHANGE
import io.github.iirorantanen.hemascoreboard.bout.COUNT_UP_NAME
import io.github.iirorantanen.hemascoreboard.bout.COUNT_UP_NOTE
import io.github.iirorantanen.hemascoreboard.bout.DELETE_ALL_RESULTS
import io.github.iirorantanen.hemascoreboard.bout.DELETE_ALL_RESULTS_NAME
import io.github.iirorantanen.hemascoreboard.bout.DELETE_RULESET
import io.github.iirorantanen.hemascoreboard.bout.DELETE_SCORE_NAME
import io.github.iirorantanen.hemascoreboard.bout.DELETE_TABLE_ORDER
import io.github.iirorantanen.hemascoreboard.bout.DIFFERENT_RELEASE_TEXT
import io.github.iirorantanen.hemascoreboard.bout.DOUBLES_COUNT_NOTE
import io.github.iirorantanen.hemascoreboard.bout.DOUBLE_LIMIT_NAME
import io.github.iirorantanen.hemascoreboard.bout.DOUBLE_LIMIT_STEP_NAME
import io.github.iirorantanen.hemascoreboard.bout.DOUBLE_POINTS
import io.github.iirorantanen.hemascoreboard.bout.EACH_HIT_COUNTS_NAME
import io.github.iirorantanen.hemascoreboard.bout.EDIT_NAMES
import io.github.iirorantanen.hemascoreboard.bout.EDIT_NAMES_NAME
import io.github.iirorantanen.hemascoreboard.bout.EDIT_RULESET
import io.github.iirorantanen.hemascoreboard.bout.EDIT_TABLE_ORDER
import io.github.iirorantanen.hemascoreboard.bout.END_INJURY_BREAK_LABEL
import io.github.iirorantanen.hemascoreboard.bout.END_INJURY_BREAK_NAME
import io.github.iirorantanen.hemascoreboard.bout.EXCHANGE_LIMITS
import io.github.iirorantanen.hemascoreboard.bout.EXCHANGE_LIMIT_NAME
import io.github.iirorantanen.hemascoreboard.bout.EXCHANGE_LIMIT_STEP_NAME
import io.github.iirorantanen.hemascoreboard.bout.EXPORT_REPORT
import io.github.iirorantanen.hemascoreboard.bout.EXPORT_REPORT_NAME
import io.github.iirorantanen.hemascoreboard.bout.FEWEST_IN_POOL
import io.github.iirorantanen.hemascoreboard.bout.FILMING_MARK
import io.github.iirorantanen.hemascoreboard.bout.FILM_A_BOUT
import io.github.iirorantanen.hemascoreboard.bout.FILM_A_BOUT_LINE
import io.github.iirorantanen.hemascoreboard.bout.FILM_A_BOUT_NAME
import io.github.iirorantanen.hemascoreboard.bout.FOLLOW_A_BOUT
import io.github.iirorantanen.hemascoreboard.bout.FOLLOW_A_BOUT_NAME
import io.github.iirorantanen.hemascoreboard.bout.FORMAT_CHOICES
import io.github.iirorantanen.hemascoreboard.bout.FORMAT_LABEL
import io.github.iirorantanen.hemascoreboard.bout.Fencer
import io.github.iirorantanen.hemascoreboard.bout.GOING_ON_LABEL
import io.github.iirorantanen.hemascoreboard.bout.HANDED_OVER_NOTE
import io.github.iirorantanen.hemascoreboard.bout.HAND_BACK
import io.github.iirorantanen.hemascoreboard.bout.HAND_OVER
import io.github.iirorantanen.hemascoreboard.bout.HIGHER_MINUS_LOWER_NAME
import io.github.iirorantanen.hemascoreboard.bout.HIT_POINTS_NAME
import io.github.iirorantanen.hemascoreboard.bout.HIT_POINTS_STEP_NAME
import io.github.iirorantanen.hemascoreboard.bout.HIT_POINTS_WAY_NAME
import io.github.iirorantanen.hemascoreboard.bout.INJURY_BREAK_TITLE
import io.github.iirorantanen.hemascoreboard.bout.JOIN_AGAIN
import io.github.iirorantanen.hemascoreboard.bout.JUDGES_FULL_LINE
import io.github.iirorantanen.hemascoreboard.bout.JUDGE_A_BOUT
import io.github.iirorantanen.hemascoreboard.bout.JUDGE_A_BOUT_NAME
import io.github.iirorantanen.hemascoreboard.bout.JudgeList
import io.github.iirorantanen.hemascoreboard.bout.KEEP_NAMES
import io.github.iirorantanen.hemascoreboard.bout.KEEP_RULESET
import io.github.iirorantanen.hemascoreboard.bout.KEEP_TABLE_ORDER
import io.github.iirorantanen.hemascoreboard.bout.LAST_EXCHANGE_EARLIER_NAME
import io.github.iirorantanen.hemascoreboard.bout.LAST_EXCHANGE_LATER_NAME
import io.github.iirorantanen.hemascoreboard.bout.LAST_EXCHANGE_NAME
import io.github.iirorantanen.hemascoreboard.bout.LAST_EXCHANGE_TIMES
import io.github.iirorantanen.hemascoreboard.bout.LEAVE_NAME
import io.github.iirorantanen.hemascoreboard.bout.LONGEST_MY_NAME
import io.github.iirorantanen.hemascoreboard.bout.LONGEST_NAME
import io.github.iirorantanen.hemascoreboard.bout.LOSING_SCORES
import io.github.iirorantanen.hemascoreboard.bout.LOSING_SCORE_NAME
import io.github.iirorantanen.hemascoreboard.bout.LOSING_SCORE_STEP_NAME
import io.github.iirorantanen.hemascoreboard.bout.LOWER_LOSES_NAME
import io.github.iirorantanen.hemascoreboard.bout.MOST_HITS
import io.github.iirorantanen.hemascoreboard.bout.MOST_IN_POOL
import io.github.iirorantanen.hemascoreboard.bout.MOST_POOLS
import io.github.iirorantanen.hemascoreboard.bout.MY_NAME
import io.github.iirorantanen.hemascoreboard.bout.NEW_BOUT_NAME
import io.github.iirorantanen.hemascoreboard.bout.NEW_BOUT_QUESTION
import io.github.iirorantanen.hemascoreboard.bout.NEW_BOUT_TEXT
import io.github.iirorantanen.hemascoreboard.bout.NEW_RULESET
import io.github.iirorantanen.hemascoreboard.bout.NEW_TABLE_ORDER
import io.github.iirorantanen.hemascoreboard.bout.NEXT_BOUT_TEXT
import io.github.iirorantanen.hemascoreboard.bout.NO_RESULTS
import io.github.iirorantanen.hemascoreboard.bout.ONE_STEP_TEXT
import io.github.iirorantanen.hemascoreboard.bout.OPEN_POOL_NAME
import io.github.iirorantanen.hemascoreboard.bout.OPEN_SETTINGS_NAME
import io.github.iirorantanen.hemascoreboard.bout.PAUSE_TIMER_NAME
import io.github.iirorantanen.hemascoreboard.bout.PAUSE_TIMER_NOTE
import io.github.iirorantanen.hemascoreboard.bout.PLACINGS_HEADING
import io.github.iirorantanen.hemascoreboard.bout.POINT_CAP_NAME
import io.github.iirorantanen.hemascoreboard.bout.POINT_CAP_STEP_NAME
import io.github.iirorantanen.hemascoreboard.bout.POINT_CAP_STEP_TEXT
import io.github.iirorantanen.hemascoreboard.bout.POOL_TABLE_HEADING
import io.github.iirorantanen.hemascoreboard.bout.Pool
import io.github.iirorantanen.hemascoreboard.bout.PoolRow
import io.github.iirorantanen.hemascoreboard.bout.Question
import io.github.iirorantanen.hemascoreboard.bout.QuestionText
import io.github.iirorantanen.hemascoreboard.bout.RECORD_SCORE_TEXT
import io.github.iirorantanen.hemascoreboard.bout.RESULT_KEPT_NOTE
import io.github.iirorantanen.hemascoreboard.bout.RULESET_NAME_FIELD
import io.github.iirorantanen.hemascoreboard.bout.RULESET_NOTE
import io.github.iirorantanen.hemascoreboard.bout.RefereeAction
import io.github.iirorantanen.hemascoreboard.bout.Result
import io.github.iirorantanen.hemascoreboard.bout.Ruleset
import io.github.iirorantanen.hemascoreboard.bout.SAVE_NAMES
import io.github.iirorantanen.hemascoreboard.bout.SAVE_RULESET
import io.github.iirorantanen.hemascoreboard.bout.SAVE_TABLE_ORDER
import io.github.iirorantanen.hemascoreboard.bout.SEND_THE_CALL
import io.github.iirorantanen.hemascoreboard.bout.SENT
import io.github.iirorantanen.hemascoreboard.bout.SHARE_POINT_LOG_NAME
import io.github.iirorantanen.hemascoreboard.bout.SHOW_POINT_LOG_NAME
import io.github.iirorantanen.hemascoreboard.bout.SHOW_RESULTS_NAME
import io.github.iirorantanen.hemascoreboard.bout.SIMPLE_MODE_NAME
import io.github.iirorantanen.hemascoreboard.bout.SIMPLE_MODE_NOTE
import io.github.iirorantanen.hemascoreboard.bout.START_ELIMINATION
import io.github.iirorantanen.hemascoreboard.bout.START_ELIMINATION_NAME
import io.github.iirorantanen.hemascoreboard.bout.START_FILMING
import io.github.iirorantanen.hemascoreboard.bout.START_FILMING_NAME
import io.github.iirorantanen.hemascoreboard.bout.START_INJURY_BREAK_NAME
import io.github.iirorantanen.hemascoreboard.bout.STOP_FILMING
import io.github.iirorantanen.hemascoreboard.bout.STOP_FILMING_NAME
import io.github.iirorantanen.hemascoreboard.bout.STRIP_DISCONNECTED_TEXT
import io.github.iirorantanen.hemascoreboard.bout.SWAP_NAME
import io.github.iirorantanen.hemascoreboard.bout.SWAP_STRIP_NAME
import io.github.iirorantanen.hemascoreboard.bout.Settings
import io.github.iirorantanen.hemascoreboard.bout.SharedPoolReading
import io.github.iirorantanen.hemascoreboard.bout.SharedRulesetReading
import io.github.iirorantanen.hemascoreboard.bout.Signal
import io.github.iirorantanen.hemascoreboard.bout.TABLE_ORDER_NAME
import io.github.iirorantanen.hemascoreboard.bout.TABLE_ORDER_NAME_FIELD
import io.github.iirorantanen.hemascoreboard.bout.TABLE_POINTS
import io.github.iirorantanen.hemascoreboard.bout.TAKE_BACK
import io.github.iirorantanen.hemascoreboard.bout.TEST_BUILD_TEXT
import io.github.iirorantanen.hemascoreboard.bout.THEN_BY_NAME
import io.github.iirorantanen.hemascoreboard.bout.TIMER_DOWN_NAME
import io.github.iirorantanen.hemascoreboard.bout.TIMER_UP_NAME
import io.github.iirorantanen.hemascoreboard.bout.TableKey
import io.github.iirorantanen.hemascoreboard.bout.TableOrder
import io.github.iirorantanen.hemascoreboard.bout.TableOutcome
import io.github.iirorantanen.hemascoreboard.bout.Theme
import io.github.iirorantanen.hemascoreboard.bout.Tournament
import io.github.iirorantanen.hemascoreboard.bout.UNDO_NAME
import io.github.iirorantanen.hemascoreboard.bout.WARNINGS_COUNT_NOTE
import io.github.iirorantanen.hemascoreboard.bout.WARNING_COST_NAME
import io.github.iirorantanen.hemascoreboard.bout.WARNING_COST_NAMES
import io.github.iirorantanen.hemascoreboard.bout.WARNING_COST_STEP_NAMES
import io.github.iirorantanen.hemascoreboard.bout.WARNING_LIMITS
import io.github.iirorantanen.hemascoreboard.bout.WARNING_LIMIT_ACROSS_BOUTS_NAME
import io.github.iirorantanen.hemascoreboard.bout.WARNING_LIMIT_ACROSS_BOUTS_STEP_NAME
import io.github.iirorantanen.hemascoreboard.bout.WARNING_LIMIT_CHOICE_NAME
import io.github.iirorantanen.hemascoreboard.bout.WARNING_LIMIT_NAME
import io.github.iirorantanen.hemascoreboard.bout.WARNING_LIMIT_STEP_NAME
import io.github.iirorantanen.hemascoreboard.bout.WITHDRAW_FENCER
import io.github.iirorantanen.hemascoreboard.bout.WITHDRAW_FENCER_NAME
import io.github.iirorantanen.hemascoreboard.bout.WITHDRAW_NO_ONE
import io.github.iirorantanen.hemascoreboard.bout.Way
import io.github.iirorantanen.hemascoreboard.bout.WithdrawEntry
import io.github.iirorantanen.hemascoreboard.bout.addHit
import io.github.iirorantanen.hemascoreboard.bout.addSharedPoolName
import io.github.iirorantanen.hemascoreboard.bout.asking
import io.github.iirorantanen.hemascoreboard.bout.canAdd
import io.github.iirorantanen.hemascoreboard.bout.countTexts
import io.github.iirorantanen.hemascoreboard.bout.deductName
import io.github.iirorantanen.hemascoreboard.bout.deductText
import io.github.iirorantanen.hemascoreboard.bout.deductedName
import io.github.iirorantanen.hemascoreboard.bout.deleteDescription
import io.github.iirorantanen.hemascoreboard.bout.deleteResultsText
import io.github.iirorantanen.hemascoreboard.bout.deleteScoreText
import io.github.iirorantanen.hemascoreboard.bout.differenceText
import io.github.iirorantanen.hemascoreboard.bout.doubleLimitDescription
import io.github.iirorantanen.hemascoreboard.bout.doubleLimitText
import io.github.iirorantanen.hemascoreboard.bout.doublePointsName
import io.github.iirorantanen.hemascoreboard.bout.doublePointsStepName
import io.github.iirorantanen.hemascoreboard.bout.doublePointsText
import io.github.iirorantanen.hemascoreboard.bout.doublesSaid
import io.github.iirorantanen.hemascoreboard.bout.doublesText
import io.github.iirorantanen.hemascoreboard.bout.editDescription
import io.github.iirorantanen.hemascoreboard.bout.endPoolName
import io.github.iirorantanen.hemascoreboard.bout.endPoolText
import io.github.iirorantanen.hemascoreboard.bout.enteringHits
import io.github.iirorantanen.hemascoreboard.bout.enteringPoints
import io.github.iirorantanen.hemascoreboard.bout.entryText
import io.github.iirorantanen.hemascoreboard.bout.exchangeCountText
import io.github.iirorantanen.hemascoreboard.bout.exchangeLimitDescription
import io.github.iirorantanen.hemascoreboard.bout.exchangeLimitText
import io.github.iirorantanen.hemascoreboard.bout.fencerNameFieldName
import io.github.iirorantanen.hemascoreboard.bout.formatText
import io.github.iirorantanen.hemascoreboard.bout.handBackName
import io.github.iirorantanen.hemascoreboard.bout.handOverName
import io.github.iirorantanen.hemascoreboard.bout.hitStepName
import io.github.iirorantanen.hemascoreboard.bout.hitsText
import io.github.iirorantanen.hemascoreboard.bout.injuryBreakCanBeStarted
import io.github.iirorantanen.hemascoreboard.bout.isolatedName
import io.github.iirorantanen.hemascoreboard.bout.joinAgainName
import io.github.iirorantanen.hemascoreboard.bout.joinScoreboardName
import io.github.iirorantanen.hemascoreboard.bout.joinedText
import io.github.iirorantanen.hemascoreboard.bout.label
import io.github.iirorantanen.hemascoreboard.bout.lastExchangeDescription
import io.github.iirorantanen.hemascoreboard.bout.lastExchangeText
import io.github.iirorantanen.hemascoreboard.bout.listedAs
import io.github.iirorantanen.hemascoreboard.bout.losingScoreDescription
import io.github.iirorantanen.hemascoreboard.bout.losingScoreText
import io.github.iirorantanen.hemascoreboard.bout.nameFieldName
import io.github.iirorantanen.hemascoreboard.bout.nameText
import io.github.iirorantanen.hemascoreboard.bout.newDescription
import io.github.iirorantanen.hemascoreboard.bout.notCountedDescription
import io.github.iirorantanen.hemascoreboard.bout.notCountedText
import io.github.iirorantanen.hemascoreboard.bout.noteText
import io.github.iirorantanen.hemascoreboard.bout.onScoreboardText
import io.github.iirorantanen.hemascoreboard.bout.pairText
import io.github.iirorantanen.hemascoreboard.bout.placingText
import io.github.iirorantanen.hemascoreboard.bout.pointLogTitle
import io.github.iirorantanen.hemascoreboard.bout.points
import io.github.iirorantanen.hemascoreboard.bout.poolNamesProblem
import io.github.iirorantanen.hemascoreboard.bout.readSharedRuleset
import io.github.iirorantanen.hemascoreboard.bout.reading
import io.github.iirorantanen.hemascoreboard.bout.recordScoreName
import io.github.iirorantanen.hemascoreboard.bout.recordedText
import io.github.iirorantanen.hemascoreboard.bout.removeFencerName
import io.github.iirorantanen.hemascoreboard.bout.removeHitName
import io.github.iirorantanen.hemascoreboard.bout.renameProblem
import io.github.iirorantanen.hemascoreboard.bout.reportFileName
import io.github.iirorantanen.hemascoreboard.bout.reportText
import io.github.iirorantanen.hemascoreboard.bout.rowName
import io.github.iirorantanen.hemascoreboard.bout.scoreText
import io.github.iirorantanen.hemascoreboard.bout.scoreboardText
import io.github.iirorantanen.hemascoreboard.bout.seededText
import io.github.iirorantanen.hemascoreboard.bout.shareDescription
import io.github.iirorantanen.hemascoreboard.bout.shareText
import io.github.iirorantanen.hemascoreboard.bout.sharedText
import io.github.iirorantanen.hemascoreboard.bout.shownAs
import io.github.iirorantanen.hemascoreboard.bout.showsTablePoints
import io.github.iirorantanen.hemascoreboard.bout.startPoolName
import io.github.iirorantanen.hemascoreboard.bout.startPoolText
import io.github.iirorantanen.hemascoreboard.bout.stepControlName
import io.github.iirorantanen.hemascoreboard.bout.stepHit
import io.github.iirorantanen.hemascoreboard.bout.stepName
import io.github.iirorantanen.hemascoreboard.bout.stepped
import io.github.iirorantanen.hemascoreboard.bout.steppedPoints
import io.github.iirorantanen.hemascoreboard.bout.steppedWarningCost
import io.github.iirorantanen.hemascoreboard.bout.strip
import io.github.iirorantanen.hemascoreboard.bout.tablePointsSaid
import io.github.iirorantanen.hemascoreboard.bout.tablePointsText
import io.github.iirorantanen.hemascoreboard.bout.takeBackName
import io.github.iirorantanen.hemascoreboard.bout.thenByDescription
import io.github.iirorantanen.hemascoreboard.bout.timerName
import io.github.iirorantanen.hemascoreboard.bout.volumeButtonsScore
import io.github.iirorantanen.hemascoreboard.bout.waitText
import io.github.iirorantanen.hemascoreboard.bout.warningCostDescription
import io.github.iirorantanen.hemascoreboard.bout.warningCostText
import io.github.iirorantanen.hemascoreboard.bout.warningLimitAcrossBoutsDescription
import io.github.iirorantanen.hemascoreboard.bout.warningLimitAcrossBoutsText
import io.github.iirorantanen.hemascoreboard.bout.warningLimitChoiceDescription
import io.github.iirorantanen.hemascoreboard.bout.warningLimitChoiceText
import io.github.iirorantanen.hemascoreboard.bout.warningLimitDescription
import io.github.iirorantanen.hemascoreboard.bout.warningLimitText
import io.github.iirorantanen.hemascoreboard.bout.warningsText
import io.github.iirorantanen.hemascoreboard.bout.way
import io.github.iirorantanen.hemascoreboard.bout.withBelowZero
import io.github.iirorantanen.hemascoreboard.bout.withThenBy
import io.github.iirorantanen.hemascoreboard.bout.withWay
import io.github.iirorantanen.hemascoreboard.bout.withdrawList
import java.time.LocalDate
import kotlin.math.floor
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The colours of a theme. [surface] is behind the dialogs, Confirm, Double and an unlit zone, [dim] the controls and notes,
 * [disabled] an unavailable control and a paused bout timer, [flash] every flash but a point's. With [filled], each half
 * is filled with its fencer's colour, where otherwise the fencer's colour is drawn on the [background].
 */
private data class Palette(
    val red: Color,
    val blue: Color,
    val background: Color,
    val surface: Color,
    val text: Color,
    val dim: Color,
    val disabled: Color,
    val divider: Color,
    val lastExchange: Color,
    val flash: Color,
    val filled: Boolean = false,
) {
    fun colour(fencer: Fencer) = if (fencer == Fencer.RED) red else blue
    fun half(fencer: Fencer) = if (filled) colour(fencer) else background

    /** The fencer's score and name on their half. */
    fun onHalf(fencer: Fencer) = if (filled) Color.Black else colour(fencer)

    /** A lit zone and a point's flash: white on a filled half, where the fencer's colour would not show. */
    fun lit(fencer: Fencer) = if (filled) Color.White else colour(fencer)
    val onLit get() = if (filled) Color.Black else background
}

/** The edge of a zone, Confirm, Double and a Warning control, in the grey that outlines a dialog's controls. Drawn inside, so it changes no size. None on a filled half. */
private fun Modifier.outline(palette: Palette) = if (palette.filled) this else border(1.dp, palette.disabled)

// The contrast each theme meets is worked out in the pull request of #76: score digits at least 7:1 on their half.
// Standard's Red is lightened from pure red so it reaches 7:1 on black.
private val standard = Palette(
    red = Color(0xFFFF6060),
    blue = Color(0xFF4DA3FF),
    background = Color.Black,
    surface = Color(0xFF202020),
    text = Color.White,
    dim = Color.LightGray,
    disabled = Color.Gray,
    divider = Color.Gray,
    lastExchange = Color.Yellow,
    flash = Color.White,
)

private val Theme.palette get() = when (this) {
    Theme.STANDARD -> standard
    Theme.LIGHT -> Palette(
        red = Color(0xFFB00000),
        blue = Color(0xFF0D47A1),
        background = Color.White,
        surface = Color(0xFFE8E8E8),
        text = Color.Black,
        dim = Color(0xFF404040),
        disabled = Color(0xFF666666),
        divider = Color(0xFF666666),
        lastExchange = Color(0xFF8A5700),
        flash = Color.Black,
    )
    Theme.FENCER_COLOURS -> standard.copy(divider = Color.Black, filled = true)
}

/** The palette of the theme shown. Dialogs take it from the screen that opens them. */
private val LocalPalette = staticCompositionLocalOf { standard }
private val palette: Palette @Composable get() = LocalPalette.current

/** Covers what is drawn with [colour] while it is not null. Drawing only, so a tap during a flash counts as without one. */
private fun Modifier.flash(colour: Color?) = drawWithContent {
    drawContent()
    if (colour != null) drawRect(colour)
}

/** True on a judge's device while it follows a scoreboard: a half, the bout timer, Double and Warning take no tap. */
private val LocalJudging = staticCompositionLocalOf { false }

/** True on a spectator's device while it follows a scoreboard, beside [LocalJudging]: no zone shows either. */
private val LocalSpectating = staticCompositionLocalOf { false }

/**
 * Draws the bout and the [flash] showing, and turns taps into referee actions. Holds no scoring rules. While this device
 * judges a scoreboard, it draws that scoreboard's bout instead, with no flash and no settings, where only the zones and
 * Confirm, which make the judge's call, and Swap take a tap. While it follows one as a spectator, nothing takes a tap but
 * Join again and Leave once disconnected, and Back leaves.
 */
@Composable
fun Screen(bout: BoutState, flash: Signal?, announcement: String, onAction: (RefereeAction) -> Unit, results: KeptResults, pool: PoolControl, judges: JudgeLink, injuryBreak: InjuryBreak) {
    // shortcut: the settings offer no theme until Deluxe can be bought (#144), so a saved one is ignored; read bout.settings.theme with #77.
    val theme = Theme.STANDARD
    val view = LocalView.current
    SideEffect {
        // From Android 15 the display runs under the transparent status bar: its icons turn dark on Light's white. The navigation
        // bar keeps its light icons: Android draws its own dark scrim behind them, seen on the emulator at API 36.
        if (Build.VERSION.SDK_INT >= 35) {
            val light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
            view.windowInsetsController?.setSystemBarsAppearance(if (theme == Theme.LIGHT) light else 0, light)
        }
    }
    val judging = judges.judging
    // A spectator's display has no Leave while connected, nor has Film a bout: Back leaves.
    BackHandler(enabled = judging?.spectating == true, onBack = judges::leave)
    CompositionLocalProvider(LocalPalette provides theme.palette, LocalJudging provides (judging != null), LocalSpectating provides (judging?.spectating == true)) {
        if (judging == null) {
            ThemedScreen(bout, flash, announcement, onAction, results, pool, judges, injuryBreak)
        } else if (judging.filming) {
            FilmABout(judging, judges)
        } else {
            // A placeholder of 0–0 under Nordic 3–2 until the scoreboard's bout, with its own ruleset, arrives within a second of joining.
            val judged = judging.shown ?: BoutState(Settings(ruleset = Ruleset.NORDIC_3_2, timerOn = false))
            // The judge's zones and Confirm make the judge's call; the rest of the bout is the referee's. A spectator makes none.
            val onJudgeAction = { action: RefereeAction ->
                when {
                    judging.spectating -> Unit
                    action == RefereeAction.SwapSides -> judges.swap()
                    action is RefereeAction.EnterHit -> judges.enterHit(action.fencer, action.hit)
                    action == RefereeAction.ConfirmExchange -> judges.sendCall()
                }
            }
            ThemedScreen(judged, null, "", onJudgeAction, results, pool, judges, injuryBreak)
        }
    }
}

@Composable
private fun ThemedScreen(bout: BoutState, flash: Signal?, announcement: String, onAction: (RefereeAction) -> Unit, results: KeptResults, pool: PoolControl, judges: JudgeLink, injuryBreak: InjuryBreak) {
    val palette = palette
    var showLog by rememberSaveable { mutableStateOf(false) }
    var showNewBoutConfirmation by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var settingsText by rememberSaveable { mutableStateOf<AboutText?>(null) }
    var showResults by rememberSaveable { mutableStateOf(false) }
    var showPool by rememberSaveable { mutableStateOf(false) }
    // Here, not in the pool, so the names entered for a pool not yet started stay when the pool closes.
    var poolNames by rememberSaveable(stateSaver = enteredNamesSaver) { mutableStateOf(List(FEWEST_IN_POOL) { "" }) }
    var poolCount by rememberSaveable { mutableStateOf(1) }
    // The count going on to the elimination, 8 at first, here for the same reason.
    var goingOn by rememberSaveable { mutableStateOf(8) }
    // The elimination's format, single at first, here for the same reason.
    var doubleElimination by rememberSaveable { mutableStateOf(FORMAT_CHOICES.first()) }
    var rulesetEditing by rememberSaveable(stateSaver = rulesetEditingSaver) { mutableStateOf<RulesetEditing?>(null) }
    var addingSharedRuleset by rememberSaveable { mutableStateOf(false) }
    // While its list of scoreboards is open: Judge a bout, Follow a bout or Film a bout.
    var findingAs by rememberSaveable { mutableStateOf<Joining?>(null) }
    // The question of Next bout or of Record score in the control bar, while it is open.
    var askingNext by rememberSaveable(stateSaver = questionSaver) { mutableStateOf<Question?>(null) }
    // Next bout and Record score in the control bar are dimmed while the elimination bout on the scoreboard needs a winner.
    val winnerKnown = pool.needsWinnerText == null
    val judging = judges.judging
    val (left, right) = if (bout.sidesSwapped) Fencer.BLUE to Fencer.RED else Fencer.RED to Fencer.BLUE
    Column(Modifier.fillMaxSize().background(palette.background).flash(palette.flash.takeIf { flash != null && flash.fencer == null })) {
        // The controls already sit inside the bottom inset, so the halves must not pad for it again.
        // A screen reader meets the bout in display order, whatever the order of composition: the row of Double, the score
        // areas, Confirm, then each half's zones, left before right (traversalIndex).
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)).semantics { isTraversalGroup = true }) {
            // Each score area's width in pixels. Both scores fit the narrower, so they stay level: the row gives one half a
            // pixel more where its width is odd, and in portrait that pixel can decide the score's size (#117).
            val scoreWidths = remember { mutableStateMapOf<Fencer, Int>() }
            // While a judge waits for the referee no bout shows, nor on a spectator's device before the bout arrives, and the halves' space stays empty.
            if (judging?.code == null && !(judging?.spectating == true && judging.bout == null)) {
                Row(Modifier.fillMaxSize()) {
                    Half(left, WindowInsetsSides.Start, bout, flash, scoreWidths, onAction)
                    Box(Modifier.width(2.dp).fillMaxHeight().background(palette.divider))
                    Half(right, WindowInsetsSides.End, bout, flash, scoreWidths, onAction)
                }
            }
            // Between the halves, on the line between the scores and the zones, so it covers no zone. A judge's shows also
            // with no hit entered, so a judge who saw nothing can say so.
            val judgeCalls = judging != null && !judging.spectating && judging.bout != null && !judging.disconnected && bout.judgesCall && bout.hitsCanBeEntered
            if (bout.hits.isNotEmpty() || judgeCalls) {
                ConfirmExchange(bout.hits, judging?.sent == true, onAction, Modifier.align(Alignment.Center).semantics { traversalIndex = 2f })
            }
            // Double on the divider at the top, above Confirm; Swap sides does not move it. A warning control at the top corner of
            // each half on the outer side, which Swap sides moves with its half. Each score and name keeps clear of them (Half).
            // Double takes its width first, so at the largest font sizes in portrait the warning controls' text shrinks rather than cover it.
            Row(
                Modifier.fillMaxWidth().align(Alignment.TopCenter).semantics {
                    isTraversalGroup = true
                    traversalIndex = 0f
                },
                horizontalArrangement = Arrangement.Center,
            ) {
                val warningsOn = bout.settings.warningsOn
                if (warningsOn) Box(Modifier.weight(1f)) { WarningControl(left, bout.warnings(left), WindowInsetsSides.Start, onAction, Modifier.align(Alignment.TopStart)) }
                if (bout.settings.doublesOn) DoubleControl(bout.doubles, bout.doubleCanBeRecorded, onAction, Modifier)
                if (warningsOn) Box(Modifier.weight(1f)) { WarningControl(right, bout.warnings(right), WindowInsetsSides.End, onAction, Modifier.align(Alignment.TopEnd)) }
            }
            // The announcement after a change to the bout, which a screen reader says as it changes. It draws nothing and
            // takes no room, and a screen reader reaches it last in the bout.
            Box(
                Modifier.size(1.dp).semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = announcement
                    traversalIndex = 4f
                },
            )
        }
        // Below the halves so a thumb reaches it one-handed, above the controls so it clears the home-swipe edge.
        if (bout.settings.timerOn) Timer(bout, onAction) else bout.exchangeCountText?.let { ExchangeCount(it, Modifier.padding(8.dp)) }
        // One line, so a long one is cut rather than taking height from the halves.
        if (judging == null) {
            pool.onDeckText?.let {
                BasicText(
                    text = it,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                    style = dialogText.copy(textAlign = TextAlign.Center),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (judging == null && (judges.judges.places.isNotEmpty() || judges.judges.waiting.isNotEmpty()) && bout.judgesCall) JudgesLine(bout, judges.judges, onAction)
        // A spectator's display shows the line only while it does not follow the scoreboard.
        if (judging != null && (!judging.spectating || judging.disconnected)) JoinedLine(judging, judges)
        // Small controls in their own bar. The top padding is a dead strip, so a tap slightly high
        // on a control, or slightly low on the timer, lands on nothing. Controls that do not fit
        // one row at their full size wrap onto a second row of the control bar, and the halves give up its height.
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // A judge's device holds Swap alone, which swaps only its own display, and a spectator's nothing.
            if (judging == null) {
                Control("Undo", UNDO_NAME, outlined = false) { onAction(RefereeAction.Undo) }
                Control("Log", SHOW_POINT_LOG_NAME, outlined = false) { showLog = true }
            }
            if (judging?.spectating != true) Control("Swap", SWAP_NAME, outlined = false) { onAction(RefereeAction.SwapSides) }
            if (judging == null) {
                Control(NEW_BOUT_TEXT, NEW_BOUT_NAME, outlined = false) { showNewBoutConfirmation = true }
                pool.nextBoutName?.let { Control(NEXT_BOUT_TEXT, it, enabled = winnerKnown, outlined = false) { askingNext = Question.NextBout } }
                pool.recordScoreName?.let { Control(RECORD_SCORE_TEXT, it, enabled = winnerKnown, outlined = false) { askingNext = Question.RecordScore } }
                // A glyph, not the word, so five controls fit in one row: measured on 2026-11-30 at 320dp up to
                // font scale 1.0 and at 411dp up to 1.5, portrait.
                Control("⚙", OPEN_SETTINGS_NAME, outlined = false, modifier = Modifier.semantics { contentDescription = "Settings" }) { showSettings = true }
            }
        }
    }
    if (judging != null) return
    val volumeButtonsScore = bout.volumeButtonsScore
    if (showLog) {
        PointLog(bout, volumeButtonsScore, onAction, onInjuryBreak = {
            showLog = false
            injuryBreak.onStart()
        }) { showLog = false }
    }
    injuryBreak.left?.let { InjuryBreakDialog(it, volumeButtonsScore, injuryBreak.onEnd) }
    if (showSettings) {
        // The licences, the privacy text, the manual, Results, the pool, the ruleset editor and Add shared ruleset open in place of the settings, and closing them returns to the settings.
        val text = settingsText
        val editing = rulesetEditing
        val joining = findingAs
        when {
            text != null -> SettingsTextDialog(text, volumeButtonsScore) { settingsText = null }
            showResults -> ResultsDialog(results, volumeButtonsScore) { showResults = false }
            // A bout opened from the pool shows on the scoreboard.
            showPool -> PoolDialog(bout, pool, poolNames, { poolNames = it }, poolCount, { poolCount = it }, goingOn, { goingOn = it }, doubleElimination, { doubleElimination = it }, volumeButtonsScore, onOpened = {
                showPool = false
                showSettings = false
            }) { showPool = false }
            editing != null -> RulesetEditor(bout, editing, volumeButtonsScore, { rulesetEditing = it }, onAction) { rulesetEditing = null }
            addingSharedRuleset -> AddShared(
                ADD_SHARED_RULESET,
                read = { bout.readSharedRuleset(it).let { reading -> reading.line to (reading is SharedRulesetReading.Adds) } },
                volumeButtonsScore,
                onAdd = { onAction(RefereeAction.AddSharedRuleset(it)) },
            ) { addingSharedRuleset = false }
            // Joining shows the scoreboard joined, in place of this device's bout.
            joining != null -> FindScoreboard(judges, joining, bout.nextSettings.myName, volumeButtonsScore, onJoined = {
                findingAs = null
                showSettings = false
            }) { findingAs = null }
            else -> SettingsDialog(bout, pool.settingsFixed, pool.settingsNote, pool.namesFixed, volumeButtonsScore, onAction, { settingsText = it }, { showResults = true }, { showPool = true }, { rulesetEditing = it }, { addingSharedRuleset = true }, judges, { findingAs = it }) {
                showSettings = false
            }
        }
    }
    if (showNewBoutConfirmation) {
        ConfirmNewBout(
            bout.begun,
            volumeButtonsScore,
            onConfirm = {
                showNewBoutConfirmation = false
                onAction(RefereeAction.NewBout)
            },
            onDismiss = { showNewBoutConfirmation = false },
        )
    }
    askingNext?.let { AskQuestion(it, pool, volumeButtonsScore) { askingNext = null } }
    // After Record or Next bout stored a bout the warning limit disqualified a fencer in, over the pool where Record was.
    // Cancel, a tap outside and back leave the fencer in.
    val withdrawing = pool.withdrawalAsked?.let(Question::Withdraw)
    val withdrawingText = withdrawing?.let(pool.questionText)
    if (withdrawing != null && withdrawingText != null) {
        Question(withdrawingText, volumeButtonsScore, onConfirm = { pool.onConfirm(withdrawing) }, onDismiss = { pool.onAnswerWithdrawal(false) })
    }
}

/**
 * The line of the scoreboard joined: which one a judge's device judges, or why the device does not follow it, then with
 * Join again, and Leave unless [leave] is false.
 */
@Composable
private fun JoinedLine(judging: Judging, judges: JudgeLink, leave: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = joinedText(judging.number, judging.away, judging.code, judging.refereeName),
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            style = dialogText,
        )
        if (judging.disconnected) Control(JOIN_AGAIN, joinAgainName(judging.number), onClick = judges::joinAgain)
        if (leave) Control("Leave", LEAVE_NAME, onClick = judges::leave)
    }
}

/**
 * Film a bout (ADR 0038), in place of this device's bout: the rear camera's picture with the strip of the scoreboard
 * followed, as the video has it, and below it Start filming, which reads Stop filming while a video runs, and Swap, which
 * flips the strip's sides on this phone only. "● REC" shows at the top edge while a video runs. A link that drops leaves
 * the video running: the strip says so, and Join again shows, with Leave while no video runs. Back, and the app leaving
 * the foreground, end the video and keep it. A tap on the picture does nothing.
 */
@Composable
private fun FilmABout(judging: Judging, judges: JudgeLink) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val activity = LocalActivity.current
    val view = LocalView.current
    // shortcut: the video lives with this screen, so whatever recreates the activity mid-video, as a change of the dark theme
    // or the font size, ends it, kept; hold it in the view model once that is seen to cost a video.
    val film = remember { Film(context.applicationContext) }
    SideEffect {
        film.strip = judging.shown?.strip(judging.flipped)
        film.line = STRIP_DISCONNECTED_TEXT.takeIf { judging.disconnected }
    }
    DisposableEffect(owner) {
        val leavesForeground = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) film.stop() }
        owner.lifecycle.addObserver(leavesForeground)
        onDispose {
            owner.lifecycle.removeObserver(leavesForeground)
            film.close()
        }
    }
    // A video keeps the orientation it began in, so the screen does not turn while it runs.
    DisposableEffect(film.filming) {
        if (film.filming) activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
        onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = {
                    // The whole picture, as the video has it, rather than one cut to fill the display: the strip's ends stay in view.
                    PreviewView(it).apply {
                        scaleType = PreviewView.ScaleType.FIT_CENTER
                        // The view is attached while it composes, so it has a display.
                        film.show(owner, this, view.display.rotation)
                    }
                },
                modifier = Modifier.fillMaxSize().semantics { contentDescription = CAMERA_PICTURE_NAME },
            )
            if (film.filming) {
                BasicText(
                    text = FILMING_MARK,
                    modifier = Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(8.dp).semantics { contentDescription = "Filming" },
                    style = TextStyle(color = Color.Red, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                )
            }
        }
        if (judging.disconnected) JoinedLine(judging, judges, leave = !film.filming)
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 12.dp).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (film.filming) {
                Control(STOP_FILMING, STOP_FILMING_NAME, outlined = false, onClick = film::stop)
            } else {
                Control(START_FILMING, START_FILMING_NAME, outlined = false) { film.start(view.display.rotation) }
            }
            Control("Swap", SWAP_STRIP_NAME, outlined = false, onClick = judges::swap)
        }
    }
}

/**
 * A dialog of the scoreboard. It is a window of its own and gets the key events while it is open, so the activity
 * sees no volume button: while [volumeButtonsScore] the dialog keeps them from changing the volume, and they change nothing in the bout.
 */
@Composable
private fun ScoreboardDialog(volumeButtonsScore: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        // shortcut: reaches Android's dialog as the callback of its window, which Compose does not promise. Its key
        // listener sees a key before anything in the window does, whatever has the focus. If the callback is ever
        // something else, the volume buttons change the volume while a dialog is open; upgrade when Compose gives the dialog its keys.
        val dialog = (LocalView.current.parent as? DialogWindowProvider)?.window?.callback as? android.app.Dialog
        SideEffect {
            dialog?.setOnKeyListener { _, keyCode, _ ->
                volumeButtonsScore && (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
            }
        }
        content()
    }
}

private val dialogTitle @Composable get() = TextStyle(color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
private val dialogText @Composable get() = TextStyle(color = palette.text, fontSize = 18.sp, fontFeatureSettings = "tnum")
private val dialogNote @Composable get() = dialogText.copy(color = palette.dim)

/**
 * The Simple mode switch, the fencers' names, then three groups: Bout, with the ruleset, the bout length, the point cap, the doubles switch, the warnings switch, Results
 * and Pool; Device, with the flash, sound, volume buttons, Clicker and pause switches; About. In simple mode, only the switch, the bout
 * length, the point cap and About. Closes on a tap outside or back. While [settingsFixed], as for an open pool, the
 * controls the bout rules then ignore are unavailable: simple mode, those of the ruleset, the bout length, the point cap and
 * doubles, and the names while [namesFixed], as for a pool or elimination bout on the scoreboard. [settingsNote] shows under Bout.
 */
@Composable
private fun SettingsDialog(
    bout: BoutState,
    settingsFixed: Boolean,
    settingsNote: String?,
    namesFixed: Boolean,
    volumeButtonsScore: Boolean,
    onAction: (RefereeAction) -> Unit,
    onShowText: (AboutText) -> Unit,
    onShowResults: () -> Unit,
    onShowPool: () -> Unit,
    onEditRuleset: (RulesetEditing) -> Unit,
    onAddSharedRuleset: () -> Unit,
    judges: JudgeLink,
    onFindScoreboard: (Joining) -> Unit,
    onDismiss: () -> Unit,
) {
    val settings = bout.nextSettings
    val context = LocalContext.current
    val names = bout.names
    val onChange = { changed: Settings -> onAction(RefereeAction.ChangeSettings(changed)) }
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        // Scrolls in landscape on a phone, where the release number, Licences, Privacy and Manual fall below the display.
        Column(Modifier.fillMaxWidth().background(palette.surface).verticalScroll(rememberScrollState()).padding(16.dp)) {
            BasicText(text = "Settings", style = dialogTitle)
            val open = !settingsFixed
            // Simple mode hides every setting but the bout length, the point cap and About.
            val full = !settings.simpleModeOn
            Setting(name = SIMPLE_MODE_NAME, on = !full, enabled = open, onSwitch = { onChange(settings.copy(simpleModeOn = it)) })
            BasicText(text = SIMPLE_MODE_NOTE, style = dialogNote)
            if (full) {
                BasicText(text = "Fencers", modifier = Modifier.padding(top = 12.dp), style = dialogText)
                Fencer.entries.forEach { fencer -> NameField(fencer, names[fencer].orEmpty(), enabled = !namesFixed, onAction) }
            }
            Heading("Bout")
            settingsNote?.let { BasicText(text = it, style = dialogNote) }
            if (full) {
                BasicText(text = "Ruleset", modifier = Modifier.padding(top = 12.dp), style = dialogText)
                // The bout rules set the bout length and the point cap to the defaults of a different ruleset.
                FlowRow(Modifier.fillMaxWidth().selectableGroup()) {
                    bout.rulesets.forEach { ruleset ->
                        Choice(ruleset.label, selected = ruleset == settings.ruleset, enabled = open) { onChange(settings.copy(ruleset = ruleset)) }
                    }
                }
                BasicText(text = RULESET_NOTE, style = dialogNote)
                // The editor and Add shared ruleset open in place of the settings, as Licences does.
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (settings.ruleset in bout.customRulesets) {
                        Control("Share", settings.ruleset.shareDescription()) {
                            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, settings.ruleset.sharedText())
                            context.startActivity(Intent.createChooser(send, null))
                        }
                        Control("Edit", "Edit the ruleset ${settings.ruleset.label}", enabled = open) { onEditRuleset(RulesetEditing(settings.ruleset, settings.ruleset)) }
                    }
                    Control(NEW_RULESET, "Create a ruleset from ${settings.ruleset.label}", enabled = open) {
                        onEditRuleset(RulesetEditing(settings.ruleset.copy(label = ""), replacing = null))
                    }
                    Control(ADD_SHARED_RULESET.title, ADD_SHARED_RULESET_NAME, onClick = onAddSharedRuleset)
                }
            }
            Setting(
                name = BOUT_LENGTH_NAME,
                on = settings.timerOn,
                enabled = open,
                onSwitch = { onChange(settings.copy(timerOn = it)) },
                value = settings.boutLength.reading(),
                step = BOUT_LENGTH_STEP_TEXT,
                stepName = BOUT_LENGTH_STEP_NAME,
                onStep = { onChange(settings.stepped(boutLengthSteps = it)) },
            )
            if (full) {
                // Not fixed by a pool, as the warnings switch is not.
                Setting(name = COUNT_UP_NAME, on = settings.countUpOn, onSwitch = { onChange(settings.copy(countUpOn = it)) })
                BasicText(text = COUNT_UP_NOTE, style = dialogNote)
            }
            // In simple mode the bout is under Points only, whatever the referee's own ruleset.
            if (settings.inEffect.ruleset.hitPoints) {
                HitPoints(settings.pointCap, enabled = open) { onChange(settings.stepped(pointCapSteps = it)) }
            } else {
                Setting(
                    name = POINT_CAP_NAME,
                    on = settings.pointCapOn,
                    enabled = open,
                    onSwitch = { onChange(settings.copy(pointCapOn = it)) },
                    value = settings.pointCap.toString(),
                    step = POINT_CAP_STEP_TEXT,
                    stepName = POINT_CAP_STEP_NAME,
                    onStep = { onChange(settings.stepped(pointCapSteps = it)) },
                )
            }
            if (full) {
                Setting(name = "Doubles", on = settings.doublesOn, enabled = open, onSwitch = { onChange(settings.copy(doublesOn = it)) })
                Setting(name = "Warnings", on = settings.warningsOn, onSwitch = { onChange(settings.copy(warningsOn = it)) })
                // Not fixed by a pool, as the warnings switch is not.
                BasicText(text = MY_NAME, modifier = Modifier.padding(top = 12.dp), style = dialogText)
                NameBox(settings.myName, LONGEST_MY_NAME, MY_NAME, enabled = true, Modifier.fillMaxWidth().padding(top = 4.dp)) { onChange(settings.copy(myName = it)) }
                BasicText(text = "Shown to your judges, and sent to the scoreboard you judge.", style = dialogNote)
                if (bout.judgesCanConnect) Judges(bout, judges)
                Spectators(bout, judges)
                // Each opens in place of the settings, as Licences does.
                Control(Joining.JUDGE.title, JUDGE_A_BOUT_NAME, onClick = { onFindScoreboard(Joining.JUDGE) })
                Control(Joining.FOLLOW.title, FOLLOW_A_BOUT_NAME, onClick = { onFindScoreboard(Joining.FOLLOW) })
                // Only on a device with a rear camera.
                if (LocalContext.current.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA)) {
                    Control(Joining.FILM.title, FILM_A_BOUT_NAME, onClick = { onFindScoreboard(Joining.FILM) })
                    BasicText(text = FILM_A_BOUT_LINE, style = dialogNote)
                }
                // Each opens in place of the settings, as Licences does.
                Control("Results", SHOW_RESULTS_NAME, onClick = onShowResults)
                Control("Pool", OPEN_POOL_NAME, onClick = onShowPool)
                Heading("Device")
                Setting(name = "Flash", on = settings.flashOn, onSwitch = { onChange(settings.copy(flashOn = it)) })
                Setting(name = "Sound", on = settings.soundOn, onSwitch = { onChange(settings.copy(soundOn = it)) })
                Setting(name = "Volume buttons", on = settings.volumeButtonsOn, onSwitch = { onChange(settings.copy(volumeButtonsOn = it)) })
                BasicText(text = "The volume buttons score under a ruleset without hits.", style = dialogNote)
                Setting(name = "Clicker", on = settings.clickerOn, onSwitch = { onChange(settings.copy(clickerOn = it)) })
                BasicText(text = CLICKER_LINE, style = dialogNote)
                Setting(name = PAUSE_TIMER_NAME, on = settings.pauseOn, onSwitch = { onChange(settings.copy(pauseOn = it)) })
                BasicText(text = PAUSE_TIMER_NOTE, style = dialogNote)
            }
            Heading("About")
            // The release number, the version name in app/build.gradle.kts. A test build names its commit instead.
            BasicText(
                text =
                if (BuildConfig.DEBUG) {
                    listOfNotNull(TEST_BUILD_TEXT, BuildConfig.COMMIT).joinToString(" ")
                } else {
                    "Release " + context.packageManager.getPackageInfo(context.packageName, 0).versionName
                },
                modifier = Modifier.padding(top = 4.dp),
                style = dialogNote,
            )
            // Wraps at a large font size, as the ruleset controls do.
            FlowRow {
                AboutText.entries.forEach { text -> Control(text.title, text.showName) { onShowText(text) } }
            }
        }
    }
}

/**
 * Asks for [permissions] and for Bluetooth to be switched on, then calls [onReady]. Returns what starts the asking.
 * A refusal, or a phone with no Bluetooth, calls [onProblem] with the line to show instead: [refused], or [noBluetooth].
 */
@Composable
private fun rememberBluetooth(
    permissions: Array<String>,
    noBluetooth: String,
    onProblem: (String) -> Unit,
    refused: String = "The Bluetooth permission is needed",
    onReady: () -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val adapter = remember { context.getSystemService(BluetoothManager::class.java)?.adapter }
    val switchOn = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (adapter?.isEnabled == true) onReady() else onProblem("Bluetooth is off")
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        when {
            !granted.values.all { it } -> onProblem(refused)
            adapter?.isEnabled == true -> onReady()
            else -> switchOn.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        }
    }
    return { if (adapter == null) onProblem(noBluetooth) else ask.launch(permissions) }
}

/**
 * The Judges switch, the scoreboard's number while it is on, the judges holding a place by name and number, each with
 * Remove, the judges asking to join by name and code, each with Accept and Refuse, and why it could not be switched on.
 */
@Composable
private fun Judges(bout: BoutState, judges: JudgeLink) {
    var problem by remember { mutableStateOf<String?>(null) }
    // Before Android 12 the Bluetooth permissions are granted at install, and advertising asks for none.
    val permissions = if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.BLUETOOTH_CONNECT) else emptyArray()
    val start = rememberBluetooth(permissions, CANNOT_HOST, { problem = it }) {
        problem = null
        judges.host(bout)
    }
    val number = judges.number
    Setting(name = "Judges", on = judges.judgesOn, onSwitch = { if (it) start() else judges.stopHosting() })
    if (judges.judgesOn && number != null) {
        BasicText(text = scoreboardText(number), style = dialogText)
        if (judges.judges.places.isEmpty()) BasicText(text = "No judge yet", modifier = Modifier.padding(top = 4.dp), style = dialogNote)
        // Remove asks nothing: it changes nothing in the bout, and a removed judge can ask to join again.
        judges.judges.places.forEach { (judge, place) ->
            val listed = place.listedAs(judge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                // Weighted, so a long name wraps rather than push Remove off the row.
                BasicText(text = if (place.device == null) "$listed gone" else listed, modifier = Modifier.weight(1f), style = dialogNote)
                Control("Remove", "Remove $listed") { judges.remove(judge) }
            }
        }
        // Refuse asks nothing either: the judge can ask again.
        judges.judges.waiting.forEach { judge ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = judge.asking, modifier = Modifier.weight(1f), style = dialogNote)
                val who = judge.name?.let { "$it, code ${judge.code}" } ?: "the judge of code ${judge.code}"
                Control("Accept", "Accept $who") { judges.accept(judge) }
                Control("Refuse", "Refuse $who") { judges.refuse(judge) }
            }
        }
    }
    (problem ?: CANNOT_HOST.takeIf { judges.cannotHost })?.let { BasicText(text = it, style = dialogNote) }
}

/** The Spectators switch, the scoreboard's number while it is on, the count of spectators connected, and why it could not be switched on. */
@Composable
private fun Spectators(bout: BoutState, judges: JudgeLink) {
    var problem by remember { mutableStateOf<String?>(null) }
    // The permissions of Judges: advertising and connecting.
    val permissions = if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.BLUETOOTH_CONNECT) else emptyArray()
    val start = rememberBluetooth(permissions, CANNOT_HOST_SPECTATORS, { problem = it }) {
        problem = null
        judges.hostSpectators(bout)
    }
    val number = judges.number
    Setting(name = "Spectators", on = judges.spectatorsOn, onSwitch = { if (it) start() else judges.stopSpectators() })
    if (judges.spectatorsOn && number != null) {
        BasicText(text = scoreboardText(number), style = dialogText)
        val count = judges.spectators.size
        BasicText(
            text = when (count) {
                0 -> "No spectators"
                1 -> "1 spectator"
                else -> "$count spectators"
            },
            modifier = Modifier.padding(top = 4.dp),
            style = dialogNote,
        )
    }
    (problem ?: CANNOT_HOST_SPECTATORS.takeIf { judges.cannotHost })?.let { BasicText(text = it, style = dialogNote) }
}

/** What a device joins a scoreboard as, by the [title] of its list of scoreboards: a judge's, a spectator's, or the phone that films the bout, which joins as a spectator's does. */
private enum class Joining(val title: String, val verb: String) { JUDGE(JUDGE_A_BOUT, "Judge"), FOLLOW(FOLLOW_A_BOUT, "Follow"), FILM(FILM_A_BOUT, "Film") }

/** The permissions Film a bout asks for after those of Follow a bout, each as its refusal names it: storage only on Android 8 and 9, where the Movies folder needs it. */
private val filmingPermissions = listOfNotNull(
    Manifest.permission.CAMERA to "camera",
    Manifest.permission.RECORD_AUDIO to "microphone",
    (Manifest.permission.WRITE_EXTERNAL_STORAGE to "storage").takeIf { Build.VERSION.SDK_INT < 29 },
)

/**
 * Judge a bout, in place of the settings: the scoreboards with Judges on nearby, each by its number. One that is full or
 * speaks another link version shows why, and cannot be joined. A tap on another joins it, sending [myName], and [onJoined] follows.
 * Joining as a spectator, Follow a bout instead: the scoreboards with Spectators on, never full, and a tap follows one as a spectator.
 * Film a bout is Follow a bout that first asks for the [filmingPermissions] too, and a refusal shows its line in place of the list.
 */
@Composable
private fun FindScoreboard(judges: JudgeLink, joining: Joining, myName: String, volumeButtonsScore: Boolean, onJoined: () -> Unit, onDismiss: () -> Unit) {
    val following = joining != Joining.JUDGE
    var problem by remember { mutableStateOf<String?>(null) }
    var ready by remember { mutableStateOf(false) }
    val askToFilm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        problem = filmingPermissions.firstOrNull { granted[it.first] != true }?.let { "Filming needs the ${it.second} permission" }
        ready = problem == null
    }
    val onBluetooth = { if (joining == Joining.FILM) askToFilm.launch(filmingPermissions.map { it.first }.toTypedArray()) else ready = true }
    // Before Android 12 a Bluetooth LE scan needs the location permission, and finds nothing with Location off.
    val beforeS = Build.VERSION.SDK_INT < 31
    val start = if (beforeS) {
        rememberBluetooth(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), "This phone has no Bluetooth", { problem = it }, "Finding scoreboards needs the location permission", onBluetooth)
    } else {
        rememberBluetooth(arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT), "This phone has no Bluetooth", { problem = it }, onReady = onBluetooth)
    }
    val locationOn = if (beforeS) rememberLocationOn() else true
    LaunchedEffect(Unit) { start() }
    // A scan started with Location off finds nothing even once it is on, so each switch on starts a new one.
    LaunchedEffect(ready, locationOn) {
        if (ready && locationOn) {
            judges.stopScan()
            judges.scan()
        }
    }
    DisposableEffect(Unit) { onDispose { judges.stopScan() } }
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).verticalScroll(rememberScrollState()).padding(16.dp)) {
            BasicText(text = joining.title, style = dialogTitle)
            problem?.let { BasicText(text = it, modifier = Modifier.padding(top = 12.dp), style = dialogNote) }
            // With Location off its line takes the place of the list.
            val noLocation = ready && !locationOn
            // None before the permissions are given: a refusal leaves no scoreboard of an earlier look to tap.
            val nearby = if (noLocation || !ready) emptyList() else judges.nearby.values.filter { if (following) it.spectators else it.judges }.sortedBy { it.number }
            if (noLocation) BasicText(text = "Switch on Location to find scoreboards", modifier = Modifier.padding(top = 12.dp), style = dialogNote)
            if (problem == null && !noLocation && nearby.isEmpty()) {
                BasicText(text = "Looking for scoreboards with ${if (following) "Spectators" else "Judges"} on", modifier = Modifier.padding(top = 12.dp), style = dialogNote)
            }
            nearby.forEach { scoreboard ->
                val why = when {
                    !scoreboard.sameRelease -> DIFFERENT_RELEASE_TEXT
                    scoreboard.full && !following -> JUDGES_FULL_LINE
                    else -> null
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Control(scoreboardText(scoreboard.number), joinScoreboardName(joining.verb, scoreboard.number), enabled = why == null) {
                        if (following) judges.spectate(scoreboard, filming = joining == Joining.FILM) else judges.join(scoreboard, myName)
                        onJoined()
                    }
                    why?.let { BasicText(text = it, style = dialogNote) }
                }
            }
        }
    }
}

/** Whether Location is switched on, followed while shown. */
@Composable
private fun rememberLocationOn(): Boolean {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(LocationManager::class.java) }
    var on by remember { mutableStateOf(LocationManagerCompat.isLocationEnabled(manager)) }
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                on = LocationManagerCompat.isLocationEnabled(manager)
            }
        }
        context.registerReceiver(receiver, IntentFilter(LocationManager.MODE_CHANGED_ACTION))
        onDispose { context.unregisterReceiver(receiver) }
    }
    return on
}

/** The field where the referee enters the fencer's name. Each change reaches the bout at once. Dimmed and unchangeable unless [enabled]. */
@Composable
private fun NameField(fencer: Fencer, name: String, enabled: Boolean, onAction: (RefereeAction) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(text = fencer.label, modifier = Modifier.width(64.dp), style = dialogText.copy(color = palette.colour(fencer)))
        NameBox(name, LONGEST_NAME, fencer.nameFieldName, enabled, Modifier.weight(1f)) { onAction(RefereeAction.NameFencer(fencer, it)) }
    }
}

/**
 * The box a name is typed in, of at most [longest] characters, read out as [description]. Each change goes to [onChange]
 * at once. Dimmed and unchangeable unless [enabled].
 */
@Composable
private fun NameBox(name: String, longest: Int, description: String, enabled: Boolean, modifier: Modifier, onChange: (String) -> Unit) {
    // The text as typed: the bout drops a space at the end, which the referee may be about to follow with a word.
    // A name changed elsewhere, as New bout clearing it, shows instead.
    var text by remember { mutableStateOf(name) }
    val shown = if (text.trim() == name) text else name
    BasicTextField(
        value = shown,
        onValueChange = {
            text = typedName(it, shown, longest)
            onChange(text)
        },
        enabled = enabled,
        modifier = modifier
            .background(palette.background)
            .border(1.dp, palette.disabled)
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .semantics { contentDescription = description },
        textStyle = if (enabled) dialogText else dialogText.copy(color = palette.disabled),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        singleLine = true,
        cursorBrush = SolidColor(palette.text),
    )
}

/** [typed] as a name box of at most [longest] characters keeps it in place of [shown]: a full name takes no further character; a longer paste into a shorter one is cut. */
private fun typedName(typed: String, shown: String, longest: Int = LONGEST_NAME) = if (typed.length <= longest || shown.length < longest) typed.take(longest) else shown

/** The asset of a text the settings open in place of themselves, which app/build.gradle.kts writes. */
private val AboutText.asset get() = when (this) {
    AboutText.LICENCES -> "licences.txt"
    AboutText.PRIVACY -> "privacy.txt"
    AboutText.MANUAL -> "manual.txt"
}

/** The licence texts, the privacy text or the manual. Only the text scrolls. */
@Composable
private fun SettingsTextDialog(settingsText: AboutText, volumeButtonsScore: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val text = remember(settingsText) { context.assets.open(settingsText.asset).bufferedReader().use { it.readText() } }
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp)) {
            BasicText(text = settingsText.title, style = dialogTitle)
            BasicText(
                text = text,
                modifier = Modifier.weight(1f, fill = false).padding(top = 12.dp).verticalScroll(rememberScrollState()),
                style = dialogText.copy(fontSize = 14.sp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Control("Close", settingsText.closeName, onClick = onDismiss)
            }
        }
    }
}

/** The results the Scoreboard keeps, newest first, and deleting one or all of them. */
class KeptResults(val results: List<Result>, val onDelete: (Result) -> Unit, val onDeleteAll: () -> Unit)

/**
 * Results, in place of the settings: each result with its date and time, its ruleset and where it was fenced, and the fencers, Red first, each by
 * their name in their colour, or by their colour, with their score. Touch and hold, or the accessibility action, asks
 * before deleting one. Only the results scroll.
 */
@Composable
private fun ResultsDialog(kept: KeptResults, volumeButtonsScore: Boolean, onDismiss: () -> Unit) {
    val results = kept.results
    // The place of the result asked about, so the question stays across a rotation; -1 asks about Delete all.
    var asking by rememberSaveable { mutableStateOf<Int?>(null) }
    // Outside the dialog, which the question replaces, so Results comes back where the referee scrolled to.
    val scroll = rememberScrollState()
    val context = LocalContext.current
    // The device's own date and time formats, the 24-hour setting included.
    val formats = remember(context) { DateFormat.getDateFormat(context) to DateFormat.getTimeFormat(context) }
    val asked = asking
    if (asked != null) {
        ConfirmDeleteResult(
            all = asked < 0,
            volumeButtonsScore,
            onConfirm = {
                if (asked < 0) kept.onDeleteAll() else results.getOrNull(asked)?.let(kept.onDelete)
                asking = null
            },
            onDismiss = { asking = null },
        )
        return
    }
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp)) {
            BasicText(text = "Results", style = dialogTitle)
            if (results.isEmpty()) BasicText(text = NO_RESULTS, modifier = Modifier.padding(top = 12.dp), style = dialogText)
            Column(Modifier.weight(1f, fill = false).verticalScroll(scroll)) {
                results.forEachIndexed { index, result ->
                    val date = java.util.Date(result.kept.toEpochMilliseconds())
                    val keptAt = "${formats.first.format(date)} ${formats.second.format(date)}"
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .pointerInput(index) { detectTapGestures(onLongPress = { asking = index }) }
                            .semantics(mergeDescendants = true) {
                                onLongClick("Delete this result") {
                                    asking = index
                                    true
                                }
                            },
                    ) {
                        // Left to right as the app's words are, so a date in a right-to-left locale still comes first, on the left.
                        BasicText(text = "$keptAt  ${isolatedName(result.ruleset)}" + result.fenced?.let { " · $it" }.orEmpty(), style = dialogNote.copy(textDirection = TextDirection.Ltr))
                        Fencer.entries.forEach { fencer ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                val style = dialogText.copy(color = palette.colour(fencer))
                                BasicText(text = result.nameText(fencer), modifier = Modifier.weight(1f).padding(end = 4.dp), style = style)
                                BasicText(text = result.scoreText(fencer), style = style)
                            }
                        }
                        result.doublesText()?.let { BasicText(text = it, style = dialogText) }
                        result.warningsText()?.let { BasicText(text = it, style = dialogText) }
                    }
                }
            }
            // Close stays at the end, with or without Delete all.
            Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                if (results.isNotEmpty()) Control(DELETE_ALL_RESULTS, DELETE_ALL_RESULTS_NAME) { asking = -1 }
                Spacer(Modifier.weight(1f))
                Control("Close", CLOSE_RESULTS_NAME, onClick = onDismiss)
            }
        }
    }
}

/** Asks before one result, or [all] of them, are deleted. A tap outside or back cancels. */
@Composable
private fun ConfirmDeleteResult(all: Boolean, volumeButtonsScore: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) =
    Question(deleteResultsText(all), volumeButtonsScore, onConfirm, onDismiss)

/**
 * The pools the Scoreboard holds, the tournament's or the pool alone, and the [tournament], or null; whether Record score
 * is offered; starting a pool or a tournament, opening a bout at a place in a pool's order, and deleting the recorded
 * score at a place in a pool's order; Next bout's screen reader name, or null while it does not show; Record score's in the control bar, or null while it does not show there; the line naming the bout on deck, or null; the words of a question of the pool,
 * or null once it no longer applies, and confirming it; renaming a pool's fencers;
 * the line saying the elimination bout on the scoreboard needs a winner, or null; opening a bout of the elimination;
 * whether the fencers' names are fixed, as for a pool or elimination bout on the scoreboard; and the fencer Record or Next
 * bout asks whether to withdraw after the warning limit disqualified them, and its answer; handing a pool of the tournament
 * to another scoreboard, which gives its shared pool text, taking it back, and adding a shared pool from its text, or taking
 * a pool of the tournament handed back, as the Scoreboard reads the text; handing a shared pool back, which gives its text;
 * and the table orders to choose from, the one of the pool open or chosen, the custom ones, choosing, saving and deleting
 * one, and why a name cannot be saved.
 */
class PoolControl(
    val pools: List<Pool>,
    val tournament: Tournament?,
    val canRecord: Boolean,
    val onStart: (names: List<String>, pools: Int) -> Unit,
    val onOpen: (place: Int, pool: Int) -> Unit,
    val onDeleteScore: (place: Int, pool: Int) -> Unit,
    val nextBoutName: String?,
    val recordScoreName: String?,
    val onDeckText: String?,
    val questionText: (Question) -> QuestionText?,
    val onConfirm: (Question) -> Unit,
    val onRename: (from: List<String>, names: List<String>) -> Unit,
    val needsWinnerText: String?,
    val onOpenElimination: (place: Int) -> Unit,
    val namesFixed: Boolean,
    val settingsFixed: Boolean,
    val settingsNote: String?,
    val withdrawalAsked: String?,
    val onAnswerWithdrawal: (withdraw: Boolean) -> Unit,
    val onHandOver: (pool: Int) -> String?,
    val onTakeBack: (pool: Int) -> Unit,
    val onAddShared: (text: String) -> Unit,
    val onReadShared: (text: String) -> SharedPoolReading,
    val onHandBack: () -> String?,
    val tableOrders: List<TableOrder>,
    val tableOrder: TableOrder,
    val customTableOrders: List<TableOrder>,
    val onChooseTableOrder: (TableOrder) -> Unit,
    val onSaveTableOrder: (order: TableOrder, replacing: TableOrder?) -> Unit,
    val onDeleteTableOrder: (TableOrder) -> Unit,
    val tableOrderNameProblem: (name: String, editing: TableOrder?) -> String?,
)

// What the pool asks about besides its questions and the bout at a place in the order.
private const val ASK_EDIT_NAMES = -5

// ASK_DELETE minus a place in the order asks to delete that bout's recorded score.
private const val ASK_DELETE = -100

// The pool's note when the Tournament report could not be saved: only the Android app has a write that can fail (ADR 0026).
private const val REPORT_NOT_SAVED = "The report could not be saved."

// The question of the pool open stays across a rotation, as its kind and the fencer's name for a withdrawal or a return,
// or the count going on for the start of the elimination.
private val questionSaver = Saver<Question?, String>(
    save = { question ->
        when (question) {
            null -> null
            Question.End -> "End"
            Question.RecordScore -> "RecordScore"
            Question.NextBout -> "NextBout"
            is Question.Withdraw -> "Withdraw ${question.name}"
            is Question.Return -> "Return ${question.name}"
            is Question.StartElimination -> "StartElimination ${question.count}" + " double".takeIf { question.double }.orEmpty()
        }
    },
    restore = { saved ->
        when {
            saved == "End" -> Question.End
            saved == "RecordScore" -> Question.RecordScore
            saved == "NextBout" -> Question.NextBout
            saved.startsWith("Withdraw ") -> Question.Withdraw(saved.removePrefix("Withdraw "))
            saved.startsWith("StartElimination ") -> saved.split(' ').let { Question.StartElimination(it[1].toInt(), double = it.getOrNull(2) == "double") }
            else -> Question.Return(saved.removePrefix("Return "))
        }
    },
)

// The names entered for a pool not yet started stay across a rotation.
private val enteredNamesSaver = listSaver<List<String>, String>(save = { it }, restore = { it })

/**
 * The pool, in place of the settings. With no pool open: the count of pools, 1 to 4, a name field per fencer, 3 to 8 per
 * pool, and Start pool, or Start tournament for more than one pool, unavailable with a line saying why while the names
 * cannot start one. With a pool open: the bout order, each bout by its names in
 * their colours with its recorded score, or dimmed and "Not counted", and the bout on the scoreboard with its score and
 * Record score; then the pool table, Edit names, Withdraw a fencer and End pool. A tap on a bout that counts opens it, after the
 * new-bout question when the bout on the scoreboard has begun; a hold on one with a recorded score, or the accessibility
 * action, asks before deleting that score. With a tournament open, a choice of Pool A, Pool B, … and
 * Ranking shows one of them: a pool as a pool alone shows, or the ranking, and End tournament in place of End pool, with
 * Add shared pool beside it until the elimination starts, and Export report just before it, which saves the Tournament
 * report through the system's save dialog. A shared pool added here has Hand back beside End pool.
 * Elimination, last in that choice, shows why it cannot start yet, or Fencers going on, Format and Start elimination, or once
 * started its rounds, each bout as a pool bout shows, and the placings under the final.
 * Only the names, the bout order and the tables scroll, so Close stays in reach.
 */
@Composable
private fun PoolDialog(
    bout: BoutState,
    control: PoolControl,
    entered: List<String>,
    onEnter: (List<String>) -> Unit,
    count: Int,
    onCount: (Int) -> Unit,
    goingOn: Int,
    onGoingOn: (Int) -> Unit,
    double: Boolean,
    onDouble: (Boolean) -> Unit,
    volumeButtonsScore: Boolean,
    onOpened: () -> Unit,
    onDismiss: () -> Unit,
) {
    val pools = control.pools
    val tournament = control.tournament
    val elimination = tournament?.elimination
    // The pool shown, the count of pools for the ranking, or one more for the elimination: at first that of the bout on
    // the scoreboard, or Pool A.
    var chosen by rememberSaveable {
        mutableStateOf(if (elimination?.onScoreboard != null) pools.size + 1 else pools.indexOfFirst { it.onScoreboard != null }.coerceAtLeast(0))
    }
    val shown = if (tournament == null) 0 else chosen.coerceIn(0, pools.size + 1)
    val showsElimination = tournament != null && shown == pools.size + 1
    // Null while the ranking or the elimination shows or no pool is open.
    val pool = pools.getOrNull(shown)
    // The count going on chosen, or 4 where it is not offered.
    val goingOnChoices = tournament?.goingOnChoices.orEmpty()
    val going = goingOn.takeIf { it in goingOnChoices } ?: goingOnChoices.firstOrNull() ?: 0
    // The place of the bout the new-bout question asks about, or ASK_EDIT_NAMES or ASK_DELETE minus
    // a place in the order; the question of the pool open; and whether the withdraw list is open: each stays across a rotation.
    var asking by rememberSaveable { mutableStateOf<Int?>(null) }
    var question by rememberSaveable(stateSaver = questionSaver) { mutableStateOf<Question?>(null) }
    var listing by rememberSaveable { mutableStateOf(false) }
    // Outside the dialog, which a question replaces, so the pool comes back where the referee scrolled to.
    val scroll = rememberScrollState()
    fun open(place: Int) {
        if (showsElimination) control.onOpenElimination(place) else control.onOpen(place, shown)
        onOpened()
    }
    val context = LocalContext.current
    fun share(text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(send, null))
    }
    // Export report's save dialog: a cancel (null) saves nothing and shows nothing; a failed write shows REPORT_NOT_SAVED.
    var reportNotSaved by rememberSaveable { mutableStateOf(false) }
    // Taken when the dialog opens, so the file's name and its "Exported" line give the same day.
    var reportDate by rememberSaveable { mutableStateOf("") }
    val saveReport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val report = control.tournament?.reportText(reportDate)
        if (uri != null && report != null) {
            reportNotSaved = runCatching { context.contentResolver.openOutputStream(uri)!!.use { it.write(report.toByteArray()) } }.isFailure
            // The save dialog made the file before the write: a failed one leaves no empty report behind.
            if (reportNotSaved) runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
        }
    }
    // The note belongs to the tournament it was about.
    LaunchedEffect(tournament == null) { if (tournament == null) reportNotSaved = false }
    // A pool with another scoreboard shows its bouts and pool table as the elimination leaves a pool: none opens.
    val handedOver = pool?.handedOver == true
    // Add shared pool opens in place of the pool, with no pool open, or in a tournament until the elimination starts.
    var addingShared by rememberSaveable { mutableStateOf(false) }
    // The table order editor opens in place of the pool, with no pool open.
    var tableOrderEditing by rememberSaveable(stateSaver = tableOrderEditingSaver) { mutableStateOf<TableOrderEditing?>(null) }
    if (addingShared && (pools.isEmpty() || tournament != null && elimination == null)) {
        AddShared(
            ADD_SHARED_POOL,
            read = { control.onReadShared(it).let { reading -> reading.line to reading.canAdd } },
            volumeButtonsScore,
            onAdd = {
                asking = null
                question = null
                listing = false
                // The pool shown is the one added, or the one handed back.
                chosen = (control.onReadShared(it) as? SharedPoolReading.HandedBack)?.index ?: 0
                control.onAddShared(it)
            },
        ) { addingShared = false }
        return
    }
    tableOrderEditing?.takeIf { pools.isEmpty() }?.let { editing ->
        TableOrderEditor(editing, control, volumeButtonsScore, { tableOrderEditing = it }) { tableOrderEditing = null }
        return
    }
    question?.let { open ->
        AskQuestion(open, control, volumeButtonsScore) { question = null }
        return
    }
    if (listing) {
        if (pool != null) {
            WithdrawList(withdrawList(pool), volumeButtonsScore, onChoose = {
                listing = false
                question = it
            }) { listing = false }
        } else {
            listing = false
        }
        return
    }
    val asked = asking
    if (pools.isNotEmpty() && asked != null) {
        val dismiss = { asking = null }
        when {
            asked >= 0 && showsElimination -> ConfirmNewBout(begun = true, volumeButtonsScore, onConfirm = { open(asked) }, onDismiss = dismiss)
            pool == null -> asking = null
            asked >= 0 -> ConfirmNewBout(begun = true, volumeButtonsScore, onConfirm = { open(asked) }, onDismiss = dismiss)
            asked == ASK_EDIT_NAMES -> EditNames(
                pools,
                shown,
                volumeButtonsScore,
                onSave = {
                    control.onRename(pool.names, it)
                    asking = null
                },
                onDismiss = dismiss,
            )
            // Asked only while the score is still there to delete, as it may not be after another change or a rotation.
            asked <= ASK_DELETE && elimination == null && (ASK_DELETE - asked).let { it in pool.scores && pool.counts(it) } -> Question(
                pool.deleteScoreText(ASK_DELETE - asked),
                volumeButtonsScore,
                onConfirm = {
                    control.onDeleteScore(ASK_DELETE - asked, shown)
                    asking = null
                },
                onDismiss = dismiss,
            )
            else -> asking = null
        }
        return
    }
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp)) {
            BasicText(text = pool?.letter?.let { "Pool $it" } ?: "Pool", style = dialogTitle)
            val problem = poolNamesProblem(entered, count)
            if (tournament != null) {
                FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp).selectableGroup()) {
                    pools.indices.forEach { index -> Choice("Pool ${'A' + index}", selected = index == shown) { chosen = index } }
                    Choice("Ranking", selected = shown == pools.size) { chosen = pools.size }
                    Choice("Elimination", selected = showsElimination) { chosen = pools.size + 1 }
                }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(scroll)) {
                if (pools.isEmpty()) {
                    BasicText(text = "Pools", modifier = Modifier.padding(top = 12.dp), style = dialogText)
                    FlowRow(Modifier.fillMaxWidth().selectableGroup()) {
                        (1..MOST_POOLS).forEach { Choice("$it", selected = it == count) { onCount(it) } }
                    }
                    BasicText(text = TABLE_ORDER_NAME, modifier = Modifier.padding(top = 12.dp), style = dialogText)
                    TableOrderChoice(control)
                    val chosen = control.tableOrder
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (chosen in control.customTableOrders) Control("Edit", chosen.editDescription()) { tableOrderEditing = TableOrderEditing(chosen, chosen) }
                        Control(NEW_TABLE_ORDER, chosen.newDescription()) { tableOrderEditing = TableOrderEditing(chosen.copy(label = ""), replacing = null) }
                    }
                    entered.forEachIndexed { index, _ ->
                        PoolNameField(entered, index, onEnter) {
                            if (entered.size > FEWEST_IN_POOL) {
                                Control("Remove", removeFencerName(index)) { onEnter(entered.filterIndexed { i, _ -> i != index }) }
                            }
                        }
                    }
                    if (entered.size < MOST_IN_POOL * count) Control(ADD_FENCER, ADD_FENCER) { onEnter(entered + "") }
                    if (problem != null) BasicText(text = problem, modifier = Modifier.padding(top = 12.dp), style = dialogNote)
                } else if (showsElimination && elimination == null) {
                    val waiting = tournament?.let { it.handedOverText ?: it.waitText() }
                    if (waiting != null) {
                        BasicText(text = waiting, modifier = Modifier.padding(top = 12.dp), style = dialogText)
                    } else {
                        BasicText(text = GOING_ON_LABEL, modifier = Modifier.padding(top = 12.dp), style = dialogText)
                        FlowRow(Modifier.fillMaxWidth().selectableGroup()) {
                            goingOnChoices.forEach { Choice("$it", selected = it == going, description = "$it fencers going on") { onGoingOn(it) } }
                        }
                        BasicText(text = FORMAT_LABEL, modifier = Modifier.padding(top = 12.dp), style = dialogText)
                        FlowRow(Modifier.fillMaxWidth().selectableGroup()) {
                            FORMAT_CHOICES.forEach { Choice(formatText(it), selected = it == double) { onDouble(it) } }
                        }
                        Control(START_ELIMINATION, START_ELIMINATION_NAME) { question = Question.StartElimination(going, double) }
                    }
                } else if (showsElimination && elimination != null) {
                    elimination.rounds.forEach { round ->
                        Heading(round.heading)
                        round.places.forEach { place ->
                            val entrants = elimination.entrants(place)
                            val recorded = elimination.recordedText(place)
                            val against = elimination.pairText(place)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .then(
                                        when {
                                            elimination.opens(place) -> Modifier.clickable(onClickLabel = "Open the bout $against", role = Role.Button) {
                                                if (bout.begun) asking = place else open(place)
                                            }
                                            else -> Modifier.clearAndSetSemantics { contentDescription = against + elimination.warningsText(place) + recorded?.let { ", recorded $it" }.orEmpty() }
                                        },
                                    )
                                    .border(1.dp, palette.disabled)
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = buildAnnotatedString {
                                        Fencer.entries.forEachIndexed { index, fencer ->
                                            if (index > 0) append(" – ")
                                            val name = entrants[fencer]
                                            withStyle(SpanStyle(color = if (name != null) palette.colour(fencer) else palette.text)) { append(elimination.seededText(name, place)) }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).padding(end = 4.dp),
                                    style = dialogText,
                                )
                                if (recorded != null) BasicText(text = recorded, style = dialogText)
                            }
                            if (place == elimination.onScoreboard) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    BasicText(text = bout.onScoreboardText(), modifier = Modifier.weight(1f), style = dialogNote)
                                    if (control.canRecord || control.needsWinnerText != null) {
                                        Control(RECORD_SCORE_TEXT, recordScoreName(against), enabled = control.canRecord) { question = Question.RecordScore }
                                    }
                                }
                                control.needsWinnerText?.let { BasicText(text = it, style = dialogNote) }
                            }
                        }
                    }
                    tournament.placings?.let { placings ->
                        Heading(PLACINGS_HEADING)
                        placings.forEachIndexed { index, name ->
                            BasicText(
                                text = placingText(index + 1, name),
                                modifier = Modifier.padding(top = 8.dp).clearAndSetSemantics { contentDescription = "Place ${index + 1}, $name" },
                                style = dialogText,
                            )
                        }
                    }
                } else if (pool == null) {
                    Heading("Ranking")
                    tournament?.let { open ->
                        val ranking = open.ranking
                        val heads = listOf("B") + listOfNotNull("TP".takeIf { open.showsTablePoints }) + listOf("W", "T", "L", "+", "−", "±")
                        val widths = columnWidths(listOf(heads) + ranking.map { open.countTexts(it.row) })
                        PoolTableRow(null, heads, widths, Modifier.clearAndSetSemantics { })
                        ranking.forEachIndexed { index, ranked ->
                            val row = ranked.row
                            val note = ranked.noteText()
                            val description = "Place ${index + 1}, ${row.name}, $note: ${row.said(ranked = true, tablePoints = open.tablePointsSaid(row))}"
                            PoolTableRow("${index + 1}. ${row.name}", open.countTexts(row), widths, Modifier.clearAndSetSemantics { contentDescription = description }, note)
                        }
                    }
                } else {
                    if (handedOver) BasicText(text = HANDED_OVER_NOTE, modifier = Modifier.padding(top = 8.dp), style = dialogText)
                    Heading("Bouts")
                    pool.order.forEachIndexed { place, names ->
                        val current = place == pool.onScoreboard
                        val recorded = pool.recordedText(place)
                        val against = pool.pairText(place)
                        val notCounted = pool.notCountedText(place)
                        val counts = notCounted == null
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                // A bout that does not count is dimmed and does not open; once the elimination has started, or
                                // while the pool is with another scoreboard, none opens.
                                .then(
                                    when {
                                        !counts -> Modifier.clearAndSetSemantics { contentDescription = pool.notCountedDescription(place) }
                                        handedOver -> Modifier.clearAndSetSemantics { contentDescription = against + recorded?.let { ", recorded $it" }.orEmpty() }
                                        // A recorded bout's score is deleted after a question, on a hold or the accessibility action, as a result is.
                                        elimination == null && recorded != null -> Modifier.combinedClickable(
                                            onClickLabel = "Open the bout $against",
                                            role = Role.Button,
                                            onLongClickLabel = DELETE_SCORE_NAME,
                                            onLongClick = { asking = ASK_DELETE - place },
                                        ) {
                                            if (bout.begun) asking = place else open(place)
                                        }
                                        elimination == null -> Modifier.holdOpensNothing().clickable(onClickLabel = "Open the bout $against", role = Role.Button) {
                                            if (bout.begun) asking = place else open(place)
                                        }
                                        else -> Modifier.clearAndSetSemantics { contentDescription = against + recorded?.let { ", recorded $it" }.orEmpty() }
                                    },
                                )
                                .border(1.dp, palette.disabled)
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                text = buildAnnotatedString {
                                    Fencer.entries.forEachIndexed { index, fencer ->
                                        if (index > 0) append(" – ")
                                        withStyle(SpanStyle(color = if (counts) palette.colour(fencer) else palette.disabled)) { append(names.getValue(fencer)) }
                                    }
                                },
                                modifier = Modifier.weight(1f).padding(end = 4.dp),
                                style = dialogText,
                            )
                            if (notCounted != null) {
                                BasicText(text = notCounted, style = dialogText.copy(color = palette.disabled))
                            } else if (recorded != null) {
                                BasicText(text = recorded, style = dialogText)
                            }
                        }
                        if (current) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                BasicText(
                                    text = bout.onScoreboardText(),
                                    modifier = Modifier.weight(1f),
                                    style = dialogNote,
                                )
                                if (control.canRecord) Control(RECORD_SCORE_TEXT, recordScoreName(against)) { question = Question.RecordScore }
                            }
                        }
                    }
                    Heading(POOL_TABLE_HEADING)
                    val heads = listOfNotNull("TP".takeIf { pool.showsTablePoints }) + listOf("W", "T", "L", "+", "−", "±") + listOfNotNull("D".takeIf { pool.countsDoubles })
                    val widths = columnWidths(listOf(heads) + pool.table.map { pool.countTexts(it) })
                    PoolTableRow(null, heads, widths, Modifier.clearAndSetSemantics { })
                    pool.table.forEach { row ->
                        val description = "${row.nameText()}: ${pool.tablePointsSaid(row)}${row.said()}${pool.doublesSaid(row)}"
                        PoolTableRow(row.name, pool.countTexts(row), widths, Modifier.clearAndSetSemantics { contentDescription = description }, row.noteText())
                    }
                    // The pool's table order, fixed until the pool or tournament ends.
                    BasicText(text = TABLE_ORDER_NAME, modifier = Modifier.padding(top = 12.dp), style = dialogText)
                    TableOrderChoice(control, enabled = false)
                }
            }
            if (reportNotSaved && tournament != null) {
                BasicText(text = REPORT_NOT_SAVED, modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = dialogNote)
            }
            // Close stays at the end, after Start pool, or the pool's controls, which wrap on a narrow phone.
            FlowRow(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                if (pools.isEmpty()) {
                    Control(startPoolText(count), startPoolName(count), enabled = problem == null) {
                        // A question saved for a pool that is gone, as after Android restored the app, must not open on the new one.
                        asking = null
                        question = null
                        listing = false
                        chosen = 0
                        control.onStart(entered, count)
                    }
                    Control(ADD_SHARED_POOL.title, addSharedPoolName(tournament = false)) { addingShared = true }
                } else {
                    // A fencer is renamed or withdrawn in the pool shown, and a pool of a tournament handed over or taken
                    // back. End pool, which loses the pool, goes last.
                    if (pool != null && elimination == null && handedOver) {
                        Control(TAKE_BACK, takeBackName('A' + shown)) { control.onTakeBack(shown) }
                    } else if (pool != null && elimination == null) {
                        Control(EDIT_NAMES, EDIT_NAMES_NAME) { asking = ASK_EDIT_NAMES }
                        Control(WITHDRAW_FENCER, WITHDRAW_FENCER_NAME) { listing = true }
                        if (tournament != null) {
                            Control(HAND_OVER, handOverName('A' + shown)) { control.onHandOver(shown)?.let(::share) }
                        }
                        pool.letter?.let { letter ->
                            Control(HAND_BACK, handBackName(letter)) { control.onHandBack()?.let(::share) }
                        }
                    }
                    if (tournament != null && elimination == null && !showsElimination) {
                        Control(ADD_SHARED_POOL.title, addSharedPoolName(tournament = true)) { addingShared = true }
                    }
                    if (tournament != null) {
                        Control(EXPORT_REPORT, EXPORT_REPORT_NAME) {
                            reportDate = LocalDate.now().toString()
                            // A device with no app for the save dialog gets the note, not a crash.
                            reportNotSaved = runCatching { saveReport.launch(reportFileName(reportDate)) }.isFailure
                        }
                    }
                    Control(endPoolText(tournament != null), endPoolName(tournament != null)) { question = Question.End }
                }
                // Fills what its line leaves, so Close stays at the end of the line it wraps onto too.
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { Control("Close", CLOSE_POOL_NAME, onClick = onDismiss) }
            }
        }
    }
}

/**
 * A hold, as long as a long press, ends with no click: only the lift that ends it is consumed before a click inside sees
 * it, so a drag still scrolls.
 */
private fun Modifier.holdOpensNothing() = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.filter { it.changedToUp() && it.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis }.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
    }
}

/** The table orders to choose from, the chosen one, or the pool's, selected; dimmed, and changing nothing, unless [enabled]. */
@Composable
private fun TableOrderChoice(control: PoolControl, enabled: Boolean = true) {
    FlowRow(Modifier.fillMaxWidth().selectableGroup()) {
        control.tableOrders.forEach { order -> Choice(order.label, selected = order == control.tableOrder, enabled = enabled) { control.onChooseTableOrder(order) } }
    }
}

// The words a screen reader says for the counts of a row of the pool table, with the bouts fenced first in the ranking,
// and its [tablePoints] said after them.
private fun PoolRow.said(ranked: Boolean = false, tablePoints: String = "") = when {
    !counted -> BOUTS_NOT_COUNTED
    else -> (if (ranked) "$fenced ${if (fenced == 1) "bout" else "bouts"} fenced, " else "") + tablePoints +
        "$won won, $tied tied, $lost lost, ${scoreText(scored)} points scored, ${scoreText(received)} received, difference ${differenceText()}"
}

/**
 * A row of the pool table or the ranking: the fencer's [name], wrapping where it is long, with its [note] under it, as
 * "Withdrawn", then the [values] in columns of the [widths].
 */
@Composable
private fun PoolTableRow(name: String?, values: List<String>, widths: List<Dp>, modifier: Modifier, note: String? = null) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.weight(1f).padding(end = 4.dp)) {
            BasicText(text = name.orEmpty(), style = dialogText)
            if (note != null) BasicText(text = note, style = dialogNote)
        }
        values.zip(widths).forEach { (value, width) ->
            BasicText(text = value, modifier = Modifier.width(width), style = dialogText.copy(textAlign = TextAlign.Center))
        }
    }
}

/**
 * Each column's width in [rows] of a table, its header among them: its widest value with a gap, so that beside seven
 * columns 8 names keep room on a phone in portrait at the default font size.
 */
@Composable
private fun columnWidths(rows: List<List<String>>): List<Dp> {
    val measurer = rememberTextMeasurer()
    val style = dialogText
    val density = LocalDensity.current
    // Measured again only when a value, the font size or the theme changes, not on each recomposition of the pool.
    return remember(rows, style, density) {
        with(density) { rows[0].indices.map { column -> rows.maxOf { measurer.measure(it[column], style).size.width }.toDp() + 6.dp } }
    }
}

/** The numbered field of the fencer at [index] of [names], named for a screen reader as at the start, then [trailing]. */
@Composable
private fun PoolNameField(names: List<String>, index: Int, onNames: (List<String>) -> Unit, trailing: @Composable () -> Unit = {}) {
    val name = names[index]
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(text = "${index + 1}", modifier = Modifier.width(32.dp), style = dialogText)
        BasicTextField(
            value = name,
            onValueChange = { typed -> onNames(names.mapIndexed { i, it -> if (i == index) typedName(typed, name) else it }) },
            modifier = Modifier
                .weight(1f)
                .background(palette.background)
                .border(1.dp, palette.disabled)
                .padding(horizontal = 8.dp, vertical = 12.dp)
                .semantics { contentDescription = fencerNameFieldName(index) },
            textStyle = dialogText,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            singleLine = true,
            cursorBrush = SolidColor(palette.text),
        )
        trailing()
    }
}

/**
 * Edit names, in place of the pool: a field per fencer of the [index]th of the [pools], in the order entered, holding
 * their name. Save is unavailable with a line saying why while [renameProblem] finds one. Cancel, a tap outside and back
 * return to the pool with no change.
 */
@Composable
private fun EditNames(pools: List<Pool>, index: Int, volumeButtonsScore: Boolean, onSave: (List<String>) -> Unit, onDismiss: () -> Unit) {
    var names by rememberSaveable(stateSaver = enteredNamesSaver) { mutableStateOf(pools[index].names) }
    val problem = renameProblem(pools, index, names)
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp)) {
            BasicText(text = EDIT_NAMES, style = dialogTitle)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                names.indices.forEach { PoolNameField(names, it, { names = it }) }
            }
            if (problem != null) BasicText(text = problem, modifier = Modifier.padding(top = 12.dp), style = dialogNote)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Control("Cancel", KEEP_NAMES, onClick = onDismiss)
                Control("Save", SAVE_NAMES, enabled = problem == null) { onSave(names) }
            }
        }
    }
}

/** The [entries] of Withdraw a fencer, as the bout module gives them for the pool shown. Cancel, a tap outside and back close it. */
@Composable
private fun WithdrawList(entries: List<WithdrawEntry>, volumeButtonsScore: Boolean, onChoose: (Question) -> Unit, onDismiss: () -> Unit) {
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp)) {
            BasicText(text = WITHDRAW_FENCER, style = dialogTitle)
            Column(Modifier.weight(1f, fill = false).padding(top = 8.dp).verticalScroll(rememberScrollState())) {
                entries.forEach { entry -> Control(entry.text, entry.name, modifier = Modifier.fillMaxWidth()) { onChoose(entry.question) } }
            }
            Control("Cancel", WITHDRAW_NO_ONE, modifier = Modifier.padding(top = 12.dp), onClick = onDismiss)
        }
    }
}

/** Asks the [question] of the pool, in the words the bout module gives, and [onClose] follows its answer; a question that no longer applies closes and changes nothing. */
@Composable
private fun AskQuestion(question: Question, control: PoolControl, volumeButtonsScore: Boolean, onClose: () -> Unit) {
    val words = control.questionText(question) ?: return onClose()
    Question(words, volumeButtonsScore, onConfirm = {
        control.onConfirm(question)
        onClose()
    }, onDismiss = onClose)
}

@Composable
private fun Question(words: QuestionText, volumeButtonsScore: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) =
    Question(words.title, words.body, words.cancel, words.confirm, words.confirmName, volumeButtonsScore, onConfirm, onDismiss)

/** Asks before [confirm] does what its [confirmLabel] says, with its [text], if any. Cancel, a tap outside and back do nothing. */
@Composable
private fun Question(
    title: String,
    text: String?,
    cancel: String,
    confirm: String,
    confirmLabel: String,
    volumeButtonsScore: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp)) {
            BasicText(text = title, style = dialogTitle)
            if (text != null) BasicText(text = text, modifier = Modifier.padding(top = 12.dp), style = dialogText)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Control("Cancel", cancel, onClick = onDismiss)
                Control(confirm, confirmLabel, onClick = onConfirm)
            }
        }
    }
}

/** What the ruleset editor holds: the [draft] as the referee changes it, and the custom ruleset it edits, null for a new one. */
private data class RulesetEditing(val draft: Ruleset, val replacing: Ruleset?)

private const val RULESET_VALUES = 25

// The editor keeps what the referee entered across a rotation, as the rest of the screen's state does.
private val rulesetEditingSaver = listSaver<RulesetEditing?, Any>(
    save = { editing ->
        listOfNotNull(editing?.draft, editing?.replacing).flatMap {
            listOf(
                it.label, ArrayList(it.hits), it.eachHitCounts, it.boutLength.inWholeSeconds, it.timerOn, it.pointCap, it.pointCapOn,
                it.doublePoints, it.doubleLimit, it.doubleLimitOn, it.hitPoints, it.exchangeLimit, it.exchangeLimitOn,
                it.lastExchange.inWholeSeconds, it.warningCostOn, ArrayList(it.warningCosts), it.warningLimit, it.warningLimitOn, it.warningLimitDisqualifies,
                it.warningLimitAcrossBouts, it.warningLimitAcrossBoutsOn, it.belowZero, it.losingScore, it.losingScoreOn, it.lowerLoses,
            )
        }
    },
    restore = { values ->
        @Suppress("UNCHECKED_CAST")
        val rulesets = values.chunked(RULESET_VALUES) {
            Ruleset(
                it[0] as String, it[1] as List<Int>, it[2] as Boolean, (it[3] as Long).seconds, it[4] as Boolean, it[5] as Int, it[6] as Boolean,
                it[7] as Int, it[8] as Int, it[9] as Boolean, it[10] as Boolean, it[11] as Int, it[12] as Boolean,
                (it[13] as Long).seconds, it[14] as Boolean, it[15] as List<Int>, it[16] as Int, it[17] as Boolean, it[18] as Boolean,
                it[19] as Int, it[20] as Boolean, it[21] as Boolean, it[22] as Int, it[23] as Boolean, it[24] as Boolean,
            )
        }
        rulesets.firstOrNull()?.let { RulesetEditing(it, rulesets.getOrNull(1)) }
    },
)

/**
 * The ruleset editor, in place of the settings: a new ruleset, or an edit of a custom one. Save is unavailable, with a line
 * saying why, while the name cannot be saved. Cancel, a tap outside and back return to the settings without saving.
 */
@Composable
private fun RulesetEditor(
    bout: BoutState,
    editing: RulesetEditing,
    volumeButtonsScore: Boolean,
    onEdit: (RulesetEditing) -> Unit,
    onAction: (RefereeAction) -> Unit,
    onClose: () -> Unit,
) {
    val draft = editing.draft
    val replacing = editing.replacing
    val edit = { changed: Ruleset -> onEdit(editing.copy(draft = changed)) }
    var askDelete by rememberSaveable { mutableStateOf(false) }
    if (askDelete && replacing != null) {
        ConfirmDeleteRuleset(
            replacing,
            volumeButtonsScore,
            onConfirm = {
                onAction(RefereeAction.DeleteRuleset(replacing))
                onClose()
            },
            onDismiss = { askDelete = false },
        )
        return
    }
    ScoreboardDialog(volumeButtonsScore, onClose) {
        Column(Modifier.fillMaxWidth().background(palette.surface).verticalScroll(rememberScrollState()).padding(16.dp)) {
            BasicText(text = if (replacing == null) NEW_RULESET else EDIT_RULESET, style = dialogTitle)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = "Name", modifier = Modifier.width(64.dp), style = dialogText)
                BasicTextField(
                    value = draft.label,
                    // As a fencer's name.
                    onValueChange = { edit(draft.copy(label = typedName(it, draft.label))) },
                    modifier = Modifier
                        .weight(1f)
                        .background(palette.background)
                        .border(1.dp, palette.disabled)
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                        .semantics { contentDescription = RULESET_NAME_FIELD },
                    textStyle = dialogText,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    cursorBrush = SolidColor(palette.text),
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = "Enter", modifier = Modifier.weight(1f), style = dialogText)
                Choice("Points", selected = draft.hits.isEmpty()) { edit(draft.enteringPoints()) }
                Choice("Hits", selected = draft.hits.isNotEmpty()) { edit(draft.enteringHits()) }
            }
            if (draft.hits.isNotEmpty()) {
                draft.hits.forEach { hit ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(text = "Hit $hit", modifier = Modifier.weight(1f), style = dialogText)
                        Control("−", hitStepName(hit, up = false)) { edit(draft.copy(hits = draft.hits.stepHit(hit, up = false))) }
                        Control("+", hitStepName(hit, up = true)) { edit(draft.copy(hits = draft.hits.stepHit(hit, up = true))) }
                        if (draft.hits.size > 1) Control("Remove", removeHitName(hit)) { edit(draft.copy(hits = draft.hits - hit)) }
                    }
                }
                if (draft.hits.size < MOST_HITS) Control(ADD_HIT_VALUE, ADD_HIT_VALUE) { edit(draft.copy(hits = draft.hits.addHit())) }
                FlowRow(Modifier.fillMaxWidth().selectableGroup()) {
                    Choice(HIGHER_MINUS_LOWER_NAME, selected = draft.way == Way.HIGHER_MINUS_LOWER) { edit(draft.withWay(Way.HIGHER_MINUS_LOWER)) }
                    Choice(EACH_HIT_COUNTS_NAME, selected = draft.way == Way.EACH_HIT_COUNTS) { edit(draft.withWay(Way.EACH_HIT_COUNTS)) }
                    Choice(HIT_POINTS_WAY_NAME, selected = draft.way == Way.HIT_POINTS) { edit(draft.withWay(Way.HIT_POINTS)) }
                    Choice(LOWER_LOSES_NAME, selected = draft.way == Way.LOWER_LOSES) { edit(draft.withWay(Way.LOWER_LOSES)) }
                }
            }
            BasicText(text = draft.doublePointsName, modifier = Modifier.padding(top = 16.dp), style = dialogText)
            Steps(draft.doublePointsText, "−", draft.doublePointsStepName(more = false), "+", draft.doublePointsStepName(more = true)) {
                edit(draft.stepped(doublePointsSteps = it))
            }
            Setting(
                name = DOUBLE_LIMIT_NAME,
                on = draft.doubleLimitOn,
                onSwitch = { edit(draft.copy(doubleLimitOn = it)) },
                value = draft.doubleLimitText,
                step = ONE_STEP_TEXT,
                stepName = DOUBLE_LIMIT_STEP_NAME,
                description = draft.doubleLimitDescription,
                onStep = { edit(draft.stepped(doubleLimitSteps = it)) },
            )
            BasicText(text = DOUBLES_COUNT_NOTE, style = dialogNote)
            if (draft.hits.isNotEmpty()) {
                Setting(
                    name = EXCHANGE_LIMIT_NAME,
                    on = draft.exchangeLimitOn,
                    onSwitch = { edit(draft.copy(exchangeLimitOn = it)) },
                    value = draft.exchangeLimitText,
                    step = ONE_STEP_TEXT,
                    stepName = EXCHANGE_LIMIT_STEP_NAME,
                    canLower = draft.exchangeLimit > EXCHANGE_LIMITS.first,
                    canRaise = draft.exchangeLimit < EXCHANGE_LIMITS.last,
                    description = draft.exchangeLimitDescription,
                    onStep = { edit(draft.stepped(exchangeLimitSteps = it)) },
                )
            }
            Setting(name = WARNING_COST_NAME, on = draft.warningCostOn, onSwitch = { edit(draft.copy(warningCostOn = it)) })
            // Hidden while off, as a Setting's steps are. The costs are kept while off.
            if (draft.warningCostOn) {
                WARNING_COST_NAMES.forEachIndexed { warning, name ->
                    val description = draft.warningCostDescription(warning)
                    val costName = WARNING_COST_STEP_NAMES[warning]
                    BasicText(text = name, modifier = Modifier.padding(top = 8.dp).semantics { contentDescription = description }, style = dialogText)
                    Steps(
                        draft.warningCostText(warning),
                        "−$ONE_STEP_TEXT",
                        stepControlName(costName, ONE_STEP_TEXT, up = false),
                        "+$ONE_STEP_TEXT",
                        stepControlName(costName, ONE_STEP_TEXT, up = true),
                        downEnabled = draft.warningCosts[warning] > DOUBLE_POINTS.first,
                        upEnabled = draft.warningCosts[warning] < DOUBLE_POINTS.last,
                    ) { edit(draft.steppedWarningCost(warning, it)) }
                }
            }
            Setting(
                name = WARNING_LIMIT_NAME,
                on = draft.warningLimitOn,
                onSwitch = { edit(draft.copy(warningLimitOn = it)) },
                value = draft.warningLimitText,
                step = ONE_STEP_TEXT,
                stepName = WARNING_LIMIT_STEP_NAME,
                canLower = draft.warningLimit > WARNING_LIMITS.first,
                canRaise = draft.warningLimit < WARNING_LIMITS.last,
                description = draft.warningLimitDescription,
                onStep = { edit(draft.stepped(warningLimitSteps = it)) },
            )
            // Hidden while off, as the steps are. The choice is kept while off.
            if (draft.warningLimitOn) {
                BasicText(text = WARNING_LIMIT_CHOICE_NAME, modifier = Modifier.padding(top = 8.dp), style = dialogText)
                FlowRow(Modifier.fillMaxWidth().selectableGroup()) {
                    listOf(false, true).forEach { disqualifies ->
                        Choice(
                            warningLimitChoiceText(disqualifies),
                            selected = draft.warningLimitDisqualifies == disqualifies,
                            description = warningLimitChoiceDescription(disqualifies),
                        ) {
                            edit(draft.copy(warningLimitDisqualifies = disqualifies))
                        }
                    }
                }
            }
            Setting(
                name = WARNING_LIMIT_ACROSS_BOUTS_NAME,
                on = draft.warningLimitAcrossBoutsOn,
                onSwitch = { edit(draft.copy(warningLimitAcrossBoutsOn = it)) },
                value = draft.warningLimitAcrossBoutsText,
                step = ONE_STEP_TEXT,
                stepName = WARNING_LIMIT_ACROSS_BOUTS_STEP_NAME,
                canLower = draft.warningLimitAcrossBouts > WARNING_LIMITS.first,
                canRaise = draft.warningLimitAcrossBouts < WARNING_LIMITS.last,
                description = draft.warningLimitAcrossBoutsDescription,
                onStep = { edit(draft.stepped(warningLimitAcrossBoutsSteps = it)) },
            )
            BasicText(text = WARNINGS_COUNT_NOTE, style = dialogNote)
            Setting(
                name = BOUT_LENGTH_NAME,
                on = draft.timerOn,
                onSwitch = { edit(draft.copy(timerOn = it)) },
                value = draft.boutLength.reading(),
                step = BOUT_LENGTH_STEP_TEXT,
                stepName = BOUT_LENGTH_STEP_NAME,
                onStep = { edit(draft.stepped(boutLengthSteps = it)) },
            )
            // Shown whatever the bout length's switch, as the ruleset keeps the time either way.
            BasicText(
                text = LAST_EXCHANGE_NAME,
                modifier = Modifier.padding(top = 16.dp).semantics { contentDescription = draft.lastExchangeDescription },
                style = dialogText,
            )
            Steps(
                draft.lastExchangeText,
                "−",
                LAST_EXCHANGE_LATER_NAME,
                "+",
                LAST_EXCHANGE_EARLIER_NAME,
                downEnabled = draft.lastExchange > LAST_EXCHANGE_TIMES.first(),
                upEnabled = draft.lastExchange < LAST_EXCHANGE_TIMES.last(),
            ) { edit(draft.stepped(lastExchangeSteps = it)) }
            if (draft.hitPoints) {
                HitPoints(draft.pointCap) { edit(draft.stepped(pointCapSteps = it)) }
            } else {
                Setting(
                    name = POINT_CAP_NAME,
                    on = draft.pointCapOn,
                    onSwitch = { edit(draft.copy(pointCapOn = it)) },
                    value = draft.pointCap.toString(),
                    step = POINT_CAP_STEP_TEXT,
                    stepName = POINT_CAP_STEP_NAME,
                    onStep = { edit(draft.stepped(pointCapSteps = it)) },
                )
                // Hit points stop at 0, which ends the bout, so the row shows only without them.
                Setting(name = BELOW_ZERO_NAME, on = draft.belowZero, onSwitch = { edit(draft.withBelowZero(it)) })
                // Only scores that go below 0 can reach a losing score.
                if (draft.belowZero) {
                    Setting(
                        name = LOSING_SCORE_NAME,
                        on = draft.losingScoreOn,
                        onSwitch = { edit(draft.copy(losingScoreOn = it)) },
                        value = draft.losingScoreText,
                        step = "1",
                        stepName = LOSING_SCORE_STEP_NAME,
                        canLower = draft.losingScore > LOSING_SCORES.first,
                        canRaise = draft.losingScore < LOSING_SCORES.last,
                        description = draft.losingScoreDescription,
                        onStep = { edit(draft.stepped(losingScoreSteps = it)) },
                    )
                }
            }
            val problem = bout.rulesetNameProblem(draft.label, replacing)
            if (problem != null) BasicText(text = problem, modifier = Modifier.padding(top = 12.dp), style = dialogNote)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Control("Cancel", CANCEL_RULESET, onClick = onClose)
                if (replacing != null) Control("Delete", replacing.deleteDescription()) { askDelete = true }
                Control("Save", SAVE_RULESET, enabled = problem == null) {
                    onAction(RefereeAction.SaveRuleset(draft, replacing))
                    onClose()
                }
            }
        }
    }
}

/** What the table order editor holds: the [draft] as the referee changes it, and the custom table order it edits, null for a new one. */
private data class TableOrderEditing(val draft: TableOrder, val replacing: TableOrder?)

private const val TABLE_ORDER_VALUES = 5

// The editor keeps what the referee entered across a rotation, as the ruleset editor does.
private val tableOrderEditingSaver = listSaver<TableOrderEditing?, Any>(
    save = { editing ->
        listOfNotNull(editing?.draft, editing?.replacing).flatMap { listOf(it.label, it.win, it.tie, it.loss, ArrayList(it.thenBy.map(TableKey::name))) }
    },
    restore = { values ->
        @Suppress("UNCHECKED_CAST")
        val orders = values.chunked(TABLE_ORDER_VALUES) { TableOrder(it[0] as String, it[1] as Int, it[2] as Int, it[3] as Int, (it[4] as List<String>).map(TableKey::valueOf)) }
        orders.firstOrNull()?.let { TableOrderEditing(it, orders.getOrNull(1)) }
    },
)

/**
 * The table order editor, in place of the pool: a new table order, or an edit of a custom one. Save is unavailable, with
 * a line saying why, while the name cannot be saved. Cancel, a tap outside and back return to the pool without saving.
 */
@Composable
private fun TableOrderEditor(editing: TableOrderEditing, control: PoolControl, volumeButtonsScore: Boolean, onEdit: (TableOrderEditing) -> Unit, onClose: () -> Unit) {
    val draft = editing.draft
    val replacing = editing.replacing
    val edit = { changed: TableOrder -> onEdit(editing.copy(draft = changed)) }
    var askDelete by rememberSaveable { mutableStateOf(false) }
    if (askDelete && replacing != null) {
        Question(
            "Delete ${isolatedName(replacing.label)}?",
            null,
            cancel = KEEP_TABLE_ORDER,
            confirm = "Delete",
            confirmLabel = DELETE_TABLE_ORDER,
            volumeButtonsScore,
            onConfirm = {
                control.onDeleteTableOrder(replacing)
                onClose()
            },
            onDismiss = { askDelete = false },
        )
        return
    }
    ScoreboardDialog(volumeButtonsScore, onClose) {
        Column(Modifier.fillMaxWidth().background(palette.surface).verticalScroll(rememberScrollState()).padding(16.dp)) {
            BasicText(text = if (replacing == null) NEW_TABLE_ORDER else EDIT_TABLE_ORDER, style = dialogTitle)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = "Name", modifier = Modifier.width(64.dp), style = dialogText)
                BasicTextField(
                    value = draft.label,
                    // As a ruleset's name.
                    onValueChange = { edit(draft.copy(label = typedName(it, draft.label))) },
                    modifier = Modifier
                        .weight(1f)
                        .background(palette.background)
                        .border(1.dp, palette.disabled)
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                        .semantics { contentDescription = TABLE_ORDER_NAME_FIELD },
                    textStyle = dialogText,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    cursorBrush = SolidColor(palette.text),
                )
            }
            TableOutcome.entries.forEach { outcome ->
                val points = draft.points(outcome)
                val value = tablePointsText(points)
                BasicText(text = outcome.rowName, modifier = Modifier.padding(top = 8.dp).semantics { contentDescription = "${outcome.rowName}, $value" }, style = dialogText)
                Steps(
                    value,
                    "−1",
                    outcome.stepName(up = false),
                    "+1",
                    outcome.stepName(up = true),
                    downEnabled = points > TABLE_POINTS.first,
                    upEnabled = points < TABLE_POINTS.last,
                ) { edit(draft.steppedPoints(outcome, it)) }
            }
            BasicText(text = THEN_BY_NAME, modifier = Modifier.padding(top = 16.dp), style = dialogText)
            draft.thenBy.forEachIndexed { index, chosen ->
                FlowRow(Modifier.fillMaxWidth().padding(top = 4.dp).selectableGroup(), verticalArrangement = Arrangement.Center) {
                    BasicText(text = "${index + 1}", modifier = Modifier.width(24.dp).align(Alignment.CenterVertically), style = dialogText)
                    TableKey.entries.forEach { key ->
                        Choice(key.label, selected = key == chosen, description = thenByDescription(index, key)) { edit(draft.withThenBy(index, key)) }
                    }
                }
            }
            val problem = control.tableOrderNameProblem(draft.label, replacing)
            if (problem != null) BasicText(text = problem, modifier = Modifier.padding(top = 12.dp), style = dialogNote)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Control("Cancel", CANCEL_TABLE_ORDER, onClick = onClose)
                if (replacing != null) Control("Delete", replacing.deleteDescription()) { askDelete = true }
                Control("Save", SAVE_TABLE_ORDER, enabled = problem == null) {
                    control.onSaveTableOrder(draft, replacing)
                    onClose()
                }
            }
        }
    }
}

/**
 * Add shared ruleset, in place of the settings, or Add shared pool, in place of the pool, in their [words]: a field for the
 * pasted text, the line [read] makes of it, and Add, available while [read] says the text holds one to add. Cancel, a tap
 * outside and back return without adding.
 */
@Composable
private fun AddShared(words: AddSharedText, read: (String) -> Pair<String, Boolean>, volumeButtonsScore: Boolean, onAdd: (String) -> Unit, onClose: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val (line, adds) = read(text)
    ScoreboardDialog(volumeButtonsScore, onClose) {
        Column(Modifier.fillMaxWidth().background(palette.surface).verticalScroll(rememberScrollState()).padding(16.dp)) {
            BasicText(text = words.title, style = dialogTitle)
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .background(palette.background)
                    .border(1.dp, palette.disabled)
                    .padding(horizontal = 8.dp, vertical = 12.dp)
                    .semantics { contentDescription = words.field },
                textStyle = dialogText.copy(fontSize = 14.sp),
                minLines = 3,
                cursorBrush = SolidColor(palette.text),
            )
            BasicText(
                text = if (text.isBlank()) words.prompt else line,
                modifier = Modifier.padding(top = 12.dp),
                style = dialogNote,
            )
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Control("Cancel", words.cancel, onClick = onClose)
                Control("Add", words.add, enabled = adds) {
                    onAdd(text)
                    onClose()
                }
            }
        }
    }
}

/** Asks before a custom ruleset is deleted, as before a new bout. A tap outside or back cancels. */
@Composable
private fun ConfirmDeleteRuleset(ruleset: Ruleset, volumeButtonsScore: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp)) {
            BasicText(text = "Delete ${isolatedName(ruleset.label)}?", style = dialogTitle)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Control("Cancel", KEEP_RULESET, onClick = onDismiss)
                Control("Delete", DELETE_RULESET, onClick = onConfirm)
            }
        }
    }
}

/**
 * One setting with a switch: its name and the switch, one tap target, and, where it has a [step], a row below with a step
 * down, its [value] and a step up, named for the setting's [stepName]. The switch shows the state: a track and a thumb,
 * filled with the text colour while on. Unless [enabled], the name and the steps are dimmed and nothing changes it.
 */
@Composable
private fun Setting(
    name: String,
    on: Boolean,
    onSwitch: (Boolean) -> Unit,
    enabled: Boolean = true,
    value: String = "",
    step: String? = null,
    stepName: String = name.lowercase(),
    canLower: Boolean = true,
    canRaise: Boolean = true,
    // What a screen reader names the switch, where the name alone is not unique.
    description: String? = null,
    onStep: (Int) -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .toggleable(value = on, enabled = enabled, role = Role.Switch, onValueChange = onSwitch)
            .defaultMinSize(minHeight = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(text = name, modifier = Modifier.weight(1f), style = if (enabled) dialogText else dialogText.copy(color = palette.disabled))
        Box(
            Modifier
                .padding(horizontal = 4.dp)
                .size(52.dp, 32.dp)
                .background(if (on) palette.text else Color.Transparent, CircleShape)
                .border(2.dp, if (on) palette.text else palette.disabled, CircleShape),
        ) {
            Box(
                Modifier
                    .align(if (on) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = if (on) 6.dp else 8.dp)
                    .size(if (on) 20.dp else 16.dp)
                    .background(if (on) palette.surface else palette.disabled, CircleShape),
            )
        }
    }
    // Hidden while off, where a step would change a value the referee cannot see. The value is kept while off.
    if (on && step != null) Steps(value, "−$step", stepControlName(stepName, step, up = false), "+$step", stepControlName(stepName, step, up = true), enabled, enabled && canLower, enabled && canRaise, onStep)
}

/**
 * The hit points each fencer starts with, in the point cap's place under a ruleset with hit points: its name, then its
 * steps, with no switch, as hit points are always on. Unless [enabled], dimmed as a [Setting] is.
 */
@Composable
private fun HitPoints(hitPoints: Int, enabled: Boolean = true, onStep: (Int) -> Unit) {
    BasicText(text = HIT_POINTS_NAME, modifier = Modifier.padding(top = 16.dp), style = if (enabled) dialogText else dialogText.copy(color = palette.disabled))
    Steps(
        hitPoints.toString(),
        "−$POINT_CAP_STEP_TEXT",
        stepControlName(HIT_POINTS_STEP_NAME, POINT_CAP_STEP_TEXT, up = false),
        "+$POINT_CAP_STEP_TEXT",
        stepControlName(HIT_POINTS_STEP_NAME, POINT_CAP_STEP_TEXT, up = true),
        enabled,
        onStep = onStep,
    )
}

/** A row of a step down, the [value] and a step up, at its end. The value is at least as wide as a bout length, and apart from the steps. */
@Composable
private fun Steps(
    value: String,
    down: String,
    downName: String,
    up: String,
    upName: String,
    enabled: Boolean = true,
    downEnabled: Boolean = enabled,
    upEnabled: Boolean = enabled,
    onStep: (Int) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        Control(down, downName, enabled = downEnabled) { onStep(-1) }
        BasicText(text = value, modifier = Modifier.padding(horizontal = 4.dp).widthIn(min = 56.dp), style = dialogText.copy(textAlign = TextAlign.Center))
        Control(up, upName, enabled = upEnabled) { onStep(1) }
    }
}

/** One of several, in a row of them: the chosen one filled with the text colour, the others with a grey outline, dimmed unless [enabled]. */
@Composable
private fun Choice(label: String, selected: Boolean, enabled: Boolean = true, description: String? = null, onClick: () -> Unit) {
    BasicText(
        text = label,
        // The padding outside keeps two outlines apart; the tap target is the outlined box, at least 48dp as a Control is.
        // Narrower than a Control's at the sides, so the three themes fit one row of the settings on a 360dp phone.
        // A screen reader says the [description] in place of a label that is only a number.
        modifier = Modifier
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .background(if (selected) palette.text else Color.Transparent)
            .border(1.dp, if (selected) palette.text else palette.disabled)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        style = TextStyle(
            color = when {
                selected -> palette.surface
                enabled -> palette.dim
                else -> palette.disabled
            },
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
        ),
    )
}

/** The heading of a group of the settings: smaller than a setting's name, and grey. */
@Composable
private fun Heading(text: String) {
    BasicText(
        text = text,
        modifier = Modifier.padding(top = 24.dp).semantics { heading() },
        style = dialogNote.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
    )
}

/** Asks before a new bout clears the current one, and says the result is kept when the bout has [begun]. A tap outside or back cancels. */
@Composable
private fun ConfirmNewBout(begun: Boolean, volumeButtonsScore: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp)) {
            val words = NEW_BOUT_QUESTION
            BasicText(text = words.title, style = dialogTitle)
            BasicText(text = words.body.orEmpty(), modifier = Modifier.padding(top = 12.dp), style = dialogText)
            if (begun) BasicText(text = RESULT_KEPT_NOTE, modifier = Modifier.padding(top = 12.dp), style = dialogText)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Control("Cancel", words.cancel, onClick = onDismiss)
                Control(words.confirm, words.confirmName, onClick = onConfirm)
            }
        }
    }
}

/** A text control. In a dialog it has a grey outline, so it does not look like a label or a value; in the control bar it has none. */
@Composable
private fun Control(label: String, onClickLabel: String, enabled: Boolean = true, outlined: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    BasicText(
        text = label,
        // 18sp text plus the vertical padding keeps the tap target about 48dp high, and the minimum
        // width keeps a short label 48dp wide. Narrow horizontal padding so five controls fit one row
        // across a 320dp phone at font scale 1.0, measured on 2026-11-30. The padding outside an outline keeps two outlines apart.
        modifier = modifier
            .then(if (outlined) Modifier.padding(4.dp) else Modifier)
            .clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .then(if (outlined) Modifier.border(1.dp, palette.disabled) else Modifier)
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .defaultMinSize(minWidth = 32.dp),
        // An unavailable control is dimmed.
        style = TextStyle(color = if (enabled) palette.dim else palette.disabled, fontSize = 18.sp, textAlign = TextAlign.Center),
    )
}

/** The time [left] of the injury break, or null while none runs, and starting and ending one. */
class InjuryBreak(val left: Duration?, val onStart: () -> Unit, val onEnd: () -> Unit)

/**
 * The injury break's countdown in large digits, in the bout timer's form, and End break. A tap outside and back leave it
 * open: only End break, or the break running out, closes it.
 */
@Composable
private fun InjuryBreakDialog(left: Duration, volumeButtonsScore: Boolean, onEnd: () -> Unit) {
    ScoreboardDialog(volumeButtonsScore, onDismiss = {}) {
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(text = INJURY_BREAK_TITLE, modifier = Modifier.fillMaxWidth(), style = dialogTitle)
            BasicText(
                text = left.reading(),
                modifier = Modifier.padding(vertical = 12.dp),
                style = TextStyle(color = palette.text, fontSize = 56.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
            )
            Control(END_INJURY_BREAK_LABEL, END_INJURY_BREAK_NAME, modifier = Modifier.semantics { contentDescription = END_INJURY_BREAK_NAME }, onClick = onEnd)
        }
    }
}

/**
 * Every entry still standing, oldest first, a deduct control per fencer, Injury break, and Share once there is an entry.
 * Closes on a tap outside or back.
 */
@Composable
private fun PointLog(bout: BoutState, volumeButtonsScore: Boolean, onAction: (RefereeAction) -> Unit, onInjuryBreak: () -> Unit, onDismiss: () -> Unit) {
    val log = bout.log
    val context = LocalContext.current
    val scroll = rememberScrollState()
    val opened = remember { log.size }
    // A deduction from the point log brings its entry, the last, into sight. A frame first, so the entry is laid out.
    LaunchedEffect(log.size) {
        if (log.size > opened) {
            withFrameNanos { }
            scroll.animateScrollTo(scroll.maxValue)
        }
    }
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        // Only the entries scroll, so the deduct controls and Share stay in reach under a long point log.
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp)) {
            BasicText(text = bout.pointLogTitle, style = dialogTitle)
            Column(Modifier.weight(1f, fill = false).verticalScroll(scroll)) {
                log.forEach { point ->
                    // Two short texts rather than one line, which would wrap on a narrow phone. The score sits beside the
                    // entry while no word of the entry has to break, and otherwise on a line of its own under it, at the end.
                    Layout(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        content = {
                            BasicText(
                                text = bout.entryText(point),
                                style = dialogText.copy(color = point.fencer?.let { palette.colour(it) } ?: palette.text),
                            )
                            BasicText(text = point.scoreText(), style = dialogText.copy(textAlign = TextAlign.End))
                        },
                    ) { (entry, score), constraints ->
                        val width = constraints.maxWidth
                        val gap = 4.dp.roundToPx()
                        val beside = entry.minIntrinsicWidth(Constraints.Infinity) + gap + score.maxIntrinsicWidth(Constraints.Infinity) <= width
                        val scored = score.measure(Constraints(maxWidth = width))
                        val entered = entry.measure(Constraints.fixedWidth(if (beside) width - scored.width - gap else width))
                        layout(width, if (beside) maxOf(entered.height, scored.height) else entered.height + scored.height) {
                            entered.placeRelative(0, 0)
                            scored.placeRelative(width - scored.width, if (beside) 0 else entered.height)
                        }
                    }
                }
            }
            // A deduction without a hold, for a referee who cannot hold a touch. Red first, whatever the side arrangement.
            // Each takes half the row, at the height of the taller, and a label too long for its half wraps inside it.
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = 12.dp)) {
                Fencer.entries.forEach { fencer ->
                    val name = fencer.deductName
                    Control(fencer.deductText, name, modifier = Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = name }) {
                        onAction(RefereeAction.DeductPoint(fencer))
                    }
                }
            }
            // Unavailable while the bout timer runs: an injury halts the bout first.
            Control(INJURY_BREAK_TITLE, START_INJURY_BREAK_NAME, enabled = bout.injuryBreakCanBeStarted, modifier = Modifier.fillMaxWidth().semantics { contentDescription = START_INJURY_BREAK_NAME }, onClick = onInjuryBreak)
            if (log.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Control("Share", SHARE_POINT_LOG_NAME) {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, bout.shareText())
                        context.startActivity(Intent.createChooser(send, null))
                    }
                }
            }
        }
    }
}

@Composable
private fun Timer(bout: BoutState, onAction: (RefereeAction) -> Unit) {
    val reading = bout.reading(bout.timeRemaining)
    val running = bout.timerRunning
    // A judge's device takes no tap on the bout timer, so it gets no correction either.
    val corrects = bout.timerCorrectionOffered && !LocalJudging.current
    Column(
        // clickable comes before the padding so the whole bar is the tap target.
        Modifier
            .fillMaxWidth()
            .togglesTimer(bout, LocalJudging.current, onAction)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Inside the timer's tap target, so it adds no dead strip between the halves and the timer.
        if (bout.inLastExchange) {
            BasicText(
                text = LAST_EXCHANGE_NAME,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = TextStyle(color = palette.lastExchange, fontSize = 24.sp, fontWeight = FontWeight.Bold),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (corrects) {
                Control("−5", "Take 5 seconds off", enabled = bout.timerCanBeCorrected(add = false), modifier = Modifier.semantics { contentDescription = TIMER_DOWN_NAME }) {
                    onAction(RefereeAction.CorrectTimer(add = false))
                }
            }
            BasicText(
                text = reading,
                // Live only while paused, where the reading changes by a correction alone, so a running one is not read out every second.
                modifier = Modifier.weight(1f).semantics {
                    contentDescription = bout.timerName
                    if (corrects) liveRegion = LiveRegionMode.Polite
                },
                // Dimmed while paused: the reading alone takes up to a second to show a start.
                style = TextStyle(
                    color = if (running) palette.text else palette.disabled,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                    textAlign = TextAlign.Center,
                ),
            )
            if (corrects) {
                Control("+5", "Add 5 seconds", enabled = bout.timerCanBeCorrected(add = true), modifier = Modifier.semantics { contentDescription = TIMER_UP_NAME }) {
                    onAction(RefereeAction.CorrectTimer(add = true))
                }
            }
        }
        bout.exchangeCountText?.let { ExchangeCount(it) }
    }
}

/**
 * "Exchanges 3 of 8" under an exchange limit: read on focus only, as each exchange is already announced with the score.
 * A node of its own, so the bout timer's name does not hide it and the paused reading's live region does not say it.
 */
@Composable
private fun ExchangeCount(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).semantics(mergeDescendants = true) {},
        style = dialogText.copy(textAlign = TextAlign.Center),
    )
}

/** A tap starts and pauses the bout timer. Once the bout has ended at the point cap a paused bout timer offers no start, and is announced as unavailable. */
private fun Modifier.togglesTimer(bout: BoutState, judging: Boolean, onAction: (RefereeAction) -> Unit): Modifier =
    clickable(enabled = !judging && (bout.timerRunning || bout.timerCanBeStarted), onClickLabel = if (bout.timerRunning) PAUSE_TIMER_NAME else "Start the bout timer") {
        onAction(RefereeAction.ToggleTimer)
    }

/**
 * The line under the bout timer: each judge holding a place, by name, or else by number, a gone one as "Judge 2 gone" in
 * the "Last exchange" colour, each judge asking to join by their name and code, then, with a judge connected, the calls the connected judges sent for the exchange in progress. The
 * judges' hits stay hidden until Confirm: the referee's call breaks a tie, and is the referee's own. Below the bout timer
 * and part of its tap target, so it adds no dead strip; with the bout timer off it takes no tap.
 */
@Composable
private fun JudgesLine(bout: BoutState, judges: JudgeList<*>, onAction: (RefereeAction) -> Unit) {
    val connected = bout.judges.size
    val gone = SpanStyle(color = palette.lastExchange)
    val text = buildAnnotatedString {
        judges.places.forEach { (number, place) ->
            if (length > 0) append(" · ")
            if (place.device == null) withStyle(gone) { append("${place.shownAs(number)} gone") } else append(place.shownAs(number))
        }
        judges.waiting.forEach {
            if (length > 0) append(" · ")
            append(it.asking)
        }
        if (connected > 0) append(" · Calls: ${bout.calls.size} of $connected ${if (connected == 1) "judge" else "judges"}")
    }
    BasicText(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (bout.settings.timerOn) Modifier.togglesTimer(bout, judging = false, onAction) else Modifier)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = dialogText.copy(textAlign = TextAlign.Center),
    )
}

/**
 * The fencer's half: the score and, under a ruleset with hits, a zone per hit value below it, stacked in the ruleset's
 * order. [outside] is its edge of the display. It puts its score area's width in [scoreWidths], and its score fits the narrowest.
 */
@Composable
private fun RowScope.Half(
    fencer: Fencer,
    outside: WindowInsetsSides,
    bout: BoutState,
    flash: Signal?,
    scoreWidths: MutableMap<Fencer, Int>,
    onAction: (RefereeAction) -> Unit,
) {
    val score = scoreText(bout.score(fencer))
    val measurer = rememberTextMeasurer()
    val judging = LocalJudging.current
    // A judge's device shows zones only where the judge's call counts, and a spectator's none.
    val hits = if (judging && !bout.judgesCall || LocalSpectating.current) emptyList() else bout.settings.ruleset.hits
    val name = bout.names[fencer]
    // The height of the double control, from its padding, minimum height and text in DoubleControl, at the referee's font size.
    val doubleControlHeight = 8.dp + maxOf(40.dp, with(LocalDensity.current) { 24.sp.toDp() })
    // More than half the double control's width, "Double 10" at the referee's font size, less the score area's padding.
    val doubleControlHalfWidth = with(LocalDensity.current) { 48.sp.toDp() }
    // More than the warning control's width, "Warning 10", about 5 times its 18sp at the referee's font size, and its padding,
    // less the score area's padding. From 18sp, not a larger size: Android scales large sizes up less at a large font size.
    val warningControlWidth = with(LocalDensity.current) { 18.sp.toDp() } * 5.2f + 8.dp
    val warningsOn = bout.settings.warningsOn
    // In a wide score area the name keeps this far from the divider and from the outer edge, clear of the double and warning
    // controls. With warnings off it keeps as far from both, so it stays centred.
    val dividerRoom = if (bout.settings.doublesOn) doubleControlHalfWidth else 0.dp
    val outerRoom = if (warningsOn) warningControlWidth else dividerRoom
    val (startRoom, endRoom) = if (outside == WindowInsetsSides.Start) outerRoom to dividerRoom else dividerRoom to outerRoom
    val palette = palette
    // Under hit points a deduction takes a hit point.
    val deduct = "Deduct ${bout.settings.ruleset.deductedName} from ${fencer.label}"
    Column(Modifier.weight(1f).fillMaxHeight().background(palette.half(fencer)).flash(palette.lit(fencer).takeIf { flash?.fencer == fencer })) {
        // The tap and hold are outside the padding so the whole score area is their target.
        TapAndHold(
            tap = "Award a point to ${fencer.label}".takeIf { !judging && bout.pointCanBeAwarded(fencer) },
            hold = deduct.takeIf { !judging && bout.pointCanBeDeducted(fencer) },
            onHold = { onAction(RefereeAction.DeductPoint(fencer)) },
            onTap = { onAction(RefereeAction.AwardPoint(fencer)) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            properties = { traversalIndex = 1f },
        ) {
            BoxWithConstraints(
                Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp).onSizeChanged { scoreWidths[fencer] = it.width },
                contentAlignment = Alignment.Center,
            ) {
                val density = LocalDensity.current
                val scoreWidth = scoreWidths.values.minOrNull()?.let { with(density) { it.toDp() } } ?: maxWidth
                // From the narrower area, so both halves agree, also where the height falls between their widths.
                val tall = maxHeight > scoreWidth
                // A score taller than wide fills the width, up to the divider, so it shrinks about its centre to clear the
                // double and warning controls, and comes no nearer Confirm. A wider one is narrower than its half and centred, clear of them.
                // The score area's own padding already gives 16dp of the room. The warning control is as tall as the double control.
                val doubleRoom = if ((bout.settings.doublesOn || warningsOn) && tall) doubleControlHeight - 16.dp else 0.dp
                // The score comes first (#117): the names keep the referee's font size while the score can still be 24sp, as
                // large as them, and otherwise shrink, down to 8sp, until it can. Both halves have the same height and names, so
                // both names are one size. A tall area holds the name's line twice, above and below the score. Measured on the
                // names themselves, as a name in another script can take a font with taller lines.
                val nameSize = remember(constraints.maxHeight, doubleRoom, tall, density, bout.names) {
                    fun lineHeight(text: String, size: TextUnit) =
                        measurer.measure(text, TextStyle(fontSize = size, fontWeight = FontWeight.Bold), softWrap = false, maxLines = 1).size.height
                    val names = Fencer.entries.joinToString(" ") { bout.names[it] ?: it.label }
                    val room = constraints.maxHeight - 2 * with(density) { doubleRoom.roundToPx() } - lineHeight(score, 24.sp)
                    (24 downTo 8).map { it.sp }.firstOrNull { (if (tall) 2 else 1) * lineHeight(names, it) <= room } ?: 8.sp
                }
                // Auto-size steps in pixels from its least size. The steps of before #117, 8sp apart from 24sp under the name
                // line, go on down to the smallest above 0, so a score with room is as large as before at every font scale, and
                // one without shrinks as far as the height needs and is never clipped.
                val scoreLeast = with(density) {
                    val step = 8.sp.toPx()
                    val base = 24.sp.toPx()
                    (base - step * floor((base - 0.5f) / step)).toSp()
                }
                val nameStyle = TextStyle(color = palette.onHalf(fencer), fontSize = nameSize, fontWeight = FontWeight.Bold)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    // On one line above the score. It clears the double and warning controls, which it would otherwise meet at
                    // the top: below them in a tall score area, and beside them in a wide one, which has no height to spare.
                    // A fencer with no name shows the word Red or Blue there (#115), so more than colour tells the halves
                    // apart. The word is not a name: the score's description already says the colour, so it is not read.
                    BasicText(
                        text = name ?: fencer.label,
                        modifier = Modifier
                            .padding(
                                top = doubleRoom,
                                start = if (!tall) startRoom else 0.dp,
                                end = if (!tall) endRoom else 0.dp,
                            )
                            .then(if (name == null) Modifier.clearAndSetSemantics {} else Modifier),
                        style = nameStyle,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // Seen on the Compose BOM 2026.11.01 (#120): a score whose room changed kept its old size until its digits
                    // changed. So a new score text for each room it can have: the area, the name line, Double's room and the
                    // narrower score area.
                    key(this@BoxWithConstraints.maxWidth, this@BoxWithConstraints.maxHeight, bout.names, nameSize, doubleRoom, scoreWidth) {
                        BasicText(
                            text = score,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .widthIn(max = scoreWidth)
                                .semantics { contentDescription = "${fencer.label} $score" },
                            style = TextStyle(color = palette.onHalf(fencer), fontWeight = FontWeight.Bold),
                            // Without wrapping, a score wider than the half counts as overflow, so auto-size shrinks it to the width.
                            // It shrinks as far as the height left needs, as in landscape on a phone at a large font size, where
                            // the name and the zones leave little (scoreLeast).
                            softWrap = false,
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(minFontSize = scoreLeast, maxFontSize = 400.sp, stepSize = 8.sp),
                        )
                    }
                    // As much room below the score as the name takes above it, so in a tall score area the score shrinks
                    // about its centre and comes no nearer Confirm.
                    if (tall) BasicText(text = "", modifier = Modifier.padding(bottom = doubleRoom), style = nameStyle)
                }
            }
        }
        if (hits.isNotEmpty()) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    // Clear of a cutout or the navigation bar on the display's edge; the divider side needs no inset.
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(outside))
                    // After both score areas and Confirm, each half's zones together (ThemedScreen).
                    .semantics {
                        isTraversalGroup = true
                        traversalIndex = 3f
                    },
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val deductOffered = deduct.takeIf { bout.pointCanBeDeducted(fencer) }
                hits.forEach { Zone(fencer, it, lit = bout.hits[fencer] == it, bout.hitsCanBeEntered, deductOffered, onAction) }
            }
        }
    }
}

/**
 * The tap and hold of a half or a zone, around its [content]. A screen reader is offered the [tap] and the [hold] by those
 * names, and not offered one that is null, which the bout rules then ignore; with neither, the control is unavailable. A
 * tap and a hold otherwise work as before whatever is offered: without [onHold], a hold is a tap.
 */
@Composable
private fun TapAndHold(
    tap: String?,
    hold: String?,
    onHold: (() -> Unit)?,
    onTap: () -> Unit,
    modifier: Modifier,
    properties: SemanticsPropertyReceiver.() -> Unit,
    content: @Composable () -> Unit,
) {
    val presses = remember { MutableInteractionSource() }
    Box(
        modifier
            .semantics(mergeDescendants = true) {
                properties()
                if (tap != null) {
                    onClick(tap) {
                        onTap()
                        true
                    }
                }
                if (hold != null) {
                    onLongClick(hold) {
                        onHold?.invoke()
                        true
                    }
                }
                if (tap == null && hold == null) disabled()
            }
            // Over the content, as combinedClickable's own would be.
            .indication(presses, LocalIndication.current),
        contentAlignment = Alignment.Center,
    ) {
        // combinedClickable always offers its tap and its hold to a screen reader, so it sits behind the content with
        // its semantics cleared, and the box above offers what the bout rules take. The content takes no touch.
        Box(
            Modifier
                .matchParentSize()
                .clearAndSetSemantics {}
                // The deduction signal is the referee's feedback; a long-press buzz before it would blur its pulses.
                .combinedClickable(presses, null, enabled = tap != null || hold != null, onLongClick = onHold, hapticFeedbackEnabled = false, onClick = onTap),
        )
        content()
    }
}

/**
 * One zone of a half: a tap enters that hit for the fencer, or clears it when it is lit, while [hitsCanBeEntered]. A hold
 * deducts a point, named by [deduct], on the referee's device alone, and null when the fencer has none to deduct.
 */
@Composable
private fun ColumnScope.Zone(fencer: Fencer, hit: Int, lit: Boolean, hitsCanBeEntered: Boolean, deduct: String?, onAction: (RefereeAction) -> Unit) {
    val judging = LocalJudging.current
    TapAndHold(
        tap = (if (lit) "Clear ${fencer.label}'s hit of $hit" else "Enter a hit of $hit for ${fencer.label}").takeIf { hitsCanBeEntered },
        hold = deduct.takeUnless { judging },
        // On a judge's device a hold is a tap.
        onHold = if (judging) null else ({ onAction(RefereeAction.DeductPoint(fencer)) }),
        onTap = { onAction(RefereeAction.EnterHit(fencer, hit)) },
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(if (lit) palette.lit(fencer) else palette.surface)
            .outline(palette),
        properties = {
            contentDescription = "${fencer.label} hit $hit"
            selected = lit
        },
    ) {
        BasicText(
            text = hit.toString(),
            style = TextStyle(color = if (lit) palette.onLit else palette.colour(fencer), fontWeight = FontWeight.Bold),
            softWrap = false,
            maxLines = 1,
            // 48sp where the zone has room for it, smaller in a short zone, as in landscape on a phone.
            autoSize = TextAutoSize.StepBased(maxFontSize = 48.sp),
        )
    }
}

/**
 * Ends the exchange whose hits are entered, or on a judge's device sends the judge's call, after which it reads "Sent" and
 * takes no tap: [sent]. Larger than the other controls: it is tapped every exchange.
 */
@Composable
private fun ConfirmExchange(hits: Map<Fencer, Int>, sent: Boolean, onAction: (RefereeAction) -> Unit, modifier: Modifier) {
    val confirm = if (LocalJudging.current) SEND_THE_CALL else CONFIRM_THE_EXCHANGE
    BasicText(
        text = if (sent) SENT else "Confirm",
        modifier = modifier
            .background(palette.surface)
            .outline(palette)
            .clickable(enabled = !sent, onClickLabel = confirm, role = Role.Button) { onAction(RefereeAction.ConfirmExchange) }
            // In the name, not only the hint, which a screen reader can be set to skip.
            .semantics { contentDescription = "${if (sent) SENT else confirm}: ${hits.hitsText()}" }
            .padding(horizontal = 16.dp, vertical = 24.dp),
        style = TextStyle(color = palette.text, fontSize = 24.sp, fontWeight = FontWeight.Bold),
    )
}

/** Records a double while [canBeRecorded], and shows the bout's count of doubles. */
@Composable
private fun DoubleControl(doubles: Int, canBeRecorded: Boolean, onAction: (RefereeAction) -> Unit, modifier: Modifier) {
    val offered = !LocalJudging.current && canBeRecorded
    BasicText(
        text = "Double $doubles",
        modifier = modifier
            // Below the status bar or a cutout, as the scores are.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .background(palette.surface)
            .outline(palette)
            .clickable(enabled = offered, onClickLabel = "Record a double", role = Role.Button) { onAction(RefereeAction.RecordDouble) }
            // In the name, not only the hint, which a screen reader can be set to skip.
            .semantics { contentDescription = if (offered) "Double $doubles, record a double" else "Double $doubles" }
            // Half reserves room for this height above the scores: change both together. No taller than a tap target needs: in landscape on a phone, Confirm sits just below it.
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .wrapContentHeight(),
        style = TextStyle(color = palette.text, fontSize = 18.sp, textAlign = TextAlign.Center, fontFeatureSettings = "tnum"),
    )
}

/** Records a warning for the fencer, and shows the fencer's count of warnings. Styled as [DoubleControl], whose row it shares. [outside] is its half's edge of the display. */
@Composable
private fun WarningControl(fencer: Fencer, warnings: Int, outside: WindowInsetsSides, onAction: (RefereeAction) -> Unit, modifier: Modifier) {
    val judging = LocalJudging.current
    BasicText(
        text = "Warning $warnings",
        modifier = modifier
            // Below the status bar or a cutout, and clear of one on its half's edge, as the scores are.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + outside))
            .background(palette.surface)
            .outline(palette)
            .clickable(enabled = !judging, onClickLabel = "Record a warning for ${fencer.label}", role = Role.Button) { onAction(RefereeAction.RecordWarning(fencer)) }
            // In the name, not only the hint, which a screen reader can be set to skip.
            .semantics { contentDescription = "${fencer.label} warning $warnings" + if (judging) "" else ", record a warning for ${fencer.label}" }
            // Half reserves room for this size beside and above the scores: change both together.
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .wrapContentHeight(),
        style = TextStyle(color = palette.text, textAlign = TextAlign.Center, fontFeatureSettings = "tnum"),
        softWrap = false,
        maxLines = 1,
        // 18sp, as Double, where the row has room for it.
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 18.sp, stepSize = 1.sp),
    )
}
