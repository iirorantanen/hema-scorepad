package io.github.iirorantanen.hemascorepad

import android.Manifest
import android.app.Activity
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
import android.view.Display
import android.view.KeyEvent
import android.view.WindowInsetsController
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.iirorantanen.hemascorepad.bout.AboutText
import io.github.iirorantanen.hemascorepad.bout.CAMERA_PICTURE_NAME
import io.github.iirorantanen.hemascorepad.bout.FILMING_MARK
import io.github.iirorantanen.hemascorepad.bout.START_FILMING
import io.github.iirorantanen.hemascorepad.bout.START_FILMING_NAME
import io.github.iirorantanen.hemascorepad.bout.STOP_FILMING
import io.github.iirorantanen.hemascorepad.bout.STOP_FILMING_NAME
import io.github.iirorantanen.hemascorepad.bout.STRIP_DISCONNECTED_TEXT
import io.github.iirorantanen.hemascorepad.bout.SWAP_STRIP_NAME
import io.github.iirorantanen.hemascorepad.bout.TEST_BUILD_TEXT
import io.github.iirorantanen.hemascorepad.bout.strip
import java.time.LocalDate
import java.util.Date

/**
 * The Android app as the Screen's [Platform]: what the Screen asks of Android, through the [activity] that shows it. The
 * [spectatorWindowSwitch] outlives the activity across a rotation, and not across a launch.
 */
class AndroidPlatform(private val activity: Activity, override val spectatorWindowSwitch: MutableState<Boolean>) : Platform {
    override val spectatorWindowNote = "Shows the bout, with no controls, on a second screen connected to this phone or tablet. Between a tournament's bouts that screen shows the tournament."

    /** The second screen the spectator window shows on: the first presentation display Android lists, or null with none. */
    var secondScreen by mutableStateOf<Display?>(null)

    override val noSecondScreen get() = secondScreen == null

    // Google TV and Android TV alike. The Play edition starts on a TV as on a phone (ADR 0056).
    override val onTv = !BuildConfig.PLAY_EDITION && activity.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    override val deviceName = if (onTv) "TV" else "phone"

    override val vibrates = true
    override val volumeButtons = true
    override val canFilm = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA)

    // The release number, the version name in app/build.gradle.kts. A test build names its commit instead.
    override val release: String =
        if (BuildConfig.DEBUG) {
            listOfNotNull(TEST_BUILD_TEXT, BuildConfig.COMMIT).joinToString(" ")
        } else {
            "Release " + activity.packageManager.getPackageInfo(activity.packageName, 0).versionName
        }

    /** The text as the asset app/build.gradle.kts writes. */
    override fun text(text: AboutText): String = activity.assets.open(text.file).bufferedReader().use { it.readText() }

    // The device's own date and time formats, the 24-hour setting included, as they are now.
    override fun keptAt(epochMilliseconds: Long): String = Date(epochMilliseconds).let {
        "${DateFormat.getDateFormat(activity).format(it)} ${DateFormat.getTimeFormat(activity).format(it)}"
    }

    override fun today(): String = LocalDate.now().toString()

    override fun share(text: String): Boolean {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        activity.startActivity(Intent.createChooser(send, null))
        return false
    }

    @Composable
    override fun rememberSaveReport(report: () -> String?, onSaved: (failed: Boolean) -> Unit): (name: String) -> Unit {
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            val text = report()
            if (uri != null && text != null) {
                val failed = runCatching { activity.contentResolver.openOutputStream(uri)!!.use { it.write(text.toByteArray()) } }.isFailure
                // The save dialog made the file before the write: a failed one leaves no empty report behind.
                if (failed) runCatching { DocumentsContract.deleteDocument(activity.contentResolver, uri) }
                onSaved(failed)
            }
        }
        // A device with no app for the save dialog gets the note, not a crash.
        return { name -> onSaved(runCatching { launcher.launch(name) }.isFailure) }
    }

    @Composable
    override fun SystemBars(light: Boolean) {
        val view = LocalView.current
        SideEffect {
            // From Android 15 the display runs under the transparent status bar: its icons turn dark on Light's white. The navigation
            // bar keeps its light icons: Android draws its own dark scrim behind them, seen on the emulator at API 36.
            if (Build.VERSION.SDK_INT >= 35) {
                val lightBars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                view.windowInsetsController?.setSystemBarsAppearance(if (light) lightBars else 0, lightBars)
            }
        }
    }

    @Composable
    override fun DialogKeys(volumeButtonsScore: Boolean) {
        // shortcut: reaches Android's dialog as the callback of its window, which Compose does not promise. Its key
        // listener sees a key before anything in the window does, whatever has the focus. If the callback is ever
        // something else, the volume buttons change the volume while a dialog is open; upgrade when Compose gives the dialog its keys.
        val dialog = (LocalView.current.parent as? DialogWindowProvider)?.window?.callback as? android.app.Dialog
        SideEffect {
            dialog?.setOnKeyListener { _, keyCode, _ ->
                volumeButtonsScore && (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
            }
        }
    }

    @Composable
    override fun rememberHosting(cannotHost: String, onProblem: (String) -> Unit, onReady: () -> Unit): () -> Unit {
        // Before Android 12 the Bluetooth permissions are granted at install, and advertising asks for none.
        val permissions = if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.BLUETOOTH_CONNECT) else emptyArray()
        return rememberBluetooth(permissions, cannotHost, onProblem, onReady = onReady)
    }

    @Composable
    override fun rememberFinding(filming: Boolean, onProblem: (String) -> Unit, onReady: () -> Unit): () -> Unit {
        val askToFilm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
            val refused = filmingPermissions.firstOrNull { granted[it.first] != true }
            if (refused == null) onReady() else onProblem("Filming needs the ${refused.second} permission")
        }
        val onBluetooth = { if (filming) askToFilm.launch(filmingPermissions.map { it.first }.toTypedArray()) else onReady() }
        // Before Android 12 a Bluetooth LE scan needs the location permission, and finds nothing with Location off.
        val permissions = if (Build.VERSION.SDK_INT < 31) arrayOf(Manifest.permission.ACCESS_FINE_LOCATION) else arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        if (onTv) {
            WhenBluetoothSwitches { on ->
                // Without the permissions the line about them stays, as Bluetooth alone would not help.
                if (permissions.all { activity.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) {
                    if (on) onBluetooth() else onProblem(BLUETOOTH_OFF)
                }
            }
        }
        return if (Build.VERSION.SDK_INT < 31) {
            rememberBluetooth(permissions, noBluetooth(deviceName), onProblem, "Finding scoreboards needs the location permission", onBluetooth)
        } else {
            rememberBluetooth(permissions, noBluetooth(deviceName), onProblem, onReady = onBluetooth)
        }
    }

    @Composable
    override fun locationOn(): Boolean = if (Build.VERSION.SDK_INT < 31) rememberLocationOn() else true

    @Composable
    override fun FilmABout(judging: Judging, judges: Link<*>) = Filming(judging, judges)
}

/**
 * Film a bout (ADR 0038), in place of this device's bout: the rear camera's picture with the strip of the scoreboard
 * followed, as the video has it, and below it Start filming, which reads Stop filming while a video runs, and Swap, which
 * flips the strip's sides on this phone only. "● REC" shows at the top edge while a video runs. A link that drops leaves
 * the video running: the strip says so, and Join again shows, with Leave while no video runs. Back, and the app leaving
 * the foreground, end the video and keep it. A tap on the picture does nothing.
 */
@Composable
private fun Filming(judging: Judging, judges: Link<*>) {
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
 * Asks for [permissions] and for Bluetooth to be switched on, then calls [onReady]. Returns what starts the asking.
 * A refusal, a device with no Bluetooth, or Bluetooth left off calls [onProblem] with the line to show instead: [refused],
 * [noBluetooth] or [BLUETOOTH_OFF].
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
        if (adapter?.isEnabled == true) onReady() else onProblem(BLUETOOTH_OFF)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        when {
            !granted.values.all { it } -> onProblem(refused)
            adapter?.isEnabled == true -> onReady()
            // A TV can have no app that asks to switch Bluetooth on.
            else -> runCatching { switchOn.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }.onFailure { onProblem(BLUETOOTH_OFF) }
        }
    }
    return { if (adapter == null) onProblem(noBluetooth) else ask.launch(permissions) }
}

/** The permissions Film a bout asks for after those of Follow a bout, each as its refusal names it: storage only on Android 8 and 9, where the Movies folder needs it. */
private val filmingPermissions = listOfNotNull(
    Manifest.permission.CAMERA to "camera",
    Manifest.permission.RECORD_AUDIO to "microphone",
    (Manifest.permission.WRITE_EXTERNAL_STORAGE to "storage").takeIf { Build.VERSION.SDK_INT < 29 },
)

/** Calls [onSwitch] with whether Bluetooth is on when it is switched on or off while shown: on a TV the list of scoreboards stays open, where a phone's is opened again. */
@Composable
private fun WhenBluetoothSwitches(onSwitch: (on: Boolean) -> Unit) {
    val context = LocalContext.current
    val currentOnSwitch by rememberUpdatedState(onSwitch)
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                    BluetoothAdapter.STATE_ON -> currentOnSwitch(true)
                    BluetoothAdapter.STATE_OFF -> currentOnSwitch(false)
                }
            }
        }
        context.registerReceiver(receiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
        onDispose { context.unregisterReceiver(receiver) }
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
