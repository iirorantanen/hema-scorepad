package io.github.iirorantanen.hemascorepad

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.iirorantanen.hemascorepad.bout.ADD_FENCER
import io.github.iirorantanen.hemascorepad.bout.ADD_HIT_VALUE
import io.github.iirorantanen.hemascorepad.bout.ADD_SHARED_POOL
import io.github.iirorantanen.hemascorepad.bout.ADD_SHARED_RULESET
import io.github.iirorantanen.hemascorepad.bout.ADD_SHARED_RULESET_NAME
import io.github.iirorantanen.hemascorepad.bout.ADD_SHARED_TABLE_ORDER
import io.github.iirorantanen.hemascorepad.bout.ADD_SHARED_TABLE_ORDER_NAME
import io.github.iirorantanen.hemascorepad.bout.AS_TEXT
import io.github.iirorantanen.hemascorepad.bout.AS_TEXT_NAME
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
import io.github.iirorantanen.hemascorepad.bout.DELETE_ALL_RESULTS
import io.github.iirorantanen.hemascorepad.bout.DELETE_ALL_RESULTS_NAME
import io.github.iirorantanen.hemascorepad.bout.DELETE_RULESET
import io.github.iirorantanen.hemascorepad.bout.DELETE_SCORE_NAME
import io.github.iirorantanen.hemascorepad.bout.DELETE_TABLE_ORDER
import io.github.iirorantanen.hemascorepad.bout.DIFFERENT_RELEASE_TEXT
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
import io.github.iirorantanen.hemascorepad.bout.JOIN_AGAIN
import io.github.iirorantanen.hemascorepad.bout.JOIN_A_TOURNAMENT
import io.github.iirorantanen.hemascorepad.bout.JOIN_A_TOURNAMENT_NAME
import io.github.iirorantanen.hemascorepad.bout.JUDGES_FULL_LINE
import io.github.iirorantanen.hemascorepad.bout.JUDGE_A_BOUT
import io.github.iirorantanen.hemascorepad.bout.JUDGE_A_BOUT_NAME
import io.github.iirorantanen.hemascorepad.bout.JoinedScoreboards
import io.github.iirorantanen.hemascorepad.bout.JoinedTournament
import io.github.iirorantanen.hemascorepad.bout.JudgeList
import io.github.iirorantanen.hemascorepad.bout.KEEP_NAMES
import io.github.iirorantanen.hemascorepad.bout.KEEP_POOL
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
import io.github.iirorantanen.hemascorepad.bout.PasteText
import io.github.iirorantanen.hemascorepad.bout.Placing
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
import io.github.iirorantanen.hemascorepad.bout.Ruleset
import io.github.iirorantanen.hemascorepad.bout.SAVE_NAMES
import io.github.iirorantanen.hemascorepad.bout.SAVE_RULESET
import io.github.iirorantanen.hemascorepad.bout.SAVE_TABLE_ORDER
import io.github.iirorantanen.hemascorepad.bout.SCOREBOARDS_CAN_JOIN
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
import io.github.iirorantanen.hemascorepad.bout.START_ELIMINATION
import io.github.iirorantanen.hemascorepad.bout.START_ELIMINATION_NAME
import io.github.iirorantanen.hemascorepad.bout.START_EXTRA_TIME
import io.github.iirorantanen.hemascorepad.bout.START_TIMER
import io.github.iirorantanen.hemascorepad.bout.STOP_TIMER_LABEL
import io.github.iirorantanen.hemascorepad.bout.STOP_TIMER_NAME
import io.github.iirorantanen.hemascorepad.bout.SWAP_NAME
import io.github.iirorantanen.hemascorepad.bout.Settings
import io.github.iirorantanen.hemascorepad.bout.SharedPoolReading
import io.github.iirorantanen.hemascorepad.bout.SharedRulesetReading
import io.github.iirorantanen.hemascorepad.bout.SharedTableOrderReading
import io.github.iirorantanen.hemascorepad.bout.Signal
import io.github.iirorantanen.hemascorepad.bout.TABLE_ORDER_NAME
import io.github.iirorantanen.hemascorepad.bout.TABLE_ORDER_NAME_FIELD
import io.github.iirorantanen.hemascorepad.bout.TABLE_POINTS
import io.github.iirorantanen.hemascorepad.bout.TAKE_BACK
import io.github.iirorantanen.hemascorepad.bout.THEN_BY_NAME
import io.github.iirorantanen.hemascorepad.bout.TIMER_DOWN_NAME
import io.github.iirorantanen.hemascorepad.bout.TIMER_TITLE
import io.github.iirorantanen.hemascorepad.bout.TIMER_UP_NAME
import io.github.iirorantanen.hemascorepad.bout.TOURNAMENT_VIEW
import io.github.iirorantanen.hemascorepad.bout.TableKey
import io.github.iirorantanen.hemascorepad.bout.TableOrder
import io.github.iirorantanen.hemascorepad.bout.TableOutcome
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
import io.github.iirorantanen.hemascorepad.bout.WithdrawEntry
import io.github.iirorantanen.hemascorepad.bout.YOUR_ROLE
import io.github.iirorantanen.hemascorepad.bout.addHit
import io.github.iirorantanen.hemascorepad.bout.addProblem
import io.github.iirorantanen.hemascorepad.bout.addSharedPoolName
import io.github.iirorantanen.hemascorepad.bout.asking
import io.github.iirorantanen.hemascorepad.bout.boutText
import io.github.iirorantanen.hemascorepad.bout.canAdd
import io.github.iirorantanen.hemascorepad.bout.canBeJoined
import io.github.iirorantanen.hemascorepad.bout.countTexts
import io.github.iirorantanen.hemascorepad.bout.deductName
import io.github.iirorantanen.hemascorepad.bout.deductText
import io.github.iirorantanen.hemascorepad.bout.deductedName
import io.github.iirorantanen.hemascorepad.bout.deleteDescription
import io.github.iirorantanen.hemascorepad.bout.deleteResultsText
import io.github.iirorantanen.hemascorepad.bout.deleteScoreText
import io.github.iirorantanen.hemascorepad.bout.differenceText
import io.github.iirorantanen.hemascorepad.bout.doubleLimitDescription
import io.github.iirorantanen.hemascorepad.bout.doubleLimitText
import io.github.iirorantanen.hemascorepad.bout.doublePointsName
import io.github.iirorantanen.hemascorepad.bout.doublePointsStepName
import io.github.iirorantanen.hemascorepad.bout.doublePointsText
import io.github.iirorantanen.hemascorepad.bout.doublesSaid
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
import io.github.iirorantanen.hemascorepad.bout.fencerNameFieldName
import io.github.iirorantanen.hemascorepad.bout.formatText
import io.github.iirorantanen.hemascorepad.bout.handBackName
import io.github.iirorantanen.hemascorepad.bout.handOverName
import io.github.iirorantanen.hemascorepad.bout.hitStepName
import io.github.iirorantanen.hemascorepad.bout.hitsText
import io.github.iirorantanen.hemascorepad.bout.isolatedName
import io.github.iirorantanen.hemascorepad.bout.joinAgainName
import io.github.iirorantanen.hemascorepad.bout.joinScoreboardName
import io.github.iirorantanen.hemascorepad.bout.joinedText
import io.github.iirorantanen.hemascorepad.bout.joinedTournamentText
import io.github.iirorantanen.hemascorepad.bout.label
import io.github.iirorantanen.hemascorepad.bout.lastExchangeDescription
import io.github.iirorantanen.hemascorepad.bout.lastExchangeText
import io.github.iirorantanen.hemascorepad.bout.listedAs
import io.github.iirorantanen.hemascorepad.bout.losingScoreDescription
import io.github.iirorantanen.hemascorepad.bout.losingScoreText
import io.github.iirorantanen.hemascorepad.bout.nameFieldName
import io.github.iirorantanen.hemascorepad.bout.nameText
import io.github.iirorantanen.hemascorepad.bout.newDescription
import io.github.iirorantanen.hemascorepad.bout.noVibrationNote
import io.github.iirorantanen.hemascorepad.bout.notCountedDescription
import io.github.iirorantanen.hemascorepad.bout.notCountedText
import io.github.iirorantanen.hemascorepad.bout.noteText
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
import io.github.iirorantanen.hemascorepad.bout.scoreboardText
import io.github.iirorantanen.hemascorepad.bout.scoresSentText
import io.github.iirorantanen.hemascorepad.bout.seededText
import io.github.iirorantanen.hemascorepad.bout.shareDescription
import io.github.iirorantanen.hemascorepad.bout.shareText
import io.github.iirorantanen.hemascorepad.bout.sharedText
import io.github.iirorantanen.hemascorepad.bout.shownAs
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
import io.github.iirorantanen.hemascorepad.bout.tableHeads
import io.github.iirorantanen.hemascorepad.bout.tablePointsSaid
import io.github.iirorantanen.hemascorepad.bout.tablePointsText
import io.github.iirorantanen.hemascorepad.bout.takeBackName
import io.github.iirorantanen.hemascorepad.bout.thenByDescription
import io.github.iirorantanen.hemascorepad.bout.timerName
import io.github.iirorantanen.hemascorepad.bout.volumeButtonsScore
import io.github.iirorantanen.hemascorepad.bout.waitText
import io.github.iirorantanen.hemascorepad.bout.warningCostDescription
import io.github.iirorantanen.hemascorepad.bout.warningCostText
import io.github.iirorantanen.hemascorepad.bout.warningLimitAcrossBoutsDescription
import io.github.iirorantanen.hemascorepad.bout.warningLimitAcrossBoutsText
import io.github.iirorantanen.hemascorepad.bout.warningLimitChoiceDescription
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
import kotlin.math.floor
import kotlin.math.pow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import io.github.iirorantanen.hemascorepad.bout.Role as BoutRole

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

/** The version of the scoreboard the Screen runs in. Dialogs take it from the screen that opens them. */
private val LocalPlatform = staticCompositionLocalOf<Platform> { error("The Screen provides the platform") }
private val platform: Platform @Composable get() = LocalPlatform.current

/** Covers what is drawn with [colour] while it is not null. Drawing only, so a tap during a flash counts as without one. */
private fun Modifier.flash(colour: Color?) = drawWithContent {
    drawContent()
    if (colour != null) drawRect(colour)
}

/**
 * True on a judge's device while it follows a scoreboard, and in the spectator window: a half, the bout
 * timer, Double and Warning take no tap.
 */
private val LocalJudging = staticCompositionLocalOf { false }

/**
 * True for a spectator's display, beside [LocalJudging]: on a spectator's device while it follows a scoreboard, and in the
 * spectator window, which is not a spectator but shows the bout as one does. No zone shows either.
 */
private val LocalSpectating = staticCompositionLocalOf { false }

/** True in the spectator window, beside [LocalSpectating]: the main window, or the phone's own display, alone announces to a screen reader. */
private val LocalSpectatorWindow = staticCompositionLocalOf { false }

/**
 * Draws the bout and the [flash] showing, and turns taps into referee actions. Holds no scoring rules. While this device
 * judges a scoreboard, it draws that scoreboard's bout instead, with no flash and no settings, where only the zones and
 * Confirm, which make the judge's call, and Swap take a tap. While it follows one as a spectator, nothing takes a tap but
 * Join again and Leave once disconnected, and between a tournament's bouts it draws the tournament view. The [platform] is the version of the scoreboard this runs in, and [judges] its
 * link to judges and spectators, or null where it has none. In the [spectatorWindow], it draws this
 * scoreboard's own bout as a spectator's display does, with the "On deck" line, and between a tournament's bouts the
 * tournament view. On a TV the list of Follow a bout takes the place of this device's own bout.
 */
@Composable
fun <D> Screen(bout: BoutState, flash: Signal?, announcement: String, onAction: (RefereeAction) -> Unit, results: KeptResults, pool: PoolControl, judges: Link<D>?, timer: TimerControl, platform: Platform, spectatorWindow: Boolean = false) {
    // shortcut: the settings offer no theme until Deluxe can be bought (#144), so a saved one is ignored; read bout.settings.theme with #77.
    val theme = Theme.STANDARD
    platform.SystemBars(light = theme == Theme.LIGHT)
    val judging = judges?.judging.takeUnless { spectatorWindow }
    CompositionLocalProvider(LocalPlatform provides platform, LocalPalette provides theme.palette, LocalJudging provides (judging != null || spectatorWindow), LocalSpectating provides (judging?.spectating == true || spectatorWindow), LocalSpectatorWindow provides spectatorWindow) {
        val tournament = pool.tournament
        if (spectatorWindow && tournament != null && bout.showsTournamentView(tournament)) {
            FittedView(tournament, pool.viewLines, Modifier.fillMaxSize().background(palette.surface).safeDrawingPadding(), scrolls = false)
        } else if (spectatorWindow) {
            // No flash, a signal for the referee, and no announcement, which the main window alone makes.
            ThemedScreen<D>(bout, null, "", {}, results, pool, null, timer)
        } else if (platform.onTv && judges != null && judging == null) {
            TvStart(judges)
        } else if (judges == null || judging == null) {
            ThemedScreen(bout, flash, announcement, onAction, results, pool, judges, timer)
        } else if (judging.filming) {
            platform.FilmABout(judging, judges)
        } else if (judging.showsTournamentView) {
            FollowedView(judging, judges)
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
            ThemedScreen(judged, null, "", onJudgeAction, results, pool, judges, timer)
        }
    }
}

@Composable
private fun <D> ThemedScreen(bout: BoutState, flash: Signal?, announcement: String, onAction: (RefereeAction) -> Unit, results: KeptResults, pool: PoolControl, judges: Link<D>?, timer: TimerControl) {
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
    // The role chosen for a start and for Add shared pool, none at first, here for the same reason.
    var role by rememberSaveable { mutableStateOf<BoutRole?>(null) }
    // The count going on to the elimination, 8 at first, here for the same reason.
    var goingOn by rememberSaveable { mutableStateOf(8) }
    // The elimination's format, single at first, here for the same reason.
    var doubleElimination by rememberSaveable { mutableStateOf(FORMAT_CHOICES.first()) }
    // Whether a single elimination has a bronze match, on at first, here for the same reason.
    var bronzeMatch by rememberSaveable { mutableStateOf(BRONZE_MATCH_AT_FIRST) }
    var rulesetEditing by rememberSaveable(stateSaver = rulesetEditingSaver) { mutableStateOf<RulesetEditing?>(null) }
    var addingSharedRuleset by rememberSaveable { mutableStateOf(false) }
    // While its list of scoreboards is open: Judge a bout, Follow a bout or Film a bout.
    var findingAs by rememberSaveable { mutableStateOf<Joining?>(null) }
    // The question of Next bout or of Record score in the control bar, while it is open.
    var askingNext by rememberSaveable(stateSaver = questionSaver) { mutableStateOf<Question?>(null) }
    // Next bout and Record score in the control bar are dimmed while the elimination bout on the scoreboard needs a winner.
    val winnerKnown = pool.needsWinnerText == null
    val judging = judges?.judging
    // A spectator's display: a spectator's device, or the spectator window, which has no judging.
    val spectating = LocalSpectating.current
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
            // A spectator's display shows no hits entered and not confirmed.
            if (!spectating && (bout.hits.isNotEmpty() || judgeCalls)) {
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
        if (bout.settings.timerOn) Timer(bout, onAction) else bout.exchangeCountText?.let { LineBelowReading(it, Modifier.padding(8.dp)) }
        // One line, so a long one is cut rather than taking height from the halves. While following, the referee's line alone.
        (if (judging == null) pool.onDeckText else judging.onDeck)?.let {
            BasicText(
                text = it,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                style = dialogText.copy(textAlign = TextAlign.Center),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (judging == null && judges != null && (judges.judges.places.isNotEmpty() || judges.judges.waiting.isNotEmpty()) && bout.judgesCall) JudgesLine(bout, judges.judges, onAction)
        // A spectator's display shows the line only while it does not follow the scoreboard.
        if (judges != null && judging != null && (!judging.spectating || judging.disconnected)) JoinedLine(judging, judges)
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
            // A judge's device holds Swap alone, which swaps only its own display, and a spectator's display nothing.
            if (judging == null && !spectating) {
                Control("Undo", UNDO_NAME, outlined = false) { onAction(RefereeAction.Undo) }
                Control("Log", SHOW_POINT_LOG_NAME, outlined = false) { showLog = true }
            }
            if (!spectating) Control("Swap", SWAP_NAME, outlined = false) { onAction(RefereeAction.SwapSides) }
            if (judging == null && !spectating) {
                Control(NEW_BOUT_TEXT, NEW_BOUT_NAME, outlined = false) { showNewBoutConfirmation = true }
                pool.nextBoutName?.let { Control(NEXT_BOUT_TEXT, it, enabled = winnerKnown, outlined = false) { askingNext = Question.NextBout } }
                pool.recordScoreName?.let { Control(RECORD_SCORE_TEXT, it, enabled = winnerKnown, outlined = false) { askingNext = Question.RecordScore } }
                // A glyph, not the word, so five controls fit in one row: measured on 2026-11-30 at 320dp up to
                // font scale 1.0 and at 411dp up to 1.5, portrait.
                Control("⚙", OPEN_SETTINGS_NAME, outlined = false, modifier = Modifier.semantics { contentDescription = "Settings" }) { showSettings = true }
            }
        }
    }
    if (judging != null || spectating) return
    val volumeButtonsScore = bout.volumeButtonsScore
    if (showLog) {
        PointLog(bout, volumeButtonsScore, onAction, onStartTimer = {
            showLog = false
            timer.onStart()
        }) { showLog = false }
    }
    timer.passed?.let { TimerDialog(it, volumeButtonsScore, timer.onStop) }
    if (showSettings) {
        // The licences, the privacy text, the manual, Results, the pool, the ruleset editor and Add shared ruleset open in place of the settings, and closing them returns to the settings.
        val text = settingsText
        val editing = rulesetEditing
        val joining = findingAs
        when {
            text != null -> SettingsTextDialog(text, volumeButtonsScore) { settingsText = null }
            showResults -> ResultsDialog(results, volumeButtonsScore) { showResults = false }
            // A bout opened from the pool shows on the scoreboard.
            showPool -> PoolDialog(bout, pool, judges, poolNames, { poolNames = it }, poolCount, { poolCount = it }, role, { role = it }, goingOn, { goingOn = it }, doubleElimination, { doubleElimination = it }, bronzeMatch, { bronzeMatch = it }, volumeButtonsScore, onOpened = {
                showPool = false
                showSettings = false
            }) { showPool = false }
            editing != null -> RulesetEditor(bout, editing, volumeButtonsScore, { rulesetEditing = it }, onAction) { rulesetEditing = null }
            addingSharedRuleset -> PasteDialog(
                ADD_SHARED_RULESET,
                read = { bout.readSharedRuleset(it).let { reading -> reading.line to (reading is SharedRulesetReading.Adds) } },
                volumeButtonsScore,
                onAdd = { onAction(RefereeAction.AddSharedRuleset(it)) },
            ) { addingSharedRuleset = false }
            // Joining shows the scoreboard joined, in place of this device's bout.
            joining != null && judges != null -> FindScoreboard(judges, joining, bout.nextSettings.myName, volumeButtonsScore, onJoined = {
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
fun JoinedLine(judging: Judging, judges: Link<*>, leave: Boolean = true) {
    // On a TV one press of OK joins again.
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).keepsTvFocus(),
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

/** On a TV, puts the remote's highlight on the first control in this group whenever none in it has the focus. */
@Composable
private fun Modifier.keepsTvFocus(): Modifier {
    if (!platform.onTv) return this
    val requester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(focused) { if (!focused) requester.requestFocus() }
    return onFocusChanged { focused = it.hasFocus }.focusRequester(requester).focusGroup()
}

/**
 * A dialog of the scoreboard. On Android it is a window of its own and gets the key events while it is open, so the activity
 * sees no volume button: while [volumeButtonsScore] the dialog keeps them from changing the volume, and they change nothing in the bout.
 * A [wide] one is as wide as its content, where another is no wider than the system has a dialog.
 */
@Composable
private fun ScoreboardDialog(volumeButtonsScore: Boolean, onDismiss: () -> Unit, wide: Boolean = false, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = !wide)) {
        platform.DialogKeys(volumeButtonsScore)
        content()
    }
}

private val dialogTitle @Composable get() = TextStyle(color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
private val dialogText @Composable get() = TextStyle(color = palette.text, fontSize = 18.sp, fontFeatureSettings = "tnum")
private val dialogNote @Composable get() = dialogText.copy(color = palette.dim)

/**
 * The Simple mode switch, the fencers' names, then three groups: Bout, with the ruleset, the bout length, the point cap, the doubles switch, the warnings switch, Results
 * and Pool; Device, with the flash, sound, volume buttons, Clicker, pause and spectator window switches; About. In simple mode, only the switch, the bout
 * length, the point cap and About. Closes on a tap outside or back. While [settingsFixed], as for an open pool, the
 * controls the bout rules then ignore are unavailable: simple mode, those of the ruleset, the bout length, the point cap and
 * doubles, and the names while [namesFixed], as for a pool or elimination bout on the scoreboard. [settingsNote] shows under Bout.
 */
@Composable
private fun <D> SettingsDialog(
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
    judges: Link<D>?,
    onFindScoreboard: (Joining) -> Unit,
    onDismiss: () -> Unit,
) {
    val settings = bout.nextSettings
    val platform = platform
    // Whether Share copied the shared ruleset, where the device has no share sheet, until the settings close or change.
    var rulesetCopied by remember(settings) { mutableStateOf(false) }
    val names = bout.names
    val onChange = { changed: Settings -> onAction(RefereeAction.ChangeSettings(changed)) }
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        // Scrolls in landscape on a phone, where the release number, Licences, Privacy and Manual fall below the display.
        Column(Modifier.fillMaxWidth().background(palette.surface).verticalScroll(rememberScrollState()).padding(16.dp)) {
            BasicText(text = "Settings", style = dialogTitle)
            val open = !settingsFixed
            // Simple mode hides every setting but the bout length, the point cap and About.
            val full = !settings.simpleModeOn
            // Simple mode hides the Spectator window switch, so it closes the window: a full-screen one has no close button.
            Setting(name = SIMPLE_MODE_NAME, on = !full, enabled = open, onSwitch = {
                if (it) platform.spectatorWindowSwitch?.value = false
                onChange(settings.copy(simpleModeOn = it))
            })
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
                        Control("Share", settings.ruleset.shareDescription()) { rulesetCopied = platform.share(settings.ruleset.sharedText()) }
                        Control("Edit", "Edit the ruleset ${settings.ruleset.label}", enabled = open) { onEditRuleset(RulesetEditing(settings.ruleset, settings.ruleset)) }
                    }
                    Control(NEW_RULESET, "Create a ruleset from ${settings.ruleset.label}", enabled = open) {
                        onEditRuleset(RulesetEditing(settings.ruleset.copy(label = ""), replacing = null))
                    }
                    Control(ADD_SHARED_RULESET.title, ADD_SHARED_RULESET_NAME, onClick = onAddSharedRuleset)
                }
                if (rulesetCopied) BasicText(text = SHARED_RULESET_COPIED, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = dialogNote)
            }
            BoutLengthSetting(settings, enabled = open, onChange)
            if (full) {
                // Not fixed by a pool, as the warnings switch is not.
                Setting(name = COUNT_UP_NAME, on = settings.countUpOn, onSwitch = { onChange(settings.copy(countUpOn = it)) })
                BasicText(text = COUNT_UP_NOTE, style = dialogNote)
            }
            PointCapSetting(settings, enabled = open, onChange)
            if (full) {
                Setting(name = "Doubles", on = settings.doublesOn, enabled = open, onSwitch = { onChange(settings.copy(doublesOn = it)) })
                Setting(name = "Warnings", on = settings.warningsOn, onSwitch = { onChange(settings.copy(warningsOn = it)) })
                // Only in a version with the link to judges and spectators: the desktop app has it on Linux, to host only.
                if (judges != null) {
                    // Not fixed by a pool, as the warnings switch is not.
                    BasicText(text = MY_NAME, modifier = Modifier.padding(top = 12.dp), style = dialogText)
                    NameBox(settings.myName, LONGEST_MY_NAME, MY_NAME, enabled = true, Modifier.fillMaxWidth().padding(top = 4.dp)) { onChange(settings.copy(myName = it)) }
                    // The desktop app joins nothing, but its referee's judges see the name.
                    BasicText(text = if (platform.canFollow) "Shown to your judges, and sent to the scoreboard you judge or whose tournament you join." else "Shown to your judges, and sent to the scoreboard you judge.", style = dialogNote)
                    if (bout.judgesCanConnect) Judges(bout, judges)
                    Spectators(bout, judges)
                    // Each opens in place of the settings, as Licences does.
                    if (platform.canFollow) {
                        Control(Joining.JUDGE.title, JUDGE_A_BOUT_NAME, onClick = { onFindScoreboard(Joining.JUDGE) })
                        Control(Joining.FOLLOW.title, FOLLOW_A_BOUT_NAME, onClick = { onFindScoreboard(Joining.FOLLOW) })
                    }
                    // Only on a device with a rear camera.
                    if (platform.canFilm) {
                        Control(Joining.FILM.title, FILM_A_BOUT_NAME, onClick = { onFindScoreboard(Joining.FILM) })
                        BasicText(text = FILM_A_BOUT_LINE, style = dialogNote)
                    }
                }
                // Each opens in place of the settings, as Licences does.
                Control("Results", SHOW_RESULTS_NAME, onClick = onShowResults)
                Control("Pool", OPEN_POOL_NAME, onClick = onShowPool)
                Heading("Device")
                Setting(name = "Flash", on = settings.flashOn, onSwitch = { onChange(settings.copy(flashOn = it)) })
                Setting(name = "Sound", on = settings.soundOn, onSwitch = { onChange(settings.copy(soundOn = it)) })
                if (!platform.vibrates) BasicText(text = noVibrationNote("computer"), style = dialogNote)
                if (platform.volumeButtons) {
                    Setting(name = "Volume buttons", on = settings.volumeButtonsOn, onSwitch = { onChange(settings.copy(volumeButtonsOn = it)) })
                    BasicText(text = "The volume buttons score under a ruleset without hits.", style = dialogNote)
                }
                Setting(name = "Clicker", on = settings.clickerOn, onSwitch = { onChange(settings.copy(clickerOn = it)) })
                BasicText(text = CLICKER_LINE, style = dialogNote)
                Setting(name = PAUSE_TIMER_NAME, on = settings.pauseOn, onSwitch = { onChange(settings.copy(pauseOn = it)) })
                BasicText(text = PAUSE_TIMER_NOTE, style = dialogNote)
                platform.spectatorWindowSwitch?.let { open ->
                    Setting(name = SPECTATOR_WINDOW_NAME, on = open.value, onSwitch = { open.value = it })
                    BasicText(text = platform.spectatorWindowNote, style = dialogNote)
                    if (open.value && platform.noSecondScreen) BasicText(text = "No second screen connected.", style = dialogNote)
                }
            }
            Heading("About")
            // The release number, the version name in app/build.gradle.kts. A test build names its commit instead.
            BasicText(text = platform.release, modifier = Modifier.padding(top = 4.dp), style = dialogNote)
            BasicText(text = MADE_BY_TEXT, modifier = Modifier.padding(top = 4.dp), style = dialogNote)
            // Underlined, not outlined, so it reads apart from the controls; the address shows where nothing opens it.
            val uriHandler = LocalUriHandler.current
            AboutLink.entries.forEach { link ->
                BasicText(
                    text = link.text,
                    // Where no app can open the address, a tap does nothing.
                    modifier = Modifier.clickable(onClickLabel = link.openName) { runCatching { uriHandler.openUri(link.address) } }.padding(vertical = 12.dp),
                    style = dialogText.copy(textDecoration = TextDecoration.Underline),
                )
            }
            // Wraps at a large font size, as the ruleset controls do.
            FlowRow {
                AboutText.entries.forEach { text -> Control(text.title, text.showName) { onShowText(text) } }
            }
        }
    }
}

/**
 * The Judges switch, the scoreboard's number while it is on, the judges holding a place by name and number, each with
 * Remove, the judges asking to join by name and code, each with Accept and Refuse, and why it could not be switched on.
 */
@Composable
private fun <D> Judges(bout: BoutState, judges: Link<D>) {
    var problem by remember { mutableStateOf<String?>(null) }
    val cannotHost = cannotHost(platform.deviceName)
    val start = platform.rememberHosting(cannotHost, { problem = it }) {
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
    (problem ?: cannotHost.takeIf { judges.cannotHost })?.let { BasicText(text = it, style = dialogNote) }
}

/** The Spectators switch, the scoreboard's number while it is on, the count of spectators connected, and why it could not be switched on. */
@Composable
private fun Spectators(bout: BoutState, judges: Link<*>) {
    var problem by remember { mutableStateOf<String?>(null) }
    val cannotHost = cannotHostSpectators(platform.deviceName)
    val start = platform.rememberHosting(cannotHost, { problem = it }) {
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
    (problem ?: cannotHost.takeIf { judges.cannotHost })?.let { BasicText(text = it, style = dialogNote) }
}

/**
 * Scoreboards can join, in Pool while a tournament is open whose elimination has not started: the switch, the scoreboard's
 * number while it is on, each joined scoreboard with Remove, each asking to join with Accept and Refuse, and why it could
 * not be switched on.
 */
@Composable
private fun <D> ScoreboardsCanJoin(bout: BoutState, tournament: Tournament, judges: Link<D>) {
    var problem by remember { mutableStateOf<String?>(null) }
    val cannotHost = cannotHostScoreboards(platform.deviceName)
    val start = platform.rememberHosting(cannotHost, { problem = it }) {
        problem = null
        judges.hostScoreboards(bout)
    }
    val number = judges.number
    Setting(name = SCOREBOARDS_CAN_JOIN, on = judges.scoreboardsOn, onSwitch = { if (it) start() else judges.stopScoreboards() })
    if (judges.scoreboardsOn && number != null) {
        BasicText(text = scoreboardText(number), style = dialogText)
        val joined = judges.scoreboards
        joined.list.places.keys.forEach { place ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = joined.listedAs(place, tournament), modifier = Modifier.weight(1f), style = dialogNote)
                Control("Remove", "Remove ${joined.shownAs(place)}") { judges.removeScoreboard(place) }
            }
        }
        joined.list.waiting.forEach { waiting ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = joined.asking(waiting, tournament), modifier = Modifier.weight(1f), style = dialogNote)
                Control("Accept", "Accept ${joined.askingName(waiting, tournament)}") { judges.acceptScoreboard(waiting) }
                Control("Refuse", "Refuse ${joined.askingName(waiting, tournament)}") { judges.refuseScoreboard(waiting) }
            }
        }
    }
    (problem ?: cannotHost.takeIf { judges.cannotHost })?.let { BasicText(text = it, style = dialogNote) }
}

/**
 * The tournament [joined], in Pool: what this scoreboard waits for, or why it is not connected, then with Join again, and
 * Leave. With a pool, of the [letter], whether its scores arrived follows, or that the tournament takes no more of them.
 */
@Composable
private fun TournamentLine(joined: JoinedTournament, letter: Char?, onJoinAgain: () -> Unit, onLeave: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            text = joinedTournamentText(joined.number, joined.away, joined.code, joined.accepted, hasPool = letter != null),
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            style = dialogText,
        )
        if (joined.away != null) Control(JOIN_AGAIN, joinAgainName(joined.number), onClick = onJoinAgain)
        Control("Leave", LEAVE_TOURNAMENT_NAME, onClick = onLeave)
    }
    letter?.let { BasicText(text = scoresSentText(it, joined.scoresSent, joined.noMore), style = dialogNote) }
}

/** Where Hand over sends the pool at [index]: each of the [joined] scoreboards that can be given one, or as text. Cancel, a tap outside and back keep it here. */
@Composable
private fun HandOverChoice(index: Int, joined: JoinedScoreboards<*>, volumeButtonsScore: Boolean, onScoreboard: (number: Int) -> Unit, onText: () -> Unit, onDismiss: () -> Unit) {
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).verticalScroll(rememberScrollState()).padding(16.dp)) {
            BasicText(text = "$HAND_OVER Pool ${'A' + index}", style = dialogTitle)
            joined.free.forEach { number ->
                val name = joined.shownAs(number)
                Control(name, "$HAND_OVER to $name", modifier = Modifier.fillMaxWidth()) { onScoreboard(number) }
            }
            Control(AS_TEXT, AS_TEXT_NAME, modifier = Modifier.fillMaxWidth(), onClick = onText)
            Control("Cancel", KEEP_POOL, modifier = Modifier.padding(top = 12.dp), onClick = onDismiss)
        }
    }
}

/**
 * What a device joins a scoreboard as, by the [title] of its list of scoreboards: a judge's, a spectator's, the phone that
 * films the bout, which joins as a spectator's does, or a scoreboard that joins its tournament. The list holds the
 * scoreboards that have the switch [on].
 */
private enum class Joining(val title: String, val verb: String, val on: (NearbyScoreboard<*>) -> Boolean) {
    JUDGE(JUDGE_A_BOUT, "Judge", { it.judges }),
    FOLLOW(FOLLOW_A_BOUT, "Follow", { it.spectators }),
    FILM(FILM_A_BOUT, "Film", { it.spectators }),
    TOURNAMENT(JOIN_A_TOURNAMENT, "Join", { it.scoreboards }),
}

/**
 * Judge a bout, in place of the settings: the scoreboards with Judges on nearby, each by its number. One that is full or
 * speaks another link version shows why, and cannot be joined. A tap on another joins it, sending [myName], and [onJoined] follows.
 * Joining as a spectator, Follow a bout instead: the scoreboards with Spectators on, never full, and a tap follows one as a spectator.
 * Film a bout is Follow a bout that first asks for what filming needs too, and a refusal shows its line in place of the list.
 * Join a tournament, in place of the pool, has the choice of a [role] above the list, and joins none before one is chosen.
 * On a TV, where Follow a bout is what the app opens on, it is no dialog, and what keeps it from looking can be tried again.
 */
@Composable
private fun <D> FindScoreboard(
    judges: Link<D>,
    joining: Joining,
    myName: String,
    volumeButtonsScore: Boolean,
    onJoined: () -> Unit,
    role: BoutRole? = null,
    onRole: (BoutRole) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val tournament = joining == Joining.TOURNAMENT
    val noRole = if (tournament) roleProblem(role, tournament = false) else null
    var problem by remember { mutableStateOf<String?>(null) }
    var ready by remember { mutableStateOf(false) }
    val platform = platform
    val start = platform.rememberFinding(filming = joining == Joining.FILM, onProblem = { problem = it }) {
        problem = null
        ready = true
    }
    val locationOn = platform.locationOn()
    LaunchedEffect(Unit) { start() }
    // A scan started with Location off finds nothing even once it is on, so each switch on starts a new one.
    LaunchedEffect(ready, locationOn) {
        if (ready && locationOn) {
            judges.stopScan()
            judges.scan()
        }
    }
    DisposableEffect(Unit) { onDispose { judges.stopScan() } }
    val frame: @Composable (@Composable () -> Unit) -> Unit = { list -> if (platform.onTv) list() else ScoreboardDialog(volumeButtonsScore, onDismiss, content = list) }
    frame {
        Column(Modifier.fillMaxWidth().background(if (platform.onTv) palette.background else palette.surface).verticalScroll(rememberScrollState()).padding(16.dp)) {
            BasicText(text = joining.title, style = dialogTitle)
            if (tournament) RoleChoice(tournament = false, role, onRole)
            noRole?.let { BasicText(text = it, modifier = Modifier.padding(top = 12.dp), style = dialogNote) }
            problem?.let {
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(text = it, modifier = Modifier.weight(1f, fill = false), style = dialogNote)
                    // On a phone the list is closed and opened again.
                    if (platform.onTv && it != noBluetooth(platform.deviceName)) Control("Try again", "Ask again", onClick = start)
                }
            }
            // With Location off its line takes the place of the list.
            val noLocation = ready && !locationOn
            // None before the permissions are given: a refusal leaves no scoreboard of an earlier look to tap.
            val nearby = if (noLocation || !ready) emptyList() else judges.nearby.values.filter(joining.on).sortedBy { it.number }
            if (noLocation) BasicText(text = "Switch on Location to find scoreboards", modifier = Modifier.padding(top = 12.dp), style = dialogNote)
            if (problem == null && !noLocation && nearby.isEmpty()) {
                val looking = when (joining) {
                    Joining.JUDGE -> "Looking for scoreboards with Judges on"
                    Joining.FOLLOW, Joining.FILM -> "Looking for scoreboards with Spectators on"
                    Joining.TOURNAMENT -> "Looking for tournaments nearby"
                }
                BasicText(text = looking, modifier = Modifier.padding(top = 12.dp), style = dialogNote)
            }
            nearby.forEach { scoreboard ->
                val why = when {
                    !scoreboard.sameRelease -> DIFFERENT_RELEASE_TEXT
                    scoreboard.full && joining == Joining.JUDGE -> JUDGES_FULL_LINE
                    else -> null
                }
                // The focus stays on its scoreboard when another one appears above it.
                key(scoreboard.device) {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Control(scoreboardText(scoreboard.number), joinScoreboardName(joining.verb, scoreboard.number), enabled = why == null && noRole == null) {
                            when (joining) {
                                Joining.JUDGE -> judges.join(scoreboard, myName)
                                Joining.FOLLOW, Joining.FILM -> judges.spectate(scoreboard, filming = joining == Joining.FILM)
                                Joining.TOURNAMENT -> role?.let { judges.joinTournament(scoreboard, it, myName) }
                            }
                            onJoined()
                        }
                        why?.let { BasicText(text = it, style = dialogNote) }
                    }
                }
            }
        }
    }
}

/**
 * What a TV opens on (ADR 0056), in place of this device's own bout: the list of Follow a bout, and below it, always in
 * sight, the release number, and Licences, Privacy and Manual, each opening over the list.
 */
@Composable
private fun <D> TvStart(judges: Link<D>) {
    var text by rememberSaveable { mutableStateOf<AboutText?>(null) }
    Column(Modifier.fillMaxSize().background(palette.background).keepsTvFocus()) {
        Box(Modifier.weight(1f)) { FindScoreboard(judges, Joining.FOLLOW, myName = "", volumeButtonsScore = false, onJoined = {}) {} }
        BasicText(text = platform.release, modifier = Modifier.padding(horizontal = 16.dp), style = dialogNote)
        FlowRow(Modifier.padding(horizontal = 12.dp)) {
            AboutText.entries.forEach { about -> Control(about.title, about.showName) { text = about } }
        }
    }
    text?.let { SettingsTextDialog(it, volumeButtonsScore = false) { text = null } }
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

/** The file of a text the settings open in place of themselves, which the build of each app writes. */
val AboutText.file get() = when (this) {
    AboutText.LICENCES -> "licences.txt"
    AboutText.PRIVACY -> "privacy.txt"
    AboutText.MANUAL -> "manual.txt"
}

/** The licence texts, the privacy text or the manual. Only the text scrolls, on a TV with the remote's arrows, while Close keeps the focus. */
@Composable
private fun SettingsTextDialog(settingsText: AboutText, volumeButtonsScore: Boolean, onDismiss: () -> Unit) {
    val platform = platform
    val text = remember(settingsText) { platform.text(settingsText) }
    val scroll = rememberScrollState()
    // A few lines at once and with no animation, which the repeats of a held arrow would each cut short.
    val step = with(LocalDensity.current) { 80.dp.toPx() }
    val scrollsWithArrows = Modifier.onPreviewKeyEvent {
        val way = when (it.key) {
            Key.DirectionDown -> 1
            Key.DirectionUp -> -1
            else -> 0
        }
        if (way != 0 && it.type == KeyEventType.KeyDown) scroll.dispatchRawDelta(way * step)
        way != 0
    }
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        // A dialog fills a TV's height: the padding outside keeps it clear of the edges a TV can crop.
        Column((if (platform.onTv) Modifier.padding(vertical = 32.dp).then(scrollsWithArrows) else Modifier).fillMaxWidth().background(palette.surface).padding(16.dp)) {
            BasicText(text = settingsText.title, style = dialogTitle)
            BasicText(
                text = text,
                modifier = Modifier.weight(1f, fill = false).padding(top = 12.dp).verticalScroll(scroll),
                style = dialogText.copy(fontSize = 14.sp),
            )
            Row(Modifier.fillMaxWidth().keepsTvFocus(), horizontalArrangement = Arrangement.End) {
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
    // Whether Share copied the results, where the device has no share sheet, until Results closes or the results change.
    var copied by remember(results) { mutableStateOf(false) }
    val platform = platform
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
                    val keptAt = platform.keptAt(result.kept.toEpochMilliseconds())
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
            if (copied) BasicText(text = RESULTS_COPIED, modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = dialogNote)
            // Close stays at the end, with or without Delete all and Share.
            Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                if (results.isNotEmpty()) {
                    Control(DELETE_ALL_RESULTS, DELETE_ALL_RESULTS_NAME) { asking = -1 }
                    Control("Share", SHARE_RESULTS_NAME) { copied = platform.share(results.shareText { platform.keptAt(it.kept.toEpochMilliseconds()) }) }
                }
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
 * score at a place in a pool's order; Next bout's screen reader name, or null while it does not show; Record score's in the control bar, or null while it does not show there; the line naming the bout on deck, or null; the tournament view's line naming the tournament's bout on the scoreboard, or null; the words of a question of the pool,
 * or null once it no longer applies, and confirming it; renaming a pool's fencers;
 * the line saying the elimination bout on the scoreboard needs a winner, or null; whether an extra time can start, and
 * starting it; opening a bout of the elimination;
 * whether the fencers' names are fixed, as for a pool or elimination bout on the scoreboard; and the fencer Record or Next
 * bout asks whether to withdraw after the warning limit disqualified them, and its answer; handing a pool of the tournament
 * to another scoreboard, which gives its shared pool text, or to the joined scoreboard of a number, taking it back, and adding a shared pool from its text, or taking
 * a pool of the tournament handed back, as the Scoreboard reads the text; handing a shared pool back, which gives its text;
 * the table orders to choose from, the one of the pool open or chosen, the custom ones, choosing, saving and deleting
 * one, why a name cannot be saved, and what a shared table order's text reads as and adding it; and the role in the pool or tournament open, or null, and changing it.
 */
class PoolControl(
    val pools: List<Pool>,
    val tournament: Tournament?,
    val canRecord: Boolean,
    val onStart: (names: List<String>, pools: Int, role: BoutRole?) -> Unit,
    val onOpen: (place: Int, pool: Int) -> Unit,
    val onDeleteScore: (place: Int, pool: Int) -> Unit,
    val nextBoutName: String?,
    val recordScoreName: String?,
    val onDeckText: String?,
    val onScoreboardText: String?,
    val questionText: (Question) -> QuestionText?,
    val onConfirm: (Question) -> Unit,
    val onRename: (from: List<String>, names: List<String>) -> Unit,
    val needsWinnerText: String?,
    val canStartExtraTime: Boolean,
    val onStartExtraTime: () -> Unit,
    val onOpenElimination: (place: Int) -> Unit,
    val namesFixed: Boolean,
    val settingsFixed: Boolean,
    val settingsNote: String?,
    val withdrawalAsked: String?,
    val onAnswerWithdrawal: (withdraw: Boolean) -> Unit,
    val onHandOver: (pool: Int) -> String?,
    val onHandOverTo: (pool: Int, number: Int) -> Unit,
    val onTakeBack: (pool: Int) -> Unit,
    val onAddShared: (text: String, role: BoutRole?) -> Unit,
    val onReadShared: (text: String) -> SharedPoolReading,
    val onHandBack: () -> String?,
    val tableOrders: List<TableOrder>,
    val tableOrder: TableOrder,
    val customTableOrders: List<TableOrder>,
    val onChooseTableOrder: (TableOrder) -> Unit,
    val onSaveTableOrder: (order: TableOrder, replacing: TableOrder?) -> Unit,
    val onDeleteTableOrder: (TableOrder) -> Unit,
    val tableOrderNameProblem: (name: String, editing: TableOrder?) -> String?,
    val onReadSharedTableOrder: (text: String) -> SharedTableOrderReading,
    val onAddSharedTableOrder: (text: String) -> Unit,
    val role: BoutRole?,
    val onChangeRole: (BoutRole) -> Unit,
    val eliminationSettings: Settings?,
    val onChooseEliminationSettings: (Settings) -> Unit,
) {
    /** The lines at the top of the tournament view. */
    val viewLines: List<String> get() = listOfNotNull(onScoreboardText, onDeckText)
}

// What the pool asks about besides its questions and the bout at a place in the order.
private const val ASK_EDIT_NAMES = -5

// ASK_DELETE minus a place in the order asks to delete that bout's recorded score.
private const val ASK_DELETE = -100

// The pool's note when the Pool report or the Tournament report could not be saved: only the Android app and the desktop app have a write that can fail (ADR 0026).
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
            is Question.StartElimination -> "StartElimination ${question.count}" + " double".takeIf { question.double }.orEmpty() + " no-bronze".takeUnless { question.bronzeMatch }.orEmpty()
        }
    },
    restore = { saved ->
        when {
            saved == "End" -> Question.End
            saved == "RecordScore" -> Question.RecordScore
            saved == "NextBout" -> Question.NextBout
            saved.startsWith("Withdraw ") -> Question.Withdraw(saved.removePrefix("Withdraw "))
            saved.startsWith("StartElimination ") -> saved.split(' ').let { Question.StartElimination(it[1].toInt(), double = "double" in it, bronzeMatch = "no-bronze" !in it) }
            else -> Question.Return(saved.removePrefix("Return "))
        }
    },
)

// The names entered for a pool not yet started stay across a rotation.
private val enteredNamesSaver = listSaver<List<String>, String>(save = { it }, restore = { it })

/**
 * The pool, in place of the settings. With no pool open: the count of pools, 1 to 4, the choice of a role, a name field per
 * fencer, 3 to 8 per pool, Paste names, which fills them from a list, and Start pool, or Start tournament for more than one pool, unavailable with a line saying why
 * while the names cannot start one or no role is chosen. With a pool open: the role with Change, then the bout order, each bout by its names in
 * their colours with its recorded score, or dimmed and "Not counted", and the bout on the scoreboard with its score and
 * Record score; then the pool table, Edit names, Withdraw a fencer, Export report, which saves the Pool report through the
 * system's save dialog, and End pool. A tap on a bout that counts opens it, after the
 * new-bout question when the bout on the scoreboard has begun; a hold on one with a recorded score, or the accessibility
 * action, asks before deleting that score. With a tournament open, a choice of Pool A, Pool B, … and
 * Ranking shows one of them: a pool as a pool alone shows, or the ranking, and End tournament in place of End pool, with
 * Add shared pool beside it until the elimination starts, and Export report just before it, which then saves the
 * Tournament report, and before that Tournament view, which opens the tournament view in place of the pool. A shared pool added here has Hand back before Export report.
 * Elimination, last in that choice, shows why it cannot start yet, or Fencers going on, Format, for a single one Bronze match, the elimination's bout length and point cap and Start elimination, or once
 * started its rounds, each bout as a pool bout shows, and the placings under the final.
 * Only the names, the bout order and the tables scroll, so Close stays in reach, except on a phone on its side.
 * Over the link of [judges], where the version has one: Scoreboards can join on top of a tournament until the elimination
 * starts, and Join a tournament beside Add shared pool, or on an added shared pool beside Hand back. A tournament joined
 * shows first, and with no pool in place of a start.
 */
@Composable
private fun <D> PoolDialog(
    bout: BoutState,
    control: PoolControl,
    judges: Link<D>?,
    entered: List<String>,
    onEnter: (List<String>) -> Unit,
    count: Int,
    onCount: (Int) -> Unit,
    role: BoutRole?,
    onRole: (BoutRole?) -> Unit,
    goingOn: Int,
    onGoingOn: (Int) -> Unit,
    double: Boolean,
    onDouble: (Boolean) -> Unit,
    bronzeMatch: Boolean,
    onBronzeMatch: (Boolean) -> Unit,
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
    // Whether the roles Change opens are, in place of the pool.
    var changingRole by rememberSaveable { mutableStateOf(false) }
    // Whether the tournament view is, in place of the pool.
    var viewing by rememberSaveable { mutableStateOf(false) }
    // Outside the dialog, which a question replaces, so the pool comes back where the referee scrolled to.
    val scroll = rememberScrollState()
    fun open(place: Int) {
        if (showsElimination) control.onOpenElimination(place) else control.onOpen(place, shown)
        onOpened()
    }
    val platform = platform
    // Whether Hand over or Hand back copied the shared pool, where the device has no share sheet, until the pool closes.
    var sharedPoolCopied by remember { mutableStateOf(false) }
    fun share(text: String) {
        sharedPoolCopied = platform.share(text)
    }
    // Whether Share copied the shared table order, where the device has no share sheet, until the pool closes or the chosen one changes.
    var tableOrderCopied by remember(control.tableOrder) { mutableStateOf(false) }
    // Export report's save dialog: a cancel saves nothing and shows nothing; a failed write shows REPORT_NOT_SAVED.
    var reportNotSaved by rememberSaveable { mutableStateOf(false) }
    // Taken when the dialog opens, so the file's name and its "Exported" line give the same day.
    var reportDate by rememberSaveable { mutableStateOf("") }
    val saveReport = platform.rememberSaveReport({ control.tournament?.reportText(reportDate) ?: control.pools.singleOrNull()?.reportText(reportDate) }) { reportNotSaved = it }
    // The note belongs to the pool or tournament it was about.
    LaunchedEffect(pools.isEmpty()) { if (pools.isEmpty()) reportNotSaved = false }
    // A pool with another scoreboard shows its bouts and pool table as the elimination leaves a pool: none opens.
    val handedOver = pool?.handedOver == true
    // Add shared pool opens in place of the pool, with no pool open, or in a tournament until the elimination starts.
    var addingShared by rememberSaveable { mutableStateOf(false) }
    // Join a tournament opens in place of the pool, with none joined, and no pool open or an added shared pool.
    var findingTournament by rememberSaveable { mutableStateOf(false) }
    val joined = judges?.joined
    if (findingTournament && judges != null && joined == null && (pools.isEmpty() || pool?.letter != null)) {
        val close = { findingTournament = false }
        val chosenRole = role.whereOffered(tournament = false)
        val onJoined = {
            // An open pool takes the role chosen, its own unless the referee chose another.
            if (chosenRole != null && pools.isNotEmpty()) control.onChangeRole(chosenRole)
            close()
        }
        FindScoreboard(judges, Joining.TOURNAMENT, bout.nextSettings.myName, volumeButtonsScore, onJoined, role = chosenRole, onRole = onRole, onDismiss = close)
        return
    }
    // The pool Hand over asks where to send, while a scoreboard that joined can be given one.
    var handingOver by rememberSaveable { mutableStateOf<Int?>(null) }
    // Paste names opens in place of the pool, with no pool open.
    var pastingNames by rememberSaveable { mutableStateOf(false) }
    // The table order editor opens in place of the pool, with no pool open.
    var tableOrderEditing by rememberSaveable(stateSaver = tableOrderEditingSaver) { mutableStateOf<TableOrderEditing?>(null) }
    // Add shared table order opens in place of the pool, with no pool open.
    var addingSharedTableOrder by rememberSaveable { mutableStateOf(false) }
    if (addingShared && (pools.isEmpty() || tournament != null && elimination == null)) {
        PasteDialog(
            ADD_SHARED_POOL,
            read = { control.onReadShared(it).let { reading -> reading.line to reading.canAdd } },
            volumeButtonsScore,
            waitsFor = { addProblem(control.onReadShared(it), role) },
            choice = { if (tournament == null) RoleChoice(tournament = false, role, onRole) },
            onAdd = {
                asking = null
                question = null
                listing = false
                changingRole = false
                // The pool shown is the one added, or the one handed back.
                chosen = (control.onReadShared(it) as? SharedPoolReading.HandedBack)?.index ?: 0
                control.onAddShared(it, role)
            },
        ) { addingShared = false }
        return
    }
    if (pastingNames && pools.isEmpty()) {
        PasteDialog(
            PASTE_NAMES,
            read = { readPastedNames(it).let { pasted -> pasted.lineText(entered) to pasted.canUse } },
            volumeButtonsScore,
            // The list scrolls in its field, so the line under it stays in sight.
            maxLines = 8,
            capitalization = KeyboardCapitalization.Words,
            onAdd = { onEnter(readPastedNames(it).fields) },
        ) { pastingNames = false }
        return
    }
    tableOrderEditing?.takeIf { pools.isEmpty() }?.let { editing ->
        TableOrderEditor(editing, control, volumeButtonsScore, { tableOrderEditing = it }) { tableOrderEditing = null }
        return
    }
    if (addingSharedTableOrder && pools.isEmpty()) {
        PasteDialog(
            ADD_SHARED_TABLE_ORDER,
            read = { control.onReadSharedTableOrder(it).let { reading -> reading.line to (reading is SharedTableOrderReading.Adds) } },
            volumeButtonsScore,
            onAdd = control.onAddSharedTableOrder,
        ) { addingSharedTableOrder = false }
        return
    }
    question?.let { open ->
        AskQuestion(open, control, volumeButtonsScore) { question = null }
        return
    }
    if (changingRole && pools.isNotEmpty()) {
        ChangeRole(control.role, tournament != null, volumeButtonsScore, onChoose = {
            control.onChangeRole(it)
            changingRole = false
        }) { changingRole = false }
        return
    }
    val handing = handingOver
    if (handing != null && judges != null && elimination == null && pools.getOrNull(handing)?.handedOver == false && tournament != null) {
        val close = { handingOver = null }
        HandOverChoice(
            handing,
            judges.scoreboards,
            volumeButtonsScore,
            onScoreboard = {
                close()
                control.onHandOverTo(handing, it)
            },
            onText = {
                close()
                control.onHandOver(handing)?.let(::share)
            },
            onDismiss = close,
        )
        return
    }
    if (viewing && tournament != null) {
        TournamentViewDialog(tournament, control, judges?.scoreboards, volumeButtonsScore) { viewing = false }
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
    // On a phone on its side the title, the role, the choice of pools and the controls leave the bouts no height: all of the pool scrolls.
    val short = isShortDisplay()
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).then(if (short) Modifier.verticalScroll(scroll) else Modifier).padding(16.dp)) {
            BasicText(text = pool?.letter?.let { "Pool $it" } ?: "Pool", style = dialogTitle)
            val problem = startProblem(entered, count, role)
            if (joined != null) {
                TournamentLine(joined, pool?.letter, { judges.joinTournamentAgain(bout.nextSettings.myName) }, judges::leaveTournament)
            }
            if (pools.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(text = yourRoleText(control.role), modifier = Modifier.weight(1f), style = dialogText)
                    Control("Change", CHANGE_ROLE_NAME) { changingRole = true }
                }
            }
            if (tournament != null) {
                FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp).selectableGroup()) {
                    pools.indices.forEach { index -> Choice("Pool ${'A' + index}", selected = index == shown) { chosen = index } }
                    Choice("Ranking", selected = shown == pools.size) { chosen = pools.size }
                    Choice("Elimination", selected = showsElimination) { chosen = pools.size + 1 }
                }
            }
            Column(if (short) Modifier else Modifier.weight(1f, fill = false).verticalScroll(scroll)) {
                if (judges != null && tournament?.canBeJoined == true) ScoreboardsCanJoin(bout, tournament, judges)
                if (pools.isEmpty() && joined != null) {
                    // The pool comes from the tournament joined: nothing starts here.
                } else if (pools.isEmpty()) {
                    BasicText(text = "Pools", modifier = Modifier.padding(top = 12.dp), style = dialogText)
                    FlowRow(Modifier.fillMaxWidth().selectableGroup()) {
                        (1..MOST_POOLS).forEach {
                            Choice("$it", selected = it == count) {
                                onCount(it)
                                onRole(role.whereOffered(tournament = it > 1))
                            }
                        }
                    }
                    RoleChoice(tournament = count > 1, role, onRole)
                    BasicText(text = TABLE_ORDER_NAME, modifier = Modifier.padding(top = 12.dp), style = dialogText)
                    TableOrderChoice(control)
                    val chosen = control.tableOrder
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (chosen in control.customTableOrders) {
                            Control("Share", chosen.shareDescription()) { tableOrderCopied = platform.share(chosen.sharedText()) }
                            Control("Edit", chosen.editDescription()) { tableOrderEditing = TableOrderEditing(chosen, chosen) }
                        }
                        Control(NEW_TABLE_ORDER, chosen.newDescription()) { tableOrderEditing = TableOrderEditing(chosen.copy(label = ""), replacing = null) }
                        Control(ADD_SHARED_TABLE_ORDER.title, ADD_SHARED_TABLE_ORDER_NAME) { addingSharedTableOrder = true }
                    }
                    if (tableOrderCopied) BasicText(text = SHARED_TABLE_ORDER_COPIED, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = dialogNote)
                    entered.forEachIndexed { index, _ ->
                        PoolNameField(entered, index, onEnter) {
                            if (entered.size > FEWEST_IN_POOL) {
                                Control("Remove", removeFencerName(index)) { onEnter(entered.filterIndexed { i, _ -> i != index }) }
                            }
                        }
                    }
                    FlowRow {
                        if (entered.size < MOST_IN_POOL * count) Control(ADD_FENCER, ADD_FENCER) { onEnter(entered + "") }
                        Control(PASTE_NAMES.title, PASTE_NAMES_NAME) { pastingNames = true }
                    }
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
                        if (!double) Setting(BRONZE_MATCH, on = bronzeMatch, onSwitch = onBronzeMatch)
                        control.eliminationSettings?.let {
                            BoutLengthSetting(it, enabled = true, control.onChooseEliminationSettings)
                            PointCapSetting(it, enabled = true, control.onChooseEliminationSettings)
                        }
                        Control(START_ELIMINATION, START_ELIMINATION_NAME) { question = Question.StartElimination(going, double, bronzeMatch) }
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
                                            else -> Modifier.clearAndSetSemantics { contentDescription = elimination.boutText(place) }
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
                                if (control.canStartExtraTime) {
                                    Control(START_EXTRA_TIME, START_EXTRA_TIME) {
                                        control.onStartExtraTime()
                                        onOpened()
                                    }
                                }
                            }
                        }
                    }
                    tournament.placings?.let { placings ->
                        Heading(PLACINGS_HEADING)
                        placings.forEach { PlacingRow(it) }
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
                    if (handedOver) BasicText(text = judges?.scoreboards?.handedOverText(shown) ?: HANDED_OVER_NOTE, modifier = Modifier.padding(top = 8.dp), style = dialogText)
                    tournament?.namesStayText(shown)?.let { BasicText(text = it, modifier = Modifier.padding(top = 4.dp), style = dialogNote) }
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
                    PoolTable(pool)
                    // The pool's table order, fixed until the pool or tournament ends.
                    BasicText(text = TABLE_ORDER_NAME, modifier = Modifier.padding(top = 12.dp), style = dialogText)
                    TableOrderChoice(control, enabled = false)
                }
            }
            if (sharedPoolCopied) BasicText(text = SHARED_POOL_COPIED, modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = dialogNote)
            if (reportNotSaved && pools.isNotEmpty()) {
                BasicText(text = REPORT_NOT_SAVED, modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = dialogNote)
            }
            // Close stays at the end, after Start pool, or the pool's controls, which wrap on a narrow phone.
            FlowRow(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                if (pools.isEmpty() && joined == null) {
                    Control(startPoolText(count), startPoolName(count), enabled = problem == null) {
                        // A question saved for a pool that is gone, as after Android restored the app, must not open on the new one.
                        asking = null
                        question = null
                        listing = false
                        changingRole = false
                        chosen = 0
                        control.onStart(entered, count, role)
                    }
                    Control(ADD_SHARED_POOL.title, addSharedPoolName(tournament = false)) { addingShared = true }
                    if (judges != null && platform.canFollow) Control(JOIN_A_TOURNAMENT, JOIN_A_TOURNAMENT_NAME) { findingTournament = true }
                } else if (pools.isNotEmpty()) {
                    // A fencer is renamed or withdrawn in the pool shown, and a pool of a tournament handed over or taken
                    // back. End pool, which loses the pool, goes last.
                    if (pool != null && elimination == null && handedOver) {
                        Control(TAKE_BACK, takeBackName('A' + shown)) { control.onTakeBack(shown) }
                    } else if (pool != null && elimination == null) {
                        Control(EDIT_NAMES, EDIT_NAMES_NAME) { asking = ASK_EDIT_NAMES }
                        Control(WITHDRAW_FENCER, WITHDRAW_FENCER_NAME) { listing = true }
                        if (tournament != null) {
                            Control(HAND_OVER, handOverName('A' + shown)) {
                                if (judges?.scoreboards?.free.isNullOrEmpty()) control.onHandOver(shown)?.let(::share) else handingOver = shown
                            }
                        }
                        pool.letter?.let { letter ->
                            Control(HAND_BACK, handBackName(letter)) { control.onHandBack()?.let(::share) }
                            if (judges != null && platform.canFollow && joined == null) {
                                Control(JOIN_A_TOURNAMENT, JOIN_A_TOURNAMENT_NAME) {
                                    onRole(control.role)
                                    findingTournament = true
                                }
                            }
                        }
                    }
                    if (tournament != null && elimination == null && !showsElimination) {
                        Control(ADD_SHARED_POOL.title, addSharedPoolName(tournament = true)) { addingShared = true }
                    }
                    if (tournament != null) Control(TOURNAMENT_VIEW, OPEN_TOURNAMENT_VIEW_NAME) { viewing = true }
                    Control(EXPORT_REPORT, exportReportName(tournament != null)) {
                        reportDate = platform.today()
                        saveReport(reportFileName(reportDate, tournament != null))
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

/** The choice of a role before a start, a [tournament]'s or a pool's: the [role] chosen selected, or none. */
@Composable
private fun RoleChoice(tournament: Boolean, role: BoutRole?, onRole: (BoutRole) -> Unit) {
    BasicText(text = YOUR_ROLE, modifier = Modifier.padding(top = 12.dp), style = dialogText)
    FlowRow(Modifier.fillMaxWidth().selectableGroup()) {
        rolesFor(tournament).forEach { Choice(it.label, selected = it == role) { onRole(it) } }
    }
}

/** The roles of an open pool or [tournament], under its [role] now. Cancel, a tap outside and back close them with no change. */
@Composable
private fun ChangeRole(role: BoutRole?, tournament: Boolean, volumeButtonsScore: Boolean, onChoose: (BoutRole) -> Unit, onDismiss: () -> Unit) {
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).verticalScroll(rememberScrollState()).padding(16.dp)) {
            BasicText(text = yourRoleText(role), style = dialogTitle)
            rolesFor(tournament).forEach { Control(it.label, it.label, modifier = Modifier.fillMaxWidth()) { onChoose(it) } }
            Control("Cancel", KEEP_ROLE, modifier = Modifier.padding(top = 12.dp), onClick = onDismiss)
        }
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

/** The pool table of the [pool], under its column names: a row per fencer. */
@Composable
private fun PoolTable(pool: Pool) {
    val heads = pool.tableHeads
    val widths = columnWidths(listOf(heads) + pool.table.map { pool.countTexts(it) })
    PoolTableRow(null, heads, widths, Modifier.clearAndSetSemantics { })
    pool.table.forEach { row ->
        val description = "${row.nameText()}: ${pool.tablePointsSaid(row)}${row.said()}${pool.doublesSaid(row)}"
        PoolTableRow(row.name, pool.countTexts(row), widths, Modifier.clearAndSetSemantics { contentDescription = description }, row.noteText())
    }
}

/** True where the tournament view is drawn whole, with no scrolling, as in the spectator window. */
private val LocalWholeView = staticCompositionLocalOf { false }

/** The lines a name takes in the tournament view: one where the view is whole, cut where it does not fit, and elsewhere as many as it needs. */
private val nameLines: Int @Composable get() = if (LocalWholeView.current) 1 else Int.MAX_VALUE

// Between two pools, two columns of placings and two rounds, whose lines take it.
private val viewGap = 24.dp

/** How many columns [each] wide the [width] holds, with a gap between two, and at least one. */
private fun columnsAcross(width: Dp, each: Dp) = ((width + viewGap) / (each + viewGap)).toInt().coerceAtLeast(1)

/**
 * The tournament view, in place of the pool, on as much of the display as it needs: Close is its only control. The picture
 * scrolls, its rounds sideways too, so Close stays in reach. A tap outside and back close it too.
 */
@Composable
private fun TournamentViewDialog(tournament: Tournament, control: PoolControl, scoreboards: JoinedScoreboards<*>?, volumeButtonsScore: Boolean, onDismiss: () -> Unit) {
    // Of the display, not of the dialog's own window.
    val display = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.toSize().toDpSize() }
    ScoreboardDialog(volumeButtonsScore, onDismiss, wide = true) {
        Column(Modifier.sizeIn(maxWidth = display.width - 32.dp, maxHeight = display.height - 64.dp).background(palette.surface).padding(16.dp)) {
            BasicText(text = TOURNAMENT_VIEW, style = dialogTitle)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                TournamentPicture(tournament, control.viewLines, width = display.width - 64.dp, scoreboards = scoreboards)
            }
            Control("Close", CLOSE_TOURNAMENT_VIEW_NAME, modifier = Modifier.align(Alignment.End).padding(top = 12.dp), onClick = onDismiss)
        }
    }
}

/**
 * The tournament view on a spectator's device, in place of the bout and with no control. Under it, once disconnected, the
 * line of the scoreboard joined.
 */
@Composable
private fun FollowedView(judging: Judging, judges: Link<*>) {
    val followed = judging.tournament ?: return
    val tournament = followed.tournament ?: return
    Column(Modifier.fillMaxSize().background(palette.surface).safeDrawingPadding()) {
        // A TV has no touch to scroll with, so it shows all of the view, as the spectator window does.
        FittedView(tournament, followed.lines, Modifier.fillMaxWidth().weight(1f), scrolls = !platform.onTv)
        if (judging.disconnected) JoinedLine(judging, judges)
    }
}

// The text sizes the tournament view is tried at where it can show whole: the first a 15th of the shorter side of its room,
// whatever the density, and each 5% below the one before.
private const val LARGEST_TEXT = 1 / 15f
private const val SIZES = 80

// From this size on, about 12 pixels on a screen of 1920 by 1080, a name that does not fit is cut rather than all of the text made smaller.
private const val CUTS_NAMES_FROM = 35

/**
 * The tournament view, all of it at the largest size that fits, with no control. In the spectator window it never scrolls.
 * One that [scrolls] does so, at the size of the referee's view, where its text would be smaller than there.
 */
@Composable
private fun FittedView(tournament: Tournament, lines: List<String>, modifier: Modifier, scrolls: Boolean) {
    val text = dialogText
    SubcomposeLayout(modifier.padding(16.dp)) { constraints ->
        val largest = minOf(constraints.maxWidth, constraints.maxHeight) * LARGEST_TEXT / text.fontSize.toPx()

        fun scale(step: Int) = largest * 0.95f.pow(step)

        // Of a view that scrolls, the last size tried is the referee's view's own.
        val sizes = if (scrolls) (0 until SIZES).count { scale(it) > 1 } + 1 else SIZES

        fun cuts(step: Int) = !scrolls && step >= CUTS_NAMES_FROM

        fun picture(step: Int) = subcompose(step) {
            CompositionLocalProvider(LocalWholeView provides true, LocalDensity provides Density(density * if (scrolls) maxOf(scale(step), 1f) else scale(step), fontScale)) {
                TournamentPicture(tournament, lines, width = with(LocalDensity.current) { constraints.maxWidth.toDp() }, cut = cuts(step))
            }
        }.single().measure(Constraints())
        // A smaller size never fits worse, so halving the steps finds the largest that fits.
        var fits: Placeable? = null
        var low = 0
        var high = sizes
        while (low < high) {
            val step = (low + high) / 2
            val picture = picture(step)
            if (picture.height <= constraints.maxHeight && (picture.width <= constraints.maxWidth || cuts(step))) {
                fits = picture
                high = step
            } else {
                low = step + 1
            }
        }
        // Composed under one key, so a change of the tournament leaves the view where it is scrolled.
        val shown = fits ?: if (scrolls) {
            subcompose("scrolled") {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    TournamentPicture(tournament, lines, width = constraints.maxWidth.toDp())
                }
            }.single().measure(constraints)
        } else {
            picture(SIZES)
        }
        layout(constraints.maxWidth, constraints.maxHeight) { shown.place((constraints.maxWidth - shown.width) / 2, (constraints.maxHeight - shown.height) / 2) }
    }
}

/**
 * The picture of the [tournament] for a [width]: the [lines] naming the bout on the scoreboard and the one on deck, then its
 * pools' tables, or from Start elimination its rounds and its placings. Where the view is whole, the names keep their whole
 * width, which can be more than the [width], unless they are [cut]. The [scoreboards] name who has a pool; the spectator
 * window and a spectator's device have none, so no joined scoreboard's name shows to the hall.
 */
@Composable
private fun TournamentPicture(tournament: Tournament, lines: List<String>, width: Dp, cut: Boolean = false, scoreboards: JoinedScoreboards<*>? = null) {
    val elimination = tournament.elimination
    Column {
        lines.forEach {
            BasicText(text = it, modifier = Modifier.widthIn(max = width).padding(top = 8.dp), style = dialogText)
        }
        if (elimination == null) {
            PoolTables(tournament.pools, scoreboards, width, cut)
        } else {
            if (LocalWholeView.current) {
                Rounds(elimination, width.takeIf { cut })
            } else {
                Box(Modifier.padding(top = 12.dp).widthIn(max = width).horizontalScroll(rememberScrollState())) { Rounds(elimination, null) }
            }
            tournament.placings?.let { Placings(it, width) }
        }
    }
}

/** Every pool of a tournament with its count of bouts recorded and its pool table, side by side as far as the [width] holds them. */
@Composable
private fun PoolTables(pools: List<Pool>, scoreboards: JoinedScoreboards<*>?, width: Dp, cut: Boolean) {
    fun handedOverText(index: Int) = scoreboards?.handedOverText(index) ?: HANDED_OVER_NOTE
    // As wide as the widest pool needs, so the tables stand in columns.
    val natural = pools.mapIndexed { index, pool ->
        val counts = columnWidths(listOf(pool.tableHeads) + pool.table.map { pool.countTexts(it) })
        val names = columnWidths(pool.table.flatMap { listOf(listOf(it.name), listOf(it.noteText().orEmpty())) })
        val lines = columnWidths(listOf(listOf(pool.recordedCountText()), listOf(handedOverText(index))))
        maxOf((names + counts).fold(0.dp, Dp::plus), lines.single())
    }.max()
    val each = if (cut || !LocalWholeView.current) minOf(natural, width) else natural
    val across = columnsAcross(width, each).coerceAtMost(pools.size)
    pools.indices.chunked(across).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(viewGap)) {
            row.forEach { index ->
                val pool = pools[index]
                // A screen reader reads each pool to its end before the one beside it.
                Column(Modifier.width(each).semantics { isTraversalGroup = true }) {
                    Heading("Pool ${'A' + index}")
                    BasicText(text = pool.recordedCountText(), style = dialogText)
                    if (pool.handedOver) BasicText(text = handedOverText(index), style = dialogText)
                    PoolTable(pool)
                }
            }
        }
    }
}

/**
 * The rounds of the [elimination] as columns, where its picture has them, with a line from each bout to the one its winner
 * goes on to, and the bout on the scoreboard outlined. Its names are cut where they do not fit the [width], if one is given.
 */
@Composable
private fun Rounds(elimination: Elimination, width: Dp?) {
    val palette = palette
    val picture = elimination.picture
    val measurer = rememberTextMeasurer()
    val text = dialogText
    val headingText = headingStyle
    val density = LocalDensity.current
    // A score with who lost at a warning limit is too long to stand beside the names: every bout then has a line for it.
    val scoreBelow = elimination.lostBy.isNotEmpty()
    fun names(place: Int) = elimination.entrants(place).values.map { elimination.seededText(it, place) }
    // Each column's width by its longest names, score and heading, and the height of a line, by the tallest script.
    val (natural, line) = remember(elimination, text, density) {
        with(density) {
            fun width(text: String, style: TextStyle) = measurer.measure(text, style).size.width.toDp() + 1.dp
            val widths = picture.groupBy { it.column }.toList().sortedBy { it.first }.map { (_, rounds) ->
                val places = rounds.flatMap { it.bouts }.map { it.place }
                val name = places.flatMap(::names).maxOf { width(it, text) }
                val score = places.maxOf { place -> elimination.recordedText(place)?.let { width(it, text) } ?: 0.dp }
                val bout = 16.dp + if (scoreBelow) maxOf(name, score) else name + score + if (score > 0.dp) 8.dp else 0.dp
                maxOf(bout, rounds.maxOf { width(it.heading, headingText) })
            }
            widths to picture.flatMap { it.bouts }.flatMap { names(it.place) }.maxOf { measurer.measure(it, text).size.height }.toDp()
        }
    }
    val gaps = viewGap * (natural.size - 1)
    val widths = if (width != null && natural.fold(gaps, Dp::plus) > width) {
        // The columns narrower than an equal share leave the rest of theirs to the wider ones.
        var left = width - gaps
        var sharing = natural.size
        natural.sorted().forEach {
            if (it * sharing <= left) {
                left -= it
                sharing--
            }
        }
        natural.map { minOf(it, left / sharing) }
    } else {
        natural
    }
    val lefts = widths.runningFold(0.dp) { left, it -> left + it + viewGap }
    val height = line * (if (scoreBelow) 3 else 2) + 8.dp
    val row = height + 12.dp
    val at = picture.flatMap { round -> round.bouts.map { it.place to (round.column to row * it.row.toFloat()) } }.toMap()
    Box(
        Modifier
            .size(lefts.last() - viewGap, row * elimination.pictureHeight.toFloat())
            .semantics { isTraversalGroup = true }
            .drawBehind {
                at.forEach { (place, from) ->
                    val to = elimination.winnerGoesTo(place)?.let(at::getValue) ?: return@forEach
                    val bend = (lefts[to.first] - viewGap / 2).toPx()
                    val corners = listOf(
                        Offset((lefts[from.first] + widths[from.first]).toPx(), from.second.toPx()),
                        Offset(bend, from.second.toPx()),
                        Offset(bend, to.second.toPx()),
                        Offset(lefts[to.first].toPx(), to.second.toPx()),
                    )
                    corners.zipWithNext().forEach { (start, end) -> drawLine(palette.divider, start, end, 2.dp.toPx(), StrokeCap.Square) }
                }
            },
    ) {
        picture.forEachIndexed { index, round ->
            // A screen reader reads round by round, as Pool has them.
            Box(
                Modifier.matchParentSize().semantics {
                    isTraversalGroup = true
                    traversalIndex = index.toFloat()
                },
            ) {
                val left = lefts[round.column]
                Box(Modifier.absoluteOffset(left, row * (round.bouts.first().row.toFloat() - 0.5f) - height / 2).height(row / 2).padding(bottom = 2.dp), contentAlignment = Alignment.BottomStart) {
                    BasicText(text = round.heading, modifier = Modifier.widthIn(max = widths[round.column]).semantics { heading() }, style = headingText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                round.bouts.forEach { (place, _) ->
                    val recorded = elimination.recordedText(place)
                    Row(
                        Modifier
                            .absoluteOffset(left, at.getValue(place).second - height / 2)
                            .size(widths[round.column], height)
                            .clearAndSetSemantics { contentDescription = elimination.boutText(place) }
                            .background(palette.background)
                            .then(if (place == elimination.onScoreboard) Modifier.border(2.dp, palette.text) else Modifier)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            elimination.entrants(place).forEach { (fencer, name) ->
                                BasicText(
                                    text = elimination.seededText(name, place),
                                    style = text.copy(color = if (name != null) palette.colour(fencer) else palette.text),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (scoreBelow && recorded != null) BasicText(text = recorded, style = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (!scoreBelow && recorded != null) BasicText(text = recorded, style = text, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** The [placings], in as many columns as the [width] holds, each read to its end before the next. */
@Composable
private fun Placings(placings: List<Placing>, width: Dp) {
    Heading(PLACINGS_HEADING)
    val each = minOf(columnWidths(placings.map { listOf(it.text) }).single(), width)
    val across = columnsAcross(width, each)
    Row(horizontalArrangement = Arrangement.spacedBy(viewGap)) {
        // Rounded up, so no placing is left over.
        placings.chunked((placings.size + across - 1) / across).forEach { column ->
            Column(Modifier.width(each).semantics { isTraversalGroup = true }) {
                column.forEach { PlacingRow(it) }
            }
        }
    }
}

/** The row of [placing] in [Placings] and in Elimination in the pool. */
@Composable
private fun PlacingRow(placing: Placing) {
    BasicText(
        text = placing.text,
        modifier = Modifier.padding(top = 8.dp).clearAndSetSemantics { contentDescription = placing.said },
        style = dialogText,
        maxLines = nameLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * A row of the pool table or the ranking: the fencer's [name], wrapping where it is long, with its [note] under it, as
 * "Withdrawn", then the [values] in columns of the [widths].
 */
@Composable
private fun PoolTableRow(name: String?, values: List<String>, widths: List<Dp>, modifier: Modifier, note: String? = null) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.weight(1f).padding(end = 4.dp)) {
            BasicText(text = name.orEmpty(), style = dialogText, maxLines = nameLines, overflow = TextOverflow.Ellipsis)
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
 * Add shared ruleset, in place of the settings, or Add shared pool, Add shared table order or Paste names, in place of the pool, in their [words]: a
 * field for the pasted text, which scrolls past [maxLines], the line [read] makes of it, the [choice] Add also needs, if
 * any, and Add, or Use names, available while [read] says the text holds what it takes and nothing is left to choose, which
 * [waitsFor] then says. Cancel, a tap outside and back return without adding.
 */
@Composable
private fun PasteDialog(
    words: PasteText,
    read: (String) -> Pair<String, Boolean>,
    volumeButtonsScore: Boolean,
    waitsFor: (String) -> String? = { null },
    choice: @Composable () -> Unit = {},
    maxLines: Int = Int.MAX_VALUE,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Unspecified,
    onAdd: (String) -> Unit,
    onClose: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    val (line, adds) = read(text)
    val problem = waitsFor(text)
    ScoreboardDialog(volumeButtonsScore, onClose) {
        // Above the on-screen keyboard, so the line and the controls scroll into sight also on a phone on its side.
        Column(Modifier.imePadding().fillMaxWidth().background(palette.surface).verticalScroll(rememberScrollState()).padding(16.dp)) {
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
                keyboardOptions = KeyboardOptions(capitalization = capitalization),
                minLines = 3,
                maxLines = maxLines,
                cursorBrush = SolidColor(palette.text),
            )
            BasicText(
                text = if (text.isBlank()) words.prompt else line,
                modifier = Modifier.padding(top = 12.dp),
                style = dialogNote,
            )
            choice()
            if (problem != null) BasicText(text = problem, modifier = Modifier.padding(top = 12.dp), style = dialogNote)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Control("Cancel", words.cancel, onClick = onClose)
                Control(words.confirm, words.add, enabled = adds && problem == null) {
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

/** The bout length of the [settings], or before Start elimination of the elimination's, with its switch and its steps. */
@Composable
private fun BoutLengthSetting(settings: Settings, enabled: Boolean, onChange: (Settings) -> Unit) {
    Setting(
        name = BOUT_LENGTH_NAME,
        on = settings.timerOn,
        enabled = enabled,
        onSwitch = { onChange(settings.copy(timerOn = it)) },
        value = settings.boutLength.reading(),
        step = BOUT_LENGTH_STEP_TEXT,
        stepName = BOUT_LENGTH_STEP_NAME,
        onStep = { onChange(settings.stepped(boutLengthSteps = it)) },
    )
}

/** The point cap of the [settings], as [BoutLengthSetting] shows the bout length, or under a ruleset with hit points the hit points in its place. */
@Composable
private fun PointCapSetting(settings: Settings, enabled: Boolean, onChange: (Settings) -> Unit) {
    // In simple mode the bout is under Points only, whatever the referee's own ruleset.
    if (settings.inEffect.ruleset.hitPoints) {
        HitPoints(settings.pointCap, enabled) { onChange(settings.stepped(pointCapSteps = it)) }
    } else {
        Setting(
            name = POINT_CAP_NAME,
            on = settings.pointCapOn,
            enabled = enabled,
            onSwitch = { onChange(settings.copy(pointCapOn = it)) },
            value = settings.pointCap.toString(),
            step = POINT_CAP_STEP_TEXT,
            stepName = POINT_CAP_STEP_NAME,
            onStep = { onChange(settings.stepped(pointCapSteps = it)) },
        )
    }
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

private val headingStyle @Composable get() = dialogNote.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold)

/** The heading of a group of the settings: smaller than a setting's name, and grey. */
@Composable
private fun Heading(text: String) {
    BasicText(
        text = text,
        modifier = Modifier.padding(top = 24.dp).semantics { heading() },
        style = headingStyle,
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
fun Control(label: String, onClickLabel: String, enabled: Boolean = true, outlined: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    // The remote's highlight on a TV: filled with the text colour, as a chosen choice is.
    var focused by remember { mutableStateOf(false) }
    val highlit = focused && platform.onTv
    BasicText(
        text = label,
        // 18sp text plus the vertical padding keeps the tap target about 48dp high, and the minimum
        // width keeps a short label 48dp wide. Narrow horizontal padding so five controls fit one row
        // across a 320dp phone at font scale 1.0, measured on 2026-11-30. The padding outside an outline keeps two outlines apart.
        modifier = modifier
            .then(if (outlined) Modifier.padding(4.dp) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .then(if (highlit) Modifier.background(palette.text) else Modifier)
            .clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .then(if (outlined) Modifier.border(1.dp, palette.disabled) else Modifier)
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .defaultMinSize(minWidth = 32.dp),
        // An unavailable control is dimmed.
        style = TextStyle(
            color = if (highlit) {
                palette.background
            } else if (enabled) {
                palette.dim
            } else {
                palette.disabled
            },
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
        ),
    )
}

/** The time [passed] on the timer, or null while it is not running, and starting and stopping it. */
class TimerControl(val passed: Duration?, val onStart: () -> Unit, val onStop: () -> Unit)

/**
 * The timer's count up in large digits, in the bout timer's form, and Stop timer. A tap outside and back leave it open:
 * only Stop timer closes it.
 */
@Composable
private fun TimerDialog(passed: Duration, volumeButtonsScore: Boolean, onStop: () -> Unit) {
    ScoreboardDialog(volumeButtonsScore, onDismiss = {}) {
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(text = TIMER_TITLE, modifier = Modifier.fillMaxWidth(), style = dialogTitle)
            BasicText(
                text = passed.passedReading(),
                modifier = Modifier.padding(vertical = 12.dp),
                style = TextStyle(color = palette.text, fontSize = 56.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
            )
            Control(STOP_TIMER_LABEL, STOP_TIMER_NAME, modifier = Modifier.semantics { contentDescription = STOP_TIMER_NAME }, onClick = onStop)
        }
    }
}

/**
 * Every entry still standing, oldest first, a deduct control per fencer, Start timer, and Share once there is an entry.
 * Closes on a tap outside or back.
 */
@Composable
private fun PointLog(bout: BoutState, volumeButtonsScore: Boolean, onAction: (RefereeAction) -> Unit, onStartTimer: () -> Unit, onDismiss: () -> Unit) {
    val log = bout.log
    val platform = platform
    // Whether Share copied the point log, where the device has no share sheet, until the point log closes or its entries change.
    var copied by remember(log) { mutableStateOf(false) }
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
                log.forEachIndexed { place, point ->
                    bout.extraTimeAbove(place)?.let { BasicText(text = it, modifier = Modifier.padding(top = 12.dp), style = dialogText) }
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
            // Unavailable while the bout timer runs: the timer's dialog blocks every bout control, Pause too.
            Control(START_TIMER, START_TIMER, enabled = bout.startTimerAvailable, modifier = Modifier.fillMaxWidth().semantics { contentDescription = START_TIMER }, onClick = onStartTimer)
            if (copied) BasicText(text = POINT_LOG_COPIED, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = dialogNote)
            if (log.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Control("Share", SHARE_POINT_LOG_NAME) { copied = platform.share(bout.shareText()) }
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
    // Not in the spectator window, nor on a judge's or spectator's device, which is not told of an extra time.
    val extraTime = bout.extraTimeText.takeIf { !LocalSpectatorWindow.current }
    // On a phone on its side the line "Extra time" takes its height from the bout timer's spacing and reading, not from the scores and the zones.
    val tight = extraTime != null && isShortDisplay()
    Column(
        // clickable comes before the padding so the whole bar is the tap target.
        Modifier
            .fillMaxWidth()
            .togglesTimer(bout, LocalJudging.current, onAction)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 8.dp, vertical = if (tight) 0.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Inside the timer's tap target, so it adds no dead strip between the halves and the timer.
        if (bout.inLastExchange) {
            BasicText(
                text = LAST_EXCHANGE_NAME,
                // Not in the spectator window, which would say it a second time.
                modifier = if (LocalSpectatorWindow.current) Modifier else Modifier.semantics { liveRegion = LiveRegionMode.Polite },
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
                    fontSize = if (tight) 48.sp else 56.sp,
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
        extraTime?.let { LineBelowReading(it) }
        bout.exchangeCountText?.let { LineBelowReading(it) }
    }
}

/** A display too low for all of its parts at their usual size, as a phone's on its side. */
@Composable
private fun isShortDisplay(): Boolean = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } < 480.dp

/**
 * "Extra time", or "Exchanges 3 of 8" under an exchange limit: read on focus only, as each exchange is already announced with the score.
 * A node of its own, so the bout timer's name does not hide it and the paused reading's live region does not say it.
 */
@Composable
private fun LineBelowReading(text: String, modifier: Modifier = Modifier) {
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
