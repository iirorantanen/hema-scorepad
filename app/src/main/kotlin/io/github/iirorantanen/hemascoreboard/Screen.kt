package io.github.iirorantanen.hemascoreboard

import android.content.Intent
import android.os.Build
import android.view.KeyEvent
import android.view.WindowInsetsController
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import io.github.iirorantanen.hemascoreboard.bout.BoutState
import io.github.iirorantanen.hemascoreboard.bout.FIRST_HITS
import io.github.iirorantanen.hemascoreboard.bout.Fencer
import io.github.iirorantanen.hemascoreboard.bout.LONGEST_NAME
import io.github.iirorantanen.hemascoreboard.bout.MOST_HITS
import io.github.iirorantanen.hemascoreboard.bout.RefereeAction
import io.github.iirorantanen.hemascoreboard.bout.Ruleset
import io.github.iirorantanen.hemascoreboard.bout.Settings
import io.github.iirorantanen.hemascoreboard.bout.Signal
import io.github.iirorantanen.hemascoreboard.bout.Theme
import io.github.iirorantanen.hemascoreboard.bout.addHit
import io.github.iirorantanen.hemascoreboard.bout.hitsText
import io.github.iirorantanen.hemascoreboard.bout.label
import io.github.iirorantanen.hemascoreboard.bout.reading
import io.github.iirorantanen.hemascoreboard.bout.shareText
import io.github.iirorantanen.hemascoreboard.bout.stepHit
import io.github.iirorantanen.hemascoreboard.bout.stepped
import io.github.iirorantanen.hemascoreboard.bout.volumeButtonsScore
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
    divider = Color.DarkGray,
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
        divider = Color(0xFFBBBBBB),
        lastExchange = Color(0xFF8A5700),
        flash = Color.Black,
    )
    Theme.FENCER_COLOURS -> standard.copy(divider = Color.Black, filled = true)
}

/** The palette of the theme chosen. Dialogs take it from the screen that opens them. */
private val LocalPalette = staticCompositionLocalOf { standard }
private val palette: Palette @Composable get() = LocalPalette.current

/** Covers what is drawn with [colour] while it is not null. Drawing only, so a tap during a flash counts as without one. */
private fun Modifier.flash(colour: Color?) = drawWithContent {
    drawContent()
    if (colour != null) drawRect(colour)
}

/** Draws the bout and the [flash] showing, and turns taps into referee actions. Holds no scoring rules. */
@Composable
fun Screen(bout: BoutState, flash: Signal?, onAction: (RefereeAction) -> Unit) {
    val theme = bout.settings.theme
    val view = LocalView.current
    SideEffect {
        // From Android 15 the display runs under the transparent status bar: its icons turn dark on Light's white. The navigation
        // bar keeps its light icons: Android draws its own dark scrim behind them, seen on the emulator at API 36.
        if (Build.VERSION.SDK_INT >= 35) {
            val light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
            view.windowInsetsController?.setSystemBarsAppearance(if (theme == Theme.LIGHT) light else 0, light)
        }
    }
    CompositionLocalProvider(LocalPalette provides theme.palette) { ThemedScreen(bout, flash, onAction) }
}

@Composable
private fun ThemedScreen(bout: BoutState, flash: Signal?, onAction: (RefereeAction) -> Unit) {
    val palette = palette
    var showLog by rememberSaveable { mutableStateOf(false) }
    var showNewBoutConfirmation by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var settingsText by rememberSaveable { mutableStateOf<SettingsText?>(null) }
    var rulesetEditing by rememberSaveable(stateSaver = rulesetEditingSaver) { mutableStateOf<RulesetEditing?>(null) }
    val (left, right) = if (bout.sidesSwapped) Fencer.BLUE to Fencer.RED else Fencer.RED to Fencer.BLUE
    Column(Modifier.fillMaxSize().background(palette.background).flash(palette.flash.takeIf { flash != null && flash.fencer == null })) {
        // The controls already sit inside the bottom inset, so the halves must not pad for it again.
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))) {
            Row(Modifier.fillMaxSize()) {
                Half(left, WindowInsetsSides.Start, bout, flash, onAction)
                Box(Modifier.width(2.dp).fillMaxHeight().background(palette.divider))
                Half(right, WindowInsetsSides.End, bout, flash, onAction)
            }
            // Between the halves, on the line between the scores and the zones, so it covers no zone.
            if (bout.hits.isNotEmpty()) ConfirmExchange(bout.hits, onAction, Modifier.align(Alignment.Center))
            // On the divider at the top, above Confirm. Each score keeps clear of it (Half). Swap sides does not move it.
            if (bout.settings.doublesOn) DoubleControl(bout.doubles, onAction, Modifier.align(Alignment.TopCenter))
        }
        // Below the halves so a thumb reaches it one-handed, above the controls so it clears the home-swipe edge.
        if (bout.settings.timerOn) Timer(bout.timeRemaining, bout.timerRunning, bout.inLastExchange, onAction)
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
            Control("Undo", "Undo the most recent entry") { onAction(RefereeAction.Undo) }
            Control("Log", "Show the point log") { showLog = true }
            Control("Swap", "Swap sides") { onAction(RefereeAction.SwapSides) }
            Control("New bout", "Start a new bout") { showNewBoutConfirmation = true }
            // A glyph, not the word, so five controls fit in one row: measured on 2026-11-30 at 320dp up to
            // font scale 1.0 and at 411dp up to 1.5, portrait.
            Control("⚙", "Open the settings") { showSettings = true }
        }
    }
    val volumeButtonsScore = bout.volumeButtonsScore
    if (showLog) PointLog(bout, volumeButtonsScore) { showLog = false }
    if (showSettings) {
        // The licences, the privacy text and the ruleset editor open in place of the settings, and closing them returns to the settings.
        val text = settingsText
        val editing = rulesetEditing
        when {
            text != null -> SettingsTextDialog(text, volumeButtonsScore) { settingsText = null }
            editing != null -> RulesetEditor(bout, editing, volumeButtonsScore, { rulesetEditing = it }, onAction) { rulesetEditing = null }
            else -> SettingsDialog(bout, volumeButtonsScore, onAction, { settingsText = it }, { rulesetEditing = it }) {
                showSettings = false
            }
        }
    }
    if (showNewBoutConfirmation) {
        ConfirmNewBout(
            volumeButtonsScore,
            onConfirm = {
                showNewBoutConfirmation = false
                onAction(RefereeAction.NewBout)
            },
            onDismiss = { showNewBoutConfirmation = false },
        )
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
 * The fencers' names, and the ruleset, the bout length, the point cap, the flash switch, the sound switch, the volume
 * buttons switch, the doubles switch and the theme the referee has chosen. Closes on a tap outside or back.
 */
@Composable
private fun SettingsDialog(
    bout: BoutState,
    volumeButtonsScore: Boolean,
    onAction: (RefereeAction) -> Unit,
    onShowText: (SettingsText) -> Unit,
    onEditRuleset: (RulesetEditing) -> Unit,
    onDismiss: () -> Unit,
) {
    val settings = bout.nextSettings
    val names = bout.names
    val onChange = { changed: Settings -> onAction(RefereeAction.ChangeSettings(changed)) }
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        // Scrolls in landscape on a phone, where the release number, Licences and Privacy fall below the display.
        Column(Modifier.fillMaxWidth().background(palette.surface).verticalScroll(rememberScrollState()).padding(16.dp)) {
            BasicText(text = "Settings", style = dialogTitle)
            BasicText(text = "Fencers", modifier = Modifier.padding(top = 12.dp), style = dialogText)
            Fencer.entries.forEach { fencer -> NameField(fencer, names[fencer].orEmpty(), onAction) }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                BasicText(text = "Ruleset", style = dialogText)
                BasicText(text = settings.ruleset.label, style = dialogText)
            }
            // The bout rules set the bout length and the point cap to the defaults of a different ruleset.
            FlowRow(Modifier.fillMaxWidth()) {
                bout.rulesets.forEach { ruleset ->
                    Control(ruleset.label, "Choose the ruleset ${ruleset.label}") { onChange(settings.copy(ruleset = ruleset)) }
                }
            }
            // The editor opens in place of the settings, as Licences does.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (settings.ruleset in bout.customRulesets) {
                    Control("Edit", "Edit the ruleset ${settings.ruleset.label}") { onEditRuleset(RulesetEditing(settings.ruleset, settings.ruleset)) }
                }
                Control("New ruleset", "Create a ruleset from ${settings.ruleset.label}") {
                    onEditRuleset(RulesetEditing(settings.ruleset.copy(label = ""), replacing = null))
                }
            }
            // The bout rules stop a step below the lowest bout length and point cap.
            Setting(
                name = "Bout length",
                value = settings.boutLength.reading(),
                step = "30 s",
                on = settings.timerOn,
                onStep = { onChange(settings.copy(boutLength = settings.boutLength + 30.seconds * it)) },
                onSwitch = { onChange(settings.copy(timerOn = it)) },
            )
            Setting(
                name = "Point cap",
                value = settings.pointCap.toString(),
                step = "1",
                on = settings.pointCapOn,
                onStep = { onChange(settings.copy(pointCap = settings.pointCap + it)) },
                onSwitch = { onChange(settings.copy(pointCapOn = it)) },
            )
            Setting(name = "Flash", value = "On", on = settings.flashOn, onSwitch = { onChange(settings.copy(flashOn = it)) })
            Setting(name = "Sound", value = "On", on = settings.soundOn, onSwitch = { onChange(settings.copy(soundOn = it)) })
            Setting(
                name = "Volume buttons",
                value = "On",
                on = settings.volumeButtonsOn,
                onSwitch = { onChange(settings.copy(volumeButtonsOn = it)) },
            )
            BasicText(text = "The volume buttons score under a ruleset without hits.", style = dialogNote)
            Setting(name = "Doubles", value = "On", on = settings.doublesOn, onSwitch = { onChange(settings.copy(doublesOn = it)) })
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                BasicText(text = "Theme", style = dialogText)
                BasicText(text = settings.theme.label, style = dialogText)
            }
            FlowRow(Modifier.fillMaxWidth()) {
                Theme.entries.forEach { theme ->
                    Control(theme.label, "Choose the theme ${theme.label}", selected = theme == settings.theme) { onChange(settings.copy(theme = theme)) }
                }
            }
            BasicText(
                text = "A change during a bout applies from the next new bout, except the names, the flash, the sound, the volume buttons and the theme.",
                modifier = Modifier.padding(top = 12.dp),
                style = dialogNote,
            )
            // The release number, the version name in app/build.gradle.kts. A test build names its commit instead.
            val context = LocalContext.current
            BasicText(
                text =
                if (BuildConfig.DEBUG) {
                    listOfNotNull("Test build", BuildConfig.COMMIT).joinToString(" ")
                } else {
                    "Release " + context.packageManager.getPackageInfo(context.packageName, 0).versionName
                },
                modifier = Modifier.padding(top = 12.dp),
                style = dialogNote,
            )
            Row {
                SettingsText.entries.forEach { text -> Control(text.title, "Show the ${text.what}") { onShowText(text) } }
            }
        }
    }
}

/** The field where the referee enters the fencer's name. Each change reaches the bout at once. */
@Composable
private fun NameField(fencer: Fencer, name: String, onAction: (RefereeAction) -> Unit) {
    // The text as typed: the bout drops a space at the end, which the referee may be about to follow with a word.
    // A name changed elsewhere, as New bout clearing it, shows instead.
    var text by remember { mutableStateOf(name) }
    val shown = if (text.trim() == name) text else name
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(text = fencer.label, modifier = Modifier.width(64.dp), style = dialogText.copy(color = palette.colour(fencer)))
        BasicTextField(
            value = shown,
            onValueChange = {
                // A full name takes no further character; a longer paste into a shorter one is cut.
                if (it.length <= LONGEST_NAME || shown.length < LONGEST_NAME) {
                    text = it.take(LONGEST_NAME)
                    onAction(RefereeAction.NameFencer(fencer, text))
                }
            },
            modifier = Modifier
                .weight(1f)
                .background(palette.background)
                .border(1.dp, palette.disabled)
                .padding(horizontal = 8.dp, vertical = 12.dp)
                .semantics { contentDescription = "${fencer.label}'s name" },
            textStyle = dialogText,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            singleLine = true,
            cursorBrush = SolidColor(palette.text),
        )
    }
}

/** A text the settings open in place of themselves: app/build.gradle.kts writes its [asset]. */
private enum class SettingsText(val title: String, val what: String, val asset: String) {
    LICENCES("Licences", "licences", "licences.txt"),
    PRIVACY("Privacy", "privacy text", "privacy.txt"),
}

/** The licence texts or the privacy text. Only the text scrolls. */
@Composable
private fun SettingsTextDialog(settingsText: SettingsText, volumeButtonsScore: Boolean, onDismiss: () -> Unit) {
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
                Control("Close", "Close the ${settingsText.what}", onClick = onDismiss)
            }
        }
    }
}

/** What the ruleset editor holds: the [draft] as the referee changes it, and the custom ruleset it edits, null for a new one. */
private data class RulesetEditing(val draft: Ruleset, val replacing: Ruleset?)

private const val RULESET_VALUES = 7

// The editor keeps what the referee entered across a rotation, as the rest of the screen's state does.
private val rulesetEditingSaver = listSaver<RulesetEditing?, Any>(
    save = { editing ->
        listOfNotNull(editing?.draft, editing?.replacing).flatMap {
            listOf(it.label, ArrayList(it.hits), it.eachHitCounts, it.boutLength.inWholeSeconds, it.timerOn, it.pointCap, it.pointCapOn)
        }
    },
    restore = { values ->
        @Suppress("UNCHECKED_CAST")
        val rulesets = values.chunked(RULESET_VALUES) {
            Ruleset(it[0] as String, it[1] as List<Int>, it[2] as Boolean, (it[3] as Long).seconds, it[4] as Boolean, it[5] as Int, it[6] as Boolean)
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
            BasicText(text = if (replacing == null) "New ruleset" else "Edit ruleset", style = dialogTitle)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = "Name", modifier = Modifier.width(64.dp), style = dialogText)
                BasicTextField(
                    value = draft.label,
                    onValueChange = {
                        // As a fencer's name: a full name takes no further character; a longer paste into a shorter one is cut.
                        if (it.length <= LONGEST_NAME || draft.label.length < LONGEST_NAME) edit(draft.copy(label = it.take(LONGEST_NAME)))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .background(palette.background)
                        .border(1.dp, palette.disabled)
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                        .semantics { contentDescription = "The ruleset's name" },
                    textStyle = dialogText,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    cursorBrush = SolidColor(palette.text),
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = "Enter", modifier = Modifier.weight(1f), style = dialogText)
                Control("Points", "Enter points directly", selected = draft.hits.isEmpty()) { edit(draft.copy(hits = emptyList())) }
                Control("Hits", "Enter hits", selected = draft.hits.isNotEmpty()) {
                    if (draft.hits.isEmpty()) edit(draft.copy(hits = FIRST_HITS))
                }
            }
            if (draft.hits.isNotEmpty()) {
                draft.hits.forEach { hit ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(text = "Hit $hit", modifier = Modifier.weight(1f), style = dialogText)
                        Control("−", "Lower the hit value $hit") { edit(draft.copy(hits = draft.hits.stepHit(hit, up = false))) }
                        Control("+", "Raise the hit value $hit") { edit(draft.copy(hits = draft.hits.stepHit(hit, up = true))) }
                        if (draft.hits.size > 1) Control("Remove", "Remove the hit value $hit") { edit(draft.copy(hits = draft.hits - hit)) }
                    }
                }
                if (draft.hits.size < MOST_HITS) Control("Add a hit value", "Add a hit value") { edit(draft.copy(hits = draft.hits.addHit())) }
                FlowRow(Modifier.fillMaxWidth()) {
                    Control("Higher hit minus lower", "Give the higher hit minus the lower", selected = !draft.eachHitCounts) {
                        edit(draft.copy(eachHitCounts = false))
                    }
                    Control("Each fencer's hit counts", "Give each fencer their own hit", selected = draft.eachHitCounts) {
                        edit(draft.copy(eachHitCounts = true))
                    }
                }
            }
            Setting(
                name = "Bout length",
                value = draft.boutLength.reading(),
                step = "30 s",
                on = draft.timerOn,
                onStep = { edit(draft.stepped(boutLengthSteps = it)) },
                onSwitch = { edit(draft.copy(timerOn = it)) },
            )
            Setting(
                name = "Point cap",
                value = draft.pointCap.toString(),
                step = "1",
                on = draft.pointCapOn,
                onStep = { edit(draft.stepped(pointCapSteps = it)) },
                onSwitch = { edit(draft.copy(pointCapOn = it)) },
            )
            val problem = bout.rulesetNameProblem(draft.label, replacing)
            if (problem != null) BasicText(text = problem, modifier = Modifier.padding(top = 12.dp), style = dialogNote)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Control("Cancel", "Close the ruleset editor without saving", onClick = onClose)
                if (replacing != null) Control("Delete", "Delete the ruleset ${replacing.label}") { askDelete = true }
                Control("Save", "Save the ruleset", enabled = problem == null) {
                    onAction(RefereeAction.SaveRuleset(draft, replacing))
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
            BasicText(text = "Delete ${ruleset.label}?", style = dialogTitle)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Control("Cancel", "Keep the ruleset", onClick = onDismiss)
                Control("Delete", "Delete the ruleset", onClick = onConfirm)
            }
        }
    }
}

/** One setting: its value, a step down and a step up where it has a [step], and the switch that turns it off or back on. */
@Composable
private fun Setting(
    name: String,
    value: String,
    on: Boolean,
    onSwitch: (Boolean) -> Unit,
    step: String? = null,
    onStep: (Int) -> Unit = {},
) {
    val setting = name.lowercase()
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        BasicText(text = name, style = dialogText)
        BasicText(text = if (on) value else "Off", style = dialogText)
    }
    // The switch stays at the end of the row, whether or not the steps are shown.
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (on && step != null) Arrangement.SpaceBetween else Arrangement.End) {
        // Hidden while off, where a step would change a value the referee cannot see.
        if (on && step != null) {
            Control("−$step", "Lower the $setting by $step") { onStep(-1) }
            Control("+$step", "Raise the $setting by $step") { onStep(1) }
        }
        Control(if (on) "Switch off" else "Switch on", "Switch the $setting ${if (on) "off" else "on"}") {
            onSwitch(!on)
        }
    }
}

/** Asks before a new bout clears the current one. A tap outside or back cancels. */
@Composable
private fun ConfirmNewBout(volumeButtonsScore: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp)) {
            BasicText(text = "Start a new bout?", style = dialogTitle)
            BasicText(
                text = "This clears the score, the point log and the bout timer.",
                modifier = Modifier.padding(top = 12.dp),
                style = dialogText,
            )
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Control("Cancel", "Keep the current bout", onClick = onDismiss)
                Control("New bout", "Clear the current bout", onClick = onConfirm)
            }
        }
    }
}

@Composable
private fun Control(label: String, onClickLabel: String, enabled: Boolean = true, selected: Boolean? = null, onClick: () -> Unit) {
    BasicText(
        text = label,
        // 18sp text plus the vertical padding keeps the tap target about 48dp high, and the minimum
        // width keeps a short label 48dp wide. Narrow horizontal padding so five controls fit one row
        // across a 320dp phone at font scale 1.0, measured on 2026-11-30.
        modifier = Modifier
            .clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .semantics { if (selected != null) this.selected = selected }
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .defaultMinSize(minWidth = 32.dp),
        // A chosen option is white and bold, an unavailable control dimmed.
        style = TextStyle(
            color = when {
                !enabled -> palette.disabled
                selected == true -> palette.text
                else -> palette.dim
            },
            fontSize = 18.sp,
            fontWeight = if (selected == true) FontWeight.Bold else null,
            textAlign = TextAlign.Center,
        ),
    )
}

/** Every entry still standing, oldest first, and Share once there is one. Closes on a tap outside or back. */
@Composable
private fun PointLog(bout: BoutState, volumeButtonsScore: Boolean, onDismiss: () -> Unit) {
    val log = bout.log
    val context = LocalContext.current
    ScoreboardDialog(volumeButtonsScore, onDismiss) {
        // Only the entries scroll, so Share stays in reach under a long point log.
        Column(Modifier.fillMaxWidth().background(palette.surface).padding(16.dp)) {
            BasicText(
                text = if (log.isEmpty()) "No points yet" else "Point log",
                style = dialogTitle,
            )
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                log.forEach { point ->
                    // Two short texts rather than one line, which would wrap on a narrow phone.
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        BasicText(
                            // With the bout timer off there is no reading to show. An exchange adds its hits on a
                            // second line, so each line stays short.
                            // A label too long for one line, as "Red +3, Blue +2", breaks after the comma, never before a "+".
                            text = (if (bout.settings.timerOn) "${point.timeRemaining.reading()}  " else "") + point.label().replace(" +", " +") +
                                if (point.hits.isEmpty()) "" else "\nHits: ${point.hits.hitsText()}",
                            // On a narrow phone the label wraps rather than pushing the score out.
                            modifier = Modifier.weight(1f).padding(end = 4.dp),
                            style = dialogText.copy(color = point.fencer?.let { palette.colour(it) } ?: palette.text),
                        )
                        BasicText(text = "Red ${point.red} – Blue ${point.blue}", style = dialogText)
                    }
                }
            }
            if (log.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Control("Share", "Share the point log as text") {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, bout.shareText())
                        context.startActivity(Intent.createChooser(send, null))
                    }
                }
            }
        }
    }
}

@Composable
private fun Timer(remaining: Duration, running: Boolean, inLastExchange: Boolean, onAction: (RefereeAction) -> Unit) {
    val reading = remaining.reading()
    Column(
        // clickable comes before the padding so the whole bar is the tap target.
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = if (running) "Pause the bout timer" else "Start the bout timer") {
                onAction(RefereeAction.ToggleTimer)
            }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Inside the timer's tap target, so it adds no dead strip between the halves and the timer.
        if (inLastExchange) {
            BasicText(
                text = "Last exchange",
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = TextStyle(color = palette.lastExchange, fontSize = 24.sp, fontWeight = FontWeight.Bold),
            )
        }
        BasicText(
            text = reading,
            modifier = Modifier.semantics { contentDescription = "Bout timer $reading" },
            // Dimmed while paused: the reading alone takes up to a second to show a start.
            style = TextStyle(
                color = if (running) palette.text else palette.disabled,
                fontSize = 56.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

/**
 * The fencer's half: the score and, under a ruleset with hits, a zone per hit value below it, stacked in the ruleset's
 * order. [outside] is its edge of the display.
 */
@Composable
private fun RowScope.Half(fencer: Fencer, outside: WindowInsetsSides, bout: BoutState, flash: Signal?, onAction: (RefereeAction) -> Unit) {
    val score = bout.score(fencer)
    val hits = bout.settings.ruleset.hits
    val name = bout.names[fencer]
    // The height of the double control, from its padding, minimum height and text in DoubleControl, at the referee's font size.
    val doubleControlHeight = 8.dp + maxOf(40.dp, with(LocalDensity.current) { 24.sp.toDp() })
    // More than half the double control's width, "Double 10" at the referee's font size, less the score area's padding.
    val doubleControlHalfWidth = with(LocalDensity.current) { 48.sp.toDp() }
    val palette = palette
    Column(Modifier.weight(1f).fillMaxHeight().background(palette.half(fencer)).flash(palette.lit(fencer).takeIf { flash?.fencer == fencer })) {
        BoxWithConstraints(
            // combinedClickable comes before the padding so the whole score area is the tap and hold target.
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .combinedClickable(
                    // Under a ruleset with hits the bout rules award nothing for this tap: the zones enter hits.
                    onClickLabel = if (hits.isEmpty()) "Award a point to ${fencer.label}" else null,
                    onLongClickLabel = "Deduct a point from ${fencer.label}",
                    onLongClick = { onAction(RefereeAction.DeductPoint(fencer)) },
                    // The deduction signal is the referee's feedback; a long-press buzz before it would blur its pulses.
                    hapticFeedbackEnabled = false,
                ) { onAction(RefereeAction.AwardPoint(fencer)) }
                .safeDrawingPadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            val tall = maxHeight > maxWidth
            // A score taller than wide fills the width, up to the divider, so it shrinks about its centre to clear the
            // double control, and comes no nearer Confirm. A wider one is narrower than its half and centred, clear of it.
            // The score area's own padding already gives 16dp of the room.
            val doubleRoom = if (bout.settings.doublesOn && tall) doubleControlHeight - 16.dp else 0.dp
            val nameStyle = TextStyle(color = palette.onHalf(fencer), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                // On one line above the score. It clears the double control, which it would otherwise meet at the divider:
                // below it in a tall score area, and beside it in a wide one, which has no height to spare.
                // A fencer with no name keeps the line empty while the other has one, so the two scores stay level.
                if (bout.names.isNotEmpty()) {
                    BasicText(
                        text = name.orEmpty(),
                        modifier = Modifier.padding(
                            top = doubleRoom,
                            start = if (bout.settings.doublesOn && !tall) doubleControlHalfWidth else 0.dp,
                            end = if (bout.settings.doublesOn && !tall) doubleControlHalfWidth else 0.dp,
                        ),
                        style = nameStyle,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicText(
                    text = score.toString(),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(vertical = if (bout.names.isEmpty()) doubleRoom else 0.dp)
                        .semantics { contentDescription = "${fencer.label} $score" },
                    style = TextStyle(color = palette.onHalf(fencer), fontWeight = FontWeight.Bold),
                    // Without wrapping, a score wider than the half counts as overflow, so auto-size shrinks it to the width.
                    // Under a name it may go smaller, as in landscape on a phone, where the zones leave little height.
                    softWrap = false,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = if (bout.names.isEmpty()) 48.sp else 24.sp, maxFontSize = 400.sp, stepSize = 8.sp),
                )
                // As much room below the score as the name takes above it, so in a tall score area the score shrinks
                // about its centre and comes no nearer Confirm.
                if (bout.names.isNotEmpty() && tall) BasicText(text = "", modifier = Modifier.padding(bottom = doubleRoom), style = nameStyle)
            }
        }
        if (hits.isNotEmpty()) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    // Clear of a cutout or the navigation bar on the display's edge; the divider side needs no inset.
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(outside)),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                hits.forEach { Zone(fencer, it, lit = bout.hits[fencer] == it, onAction) }
            }
        }
    }
}

/** One zone of a half: a tap enters that hit for the fencer, or clears it when it is lit. A hold deducts a point. */
@Composable
private fun ColumnScope.Zone(fencer: Fencer, hit: Int, lit: Boolean, onAction: (RefereeAction) -> Unit) {
    Box(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(if (lit) palette.lit(fencer) else palette.surface)
            .combinedClickable(
                onClickLabel = if (lit) "Clear ${fencer.label}'s hit of $hit" else "Enter a hit of $hit for ${fencer.label}",
                onLongClickLabel = "Deduct a point from ${fencer.label}",
                onLongClick = { onAction(RefereeAction.DeductPoint(fencer)) },
                hapticFeedbackEnabled = false,
            ) { onAction(RefereeAction.EnterHit(fencer, hit)) }
            .semantics {
                contentDescription = "${fencer.label} hit $hit"
                selected = lit
            },
        contentAlignment = Alignment.Center,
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

/** Ends the exchange whose hits are entered. Larger than the other controls: the referee taps it every exchange. */
@Composable
private fun ConfirmExchange(hits: Map<Fencer, Int>, onAction: (RefereeAction) -> Unit, modifier: Modifier) {
    BasicText(
        text = "Confirm",
        modifier = modifier
            .background(palette.surface)
            .clickable(onClickLabel = "Confirm the exchange", role = Role.Button) { onAction(RefereeAction.ConfirmExchange) }
            // In the name, not only the hint, which a screen reader can be set to skip.
            .semantics { contentDescription = "Confirm the exchange: ${hits.hitsText()}" }
            .padding(horizontal = 16.dp, vertical = 24.dp),
        style = TextStyle(color = palette.text, fontSize = 24.sp, fontWeight = FontWeight.Bold),
    )
}

/** Records a double, and shows the bout's count of doubles. */
@Composable
private fun DoubleControl(doubles: Int, onAction: (RefereeAction) -> Unit, modifier: Modifier) {
    BasicText(
        text = "Double $doubles",
        modifier = modifier
            // Below the status bar or a cutout, as the scores are.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .background(palette.surface)
            .clickable(onClickLabel = "Record a double", role = Role.Button) { onAction(RefereeAction.RecordDouble) }
            // In the name, not only the hint, which a screen reader can be set to skip.
            .semantics { contentDescription = "Double $doubles, record a double" }
            // Half reserves room for this height above the scores: change both together. No taller than a tap target needs: in landscape on a phone, Confirm sits just below it.
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .wrapContentHeight(),
        style = TextStyle(color = palette.text, fontSize = 18.sp, textAlign = TextAlign.Center, fontFeatureSettings = "tnum"),
    )
}
