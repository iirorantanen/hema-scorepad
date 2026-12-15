package io.github.iirorantanen.hemascoreboard.browser

import io.github.iirorantanen.hemascoreboard.bout.Fencer
import io.github.iirorantanen.hemascoreboard.bout.STRIP_DISCONNECTED_TEXT
import io.github.iirorantanen.hemascoreboard.bout.Strip
import io.github.iirorantanen.hemascoreboard.bout.StripSide
import io.github.iirorantanen.hemascoreboard.bout.strip
import io.github.iirorantanen.hemascoreboard.bout.videoFileName
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.CENTER
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.CanvasTextAlign
import org.w3c.dom.CanvasTextBaseline
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLVideoElement
import org.w3c.dom.LEFT
import org.w3c.dom.MIDDLE
import org.w3c.dom.RIGHT
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag
import kotlin.js.Date
import kotlin.js.json
import kotlin.math.min

/** Whether this browser can film: it follows over Web Bluetooth, and has the camera and microphone, a recorder and a canvas's stream. */
val canFilm: Boolean
    get() = hasBluetooth && js("!!(navigator.mediaDevices && navigator.mediaDevices.getUserMedia) && typeof MediaRecorder !== 'undefined' && 'captureStream' in HTMLCanvasElement.prototype") as Boolean

/** What the strip of [following] shows: its bout's strip, [flipped] by the filming screen's Swap, or else a line while the scoreboard is not followed. Neither before the first bout arrives. */
fun stripShown(following: Following?, flipped: Boolean): Pair<Strip?, String?> =
    if (following?.away != null) null to STRIP_DISCONNECTED_TEXT else following?.bout?.strip(flipped) to null

/** The name of a video begun [at] this moment, as "HEMA Scorepad 2026-12-10 14.05.33.mp4": dots in the time, as a file name takes no colon. */
fun videoName(at: Date, extension: String): String {
    fun two(number: Int) = number.toString().padStart(2, '0')
    return videoFileName("${at.getFullYear()}-${two(at.getMonth() + 1)}-${two(at.getDate())} ${two(at.getHours())}.${two(at.getMinutes())}.${two(at.getSeconds())}", extension)
}

// Standard's Red and Blue, as the Android app's strip has them, which reach 7:1 on the strip's black.
private const val RED = "#ff6060"
private const val BLUE = "#4da3ff"

/** The longest side of the picture and the video: the camera is asked for up to 1280×720. */
private const val LONGEST = 1280.0

/** The recorder's types, the first the browser records taken: MP4 with H.264 and AAC, as the Android app's video, else WebM. */
private val VIDEO_TYPES = listOf("video/mp4;codecs=avc1.42E01F,mp4a.40.2" to "mp4", "video/webm;codecs=vp8,opus" to "webm", "video/webm" to "webm")

/**
 * The camera of Film a bout in the browser version (ADR 0038): the rear camera's picture, one 16:9 cut of its frame
 * drawn on [canvas] with the strip over its bottom edge, and from [start] to [stop] one video of the canvas with the
 * microphone's sound, saved as a download. Nothing else is stored. Each change of [filming] calls [onChange].
 */
class Film(private val canvas: HTMLCanvasElement, private val onChange: () -> Unit) {
    /** The strip drawn, or null for none, and the line drawn in its place, or null. */
    var strip: Strip? = null
    var line: String? = null

    private val context = canvas.getContext("2d") as CanvasRenderingContext2D
    private val video = (document.createElement("video") as HTMLVideoElement).apply {
        muted = true
        setAttribute("playsinline", "")
    }
    private var camera: dynamic = null
    private var recorder: dynamic = null
    private var frame = 0
    private var closed = false

    /** Whether the canvas has the cut's shape, which it has from the camera's first frame on: before it, a video would keep the canvas's default 300×150. */
    private var shaped = false

    /** Whether a video runs. */
    val filming: Boolean get() = recorder != null

    /**
     * Asks the browser for the rear camera, where there is one, and the microphone in one request, and once both are given
     * draws the picture each frame and calls [onOpen]. A refusal or a missing device calls [onRefuse] with the line to show.
     */
    fun open(onOpen: () -> Unit, onRefuse: (String) -> Unit) {
        val asked = json(
            "video" to json("facingMode" to "environment", "width" to json("ideal" to 1280), "height" to json("ideal" to 720), "frameRate" to json("ideal" to 30)),
            "audio" to true,
        )
        window.navigator.asDynamic().mediaDevices.getUserMedia(asked).then({ stream: dynamic ->
            if (closed) return@then stream.getTracks().forEach { track: dynamic -> track.stop() }
            camera = stream
            video.asDynamic().srcObject = stream
            // Rejects only when close lets the camera go before the picture starts.
            video.play().catch { }
            frame = window.requestAnimationFrame(::draw)
            onOpen()
        }, { error: dynamic ->
            onRefuse(if (error.name == "NotFoundError" || error.name == "OverconstrainedError") "No camera or microphone found" else "Filming needs the camera and the microphone")
        })
    }

    /** Draws the cut of the camera's frame and the strip. The cut is as wide as the page is held, or as tall, and keeps its shape while a video runs. */
    private fun draw(@Suppress("UNUSED_PARAMETER") now: Double) {
        frame = window.requestAnimationFrame(::draw)
        val frameWidth = video.videoWidth.toDouble()
        val frameHeight = video.videoHeight.toDouble()
        if (frameWidth == 0.0 || frameHeight == 0.0) return
        if (!filming) {
            val portrait = window.innerHeight > window.innerWidth
            val (width, height) = if (portrait) 9.0 to 16.0 else 16.0 to 9.0
            val scale = min(min(frameWidth / width, frameHeight / height), LONGEST / maxOf(width, height))
            if (canvas.width != (width * scale).toInt() || canvas.height != (height * scale).toInt()) {
                canvas.width = (width * scale).toInt()
                canvas.height = (height * scale).toInt()
            }
            shaped = true
        }
        val width = canvas.width.toDouble()
        val height = canvas.height.toDouble()
        // The largest cut of the canvas's shape in the middle of the camera's frame.
        val cut = min(frameWidth / width, frameHeight / height)
        context.drawImage(video, (frameWidth - width * cut) / 2, (frameHeight - height * cut) / 2, width * cut, height * cut, 0.0, 0.0, width, height)
        context.drawStrip(width, height)
    }

    /** The strip on a picture of [width] by [height]: a black bar with the names from its ends, the scores beside the bout timer, and the bout timer in its middle. */
    private fun CanvasRenderingContext2D.drawStrip(width: Double, height: Double) {
        val strip = strip
        val line = line
        if (strip == null && line == null) return
        val bar = min(width, height) / 12
        val gap = bar / 3
        val middle = width / 2
        val y = height - bar / 2
        font = "bold ${bar * 0.6}px system-ui, sans-serif"
        textBaseline = CanvasTextBaseline.MIDDLE
        fun text(text: String, x: Double, align: CanvasTextAlign, colour: String) {
            textAlign = align
            fillStyle = colour
            fillText(text, x, y)
        }
        fillStyle = "#000"
        fillRect(0.0, height - bar, width, bar)
        if (strip == null) return text(line.orEmpty(), middle, CanvasTextAlign.CENTER, "#fff")
        val timer = strip.timer.orEmpty()
        text(timer, middle, CanvasTextAlign.CENTER, "#fff")
        val beside = measureText(timer).width / 2 + gap

        // A name too long for the room between its end of the strip and its score is cut with "…".
        fun side(side: StripSide, towards: Double, nameAlign: CanvasTextAlign, scoreAlign: CanvasTextAlign) {
            val colour = if (side.fencer == Fencer.RED) RED else BLUE
            text(side.score, middle + towards * beside, scoreAlign, colour)
            val room = middle - beside - measureText(side.score).width - 2 * gap
            var name = side.name
            if (measureText(name).width > room) {
                while (name.isNotEmpty() && measureText("$name…").width > room) name = name.dropLast(1)
                name = "${name.trimEnd()}…"
            }
            text(name, middle + towards * (middle - gap), nameAlign, colour)
        }
        side(strip.left, -1.0, CanvasTextAlign.LEFT, CanvasTextAlign.RIGHT)
        side(strip.right, 1.0, CanvasTextAlign.RIGHT, CanvasTextAlign.LEFT)
    }

    /** Begins a video of the canvas with the microphone's sound, named for this moment. It keeps the shape the picture has now. */
    fun start() {
        if (recorder != null || camera == null || !shaped) return
        val (type, extension) = VIDEO_TYPES.firstOrNull { MediaRecorder.isTypeSupported(it.first) } ?: ("" to "webm")
        val name = videoName(Date(), extension)
        val stream = canvas.asDynamic().captureStream(30)
        camera.getAudioTracks().forEach { track: dynamic -> stream.addTrack(track) }
        val started = MediaRecorder(stream, json("mimeType" to type)).asDynamic()
        // shortcut: the parts are held by the browser until the video ends, and a tab killed meanwhile saves nothing; split a
        // long video into several downloads, or write it through the File System Access API, once a lost video is reported.
        val parts = mutableListOf<dynamic>()
        started.ondataavailable = { event: dynamic -> if (event.data.size > 0) parts.add(event.data) }
        // A video that ends, whether by stop or by itself, is downloaded as far as it got. One that ended by itself shows Start filming again.
        started.onstop = {
            stream.getVideoTracks().forEach { track: dynamic -> track.stop() }
            download(Blob(parts.toTypedArray(), BlobPropertyBag(type.substringBefore(';').ifEmpty { "video/webm" })), name)
            if (recorder === started) {
                recorder = null
                onChange()
            }
        }
        // Each second a part, so a video that ends by itself keeps what it recorded.
        started.start(1000)
        recorder = started
        onChange()
    }

    /** Ends the video, which is downloaded. */
    fun stop() {
        val stopped = recorder ?: return
        recorder = null
        stopped.stop()
        onChange()
    }

    /** Ends the video, which is downloaded, and lets the camera and the microphone go. */
    fun close() {
        closed = true
        stop()
        window.cancelAnimationFrame(frame)
        camera?.getTracks()?.forEach { track: dynamic -> track.stop() }
        camera = null
        video.asDynamic().srcObject = null
    }
}

/** The browser's recorder, only where [canFilm]. */
private external class MediaRecorder(stream: dynamic, options: dynamic) {
    companion object {
        fun isTypeSupported(type: String): Boolean
    }
}

/** Saves [file] where the browser saves downloads, as [name], sending nothing anywhere. */
fun download(file: Blob, name: String) {
    val url = URL.createObjectURL(file)
    (document.createElement("a") as HTMLAnchorElement).apply {
        href = url
        download = name
    }.click()
    // Revoked later, as Safari can still be reading the file when the click returns, and a long video takes a while.
    window.setTimeout({ URL.revokeObjectURL(url) }, 60_000)
}
